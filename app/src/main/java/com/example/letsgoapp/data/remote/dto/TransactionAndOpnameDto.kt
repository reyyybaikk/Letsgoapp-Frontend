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
    @SerializedName("id") val id: String,
    @SerializedName("doc_number") val docNumber: String,
    @SerializedName("doc_type") val docType: String,
    @SerializedName("status") val status: String,
    @SerializedName("created_at") val createdAt: String
)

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
    @SerializedName("id") val id: String,
    @SerializedName("code") val code: String,
    @SerializedName("name") val name: String,
    @SerializedName("type") val type: String? = null
)

data class MasterContractsResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("contracts") val contracts: List<ContractItemDto> = emptyList()
)

data class ContractItemDto(
    @SerializedName("id") val id: String,
    @SerializedName("contract_number") val contractNumber: String,
    @SerializedName("contract_type") val contractType: String,
    @SerializedName("contract_date") val contractDate: String? = null
)

data class MasterOfficersResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("officers") val officers: List<OfficerItemDto> = emptyList()
)

data class OfficerItemDto(
    @SerializedName("id") val id: String,
    @SerializedName("officer_name") val officerName: String,
    @SerializedName("role_title") val roleTitle: String? = null,
    @SerializedName("position_type") val positionType: String? = null
)

data class MasterCategoriesResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("categories") val categories: List<CategoryItemDto> = emptyList()
)

data class CategoryItemDto(
    @SerializedName("id") val id: Int,
    @SerializedName("name") val name: String
)

data class MasterFunctionsWorksResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("functions") val functions: List<String> = emptyList(),
    @SerializedName("works") val works: List<String> = emptyList()
)

data class MasterUnitsResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("units") val units: List<UnitItemDto> = emptyList()
)

data class MasterVendorsResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("vendors") val vendors: List<VendorItemDto> = emptyList()
)

data class VendorItemDto(
    @SerializedName("id") val id: String,
    @SerializedName("name") val name: String,
    @SerializedName("address") val address: String? = null,
    @SerializedName("phone") val phone: String? = null
)


data class UnitItemDto(
    @SerializedName("id") val id: String,
    @SerializedName("unit_name") val unitName: String,
    @SerializedName("job_type") val jobType: String? = null,
    @SerializedName("function_name") val functionName: String? = null
)

// DTO untuk Dashboard Monitoring Analytics
data class MonthlyUsageDto(
    @SerializedName("month") val month: Int,
    @SerializedName("label") val label: String,
    @SerializedName("count") val count: Int,
    @SerializedName("qty") val qty: Double
)

data class UsageByFunctionDto(
    @SerializedName("function_name") val functionName: String,
    @SerializedName("percentage") val percentage: Double,
    @SerializedName("total_qty") val totalQty: Double
)

data class FastMovingItemDto(
    @SerializedName("item_code") val itemCode: String,
    @SerializedName("name") val name: String,
    @SerializedName("total_qty") val totalQty: Double,
    @SerializedName("uom") val uom: String
)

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





