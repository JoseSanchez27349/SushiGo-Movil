package com.example.clinetesushigo.data.repository

import com.example.clinetesushigo.data.api.MenuApiService
import com.example.clinetesushigo.data.model.ItemCarritoPromoRequest
import com.example.clinetesushigo.data.model.PromocionApp
import com.example.clinetesushigo.data.model.ValidarPromoRequest
import com.example.clinetesushigo.data.model.ValidarPromoResponse
import kotlinx.coroutines.CancellationException
import org.json.JSONObject

class PromocionRepository(private val api: MenuApiService) {

    private fun normalizarToken(token: String): String? {
        val limpio = token.trim()
        if (limpio.isEmpty()) return null
        return if (limpio.startsWith("Bearer ", ignoreCase = true)) limpio else "Bearer $limpio"
    }

    suspend fun listarPromocionesDisponibles(token: String): Result<List<PromocionApp>> {
        val bearer = normalizarToken(token)
            ?: return Result.failure(Exception("Sesión no iniciada"))

        return try {
            val response = api.obtenerPromocionesApp(bearerToken = bearer)
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!.promociones)
            } else {
                Result.failure(Exception("No se pudieron cargar las promociones (${response.code()})"))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception("Error de red al obtener promociones: ${e.message}"))
        }
    }

    suspend fun aplicarPromocionAutomaticaEnCarrito(
        token: String,
        subtotalCarrito: Double,
        itemsCarrito: List<ItemCarritoPromoRequest>,
        promocionId: String? = null
    ): Result<ValidarPromoResponse> {
        val bearer = normalizarToken(token)
            ?: return Result.failure(Exception("Sesión no iniciada"))

        return try {
            val request = ValidarPromoRequest(
                promocionId = promocionId,
                subtotal = subtotalCarrito,
                items = itemsCarrito
            )

            val response = api.validarPromocionApp(
                bearerToken = bearer,
                request = request
            )

            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                val mensajeBackend = response.errorBody()?.string()?.let { raw ->
                    try {
                        JSONObject(raw).optString("message", "No se pudo aplicar la promoción")
                    } catch (_: Exception) {
                        "No se pudo aplicar la promoción"
                    }
                } ?: "No se pudo aplicar la promoción"

                Result.failure(Exception(mensajeBackend))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception("Error de conexión al validar la promoción"))
        }
    }
}