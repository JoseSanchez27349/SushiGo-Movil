package com.example.clinetesushigo.data.repository

import android.content.Context
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.clinetesushigo.data.model.CartItem
import com.example.clinetesushigo.data.model.CheckoutRequest
import com.example.clinetesushigo.data.model.Order
import com.example.clinetesushigo.data.network.RetrofitClient
import com.example.clinetesushigo.service.OrderTrackingService
import com.example.clinetesushigo.util.NotificationHelper
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import kotlin.math.abs

data class LiveProgressSnapshot(
    val stepIndex: Int,
    val currentStep: Int,
    val progress: Float,
    val progressPercent: Int,
    val title: String,
    val subtitle: String,
    val statusLabel: String,
    val statusTag: String,
    val pickupLabel: String,
    val remainingMinutes: Int,
    val isReady: Boolean,
    val isCompleted: Boolean
)

object OrderManager {

    val orders = mutableStateListOf<Order>()

    var isLoading by mutableStateOf(false)
        private set

    var lastSyncedOrder by mutableStateOf<Order?>(null)
        private set

    var appContext: Context? = null

    val lastKnownStatuses = mutableMapOf<String, String>()
    val statusStartTimes = mutableMapOf<String, Long>()

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    fun clearSession() {
        orders.clear()
        lastSyncedOrder = null
        lastKnownStatuses.clear()
        statusStartTimes.clear()
        isLoading = false
    }

    fun isActiveOrderStatus(rawStatus: String): Boolean {
        return rawStatus.lowercase().trim() in listOf(
            "pendiente",
            "recibido",
            "recibido_en_cocina",
            "en_espera",
            "en_preparacion",
            "preparando",
            "listo",
            "preparado",
            "ready"
        )
    }

    private fun notificationIdForOrder(order: Order): Int {
        val seed = order.id.ifBlank { order.orderNumber }
        val hashed = abs(seed.hashCode())
        return if (hashed == 0) 9002 else 10_000 + (hashed % 80_000)
    }

    private fun notifyOrderState(order: Order, forceAlert: Boolean) {
        val ctx = appContext ?: return
        val snapshot = computeLiveProgress(order)
        val itemsCount = order.products.sumOf { it.quantity.coerceAtLeast(1) }.coerceAtLeast(1)
        val notifId = notificationIdForOrder(order)

        if (forceAlert) {
            NotificationHelper.showOrderNotification(
                context = ctx,
                notificationId = notifId,
                orderNumber = order.orderNumber.removePrefix("#"),
                statusTag = snapshot.statusTag,
                title = snapshot.title,
                message = snapshot.subtitle,
                totalAmount = order.total,
                itemsCount = itemsCount,
                estimatedMinutes = snapshot.remainingMinutes,
                pickupLabel = snapshot.pickupLabel,
                progressPercent = snapshot.progressPercent,
                currentStep = snapshot.currentStep,
                isCompleted = snapshot.isCompleted,
                targetRoute = "orders"
            )
        }
    }

    fun computeLiveProgress(order: Order): LiveProgressSnapshot {
        val normalized = order.rawStatus.lowercase().trim()
        val key = "${order.id}_$normalized"
        val startTime = statusStartTimes.getOrPut(key) { SystemClock.elapsedRealtime() }
        val elapsedMinutes = ((SystemClock.elapsedRealtime() - startTime) / 60_000f).coerceAtLeast(0f)
        val totalEstMinutes = order.estimatedMinutes.coerceAtLeast(5).toFloat()
        val cleanNumber = order.orderNumber.removePrefix("#")
        val pickupText = order.pickupTime.ifBlank { "Lo antes posible" }

        return when (normalized) {
            "en_preparacion", "preparando" -> {
                val stageFraction = (elapsedMinutes / totalEstMinutes).coerceIn(0f, 0.92f)
                val progress = 0.30f + (stageFraction * 0.55f)
                val remaining = (totalEstMinutes - elapsedMinutes).toInt().coerceAtLeast(1)
                LiveProgressSnapshot(
                    stepIndex = 1,
                    currentStep = 1,
                    progress = progress,
                    progressPercent = (progress * 100).toInt(),
                    title = "Preparando tu pedido #$cleanNumber",
                    subtitle = "Nuestros chefs están preparando tus platillos (~$remaining min)",
                    statusLabel = "En preparación",
                    statusTag = "EN PREPARACIÓN",
                    pickupLabel = pickupText,
                    remainingMinutes = remaining,
                    isReady = false,
                    isCompleted = false
                )
            }

            "listo", "preparado", "ready" -> {
                LiveProgressSnapshot(
                    stepIndex = 2,
                    currentStep = 2,
                    progress = 0.95f,
                    progressPercent = 95,
                    title = "¡Pedido #$cleanNumber listo!",
                    subtitle = "Ya puedes pasar a mostrador a recoger tu orden",
                    statusLabel = "Listo para recoger",
                    statusTag = "LISTO",
                    pickupLabel = "¡Listo en mostrador!",
                    remainingMinutes = 0,
                    isReady = true,
                    isCompleted = false
                )
            }

            "entregado", "pagado", "completed", "delivered" -> {
                LiveProgressSnapshot(
                    stepIndex = 3,
                    currentStep = 3,
                    progress = 1f,
                    progressPercent = 100,
                    title = "Pedido #$cleanNumber entregado",
                    subtitle = "¡Buen provecho! Gracias por pedir en SushiGo",
                    statusLabel = "Entregado",
                    statusTag = "ENTREGADO",
                    pickupLabel = "Entregado",
                    remainingMinutes = 0,
                    isReady = true,
                    isCompleted = true
                )
            }

            else -> {
                val stageFraction = (elapsedMinutes / 2f).coerceIn(0f, 0.9f)
                val progress = 0.12f + (stageFraction * 0.15f)
                LiveProgressSnapshot(
                    stepIndex = 0,
                    currentStep = 0,
                    progress = progress,
                    progressPercent = (progress * 100).toInt(),
                    title = "Pedido #$cleanNumber recibido",
                    subtitle = "Tu orden está en fila para entrar a cocina (~${order.estimatedMinutes} min)",
                    statusLabel = "Recibido",
                    statusTag = "RECIBIDO",
                    pickupLabel = pickupText,
                    remainingMinutes = order.estimatedMinutes,
                    isReady = false,
                    isCompleted = false
                )
            }
        }
    }

    fun createOrder(
        pickupTime: String,
        paymentMethod: String,
        comments: String = ""
    ): Order {
        val productsSnapshot = CartManager.cartItems.map { it.copy() }
        val totalSnapshot = CartManager.getTotalWithDiscount()
        return createOrder(
            products = productsSnapshot,
            total = totalSnapshot,
            pickupTime = pickupTime,
            paymentMethod = paymentMethod
        )
    }

    fun createOrder(
        products: List<CartItem>,
        total: Int,
        pickupTime: String,
        paymentMethod: String
    ): Order {
        val now = System.currentTimeMillis()
        val order = Order(
            id = UUID.randomUUID().toString(),
            orderNumber = UUID.randomUUID().toString().take(8).uppercase(),
            products = products.map { it.copy() },
            total = total,
            pickupTime = pickupTime,
            paymentMethod = paymentMethod,
            status = "Recibido",
            rawStatus = "pendiente",
            estimatedMinutes = 15,
            createdAt = "Hoy",
            createdAtMillis = now
        )

        lastKnownStatuses[order.id] = "pendiente"
        statusStartTimes["${order.id}_pendiente"] = SystemClock.elapsedRealtime()

        orders.add(0, order)
        lastSyncedOrder = order
        CartManager.cartItems.clear()
        CartManager.removerPromocion()

        appContext?.let { OrderTrackingService.start(it) }
        notifyOrderState(order, forceAlert = true)
        return order
    }

    suspend fun createOrderAsync(
        pickupTime: String,
        paymentMethod: String,
        comments: String = ""
    ): Result<Order> {
        return try {
            val productsSnapshot = CartManager.cartItems.map { it.copy() }
            val subtotalSnapshot = productsSnapshot.sumOf { it.price * it.quantity }
            val discountSnapshot = CartManager.getDiscountInt().coerceAtMost(subtotalSnapshot)
            val totalSnapshot = (subtotalSnapshot - discountSnapshot).coerceAtLeast(0)

            if (productsSnapshot.any { it.productoId.isBlank() }) {
                return Result.failure(
                    Exception("Hay productos sin ID de servidor. Agrégalos desde el botón + de Menú.")
                )
            }

            val cleanComments = comments.trim()
            val notasCheckout = if (cleanComments.isNotBlank()) {
                "Horario de recogida: $pickupTime | Comentarios: $cleanComments"
            } else {
                "Horario de recogida: $pickupTime"
            }

            val response = RetrofitClient.cartApiService.checkout(
                CheckoutRequest(
                    metodoPago = paymentMethod.lowercase(),
                    notas = notasCheckout
                )
            )

            if (response.isSuccessful) {
                val root = response.body()?.asJsonObject
                val orderObj = when {
                    root == null -> null
                    root.has("orden") && root.get("orden").isJsonObject -> root.getAsJsonObject("orden")
                    root.has("data") && root.get("data").isJsonObject -> root.getAsJsonObject("data")
                    else -> root
                }

                val orderId = orderObj?.get("id")?.takeIf { !it.isJsonNull }?.asString.orEmpty()
                val folioRaw = orderObj?.get("folio")?.takeIf { !it.isJsonNull }?.asString
                val orderNumber = if (!folioRaw.isNullOrBlank()) {
                    folioRaw
                } else {
                    UUID.randomUUID().toString().take(8).uppercase()
                }

                val rawEstado = orderObj?.get("estado")?.takeIf { !it.isJsonNull }?.asString ?: "pendiente"
                val totalBackend = orderObj?.get("total")?.takeIf { !it.isJsonNull }?.asDouble?.toInt()
                val finalOrderTotal = when {
                    discountSnapshot > 0 && (totalBackend == null || totalBackend >= subtotalSnapshot) -> totalSnapshot
                    totalBackend != null && totalBackend > 0 -> totalBackend
                    else -> totalSnapshot
                }

                val creadoEnRaw = orderObj?.get("creadoEn")?.takeIf { !it.isJsonNull }?.asString
                val parsedMillis = parseIsoToMillis(creadoEnRaw)
                val finalCreatedMillis = if (parsedMillis > 0L) parsedMillis else System.currentTimeMillis()

                val order = Order(
                    id = orderId,
                    orderNumber = orderNumber,
                    products = productsSnapshot,
                    total = finalOrderTotal,
                    pickupTime = pickupTime,
                    paymentMethod = paymentMethod,
                    status = mapStatusLabel(rawEstado),
                    rawStatus = rawEstado,
                    estimatedMinutes = 15,
                    createdAt = "Hoy",
                    createdAtMillis = finalCreatedMillis
                )

                val keySeed = orderId.ifBlank { orderNumber }
                lastKnownStatuses[keySeed] = rawEstado.lowercase().trim()
                statusStartTimes["${keySeed}_${rawEstado.lowercase().trim()}"] = SystemClock.elapsedRealtime()

                orders.add(0, order)
                lastSyncedOrder = order
                CartManager.cartItems.clear()
                CartManager.removerPromocion()

                appContext?.let { OrderTrackingService.start(it) }
                notifyOrderState(order, forceAlert = true)

                Result.success(order)
            } else {
                val errorRaw = response.errorBody()?.string()
                val msg = try {
                    JSONObject(errorRaw ?: "").getString("message")
                } catch (_: Exception) {
                    "No se pudo procesar el pedido (Error ${response.code()})"
                }
                Result.failure(Exception(msg))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Error de conexión: ${e.localizedMessage ?: "Verifica tu red"}"))
        }
    }

    suspend fun cancelOrderAsync(orderId: String): Result<Unit> {
        return try {
            val localOrder = orders.find { it.id == orderId }
            if (localOrder != null && localOrder.createdAtMillis > 0L) {
                val elapsed = System.currentTimeMillis() - localOrder.createdAtMillis
                if (elapsed > 60_000L) {
                    return Result.failure(
                        Exception("El tiempo límite de 1 minuto para cancelar este pedido ha expirado.")
                    )
                }
            }

            val response = RetrofitClient.cartApiService.cancelarOrden(orderId)

            if (response.isSuccessful) {
                val index = orders.indexOfFirst { it.id == orderId }
                if (index != -1) {
                    orders[index] = orders[index].copy(
                        status = "Cancelado",
                        rawStatus = "cancelado"
                    )
                }
                lastKnownStatuses.remove(orderId)
                fetchMyOrders(silent = true)
                Result.success(Unit)
            } else {
                val errorRaw = response.errorBody()?.string()
                val msg = try {
                    JSONObject(errorRaw ?: "").getString("message")
                } catch (_: Exception) {
                    "No se pudo cancelar el pedido (Error ${response.code()})"
                }
                Result.failure(Exception(msg))
            }
        } catch (_: Exception) {
            Result.failure(Exception("Error de conexión al cancelar el pedido."))
        }
    }

    suspend fun fetchMyOrders(silent: Boolean = false) {
        if (!silent) isLoading = true

        try {
            val response = RetrofitClient.cartApiService.obtenerMisOrdenes()
            if (response.isSuccessful) {
                val parsedList = parseOrdersResponse(response.body())

                parsedList.forEach { order ->
                    val keySeed = order.id.ifBlank { order.orderNumber }
                    if (keySeed.isNotBlank()) {
                        val normalized = order.rawStatus.lowercase().trim()
                        val previous = lastKnownStatuses[keySeed]
                        if (previous != normalized) {
                            lastKnownStatuses[keySeed] = normalized
                            statusStartTimes["${keySeed}_$normalized"] = SystemClock.elapsedRealtime()
                            if (previous != null) {
                                notifyOrderState(order, forceAlert = true)
                            }
                        }
                    }
                }

                val localOnlyOrders = orders.filter { local ->
                    parsedList.none { remote ->
                        (remote.id.isNotBlank() && remote.id == local.id) ||
                                remote.orderNumber.equals(local.orderNumber, ignoreCase = true)
                    } && isActiveOrderStatus(local.rawStatus)
                }

                orders.clear()
                orders.addAll(localOnlyOrders + parsedList)
            }
        } catch (_: Exception) {
            // Mantiene el estado local en caso de fallo temporal de red
        } finally {
            if (!silent) isLoading = false
        }
    }

    fun reorder(order: Order) {
        for (item in order.products) {
            repeat(item.quantity.coerceAtLeast(1)) {
                CartManager.addProduct(
                    productoId = item.productoId,
                    name = item.name,
                    description = item.description,
                    price = item.price,
                    emoji = item.emoji,
                    imageUrl = item.imageUrl
                )
            }
        }
    }

    private fun parseOrdersResponse(element: JsonElement?): List<Order> {
        if (element == null) return emptyList()

        val array = when {
            element.isJsonArray -> element.asJsonArray
            element.isJsonObject -> {
                val obj = element.asJsonObject
                when {
                    obj.has("ordenes") && obj.get("ordenes").isJsonArray ->
                        obj.getAsJsonArray("ordenes")
                    obj.has("data") && obj.get("data").isJsonArray ->
                        obj.getAsJsonArray("data")
                    obj.has("data") && obj.get("data").isJsonObject -> {
                        val dataObj = obj.getAsJsonObject("data")
                        if (dataObj.has("ordenes") && dataObj.get("ordenes").isJsonArray) {
                            dataObj.getAsJsonArray("ordenes")
                        } else return emptyList()
                    }
                    else -> return emptyList()
                }
            }
            else -> return emptyList()
        }

        val result = mutableListOf<Order>()

        for (entry in array) {
            if (!entry.isJsonObject) continue
            val obj = entry.asJsonObject

            val id = obj.get("id")?.takeIf { !it.isJsonNull }?.asString.orEmpty()
            val folio = obj.get("folio")?.takeIf { !it.isJsonNull }?.asString
            val orderNumber = if (!folio.isNullOrBlank()) {
                folio
            } else {
                id.take(8).uppercase().ifBlank { "ORDEN" }
            }

            val rawStatus = obj.get("estado")?.takeIf { !it.isJsonNull }?.asString ?: "pendiente"
            val total = obj.get("total")?.takeIf { !it.isJsonNull }?.asDouble?.toInt() ?: 0

            val metodoPagoRaw = obj.get("metodoPago")?.takeIf { !it.isJsonNull }?.asString.orEmpty()
            val paymentMethod = metodoPagoRaw.replaceFirstChar {
                if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString()
            }.ifBlank { "Efectivo" }

            val notasRaw = obj.get("notas")?.takeIf { !it.isJsonNull }?.asString.orEmpty()
            val pickupTime = if (notasRaw.contains("Horario de recogida:")) {
                notasRaw.substringAfter("Horario de recogida:")
                    .substringBefore("|")
                    .trim()
                    .ifBlank { "Lo antes posible" }
            } else {
                "Lo antes posible"
            }

            val creadoEnRaw = obj.get("creadoEn")?.takeIf { !it.isJsonNull }?.asString
            val createdAtMillis = parseIsoToMillis(creadoEnRaw)
            val createdAtLabel = formatCreatedDate(createdAtMillis)

            val products = parseOrderDetails(obj)

            result.add(
                Order(
                    id = id,
                    orderNumber = orderNumber,
                    products = products,
                    total = total,
                    pickupTime = pickupTime,
                    paymentMethod = paymentMethod,
                    status = mapStatusLabel(rawStatus),
                    rawStatus = rawStatus,
                    estimatedMinutes = 15,
                    createdAt = createdAtLabel,
                    createdAtMillis = createdAtMillis
                )
            )
        }

        return result
    }

    private fun parseOrderDetails(orderObj: JsonObject): List<CartItem> {
        val detallesArray = orderObj.get("detalles")?.takeIf { it.isJsonArray }?.asJsonArray
            ?: return emptyList()

        val items = mutableListOf<CartItem>()

        for (detailEntry in detallesArray) {
            if (!detailEntry.isJsonObject) continue
            val detailObj = detailEntry.asJsonObject

            val quantity = detailObj.get("cantidad")?.takeIf { !it.isJsonNull }?.asInt ?: 1
            val unitPrice = detailObj.get("precioUnitario")?.takeIf { !it.isJsonNull }?.asDouble?.toInt()

            val prodObj = detailObj.get("producto")?.takeIf { it.isJsonObject }?.asJsonObject
            val productoId = prodObj?.get("id")?.takeIf { !it.isJsonNull }?.asString
                ?: detailObj.get("productoId")?.takeIf { !it.isJsonNull }?.asString.orEmpty()

            val name = prodObj?.get("nombre")?.takeIf { !it.isJsonNull }?.asString ?: "Platillo"
            val description = prodObj?.get("descripcion")?.takeIf { !it.isJsonNull }?.asString.orEmpty()
            val price = unitPrice
                ?: prodObj?.get("precio")?.takeIf { !it.isJsonNull }?.asDouble?.toInt()
                ?: 0
            val imageUrl = prodObj?.get("urlImagen")?.takeIf { !it.isJsonNull }?.asString

            val categoryName = when (val cat = prodObj?.get("categoria")) {
                null -> ""
                else -> when {
                    cat.isJsonObject -> cat.asJsonObject.get("nombre")?.takeIf { !it.isJsonNull }?.asString.orEmpty()
                    cat.isJsonPrimitive -> cat.asString
                    else -> ""
                }
            }

            val emoji = when (categoryName.lowercase()) {
                "sushi", "rollos" -> "🍣"
                "entradas" -> "🥟"
                "bebidas" -> "🍵"
                "postres" -> "🍡"
                "ramen" -> "🍜"
                "yakimeshi" -> "🍚"
                else -> "🍱"
            }

            items.add(
                CartItem(
                    productoId = productoId,
                    name = name,
                    description = description,
                    price = price,
                    quantity = quantity,
                    emoji = emoji,
                    imageUrl = imageUrl
                )
            )
        }

        return items
    }

    fun mapStatusLabel(rawStatus: String): String {
        return when (rawStatus.lowercase().trim()) {
            "pendiente", "recibido", "recibido_en_cocina" -> "Recibido"
            "en_preparacion", "preparando" -> "En preparación"
            "listo", "preparado", "ready" -> "Listo para recoger"
            "entregado", "completed", "delivered" -> "Entregado"
            "pagado" -> "Pagado"
            "cancelado", "cancelled" -> "Cancelado"
            else -> "Recibido"
        }
    }

    private fun parseIsoToMillis(isoString: String?): Long {
        if (isoString.isNullOrBlank()) return 0L
        val formats = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
            "yyyy-MM-dd'T'HH:mm:ssXXX"
        )
        for (pattern in formats) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                val date = sdf.parse(isoString)
                if (date != null) return date.time
            } catch (_: Exception) {
            }
        }
        return 0L
    }

    private fun formatCreatedDate(millis: Long): String {
        if (millis <= 0L) return ""
        val now = System.currentTimeMillis()
        val dayMs = 86_400_000L
        val calNow = SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date(now))
        val calOrder = SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date(millis))
        val calYesterday = SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date(now - dayMs))

        return when (calOrder) {
            calNow -> "Hoy"
            calYesterday -> "Ayer"
            else -> SimpleDateFormat("dd MMM yyyy", Locale("es", "MX")).format(Date(millis))
        }
    }
}