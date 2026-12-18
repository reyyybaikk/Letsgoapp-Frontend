package com.example.letsgoapp.presentation.screens.transaction.workflow.tug5

import com.example.letsgoapp.data.remote.dto.TransactionDetailDto
import com.example.letsgoapp.presentation.screens.transaction.workflow.TugWorkflowDefinition
import com.example.letsgoapp.presentation.screens.transaction.workflow.TugWorkflowProvider

object Tug5WorkflowProvider : TugWorkflowProvider {
    override fun matches(transaction: TransactionDetailDto): Boolean =
        transaction.docType == "TUG5_PERMINTAAN"

    override fun resolve(transaction: TransactionDetailDto): TugWorkflowDefinition =
        TugWorkflowDefinition(
            stages = emptyList(),
            stageOwners = emptyMap()
        )
}
