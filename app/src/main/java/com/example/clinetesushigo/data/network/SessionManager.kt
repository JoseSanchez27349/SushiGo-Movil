package com.example.clinetesushigo.data.network

import android.content.Context
import com.example.clinetesushigo.data.model.TokenManager

object SessionManager {

    var currentToken: String? = null
        private set

    fun saveToken(context: Context, token: String) {
        currentToken = token
        TokenManager(context).guardarToken(token)
    }

    fun getToken(context: Context): String? {
        val token = TokenManager(context).obtenerToken()
        currentToken = token
        return token
    }

    fun isLoggedIn(context: Context): Boolean {
        return TokenManager(context).haySesionActiva()
    }

    fun clearSession(context: Context) {
        currentToken = null
        TokenManager(context).cerrarSesion()
    }
}