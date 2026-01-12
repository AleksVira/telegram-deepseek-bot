package org.example.service

import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.engine.cio.*
import io.ktor.client.plugins.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.serialization.json.Json
import org.example.model.DeepSeekRequest
import org.example.model.DeepSeekResponse

class DeepSeekService(
    private val apiKey: String,
    private val baseUrl: String = "https://api.deepseek.com"
) {
    private val client = HttpClient(CIO) {
        install(ContentNegotiation) {
            json(Json {
                ignoreUnknownKeys = true
                prettyPrint = true
            })
        }
        defaultRequest {
            url("$baseUrl/chat/completions")
            header(HttpHeaders.Authorization, "Bearer $apiKey")
            contentType(ContentType.Application.Json)
        }
        install(HttpTimeout) {
            requestTimeoutMillis = 30000
            connectTimeoutMillis = 10000
            socketTimeoutMillis = 30000
        }
    }

    suspend fun ask(prompt: String): String {
        val request = DeepSeekRequest(
            messages = listOf(
                DeepSeekRequest.Message(
                    role = "user",
                    content = prompt
                )
            )
        )

        val response: DeepSeekResponse = client.post {
            setBody(request)
        }.body()

        return response.choices.firstOrNull()?.message?.content ?: "No response from DeepSeek"
    }

    suspend fun close() {
        client.close()
    }
}
