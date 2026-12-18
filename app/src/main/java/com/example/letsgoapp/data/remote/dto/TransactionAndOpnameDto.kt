package com.example.letsgoapp.data.remote.dto

import com.google.gson.annotations.SerializedName

// Request pembuatan transaksi TUG universal
data class CreateTransactionRequest(
    @SerializedName("doc_type") val docType: String,
    @SerializedName("transaction_date") val transactionDate: String? = null,
    @SerializedName("source_warehouse_id") val sourceWarehouseId: String? = null,
    @SerializedName("target_warehouse_id") val targetWarehouseId: String? = null,
    @SerializedName("target_unit_id") val targetUnitId: String? = null,
    @SerializedName("vendor_id") val vendorId: String? = null,
    @SerializedName("contract_id") val contractId: String? = null,
    @SerializedName("request_reference") val requestReference: String? = null,
    @SerializedName("work_name") val workName: String? = null,
    @SerializedName("function_name") val functionName: String? = null,
    @SerializedName("project_category") val projectCategory: String? = null,
    @SerializedName("handed_over_by") val handedOverBy: String? = null,
    @SerializedName("recipient_name") val recipientName: String? = null,
    @SerializedName("inspector_name") val inspectorName: String? = null,
    @SerializedName("photo_delivery_order_url") val photoDeliveryOrderUrl: String? = null,
    @SerializedName("photo_item_url") val photoItemUrl: String? = null,
    @SerializedName("items") val items: List<TransactionItemRequest>
)

data class TransactionItemRequest(
    @SerializedName("item_id") val itemId: String,
    @SerializedName("quantity") val quantity: Double,
    @SerializedName("unit_price") val unitPrice: Double = 0.0,
    @SerializedName("condition") val condition: String = "BAIK",
    @SerializedName("remarks") val remarks: String? = null
)

data class TransactionResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String,
    @SerializedName("transaction") val transaction: TransactionHeaderDto?
)

data class TransactionHeaderDto(
    @SerializedName("id") private val _id: String? = null,
    @SerializedName("doc_number") val docNumber: String?,
    @SerializedName("doc_type") private val _docType: String? = null,
    @SerializedName("status") val status: String?,
    @SerializedName("created_at") private val _createdAt: String? = null
) {
    val id: String get() = _id.orEmpty()
    val docType: String get() = _docType.orEmpty()
    val createdAt: String get() = _createdAt.orEmpty()
}

// Request Stok Opname Audit
data class SubmitOpnameRequest(
    @SerializedName("warehouse_id") val warehouseId: String,
    @SerializedName("auditor_name") val auditorName: String,
    @SerializedName("audit_date") val auditDate: String? = null,
    @SerializedName("notes") val notes: String? = null,
    @SerializedName("items") val items: List<OpnameItemRequest>
)

data class OpnameItemRequest(
    @SerializedName("item_id") val itemId: String,
    @SerializedName("system_qty") val systemQty: Double,
    @SerializedName("physical_qty") val physicalQty: Double,
    @SerializedName("notes") val notes: String? = null
)

data class OpnameResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String
)

// Response Items Search
data class ItemListResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("total") val total: Int,
    @SerializedName("items") val items: List<MaterialItemDto>,
    @SerializedName("page") val page: Int = 1,
    @SerializedName("limit") val limit: Int = 30,
    @SerializedName("total_pages") val totalPages: Int = 1,
    @SerializedName("has_more") val hasMore: Boolean = false
)

// Response Dashboard Summary
data class DashboardSummaryResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("summary") val summary: DashboardSummaryDto?
)

data class DashboardSummaryDto(
    @SerializedName("total_items") val totalItems: Int,
    @SerializedName("pending_approvals") val pendingApprovals: Int
)

// Response Master Data untuk Dropdown Real Database
data class MasterWarehousesResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("warehouses") val warehouses: List<WarehouseItemDto> = emptyList()
)

data class WarehouseItemDto(
    @SerializedName("id") private val _id: String? = null,
    @SerializedName("code") private val _code: String? = null,
    @SerializedName("name") private val _name: String? = null,
    @SerializedName("type") val type: String? = null
) {
    val id: String get() = _id.orEmpty()
    val code: String get() = _code.orEmpty()
    val name: String get() = _name.orEmpty()
}

data class MasterContractsResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("contracts") val contracts: List<ContractItemDto> = emptyList()
)

data class ContractItemDto(
    @SerializedName("id") private val _id: String? = null,
    @SerializedName("contract_number") private val _contractNumber: String? = null,
    @SerializedName("contract_type") private val _contractType: String? = null,
    @SerializedName("contract_date") val contractDate: String? = null,
    @SerializedName("vendor_id") val vendorId: String? = null,
    @SerializedName("division") val division: String? = null,
    @SerializedName("job_description") val jobDescription: String? = null,
    @SerializedName("for_requirement") val forRequirement: String? = null,
    @SerializedName("contract_category") val contractCategory: String? = null,
    @SerializedName("vendors") val vendor: VendorNameDto? = null
) {
    val id: String get() = _id.orEmpty()
    val contractNumber: String get() = _contractNumber.orEmpty()
    val contractType: String get() = _contractType.orEmpty()
}

data class MasterContractItemsResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String? = null,
    @SerializedName("items") val items: List<ContractMaterialDto> = emptyList()
)

data class ContractMaterialDto(
    @SerializedName("id") private val _id: String? = null,
    @SerializedName("item_id") private val _itemId: String? = null,
    @SerializedName("item_code") private val _itemCode: String? = null,
    @SerializedName("name") private val _name: String? = null,
    @SerializedName("unit_of_measure") private val _unitOfMeasure: String? = null,
    @SerializedName("quantity") val quantity: Double = 0.0,
    @SerializedName("unit_price") val unitPrice: Double = 0.0,
    @SerializedName("total_amount") val totalAmount: Double = 0.0
) {
    val id: String get() = _id.orEmpty()
    val itemId: String? get() = _itemId
    val itemCode: String get() = _itemCode.orEmpty()
    val name: String get() = _name.orEmpty()
    val unitOfMeasure: String get() = _unitOfMeasure.orEmpty()
}

data class MasterOfficersResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("officers") val officers: List<OfficerItemDto> = emptyList()
)

data class OfficerItemDto(
    @SerializedName("id") private val _id: String? = null,
    @SerializedName("officer_name") private val _officerName: String? = null,
    @SerializedName("role_title") val roleTitle: String? = null,
    @SerializedName("position_type") val positionType: String? = null
) {
    val id: String get() = _id.orEmpty()
    val officerName: String get() = _officerName.orEmpty()
}

data class MasterCategoriesResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("categories") val categories: List<CategoryItemDto> = emptyList()
)

data class CategoryItemDto(
    @SerializedName("id") val id: Int,
    @SerializedName("name") private val _name: String? = null
) {
    val name: String get() = _name.orEmpty()
}

data class MasterFunctionsWorksResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("functions") val functions: List<String> = emptyList(),
    @SerializedName("works") val works: List<String> = emptyList()
)

data class MasterUnitsResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String? = null,
    @SerializedName("units") val units: List<UnitItemDto> = emptyList()
)

data class MasterVendorsResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("vendors") val vendors: List<VendorItemDto> = emptyList()
)

data class VendorItemDto(
    @SerializedName("id") private val _id: String? = null,
    @SerializedName("name") private val _name: String? = null,
    @SerializedName("address") val address: String? = null,
    @SerializedName("phone") val phone: String? = null
) {
    val id: String get() = _id.orEmpty()
    val name: String get() = _name.orEmpty()
}


data class UnitItemDto(
    @SerializedName("id") private val _id: String? = null,
    @SerializedName("unit_name") private val _unitName: String? = null,
    @SerializedName("job_type") val jobType: String? = null,
    @SerializedName("function_name") val functionName: String? = null
) {
    val id: String get() = _id.orEmpty()
    val unitName: String get() = _unitName.orEmpty()
}

// DTO untuk Dashboard Monitoring Analytics
data class MonthlyUsageDto(
    @SerializedName("month") val month: Int = 0,
    @SerializedName("label") private val _label: String? = null,
    @SerializedName("count") val count: Int = 0,
    @SerializedName("qty") val qty: Double = 0.0
) {
    val label: String get() = _label.orEmpty()
}

data class UsageByFunctionDto(
    @SerializedName("function_name") private val _functionName: String? = null,
    @SerializedName("percentage") val percentage: Double = 0.0,
    @SerializedName("total_qty") val totalQty: Double = 0.0
) {
    val functionName: String get() = _functionName.orEmpty()
}

data class FastMovingItemDto(
    @SerializedName("item_code") private val _itemCode: String? = null,
    @SerializedName("name") private val _name: String? = null,
    @SerializedName("total_qty") val totalQty: Double = 0.0,
    @SerializedName("uom") private val _uom: String? = null
) {
    val itemCode: String get() = _itemCode.orEmpty()
    val name: String get() = _name.orEmpty()
    val uom: String get() = _uom.orEmpty()
}

data class MonitoringSummaryDto(
    @SerializedName("total_items") val totalItems: Int = 0,
    @SerializedName("total_asset_value") val totalAssetValue: Double = 0.0,
    @SerializedName("critical_stock_count") val criticalStockCount: Int = 0,
    @SerializedName("pending_tugs") val pendingTugs: Int = 0
)

data class MonitoringAnalyticsResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("summary") val summary: MonitoringSummaryDto? = null,
    @SerializedName("monthly_usage") val monthlyUsage: List<MonthlyUsageDto> = emptyList(),
    @SerializedName("usage_by_function") val usageByFunction: List<UsageByFunctionDto> = emptyList(),
    @SerializedName("fast_moving_items") val fastMovingItems: List<FastMovingItemDto> = emptyList(),
    @SerializedName("message") val message: String? = null
)

// Request & Response Tambah Master Data
data class CreateItemRequest(
    @SerializedName("item_code") val itemCode: String,
    @SerializedName("name") val name: String,
    @SerializedName("unit_of_measure") val unitOfMeasure: String,
    @SerializedName("standard_price") val standardPrice: Double,
    @SerializedName("category_id") val categoryId: Int? = null
)

data class CreateItemResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String,
    @SerializedName("item") val item: MaterialItemDto? = null
)

data class CreateUnitRequest(
    @SerializedName("unit_name") val unitName: String,
    @SerializedName("job_type") val jobType: String? = null,
    @SerializedName("function_name") val functionName: String? = null,
    @SerializedName("warehouse_id") val warehouseId: String? = null
)

data class CreateUnitResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String,
    @SerializedName("unit") val unit: UnitItemDto? = null
)

data class CreateVendorRequest(
    @SerializedName("name") val name: String,
    @SerializedName("address") val address: String? = null,
    @SerializedName("phone") val phone: String? = null
)

data class CreateVendorResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String,
    @SerializedName("vendor") val vendor: VendorItemDto? = null
)





