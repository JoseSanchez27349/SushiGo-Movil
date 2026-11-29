package com.example.clinetesushigo.ui.screens.orders

import android.widget.Toast
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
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
private val CancelRed = Color(0xFFC62828)
private val CancelBg = Color(0xFFFFEBEE)

@Composable
fun OrdersScreen(
    onBack: () -> Unit,
    onOpenCart: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val orders = OrderManager.orders
    var selectedFilter by remember { mutableStateOf("Todos") }

    // SOLAMENTE MOSTRAR PEDIDOS DEL HISTORIAL
    val historyOrders = orders.filterNot { order ->
        order.rawStatus.lowercase() in listOf(
            "pendiente",
            "pending",
            "en_espera",
            "en_preparacion",
            "listo",
            "preparado",
            "recibido",
            "recibido_en_cocina",
            "processing",
            "ready"
        )
    }

    val filteredHistory = remember(historyOrders, selectedFilter) {
        when (selectedFilter) {
            "Completados" -> historyOrders.filter {
                it.rawStatus.lowercase() in listOf("entregado", "pagado", "completado")
            }
            "Cancelados" -> historyOrders.filter {
                it.rawStatus.lowercase() == "cancelado"
            }
            else -> historyOrders
        }
    }

    // ANIMACIÓN DE ROTACIÓN PARA EL BOTÓN ACTUALIZAR
    val infiniteTransition = rememberInfiniteTransition(label = "refreshSpin")
    val spinAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spinAngle"
    )

    // CARGAR HISTORIAL AL ENTRAR
    LaunchedEffect(Unit) {
        OrderManager.fetchMyOrders()
    }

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
                        text = "Historial de pedidos",
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Bold,
                        color = DarkText
                    )

                    if (historyOrders.isNotEmpty()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = CircleShape,
                            color = WineRed.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = "${historyOrders.size}",
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = WineRed
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Consulta tus compras y vuelve a pedir en un toque",
                    fontSize = 12.sp,
                    color = SoftBrown
                )
            }

            Surface(
                onClick = {
                    if (!OrderManager.isLoading) {
                        scope.launch {
                            OrderManager.fetchMyOrders()
                            Toast.makeText(
                                context,
                                "Historial actualizado",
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
                        modifier = Modifier.rotate(if (OrderManager.isLoading) spinAngle else 0f)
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

        // FILTROS RÁPIDOS (SI HAY PEDIDOS EN EL HISTORIAL)
        if (historyOrders.isNotEmpty()) {
            val filters = listOf("Todos", "Completados", "Cancelados")
            LazyRow(
                contentPadding = PaddingValues(horizontal = 22.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 12.dp)
            ) {
                items(filters) { filter ->
                    val selected = selectedFilter == filter
                    FilterChip(
                        selected = selected,
                        onClick = { selectedFilter = filter },
                        label = {
                            Text(
                                text = filter,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = White,
                            labelColor = DarkText,
                            selectedContainerColor = WineRed,
                            selectedLabelColor = White
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = Beige,
                            selectedBorderColor = WineRed
                        )
                    )
                }
            }
        }

        HorizontalDivider(color = Beige)

        val screenState = when {
            OrderManager.isLoading && orders.isEmpty() -> "loading"
            filteredHistory.isEmpty() -> "empty"
            else -> "content"
        }

        Crossfade(
            targetState = screenState,
            animationSpec = tween(durationMillis = 260),
            label = "ordersScreenState"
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
                                text = "Cargando tu historial...",
                                fontSize = 13.sp,
                                color = SoftBrown
                            )
                        }
                    }
                }

                "empty" -> {
                    EmptyHistoryView(
                        hasAnyHistory = historyOrders.isNotEmpty(),
                        selectedFilter = selectedFilter,
                        onResetFilter = { selectedFilter = "Todos" },
                        onExploreMenu = onBack
                    )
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
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        itemsIndexed(
                            items = filteredHistory,
                            key = { _, order -> order.id.ifBlank { order.orderNumber } }
                        ) { index, order ->
                            AnimatedOrderCard(
                                index = index,
                                order = order,
                                onReorder = {
                                    OrderManager.reorder(order)
                                    Toast.makeText(
                                        context,
                                        "Platillos agregados a tu carrito",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    onOpenCart()
                                }
                            )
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
private fun EmptyHistoryView(
    hasAnyHistory: Boolean,
    selectedFilter: String,
    onResetFilter: () -> Unit,
    onExploreMenu: () -> Unit
) {
    val floatTransition = rememberInfiniteTransition(label = "emptyFloat")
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
            text = if (hasAnyHistory) {
                "Sin pedidos en \"$selectedFilter\""
            } else {
                "Tu historial está vacío"
            },
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = DarkText,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = if (hasAnyHistory) {
                "Prueba cambiando el filtro para ver tus demás órdenes."
            } else {
                "Cuando completes tus pedidos,\naparecerán aquí para volver a pedirlos fácilmente."
            },
            fontSize = 14.sp,
            color = SoftBrown,
            lineHeight = 20.sp,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(22.dp))

        Button(
            onClick = if (hasAnyHistory) onResetFilter else onExploreMenu,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = WineRed,
                contentColor = White
            ),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
        ) {
            Text(
                text = if (hasAnyHistory) "Ver todos los pedidos" else "Explorar el menú",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// ======================================
// TARJETA DE PEDIDO CON ENTRADA ESCALONADA
// ======================================

@Composable
private fun AnimatedOrderCard(
    index: Int,
    order: Order,
    onReorder: () -> Unit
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
        OrderCard(
            order = order,
            onReorder = onReorder
        )
    }
}

@Composable
private fun OrderCard(
    order: Order,
    onReorder: () -> Unit
) {
    var expanded by remember { mutableStateOf(true) }
    val raw = order.rawStatus.lowercase()

    val (badgeBg, badgeText) = when (raw) {
        "entregado", "pagado", "completado" -> Pair(SuccessBg, SuccessGreen)
        "cancelado" -> Pair(CancelBg, CancelRed)
        else -> Pair(WineRed.copy(alpha = 0.10f), WineRed)
    }

    val interactionSource = remember { MutableInteractionSource() }
    val isReorderPressed by interactionSource.collectIsPressedAsState()
    val buttonScale by animateFloatAsState(
        targetValue = if (isReorderPressed) 0.97f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "reorderScale"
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
        border = BorderStroke(1.dp, Beige.copy(alpha = 0.75f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp)
        ) {
            // CABECERA INTERACTIVA (TOCAR PARA CONTRAER/EXPANDIR)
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
                            "COMPRA · ${order.createdAt.uppercase()}"
                        else
                            "NÚMERO DE PEDIDO",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.9.sp,
                        color = SoftBrown
                    )

                    Spacer(modifier = Modifier.height(3.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "#${order.orderNumber.removePrefix("#")}",
                            fontSize = 20.sp,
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
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(badgeText)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = order.status,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = badgeText
                        )
                    }
                }
            }

            if (expanded) {
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 14.dp),
                    color = Beige
                )

                // PLATILLOS CON IMAGEN / EMOJI
                Text(
                    text = "Platillos (${order.products.sumOf { it.quantity }})",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = DarkText
                )

                Spacer(modifier = Modifier.height(10.dp))

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    order.products.forEach { product ->
                        OrderProductMiniRow(product = product)
                    }
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 14.dp),
                    color = Beige
                )

                // INFORMACIÓN DE PAGO Y RECOGIDA EN CAJAS SUAVES
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OrderInfoPill(
                        modifier = Modifier.weight(1f),
                        title = "Recogida",
                        value = order.pickupTime
                    )
                    OrderInfoPill(
                        modifier = Modifier.weight(1f),
                        title = "Método de pago",
                        value = order.paymentMethod
                    )
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 14.dp),
                color = Beige
            )

            // TOTAL
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Total pagado",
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

            // VOLVER A PEDIR
            if (order.products.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))

                OutlinedButton(
                    onClick = onReorder,
                    interactionSource = interactionSource,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .graphicsLayer {
                            scaleX = buttonScale
                            scaleY = buttonScale
                        },
                    shape = RoundedCornerShape(13.dp),
                    border = BorderStroke(1.2.dp, WineRed),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = WineRed.copy(alpha = 0.05f),
                        contentColor = WineRed
                    )
                ) {
                    Text(
                        text = "↻  Volver a pedir",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun OrderProductMiniRow(product: CartItem) {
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
private fun OrderInfoPill(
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