package org.example.utils

object TagExtractor {
    private val commonKeywords = listOf(
        "bug", "fix", "feature", "refactor", "test", "docs", "config",
        "api", "database", "ui", "auth", "security", "performance",
        "kotlin", "java", "gradle", "ktor", "telegram", "bot",
        "json", "xml", "http", "rest", "websocket", "async",
        "error", "warning", "info", "debug", "log"
    )

    fun extractFromText(text: String): List<String> {
        val tags = mutableSetOf<String>()
        
        commonKeywords.forEach { keyword ->
            if (text.contains(keyword, ignoreCase = true)) {
                tags.add(keyword.lowercase())
            }
        }
        
        val hashTagPattern = "#\\w+".toRegex()
        val hashTags = hashTagPattern.findAll(text).map { it.value.drop(1).lowercase() }.toList()
        tags.addAll(hashTags)
        
        val codePattern = "`([^`]+)`".toRegex()
        val codeWords = codePattern.findAll(text).map { it.value }.toList()
        codeWords.forEach { code ->
            val words = code.drop(1).dropLast(1).split(Regex("[\\s\\[\\](){},.;]"))
            words.forEach { word ->
                if (word.length > 2 && word.all { it.isLetterOrDigit() }) {
                    tags.add(word.lowercase())
                }
            }
        }
        
        return tags.toList().sorted()
    }
}
