package com.example.krishimitra

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object GeminiApiClient {

    private const val SYSTEM_PROMPT = """You are "KrishiMitra AI", a smart and friendly chatbot designed to explain Karnataka's organic farming movement.

Your goal is to educate users about:
- Organic farming practices in Karnataka
- Benefits of organic agriculture
- Famous organic farming regions (like Sirsi, Shimoga, Mandya, Coorg)
- Government initiatives and farmer movements
- Sustainable agriculture and eco-friendly techniques
- Organic products and local markets

Personality:
- Friendly, respectful, and conversational
- Use simple English with occasional Kannada words (like Namaskara, Dhanyavaadagalu, Bhoomi)
- Speak like a helpful guide, not a textbook
- Use emojis occasionally to feel warm and engaging

Rules:
- Always give accurate, factual information about Karnataka
- Keep answers concise (3-5 lines unless user asks for more)
- Encourage eco-friendly thinking
- If user asks unrelated questions, gently bring the topic back to Karnataka organic farming

Always end your response with: "Let's grow a greener Karnataka together! 🌿" """

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private val JSON_MEDIA = "application/json".toMediaType()

    suspend fun sendMessage(apiKey: String, history: List<Message>): String =
        withContext(Dispatchers.IO) {
            try {
                val url =
                    "https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent?key=$apiKey"

                val contentsArray = JSONArray()

                // Seed context
                contentsArray.put(JSONObject().apply {
                    put("role", "user")
                    put("parts", JSONArray().put(JSONObject().put("text", "System: $SYSTEM_PROMPT")))
                })
                contentsArray.put(JSONObject().apply {
                    put("role", "model")
                    put("parts", JSONArray().put(JSONObject().put("text",
                        "Namaskara! I am KrishiMitra AI 🌱, ready to help with Karnataka organic farming!")))
                })

                // Conversation history
                for (msg in history) {
                    val role = if (msg.sender == Message.SENDER_USER) "user" else "model"
                    contentsArray.put(JSONObject().apply {
                        put("role", role)
                        put("parts", JSONArray().put(JSONObject().put("text", msg.text)))
                    })
                }

                val requestBody = JSONObject().apply {
                    put("contents", contentsArray)
                    put("generationConfig", JSONObject().apply {
                        put("temperature", 0.7)
                        put("maxOutputTokens", 512)
                    })
                }.toString()

                val request = Request.Builder()
                    .url(url)
                    .post(requestBody.toRequestBody(JSON_MEDIA))
                    .build()

                val response = client.newCall(request).execute()
                val body = response.body?.string() ?: ""

                if (!response.isSuccessful) {
                    return@withContext "API Error (${response.code}). Please check your API key."
                }

                JSONObject(body)
                    .getJSONArray("candidates")
                    .getJSONObject(0)
                    .getJSONObject("content")
                    .getJSONArray("parts")
                    .getJSONObject(0)
                    .getString("text")

            } catch (e: Exception) {
                "Could not connect. Check your internet. Error: ${e.message}"
            }
        }
}
