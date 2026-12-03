package com.smartkeyboard.groq.ai

data class Message(val role: String, val content: String)

data class ChatRequest(
    val model: String,
    val messages: List<Message>,
    val stream: Boolean = true,
    val temperature: Double = 0.6
)

data class ChatChunk(val choices: List<Choice>? = null)
data class Choice(val delta: Delta? = null)
data class Delta(val content: String? = null)

data class SimpleChatResponse(val choices: List<SimpleChoice>? = null)
data class SimpleChoice(val message: Message? = null)

data class ModelList(val data: List<GroqModelInfo>? = null)
data class GroqModelInfo(val id: String)
