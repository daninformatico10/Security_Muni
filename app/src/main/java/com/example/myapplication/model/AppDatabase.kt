package com.example.myapplication.model

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Conversores de tipos para almacenar enumeraciones de dominio en Room SQLite.
 */
class Converters {

    /** Convierte una [CategoriaCaso] a su nombre textual para persistencia. */
    @TypeConverter
    fun desdeCategoria(categoria: CategoriaCaso): String = categoria.name

    /** Convierte un texto almacenado a su valor [CategoriaCaso] correspondiente. */
    @TypeConverter
    fun haciaCategoria(nombre: String): CategoriaCaso {
        return runCatching { CategoriaCaso.valueOf(nombre) }.getOrDefault(CategoriaCaso.OTRO)
    }
}

/**
 * Base de datos local Room para Security_Muni.
 * Almacena las entidades [Usuario] y [CasoSeguridad] como respaldo offline.
 */
@Database(
    entities = [Usuario::class, CasoSeguridad::class],
    version = 4,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    /** Provee el DAO para operaciones sobre usuarios. */
    abstract fun usuarioDao(): UsuarioDao

    /** Provee el DAO para operaciones sobre casos de seguridad. */
    abstract fun casoDao(): CasoDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        /**
         * Migración limpia de versión 3 a 4 agregando la columna `password` en `usuarios`.
         */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE usuarios ADD COLUMN password TEXT NOT NULL DEFAULT ''")
            }
        }

        /**
         * Obtiene la instancia única (Singleton) de la base de datos local.
         */
        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "segurapp_database"
                )
                    .addMigrations(MIGRATION_3_4)
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
