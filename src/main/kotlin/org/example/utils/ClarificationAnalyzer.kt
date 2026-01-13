package org.example.utils

import org.example.model.Clarification
import org.example.model.ClarificationOption
import org.example.model.ClarificationType

object ClarificationAnalyzer {
    private val questionPatterns = listOf(
        Regex("""(?:Какой|какую|какое|какие)\s+.*\?""", RegexOption.IGNORE_CASE),
        Regex("""(?:Выберите|Виберите|Select)\s+(?:из\s+списка|вариант|option)""", RegexOption.IGNORE_CASE),
        Regex("""(?:Уточните|Уточни|Clarify)\s+.*""", RegexOption.IGNORE_CASE),
        Regex("""(?:Хотели бы|Что\s+именно|Требуется)\s+.*\?""", RegexOption.IGNORE_CASE),
        Regex("""(?:Какой\s+уровень|Какая\s+версия|На\s+какой\s+стадии)\s+.*\?""", RegexOption.IGNORE_CASE)
    )

    private val listPattern = Regex("""(?:\d+[).|(?:[ivx]+)[.)|(?:[a-z,])\s+[.-]|(?:[-])\s+""", RegexOption.IGNORE_CASE)
    private val optionPattern = Regex("""(?:[-]\s*[А-Яа-яA-Za-z-]+)|(?:\d+[-\s*]\d+)|(?:\w+[.]\w+)""", RegexOption.IGNORE_CASE)

    fun analyze(text: String): Clarification? {
        val trimmedText = text.trim()
        
        if (!hasClarificationNeeded(trimmedText)) {
            return null
        }

        val question = extractQuestion(trimmedText)
        val options = extractOptions(trimmedText)

        return Clarification(
            question = question,
            type = if (options.isNotEmpty()) ClarificationType.BUTTONS else ClarificationType.TEXT,
            options = options
        )
    }

    fun hasClarificationNeeded(text: String): Boolean {
        val trimmedText = text.trim()
        return questionPatterns.any { it.containsMatchIn(trimmedText) }
    }

    private fun extractQuestion(text: String): String {
        var result = text
        
        for (pattern in questionPatterns) {
            val match = pattern.find(text)
            if (match != null && match.value.isNotEmpty()) {
                result = match.value
                break
            }
        }

        val endIndex = result.indexOf('\n')
        if (endIndex > 0) {
            result = result.substring(0, endIndex)
        }
        
        val endIndexDot = result.indexOf('.')
        if (endIndexDot > 0 && endIndexDot < result.length - 1) {
            result = result.substring(0, endIndexDot + 1)
        }

        return result.trim()
    }

    private fun extractOptions(text: String): List<ClarificationOption> {
        val options = mutableListOf<ClarificationOption>()
        val lines = text.lines()

        for (line in lines) {
            val trimmedLine = line.trim()
            
            if (listPattern.containsMatchIn(trimmedLine) || optionPattern.containsMatchIn(trimmedLine)) {
                val extractedOptions = parseListLine(trimmedLine)
                options.addAll(extractedOptions)
            }
        }

        if (options.isEmpty()) {
            options.addAll(generateGenericOptions())
        }

        return options
    }

    private fun parseListLine(line: String): List<ClarificationOption> {
        val items = line.split(listPattern)
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.matches(Regex("""^[.,;]+$""")) }
            .distinct()

        return items.mapIndexed { index, item ->
            val value = item.lowercase().replace("[^a-z0-9-]".toRegex(), "")
            ClarificationOption(
                label = item,
                value = value.ifEmpty { "option_${index + 1}" }
            )
        }
    }

    private fun generateGenericOptions(): List<ClarificationOption> {
        return listOf(
            ClarificationOption("Показать пример", "show_example", "Покажите пример кода или использования"),
            ClarificationOption("Подробно", "detailed", "Хочу подробное объяснение"),
            ClarificationOption("Кратко", "brief", "Краткая информация по сути"),
            ClarificationOption("Да/Нет", "yes_no", "Простой ответ да или нет")
        )
    }

    fun extractContextForVariants(text: String): List<String> {
        val keywords = listOf("вариант", "опция", "способ", "метод", "тип", "режим", "стадия", "уровень")
        val context = mutableListOf<String>()

        for (keyword in keywords) {
            val regex = Regex("""${keyword}\s+[:\-]?\s*[А-Яа-яA-Za-z]+""", RegexOption.IGNORE_CASE)
            val matches = regex.findAll(text)
            matches.forEach { match ->
                val parts = match.value.split(":|-")
                if (parts.size > 1) {
                    context.add(parts[1].trim())
                }
            }
        }

        return context
    }
}
