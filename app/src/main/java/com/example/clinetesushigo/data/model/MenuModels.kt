package com.example.clinetesushigo.data.model

import com.example.clinetesushigo.ui.screens.menu.MenuProduct

data class CategoryDto(
    val id: String = "",
    val nombre: String? = "",
    val activa: Boolean? = true
)

data class ProductDto(
    val id: String = "",
    val nombre: String? = "",
    val descripcion: String? = "",
    val precio: Double = 0.0,
    val urlImagen: String? = null,
    val estaDisponible: Boolean? = true,
    val agotado: Boolean? = false,
    val tieneStock: Boolean? = true,
    val proteina: String? = null,
    val esVegetariano: Boolean? = false,
    val esPicante: Boolean? = false,
    val tiempoPreparacion: String? = null,
    val categoriaId: String? = null,
    val categoria: CategoryDto? = null
) {
    fun resolvedCategoryId(): String = categoriaId ?: categoria?.id.orEmpty()

    fun isAvailable(): Boolean =
        (estaDisponible ?: true) && !(agotado ?: false) && (tieneStock ?: true)

    fun toMenuProduct(): MenuProduct {
        val categoryName = categoria?.nombre?.takeIf { it.isNotBlank() } ?: "Platillos"
        val emoji = when (categoryName.lowercase()) {
            "sushi", "rollos" -> "🍣"
            "entradas" -> "🥟"
            "bebidas" -> "🍵"
            "postres" -> "🍡"
            "ramen" -> "🍜"
            "yakimeshi" -> "🍚"
            else -> "🍱"
        }

        return MenuProduct(
            id = id,
            name = nombre?.takeIf { it.isNotBlank() } ?: "Platillo",
            description = descripcion.orEmpty(),
            price = precio.toInt(),
            emoji = emoji,
            category = categoryName,
            protein = proteina?.takeIf { it.isNotBlank() } ?: "Mixto",
            vegetarian = esVegetariano ?: false,
            spicy = esPicante ?: false,
            preparation = tiempoPreparacion?.takeIf { it.isNotBlank() } ?: "15 min",
            imageUrl = urlImagen,
            isAvailable = isAvailable()
        )
    }
}