package com.example.letsgoapp.presentation.screens.transaction.workflow.tug8

import com.example.letsgoapp.data.remote.dto.TransactionDetailDto
import com.example.letsgoapp.presentation.screens.transaction.workflow.TugWorkflowDefinition
import com.example.letsgoapp.presentation.screens.transaction.workflow.TugWorkflowProvider

object Tug8WorkflowProvider : TugWorkflowProvider {
    override fun matches(transaction: TransactionDetailDto): Boolean =
        transaction.docType == "TUG8_MUTASI_KELUAR"

    override fun resolve(transaction: TransactionDetailDto): TugWorkflowDefinition {
        val stages = if (transaction.tug8WorkflowVersion == 2) {
            listOf(
                Triple("warehouse_head", "TTD Kepala Gudang", transaction.warehouseHeadSignatureUrl),
                Triple("inspector", "TTD Pemeriksa", transaction.inspectorSignatureUrl),
                Triple("recipient", "TTD Penerima", transaction.recipientSignatureUrl),
                Triple("approval", "TTD Manager Unit", transaction.approvalSignatureUrl)
            )
        } else {
            legacyStages(transaction)
        }
        return TugWorkflowDefinition(
            stages,
            mapOf(
                "warehouse_head" to "sofyan.hartopo (PIC Gudang, Gudang Asal)",
                "inspector" to "Pemeriksa",
                "recipient" to "Penerima eksternal (OTP)",
                "approval" to "Manager (Gudang Tujuan)"
            )
        )
    }

    private fun legacyStages(transaction: TransactionDetailDto) =
        listOf(
            Triple("inspector", "TTD Pemeriksa", transaction.inspectorSignatureUrl),
            Triple("recipient", "TTD Penerima", transaction.recipientSignatureUrl),
            Triple("verification", "TTD Verifikasi", transaction.verificationSignatureUrl),
            Triple("approval", "TTD Approval", transaction.approvalSignatureUrl)
        )
}
