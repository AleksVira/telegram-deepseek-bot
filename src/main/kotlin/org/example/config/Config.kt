package org.example.config

object Config {
    private const val TELEGRAM_BOT_TOKEN_ENV = "TELEGRAM_BOT_TOKEN"
    private const val DEEPSEEK_API_KEY_ENV = "DEEPSEEK_API_KEY"
    private const val DEEPSEEK_REQUEST_TIMEOUT_MS_ENV = "DEEPSEEK_REQUEST_TIMEOUT_MS"
    private const val DEEPSEEK_CONNECT_TIMEOUT_MS_ENV = "DEEPSEEK_CONNECT_TIMEOUT_MS"
    private const val DEEPSEEK_SOCKET_TIMEOUT_MS_ENV = "DEEPSEEK_SOCKET_TIMEOUT_MS"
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

    val deepSeekRequestTimeoutMs: Long by lazy {
        System.getenv(DEEPSEEK_REQUEST_TIMEOUT_MS_ENV)?.toLongOrNull()?.takeIf { it > 0 } ?: 120_000L
    }

    val deepSeekConnectTimeoutMs: Long by lazy {
        System.getenv(DEEPSEEK_CONNECT_TIMEOUT_MS_ENV)?.toLongOrNull()?.takeIf { it > 0 } ?: 10_000L
    }

    val deepSeekSocketTimeoutMs: Long by lazy {
        System.getenv(DEEPSEEK_SOCKET_TIMEOUT_MS_ENV)?.toLongOrNull()?.takeIf { it > 0 } ?: 120_000L
    }
}
