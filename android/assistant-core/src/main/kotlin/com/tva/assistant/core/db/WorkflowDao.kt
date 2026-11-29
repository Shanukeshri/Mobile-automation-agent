package com.tva.assistant.core.db

import androidx.room.*

@Dao
interface WorkflowDao {

    @Query("SELECT * FROM workflows WHERE intent = :intent LIMIT 1")
    suspend fun getWorkflowByIntent(intent: String): WorkflowEntity?

    @Query("SELECT * FROM workflows WHERE packageName = :packageName")
    suspend fun getWorkflowsForPackage(packageName: String): List<WorkflowEntity>

    @Query("SELECT * FROM workflows ORDER BY updatedAt DESC")
    suspend fun getAllWorkflows(): List<WorkflowEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkflow(workflow: WorkflowEntity)

    @Update
    suspend fun updateWorkflow(workflow: WorkflowEntity)

    @Delete
    suspend fun deleteWorkflow(workflow: WorkflowEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrace(trace: ExecutionTraceEntity)

    @Query("SELECT * FROM execution_traces ORDER BY startTime DESC LIMIT 50")
    suspend fun getRecentTraces(): List<ExecutionTraceEntity>
}
