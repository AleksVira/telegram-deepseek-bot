package org.example.manager

import io.github.oshai.kotlinlogging.KotlinLogging
import org.example.model.Clarification

private val logger = KotlinLogging.logger {}

class ChatStateManager {
    private val chatFormats = mutableMapOf<Long, String>()
    private val pendingMessages = mutableMapOf<Long, String>()
    private val formatSetByUser = mutableSetOf<Long>()
    private val pendingClarifications = mutableMapOf<Long, List<Clarification>>()
    private val clarificationAnswers = mutableMapOf<Long, MutableList<String>>()

    fun getFormat(chatId: Long): String {
        return chatFormats.getOrDefault(chatId, "json")
    }
    
    fun hasFormatSet(chatId: Long): Boolean {
        return formatSetByUser.contains(chatId)
    }

    fun setFormat(chatId: Long, format: String) {
        chatFormats[chatId] = format
        formatSetByUser.add(chatId)
        logger.info { "Format for chat $chatId set to $format" }
    }

    fun setPendingMessage(chatId: Long, message: String) {
        pendingMessages[chatId] = message
    }

    fun getPendingMessage(chatId: Long): String? {
        return pendingMessages.remove(chatId)
    }

    fun removeChat(chatId: Long) {
        chatFormats.remove(chatId)
        pendingMessages.remove(chatId)
        formatSetByUser.remove(chatId)
        pendingClarifications.remove(chatId)
        clarificationAnswers.remove(chatId)
        logger.info { "Removed format for chat $chatId" }
    }

    fun setPendingClarifications(chatId: Long, clarifications: List<Clarification>) {
        pendingClarifications[chatId] = clarifications
        clarificationAnswers[chatId] = mutableListOf()
    }

    fun getPendingClarifications(chatId: Long): List<Clarification>? {
        return pendingClarifications[chatId]
    }

    fun addClarificationAnswer(chatId: Long, answer: String) {
        clarificationAnswers.getOrPut(chatId) { mutableListOf() }.add(answer)
    }

    fun getClarificationAnswers(chatId: Long): List<String> {
        return clarificationAnswers[chatId] ?: emptyList()
    }

    fun clearClarificationState(chatId: Long) {
        pendingClarifications.remove(chatId)
        clarificationAnswers.remove(chatId)
    }
}
