package com.tecsup.autocareparking.data.remote

import com.tecsup.autocareparking.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.net.SocketTimeoutException
import java.util.concurrent.TimeUnit

class OpenAiAssistantService(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .callTimeout(120, TimeUnit.SECONDS)
        .build()
) {
    private val mediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun generateReply(userPrompt: String, contextPrompt: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val apiKey = BuildConfig.OPENAI_API_KEY.trim()
            require(apiKey.isNotBlank()) { "Falta configurar OPENAI_API_KEY en local.properties" }

            val bodyJson = JSONObject()
                .put("model", BuildConfig.OPENAI_MODEL.trim())
                .put("instructions", contextPrompt)
                .put("input", userPrompt)
                .put("max_output_tokens", 800)
                .put("reasoning", JSONObject().put("effort", "minimal"))
                .put("text", JSONObject().put("verbosity", "low"))

            val request = Request.Builder()
                .url("https://api.openai.com/v1/responses")
                .addHeader("Authorization", "Bearer $apiKey")
                .addHeader("Content-Type", "application/json")
                .post(bodyJson.toString().toRequestBody(mediaType))
                .build()

            try {
                client.newCall(request).execute().use { response ->
                    val responseBody = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        throw IllegalStateException("OpenAI ${response.code}: ${responseBody.ifBlank { response.message }}")
                    }

                    val payload = JSONObject(responseBody)
                    extractText(payload)
                }
            } catch (error: SocketTimeoutException) {
                throw IllegalStateException("OpenAI tardo demasiado en responder. Revisa la conexion del emulador o intenta otra vez.")
            } catch (error: IOException) {
                throw IllegalStateException("No se pudo conectar con OpenAI desde la app. Revisa internet del emulador o permisos de red.")
            }
        }
    }

    private fun extractText(payload: JSONObject): String {
        payload.optString("output_text").takeIf { it.isNotBlank() }?.let { return it.trim() }

        if (payload.optString("status") == "incomplete") {
            val reason = payload.optJSONObject("incomplete_details")?.optString("reason").orEmpty()
            return "La respuesta quedo incompleta${if (reason.isNotBlank()) " por $reason" else ""}. Intenta preguntar de forma mas breve."
        }

        val output = payload.optJSONArray("output") ?: return "No se obtuvo respuesta del asistente."
        for (i in 0 until output.length()) {
            val item = output.optJSONObject(i) ?: continue
            if (item.optString("type") != "message") continue
            val content = item.optJSONArray("content") ?: continue
            for (j in 0 until content.length()) {
                val part = content.optJSONObject(j) ?: continue
                val text = part.optString("text").ifBlank { part.optString("output_text") }
                if (text.isNotBlank()) return text.trim()
            }
        }

        return "No se obtuvo respuesta del asistente."
    }
}
