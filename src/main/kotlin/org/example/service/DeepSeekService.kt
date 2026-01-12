package org.example.service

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

    suspend fun ask(prompt: String): String {
        val request = DeepSeekRequest(
            model = "deepseek-chat",
            messages = listOf(
                DeepSeekRequest.Message(
                    role = "user",
                    content = prompt
                )
            )
        )

        val response: DeepSeekResponse = client.post<DeepSeekResponse> {
            body = request
        }

        return response.choices.firstOrNull()?.message?.content ?: "No response from DeepSeek"
    }

    suspend fun close() {
        client.close()
    }
}
