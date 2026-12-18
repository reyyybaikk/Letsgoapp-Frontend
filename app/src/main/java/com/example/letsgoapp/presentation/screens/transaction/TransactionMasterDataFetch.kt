package com.example.letsgoapp.presentation.screens.transaction

import android.util.Log
import com.example.letsgoapp.core.network.ApiClient
import com.example.letsgoapp.core.network.ApiErrorMessage
import com.example.letsgoapp.data.remote.dto.UnitItemDto
import kotlinx.coroutines.CancellationException
import retrofit2.Response

internal suspend fun <T> fetchMasterData(
    endpoint: String,
    request: suspend () -> Response<T>
): Response<T>? {
    return try {
        request().also { response ->
            if (!response.isSuccessful) {
                Log.w("TugMasterData", "$endpoint returned HTTP ${response.code()}")
            }
        }
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        Log.w("TugMasterData", "Failed to fetch $endpoint", error)
        null
    }
}

internal sealed class OperationalUnitsFetchResult {
    data class Loaded(val units: List<UnitItemDto>) : OperationalUnitsFetchResult()
    data class Failed(val message: String) : OperationalUnitsFetchResult()
}

internal suspend fun fetchOperationalUnitsFresh(): OperationalUnitsFetchResult {
    val response = fetchMasterData("operational units") {
        ApiClient.apiService.getUnits(refresh = true)
    } ?: return OperationalUnitsFetchResult.Failed(
        "Unit operasional gagal dimuat. Periksa koneksi lalu coba lagi."
    )
    val body = response.body()
    if (response.isSuccessful && body?.success == true) {
        return OperationalUnitsFetchResult.Loaded(body.units)
    }

    val message = body?.message?.takeIf(String::isNotBlank)
        ?: ApiErrorMessage.fromHttpResponse(
            response.code(),
            response.errorBody()?.string(),
            "Unit operasional belum dapat dimuat."
        )
    return OperationalUnitsFetchResult.Failed(message)
}
