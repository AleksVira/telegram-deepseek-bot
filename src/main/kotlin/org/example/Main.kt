package org.example

import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import io.github.oshai.kotlinlogging.KotlinLogging
import org.example.config.Config
import org.example.service.DeepSeekService
import org.example.service.TelegramBotService

private val logger = KotlinLogging.logger {}

fun main() = runBlocking {
    logger.info { "Starting Telegram DeepSeek Bot..." }

    try {
        val telegramBotToken = Config.telegramBotToken
        val deepSeekApiKey = Config.deepSeekApiKey

        logger.info { "Configuration loaded successfully" }

        val deepSeekService = DeepSeekService(deepSeekApiKey)
        val telegramBotService = TelegramBotService(telegramBotToken, deepSeekService)

        val shutdownHook = Thread {
            logger.info { "Shutdown signal received, stopping bot..." }
            telegramBotService.stop()
            runBlocking {
                deepSeekService.close()
            }
            logger.info { "Bot stopped gracefully" }
        }
        Runtime.getRuntime().addShutdownHook(shutdownHook)

        telegramBotService.start()
        logger.info { "Bot is now running. Press Ctrl+C to stop." }

        // Keep the main thread alive
        while (true) {
            Thread.sleep(Long.MAX_VALUE)
        }
    } catch (e: Exception) {
        logger.error(e) { "Failed to start bot" }
        throw e
    }
}