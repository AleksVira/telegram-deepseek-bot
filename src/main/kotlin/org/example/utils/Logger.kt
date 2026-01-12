package org.example.utils

import io.github.oshai.kotlinlogging.KLogger
import io.github.oshai.kotlinlogging.KotlinLogging

/**
 * Utility object for consistent logging across the application.
 * Provides a logger instance for each class using KotlinLogging.
 */
object Logger {
    inline fun <reified T> logger(): KLogger {
        return KotlinLogging.logger(T::class.qualifiedName ?: "Unknown")
    }
}
