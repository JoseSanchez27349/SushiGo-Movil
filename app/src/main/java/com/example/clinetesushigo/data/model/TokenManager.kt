package com.example.clinetesushigo.data.model

import android.content.Context
import android.content.SharedPreferences

class TokenManager(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("sushigo_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_TOKEN = "JWT_TOKEN"
        private const val KEY_REMEMBERED_EMAIL = "REMEMBERED_EMAIL"
        private const val KEY_REMEMBER_USER = "REMEMBER_USER"

        @Volatile
        private var inMemoryToken: String? = null
    }

    fun guardarToken(token: String, recordar: Boolean = true) {
        inMemoryToken = token

        if (recordar) {
            prefs.edit()
                .putString(KEY_TOKEN, token)
                .putBoolean(KEY_REMEMBER_USER, true)
                .apply()
        } else {
            // Solo se mantiene en RAM mientras la app siga abierta; al cerrarla se borra
            prefs.edit()
                .remove(KEY_TOKEN)
                .remove(KEY_REMEMBERED_EMAIL)
                .putBoolean(KEY_REMEMBER_USER, false)
                .apply()
        }
    }

    fun obtenerToken(): String? {
        if (!inMemoryToken.isNullOrBlank()) {
            return inMemoryToken
        }
        val savedToken = prefs.getString(KEY_TOKEN, null)
        if (!savedToken.isNullOrBlank()) {
            inMemoryToken = savedToken
        }
        return savedToken
    }

    fun haySesionActiva(): Boolean {
        return !obtenerToken().isNullOrBlank()
    }

    fun cerrarSesion() {
        inMemoryToken = null
        // Elimina el token pero conserva el correo si "Recordar usuario" estaba activo
        prefs.edit().remove(KEY_TOKEN).apply()
    }

    fun guardarUsuarioRecordado(email: String) {
        prefs.edit()
            .putString(KEY_REMEMBERED_EMAIL, email.trim())
            .putBoolean(KEY_REMEMBER_USER, true)
            .apply()
    }

    fun borrarUsuarioRecordado() {
        prefs.edit()
            .remove(KEY_REMEMBERED_EMAIL)
            .putBoolean(KEY_REMEMBER_USER, false)
            .apply()
    }

    fun obtenerUsuarioRecordado(): String {
        return if (debeRecordarUsuario()) {
            prefs.getString(KEY_REMEMBERED_EMAIL, "") ?: ""
        } else {
            ""
        }
    }

    fun debeRecordarUsuario(): Boolean {
        return prefs.getBoolean(KEY_REMEMBER_USER, false)
    }
}