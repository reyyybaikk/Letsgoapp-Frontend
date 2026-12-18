package com.example.letsgoapp.presentation.screens.transaction.workflow.legacy

import com.example.letsgoapp.data.remote.dto.TransactionDetailDto
import com.example.letsgoapp.presentation.screens.transaction.workflow.TugWorkflowDefinition
import com.example.letsgoapp.presentation.screens.transaction.workflow.TugWorkflowProvider

object LegacyTugWorkflowProvider : TugWorkflowProvider {
    override fun matches(transaction: TransactionDetailDto): Boolean = true

    override fun resolve(transaction: TransactionDetailDto): TugWorkflowDefinition =
        TugWorkflowDefinition(
            stages = listOf(
                Triple("inspector", "TTD Pemeriksa", transaction.inspectorSignatureUrl),
                Triple("recipient", "TTD Penerima", transaction.recipientSignatureUrl),
                Triple("verification", "TTD Verifikasi", transaction.verificationSignatureUrl),
                Triple("approval", "TTD Approval", transaction.approvalSignatureUrl)
            ),
            stageOwners = mapOf(
                "inspector" to "Pemeriksa",
                "recipient" to "Penerima (PIC Gudang/Lapangan)",
                "verification" to "Pemeriksa",
                "approval" to "Manager",
                "warehouse_head" to "Kepala Gudang"
            )
        )
}
