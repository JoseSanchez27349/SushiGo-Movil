package com.example.clinetesushigo.ui.screens.promotions

import android.widget.Toast
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.clinetesushigo.data.model.PromocionApp
import com.example.clinetesushigo.data.model.TokenManager
import com.example.clinetesushigo.data.network.RetrofitClient
import com.example.clinetesushigo.data.repository.CartManager
import com.example.clinetesushigo.data.repository.PromocionRepository
import kotlin.math.roundToInt

private val Cream = Color(0xFFF8F5F0)
private val WineRed = Color(0xFF9E3038)
private val DarkText = Color(0xFF252525)
private val SoftBrown = Color(0xFF81776D)
private val Beige = Color(0xFFE9E0D5)
private val White = Color.White
private val PromoGreen = Color(0xFF1E7E48)

private data class PromotionUiModel(
    val id: String,
    val productoId: String,
    val title: String,
    val productName: String,
    val description: String,
    val badgeText: String,
    val discountPercentLabel: String,
    val imageUrl: String,
    val originalPrice: Int,
    val offerPrice: Int,
    val minAmount: Double
)

private val fallbackPromotions = listOf(
    PromotionUiModel(
        id = "fallback-1",
        productoId = "",
        title = "Combo SushiGo",
        productName = "Combo SushiGo",
        description = "Dos rollos de sushi y una bebida.",
        badgeText = "OFERTA ESPECIAL",
        discountPercentLabel = "15% DE DESCUENTO",
        imageUrl = "https://images.unsplash.com/photo-1579871494447-9811cf80d66c",
        originalPrice = 235,
        offerPrice = 199,
        minAmount = 0.0
    ),
    PromotionUiModel(
        id = "fallback-2",
        productoId = "",
        title = "Pareja japonesa",
        productName = "Pareja japonesa",
        description = "Dos rollos especiales y dos bebidas.",
        badgeText = "OFERTA ESPECIAL",
        discountPercentLabel = "14% DE DESCUENTO",
        imageUrl = "https://images.unsplash.com/photo-1579584425555-c3ce17fd4351",
        originalPrice = 290,
        offerPrice = 249,
        minAmount = 0.0
    ),
    PromotionUiModel(
        id = "fallback-3",
        productoId = "",
        title = "Combo oriental",
        productName = "Combo oriental",
        description = "Yakimeshi acompañado de gyozas.",
        badgeText = "OFERTA ESPECIAL",
        discountPercentLabel = "19% DE DESCUENTO",
        imageUrl = "https://images.unsplash.com/photo-1563245372-f21724e3856d",
        originalPrice = 160,
        offerPrice = 129,
        minAmount = 0.0
    ),
    PromotionUiModel(
        id = "fallback-4",
        productoId = "",
        title = "Combo familiar",
        productName = "Combo familiar",
        description = "Cuatro rollos de sushi y cuatro bebidas.",
        badgeText = "OFERTA ESPECIAL",
        discountPercentLabel = "17% DE DESCUENTO",
        imageUrl = "https://images.unsplash.com/photo-1553621042-f6e147245754",
        originalPrice = 480,
        offerPrice = 399,
        minAmount = 0.0
    )
)

private fun PromocionApp.toUiModel(): PromotionUiModel {
    val basePrice = producto.precio.roundToInt().coerceAtLeast(0)
    val rawDiscount = if (tipoDescuento.equals("porcentaje", ignoreCase = true)) {
        (basePrice * valorDescuento) / 100.0
    } else {
        minOf(basePrice.toDouble(), valorDescuento)
    }
    val offerPrice = (basePrice - rawDiscount.roundToInt()).coerceAtLeast(0)
    val pct = if (basePrice > 0) {
        ((basePrice - offerPrice) * 100.0 / basePrice).roundToInt().coerceAtLeast(1)
    } else {
        valorDescuento.roundToInt().coerceAtLeast(1)
    }
    val badge = if (tipoDescuento.equals("porcentaje", ignoreCase = true)) {
        "${valorDescuento.roundToInt()}% OFF"
    } else {
        "-${valorDescuento.roundToInt()} MXN"
    }
    val discountLabel = if (tipoDescuento.equals("porcentaje", ignoreCase = true)) {
        "$pct% DE DESCUENTO"
    } else {
        "AHORRA ${valorDescuento.roundToInt()} MXN"
    }
    val resolvedImg = RetrofitClient.resolveImageUrl(urlImagen ?: producto.urlImagen)
        ?: "https://images.unsplash.com/photo-1579871494447-9811cf80d66c"

    return PromotionUiModel(
        id = id,
        productoId = productoId,
        title = titulo,
        productName = producto.nombre,
        description = descripcion?.takeIf { it.isNotBlank() }
            ?: "Aplica en ${producto.nombre} automáticamente en tu carrito.",
        badgeText = badge,
        discountPercentLabel = discountLabel,
        imageUrl = resolvedImg,
        originalPrice = basePrice,
        offerPrice = offerPrice,
        minAmount = montoMinimo
    )
}

@Composable
fun PromotionsScreen(
    onBack: () -> Unit,
    onOpenCart: () -> Unit
) {
    val context = LocalContext.current
    val tokenManager = remember { TokenManager(context) }
    val promocionRepository = remember {
        PromocionRepository(RetrofitClient.menuApiService)
    }

    var realPromotions by remember { mutableStateOf<List<PromocionApp>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        isLoading = true
        val token = tokenManager.obtenerToken()
        if (!token.isNullOrBlank()) {
            promocionRepository.listarPromocionesDisponibles(token)
                .onSuccess { lista ->
                    realPromotions = lista
                }
        }
        isLoading = false
    }

    val promotions = remember(realPromotions) {
        if (realPromotions.isNotEmpty()) {
            realPromotions.map { it.toUiModel() }
        } else {
            fallbackPromotions
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Cream)
            .verticalScroll(rememberScrollState())
            .padding(bottom = 25.dp)
    ) {
        Spacer(modifier = Modifier.height(25.dp))

        Column(
            modifier = Modifier.padding(horizontal = 22.dp)
        ) {
            Text(
                text = "SUSHIGO EXCLUSIVO",
                color = WineRed,
                fontSize = 11.sp,
                letterSpacing = 2.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(7.dp))

            Text(
                text = "Ofertas especiales",
                color = DarkText,
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold
            )

            Spacer(modifier = Modifier.height(7.dp))

            Text(
                text = "Promociones activas aplicadas automáticamente en tu carrito.",
                color = SoftBrown,
                fontSize = 13.sp,
                lineHeight = 19.sp
            )
        }

        Spacer(modifier = Modifier.height(25.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Promociones destacadas",
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = DarkText
            )

            Text(
                text = "${promotions.size} ofertas",
                fontSize = 11.sp,
                color = WineRed,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(15.dp))

        if (isLoading && realPromotions.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = WineRed)
            }
        } else {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 22.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(promotions, key = { it.id }) { promotion ->
                    Card(
                        modifier = Modifier
                            .width(285.dp)
                            .height(205.dp),
                        shape = RoundedCornerShape(19.dp),
                        elevation = CardDefaults.cardElevation(3.dp)
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize()
                        ) {
                            AsyncImage(
                                model = promotion.imageUrl,
                                contentDescription = promotion.title,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )

                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color.Transparent,
                                                Color.Black.copy(alpha = 0.85f)
                                            )
                                        )
                                    )
                            )

                            Surface(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(13.dp),
                                color = WineRed,
                                shape = RoundedCornerShape(7.dp)
                            ) {
                                Text(
                                    text = promotion.badgeText,
                                    modifier = Modifier.padding(
                                        horizontal = 9.dp,
                                        vertical = 6.dp
                                    ),
                                    color = White,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(16.dp)
                            ) {
                                Text(
                                    text = promotion.title,
                                    color = White,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold
                                )

                                Spacer(modifier = Modifier.height(4.dp))

                                Text(
                                    text = promotion.description,
                                    color = White,
                                    fontSize = 11.sp,
                                    maxLines = 2
                                )

                                Spacer(modifier = Modifier.height(5.dp))

                                Text(
                                    text = "$${promotion.offerPrice} MXN",
                                    color = White,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(30.dp))

            Column(
                modifier = Modifier.padding(horizontal = 22.dp)
            ) {
                Text(
                    text = "Promociones disponibles",
                    color = DarkText,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(5.dp))

                Text(
                    text = "Agrega el platillo y el descuento se calculará en tu carrito.",
                    color = SoftBrown,
                    fontSize = 12.sp
                )
            }

            Spacer(modifier = Modifier.height(17.dp))

            promotions.forEach { promotion ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp)
                        .padding(bottom = 17.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = White
                    ),
                    elevation = CardDefaults.cardElevation(2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(15.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AsyncImage(
                                model = promotion.imageUrl,
                                contentDescription = promotion.title,
                                modifier = Modifier
                                    .size(105.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Cream),
                                contentScale = ContentScale.Crop
                            )

                            Spacer(modifier = Modifier.width(13.dp))

                            Column(
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    color = WineRed.copy(alpha = 0.10f),
                                    shape = RoundedCornerShape(7.dp)
                                ) {
                                    Text(
                                        text = promotion.discountPercentLabel,
                                        color = WineRed,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(
                                            horizontal = 8.dp,
                                            vertical = 6.dp
                                        )
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                Text(
                                    text = promotion.title,
                                    color = DarkText,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )

                                Spacer(modifier = Modifier.height(4.dp))

                                Text(
                                    text = promotion.description,
                                    color = SoftBrown,
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp
                                )

                                if (promotion.minAmount > 0.0) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Compra mínima: $${promotion.minAmount.roundToInt()} MXN",
                                        color = PromoGreen,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(15.dp))

                        HorizontalDivider(color = Beige)

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f)
                            ) {
                                if (promotion.originalPrice > promotion.offerPrice) {
                                    Text(
                                        text = "$${promotion.originalPrice} MXN",
                                        color = SoftBrown,
                                        fontSize = 12.sp,
                                        textDecoration = TextDecoration.LineThrough
                                    )
                                }

                                Text(
                                    text = "$${promotion.offerPrice} MXN",
                                    color = WineRed,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }

                            Button(
                                onClick = {
                                    if (promotion.productoId.isBlank()) {
                                        Toast.makeText(
                                            context,
                                            "Selecciona un platillo desde el menú para aplicar promoción",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    } else {
                                        CartManager.addProduct(
                                            productoId = promotion.productoId,
                                            name = promotion.productName,
                                            description = promotion.description,
                                            price = promotion.originalPrice,
                                            emoji = "🍣",
                                            imageUrl = promotion.imageUrl
                                        )
                                        Toast.makeText(
                                            context,
                                            "${promotion.productName} agregado al carrito",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = WineRed
                                ),
                                shape = RoundedCornerShape(11.dp)
                            ) {
                                Text(
                                    text = "AGREGAR +",
                                    color = White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 22.dp),
            color = Beige
        )

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = "SUSHIGO • SABOR Y TRADICIÓN",
            modifier = Modifier.fillMaxWidth(),
            color = SoftBrown,
            fontSize = 11.sp,
            letterSpacing = 2.sp
        )
    }
}