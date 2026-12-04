package com.example.myapplication.model

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

/**
 * Data Access Object (DAO) para la entidad [CasoSeguridad].
 * Provee persistencia offline y respaldo local en SQLite mediante Room.
 */
@Dao
interface CasoDao {

    /** Obtiene todos los casos de seguridad almacenados localmente. */
    @Query("SELECT * FROM casos_seguridad")
    suspend fun obtenerTodos(): List<CasoSeguridad>

    /** Busca un caso específico por su identificador único. */
    @Query("SELECT * FROM casos_seguridad WHERE id = :id LIMIT 1")
    suspend fun obtenerPorId(id: String): CasoSeguridad?

    /** Inserta o actualiza un caso de seguridad en la base local. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarCaso(caso: CasoSeguridad): Long

    /** Inserta o actualiza una lista completa de casos en la base local. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarTodos(casos: List<CasoSeguridad>): List<Long>

    /** Elimina un caso de seguridad por su identificador. */
    @Query("DELETE FROM casos_seguridad WHERE id = :id")
    suspend fun eliminarPorId(id: String): Int

    /** Reemplaza todo el contenido de la tabla local (usado durante sincronización remota). */
    @Query("DELETE FROM casos_seguridad")
    suspend fun eliminarTodos(): Int
}
