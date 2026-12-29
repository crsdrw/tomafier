package com.tomafier.data.remote.dto

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

@Serializable
internal class ChatRequest(
    val model: String,
    val messages: List<ChatMessage>,
    @SerialName("response_format") val responseFormat: ChatResponseFormat,
    val provider: ChatProvider,
    val plugins: List<ChatPlugin>,
    @SerialName("max_completion_tokens") val maxCompletionTokens: Int,
) {
    @EncodeDefault val stream: Boolean = false
}

@Serializable internal class ChatMessage(val role: String, val content: String)

@Serializable
internal class ChatResponseFormat(
    val type: String,
    @SerialName("json_schema") val schema: ChatSchema,
)

@Serializable
internal class ChatSchema(val name: String, val strict: Boolean, val schema: JsonObject)

@Serializable
internal class ChatProvider(@SerialName("require_parameters") val requireParameters: Boolean)

@Serializable internal class ChatPlugin(val id: String)

@Serializable internal class ChatResponse(val choices: List<ChatChoice> = emptyList())

@Serializable
internal class ChatChoice(
    val message: ChatAnswer,
    @SerialName("finish_reason") val finishReason: String?,
)

@Serializable internal class ChatAnswer(val content: String? = null)

@Serializable internal class ExtractedTitles(val items: List<ExtractedTitle>)

@Serializable internal data class ExtractedTitle(val title: String, val year: Int?)
