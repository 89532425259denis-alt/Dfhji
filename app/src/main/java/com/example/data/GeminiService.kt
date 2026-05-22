package com.example.data

import com.squareup.moshi.JsonClass
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class GeminiRequest(
    val contents: List<ContentPart>
)

@JsonClass(generateAdapter = true)
data class ContentPart(
    val parts: List<TextPart>
)

@JsonClass(generateAdapter = true)
data class TextPart(
    val text: String
)

@JsonClass(generateAdapter = true)
data class GeminiResponse(
    val candidates: List<Candidate>? = null
)

@JsonClass(generateAdapter = true)
data class Candidate(
    val content: ContentPart? = null
)

interface GeminiApi {
    @POST("v1beta/models/gemini-1.5-flash:generateContent")
    suspend fun generateContent(
        @Query("key") apiKey: String,
        @Body body: GeminiRequest
    ): GeminiResponse
}

object GeminiService {
    private val moshi = SupabaseClient.getMoshi()
    
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private val api: GeminiApi = Retrofit.Builder()
        .baseUrl("https://generativelanguage.googleapis.com/")
        .client(client)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(GeminiApi::class.java)

    suspend fun getAIResponse(prompt: String, apiKey: String): String {
        if (apiKey.isBlank() || apiKey == "MY_GEMINI_API_KEY") {
            return "🤖 Ошибка: API Ключ Gemini не настроен. Пожалуйста, добавьте его в секреты AI Studio!"
        }
        return try {
            val request = GeminiRequest(
                contents = listOf(
                    ContentPart(
                        parts = listOf(
                            TextPart(
                                text = "Ты умный школьный помощник DEVO+ai. Отвечай кратко, дружелюбно, на русском языке.\n\nЗапрос: $prompt"
                            )
                        )
                    )
                )
            )
            val response = api.generateContent(apiKey, request)
            response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                ?: "🤖 Извините, я не смог сформулировать ответ в данный момент."
        } catch (e: Exception) {
            e.printStackTrace()
            "🤖 Ошибка при разговоре с сервером AI: ${e.localizedMessage}"
        }
    }
}
