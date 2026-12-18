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

data class CurrentSessionResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("user") val user: CurrentSessionUserDto?
)

data class CurrentSessionUserDto(
    @SerializedName("role") val role: String?,
    @SerializedName("full_name") val fullName: String?,
    @SerializedName("warehouse_id") val warehouseId: String?,
    @SerializedName("global_warehouse_visibility") val globalWarehouseVisibility: Boolean = false,
    @SerializedName("must_change_password") val mustChangePassword: Boolean = false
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
    @SerializedName("full_name") private val _fullName: String? = null,
    @SerializedName("username") private val _username: String? = null,
    @SerializedName("temporary_password") private val _temporaryPassword: String? = null,
    @SerializedName("role") private val _role: String? = null
) {
    val fullName: String get() = _fullName.orEmpty()
    val username: String get() = _username.orEmpty()
    val temporaryPassword: String get() = _temporaryPassword.orEmpty()
    val role: String get() = _role.orEmpty()
}

data class UserDto(
    @SerializedName("id") private val _id: String? = null,
    @SerializedName("username") private val _username: String? = null,
    @SerializedName("full_name") private val _fullName: String? = null,
    @SerializedName("role") private val _role: String? = null,
    @SerializedName("role_name") private val _roleName: String? = null,
    @SerializedName("global_warehouse_visibility") val globalWarehouseVisibility: Boolean = false,
    @SerializedName("warehouse") val warehouse: WarehouseDto? = null
) {
    val id: String get() = _id.orEmpty()
    val username: String get() = _username.orEmpty()
    val fullName: String get() = _fullName.orEmpty()
    val role: String get() = _role.orEmpty()
    val roleName: String get() = _roleName.orEmpty()
}

data class WarehouseDto(
    @SerializedName("id") val id: String?,
    @SerializedName("code") private val _code: String? = null,
    @SerializedName("name") private val _name: String? = null
) {
    val code: String get() = _code.orEmpty()
    val name: String get() = _name.orEmpty()
}

data class MaterialItemDto(
    @SerializedName("id") private val _id: String? = null,
    @SerializedName("item_code") private val _itemCode: String? = null,
    @SerializedName("name") private val _name: String? = null,
    @SerializedName("unit_of_measure") private val _unitOfMeasure: String? = null,
    @SerializedName("standard_price") val standardPrice: Double? = 0.0,
    @SerializedName("last_eval_price") val lastEvalPrice: Double? = 0.0,
    @SerializedName("barcode") val barcode: String? = null,
    @SerializedName("qr_code_url") val qrCodeUrl: String? = null,
    @SerializedName("photo_url") val photoUrl: String? = null,
    @SerializedName("total_stock") val totalStock: Double? = 0.0
) {
    val id: String get() = _id.orEmpty()
    val itemCode: String get() = _itemCode.orEmpty()
    val name: String get() = _name.orEmpty()
    val unitOfMeasure: String get() = _unitOfMeasure.orEmpty()
}

data class ItemDetailResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("item") val item: MaterialItemDto?,
    @SerializedName("stock") val stock: StockInfoDto?,
    @SerializedName("koliMetadata") val koliMetadata: KoliMetadataDto? = null
)

data class KoliMetadataDto(
    @SerializedName("raw") private val _raw: String? = null,
    @SerializedName("itemCode") private val _itemCode: String? = null,
    @SerializedName("qty") private val _qty: String? = null,
    @SerializedName("uom") private val _uom: String? = null,
    @SerializedName("contract") private val _contract: String? = null,
    @SerializedName("warehouseCode") private val _warehouseCode: String? = null,
    @SerializedName("date") private val _date: String? = null
) {
    val raw: String get() = _raw.orEmpty()
    val itemCode: String get() = _itemCode.orEmpty()
    val qty: String get() = _qty.orEmpty()
    val uom: String get() = _uom.orEmpty()
    val contract: String get() = _contract.orEmpty()
    val warehouseCode: String get() = _warehouseCode.orEmpty()
    val date: String get() = _date.orEmpty()
}

data class ReorderPointItemDto(
    @SerializedName("no") val no: Int = 0,
    @SerializedName("id") private val _id: String? = null,
    @SerializedName("warehouse_id") val warehouseId: String? = null,
    @SerializedName("warehouse_name") private val _warehouseName: String? = null,
    @SerializedName("item_id") private val _itemId: String? = null,
    @SerializedName("item_code") private val _itemCode: String? = null,
    @SerializedName("item_description") private val _itemDescription: String? = null,
    @SerializedName("unit_of_measure") private val _unitOfMeasure: String? = null,
    @SerializedName("stock_akhir") val stockAkhir: Double = 0.0,
    @SerializedName("rata2_pemakaian") val rata2Pemakaian: Double = 0.0,
    @SerializedName("safety_stock") val safetyStock: Double = 0.0,
    @SerializedName("keterangan") private val _keterangan: String? = null,
    @SerializedName("pengajuan") val pengajuan: Double = 0.0,
    @SerializedName("harga_satuan") val hargaSatuan: Double = 0.0,
    @SerializedName("rp_pengajuan") val rpPengajuan: Double = 0.0
) {
    val id: String get() = _id.orEmpty()
    val warehouseName: String get() = _warehouseName.orEmpty()
    val itemId: String get() = _itemId.orEmpty()
    val itemCode: String get() = _itemCode.orEmpty()
    val itemDescription: String get() = _itemDescription.orEmpty()
    val unitOfMeasure: String get() = _unitOfMeasure.orEmpty()
    val keterangan: String get() = _keterangan.orEmpty()
}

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
