package dev.godoy.assistente.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks ORDER BY done ASC, dueAt IS NULL, dueAt ASC, id DESC")
    fun observeAll(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks")
    suspend fun getAll(): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun get(id: Long): TaskEntity?

    @Insert
    suspend fun insert(task: TaskEntity): Long

    @Update
    suspend fun update(task: TaskEntity)

    @Delete
    suspend fun delete(task: TaskEntity)
}

@Dao
interface AlarmDao {
    @Query("SELECT * FROM alarms ORDER BY hour, minute")
    fun observeAll(): Flow<List<AlarmEntity>>

    @Query("SELECT * FROM alarms")
    suspend fun getAll(): List<AlarmEntity>

    @Query("SELECT * FROM alarms WHERE id = :id")
    suspend fun get(id: Long): AlarmEntity?

    @Insert
    suspend fun insert(alarm: AlarmEntity): Long

    @Update
    suspend fun update(alarm: AlarmEntity)

    @Delete
    suspend fun delete(alarm: AlarmEntity)
}

@Dao
interface ChainDao {
    @Transaction
    @Query("SELECT * FROM chains ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<ChainWithSteps>>

    @Transaction
    @Query("SELECT * FROM chains")
    suspend fun getAll(): List<ChainWithSteps>

    @Transaction
    @Query("SELECT * FROM chains WHERE id = :id")
    suspend fun get(id: Long): ChainWithSteps?

    @Insert
    suspend fun insertChain(chain: ChainEntity): Long

    @Update
    suspend fun updateChain(chain: ChainEntity)

    @Delete
    suspend fun deleteChain(chain: ChainEntity)

    @Query("DELETE FROM chain_steps WHERE chainId = :chainId")
    suspend fun deleteSteps(chainId: Long)

    @Insert
    suspend fun insertSteps(steps: List<ChainStepEntity>)

    /** Salva a corrente e substitui todos os passos, renumerando as posições. */
    @Transaction
    suspend fun replace(chain: ChainEntity, steps: List<ChainStepEntity>): Long {
        val id = if (chain.id == 0L) insertChain(chain) else {
            updateChain(chain)
            chain.id
        }
        deleteSteps(id)
        insertSteps(steps.mapIndexed { i, s -> s.copy(id = 0, chainId = id, position = i) })
        return id
    }
}
