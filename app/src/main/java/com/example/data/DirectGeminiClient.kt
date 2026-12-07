package com.example.data

import android.util.Log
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

private const val DIRECT_GEMINI_TAG = "DirectGeminiClient"
private const val FALLBACK_REST_MODEL = "gemini-4-hydrogen"

/**
 * Direct Gemini REST API fallback using OkHttp + BuildConfig.GEMINI_API_KEY.
 * Allows live Gemini tutoring and sandbox replies to work in local debug builds
 * even when Firebase App Check rejects an unregistered debug token or the user
 * chooses Local Mode without Google Sign-In.
 */
object DirectGeminiClient {

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(55, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    fun isConfigured(): Boolean {
        val key = BuildConfig.GEMINI_API_KEY.trim()
        return key.isNotEmpty() && key != "MY_GEMINI_API_KEY"
    }

    suspend fun generateText(
        modelId: String,
        systemInstruction: String,
        historyTurns: List<Pair<String, String>>,
        userPrompt: String,
        temperature: Float,
        topP: Float? = null,
        responseMimeType: String? = null,
        responseSchemaJson: JSONObject? = null
    ): Result<Pair<String, String>> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext Result.failure(
                IllegalStateException("GEMINI_API_KEY is not configured in .env.")
            )
        }

        val candidates = listOf(modelId.ifBlank { FALLBACK_REST_MODEL }, FALLBACK_REST_MODEL).distinct()
        var lastError: Throwable = IllegalStateException("Direct Gemini request failed.")

        for (candidateModel in candidates) {
            val attempt = executeSingleRequest(
                modelName = candidateModel,
                systemInstruction = systemInstruction,
                historyTurns = historyTurns,
                userPrompt = userPrompt,
                temperature = temperature,
                topP = topP,
                responseMimeType = responseMimeType,
                responseSchemaJson = responseSchemaJson
            )
            if (attempt.isSuccess) {
                return@withContext Result.success(attempt.getOrThrow() to candidateModel)
            }
            lastError = attempt.exceptionOrNull() ?: lastError
            val msg = lastError.message.orEmpty()
            // Only fall through to FALLBACK_REST_MODEL if the requested model name wasn't found/supported
            if (!msg.contains("HTTP 404") && !msg.contains("HTTP 400") && !msg.contains("not found", ignoreCase = true)) {
                break
            }
        }

        Result.failure(lastError)
    }

    private fun executeSingleRequest(
        modelName: String,
        systemInstruction: String,
        historyTurns: List<Pair<String, String>>,
        userPrompt: String,
        temperature: Float,
        topP: Float?,
        responseMimeType: String?,
        responseSchemaJson: JSONObject?
    ): Result<String> {
        return try {
            val contents = JSONArray()
            for ((role, text) in historyTurns) {
                contents.put(
                    JSONObject().apply {
                        put("role", if (role == "assistant" || role == "model") "model" else "user")
                        put("parts", JSONArray().put(JSONObject().put("text", text)))
                    }
                )
            }
            contents.put(
                JSONObject().apply {
                    put("role", "user")
                    put("parts", JSONArray().put(JSONObject().put("text", userPrompt)))
                }
            )

            val genConfig = JSONObject().apply {
                put("temperature", temperature.toDouble())
                if (topP != null) put("topP", topP.toDouble())
                if (!responseMimeType.isNullOrBlank()) put("responseMimeType", responseMimeType)
                if (responseSchemaJson != null) put("responseSchema", responseSchemaJson)
            }

            val payload = JSONObject().apply {
                if (systemInstruction.isNotBlank()) {
                    put(
                        "system_instruction",
                        JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemInstruction)))
                    )
                }
                put("contents", contents)
                put("generationConfig", genConfig)
            }

            val url = "https://generativelanguage.googleapis.com/v1beta/models/$modelName:generateContent"
            val request = Request.Builder()
                .url(url)
                .addHeader("x-goog-api-key", BuildConfig.GEMINI_API_KEY.trim())
                .addHeader("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()

            client.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val detail = rawBody.take(260)
                    Log.w(DIRECT_GEMINI_TAG, "Model $modelName returned HTTP ${response.code}: $detail")
                    return Result.failure(
                        IllegalStateException("Gemini API HTTP ${response.code}: $detail")
                    )
                }

                val root = JSONObject(rawBody)
                val firstCandidate = root.optJSONArray("candidates")?.optJSONObject(0)
                val parts = firstCandidate?.optJSONObject("content")?.optJSONArray("parts")
                val text = buildString {
                    if (parts != null) {
                        for (i in 0 until parts.length()) {
                            val partText = parts.optJSONObject(i)?.optString("text", "").orEmpty()
                            if (partText.isNotEmpty()) append(partText)
                        }
                    }
                }.trim()

                if (text.isEmpty()) {
                    Result.failure(IllegalStateException("Gemini API returned an empty response."))
                } else {
                    Result.success(text)
                }
            }
        } catch (e: Exception) {
            Log.e(DIRECT_GEMINI_TAG, "Direct Gemini call failed for $modelName", e)
            Result.failure(e)
        }
    }

    fun tutorLessonResponseSchemaJson(): JSONObject = JSONObject().apply {
        put("type", "OBJECT")
        put(
            "properties",
            JSONObject().apply {
                put("moduleNumber", JSONObject().put("type", "INTEGER"))
                put("moduleTitle", JSONObject().put("type", "STRING"))
                put(
                    "feedbackOnPreviousAnswer",
                    JSONObject().put("type", "STRING").put("nullable", true)
                )
                put("checkpointPassed", JSONObject().put("type", "BOOLEAN"))
                put("coreConcept", JSONObject().put("type", "STRING"))
                put(
                    "keyRules",
                    JSONObject().put("type", "ARRAY").put("items", JSONObject().put("type", "STRING"))
                )
                put("exampleScenario", JSONObject().put("type", "STRING"))
                put("checkpointPrompt", JSONObject().put("type", "STRING"))
            }
        )
        put(
            "required",
            JSONArray(
                listOf(
                    "moduleNumber",
                    "moduleTitle",
                    "checkpointPassed",
                    "coreConcept",
                    "keyRules",
                    "exampleScenario",
                    "checkpointPrompt"
                )
            )
        )
    }
}
