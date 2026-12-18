package com.example.letsgoapp.presentation.screens.transaction.workflow.tug34

import com.example.letsgoapp.data.remote.dto.TransactionDetailDto
import com.example.letsgoapp.presentation.screens.transaction.workflow.TugWorkflowDefinition
import com.example.letsgoapp.presentation.screens.transaction.workflow.TugWorkflowProvider

object Tug34WorkflowProvider : TugWorkflowProvider {
    override fun matches(transaction: TransactionDetailDto): Boolean =
        transaction.docType == "TUG3_4_PENERIMAAN"

    override fun resolve(transaction: TransactionDetailDto): TugWorkflowDefinition {
        val stages = if (transaction.tug9WorkflowVersion == 2) {
            listOf(
                Triple("warehouse_head", "TTD Kepala Gudang", transaction.warehouseHeadSignatureUrl),
                Triple("inspector", "TTD Pemeriksa", transaction.inspectorSignatureUrl),
                Triple("approval", "TTD Manager Unit", transaction.approvalSignatureUrl)
            )
        } else {
            listOf(
                Triple("inspector", "TTD Pemeriksa", transaction.inspectorSignatureUrl),
                Triple("recipient", "TTD Penerima", transaction.recipientSignatureUrl),
                Triple("verification", "TTD Verifikasi", transaction.verificationSignatureUrl),
                Triple("approval", "TTD Manager Unit", transaction.approvalSignatureUrl)
            )
        }
        val owners = if (transaction.tug9WorkflowVersion == 2) {
            mapOf(
                "warehouse_head" to "sofyan.hartopo (PIC Gudang penerima)",
                "inspector" to "Pemeriksa (Gudang Penerima)",
                "approval" to "Manager (Gudang Penerima)"
            )
        } else {
            mapOf(
                "inspector" to "Pemeriksa",
                "recipient" to "Penerima",
                "verification" to "Verifikator",
                "approval" to "Manager"
            )
        }
        return TugWorkflowDefinition(stages, owners)
    }
}
