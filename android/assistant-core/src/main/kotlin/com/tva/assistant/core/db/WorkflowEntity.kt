package com.tva.assistant.core.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "workflows")
data class WorkflowEntity(
    @PrimaryKey val id: String,
    val packageName: String,
    val intent: String,
    val title: String,
    val description: String,
    val parametersJson: String,
    val confidence: Double,
    val successCount: Int,
    val failureCount: Int,
    val stepsJson: String,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(tableName = "execution_traces")
data class ExecutionTraceEntity(
    @PrimaryKey val id: String,
    val userQuery: String,
    val workflowId: String?,
    val packageName: String?,
    val status: String,
    val startTime: Long,
    val endTime: Long?,
    val totalSteps: Int,
    val logsJson: String
)
