package com.example.pagoflex.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.pagoflex.data.local.entity.CompromisoGuardadoEntity
import com.example.pagoflex.model.EstadoCompromiso

@Dao
interface CompromisoGuardadoDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardarTodos(items: List<CompromisoGuardadoEntity>)

    @Query("SELECT * FROM compromiso_guardado WHERE rutUsuario = :rut ORDER BY fechaVencimiento")
    suspend fun listarDelUsuario(rut: String): List<CompromisoGuardadoEntity>

    @Query("UPDATE compromiso_guardado SET estado = :estado WHERE folio = :folio")
    suspend fun actualizarEstado(folio: String, estado: EstadoCompromiso)

    @Query("DELETE FROM compromiso_guardado WHERE rutUsuario = :rut")
    suspend fun borrarDelUsuario(rut: String)
}
