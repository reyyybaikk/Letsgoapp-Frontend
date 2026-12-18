package com.example.letsgoapp.presentation.screens.transaction.workflow.tug10

import com.example.letsgoapp.data.remote.dto.TransactionDetailDto
import com.example.letsgoapp.presentation.screens.transaction.workflow.TugWorkflowDefinition
import com.example.letsgoapp.presentation.screens.transaction.workflow.TugWorkflowProvider

object Tug10WorkflowProvider : TugWorkflowProvider {
    override fun matches(transaction: TransactionDetailDto): Boolean =
        transaction.docType == "TUG10_RETURN"

    override fun resolve(transaction: TransactionDetailDto): TugWorkflowDefinition {
        if (transaction.tug10WorkflowVersion == 2) {
            return TugWorkflowDefinition(
                stages = listOf(
                    Triple("inspector", "TTD Penerima/Pemeriksa", transaction.inspectorSignatureUrl),
                    Triple("warehouse_head", "TTD Kepala Gudang", transaction.warehouseHeadSignatureUrl),
                    Triple("approval", "TTD Manager Unit", transaction.approvalSignatureUrl)
                ),
                stageOwners = mapOf(
                    "inspector" to (transaction.inspectorName?.trim()?.takeIf { it.isNotEmpty() } ?: "Penerima/Pemeriksa"),
                    "warehouse_head" to "Sofyan Hartopo",
                    "approval" to "Manager Unit"
                )
            )
        }

        return TugWorkflowDefinition(
            stages = listOf(
                Triple("inspector", "TTD Pemeriksa", transaction.inspectorSignatureUrl),
                Triple("recipient", "TTD Penerima", transaction.recipientSignatureUrl),
                Triple("verification", "TTD Verifikasi", transaction.verificationSignatureUrl),
                Triple("approval", "TTD Approval", transaction.approvalSignatureUrl)
            ),
            stageOwners = mapOf(
                "inspector" to (transaction.inspectorName?.trim()?.takeIf { it.isNotEmpty() } ?: "Pemeriksa"),
                "recipient" to (transaction.recipientName?.trim()?.takeIf { it.isNotEmpty() } ?: "Penerima"),
                "verification" to (transaction.inspectorName?.trim()?.takeIf { it.isNotEmpty() } ?: "Pemeriksa"),
                "approval" to "Manager"
            )
        )
    }
}
