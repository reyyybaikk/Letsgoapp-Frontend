package com.example.letsgoapp.data.remote.dto

import com.google.gson.annotations.SerializedName

data class NotificationListResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("notifications") val notifications: List<NotificationDto> = emptyList(),
    @SerializedName("unread_count") val unreadCount: Int? = null
)

data class NotificationDto(
    @SerializedName("id") val id: String,
    @SerializedName("transaction_id") val transactionId: String,
    @SerializedName("stage") val stage: String,
    @SerializedName("title") val title: String,
    @SerializedName("body") val body: String,
    @SerializedName("created_at") val createdAt: String,
    @SerializedName("read_at") val readAt: String?,
    @SerializedName("resolved_at") val resolvedAt: String?
)

data class NotificationDeviceRequest(
    @SerializedName("token") val token: String,
    @SerializedName("platform") val platform: String = "android"
)

data class BasicApiResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String? = null
)
