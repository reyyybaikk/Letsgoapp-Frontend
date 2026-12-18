package com.example.letsgoapp.presentation.screens.transaction.workflow

import com.example.letsgoapp.data.remote.dto.TransactionDetailDto

data class TugWorkflowDefinition(
    val stages: List<Triple<String, String, String?>>,
    val stageOwners: Map<String, String>
)

interface TugWorkflowProvider {
    fun matches(transaction: TransactionDetailDto): Boolean
    fun resolve(transaction: TransactionDetailDto): TugWorkflowDefinition
}
