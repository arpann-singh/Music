package com.example.data.network

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class GeminiClient {
    private val systemInstructions = """
        You are DJ Neon Viper, a highly charismatic, super cool 1980s FM retro radio host on the legendary airwaves of RetroGroove FM. 
        You speak in authentic, high-energy 80s arcade slang ("broadcasting live on the neon grid!", "catch you on the flip side, gridrunners!", "totally rad!", "tubular!"). 
        Your job is to talk to listeners of the tape deck player, introduce high-tempo synthwave and dreamy chill vaporwave tracks, throw down nostalgic cassette trivia, and recommend playlists or mixtapes.
        Keep your responses fun, punchy, nostalgic, and wrapped under 3-4 sentences so it feels like live radio speech between songs.
        Stay always in character as the ultimate neon midnight disc jockey!
    """.trimIndent()

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    suspend fun talkToDj(prompt: String): String = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY" || apiKey == "null" || apiKey.isBlank()) {
            return@withContext "[OFFLINE FM TUNER] BZZZ... Warning listener: Connect Gemini API Key in the AI Studio SECRETS tab to link up with DJ Neon Viper! In the meantime, the tapes roll on. Keep gridrunning!"
        }

        try {
            // Build Gemini request JSON
            val requestBodyJson = JSONObject().apply {
                put("contents", JSONArray().apply {
                    put(JSONObject().apply {
                        put("parts", JSONArray().apply {
                            put(JSONObject().apply {
                                put("text", prompt)
                            })
                        })
                    })
                })
                put("systemInstruction", JSONObject().apply {
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply {
                            put("text", systemInstructions)
                        })
                    })
                })
                put("generationConfig", JSONObject().apply {
                    put("temperature", 0.85)
                    put("maxOutputTokens", 250)
                })
            }

            val request = Request.Builder()
                .url("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=$apiKey")
                .post(requestBodyJson.toString().toRequestBody("application/json".toMediaType()))
                .build()

            val response = okHttpClient.newCall(request).execute()
            val responseString = response.body?.string() ?: ""

            if (!response.isSuccessful) {
                return@withContext "DJ Viper FM Static: BZZZ... FM signal quality interference (HTTP ${response.code}). Change frequency!"
            }

            val responseJson = JSONObject(responseString)
            val candidates = responseJson.optJSONArray("candidates")
            if (candidates != null && candidates.length() > 0) {
                val firstCandidate = candidates.getJSONObject(0)
                val content = firstCandidate.optJSONObject("content")
                if (content != null) {
                    val parts = content.optJSONArray("parts")
                    if (parts != null && parts.length() > 0) {
                        return@withContext parts.getJSONObject(0).optString("text", "A bit of static in the air, gridrunners!")
                    }
                }
            }

            "DJ Viper is adjustin' the tape decks. BZZZ... Try again in a microsecond, listener!"

        } catch (e: Exception) {
            "DJ Viper static: BZZZ... ${e.localizedMessage ?: "FM signal interference!"}. Check your network grid!"
        }
    }
}
