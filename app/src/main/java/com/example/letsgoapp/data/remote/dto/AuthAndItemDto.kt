package com.example.letsgoapp.data.remote.dto

import com.google.gson.annotations.SerializedName

data class LoginRequest(
    @SerializedName("username") val username: String,
    @SerializedName("password") val password: String
)

data class LoginResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String,
    @SerializedName("token") val token: String?,
    @SerializedName("must_change_password") val mustChangePassword: Boolean = false,
    @SerializedName("user") val user: UserDto?
)

data class ChangePasswordRequest(
    @SerializedName("current_password") val currentPassword: String,
    @SerializedName("new_password") val newPassword: String
)

data class ChangePasswordResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String,
    @SerializedName("token") val token: String?
)

data class OfficerAccountProvisioningResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String,
    @SerializedName("accounts") val accounts: List<OfficerTemporaryCredential> = emptyList()
)

data class OfficerTemporaryCredential(
    @SerializedName("full_name") val fullName: String,
    @SerializedName("username") val username: String,
    @SerializedName("temporary_password") val temporaryPassword: String,
    @SerializedName("role") val role: String
)

data class UserDto(
    @SerializedName("id") val id: String,
    @SerializedName("username") val username: String,
    @SerializedName("full_name") val fullName: String,
    @SerializedName("role") val role: String,
    @SerializedName("role_name") val roleName: String,
    @SerializedName("warehouse") val warehouse: WarehouseDto?
)

data class WarehouseDto(
    @SerializedName("id") val id: String?,
    @SerializedName("code") val code: String,
    @SerializedName("name") val name: String
)

data class MaterialItemDto(
    @SerializedName("id") val id: String,
    @SerializedName("item_code") val itemCode: String,
    @SerializedName("name") val name: String,
    @SerializedName("unit_of_measure") val unitOfMeasure: String,
    @SerializedName("standard_price") val standardPrice: Double,
    @SerializedName("last_eval_price") val lastEvalPrice: Double,
    @SerializedName("barcode") val barcode: String?,
    @SerializedName("qr_code_url") val qrCodeUrl: String?,
    @SerializedName("photo_url") val photoUrl: String?,
    @SerializedName("total_stock") val totalStock: Double? = 0.0
)

data class ItemDetailResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("item") val item: MaterialItemDto?,
    @SerializedName("stock") val stock: StockInfoDto?,
    @SerializedName("koliMetadata") val koliMetadata: KoliMetadataDto? = null
)

data class KoliMetadataDto(
    @SerializedName("raw") val raw: String,
    @SerializedName("itemCode") val itemCode: String,
    @SerializedName("qty") val qty: String,
    @SerializedName("uom") val uom: String,
    @SerializedName("contract") val contract: String,
    @SerializedName("warehouseCode") val warehouseCode: String,
    @SerializedName("date") val date: String
)

data class ReorderPointItemDto(
    @SerializedName("no") val no: Int,
    @SerializedName("id") val id: String,
    @SerializedName("warehouse_id") val warehouseId: String?,
    @SerializedName("warehouse_name") val warehouseName: String,
    @SerializedName("item_id") val itemId: String,
    @SerializedName("item_code") val itemCode: String,
    @SerializedName("item_description") val itemDescription: String,
    @SerializedName("unit_of_measure") val unitOfMeasure: String,
    @SerializedName("stock_akhir") val stockAkhir: Double,
    @SerializedName("rata2_pemakaian") val rata2Pemakaian: Double,
    @SerializedName("safety_stock") val safetyStock: Double,
    @SerializedName("keterangan") val keterangan: String,
    @SerializedName("pengajuan") val pengajuan: Double,
    @SerializedName("harga_satuan") val hargaSatuan: Double,
    @SerializedName("rp_pengajuan") val rpPengajuan: Double
)

data class ReorderPointResponseDto(
    @SerializedName("success") val success: Boolean,
    @SerializedName("total") val total: Int,
    @SerializedName("data") val data: List<ReorderPointItemDto>
)


data class StockInfoDto(
    @SerializedName("current_stock") val currentStock: Double,
    @SerializedName("physical_stock") val physicalStock: Double,
    @SerializedName("safety_stock") val safetyStock: Double
)
