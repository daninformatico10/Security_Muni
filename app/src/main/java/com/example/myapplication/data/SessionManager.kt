package com.example.myapplication.data

import android.content.Context
import android.content.SharedPreferences

/**
 * Contrato de almacenamiento local de sesión para desacoplar la lógica de negocio
 * de [LoginViewModel] respecto del framework de Android ([SharedPreferences]).
 */
interface SessionStorage {
    /** Indica si existe una sesión iniciada previamente. */
    fun isLoggedIn(): Boolean

    /** Nombre o correo del usuario con sesión activa, o `null` si no hay sesión. */
    fun getUsername(): String?

    /** Persiste el estado de sesión iniciada para el usuario indicado. */
    fun saveSession(username: String)

    /** Elimina la sesión almacenada al cerrar sesión. */
    fun clearSession()
}

/**
 * Implementación de [SessionStorage] basada en [SharedPreferences] para Security_Muni.
 *
 * Por seguridad, únicamente persiste el indicador de sesión activa y el identificador
 * del usuario; nunca almacena contraseñas en disco.
 */
class SessionManager(context: Context) : SessionStorage {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun isLoggedIn(): Boolean = prefs.getBoolean(KEY_LOGGED_IN, false)

    override fun getUsername(): String? = prefs.getString(KEY_USERNAME, null)

    override fun saveSession(username: String) {
        prefs.edit()
            .putBoolean(KEY_LOGGED_IN, true)
            .putString(KEY_USERNAME, username)
            .apply()
    }

    override fun clearSession() {
        prefs.edit().clear().apply()
    }

    private companion object {
        const val PREFS_NAME = "segurapp_session"
        const val KEY_LOGGED_IN = "is_logged_in"
        const val KEY_USERNAME = "username"
    }
}
