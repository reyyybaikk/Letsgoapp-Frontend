package com.example.letsgoapp.data.remote.dto

import com.google.gson.annotations.SerializedName

data class TransactionListResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("transactions") val transactions: List<TransactionItemDto>,
    @SerializedName("pagination") val pagination: TransactionPaginationDto? = null
)

data class TransactionItemDto(
    @SerializedName("id") val id: String,
    @SerializedName("doc_number") val docNumber: String?,
    @SerializedName("doc_type") val docType: String,
    @SerializedName("transaction_date") val transactionDate: String?,
    @SerializedName("status") val status: String,
    @SerializedName("recipient_name") val recipientName: String?,
    @SerializedName("inspector_name") val inspectorName: String?,
    @SerializedName("work_name") val workName: String?,
    @SerializedName("photo_item_url") val photoItemUrl: String?,
    @SerializedName("photo_delivery_order_url") val photoDeliveryOrderUrl: String?,
    @SerializedName("sig_inspector_url") val inspectorSignatureUrl: String?,
    @SerializedName("sig_recipient_url") val recipientSignatureUrl: String?,
    @SerializedName("sig_inspector_signed_url") val inspectorSignatureSignedUrl: String?,
    @SerializedName("sig_recipient_signed_url") val recipientSignatureSignedUrl: String?,
    @SerializedName("sig_verification_signed_url") val verificationSignatureSignedUrl: String?,
    @SerializedName("sig_approval_signed_url") val approvalSignatureSignedUrl: String?,
    @SerializedName("pdf_signed_url") val pdfSignedUrl: String?,
    @SerializedName("vendors") val vendors: VendorNameDto?,
    @SerializedName("source_warehouse") val sourceWarehouse: WarehouseNameDto?,
    @SerializedName("target_warehouse") val targetWarehouse: WarehouseNameDto?
)

data class TransactionPaginationDto(
    @SerializedName("page") val page: Int,
    @SerializedName("limit") val limit: Int,
    @SerializedName("total") val total: Int,
    @SerializedName("total_pages") val totalPages: Int
)

data class TransactionDetailResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("transaction") val transaction: TransactionDetailDto?
)

data class TransactionDetailDto(
    @SerializedName("id") val id: String,
    @SerializedName("doc_number") val docNumber: String?,
    @SerializedName("doc_type") val docType: String,
    @SerializedName("transaction_date") val transactionDate: String?,
    @SerializedName("status") val status: String,
    @SerializedName("correction_stage") val correctionStage: String?,
    @SerializedName("correction_resume_status") val correctionResumeStatus: String?,
    @SerializedName("tug9_workflow_version") val tug9WorkflowVersion: Int? = null,
    @SerializedName("tug9_workflow_stage") val tug9WorkflowStage: String? = null,
    @SerializedName("tug9_can_sign_stage") val tug9CanSignStage: String? = null,
    @SerializedName("tug9_can_verify") val tug9CanVerify: Boolean = false,
    @SerializedName("recipient_name") val recipientName: String?,
    @SerializedName("inspector_name") val inspectorName: String?,
    @SerializedName("handed_over_by") val handedOverBy: String?,
    @SerializedName("work_name") val workName: String?,
    @SerializedName("function_name") val functionName: String?,
    @SerializedName("request_reference") val requestReference: String?,
    @SerializedName("notes") val notes: String?,
    @SerializedName("photo_item_url") val photoItemUrl: String?,
    @SerializedName("photo_item_signed_url") val photoItemSignedUrl: String?,
    @SerializedName("photo_delivery_order_url") val photoDeliveryOrderUrl: String?,
    @SerializedName("sig_inspector_url") val inspectorSignatureUrl: String?,
    @SerializedName("sig_recipient_url") val recipientSignatureUrl: String?,
    @SerializedName("sig_warehouse_head_url") val warehouseHeadSignatureUrl: String? = null,
    @SerializedName("sig_verification_url") val verificationSignatureUrl: String?,
    @SerializedName("sig_approval_url") val approvalSignatureUrl: String?,
    @SerializedName("pdf_tug_doc_url") val pdfUrl: String?,
    @SerializedName("sig_inspector_signed_url") val inspectorSignatureSignedUrl: String?,
    @SerializedName("sig_recipient_signed_url") val recipientSignatureSignedUrl: String?,
    @SerializedName("sig_warehouse_head_signed_url") val warehouseHeadSignatureSignedUrl: String? = null,
    @SerializedName("sig_verification_signed_url") val verificationSignatureSignedUrl: String?,
    @SerializedName("sig_approval_signed_url") val approvalSignatureSignedUrl: String?,
    @SerializedName("pdf_signed_url") val pdfSignedUrl: String?,
    @SerializedName("vendors") val vendor: VendorNameDto?,
    @SerializedName("source_warehouse") val sourceWarehouse: WarehouseNameDto?,
    @SerializedName("target_warehouse") val targetWarehouse: WarehouseNameDto?,
    @SerializedName("operational_units") val operationalUnit: OperationalUnitNameDto?,
    @SerializedName("transaction_items") val items: List<TransactionDetailItemDto> = emptyList(),
    @SerializedName("transaction_audit_events") val auditEvents: List<TransactionAuditEventDto> = emptyList()
)

data class TransactionDetailItemDto(
    @SerializedName("id") val id: String,
    @SerializedName("item_id") val itemId: String,
    @SerializedName("item_index") val itemIndex: Int,
    @SerializedName("quantity") val quantity: Double,
    @SerializedName("unit_price") val unitPrice: Double,
    @SerializedName("total_price") val totalPrice: Double?,
    @SerializedName("condition") val condition: String?,
    @SerializedName("remarks") val remarks: String?,
    @SerializedName("item_photo_url") val itemPhotoUrl: String?,
    @SerializedName("items") val item: TransactionMaterialDto?
)

data class TransactionMaterialDto(
    @SerializedName("item_code") val itemCode: String?,
    @SerializedName("name") val name: String?,
    @SerializedName("unit_of_measure") val unitOfMeasure: String?
)

data class OperationalUnitNameDto(
    @SerializedName("unit_name") val name: String
)

data class TransactionAuditEventDto(
    @SerializedName("id") val id: String,
    @SerializedName("event_type") val eventType: String,
    @SerializedName("reason") val reason: String?,
    @SerializedName("created_at") val createdAt: String,
    @SerializedName("actor") val actor: AuditActorDto?
)

data class AuditActorDto(
    @SerializedName("full_name") val fullName: String?
)

data class TransactionQrResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("qr") val qr: TransactionQrDto?
)

data class TransactionQrDto(
    @SerializedName("format") val format: String,
    @SerializedName("payload") val payload: String,
    @SerializedName("transaction_id") val transactionId: String,
    @SerializedName("doc_number") val docNumber: String,
    @SerializedName("doc_type") val docType: String
)

data class TransactionWorkflowResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String,
    @SerializedName("transaction") val transaction: TransactionWorkflowResultDto?
)

data class TransactionWorkflowResultDto(
    @SerializedName("id") val id: String,
    @SerializedName("doc_number") val docNumber: String?,
    @SerializedName("status") val status: String,
    @SerializedName("correction_stage") val correctionStage: String? = null,
    @SerializedName("correction_resume_status") val correctionResumeStatus: String? = null,
    @SerializedName("pdf_signed_url") val pdfSignedUrl: String? = null
)

data class TransactionPhotoUploadResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String,
    @SerializedName("photo") val photo: TransactionPhotoDto?
)

data class TransactionSignatureConfirmationResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String,
    @SerializedName("stage") val stage: String? = null
)

data class TransactionPhotoDto(
    @SerializedName("signed_url") val signedUrl: String,
    @SerializedName("expires_in") val expiresIn: Int
)

data class VendorNameDto(
    @SerializedName("name") val name: String
)

data class WarehouseNameDto(
    @SerializedName("name") val name: String
)

data class InventoryStockResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("total") val total: Int,
    @SerializedName("inventories") val inventories: List<InventoryStockItemDto>,
    @SerializedName("page") val page: Int = 1,
    @SerializedName("limit") val limit: Int = 30
)

data class InventoryStockItemDto(
    @SerializedName("id") val id: String,
    @SerializedName("warehouse_id") val warehouseId: String?,
    @SerializedName("current_stock") val currentStock: Double,
    @SerializedName("safety_stock") val safetyStock: Double,
    @SerializedName("warehouses") val warehouses: WarehouseNameDto?,
    @SerializedName("items") val items: MaterialItemDto?
)
