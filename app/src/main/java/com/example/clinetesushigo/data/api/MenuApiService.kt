package com.example.clinetesushigo.data.api

import com.example.clinetesushigo.data.model.PromocionesAppResponse
import com.example.clinetesushigo.data.model.ValidarPromoRequest
import com.example.clinetesushigo.data.model.ValidarPromoResponse
import com.google.gson.JsonElement
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST

interface MenuApiService {

    @GET("api/v1/categorias")
    suspend fun obtenerCategorias(): Response<JsonElement>

    @GET("api/v1/productos")
    suspend fun obtenerProductos(): Response<JsonElement>

    @GET("api/v1/promociones/app")
    suspend fun obtenerPromocionesApp(
        @Header("Authorization") bearerToken: String,
        @Header("x-app-origen") origen: String = "movil"
    ): Response<PromocionesAppResponse>

    @POST("api/v1/promociones/validar")
    suspend fun validarPromocionApp(
        @Header("Authorization") bearerToken: String,
        @Header("x-app-origen") origen: String = "movil",
        @Body request: ValidarPromoRequest
    ): Response<ValidarPromoResponse>
}