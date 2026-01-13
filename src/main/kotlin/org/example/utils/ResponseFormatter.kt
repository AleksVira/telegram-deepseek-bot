package org.example.utils

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.example.model.BotResponse

class ResponseFormatter {
    private val jsonFormat = Json {
        encodeDefaults = true
        prettyPrint = false
    }

    fun format(response: BotResponse, format: String): List<String> {
        return when (format.lowercase()) {
            "json" -> formatSeparateMessages(response, "JSON")
            "xml" -> formatSeparateMessages(response, "XML")
            else -> formatSeparateMessages(response, "JSON")
        }
    }

    private fun formatSeparateMessages(response: BotResponse, formatPrefix: String): List<String> {
        println("[DEBUG] formatSeparateMessages called: status=${response.status}, task=${response.task}, result length=${response.result.length}, result preview=${response.result.take(100)}")
        val messages = mutableListOf<String>()
        
        // Префикс формата
        messages.add("[$formatPrefix Format]")
        
        // Status отдельным сообщением
        messages.add("Status: ${response.status}")
        
        // Task отдельным сообщением
        messages.add("Task: ${response.task}")
        

        
        // Response Time отдельным сообщением
        if (response.responseTime.isNotEmpty()) {
            val timeMessage = "Time: ${response.responseTime}"
            messages.add(timeMessage)
        }
        
        // Language отдельным сообщением
        if (response.detectedLanguage.isNotEmpty()) {
            val languageMessage = "Language: ${response.detectedLanguage}"
            messages.add(languageMessage)
        }
        
        // Main Topic отдельным сообщением
        if (response.mainTopic != null && response.mainTopic.isNotEmpty()) {
            val topicMessage = "Topic: ${response.mainTopic}"
            messages.add(topicMessage)
        }
        
        // Assumptions отдельным сообщением
        if (response.assumptions.isNotEmpty()) {
            val assumptionsLines = mutableListOf("Assumptions:")
            response.assumptions.forEach { assumptionsLines.add("  - $it") }
            messages.addAll(splitLongTextIntoMessages(assumptionsLines))
        }
        
        // Questions отдельным сообщением
        if (response.questions.isNotEmpty()) {
            val questionsLines = mutableListOf("Questions:")
            response.questions.forEach { clarification ->
                questionsLines.add("  - ${clarification.question}")
                if (clarification.options.isNotEmpty()) {
                    questionsLines.add("    Options:")
                    clarification.options.forEachIndexed { index, option ->
                        val desc = if (option.description != null) {
                            " (${option.description})"
                        } else {
                            ""
                        }
                        questionsLines.add("      ${index + 1}. ${option.label}$desc")
                    }
                }
            }
            messages.addAll(splitLongTextIntoMessages(questionsLines))
        }
        
        // Plan отдельным сообщением
        if (response.plan.isNotEmpty()) {
            val planLines = mutableListOf("Plan:")
            response.plan.forEachIndexed { index, step -> 
                planLines.add("  ${index + 1}. $step") 
            }
            messages.addAll(splitLongTextIntoMessages(planLines))
        }
        
        // Changes отдельным сообщением
        if (response.changes.isNotEmpty()) {
            val changesLines = mutableListOf("Changes:")
            response.changes.forEach { change ->
                changesLines.add("  - File: ${change.file}")
                changesLines.add("    Type: ${change.type}")
                changesLines.add("    Summary: ${change.summary}")
            }
            messages.addAll(splitLongTextIntoMessages(changesLines))
        }
        
        // Commands отдельным сообщением
        if (response.commands.isNotEmpty()) {
            val commandsLines = mutableListOf("Commands:")
            response.commands.forEach { cmd ->
                commandsLines.add("  - Command: ${cmd.cmd}")
                commandsLines.add("    Purpose: ${cmd.purpose}")
                commandsLines.add("    Result: ${cmd.result}")
            }
            messages.addAll(splitLongTextIntoMessages(commandsLines))
        }
        
        // Validation отдельным сообщением
        if (response.validation.ran || response.validation.summary.isNotEmpty()) {
            val validationLines = mutableListOf("Validation:")
            validationLines.add("  - Ran: ${response.validation.ran}")
            if (response.validation.summary.isNotEmpty()) {
                validationLines.add("  - Summary: ${response.validation.summary}")
            }
            messages.addAll(splitLongTextIntoMessages(validationLines))
        }
        
        // Result отдельным сообщением (может быть разбит на несколько)
        println("[DEBUG] Processing result: length=${response.result.length}, preview=${response.result.take(200)}")
        if (response.result.isBlank()) {
            println("[DEBUG] Result is blank, skipping")
        } else {
            val resultLines = mutableListOf("Result:", "  ${response.result}")
            val resultMessages = splitLongTextIntoMessages(resultLines)
            println("[DEBUG] Result split into ${resultMessages.size} messages")
            messages.addAll(resultMessages)
        }
        
        // Next Steps отдельным сообщением
        if (response.nextSteps.isNotEmpty()) {
            val nextStepsLines = mutableListOf("Next Steps:")
            response.nextSteps.forEachIndexed { index, step -> 
                nextStepsLines.add("  ${index + 1}. $step") 
            }
            messages.addAll(splitLongTextIntoMessages(nextStepsLines))
        }
        
        // Tags отдельным сообщением
        if (response.tags.isNotEmpty()) {
            val tagsMessage = "Tags: ${response.tags.joinToString(", ")}"
            messages.add(tagsMessage)
        }
        
        println("[DEBUG] formatSeparateMessages returning ${messages.size} messages: ${messages.joinToString(" | ")}")
        return formatWithBoldHeaders(messages)
    }
    
    private fun formatWithBoldHeaders(messages: List<String>): List<String> {
        println("[DEBUG] formatWithBoldHeaders called with ${messages.size} messages")
        println("[DEBUG] Input messages: ${messages.take(3).joinToString(" | ")}")
        val formattedMessages = mutableListOf<String>()
        val headerPatterns = listOf(
            "Status:", "Task:", "Tags:", "Time:", "Language:", "Topic:",
            "Assumptions:", "Questions:", "Plan:", "Changes:", "Commands:", 
            "Validation:", "Result:", "Next Steps:"
        )
        
        for (message in messages) {
            val lines = message.split("\n")
            val formattedLines = mutableListOf<String>()
            
            for ((index, line) in lines.withIndex()) {
                // Экранируем HTML-сущности в строке
                var formattedLine = escapeHtml(line)
                // Проверяем только первую строку сообщения для заголовков
                if (index == 0) {
                    for (header in headerPatterns) {
                        if (line.startsWith(header)) {
                            // Заменяем заголовок на жирный (HTML)
                            // header не экранирован, потому что он не содержит HTML-символов
                            formattedLine = "<b>${header}</b>${escapeHtml(line.substring(header.length))}"
                            break
                        }
                    }
                    // Префикс формата [JSON Format] оставляем без изменений (уже экранирован)
                }
                formattedLines.add(formattedLine)
            }
            
            formattedMessages.add(formattedLines.joinToString("\n"))
        }
        
        println("[DEBUG] formatWithBoldHeaders returning ${formattedMessages.size} messages")
        return formattedMessages
    }
    
    private fun splitLongTextIntoMessages(lines: List<String>): List<String> {
        println("[DEBUG] splitLongTextIntoMessages called with ${lines.size} lines")
        val messages = mutableListOf<String>()
        val maxMessageLength = 4000
        
        for (line in lines) {
            println("[DEBUG] Processing line: length=${line.length}, preview=${line.take(100)}")
            // Если строка сама по себе превышает лимит, разбиваем её на части
            if (line.length > maxMessageLength) {
                println("[DEBUG] Line exceeds max length, splitting")
                var start = 0
                while (start < line.length) {
                    val end = (start + maxMessageLength).coerceAtMost(line.length)
                    messages.add(line.substring(start, end))
                    start = end
                }
            } else {
                // Ищем, в какое существующее сообщение можно добавить строку
                var added = false
                for (i in messages.indices.reversed()) {
                    if (messages[i].length + line.length + 1 <= maxMessageLength) {
                        messages[i] = messages[i] + "\n" + line
                        added = true
                        break
                    }
                }
                // Если не нашли подходящее сообщение, создаём новое
                if (!added) {
                    messages.add(line)
                }
            }
        }
        
        println("[DEBUG] splitLongTextIntoMessages returning ${messages.size} messages")
        return messages
    }
    
    private fun escapeHtml(text: String): String {
        return text.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;")
    }
}
