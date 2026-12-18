package com.example.letsgoapp.core.network

import java.net.SocketTimeoutException
import kotlin.coroutines.cancellation.CancellationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class ApiErrorMessageTest {
    @Test
    fun usesMessageFromServerErrorBody() {
        assertEquals(
            "Gudang tidak ditemukan",
            ApiErrorMessage.fromHttpResponse(
                statusCode = 404,
                errorBody = """{"message":"Gudang tidak ditemukan"}""",
                fallback = "Permintaan gagal"
            )
        )
    }

    @Test
    fun fallsBackWhenServerBodyIsMalformed() {
        assertEquals(
            "Permintaan gagal (HTTP 503)",
            ApiErrorMessage.fromHttpResponse(
                statusCode = 503,
                errorBody = "not-json",
                fallback = "Permintaan gagal"
            )
        )
    }

    @Test
    fun mapsTimeoutToActionableMessage() {
        assertEquals(
            "Waktu permintaan ke server habis. Coba lagi.",
            ApiErrorMessage.fromThrowable(SocketTimeoutException(), "Gagal memuat data")
        )
    }

    @Test
    fun rethrowsCoroutineCancellation() {
        val cancellation = CancellationException("screen left")

        try {
            ApiErrorMessage.fromThrowable(cancellation, "Gagal memuat data")
        } catch (error: CancellationException) {
            assertSame(cancellation, error)
            return
        }

        throw AssertionError("Cancellation must be rethrown")
    }
}
