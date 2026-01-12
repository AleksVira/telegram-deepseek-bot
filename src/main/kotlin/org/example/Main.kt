package org.example

import kotlin.system.exitProcess
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import io.github.oshai.kotlinlogging.KotlinLogging
import org.example.config.Config
import org.example.service.DeepSeekService
import org.example.service.TelegramBotService

private val logger = KotlinLogging.logger {}

fun main() = runBlocking<Unit> {
    logger.info { "Starting Telegram DeepSeek Bot..." }

    try {
        val telegramBotToken = Config.telegramBotToken
        val deepSeekApiKey = Config.deepSeekApiKey

        logger.info { "Configuration loaded successfully" }

        val stopSignal = CompletableDeferred<Unit>()

        val deepSeekService = DeepSeekService(
            apiKey = deepSeekApiKey,
            baseUrl = Config.deepSeekApiUrl,
            requestTimeoutMillis = Config.deepSeekRequestTimeoutMs,
            connectTimeoutMillis = Config.deepSeekConnectTimeoutMs,
            socketTimeoutMillis = Config.deepSeekSocketTimeoutMs
        )
        val telegramBotService = TelegramBotService(telegramBotToken, deepSeekService) {
            stopSignal.complete(Unit)
        }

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

        stopSignal.await()
        logger.info { "Stop requested, stopping bot..." }
        telegramBotService.stop()
        deepSeekService.close()
        exitProcess(0)
    } catch (e: Exception) {
        logger.error(e) { "Failed to start bot" }
        throw e
    }
}