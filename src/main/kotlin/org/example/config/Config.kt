package org.example.config

object Config {
    private const val TELEGRAM_BOT_TOKEN_ENV = "TELEGRAM_BOT_TOKEN"
    private const val DEEPSEEK_API_KEY_ENV = "DEEPSEEK_API_KEY"
    private const val DEEPSEEK_API_URL = "https://api.deepseek.com"

    val telegramBotToken: String by lazy {
        System.getenv(TELEGRAM_BOT_TOKEN_ENV) ?: throw IllegalStateException(
            "Environment variable $TELEGRAM_BOT_TOKEN_ENV is not set. Please set it before running the bot."
        )
    }

    val deepSeekApiKey: String by lazy {
        System.getenv(DEEPSEEK_API_KEY_ENV) ?: throw IllegalStateException(
            "Environment variable $DEEPSEEK_API_KEY_ENV is not set. Please set it before running the bot."
        )
    }

    val deepSeekApiUrl: String = DEEPSEEK_API_URL
}
