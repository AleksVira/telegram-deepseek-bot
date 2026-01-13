package org.example.model

data class BotResponse(
    val status: String,
    val task: String,
    val result: String,
    val tags: List<String> = emptyList(),
    val assumptions: List<String> = emptyList(),
    val questions: List<Clarification> = emptyList(),
    val plan: List<String> = emptyList(),
    val changes: List<Change> = emptyList(),
    val commands: List<Command> = emptyList(),
    val validation: Validation = Validation(),
    val nextSteps: List<String> = emptyList(),
    val responseTime: String = "",
    val detectedLanguage: String = "",
    val mainTopic: String? = null
) {
    companion object {
        fun success(
            result: String, 
            task: String,
            responseTime: String = "",
            detectedLanguage: String = "",
            mainTopic: String? = null
        ): BotResponse {
            return BotResponse(
                status = "success",
                task = task,
                result = result,
                responseTime = responseTime,
                detectedLanguage = detectedLanguage,
                mainTopic = mainTopic
            )
        }

        fun error(
            message: String,
            responseTime: String = "",
            detectedLanguage: String = "",
            mainTopic: String? = null
        ): BotResponse {
            return BotResponse(
                status = "error",
                task = "Error",
                result = message,
                responseTime = responseTime,
                detectedLanguage = detectedLanguage,
                mainTopic = mainTopic
            )
        }

        fun needsClarification(
            questions: List<Clarification>,
            responseTime: String = "",
            detectedLanguage: String = "",
            mainTopic: String? = null
        ): BotResponse {
            return BotResponse(
                status = "needs_clarification",
                task = "Clarification needed",
                result = "Please provide clarification",
                questions = questions,
                responseTime = responseTime,
                detectedLanguage = detectedLanguage,
                mainTopic = mainTopic
            )
        }
    }
}

data class Change(
    val file: String,
    val type: String,
    val summary: String
)

data class Command(
    val cmd: String,
    val purpose: String,
    val result: String
)

data class Validation(
    val ran: Boolean = false,
    val summary: String = ""
)
