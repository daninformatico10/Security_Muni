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

    @TypeConverter
    fun desdeCategoria(categoria: CategoriaCaso): String = categoria.name

    @TypeConverter
    fun haciaCategoria(nombre: String): CategoriaCaso {
        return runCatching { CategoriaCaso.valueOf(nombre) }.getOrDefault(CategoriaCaso.OTRO)
    }
}

/**
 * Base de datos local Room para Security_Muni (caché y respaldo ante desconexión).
 */
@Database(
    entities = [Usuario::class, CasoSeguridad::class],
    version = 5,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun usuarioDao(): UsuarioDao

    abstract fun casoDao(): CasoDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE usuarios ADD COLUMN password TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE casos_seguridad ADD COLUMN fechaRegistro TEXT NOT NULL DEFAULT ''")
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "segurapp_database"
                )
                    .addMigrations(MIGRATION_3_4, MIGRATION_4_5)
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
