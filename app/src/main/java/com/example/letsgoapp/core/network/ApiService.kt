package com.example.letsgoapp.core.network

import android.content.Context
import android.util.Log
import com.example.letsgoapp.BuildConfig
import com.example.letsgoapp.core.cache.LocalCatalogCache
import com.example.letsgoapp.core.cache.ScreenSnapshotCache
import com.example.letsgoapp.core.constants.ApiConstants
import com.example.letsgoapp.data.remote.dto.*
import okhttp3.OkHttpClient
import okhttp3.Cache
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.*
import okhttp3.MultipartBody
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

interface ApiService {
    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): Response<LoginResponse>

    @GET("auth/me")
    suspend fun getCurrentSession(): Response<CurrentSessionResponse>

    @POST("auth/change-password")
    suspend fun changePassword(@Body request: ChangePasswordRequest): Response<ChangePasswordResponse>

    @POST("auth/provision-warehouse-officers")
    suspend fun provisionWarehouseOfficerAccounts(): Response<OfficerAccountProvisioningResponse>

    @POST("auth/reset-pending-warehouse-officer-passwords")
    suspend fun resetPendingWarehouseOfficerPasswords(): Response<OfficerAccountProvisioningResponse>

    @GET("notifications")
    suspend fun getNotifications(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 30
    ): Response<NotificationListResponse>

    @POST("notifications/{id}/read")
    suspend fun markNotificationRead(@Path("id") notificationId: String): Response<BasicApiResponse>

    @POST("notifications/devices")
    suspend fun registerNotificationDevice(
        @Body request: NotificationDeviceRequest
    ): Response<BasicApiResponse>

    @HTTP(method = "DELETE", path = "notifications/devices", hasBody = true)
    suspend fun removeNotificationDevice(
        @Body request: NotificationDeviceRequest
    ): Response<BasicApiResponse>

    @GET("items/{code}")
    suspend fun getItemByCode(
        @Path("code") code: String,
        @Query("warehouse_id") warehouseId: String? = null
    ): Response<ItemDetailResponse>

    @GET("items")
    suspend fun searchItems(
        @Query("q") query: String = "",
        @Query("category_id") categoryId: Int? = null,
        @Query("limit") limit: Int = 30,
        @Query("page") page: Int = 1
    ): Response<ItemListResponse>

    @POST("transactions/create")
    suspend fun createTransaction(
        @Body request: CreateTransactionRequest
    ): Response<TransactionResponse>

    @POST("opname/submit")
    suspend fun submitOpname(
        @Body request: SubmitOpnameRequest
    ): Response<OpnameResponse>

    @GET("master/dashboard-summary")
    suspend fun getDashboardSummary(
        @Query("warehouse_id") warehouseId: String? = null
    ): Response<DashboardSummaryResponse>

    @GET("transactions")
    suspend fun getTransactions(
        @Query("doc_type") docType: String? = null,
        @Query("status") status: String? = null,
        @Query("statuses") statuses: String? = null,
        @Query("warehouse_id") warehouseId: String? = null,
        @Query("limit") limit: Int = 20,
        @Query("page") page: Int = 1,
        @Query("start_date") startDate: String? = null,
        @Query("end_date") endDate: String? = null,
        @Query("q") query: String? = null,
        @Query("include_items") includeItems: Boolean = true
    ): Response<TransactionListResponse>

    @GET("transactions/{id}")
    suspend fun getTransactionDetail(
        @Path("id") transactionId: String,
        @Query("warehouse_id") warehouseId: String? = null
    ): Response<TransactionDetailResponse>

    @PATCH("transactions/{id}")
    suspend fun updateTransaction(
        @Path("id") transactionId: String,
        @Query("warehouse_id") warehouseId: String? = null,
        @Body request: Map<String, @JvmSuppressWildcards Any>
    ): Response<TransactionWorkflowResponse>

    @POST("transactions/{id}/cancel")
    suspend fun cancelTransaction(
        @Path("id") transactionId: String,
        @Query("warehouse_id") warehouseId: String? = null,
        @Body request: CancelTransactionRequest
    ): Response<TransactionWorkflowResponse>

    @POST("transactions/{id}/workflow")
    suspend fun advanceTransactionWorkflow(
        @Path("id") transactionId: String,
        @Query("warehouse_id") warehouseId: String? = null,
        @Body request: Map<String, @JvmSuppressWildcards Any>
    ): Response<TransactionWorkflowResponse>

    @POST("transactions/{id}/recipient-signing-link")
    suspend fun createRecipientSigningLink(
        @Path("id") transactionId: String,
        @Query("warehouse_id") warehouseId: String? = null,
        @Body request: RecipientSigningLinkRequest
    ): Response<RecipientSigningLinkResponse>

    @GET("transactions/{id}/qr")
    suspend fun getTransactionQr(
        @Path("id") transactionId: String,
        @Query("warehouse_id") warehouseId: String? = null
    ): Response<TransactionQrResponse>

    @Multipart
    @POST("transactions/{id}/photo")
    suspend fun uploadTransactionPhoto(
        @Path("id") transactionId: String,
        @Query("warehouse_id") warehouseId: String? = null,
        @Query("type") photoType: String? = null,
        @Part file: MultipartBody.Part
    ): Response<TransactionPhotoUploadResponse>

    @Multipart
    @POST("transactions/{id}/signatures/{stage}")
    suspend fun uploadTransactionSignature(
        @Path("id") transactionId: String,
        @Path("stage") stage: String,
        @Query("warehouse_id") warehouseId: String? = null,
        @Part file: MultipartBody.Part
    ): Response<TransactionPhotoUploadResponse>

    @POST("transactions/{id}/signatures/{stage}/confirm")
    suspend fun confirmTransactionSignature(
        @Path("id") transactionId: String,
        @Path("stage") stage: String,
        @Query("warehouse_id") warehouseId: String? = null
    ): Response<TransactionSignatureConfirmationResponse>

    @GET("transactions/export-xlsx")
    @Streaming
    suspend fun exportTransactionsXlsx(
        @Query("doc_type") docType: String? = null,
        @Query("warehouse_id") warehouseId: String? = null,
        @Query("start_date") startDate: String? = null,
        @Query("end_date") endDate: String? = null,
        @Query("q") query: String? = null
    ): Response<okhttp3.ResponseBody>

    // Backend hanya menerapkan filter warehouse_id dan q pada ekspor stok.
    // Parameter category_name dihapus agar UI tidak menampilkan filter yang
    // tidak berpengaruh terhadap berkas hasil unduhan.
    @GET("inventories/export-stock-xlsx")
    @Streaming
    suspend fun exportStockXlsx(
        @Query("warehouse_id") warehouseId: String? = null,
        @Query("q") query: String? = null
    ): Response<okhttp3.ResponseBody>

    @GET("inventories")
    suspend fun getInventories(
        @Query("warehouse_id") warehouseId: String? = null,
        @Query("q") query: String? = null,
        @Query("limit") limit: Int = 100,
        @Query("page") page: Int = 1
    ): Response<InventoryStockResponse>

    // Master Dropdown Endpoints
    @GET("master/warehouses")
    suspend fun getWarehouses(): Response<MasterWarehousesResponse>

    @GET("master/contracts")
    suspend fun getContracts(@Query("type") type: String? = null): Response<MasterContractsResponse>

    @GET("master/contracts/{id}/items")
    suspend fun getContractItems(@Path("id") contractId: String): Response<MasterContractItemsResponse>

    @GET("master/officers")
    suspend fun getOfficers(@Query("position") position: String? = null): Response<MasterOfficersResponse>

    @GET("master/tug10-signers")
    suspend fun getTug10Signers(@Query("warehouse_id") warehouseId: String): Response<MasterOfficersResponse>

    @GET("master/categories")
    suspend fun getCategories(): Response<MasterCategoriesResponse>

    @GET("master/functions-works")
    suspend fun getFunctionsWorks(): Response<MasterFunctionsWorksResponse>

    @GET("master/units")
    suspend fun getUnits(@Query("refresh") refresh: Boolean = false): Response<MasterUnitsResponse>

    @GET("master/vendors")
    suspend fun getVendors(): Response<MasterVendorsResponse>

    @GET("inventories/reorder-point")
    suspend fun getReorderPoint(
        @Query("warehouse_id") warehouseId: String? = null,
        @Query("q") query: String? = null,
        @Query("limit") limit: Int = 100
    ): Response<ReorderPointResponseDto>

    @GET("inventories/reorder-point/export-xlsx")
    @Streaming
    suspend fun exportReorderPointXlsx(
        @Query("warehouse_id") warehouseId: String? = null,
        @Query("q") query: String? = null
    ): Response<okhttp3.ResponseBody>

    @GET("master/monitoring-analytics")
    suspend fun getMonitoringAnalytics(
        @Query("warehouse_id") warehouseId: String? = null
    ): Response<MonitoringAnalyticsResponse>

    // Master Data Create Endpoints
    @POST("items/create")
    suspend fun createItem(@Body request: CreateItemRequest): Response<CreateItemResponse>

    @POST("master/units/create")
    suspend fun createUnit(@Body request: CreateUnitRequest): Response<CreateUnitResponse>

    @POST("master/vendors/create")
    suspend fun createVendor(@Body request: CreateVendorRequest): Response<CreateVendorResponse>
}

data class CancelTransactionRequest(
    @com.google.gson.annotations.SerializedName("reason") val reason: String
)

data class RecipientSigningLinkRequest(
    @com.google.gson.annotations.SerializedName("phone") val phone: String
)

object ApiClient {
    private const val HTTP_CACHE_SIZE_BYTES = 32L * 1024L * 1024L

    private val logging = HttpLoggingInterceptor().apply {
        level = if (BuildConfig.DEBUG) {
            HttpLoggingInterceptor.Level.BASIC
        } else {
            HttpLoggingInterceptor.Level.NONE
        }
    }

    @Volatile
    private var accessToken: String? = null

    @Volatile
    private var httpCache: Cache? = null

    fun initialize(context: Context) {
        if (httpCache != null) return
        synchronized(this) {
            if (httpCache == null) {
                httpCache = Cache(
                    File(context.applicationContext.cacheDir, "api_responses"),
                    HTTP_CACHE_SIZE_BYTES
                )
            }
        }
    }

    fun setAccessToken(token: String?) {
        val normalized = token?.takeIf(String::isNotBlank)
        val previous = accessToken
        accessToken = normalized
        if (normalized == null || (previous != null && previous != normalized)) {
            ScreenSnapshotCache.clear()
            LocalCatalogCache.clear()
            try {
                httpCache?.evictAll()
            } catch (error: IOException) {
                Log.w("LetsGoApiCache", "Cached API responses could not be evicted.", error)
            }
        }
    }

    private val okHttpClient: OkHttpClient by lazy {
        val cache = checkNotNull(httpCache) {
            "ApiClient.initialize(context) must be called before the first API request."
        }
        OkHttpClient.Builder()
            .cache(cache)
            .addInterceptor(logging)
            .addInterceptor { chain ->
                val startedAt = System.nanoTime()
                try {
                    val response = chain.proceed(chain.request())
                    if (BuildConfig.DEBUG) {
                        val elapsedMs = (System.nanoTime() - startedAt) / 1_000_000
                        android.util.Log.d(
                            "LetsGoApiTiming",
                            "${response.request.method} HTTP ${response.code} ${elapsedMs}ms"
                        )
                    }
                    response
                } catch (error: IOException) {
                    if (BuildConfig.DEBUG) {
                        val elapsedMs = (System.nanoTime() - startedAt) / 1_000_000
                        android.util.Log.w(
                            "LetsGoApiTiming",
                            "${chain.request().method} network failure after ${elapsedMs}ms"
                        )
                    }
                    throw error
                }
            }
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                accessToken?.let { token ->
                    request.header("Authorization", "Bearer $token")
                }
                val authorizedRequest = request.build()
                val response = chain.proceed(authorizedRequest)
                val path = authorizedRequest.url.encodedPath
                if (
                    response.isSuccessful &&
                    authorizedRequest.method != "GET" &&
                    (path.contains("/transactions") || path.contains("/inventories") ||
                        path.contains("/opname") || path.contains("/items"))
                ) {
                    ScreenSnapshotCache.clear()
                    if (path.contains("/items")) {
                        LocalCatalogCache.clear()
                    }
                }
                response
            }
            .connectTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    val apiService: ApiService by lazy {
        Retrofit.Builder()
            .baseUrl(ApiConstants.BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }
}
