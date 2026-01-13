package org.example.service

import com.github.pemistahl.lingua.api.LanguageDetector
import com.github.pemistahl.lingua.api.LanguageDetectorBuilder
import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.engine.cio.*
import io.ktor.client.features.*
import io.ktor.client.features.json.*
import io.ktor.client.features.json.serializer.*
import io.ktor.client.request.*
import io.ktor.http.*
import kotlinx.serialization.json.Json
import org.example.model.DeepSeekRequest
import org.example.model.DeepSeekResponse
import org.example.utils.TagExtractor
import java.text.SimpleDateFormat
import java.util.*

data class DeepSeekResult(
    val content: String,
    val createdTimestamp: Long,
    val formattedTime: String,
    val detectedLanguage: String,
    val mainTopic: String?,
    val tags: List<String>
)

class DeepSeekService(
    private val apiKey: String,
    private val baseUrl: String = "https://api.deepseek.com",
    private val requestTimeoutMillis: Long = 120_000,
    private val connectTimeoutMillis: Long = 10_000,
    private val socketTimeoutMillis: Long = 120_000
) {
    private val json = Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    private val client = HttpClient(CIO) {
        install(JsonFeature) {
            serializer = KotlinxSerializer(json)
        }
        defaultRequest {
            url("$baseUrl/chat/completions")
            header(HttpHeaders.Authorization, "Bearer $apiKey")
            contentType(ContentType.Application.Json)
        }
        install(HttpTimeout) {
            this.requestTimeoutMillis = this@DeepSeekService.requestTimeoutMillis
            this.connectTimeoutMillis = this@DeepSeekService.connectTimeoutMillis
            this.socketTimeoutMillis = this@DeepSeekService.socketTimeoutMillis
        }
    }

    private val languageDetector by lazy {
        LanguageDetectorBuilder.fromAllLanguages().build()
    }

    private fun formatTimestamp(timestamp: Long): String {
        val sdf = SimpleDateFormat("HH:mm dd.MM.yyyy", Locale.getDefault())
        sdf.timeZone = TimeZone.getDefault()
        return sdf.format(Date(timestamp * 1000))
    }

    private suspend fun extractTopic(text: String): String? {
        return try {
            val topicPrompt = """
                Извлеки главную тему или заголовок из следующего текста.
                Верни только тему/заголовок одной строкой без дополнительных пояснений.
                
                Текст: $text
            """.trimIndent()
            
            val request = DeepSeekRequest(
                model = "deepseek-chat",
                messages = listOf(
                    DeepSeekRequest.Message(
                        role = "user",
                        content = topicPrompt
                    )
                )
            )
            
            val response: DeepSeekResponse = client.post<DeepSeekResponse> {
                body = request
            }
            
            val topic = response.choices.firstOrNull()?.message?.content?.trim()
            if (topic.isNullOrEmpty() || topic.length > 200) null else topic
        } catch (e: Exception) {
            null
        }
    }

    suspend fun ask(prompt: String): String {
        val enhancedPrompt = buildString {
            append(prompt)
            append("\n\n")
            append("Please provide relevant tags/keywords for your response. ")
            append("Format: at the end of your response, add a line with 'Tags: tag1, tag2, tag3' ")
            append("with the most relevant keywords (e.g., bug fix, api, database, kotlin, etc.).")
        }

        val request = DeepSeekRequest(
            model = "deepseek-chat",
            messages = listOf(
                DeepSeekRequest.Message(
                    role = "user",
                    content = enhancedPrompt
                )
            )
        )

        val response: DeepSeekResponse = client.post<DeepSeekResponse> {
            body = request
        }

        return response.choices.firstOrNull()?.message?.content ?: "No response from DeepSeek"
    }

    suspend fun askWithMetadata(prompt: String): DeepSeekResult {
        val enhancedPrompt = buildString {
            append(prompt)
            append("\n\n")
            append("Please provide relevant tags/keywords for your response. ")
            append("Format: at the end of your response, add a line with 'Tags: tag1, tag2, tag3' ")
            append("with the most relevant keywords (e.g., bug fix, api, database, kotlin, etc.).")
        }

        val request = DeepSeekRequest(
            model = "deepseek-chat",
            messages = listOf(
                DeepSeekRequest.Message(
                    role = "user",
                    content = enhancedPrompt
                )
            )
        )

        val response: DeepSeekResponse = client.post<DeepSeekResponse> {
            body = request
        }

        val rawContent = response.choices.firstOrNull()?.message?.content ?: "No response from DeepSeek"
        val createdTimestamp = response.created
        val formattedTime = formatTimestamp(createdTimestamp)
        
        // Extract tags and clean content
        val (cleanedContent, tags) = extractTagsAndCleanResponse(rawContent)
        
        // Detect language
        val detectedLanguage = try {
            if (cleanedContent.length > 10) {
                val detected = languageDetector.detectLanguageOf(cleanedContent)
                detected.name
            } else {
                "Unknown"
            }
        } catch (e: Exception) {
            "Unknown"
        }
        
        // Extract main topic
        val mainTopic = extractTopic(cleanedContent)
        
        return DeepSeekResult(
            content = cleanedContent,
            createdTimestamp = createdTimestamp,
            formattedTime = formattedTime,
            detectedLanguage = detectedLanguage,
            mainTopic = mainTopic,
            tags = tags
        )
    }

    fun extractTagsAndCleanResponse(response: String): Pair<String, List<String>> {
        return try {
            val tagsPattern = """Tags?:\s*(.+)""".toRegex(RegexOption.IGNORE_CASE)
            val lines = response.lines()
            val tagsLineIndex = lines.indexOfFirst { it.contains(tagsPattern) }
            
            if (tagsLineIndex != -1) {
                val tagsLine = lines[tagsLineIndex]
                val match = tagsPattern.find(tagsLine)
                val tags = if (match != null) {
                    val tagsText = match.groupValues[1]
                    tagsText.split(",", ";")
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                        .map { it.lowercase() }
                } else {
                    emptyList()
                }
                
                val cleanedLines = lines.filterIndexed { index, _ -> index != tagsLineIndex }
                val cleanedResponse = cleanedLines.joinToString("\n").trim()
                Pair(cleanedResponse, tags)
            } else {
                Pair(response, TagExtractor.extractFromText(response))
            }
        } catch (e: Exception) {
            Pair(response, TagExtractor.extractFromText(response))
        }
    }
    
    // Deprecated, use extractTagsAndCleanResponse instead
    @Deprecated("Use extractTagsAndCleanResponse which returns cleaned response and tags")
    fun extractTags(response: String): List<String> {
        return extractTagsAndCleanResponse(response).second
    }

    suspend fun close() {
        client.close()
    }
}
