package com.example.letsgoapp.presentation.screens.transaction.workflow

import com.example.letsgoapp.data.remote.dto.TransactionDetailDto
import com.example.letsgoapp.presentation.screens.transaction.workflow.tug34.Tug34WorkflowProvider
import com.example.letsgoapp.presentation.screens.transaction.workflow.tug8.Tug8WorkflowProvider
import com.example.letsgoapp.presentation.screens.transaction.workflow.tug9.Tug9WorkflowProvider
import com.example.letsgoapp.presentation.screens.transaction.workflow.tug5.Tug5WorkflowProvider
import com.example.letsgoapp.presentation.screens.transaction.workflow.tug10.Tug10WorkflowProvider
import com.example.letsgoapp.presentation.screens.transaction.workflow.legacy.LegacyTugWorkflowProvider

object TugWorkflowRouter {
    private val providers = listOf(
        Tug34WorkflowProvider,
        Tug8WorkflowProvider,
        Tug9WorkflowProvider,
        Tug5WorkflowProvider,
        Tug10WorkflowProvider,
        LegacyTugWorkflowProvider
    )

    fun resolve(transaction: TransactionDetailDto): TugWorkflowDefinition =
        providers.first { it.matches(transaction) }.resolve(transaction)
}
