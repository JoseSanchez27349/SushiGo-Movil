package com.example.clinetesushigo.data.model
import com.google.gson.annotations.SerializedName

data class PromocionesAppResponse(
    val promociones: List<PromocionApp>
)

data class PromocionApp(
    val id: String,
    val titulo: String,
    val descripcion: String? = null,
    val codigo: String,
    val tipoDescuento: String,
    val valorDescuento: Double,
    val montoMinimo: Double = 0.0,
    val fechaFin: String? = null,
    val urlImagen: String? = null,
    val productoId: String,
    val producto: ProductoPromoInfo
)

data class ProductoPromoInfo(
    val id: String,
    val nombre: String,
    val precio: Double = 0.0,
    @SerializedName(value = "urlImagen", alternate = ["url_imagen"])
    val urlImagen: String? = null
)

data class ItemCarritoPromoRequest(
    val productoId: String,
    val cantidad: Int,
    val precio: Double
)

data class ValidarPromoRequest(
    val promocionId: String? = null,
    val subtotal: Double,
    val items: List<ItemCarritoPromoRequest>
)

data class ValidarPromoResponse(
    val valida: Boolean,
    val promocion: PromocionApp,
    val promocionId: String? = null,
    val productoAplicado: String,
    val descuentoAplicado: Double,
    val totalConDescuento: Double
)