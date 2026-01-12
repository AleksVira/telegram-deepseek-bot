package org.example.service

import com.github.kotlintelegrambot.bot
import com.github.kotlintelegrambot.dispatch
import com.github.kotlintelegrambot.dispatcher.message
import com.github.kotlintelegrambot.dispatcher.text
import com.github.kotlintelegrambot.entities.ChatId
import io.github.oshai.kotlinlogging.KotlinLogging

private val logger = KotlinLogging.logger {}

class TelegramBotService(
    private val botToken: String,
    private val deepSeekService: DeepSeekService,
    private val onStopRequested: () -> Unit
) {
    private val bot = bot {
        token = botToken
        dispatch {
            text {
                val message = this.update.message ?: return@text
                val chatId = ChatId.fromId(message.chat.id)
                val userMessage = message.text ?: return@text

                if (userMessage.trim().startsWith("/stop")) {
                    bot.sendMessage(chatId = chatId, text = "Stopping bot...")
                    onStopRequested()
                    return@text
                }

                logger.info { "Received message from ${message.from?.username}: $userMessage" }

                try {
                    bot.sendMessage(
                        chatId = chatId,
                        text = "🤔 Thinking..."
                    )

                    val response = deepSeekService.ask(userMessage)

                    bot.sendMessage(
                        chatId = chatId,
                        text = response
                    )

                    logger.info { "Response sent to ${message.from?.username}" }
                } catch (e: Exception) {
                    logger.error(e) { "Error processing message" }
                    bot.sendMessage(
                        chatId = chatId,
                        text = "Sorry, I encountered an error: ${e.message}"
                    )
                }
            }

            message {
                val message = this.update.message ?: return@message
                if (message.text == null) {
                    val chatId = ChatId.fromId(message.chat.id)
                    bot.sendMessage(
                        chatId = chatId,
                        text = "I can only process text messages for now."
                    )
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
