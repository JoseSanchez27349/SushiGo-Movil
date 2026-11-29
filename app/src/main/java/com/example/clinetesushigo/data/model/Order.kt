package com.example.clinetesushigo.data.model

data class Order(
    val id: String,
    val orderNumber: String,
    val products: List<CartItem>,
    val total: Int,
    val pickupTime: String,
    val paymentMethod: String,
    val status: String,
    val rawStatus: String,
    val estimatedMinutes: Int,
    val createdAt: String,
    val createdAtMillis: Long = 0L
)