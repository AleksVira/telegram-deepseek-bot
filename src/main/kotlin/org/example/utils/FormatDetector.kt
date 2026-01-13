package org.example.utils

import org.example.model.Clarification
import org.example.model.ClarificationOption
import org.example.model.ClarificationType

object FormatDetector {
    private val jsonPatterns = listOf(
        """в формате JSON""".toRegex(RegexOption.IGNORE_CASE),
        """output:\s*json""".toRegex(RegexOption.IGNORE_CASE),
        """верни JSON""".toRegex(RegexOption.IGNORE_CASE),
        """как\s+JSON""".toRegex(RegexOption.IGNORE_CASE),
        """"json"""".toRegex(RegexOption.IGNORE_CASE)
    )

    private val xmlPatterns = listOf(
        """в формате XML""".toRegex(RegexOption.IGNORE_CASE),
        """output:\s*xml""".toRegex(RegexOption.IGNORE_CASE),
        """верни XML""".toRegex(RegexOption.IGNORE_CASE),
        """как\s+XML""".toRegex(RegexOption.IGNORE_CASE),
        """"xml"""".toRegex(RegexOption.IGNORE_CASE)
    )

    private val vaguePatterns = listOf(
        """(что[\\s-]{0,3}то[\\s-]{0,3}нибудь|какой[\\s-]{0,3}то|мне[\\s-]{0,3}надо)""".toRegex(RegexOption.IGNORE_CASE),
        """(подкинь[а]?|расскажи[ка]?|объясни[ка]?)""".toRegex(RegexOption.IGNORE_CASE)
    )

    private val botCreationPatterns = listOf(
        """создай\s+бота""".toRegex(RegexOption.IGNORE_CASE),
        """напиши\s+бота""".toRegex(RegexOption.IGNORE_CASE),
        """bot\s+create""".toRegex(RegexOption.IGNORE_CASE)
    )

    private val authPatterns = listOf(
        """добавь\s+авторизацию""".toRegex(RegexOption.IGNORE_CASE),
        """настрой\s+auth""".toRegex(RegexOption.IGNORE_CASE),
        """вход\s+в\s+систему""".toRegex(RegexOption.IGNORE_CASE)
    )

    private val databasePatterns = listOf(
        """создай\s+базу\s+данных""".toRegex(RegexOption.IGNORE_CASE),
        """настрой\s+database""".toRegex(RegexOption.IGNORE_CASE),
        """db\s+setup""".toRegex(RegexOption.IGNORE_CASE)
    )

    fun detectFormat(text: String): String? {
        val lowerText = text.lowercase()

        if (jsonPatterns.any { it.containsMatchIn(text) }) {
            return "json"
        }

        if (xmlPatterns.any { it.containsMatchIn(text) }) {
            return "xml"
        }

        return null
    }

    fun needsClarification(text: String): List<Clarification>? {
        val trimmedText = text.trim()
        val clarifications = mutableListOf<Clarification>()

        if (trimmedText.length < 10) {
            clarifications.add(
                Clarification(
                    question = "Ваш запрос слишком короткий. Не могли бы вы уточнить, что именно вы хотите узнать?",
                    type = ClarificationType.TEXT,
                    options = emptyList()
                )
            )
        }

        if (vaguePatterns.any { it.containsMatchIn(text) }) {
            clarifications.add(
                Clarification(
                    question = "Пожалуйста, уточните детали вашего запроса - что именно вас интересует?",
                    type = ClarificationType.TEXT,
                    options = emptyList()
                )
            )
        }

        if (botCreationPatterns.any { it.containsMatchIn(text) }) {
            clarifications.add(
                Clarification(
                    question = "Для какой платформы нужно создать бота?",
                    type = ClarificationType.BUTTONS,
                    options = listOf(
                        ClarificationOption("Telegram", "telegram", "Бот для мессенджера Telegram"),
                        ClarificationOption("Discord", "discord", "Бот для Discord сервера"),
                        ClarificationOption("Slack", "slack", "Бот для Slack"),
                        ClarificationOption("Веб-сайт", "web", "Чат-бот для веб-сайта")
                    )
                )
            )
        }

        if (authPatterns.any { it.containsMatchIn(text) }) {
            clarifications.add(
                Clarification(
                    question = "Какой тип авторизации нужно реализовать?",
                    type = ClarificationType.BUTTONS,
                    options = listOf(
                        ClarificationOption("Basic Auth", "basic", "HTTP Basic Authentication"),
                        ClarificationOption("Bearer Token", "bearer", "JWT или OAuth2 токен"),
                        ClarificationOption("API Key", "apikey", "Ключ для API"),
                        ClarificationOption("OAuth2", "oauth2", "Полноценная интеграция через OAuth2")
                    )
                )
            )
        }

        if (databasePatterns.any { it.containsMatchIn(text) }) {
            clarifications.add(
                Clarification(
                    question = "Какую систему управления базами данных нужно использовать?",
                    type = ClarificationType.BUTTONS,
                    options = listOf(
                        ClarificationOption("PostgreSQL", "postgresql", "Мощная реляционная СУБД"),
                        ClarificationOption("MySQL", "mysql", "Популярная реляционная СУБД"),
                        ClarificationOption("MongoDB", "mongodb", "NoSQL база данных с документами"),
                        ClarificationOption("SQLite", "sqlite", "Легковесная встроенная СУБД"),
                        ClarificationOption("Redis", "redis", "Ключ-значения хранилище"),
                        ClarificationOption("DynamoDB", "dynamodb", "AWS NoSQL база данных")
                    )
                )
            )
        }

        if (trimmedText.endsWith("?") && !trimmedText.contains(Regex("\\?.*\\s+пожалуйста|помоги|сделай"))) {
            if (trimmedText.split(" ").size < 4) {
                clarifications.add(
                    Clarification(
                        question = "Не могли бы вы предоставить больше контекста к вашему вопросу?",
                        type = ClarificationType.TEXT,
                        options = emptyList()
                    )
                )
            }
        }

        return if (clarifications.isNotEmpty()) clarifications else null
    }
}
