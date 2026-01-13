package org.example.service

import com.github.kotlintelegrambot.bot
import com.github.kotlintelegrambot.dispatch
import com.github.kotlintelegrambot.dispatcher.callbackQuery
import com.github.kotlintelegrambot.dispatcher.message
import com.github.kotlintelegrambot.dispatcher.text
import com.github.kotlintelegrambot.entities.ChatId
import com.github.kotlintelegrambot.entities.InlineKeyboardMarkup
import com.github.kotlintelegrambot.entities.ParseMode
import com.github.kotlintelegrambot.entities.keyboard.InlineKeyboardButton
import io.github.oshai.kotlinlogging.KotlinLogging
import org.example.config.Config
import org.example.command.BotCommands
import org.example.manager.ChatStateManager
import org.example.model.BotResponse
import org.example.utils.FormatDetector
import org.example.utils.ResponseFormatter

private val logger = KotlinLogging.logger {}

class TelegramBotService(
    private val botToken: String,
    private val deepSeekService: DeepSeekService,
    private val onStopRequested: () -> Unit
) {
    private val formatter = ResponseFormatter()
    private val chatStateManager = ChatStateManager()
    private val defaultOutputFormat: String = Config.outputFormat

    private fun createMultiRowKeyboard(buttons: List<InlineKeyboardButton.CallbackData>): InlineKeyboardMarkup {
        val rows = mutableListOf<List<InlineKeyboardButton.CallbackData>>()
        val maxButtonsPerRow = 2

        for (i in buttons.indices step maxButtonsPerRow) {
            val row = buttons.slice(i until (i + maxButtonsPerRow).coerceAtMost(buttons.size))
            rows.add(row)
        }

        return InlineKeyboardMarkup.create(rows)
    }

    private val bot = bot {
        token = botToken
        dispatch {
            callbackQuery {
                val callbackQuery = this.update.callbackQuery ?: return@callbackQuery
                val chatId = ChatId.fromId(callbackQuery.message!!.chat.id)
                val data = callbackQuery.data ?: return@callbackQuery

                logger.info { "Received callback query from chatId $chatId with data: $data" }

                val format = when {
                    data.startsWith("format_json") -> "json"
                    data.startsWith("format_xml") -> "xml"
                    else -> null
                }

                if (format != null) {
                    chatStateManager.setFormat(chatId.id, format)
                    
                    val pendingMessage = chatStateManager.getPendingMessage(chatId.id)
                    
                    if (pendingMessage != null && pendingMessage.isNotEmpty()) {
                        bot.editMessageText(
                            chatId = chatId,
                            messageId = callbackQuery.message!!.messageId,
                            text = "Processing request..."
                        )
                        bot.answerCallbackQuery(callbackQuery.id)
                        
                        try {
                            val deepSeekResult = deepSeekService.askWithMetadata(pendingMessage)
                            val botResponse = BotResponse.success(
                                result = deepSeekResult.content,
                                task = pendingMessage,
                                responseTime = deepSeekResult.formattedTime,
                                detectedLanguage = deepSeekResult.detectedLanguage,
                                mainTopic = deepSeekResult.mainTopic
                            ).copy(tags = deepSeekResult.tags)
                            val formattedResponses = formatter.format(botResponse, format)
                            
                            formattedResponses.forEach { response ->
                                try {
                                    bot.sendMessage(
                                        chatId = chatId,
                                        text = response,
                                        parseMode = ParseMode.HTML
                                    )
                                } catch (e: Exception) {
                                    logger.error(e) { "Failed to send message part: ${response.take(50)}" }
                                }
                            }
                            logger.info { "Response sent to chat $chatId" }
                        } catch (e: Exception) {
                            logger.error(e) { "Error processing request in callback" }
                            val botResponse = BotResponse.error(e.message ?: "Unknown error")
                            val formattedResponses = formatter.format(botResponse, format)
                            formattedResponses.forEach { response ->
                                try {
                                    bot.sendMessage(
                                        chatId = chatId,
                                        text = response,
                                        parseMode = ParseMode.HTML
                                    )
                                } catch (e: Exception) {
                                    logger.error(e) { "Failed to send message part: ${response.take(50)}" }
                                }
                            }
                        }
                    } else {
                        val botResponse = BotResponse.success(
                            "Format set to $format",
                            "Format selection"
                        )
                        val formattedResponses = formatter.format(botResponse, format)
                        val firstResponse = formattedResponses.firstOrNull() ?: ""
                        
                        bot.editMessageText(
                            chatId = chatId,
                            messageId = callbackQuery.message!!.messageId,
                            text = "Selected format: $format\n\n$firstResponse",
                            parseMode = ParseMode.HTML
                        )
                        bot.answerCallbackQuery(callbackQuery.id)
                    }
                } else if (data.startsWith("clarification_")) {
                    val answer = data.removePrefix("clarification_")
                    chatStateManager.addClarificationAnswer(chatId.id, answer)
                    
                    bot.editMessageText(
                        chatId = chatId,
                        messageId = callbackQuery.message!!.messageId,
                        text = "Вы выбрали: $answer"
                    )
                    bot.answerCallbackQuery(callbackQuery.id)
                    
                    val clarifications = chatStateManager.getPendingClarifications(chatId.id)
                    val answers = chatStateManager.getClarificationAnswers(chatId.id)
                    
                    if (clarifications != null && clarifications.size > answers.size) {
                        val nextClarification = clarifications[answers.size]
                        val clarificationText = nextClarification.question
                        
                        if (nextClarification.type == org.example.model.ClarificationType.BUTTONS && nextClarification.options.isNotEmpty()) {
                            val keyboard = createMultiRowKeyboard(
                                nextClarification.options.map { option ->
                                    InlineKeyboardButton.CallbackData(
                                        text = option.label,
                                        callbackData = "clarification_${option.value}"
                                    )
                                }
                            )
                            bot.sendMessage(
                                chatId = chatId,
                                text = clarificationText,
                                replyMarkup = keyboard
                            )
                        } else {
                            bot.sendMessage(
                                chatId = chatId,
                                text = clarificationText
                            )
                        }
                    } else {
                        val pendingMessage = chatStateManager.getPendingMessage(chatId.id)
                        val answerContext = buildString {
                            append("\n\nУточнения:\n")
                            clarifications?.forEachIndexed { index, clarification ->
                                val ans = if (index < answers.size) answers[index] else "не указано"
                                append("${index + 1}. ${clarification.question}: $ans\n")
                            }
                        }
                        
                        try {
                            bot.sendMessage(
                                chatId = chatId,
                                text = "🤔 Thinking..."
                            )
                            
                            val enhancedMessage = pendingMessage + answerContext
                            val deepSeekResult = deepSeekService.askWithMetadata(enhancedMessage)
                            val format = chatStateManager.getFormat(chatId.id)
                            val botResponse = BotResponse.success(
                                result = deepSeekResult.content,
                                task = enhancedMessage,
                                responseTime = deepSeekResult.formattedTime,
                                detectedLanguage = deepSeekResult.detectedLanguage,
                                mainTopic = deepSeekResult.mainTopic
                            ).copy(tags = deepSeekResult.tags)
                            val formattedResponses = formatter.format(botResponse, format)
                            
                            formattedResponses.forEach { response ->
                                try {
                                    bot.sendMessage(
                                        chatId = chatId,
                                        text = response,
                                        parseMode = ParseMode.HTML
                                    )
                                } catch (e: Exception) {
                                    logger.error(e) { "Failed to send message part: ${response.take(50)}" }
                                }
                            }
                            logger.info { "Response sent to chat $chatId" }
                        } catch (e: Exception) {
                            logger.error(e) { "Error processing request with clarifications" }
                            val format = chatStateManager.getFormat(chatId.id)
                            val botResponse = BotResponse.error(e.message ?: "Unknown error")
                            val formattedResponses = formatter.format(botResponse, format)
                            formattedResponses.forEach { response ->
                                try {
                                    bot.sendMessage(
                                        chatId = chatId,
                                        text = response,
                                        parseMode = ParseMode.HTML
                                    )
                                } catch (e: Exception) {
                                    logger.error(e) { "Failed to send message part: ${response.take(50)}" }
                                }
                            }
                        } finally {
                            chatStateManager.clearClarificationState(chatId.id)
                        }
                    }
                }
            }

            text {
                val message = this.update.message ?: return@text
                val chatId = ChatId.fromId(message.chat.id)
                val userMessage = message.text ?: return@text

                if (userMessage.trim().startsWith(BotCommands.STOP)) {
                    bot.sendMessage(chatId = chatId, text = BotCommands.getSystemCommandResult(BotCommands.STOP))
                    onStopRequested()
                    return@text
                }

                if (userMessage.trim() == BotCommands.START) {
                    bot.sendMessage(chatId = chatId, text = BotCommands.getSystemCommandResult(BotCommands.START))
                    return@text
                }

                if (userMessage.trim() == BotCommands.HELP) {
                    val format = chatStateManager.getFormat(chatId.id)
                    val botResponse = BotResponse.success(BotCommands.getHelpText(), "Help command")
                    val formattedResponses = formatter.format(botResponse, format)
                    formattedResponses.forEach { response ->
                        bot.sendMessage(chatId = chatId, text = response, parseMode = ParseMode.MARKDOWN)
                    }
                    return@text
                }

                if (userMessage.trim() == BotCommands.FORMAT) {
                    chatStateManager.setPendingMessage(chatId.id, "")
                    val keyboard = InlineKeyboardMarkup.create(
                        listOf(
                            listOf(
                                InlineKeyboardButton.CallbackData(text = "JSON", callbackData = "format_json"),
                                InlineKeyboardButton.CallbackData(text = "XML", callbackData = "format_xml")
                            )
                        )
                    )
                    val currentFormat = chatStateManager.getFormat(chatId.id)
                    bot.sendMessage(
                        chatId = chatId,
                        text = "Текущий формат: ${currentFormat.uppercase()}\n\nВыберите новый формат ответа:",
                        replyMarkup = keyboard
                    )
                    return@text
                }

                logger.info { "Received message from ${message.from?.username}: $userMessage" }

                val detectedFormat = FormatDetector.detectFormat(userMessage)
                val clarificationQuestions = FormatDetector.needsClarification(userMessage)

                if (clarificationQuestions != null) {
                    if (detectedFormat != null) {
                        chatStateManager.setFormat(chatId.id, detectedFormat)
                    }
                    chatStateManager.setPendingMessage(chatId.id, userMessage)
                    chatStateManager.setPendingClarifications(chatId.id, clarificationQuestions)
                    val currentFormat = chatStateManager.getFormat(chatId.id)

                    if (detectedFormat != null && !chatStateManager.hasFormatSet(chatId.id)) {
                        chatStateManager.setPendingMessage(chatId.id, userMessage)
                        val keyboard = InlineKeyboardMarkup.create(
                            listOf(
                                listOf(
                                    InlineKeyboardButton.CallbackData(text = "JSON", callbackData = "format_json"),
                                    InlineKeyboardButton.CallbackData(text = "XML", callbackData = "format_xml")
                                )
                            )
                        )
                        bot.sendMessage(
                            chatId = chatId,
                            text = "Выберите формат ответа:\n\n$userMessage",
                            replyMarkup = keyboard
                        )
                        return@text
                    }

                    // Отправляем уточняющие вопросы напрямую, без создания BotResponse
                    clarificationQuestions.forEach { clarification ->
                        if (clarification.type == org.example.model.ClarificationType.BUTTONS && clarification.options.isNotEmpty()) {
                            val keyboard = createMultiRowKeyboard(
                                clarification.options.map { option ->
                                    InlineKeyboardButton.CallbackData(
                                        text = option.label,
                                        callbackData = "clarification_${option.value}"
                                    )
                                }
                            )
                            bot.sendMessage(
                                chatId = chatId,
                                text = clarification.question,
                                replyMarkup = keyboard
                            )
                        } else {
                            bot.sendMessage(
                                chatId = chatId,
                                text = clarification.question
                            )
                        }
                    }
                    return@text
                }

                try {
                    bot.sendMessage(
                        chatId = chatId,
                        text = "🤔 Thinking..."
                    )

                    val clarificationQuestions = FormatDetector.needsClarification(userMessage)
                    
                    if (clarificationQuestions != null) {
                        chatStateManager.setPendingMessage(chatId.id, userMessage)
                        chatStateManager.setPendingClarifications(chatId.id, clarificationQuestions)
                        
                        // Отправляем уточняющие вопросы напрямую, без создания BotResponse
                        clarificationQuestions.forEach { clarification ->
                            if (clarification.type == org.example.model.ClarificationType.BUTTONS && clarification.options.isNotEmpty()) {
                                val keyboard = createMultiRowKeyboard(
                                    clarification.options.map { option ->
                                        InlineKeyboardButton.CallbackData(
                                            text = option.label,
                                            callbackData = "clarification_${option.value}"
                                        )
                                    }
                                )
                                bot.sendMessage(
                                    chatId = chatId,
                                    text = clarification.question,
                                    replyMarkup = keyboard
                                )
                            } else {
                                bot.sendMessage(
                                    chatId = chatId,
                                    text = clarification.question
                                )
                            }
                        }
                        return@text
                    }
                    val deepSeekResult = deepSeekService.askWithMetadata(userMessage)
                    val format = chatStateManager.getFormat(chatId.id)
                    val botResponse = BotResponse.success(
                        result = deepSeekResult.content,
                        task = userMessage,
                        responseTime = deepSeekResult.formattedTime,
                        detectedLanguage = deepSeekResult.detectedLanguage,
                        mainTopic = deepSeekResult.mainTopic
                    ).copy(tags = deepSeekResult.tags)
                    val formattedResponses = formatter.format(botResponse, format)

                    formattedResponses.forEach { response ->
                        bot.sendMessage(
                            chatId = chatId,
                            text = response,
                            parseMode = ParseMode.HTML
                        )
                    }

                    logger.info { "Response sent to ${message.from?.username}" }
                } catch (e: Exception) {
                    logger.error(e) { "Error processing message" }
                    val format = chatStateManager.getFormat(chatId.id)
                    val botResponse = BotResponse.error(e.message ?: "Unknown error")
                    val formattedResponses = formatter.format(botResponse, format)
                    formattedResponses.forEach { response ->
                        bot.sendMessage(
                            chatId = chatId,
                            text = response,
                            parseMode = ParseMode.HTML
                        )
                    }
                }
            }

            message {
                val message = this.update.message ?: return@message
                if (message.text == null) {
                    val chatId = ChatId.fromId(message.chat.id)
                    val format = chatStateManager.getFormat(chatId.id)
                    val botResponse = BotResponse.error("I can only process text messages for now.")
                    val formattedResponses = formatter.format(botResponse, format)
                    formattedResponses.forEach { response ->
                        bot.sendMessage(
                            chatId = chatId,
                            text = response,
                            parseMode = ParseMode.HTML
                        )
                    }
                }
            }
        }
    }

    fun start() {
        logger.info { "Starting Telegram bot..." }
        bot.startPolling()
    }

    fun stop() {
        logger.info { "Stopping Telegram bot..." }
        bot.stopPolling()
    }
}
