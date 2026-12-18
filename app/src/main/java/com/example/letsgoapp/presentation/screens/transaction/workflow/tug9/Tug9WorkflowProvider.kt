package com.example.letsgoapp.presentation.screens.transaction.workflow.tug9

import com.example.letsgoapp.data.remote.dto.TransactionDetailDto
import com.example.letsgoapp.presentation.screens.transaction.workflow.TugWorkflowDefinition
import com.example.letsgoapp.presentation.screens.transaction.workflow.TugWorkflowProvider

object Tug9WorkflowProvider : TugWorkflowProvider {
    override fun matches(transaction: TransactionDetailDto): Boolean =
        transaction.docType == "TUG9_PEMAKAIAN"

    override fun resolve(transaction: TransactionDetailDto): TugWorkflowDefinition {
        val stages = if (transaction.tug9WorkflowVersion == 2) {
            listOf(
                Triple("warehouse_head", "TTD Kepala Gudang", transaction.warehouseHeadSignatureUrl),
                Triple("inspector", "TTD Pemeriksa", transaction.inspectorSignatureUrl),
                Triple("recipient", "TTD Penerima", transaction.recipientSignatureUrl),
                Triple("approval", "TTD Manager Unit", transaction.approvalSignatureUrl)
            )
        } else {
            listOf(
                Triple("inspector", "TTD Pemeriksa", transaction.inspectorSignatureUrl),
                Triple("recipient", "TTD Penerima", transaction.recipientSignatureUrl),
                Triple("verification", "TTD Verifikasi", transaction.verificationSignatureUrl),
                Triple("approval", "TTD Approval", transaction.approvalSignatureUrl)
            )
        }
        val owners = if (transaction.tug9WorkflowVersion == 2) {
            mapOf(
                "warehouse_head" to "PIC Gudang (Gudang Asal)",
                "inspector" to "Pemeriksa",
                "recipient" to "Penerima eksternal (OTP)",
                "approval" to "Manager (Gudang Tujuan)"
            )
        } else {
            mapOf(
                "inspector" to "Pemeriksa",
                "recipient" to "Penerima (PIC Gudang/Lapangan)",
                "verification" to "Verifikator (Sofyan Hartopo)",
                "approval" to "Manager"
            )
        }
        return TugWorkflowDefinition(stages, owners)
    }
}
