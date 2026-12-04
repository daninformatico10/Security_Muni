package com.example.myapplication.model

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

/**
 * Data Access Object para la entidad [Usuario].
 * Define las operaciones de acceso a datos sobre la tabla de usuarios.
 */
@Dao
interface UsuarioDao {

    /** Inserta un nuevo usuario en la base de datos y retorna su id. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarUsuario(usuario: Usuario): Long

    /** Obtiene todos los usuarios registrados. */
    @Query("SELECT * FROM usuarios")
    suspend fun obtenerTodos(): List<Usuario>

    /** Busca un usuario por su correo electrónico. */
    @Query("SELECT * FROM usuarios WHERE correo = :correo LIMIT 1")
    suspend fun buscarPorCorreo(correo: String): Usuario?
}
