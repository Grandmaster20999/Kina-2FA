package com.example.data

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit

object GeminiService {
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private const val PRIMARY_MODEL = "gemini-4-hydrogen"
    private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
    private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models"

    suspend fun generateSteps(
        title: String,
        description: String,
        dueDate: String
    ): Result<List<MicroTask>> = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isBlank() || apiKey == "MY_GEMINI_API_KEY") {
            return@withContext Result.failure(
                IllegalArgumentException("API Key de Gemini no configurada o inválida. Configura GEMINI_API_KEY en tu entorno o archivo .env.")
            )
        }

        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }.format(Calendar.getInstance().time)

        val prompt = buildString {
            append("Actúa como un experto en productividad y diseño instruccional anti-procrastinación. ")
            append("Título de la tarea: $title. ")
            append("Descripción detallada: $description. ")
            append("Fecha de hoy: $today. ")
            append("Fecha límite: $dueDate. ")
            append("Divide esta entrega en un plan de acción de entre 4 y 6 micro-tareas prácticas de 10 a 20 minutos cada una, redactadas en español. ")
            append("Reglas estrictas: ")
            append("1. El primer paso debe ser un paso de arranque de muy baja fricción (ej. abrir el documento, anotar ideas sueltas o leer la introducción) para vencer la procrastinación. ")
            append("2. Cada paso debe tener un título claro y concreto ('titulo') y una fecha sugerida ('fechaSugerida' en formato YYYY-MM-DD). ")
            append("3. Las fechas sugeridas deben estar distribuidas de forma equilibrada y lógica entre $today y $dueDate.")
        }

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
            put("generationConfig", JSONObject().apply {
                put("responseMimeType", "application/json")
                put("responseSchema", JSONObject().apply {
                    put("type", "OBJECT")
                    put("properties", JSONObject().apply {
                        put("pasos", JSONObject().apply {
                            put("type", "ARRAY")
                            put("items", JSONObject().apply {
                                put("type", "OBJECT")
                                put("properties", JSONObject().apply {
                                    put("titulo", JSONObject().apply { put("type", "STRING") })
                                    put("fechaSugerida", JSONObject().apply { put("type", "STRING") })
                                })
                                put("required", JSONArray().apply {
                                    put("titulo")
                                    put("fechaSugerida")
                                })
                            })
                        })
                    })
                    put("required", JSONArray().apply {
                        put("pasos")
                    })
                })
            })
        }

        val body = requestBodyJson.toString().toRequestBody("application/json; charset=utf-8".toMediaType())

        val result = executeRequest(PRIMARY_MODEL, body, apiKey, today, dueDate)
        if (result.isFailure) {
            val exception = result.exceptionOrNull()
            val message = exception?.message.orEmpty()
            val isTemporary = message.contains("429") ||
                message.contains("503") ||
                message.contains("504") ||
                message.contains("timeout", ignoreCase = true) ||
                exception is IOException

            if (isTemporary) {
                return@withContext executeRequest(FALLBACK_MODEL, body, apiKey, today, dueDate)
            }
        }
        return@withContext result
    }

    private fun executeRequest(
        model: String,
        body: okhttp3.RequestBody,
        apiKey: String,
        todayStr: String,
        dueDateStr: String
    ): Result<List<MicroTask>> {
        val url = "$BASE_URL/$model:generateContent"
        val request = Request.Builder()
            .url(url)
            .header("x-goog-api-key", apiKey)
            .post(body)
            .build()

        return try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val code = response.code
                    val translatedMessage = when (code) {
                        401, 403 -> "API Key de Gemini inválida o no autorizada."
                        429 -> "Se ha excedido el límite de cuota de la API de Gemini. Inténtalo más tarde."
                        503, 504 -> "Error temporal en el servicio de IA. Inténtalo nuevamente."
                        else -> "Error en el servidor de IA (Código $code)."
                    }
                    return Result.failure(IOException(translatedMessage))
                }

                val responseString = response.body?.string() ?: return Result.failure(IOException("Respuesta vacía del servidor."))
                parseGeminiResponse(responseString, todayStr, dueDateStr)
            }
        } catch (e: IOException) {
            Result.failure(IOException("Sin conexión a internet o tiempo de espera agotado. Verifica tu red.", e))
        } catch (e: Exception) {
            Result.failure(Exception("Error al procesar la respuesta de la IA: ${e.localizedMessage}", e))
        }
    }

    private fun parseGeminiResponse(jsonStr: String, todayStr: String, dueDateStr: String): Result<List<MicroTask>> {
        return try {
            val root = JSONObject(jsonStr)
            val candidates = root.optJSONArray("candidates") ?: return Result.failure(Exception("Estructura de respuesta inválida."))
            if (candidates.length() == 0) return Result.failure(Exception("No se generaron candidatos de IA."))
            val candidate = candidates.getJSONObject(0)
            val content = candidate.optJSONObject("content") ?: return Result.failure(Exception("Estructura inválida."))
            val parts = content.optJSONArray("parts") ?: return Result.failure(Exception("Estructura inválida."))
            if (parts.length() == 0) return Result.failure(Exception("Sin partes en la respuesta."))
            val text = parts.getJSONObject(0).optString("text", "")
            if (text.isBlank()) return Result.failure(Exception("Texto vacío en la respuesta de IA."))

            val parsedJson = JSONObject(text)
            val pasosArray = parsedJson.optJSONArray("pasos") ?: return Result.failure(Exception("El JSON no contiene la lista 'pasos'."))

            val tasks = mutableListOf<MicroTask>()

            for (i in 0 until pasosArray.length()) {
                val pasoObj = pasosArray.getJSONObject(i)
                val titulo = pasoObj.optString("titulo", "").trim()
                val fechaSugerida = pasoObj.optString("fechaSugerida", "").trim()
                if (titulo.isNotEmpty()) {
                    val clampedDate = clampDate(fechaSugerida, todayStr, dueDateStr)
                    tasks.add(
                        MicroTask(
                            id = UUID.randomUUID().toString(),
                            titulo = titulo,
                            completada = false,
                            fechaSugerida = clampedDate
                        )
                    )
                }
            }

            if (tasks.isEmpty()) {
                Result.failure(Exception("La IA no generó micro-tareas válidas."))
            } else {
                Result.success(tasks)
            }
        } catch (e: Exception) {
            Result.failure(Exception("Error al parsear el JSON de pasos: ${e.localizedMessage}", e))
        }
    }

    private fun clampDate(dateStr: String, todayStr: String, dueDateStr: String): String {
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
            val parsed = sdf.parse(dateStr) ?: return todayStr
            val today = sdf.parse(todayStr) ?: return todayStr
            val due = sdf.parse(dueDateStr) ?: today

            if (parsed.before(today)) {
                todayStr
            } else if (parsed.after(due)) {
                dueDateStr
            } else {
                dateStr
            }
        } catch (_: Exception) {
            todayStr
        }
    }
}
