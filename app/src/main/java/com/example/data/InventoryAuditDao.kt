package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface InventoryAuditDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAudit(audit: InventoryAuditEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllAudits(audits: List<InventoryAuditEntity>)

    @Update
    suspend fun updateAudit(audit: InventoryAuditEntity)

    @Delete
    suspend fun deleteAudit(audit: InventoryAuditEntity)

    @Query("SELECT * FROM inventory_audits ORDER BY updatedAt DESC, auditDateMillis DESC, createdAt DESC")
    fun getAllAuditsFlow(): Flow<List<InventoryAuditEntity>>

    @Query("SELECT * FROM inventory_audits ORDER BY updatedAt DESC, auditDateMillis DESC, createdAt DESC")
    suspend fun getAllAuditsList(): List<InventoryAuditEntity>

    @Query("SELECT * FROM inventory_audits WHERE category = :category ORDER BY updatedAt DESC, auditDateMillis DESC, createdAt DESC")
    fun getAuditsByCategory(category: String): Flow<List<InventoryAuditEntity>>

    @Query(
        """
        SELECT * FROM inventory_audits
        WHERE TRIM(category) IN (
            'GIDA', 'GİDA', 'Gıda', 'gıda', 'gida',
            'DOLAP', 'Dolap', 'dolap',
            'GIDA DIŞI', 'GİDA DIŞI', 'Gıda Dışı', 'Gıda dışı', 'gıda dışı',
            'GIDA DISI', 'Gida Disi', 'gida disi',
            'GIDA_DIŞI', 'GİDA_DIŞI', 'GIDA_DISI',
            'GIDA-DIŞI', 'GİDA-DIŞI', 'Gıda-Dışı', 'GIDA-DISI'
        )
        ORDER BY updatedAt ASC, auditDateMillis ASC, createdAt ASC, id ASC
        """
    )
    fun getPartialRevenueAuditsFlow(): Flow<List<InventoryAuditEntity>>

    @Query("SELECT * FROM inventory_audits WHERE category = :category ORDER BY updatedAt DESC, auditDateMillis DESC, createdAt DESC LIMIT 1")
    suspend fun getLatestAuditForCategory(category: String): InventoryAuditEntity?

    @Query(
        """
        SELECT * FROM inventory_audits
        WHERE UPPER(TRIM(category)) = UPPER(TRIM(:category))
          AND LOWER(TRIM(auditPeriod)) = LOWER(TRIM(:period))
          AND auditDateMillis >= :startOfDayMillis
          AND auditDateMillis <= :endOfDayMillis
        ORDER BY updatedAt DESC, createdAt DESC
        LIMIT 1
        """
    )
    suspend fun getAuditByCategoryAndPeriodAndDate(
        category: String,
        period: String,
        startOfDayMillis: Long,
        endOfDayMillis: Long
    ): InventoryAuditEntity?

    @Query("DELETE FROM inventory_audits WHERE id = :id")
    suspend fun deleteAuditById(id: Int)

    @Query("DELETE FROM inventory_audits")
    suspend fun deleteAllAudits()
}
