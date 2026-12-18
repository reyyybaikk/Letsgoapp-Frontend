package com.example.letsgoapp.data.remote.dto

import com.google.gson.annotations.SerializedName

data class TransactionListResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("transactions") val transactions: List<TransactionItemDto>,
    @SerializedName("pagination") val pagination: TransactionPaginationDto? = null
)

data class TransactionItemDto(
    @SerializedName("id") private val _id: String? = null,
    @SerializedName("doc_number") val docNumber: String?,
    @SerializedName("doc_type") private val _docType: String? = null,
    @SerializedName("transaction_date") val transactionDate: String?,
    @SerializedName("status") val status: String?,
    @SerializedName("recipient_name") val recipientName: String?,
    @SerializedName("recipient_signer_snapshot") val recipientSignerSnapshot: RecipientSignerSnapshotDto? = null,
    @SerializedName("inspector_name") val inspectorName: String?,
    @SerializedName("work_name") val workName: String?,
    @SerializedName("photo_item_url") val photoItemUrl: String?,
    @SerializedName("photo_delivery_order_url") val photoDeliveryOrderUrl: String?,
    @SerializedName("wa_notification_status") val waNotificationStatus: String? = null,
    @SerializedName("wa_last_sent_at") val waLastSentAt: String? = null,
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
) {
    val id: String get() = _id.orEmpty()
    val docType: String get() = _docType.orEmpty()
}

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
    @SerializedName("id") private val _id: String? = null,
    @SerializedName("doc_number") val docNumber: String?,
    @SerializedName("doc_type") private val _docType: String? = null,
    @SerializedName("transaction_date") val transactionDate: String?,
    @SerializedName("status") val status: String?,
    @SerializedName("correction_stage") val correctionStage: String?,
    @SerializedName("correction_resume_status") val correctionResumeStatus: String?,
    @SerializedName("tug9_workflow_version") val tug9WorkflowVersion: Int? = null,
    @SerializedName("tug9_workflow_stage") val tug9WorkflowStage: String? = null,
    @SerializedName("tug10_workflow_version") val tug10WorkflowVersion: Int? = null,
    @SerializedName("tug8_workflow_version") val tug8WorkflowVersion: Int? = null,
    @SerializedName("tug8_workflow_stage") val tug8WorkflowStage: String? = null,
    @SerializedName("tug8_can_sign_stage") val tug8CanSignStage: String? = null,
    @SerializedName("tug9_can_sign_stage") val tug9CanSignStage: String? = null,
    @SerializedName("tug34_tug4_signatures") val tug34Tug4Signatures: List<Tug34Tug4SignatureTaskDto> = emptyList(),
    @SerializedName("tug34_tug4_signatures_complete") val tug34Tug4SignaturesComplete: Boolean = false,
    @SerializedName("tug34_tug4_signatures_error") val tug34Tug4SignaturesError: String? = null,
    @SerializedName("tug9_can_verify") val tug9CanVerify: Boolean = false,
    @SerializedName("tug8_can_manage") val tug8CanManage: Boolean = false,
    @SerializedName("recipient_signing_link_available") val recipientSigningLinkAvailable: Boolean = false,
    @SerializedName("recipient_name") val recipientName: String?,
    @SerializedName("recipient_signer_snapshot") val recipientSignerSnapshot: RecipientSignerSnapshotDto? = null,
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
    @SerializedName("pdf_tug3_url") val pdfTug3Url: String? = null,
    @SerializedName("sig_inspector_signed_url") val inspectorSignatureSignedUrl: String?,
    @SerializedName("sig_recipient_signed_url") val recipientSignatureSignedUrl: String?,
    @SerializedName("sig_warehouse_head_signed_url") val warehouseHeadSignatureSignedUrl: String? = null,
    @SerializedName("sig_verification_signed_url") val verificationSignatureSignedUrl: String?,
    @SerializedName("sig_approval_signed_url") val approvalSignatureSignedUrl: String?,
    @SerializedName("pdf_signed_url") val pdfSignedUrl: String?,
    @SerializedName("pdf_tug3_signed_url") val pdfTug3SignedUrl: String? = null,
    @SerializedName("project_category") val projectCategory: String? = null,
    @SerializedName("tug34_stock_posted_at") val tug34StockPostedAt: String? = null,
    @SerializedName("wa_notification_status") val waNotificationStatus: String? = null,
    @SerializedName("wa_last_sent_at") val waLastSentAt: String? = null,
    @SerializedName("vendors") val vendor: VendorNameDto?,
    @SerializedName("source_warehouse") val sourceWarehouse: WarehouseNameDto?,
    @SerializedName("target_warehouse") val targetWarehouse: WarehouseNameDto?,
    @SerializedName("source_warehouse_id") val sourceWarehouseId: String? = null,
    @SerializedName("target_warehouse_id") val targetWarehouseId: String? = null,
    @SerializedName("operational_units") val operationalUnit: OperationalUnitNameDto?,
    @SerializedName("transaction_items") val items: List<TransactionDetailItemDto> = emptyList(),
    @SerializedName("transaction_audit_events") val auditEvents: List<TransactionAuditEventDto> = emptyList()
) {
    val id: String get() = _id.orEmpty()
    val docType: String get() = _docType.orEmpty()
}

data class RecipientSignerSnapshotDto(
    @SerializedName("name") val name: String?,
    @SerializedName("role_title") val roleTitle: String?,
    @SerializedName("workplace") val workplace: String?,
    @SerializedName("signed_at") val signedAt: String?
)

data class Tug34Tug4SignatureTaskDto(
    @SerializedName("stage") val stage: String,
    @SerializedName("name") val name: String,
    @SerializedName("role_title") val roleTitle: String,
    @SerializedName("signed") val signed: Boolean,
    @SerializedName("can_sign") val canSign: Boolean,
    @SerializedName("can_create_link") val canCreateLink: Boolean = false,
    @SerializedName("signed_at") val signedAt: String? = null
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
    @SerializedName("unit_name") val name: String?
)

data class TransactionAuditEventDto(
    @SerializedName("id") private val _id: String? = null,
    @SerializedName("event_type") private val _eventType: String? = null,
    @SerializedName("reason") val reason: String? = null,
    @SerializedName("created_at") private val _createdAt: String? = null,
    @SerializedName("actor") val actor: AuditActorDto? = null
) {
    val id: String get() = _id.orEmpty()
    val eventType: String get() = _eventType.orEmpty()
    val createdAt: String get() = _createdAt.orEmpty()
}

data class AuditActorDto(
    @SerializedName("full_name") val fullName: String? = null
)

data class TransactionQrResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("qr") val qr: TransactionQrDto?
)

data class TransactionQrDto(
    @SerializedName("format") private val _format: String? = null,
    @SerializedName("payload") private val _payload: String? = null,
    @SerializedName("transaction_id") private val _transactionId: String? = null,
    @SerializedName("doc_number") private val _docNumber: String? = null,
    @SerializedName("doc_type") private val _docType: String? = null
) {
    val format: String get() = _format.orEmpty()
    val payload: String get() = _payload.orEmpty()
    val transactionId: String get() = _transactionId.orEmpty()
    val docNumber: String get() = _docNumber.orEmpty()
    val docType: String get() = _docType.orEmpty()
}

data class TransactionWorkflowResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String,
    @SerializedName("transaction") val transaction: TransactionWorkflowResultDto?
)

data class RecipientSigningLinkResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("url") val url: String?,
    @SerializedName("expires_at") val expiresAt: String?
)

data class TransactionWorkflowResultDto(
    @SerializedName("id") private val _id: String? = null,
    @SerializedName("doc_number") val docNumber: String? = null,
    @SerializedName("status") val status: String? = null,
    @SerializedName("correction_stage") val correctionStage: String? = null,
    @SerializedName("correction_resume_status") val correctionResumeStatus: String? = null,
    @SerializedName("pdf_signed_url") val pdfSignedUrl: String? = null,
    @SerializedName("wa_notification_status") val waNotificationStatus: String? = null,
    @SerializedName("wa_last_sent_at") val waLastSentAt: String? = null
) {
    val id: String get() = _id.orEmpty()
}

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
    @SerializedName("signed_url") private val _signedUrl: String? = null,
    @SerializedName("expires_in") val expiresIn: Int = 0
) {
    val signedUrl: String get() = _signedUrl.orEmpty()
}

data class VendorNameDto(
    @SerializedName("name") private val _name: String? = null
) {
    val name: String get() = _name.orEmpty()
}

data class WarehouseNameDto(
    @SerializedName("id") private val _id: String? = null,
    @SerializedName("name") private val _name: String? = null
) {
    val id: String get() = _id.orEmpty()
    val name: String get() = _name.orEmpty()
}

data class InventoryStockResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("total") val total: Int,
    @SerializedName("inventories") val inventories: List<InventoryStockItemDto>,
    @SerializedName("page") val page: Int = 1,
    @SerializedName("limit") val limit: Int = 30
)

data class InventoryStockItemDto(
    @SerializedName("id") private val _id: String? = null,
    @SerializedName("warehouse_id") val warehouseId: String? = null,
    @SerializedName("current_stock") val currentStock: Double = 0.0,
    @SerializedName("safety_stock") val safetyStock: Double = 0.0,
    @SerializedName("warehouses") val warehouses: WarehouseNameDto? = null,
    @SerializedName("items") val items: MaterialItemDto? = null
) {
    val id: String get() = _id.orEmpty()
}
