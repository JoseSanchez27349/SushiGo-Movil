package com.example.clinetesushigo.ui.screens.checkout

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.clinetesushigo.data.model.CartItem
import com.example.clinetesushigo.data.model.Order
import com.example.clinetesushigo.data.model.TokenManager
import com.example.clinetesushigo.data.network.RetrofitClient
import com.example.clinetesushigo.data.repository.CartManager
import com.example.clinetesushigo.data.repository.OrderManager
import kotlinx.coroutines.launch

private val Cream = Color(0xFFF8F5F0)
private val WineRed = Color(0xFF9E3038)
private val DarkText = Color(0xFF252525)
private val SoftBrown = Color(0xFF81776D)
private val Beige = Color(0xFFE9E0D5)
private val White = Color.White
private val PromoGreen = Color(0xFF1E7E48)

@Composable
fun CheckoutScreen(
    onBack: () -> Unit,
    onConfirmOrder: (order: Order) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tokenManager = remember { TokenManager(context) }

    LaunchedEffect(Unit) {
        CartManager.refreshPromotionsFromBackend(tokenManager)
    }

    val cartItems = CartManager.cartItems
    val subtotal = CartManager.getTotal()
    val activePromo = CartManager.promocionActiva
    val appliedPromos = CartManager.promocionesAplicadas
    val discount = CartManager.getDiscountInt()
    val total = CartManager.getTotalWithDiscount()

    val pickupOptions = listOf(
        "Lo antes posible",
        "En 25 min",
        "En 40 min",
        "En 1 hora"
    )

    val paymentOptions = listOf(
        Triple("Efectivo", "💵", "Paga en mostrador al recibir"),
        Triple("Tarjeta", "💳", "Terminal física al recoger"),
        Triple("Transferencia", "📲", "SPEI al momento de entrega")
    )

    val quickNotes = listOf(
        "Con palillos",
        "Salsa soya extra",
        "Jengibre y wasabi",
        "Sin aguacate",
        "Salsa aparte"
    )

    var selectedPickup by remember { mutableStateOf(pickupOptions.first()) }
    var selectedPayment by remember { mutableStateOf("Efectivo") }
    var comments by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = Cream,
        bottomBar = {
            Surface(
                color = White,
                shadowElevation = 10.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 22.dp, vertical = 14.dp)
                ) {
                    if (discount > 0 && (activePromo != null || appliedPromos.isNotEmpty())) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Subtotal",
                                fontSize = 12.sp,
                                color = SoftBrown
                            )
                            Text(
                                text = "$$subtotal MXN",
                                fontSize = 12.sp,
                                color = SoftBrown
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        val promoLabel = when {
                            appliedPromos.size > 1 -> "Promos automáticas (${appliedPromos.size})"
                            activePromo != null -> "Promo automática (${activePromo.producto.nombre})"
                            else -> "Promo automática"
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = promoLabel,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = PromoGreen,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "-$$discount MXN",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = PromoGreen
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Total a pagar",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SoftBrown
                        )
                        Text(
                            text = "$$total MXN",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = WineRed
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Button(
                        onClick = {
                            if (cartItems.isEmpty() || isSubmitting) return@Button
                            scope.launch {
                                isSubmitting = true
                                val promoSummary = if (appliedPromos.size > 1) {
                                    "Promos (${appliedPromos.size}): " +
                                            appliedPromos.joinToString(", ") { "${it.titulo} en ${it.producto.nombre}" } +
                                            " (-$$discount MXN)"
                                } else if (activePromo != null && discount > 0) {
                                    "Promo ${activePromo.titulo} en ${activePromo.producto.nombre} (-$$discount MXN)"
                                } else {
                                    ""
                                }

                                val finalComments = if (promoSummary.isNotBlank() && discount > 0) {
                                    if (comments.isBlank()) promoSummary else "$comments | $promoSummary"
                                } else {
                                    comments
                                }

                                val result = OrderManager.createOrderAsync(
                                    pickupTime = selectedPickup,
                                    paymentMethod = selectedPayment,
                                    comments = finalComments
                                )
                                isSubmitting = false

                                result.onSuccess { createdOrder ->
                                    CartManager.removerPromocion()
                                    onConfirmOrder(createdOrder)
                                }.onFailure { error ->
                                    Toast.makeText(
                                        context,
                                        error.message ?: "No se pudo confirmar el pedido",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            }
                        },
                        enabled = cartItems.isNotEmpty() && !isSubmitting,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(15.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WineRed,
                            contentColor = White
                        )
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = White,
                                strokeWidth = 2.5.dp
                            )
                        } else {
                            Text(
                                text = "Confirmar pedido",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onBack, enabled = !isSubmitting) {
                    Text(
                        text = "‹",
                        fontSize = 32.sp,
                        color = DarkText
                    )
                }

                Column {
                    Text(
                        text = "Finalizar pedido",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = DarkText
                    )
                    Text(
                        text = "Revisa tus platillos y agrega notas para cocina",
                        fontSize = 12.sp,
                        color = SoftBrown
                    )
                }
            }

            SectionTitle(
                title = "Tu orden (${cartItems.sumOf { it.quantity }})",
                subtitle = "Platillos que enviaremos a preparación"
            )

            Spacer(modifier = Modifier.height(10.dp))

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = White),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    cartItems.forEachIndexed { index, item ->
                        CheckoutProductRow(item = item)
                        if (index < cartItems.lastIndex) {
                            HorizontalDivider(color = Beige)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            SectionTitle(
                title = "Comentarios para cocina",
                subtitle = "Opcional · Especifica ingredientes, salsas o cubiertos"
            )

            Spacer(modifier = Modifier.height(10.dp))

            LazyRow(
                contentPadding = PaddingValues(horizontal = 22.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(quickNotes) { suggestion ->
                    val isIncluded = comments.contains(suggestion, ignoreCase = true)
                    FilterChip(
                        selected = isIncluded,
                        onClick = {
                            if (!isIncluded) {
                                comments = if (comments.isBlank()) {
                                    suggestion
                                } else {
                                    "${comments.trim().removeSuffix(",")}, $suggestion"
                                }
                            }
                        },
                        label = {
                            Text(
                                text = "+ $suggestion",
                                fontSize = 11.sp
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = White,
                            labelColor = DarkText,
                            selectedContainerColor = WineRed.copy(alpha = 0.12f),
                            selectedLabelColor = WineRed
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isIncluded,
                            borderColor = Beige,
                            selectedBorderColor = WineRed
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = comments,
                onValueChange = { if (it.length <= 200) comments = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp),
                placeholder = {
                    Text(
                        text = "Ej. Sin cebollín en los rollos, incluir salsa anguila...",
                        fontSize = 13.sp,
                        color = SoftBrown
                    )
                },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(15.dp),
                supportingText = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Text(
                            text = "${comments.length}/200",
                            fontSize = 11.sp,
                            color = SoftBrown
                        )
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = White,
                    focusedContainerColor = White,
                    unfocusedBorderColor = Beige,
                    focusedBorderColor = WineRed,
                    focusedTextColor = DarkText,
                    unfocusedTextColor = DarkText,
                    cursorColor = WineRed
                )
            )

            Spacer(modifier = Modifier.height(18.dp))

            SectionTitle(
                title = "Horario de recogida",
                subtitle = "¿Cuándo pasarás por tu orden?"
            )

            Spacer(modifier = Modifier.height(10.dp))

            LazyRow(
                contentPadding = PaddingValues(horizontal = 22.dp),
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                items(pickupOptions) { option ->
                    val selected = selectedPickup == option
                    FilterChip(
                        selected = selected,
                        onClick = { selectedPickup = option },
                        label = {
                            Text(
                                text = option,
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

            Spacer(modifier = Modifier.height(22.dp))

            SectionTitle(
                title = "Método de pago",
                subtitle = "Liquidación en sucursal al recoger"
            )

            Spacer(modifier = Modifier.height(10.dp))

            Column(
                modifier = Modifier.padding(horizontal = 22.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                paymentOptions.forEach { (method, icon, desc) ->
                    val selected = selectedPayment == method
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedPayment = method },
                        shape = RoundedCornerShape(15.dp),
                        color = if (selected) WineRed.copy(alpha = 0.06f) else White,
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) WineRed else Beige
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = icon, fontSize = 22.sp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = method,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = DarkText
                                )
                                Text(
                                    text = desc,
                                    fontSize = 11.sp,
                                    color = SoftBrown
                                )
                            }
                            RadioButton(
                                selected = selected,
                                onClick = { selectedPayment = method },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = WineRed,
                                    unselectedColor = SoftBrown
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CheckoutProductRow(item: CartItem) {
    val resolvedImage = RetrofitClient.resolveImageUrl(item.imageUrl)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier
                .size(58.dp)
                .clip(RoundedCornerShape(12.dp)),
            shape = RoundedCornerShape(12.dp),
            color = Cream
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (!resolvedImage.isNullOrBlank()) {
                    AsyncImage(
                        model = resolvedImage,
                        contentDescription = item.name,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Text(
                        text = item.emoji,
                        fontSize = 26.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.name,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = DarkText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (item.description.isNotBlank()) {
                Text(
                    text = item.description,
                    fontSize = 11.sp,
                    color = SoftBrown,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "${item.quantity} × $${item.price} MXN",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = SoftBrown
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Text(
            text = "$${item.price * item.quantity}",
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = WineRed
        )
    }
}

@Composable
private fun SectionTitle(
    title: String,
    subtitle: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 22.dp)
    ) {
        Text(
            text = title,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            color = DarkText
        )
        Text(
            text = subtitle,
            fontSize = 12.sp,
            color = SoftBrown
        )
    }
}