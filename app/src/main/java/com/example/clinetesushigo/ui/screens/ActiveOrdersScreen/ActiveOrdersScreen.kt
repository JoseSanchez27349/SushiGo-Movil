package com.example.clinetesushigo.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.*
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.clinetesushigo.data.model.CartItem
import com.example.clinetesushigo.data.model.Order
import com.example.clinetesushigo.data.network.RetrofitClient
import com.example.clinetesushigo.data.network.SocketManager
import com.example.clinetesushigo.data.repository.OrderManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val Cream = Color(0xFFF8F5F0)
private val WineRed = Color(0xFF9E3038)
private val DarkText = Color(0xFF252525)
private val SoftBrown = Color(0xFF81776D)
private val Beige = Color(0xFFE9E0D5)
private val White = Color.White
private val SuccessGreen = Color(0xFF2E7D32)
private val SuccessBg = Color(0xFFE8F5E9)
private val PrepAmber = Color(0xFFE65100)
private val PrepBg = Color(0xFFFFF3E0)
private val CancelRed = Color(0xFFC62828)
private val CancelBg = Color(0xFFFFEBEE)

private const val CANCEL_WINDOW_MS = 60_000L

@Composable
fun ActiveOrdersScreen(
    onBack: () -> Unit,
    onViewHistory: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var loading by remember { mutableStateOf(true) }
    var refreshing by remember { mutableStateOf(false) }

    val activeOrders = OrderManager.orders.filter { order ->
        val status = order.rawStatus.lowercase().trim()

        status !in listOf(
            "entregado",
            "pagado",
            "cancelado",
            "completed",
            "delivered",
            "cancelled"
        )
    }

    // ANIMACIÓN DE ROTACIÓN PARA EL BOTÓN ACTUALIZAR
    val infiniteTransition = rememberInfiniteTransition(label = "activeRefreshSpin")
    val spinAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spinAngle"
    )

    // PULSO DE CONEXIÓN EN VIVO
    val livePulse by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 950, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "liveDotAlpha"
    )

    LaunchedEffect(Unit) {
        loading = true
        OrderManager.fetchMyOrders()
        loading = false
        SocketManager.conectar()
    }

    DisposableEffect(Unit) {
        SocketManager.onOrderStatusChanged = { ordenId, _, _ ->
            val existe = OrderManager.orders.any { it.id == ordenId }
            if (existe) {
                refreshing = true
            }
        }

        onDispose {
            SocketManager.onOrderStatusChanged = null
        }
    }

    LaunchedEffect(refreshing) {
        if (refreshing) {
            OrderManager.fetchMyOrders(silent = true)
            refreshing = false
        }
    }

    val isSyncing = loading || refreshing || OrderManager.isLoading

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Cream)
            .statusBarsPadding()
    ) {
        // ENCABEZADO
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Pedidos activos",
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Bold,
                        color = DarkText
                    )

                    if (activeOrders.isNotEmpty()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = CircleShape,
                            color = WineRed.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = "${activeOrders.size}",
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = WineRed
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(SuccessGreen.copy(alpha = livePulse))
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Seguimiento en tiempo real con cocina",
                        fontSize = 12.sp,
                        color = SoftBrown
                    )
                }
            }

            Surface(
                onClick = {
                    if (!isSyncing) {
                        scope.launch {
                            refreshing = true
                            OrderManager.fetchMyOrders()
                            refreshing = false
                            Toast.makeText(
                                context,
                                "Estado actualizado",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                },
                shape = RoundedCornerShape(12.dp),
                color = White,
                border = BorderStroke(1.dp, Beige)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "↻",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = WineRed,
                        modifier = Modifier.rotate(if (isSyncing) spinAngle else 0f)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Actualizar",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = WineRed
                    )
                }
            }
        }

        HorizontalDivider(color = Beige)

        val screenState = when {
            loading && activeOrders.isEmpty() -> "loading"
            activeOrders.isEmpty() -> "empty"
            else -> "content"
        }

        Crossfade(
            targetState = screenState,
            animationSpec = tween(durationMillis = 260),
            label = "activeOrdersScreenState"
        ) { state ->
            when (state) {
                "loading" -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = WineRed)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Consultando tus pedidos...",
                                fontSize = 13.sp,
                                color = SoftBrown
                            )
                        }
                    }
                }

                "empty" -> {
                    EmptyActiveOrdersView(onViewHistory = onViewHistory)
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 20.dp,
                            end = 20.dp,
                            top = 16.dp,
                            bottom = 28.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(15.dp)
                    ) {
                        itemsIndexed(
                            items = activeOrders,
                            key = { _, order -> order.id.ifBlank { order.orderNumber } }
                        ) { index, order ->
                            AnimatedActiveOrderCard(
                                index = index,
                                order = order
                            )
                        }

                        item {
                            Spacer(modifier = Modifier.height(4.dp))

                            OutlinedButton(
                                onClick = onViewHistory,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.2.dp, WineRed),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = White,
                                    contentColor = WineRed
                                )
                            ) {
                                Text(
                                    text = "Consultar historial de pedidos",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ======================================
// ESTADO VACÍO ANIMADO
// ======================================

@Composable
private fun EmptyActiveOrdersView(
    onViewHistory: () -> Unit
) {
    val floatTransition = rememberInfiniteTransition(label = "emptyActiveFloat")
    val offsetY by floatTransition.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sushiFloatY"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            modifier = Modifier
                .size(112.dp)
                .graphicsLayer { translationY = offsetY },
            shape = CircleShape,
            color = White,
            border = BorderStroke(1.dp, Beige),
            shadowElevation = 2.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = "🍣",
                    fontSize = 52.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "No tienes pedidos activos",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = DarkText,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Cuando realices un pedido, podrás seguir\nsu preparación paso a paso desde aquí.",
            fontSize = 14.sp,
            color = SoftBrown,
            lineHeight = 20.sp,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(22.dp))

        Button(
            onClick = onViewHistory,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = WineRed,
                contentColor = White
            ),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
        ) {
            Text(
                text = "Ver historial de pedidos",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// ======================================
// TARJETA CON ENTRADA ESCALONADA
// ======================================

@Composable
private fun AnimatedActiveOrderCard(
    index: Int,
    order: Order
) {
    val alpha = remember { Animatable(0f) }
    val slideY = remember { Animatable(28f) }

    LaunchedEffect(order.id.ifBlank { order.orderNumber }) {
        val staggerDelay = (index.coerceAtMost(6)) * 55L
        delay(staggerDelay)
        launch {
            alpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)
            )
        }
        launch {
            slideY.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
    }

    Box(
        modifier = Modifier.graphicsLayer {
            this.alpha = alpha.value
            this.translationY = slideY.value
        }
    ) {
        ActiveOrderCard(order = order)
    }
}

@Composable
private fun ActiveOrderCard(order: Order) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var expanded by remember { mutableStateOf(true) }
    var showCancelDialog by remember { mutableStateOf(false) }
    var isCanceling by remember { mutableStateOf(false) }

    val status = order.rawStatus.lowercase().trim()
    val formattedOrderNumber = "#${order.orderNumber.removePrefix("#")}"

    val currentStep = when (status) {
        "en_preparacion", "preparando" -> 1
        "listo", "preparado", "ready" -> 2
        "entregado", "pagado" -> 3
        else -> 0
    }

    val statusText = when (status) {
        "en_preparacion", "preparando" -> "En preparación"
        "listo", "preparado", "ready" -> "¡Listo para recoger!"
        "entregado", "pagado" -> "Entregado"
        "cancelado" -> "Cancelado"
        else -> "Pedido recibido"
    }

    // TEMPORIZADOR DE 1 MINUTO PARA CANCELACIÓN
    val isInitialStage = currentStep == 0 && order.id.isNotBlank() && order.createdAtMillis > 0L

    fun calculateRemainingMillis(): Long {
        if (!isInitialStage) return 0L
        val elapsed = (System.currentTimeMillis() - order.createdAtMillis).coerceAtLeast(0L)
        return (CANCEL_WINDOW_MS - elapsed).coerceAtLeast(0L)
    }

    var remainingMillis by remember(order.id, order.createdAtMillis, currentStep) {
        mutableLongStateOf(calculateRemainingMillis())
    }

    LaunchedEffect(order.id, order.createdAtMillis, currentStep) {
        if (!isInitialStage) {
            remainingMillis = 0L
            return@LaunchedEffect
        }
        while (true) {
            val left = calculateRemainingMillis()
            remainingMillis = left
            if (left <= 0L) {
                showCancelDialog = false
                break
            }
            delay(250L)
        }
    }

    val canCancel = isInitialStage && remainingMillis > 0L
    val remainingSeconds = ((remainingMillis + 999L) / 1000L).toInt().coerceIn(0, 60)
    val formattedCountdown = String.format("00:%02d", remainingSeconds)

    // DIÁLOGO DE CONFIRMACIÓN DE CANCELACIÓN
    if (showCancelDialog && canCancel) {
        AlertDialog(
            onDismissRequest = { if (!isCanceling) showCancelDialog = false },
            containerColor = White,
            shape = RoundedCornerShape(20.dp),
            title = {
                Text(
                    text = "¿Cancelar orden $formattedOrderNumber?",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = DarkText
                )
            },
            text = {
                Text(
                    text = "Esta acción detendrá tu pedido antes de que entre a preparación. Tiempo restante para cancelar: $formattedCountdown.",
                    fontSize = 13.sp,
                    color = SoftBrown,
                    lineHeight = 19.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (isCanceling) return@Button
                        scope.launch {
                            isCanceling = true
                            val result = OrderManager.cancelOrderAsync(order.id)
                            isCanceling = false
                            showCancelDialog = false

                            result.onSuccess {
                                Toast.makeText(
                                    context,
                                    "Pedido $formattedOrderNumber cancelado",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }.onFailure { error ->
                                Toast.makeText(
                                    context,
                                    error.message ?: "No se pudo cancelar el pedido",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    },
                    enabled = !isCanceling,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CancelRed,
                        contentColor = White
                    )
                ) {
                    if (isCanceling) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text("Sí, cancelar pedido", fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showCancelDialog = false },
                    enabled = !isCanceling
                ) {
                    Text(
                        text = "Conservar pedido",
                        color = SoftBrown,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        )
    }

    val (badgeBg, badgeText) = when (currentStep) {
        2, 3 -> Pair(SuccessBg, SuccessGreen)
        1 -> Pair(PrepBg, PrepAmber)
        else -> Pair(WineRed.copy(alpha = 0.10f), WineRed)
    }

    val isReadyForPickup = currentStep == 2

    val pulseTransition = rememberInfiniteTransition(label = "statusDotPulse")
    val dotAlpha by pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dotAlpha"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = White),
        border = BorderStroke(
            width = if (isReadyForPickup) 1.5.dp else 1.dp,
            color = if (isReadyForPickup) SuccessGreen.copy(alpha = 0.45f) else Beige.copy(alpha = 0.75f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp)
        ) {
            // CABECERA INTERACTIVA
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (order.createdAt.isNotBlank())
                            "ORDEN ACTIVA · ${order.createdAt.uppercase()}"
                        else
                            "NÚMERO DE ORDEN",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.9.sp,
                        color = SoftBrown
                    )

                    Spacer(modifier = Modifier.height(3.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = formattedOrderNumber,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = DarkText
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (expanded) "▴" else "▾",
                            fontSize = 13.sp,
                            color = SoftBrown
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = badgeBg
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(badgeText.copy(alpha = dotAlpha))
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = statusText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = badgeText
                        )
                    }
                }
            }

            // BANNER DESTACADO SI EL PEDIDO YA ESTÁ LISTO PARA RECOGER
            if (isReadyForPickup) {
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = SuccessBg,
                    border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "🎟️", fontSize = 18.sp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Presenta tu orden $formattedOrderNumber en mostrador para recoger tus platillos.",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SuccessGreen,
                            lineHeight = 16.sp
                        )
                    }
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 15.dp),
                color = Beige
            )

            // PROGRESO DEL PEDIDO EN VIVO
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "PROGRESO EN COCINA",
                    color = SoftBrown,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = 0.8.sp
                )
                Text(
                    text = if (isReadyForPickup) "En mostrador" else "~${order.estimatedMinutes} min est.",
                    color = if (isReadyForPickup) SuccessGreen else WineRed,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            OrderProgress(currentStep = currentStep)

            // DETALLE EXPANDIBLE (PLATILLOS E INFORMACIÓN DE RECOGIDA/PAGO)
            if (expanded) {
                if (order.products.isNotEmpty()) {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 15.dp),
                        color = Beige
                    )

                    Text(
                        text = "Platillos (${order.products.sumOf { it.quantity }})",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = DarkText
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        order.products.forEach { product ->
                            ActiveOrderProductRow(product = product)
                        }
                    }
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 15.dp),
                    color = Beige
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ActiveOrderInfoPill(
                        modifier = Modifier.weight(1f),
                        title = "Recogida",
                        value = order.pickupTime
                    )
                    ActiveOrderInfoPill(
                        modifier = Modifier.weight(1f),
                        title = "Método de pago",
                        value = order.paymentMethod
                    )
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 15.dp),
                color = Beige
            )

            // TOTAL DEL PEDIDO
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Total del pedido",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SoftBrown
                )

                Text(
                    text = "$${order.total} MXN",
                    fontSize = 21.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = WineRed
                )
            }

            // VENTANA DE CANCELACIÓN DE 1 MINUTO (SE OCULTA AUTOMÁTICAMENTE AL EXPIRAR)
            AnimatedVisibility(
                visible = canCancel,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Spacer(modifier = Modifier.height(14.dp))

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = CancelBg.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, CancelRed.copy(alpha = 0.25f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "¿Cambiaste de opinión?",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = DarkText
                                )
                                Text(
                                    text = "Disponible por $formattedCountdown min",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = CancelRed
                                )
                            }

                            OutlinedButton(
                                onClick = { showCancelDialog = true },
                                enabled = !isCanceling,
                                shape = RoundedCornerShape(11.dp),
                                border = BorderStroke(1.dp, CancelRed),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = White,
                                    contentColor = CancelRed
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "Cancelar",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveOrderProductRow(product: CartItem) {
    val resolvedImage = RetrofitClient.resolveImageUrl(product.imageUrl)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(10.dp)),
            shape = RoundedCornerShape(10.dp),
            color = Cream
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (!resolvedImage.isNullOrBlank()) {
                    AsyncImage(
                        model = resolvedImage,
                        contentDescription = product.name,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Text(
                        text = product.emoji.ifBlank { "🍣" },
                        fontSize = 20.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = product.name,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = DarkText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${product.quantity} × $${product.price} MXN",
                fontSize = 11.sp,
                color = SoftBrown
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Text(
            text = "$${product.price * product.quantity}",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = DarkText
        )
    }
}

@Composable
private fun ActiveOrderInfoPill(
    title: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = Cream
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
        ) {
            Text(
                text = title,
                fontSize = 10.sp,
                color = SoftBrown
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value.ifBlank { "No disponible" },
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = DarkText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun OrderProgress(currentStep: Int) {
    val activeAccent = if (currentStep >= 2) SuccessGreen else WineRed

    val animatedProgress by animateFloatAsState(
        targetValue = (currentStep / 3f).coerceIn(0f, 1f),
        animationSpec = tween(
            durationMillis = 900,
            easing = FastOutSlowInEasing
        ),
        label = "orderProgress"
    )

    val pulseTransition = rememberInfiniteTransition(label = "stepHalo")
    val haloScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.65f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "haloScale"
    )

    val steps = listOf(
        "Recibido",
        "En preparación",
        "Listo para recoger",
        "Entregado"
    )

    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
        ) {
            val radius = 7.dp.toPx()
            val start = radius + 6.dp.toPx()
            val end = size.width - radius - 6.dp.toPx()
            val centerY = size.height / 2

            // Línea base
            drawLine(
                color = Beige,
                start = Offset(start, centerY),
                end = Offset(end, centerY),
                strokeWidth = 4.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Línea de progreso animada
            drawLine(
                color = activeAccent,
                start = Offset(start, centerY),
                end = Offset(
                    start + (end - start) * animatedProgress,
                    centerY
                ),
                strokeWidth = 4.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Estaciones
            steps.indices.forEach { index ->
                val x = start + (end - start) * index / 3f

                if (index == currentStep && currentStep < 3) {
                    drawCircle(
                        color = activeAccent.copy(alpha = 0.22f),
                        radius = radius * haloScale,
                        center = Offset(x, centerY)
                    )
                }

                drawCircle(
                    color = if (index <= currentStep) activeAccent else Beige,
                    radius = radius,
                    center = Offset(x, centerY)
                )

                if (index <= currentStep) {
                    drawCircle(
                        color = White,
                        radius = 3.dp.toPx(),
                        center = Offset(x, centerY)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            steps.forEachIndexed { index, step ->
                Text(
                    text = step,
                    modifier = Modifier.weight(1f),
                    fontSize = 9.5.sp,
                    lineHeight = 12.sp,
                    textAlign = TextAlign.Center,
                    color = when {
                        index == currentStep -> activeAccent
                        index < currentStep -> DarkText
                        else -> SoftBrown
                    },
                    fontWeight = if (index == currentStep) {
                        FontWeight.Bold
                    } else {
                        FontWeight.Normal
                    }
                )
            }
        }
    }
}