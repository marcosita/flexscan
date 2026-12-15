package br.com.isol.flexscan.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import br.com.isol.flexscan.data.local.entity.DtcEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DtcDao {
    @Query("SELECT * FROM dtc_records ORDER BY detectedAtMs DESC")
    fun observeAllDtcs(): Flow<List<DtcEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(dtcs: List<DtcEntity>)

    @Query("DELETE FROM dtc_records")
    suspend fun clearAll()
}

