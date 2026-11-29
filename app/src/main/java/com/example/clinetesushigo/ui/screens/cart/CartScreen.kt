package com.example.clinetesushigo.ui.screens.cart

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.clinetesushigo.data.model.CartItem
import com.example.clinetesushigo.data.model.PromocionApp
import com.example.clinetesushigo.data.model.TokenManager
import com.example.clinetesushigo.data.network.RetrofitClient
import com.example.clinetesushigo.data.repository.CartManager
import com.example.clinetesushigo.data.repository.PromocionRepository

private val Cream = Color(0xFFF8F5F0)
private val WineRed = Color(0xFF9E3038)
private val DarkText = Color(0xFF252525)
private val SoftBrown = Color(0xFF81776D)
private val Beige = Color(0xFFE9E0D5)
private val White = Color(0xFFFFFFFF)
private val PromoGreen = Color(0xFF1E7E48)

@Composable
fun CartScreen(
    onBack: () -> Unit,
    onContinueShopping: () -> Unit
) {
    val context = LocalContext.current
    val tokenManager = remember { TokenManager(context) }
    val promocionRepository = remember {
        PromocionRepository(RetrofitClient.menuApiService)
    }

    var availablePromos by remember { mutableStateOf<List<PromocionApp>>(emptyList()) }

    val products = CartManager.cartItems
    val subtotal = CartManager.getTotal()

    suspend fun refreshPromotionsAndApply() {
        val token = tokenManager.obtenerToken()
        if (token.isNullOrBlank()) {
            CartManager.recalcularPromocionAutomatica()
            return
        }
        promocionRepository.listarPromocionesDisponibles(token)
            .onSuccess { lista ->
                availablePromos = lista
                CartManager.refreshPromotionsFromBackend(tokenManager)
            }
            .onFailure {
                CartManager.recalcularPromocionAutomatica()
            }
    }

    LaunchedEffect(Unit) {
        CartManager.syncCart()
        refreshPromotionsAndApply()
    }

    LaunchedEffect(products.size, subtotal, availablePromos) {
        CartManager.recalcularPromocionAutomatica()
    }

    val activePromo = CartManager.promocionActiva
    val appliedPromos = CartManager.promocionesAplicadas
    val discount = CartManager.getDiscountInt()
    val finalTotal = CartManager.getTotalWithDiscount()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Cream)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 20.dp)
        ) {
            Text(
                text = "Mi carrito",
                fontSize = 25.sp,
                fontWeight = FontWeight.Bold,
                color = DarkText
            )

            Spacer(modifier = Modifier.height(5.dp))

            Text(
                text = "Revisa tus productos antes de continuar.",
                fontSize = 13.sp,
                color = SoftBrown
            )
        }

        HorizontalDivider(
            color = Beige,
            thickness = 1.dp
        )

        if (CartManager.isSyncing && products.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = WineRed)
            }
        } else if (products.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(25.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Surface(
                    modifier = Modifier.size(110.dp),
                    shape = CircleShape,
                    color = Beige
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "🛒",
                            fontSize = 48.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                Text(
                    text = "Tu carrito está vacío",
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold,
                    color = DarkText
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Descubre nuestros platillos favoritos.",
                    fontSize = 13.sp,
                    color = SoftBrown
                )

                Spacer(modifier = Modifier.height(25.dp))

                Button(
                    onClick = onBack,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = WineRed
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(
                        horizontal = 28.dp,
                        vertical = 12.dp
                    )
                ) {
                    Text("Explorar menú")
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(
                    horizontal = 20.dp,
                    vertical = 18.dp
                ),
                verticalArrangement = Arrangement.spacedBy(13.dp)
            ) {
                item(key = "header_selections") {
                    Text(
                        text = "Tus selecciones",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = DarkText
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "Revisa tus platillos antes de continuar.",
                        fontSize = 12.sp,
                        color = SoftBrown
                    )
                }

                items(
                    items = products.toList(),
                    key = { item -> item.id.ifBlank { item.productoId.ifBlank { item.name } } }
                ) { product ->
                    CartProductItem(
                        product = product,
                        onCartMutated = {
                            CartManager.recalcularPromocionAutomatica()
                        }
                    )
                }

                if (discount > 0 && (activePromo != null || appliedPromos.isNotEmpty())) {
                    item(key = "promo_banner") {
                        val promoDetail = if (appliedPromos.size > 1) {
                            appliedPromos.joinToString(", ") { "${it.titulo} (${it.producto.nombre})" }
                        } else {
                            val promo = activePromo ?: appliedPromos.first()
                            "${promo.titulo} en ${promo.producto.nombre}"
                        }

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(15.dp),
                            color = PromoGreen.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, PromoGreen.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Promoción aplicada automáticamente",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = PromoGreen
                                    )
                                    Text(
                                        text = promoDetail,
                                        fontSize = 11.sp,
                                        color = DarkText
                                    )
                                }
                                Text(
                                    text = "-$$discount MXN",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PromoGreen
                                )
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(White)
                    .padding(horizontal = 22.dp, vertical = 20.dp)
            ) {
                Text(
                    text = "Resumen de compra",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = DarkText
                )

                Spacer(modifier = Modifier.height(15.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Subtotal",
                        fontSize = 14.sp,
                        color = SoftBrown
                    )

                    Text(
                        text = "$$subtotal MXN",
                        fontSize = 14.sp,
                        color = DarkText
                    )
                }

                if (discount > 0 && (activePromo != null || appliedPromos.isNotEmpty())) {
                    Spacer(modifier = Modifier.height(10.dp))

                    val discountLabel = when {
                        appliedPromos.size > 1 -> "Descuento (${appliedPromos.size} promos)"
                        activePromo != null -> "Descuento (${activePromo.producto.nombre})"
                        else -> "Descuento promocional"
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = discountLabel,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = PromoGreen
                        )

                        Text(
                            text = "-$$discount MXN",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = PromoGreen
                        )
                    }
                }

                Spacer(modifier = Modifier.height(15.dp))

                HorizontalDivider(color = Beige)

                Spacer(modifier = Modifier.height(15.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Total",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = DarkText
                    )

                    Text(
                        text = "$$finalTotal MXN",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = WineRed
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = onContinueShopping,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = WineRed
                    ),
                    shape = RoundedCornerShape(13.dp)
                ) {
                    Text(
                        text = "CONTINUAR CON LA COMPRA",
                        fontSize = 13.sp,
                        letterSpacing = 1.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
fun CartProductItem(
    product: CartItem,
    onCartMutated: () -> Unit = {}
) {
    val resolvedImage = RetrofitClient.resolveImageUrl(product.imageUrl)

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = White
        ),
        shape = RoundedCornerShape(17.dp),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 1.dp
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier
                    .size(65.dp)
                    .clip(RoundedCornerShape(13.dp)),
                shape = RoundedCornerShape(13.dp),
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
                            text = product.emoji,
                            fontSize = 34.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = product.name,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = DarkText
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "$${product.price} MXN",
                    fontSize = 14.sp,
                    color = WineRed,
                    fontWeight = FontWeight.SemiBold
                )

                Spacer(modifier = Modifier.height(9.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        onClick = {
                            CartManager.decreaseQuantity(product)
                            onCartMutated()
                        },
                        shape = RoundedCornerShape(7.dp),
                        color = Cream,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "−",
                                fontSize = 18.sp,
                                color = DarkText
                            )
                        }
                    }

                    Text(
                        text = product.quantity.toString(),
                        modifier = Modifier.padding(horizontal = 13.dp),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = DarkText
                    )

                    Surface(
                        onClick = {
                            CartManager.increaseQuantity(product)
                            onCartMutated()
                        },
                        shape = RoundedCornerShape(7.dp),
                        color = Cream,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "+",
                                fontSize = 18.sp,
                                color = DarkText
                            )
                        }
                    }
                }
            }

            TextButton(
                onClick = {
                    CartManager.removeProduct(product)
                    onCartMutated()
                },
                contentPadding = PaddingValues(4.dp)
            ) {
                Text(
                    text = "Eliminar",
                    color = SoftBrown,
                    fontSize = 11.sp
                )
            }
        }
    }
}