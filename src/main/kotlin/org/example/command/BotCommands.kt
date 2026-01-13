package org.example.command

object BotCommands {
    const val START = "/start"
    const val STOP = "/stop"
    const val HELP = "/help"
    const val FORMAT = "/format"

    fun getDescription(command: String): String? = when (command) {
        START -> "Запуск бота"
        STOP -> "Остановить бота"
        HELP -> "Показать список доступных команд"
        FORMAT -> "Выбрать формат ответа (JSON/XML)"
        else -> null
    }

    fun getAllCommands(): List<Pair<String, String>> = listOf(
        START to (getDescription(START) ?: ""),
        HELP to (getDescription(HELP) ?: ""),
        FORMAT to (getDescription(FORMAT) ?: ""),
        STOP to (getDescription(STOP) ?: "")
    )

    fun getHelpText(): String = buildString {
        appendLine("Доступные команды:\n")
        getAllCommands().forEach { (cmd, desc) ->
            appendLine("$cmd - $desc")
        }
        appendLine("\nФормат ответа:")
        appendLine("- JSON: по умолчанию или укажите \"в формате JSON\" в запросе")
        appendLine("- XML: укажите \"в формате XML\" в запросе")
        appendLine("\nЕсли формат не указан, бот предложит выбрать его.")
    }

    fun isSystemCommand(command: String): Boolean = when (command.trim()) {
        START, STOP -> true
        else -> false
    }

    fun getSystemCommandResult(command: String): String = when (command.trim()) {
        START -> "Выполнена команда: Запуск бота"
        STOP -> "Выполнена команда: Остановить бота"
        else -> "Выполнена команда: $command"
    }
}
