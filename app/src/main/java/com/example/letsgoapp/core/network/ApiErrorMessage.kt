package com.example.letsgoapp.core.network

import com.google.gson.JsonParseException
import com.google.gson.JsonParser
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import kotlin.coroutines.cancellation.CancellationException

object ApiErrorMessage {
    fun fromHttpResponse(statusCode: Int, errorBody: String?, fallback: String): String {
        val serverMessage = errorBody
            ?.takeIf(String::isNotBlank)
            ?.let(::parseServerMessage)

        return serverMessage
            ?: if (statusCode in 200..299) fallback
            else "$fallback (HTTP $statusCode)"
    }

    fun fromThrowable(error: Throwable, fallback: String): String = when (error) {
        is CancellationException -> throw error
        is SocketTimeoutException -> "Waktu permintaan ke server habis. Coba lagi."
        is UnknownHostException -> "Server tidak dapat dijangkau. Periksa koneksi internet."
        is IOException -> "Koneksi ke server gagal. Periksa jaringan lalu coba lagi."
        else -> fallback
    }

    private fun parseServerMessage(errorBody: String): String? {
        val json = try {
            JsonParser.parseString(errorBody)
        } catch (_: JsonParseException) {
            return null
        }
        if (!json.isJsonObject) return null

        return listOf("message", "error")
            .asSequence()
            .mapNotNull { key -> json.asJsonObject.get(key) }
            .firstNotNullOfOrNull { value ->
                value.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }
                    ?.asString
                    ?.trim()
                    ?.takeIf(String::isNotEmpty)
            }
    }
}
