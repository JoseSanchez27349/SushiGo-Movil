package com.example.clinetesushigo.ui.screens.home

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.clinetesushigo.R
import com.example.clinetesushigo.data.model.PromocionApp
import com.example.clinetesushigo.data.network.RetrofitClient
import com.example.clinetesushigo.data.repository.CartManager
import com.example.clinetesushigo.ui.screens.menu.MenuProduct
import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import kotlinx.coroutines.launch

private val Cream = Color(0xFFF8F5F0)
private val WineRed = Color(0xFF9E3038)
private val DarkText = Color(0xFF252525)
private val SoftBrown = Color(0xFF81776D)
private val Beige = Color(0xFFE9E0D5)
private val White = Color.White
private val SoldOutCardBg = Color(0xFFF2EDE6)

data class Offer(
    val title: String,
    val description: String,
    val imageUrl: String,
    val label: String,
    val code: String? = null,
    val productId: String? = null
)

@Composable
fun HomeScreen(
    bearerToken: String? = null,
    onOpenCart: () -> Unit,
onOpenMenu: () -> Unit,
onOpenProfile: () -> Unit,
onOpenPromotions: () -> Unit,
onOpenProduct: (
id: String,
name: String,
description: String,
price: Int,
emoji: String,
category: String,
protein: String,
vegetarian: Boolean,
spicy: Boolean,
preparation: String,
imageUrl: String
) -> Unit = { _, _, _, _, _, _, _, _, _, _, _ -> }
) {

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var search by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Todos") }

    var products by remember {
        mutableStateOf<List<MenuProduct>>(emptyList())
    }

    var appPromotions by remember {
        mutableStateOf<List<PromocionApp>>(emptyList())
    }

    var isLoading by remember {
        mutableStateOf(true)
    }

    var errorMessage by remember {
        mutableStateOf<String?>(null)
    }

    // ESTADO DEL CARRITO EN TIEMPO REAL
    var pulseTrigger by remember { mutableIntStateOf(0) }
    val totalItems = CartManager.cartItems.sumOf { it.quantity }
    val totalPrice = CartManager.getTotal()

    val contentBottomPadding by animateDpAsState(
        targetValue = if (totalItems > 0) 96.dp else 25.dp,
        animationSpec = tween(durationMillis = 250),
        label = "contentBottomPadding"
    )

    val fallbackOffers = listOf(
        Offer(
            title = "Sushi para compartir",
            description = "Disfruta tus rollos favoritos.",
            imageUrl = "https://images.unsplash.com/photo-1579871494447-9811cf80d66c",
            label = "FAVORITOS"
        ),
        Offer(
            title = "Una experiencia japonesa",
            description = "Descubre sabores únicos.",
            imageUrl = "https://images.unsplash.com/photo-1579584425555-c3ce17fd4351",
            label = "RECOMENDACIÓN"
        ),
        Offer(
            title = "Momentos deliciosos",
            description = "El sabor perfecto para hoy.",
            imageUrl = "https://images.unsplash.com/photo-1553621042-f6e147245754",
            label = "ESPECIAL"
        )
    )

    val offers = remember(appPromotions) {
        if (appPromotions.isEmpty()) {
            fallbackOffers
        } else {
            appPromotions.map { promo ->
                val descuentoTexto = if (promo.tipoDescuento.equals("porcentaje", ignoreCase = true)) {
                    "${promo.valorDescuento.toInt()}% OFF"
                } else {
                    "-$${promo.valorDescuento.toInt()} MXN"
                }
                Offer(
                    title = promo.titulo,
                description = promo.descripcion?.takeIf { it.isNotBlank() }
                    ?: "En ${promo.producto.nombre} · Código ${promo.codigo}",
                imageUrl = RetrofitClient.resolveImageUrl(
                    promo.urlImagen ?: promo.producto.urlImagen
                ) ?: "https://images.unsplash.com/photo-1579871494447-9811cf80d66c",
                label = "$descuentoTexto · ${promo.codigo}",
                code = promo.codigo,
                productId = promo.productoId
                )
            }
        }
    }

    suspend fun loadPromotionsIfAvailable() {
        val rawToken = bearerToken?.trim().orEmpty()
        if (rawToken.isBlank()) {
            android.util.Log.w("HomePromo", "bearerToken vacío: no se consultan promociones")
            return
        }
        val formattedToken = if (rawToken.startsWith("Bearer ", ignoreCase = true)) {
            rawToken
        } else {
            "Bearer $rawToken"
        }

        try {
            val response = RetrofitClient.menuApiService.obtenerPromocionesApp(
                bearerToken = formattedToken
            )
            if (response.isSuccessful && response.body() != null) {
                appPromotions = response.body()!!.promociones
                android.util.Log.d("HomePromo", "Promos cargadas: ${appPromotions.size}")
            } else {
                android.util.Log.e("HomePromo", "Error HTTP promos: ${response.code()} ${response.errorBody()?.string()}")
            }
        } catch (e: Exception) {
            android.util.Log.e("HomePromo", "Excepción al cargar promos", e)
        }
    }

    // CARGAR PRODUCTOS DEL BACKEND
    suspend fun loadProducts() {
        isLoading = true
        errorMessage = null

        try {
            val response = RetrofitClient.menuApiService.obtenerProductos()

            if (response.isSuccessful) {
                products = parseHomeProducts(response.body())
            } else {
                errorMessage = "No se pudieron cargar los platillos. Error ${response.code()}"
            }
        } catch (_: Exception) {
            errorMessage = "No se pudo conectar con el servidor."
        } finally {
            isLoading = false
        }
    }

    LaunchedEffect(bearerToken) {
        android.util.Log.d("HomePromo", "LaunchedEffect iniciado. bearerToken=${bearerToken?.take(12)}")
        loadProducts()
        loadPromotionsIfAvailable()
    }

    // CATEGORÍAS DINÁMICAS
    val categories = remember(products) {
        val dynamicCategories = products
            .map { it.category }
            .filter { it.isNotBlank() }
            .distinct()

        listOf("Todos") + dynamicCategories
    }

    // FILTRADO DE PRODUCTOS (DISPONIBLES PRIMERO, AGOTADOS AL FINAL)
    val filteredProducts = remember(products, search, selectedCategory) {
        products
            .filter { product ->
                val matchesSearch =
                    product.name.contains(search, ignoreCase = true) ||
                            product.description.contains(search, ignoreCase = true)

                val matchesCategory =
                    selectedCategory == "Todos" ||
                            product.category.equals(
                                selectedCategory,
                                ignoreCase = true
                            )

                matchesSearch && matchesCategory
            }
            .sortedByDescending { it.isAvailable }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Cream)
    ) {

        // CONTENIDO PRINCIPAL
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = contentBottomPadding)
        ) {

            // ENCABEZADO
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp)
                    .padding(top = 25.dp)
            ) {

                Text(
                    text = "¡Hola! 👋",
                    fontSize = 14.sp,
                    color = SoftBrown
                )

                Spacer(modifier = Modifier.height(5.dp))

                Text(
                    text = "¿Qué se te antoja hoy?",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = DarkText
                )

                Text(
                    text = "Descubre el auténtico sabor de Japón.",
                    fontSize = 12.sp,
                    color = SoftBrown
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            // BUSCADOR
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp),
                placeholder = {
                    Text(
                        "Buscar sushi, bebidas, entradas...",
                        fontSize = 13.sp,
                        color = SoftBrown
                    )
                },
                leadingIcon = {
                    Text(
                        "⌕",
                        fontSize = 25.sp,
                        color = SoftBrown
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(15.dp),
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

            Spacer(modifier = Modifier.height(27.dp))

            // PROMOCIONES
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {

                Column {

                    Text(
                        text = "Ofertas especiales",
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        color = DarkText
                    )

                    Text(
                        text = "Exclusivas de la app por platillo",
                        fontSize = 12.sp,
                        color = SoftBrown
                    )
                }

                Text(
                    text = "Ver todas",
                    color = WineRed,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable {
                        onOpenPromotions()
                    }
                )
            }

            Spacer(modifier = Modifier.height(15.dp))

            // TARJETAS DE PROMOCIONES
            LazyRow(
                contentPadding = PaddingValues(horizontal = 22.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {

                items(offers) { offer ->

                    Card(
                        modifier = Modifier
                            .width(280.dp)
                            .height(170.dp)
                            .clickable {
                                val targetProduct = offer.productId?.let { pid ->
                                    products.find { it.id == pid && it.isAvailable }
                                }
                                if (targetProduct != null) {
                                    onOpenProduct(
                                        targetProduct.id,
                                        targetProduct.name,
                                        targetProduct.description,
                                        targetProduct.price,
                                        targetProduct.emoji,
                                        targetProduct.category,
                                        targetProduct.protein,
                                        targetProduct.vegetarian,
                                        targetProduct.spicy,
                                        targetProduct.preparation,
                                        targetProduct.imageUrl.orEmpty()
                                    )
                                } else {
                                    onOpenPromotions()
                                }
                            },
                        shape = RoundedCornerShape(19.dp)
                    ) {

                        Box(
                            modifier = Modifier.fillMaxSize()
                        ) {

                            AsyncImage(
                                model = offer.imageUrl,
                                contentDescription = offer.title,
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

                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(16.dp)
                            ) {

                                Surface(
                                    color = WineRed,
                                    shape = RoundedCornerShape(6.dp)
                                ) {

                                    Text(
                                        text = offer.label,
                                        modifier = Modifier.padding(
                                            horizontal = 9.dp,
                                            vertical = 5.dp
                                        ),
                                        color = White,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Spacer(modifier = Modifier.height(7.dp))

                                Text(
                                    text = offer.title,
                                    color = White,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Text(
                                    text = offer.description,
                                    color = White,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(27.dp))

            // BANNER DESTACADO CON IMAGEN DE SUSHIGO
            Image(
                painter = painterResource(
                    id = R.drawable.banner_experiencia
                ),
                contentDescription = "Una experiencia única. El placer de disfrutar cada bocado. Prepara tu próximo pedido.",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp)
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(19.dp))
                    .clickable {
                        onOpenPromotions()
                    },
                contentScale = ContentScale.Crop
            )

            Spacer(modifier = Modifier.height(27.dp))

            // MENÚ INTEGRADO
            Column(
                modifier = Modifier.padding(horizontal = 22.dp)
            ) {

                Text(
                    text = "Nuestro menú",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = DarkText
                )

                Spacer(modifier = Modifier.height(5.dp))

                Text(
                    text = "Encuentra tu próximo platillo favorito.",
                    fontSize = 12.sp,
                    color = SoftBrown
                )
            }

            Spacer(modifier = Modifier.height(15.dp))

            // FILTROS DE CATEGORÍAS
            LazyRow(
                contentPadding = PaddingValues(horizontal = 22.dp),
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {

                items(categories) { category ->

                    val selected = selectedCategory == category

                    FilterChip(
                        selected = selected,
                        onClick = {
                            selectedCategory = category
                        },
                        label = {
                            Text(
                                text = category,
                                fontSize = 12.sp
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

            Spacer(modifier = Modifier.height(17.dp))

            // PRODUCTOS DEL BACKEND
            when {

                isLoading -> {

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                        contentAlignment = Alignment.Center
                    ) {

                        CircularProgressIndicator(
                            color = WineRed
                        )
                    }
                }

                errorMessage != null -> {

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {

                        Text(
                            text = errorMessage.orEmpty(),
                            color = SoftBrown,
                            fontSize = 13.sp
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Button(
                            onClick = {
                                scope.launch {
                                    loadProducts()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = WineRed
                            )
                        ) {

                            Text("Reintentar")
                        }
                    }
                }

                filteredProducts.isEmpty() -> {

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(25.dp),
                        contentAlignment = Alignment.Center
                    ) {

                        Text(
                            text = "No encontramos platillos.",
                            color = SoftBrown,
                            fontSize = 14.sp
                        )
                    }
                }

                else -> {

                    // TODOS LOS PLATILLOS (DISPONIBLES Y AGOTADOS)
                    filteredProducts.forEach { product ->

                        HomeProductCard(
                            product = product,
                            onProductClick = {
                                if (!product.isAvailable) {
                                    Toast.makeText(
                                        context,
                                        "${product.name} está agotado por el momento",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    return@HomeProductCard
                                }

                                onOpenProduct(
                                    product.id,
                                    product.name,
                                    product.description,
                                    product.price,
                                    product.emoji,
                                    product.category,
                                    product.protein,
                                    product.vegetarian,
                                    product.spicy,
                                    product.preparation,
                                    product.imageUrl.orEmpty()
                                )
                            },
                            onAddClick = {
                                if (!product.isAvailable) return@HomeProductCard

                                CartManager.addProduct(
                                    productoId = product.id,
                                    name = product.name,
                                    description = product.description,
                                    price = product.price,
                                    emoji = product.emoji,
                                    imageUrl = product.imageUrl
                                )

                                pulseTrigger++

                                Toast.makeText(
                                    context,
                                    "${product.name} agregado al carrito",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(25.dp))

            // PIE DE PÁGINA
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 22.dp),
                color = Beige
            )

            Spacer(modifier = Modifier.height(17.dp))

            Text(
                text = "SUSHIGO",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp),
                color = SoftBrown,
                fontSize = 11.sp,
                letterSpacing = 3.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(7.dp))

            Text(
                text = "Sabor japonés en cada momento.",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp),
                color = SoftBrown,
                fontSize = 11.sp
            )
        }

        // BARRA FLOTANTE ANIMADA DEL CARRITO
        AnimatedVisibility(
            visible = totalItems > 0,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically(
                initialOffsetY = { fullHeight -> fullHeight },
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ) + fadeIn(animationSpec = tween(220)),
            exit = slideOutVertically(
                targetOffsetY = { fullHeight -> fullHeight },
                animationSpec = tween(200)
            ) + fadeOut(animationSpec = tween(180))
        ) {
            FloatingCartBar(
                itemCount = totalItems,
                totalPrice = totalPrice,
                pulseTrigger = pulseTrigger,
                onClick = onOpenCart
            )
        }
    }
}

@Composable
private fun FloatingCartBar(
    itemCount: Int,
    totalPrice: Int,
    pulseTrigger: Int,
    onClick: () -> Unit
) {
    val scale = remember { Animatable(1f) }

    val animatedCount by animateIntAsState(
        targetValue = itemCount,
        animationSpec = tween(durationMillis = 220),
        label = "animatedCartCount"
    )

    val animatedTotal by animateIntAsState(
        targetValue = totalPrice,
        animationSpec = tween(durationMillis = 260),
        label = "animatedCartTotal"
    )

    LaunchedEffect(itemCount, pulseTrigger) {
        if (itemCount > 0) {
            scale.animateTo(
                targetValue = 1.05f,
                animationSpec = tween(durationMillis = 100)
            )
            scale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
        }
    }

    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp)
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            },
        shape = RoundedCornerShape(18.dp),
        color = WineRed,
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = White.copy(alpha = 0.2f),
                    modifier = Modifier.size(32.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "$animatedCount",
                            color = White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = "Ver carrito",
                        color = White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (animatedCount == 1) "1 platillo seleccionado" else "$animatedCount platillos seleccionados",
                        color = White.copy(alpha = 0.85f),
                        fontSize = 11.sp
                    )
                }
            }

            Text(
                text = "$$animatedTotal MXN",
                color = White,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// TARJETA DE PRODUCTO (SOPORTA ESTADO AGOTADO POR RECETA/INVENTARIO)
@Composable
private fun HomeProductCard(
    product: MenuProduct,
    onProductClick: () -> Unit,
    onAddClick: () -> Unit
) {
    val available = product.isAvailable
    val resolvedImage = RetrofitClient.resolveImageUrl(product.imageUrl)

    val grayscaleFilter = remember {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                horizontal = 22.dp,
                vertical = 6.dp
            )
            .clickable {
                onProductClick()
            },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (available) White else SoldOutCardBg
        ),
        border = if (available) null else BorderStroke(1.dp, Beige),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (available) 1.dp else 0.dp
        )
    ) {

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            // IMAGEN DEL PRODUCTO
            Surface(
                modifier = Modifier
                    .size(75.dp)
                    .clip(RoundedCornerShape(13.dp)),
                shape = RoundedCornerShape(13.dp),
                color = Cream
            ) {

                Box(
                    contentAlignment = Alignment.Center
                ) {

                    if (!resolvedImage.isNullOrBlank()) {

                        AsyncImage(
                            model = resolvedImage,
                            contentDescription = product.name,
                            modifier = Modifier
                                .fillMaxSize()
                                .alpha(if (available) 1f else 0.55f),
                            contentScale = ContentScale.Crop,
                            colorFilter = if (available) null else grayscaleFilter
                        )

                    } else {

                        Text(
                            text = product.emoji,
                            fontSize = 34.sp,
                            modifier = Modifier.alpha(if (available) 1f else 0.45f)
                        )
                    }

                    if (!available) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.35f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = DarkText.copy(alpha = 0.88f)
                            ) {
                                Text(
                                    text = "AGOTADO",
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    color = White,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.7.sp
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(13.dp))

            // INFORMACIÓN DEL PRODUCTO
            Column(
                modifier = Modifier.weight(1f)
            ) {

                Text(
                    text = product.name,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (available) DarkText else SoftBrown
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = product.description,
                    fontSize = 11.sp,
                    color = SoftBrown.copy(alpha = if (available) 1f else 0.8f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(7.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "$${product.price} MXN",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (available) WineRed else SoftBrown
                    )

                    if (!available) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Beige
                        ) {
                            Text(
                                text = "Sin existencias",
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = SoftBrown
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // BOTÓN AGREGAR AL CARRITO (BLOQUEADO SI ESTÁ AGOTADO)
            Surface(
                onClick = onAddClick,
                enabled = available,
                shape = CircleShape,
                color = if (available) WineRed else Beige,
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "+",
                        color = if (available) White else SoftBrown,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

private fun parseHomeProducts(body: JsonElement?): List<MenuProduct> {
    if (body == null || body.isJsonNull) return emptyList()

    val array: JsonArray = when {
        body.isJsonArray -> body.asJsonArray
        body.isJsonObject -> {
            val obj = body.asJsonObject
            when {
                obj.has("productos") && obj.get("productos").isJsonArray -> obj.getAsJsonArray("productos")
                obj.has("data") && obj.get("data").isJsonArray -> obj.getAsJsonArray("data")
                else -> JsonArray()
            }
        }
        else -> JsonArray()
    }

    return array.mapNotNull { element ->
        if (!element.isJsonObject) return@mapNotNull null
        val item: JsonObject = element.asJsonObject

        val id = item.str("id") ?: return@mapNotNull null
        val name = item.str("nombre") ?: item.str("name") ?: return@mapNotNull null
        val description = item.str("descripcion") ?: item.str("description") ?: ""
        val price = item.int("precio") ?: item.int("precioVenta") ?: 0
        val category = when {
            item.has("categoria") && item.get("categoria").isJsonObject ->
                item.getAsJsonObject("categoria").str("nombre") ?: "General"
            else -> item.str("categoria") ?: item.str("category") ?: "General"
        }
        val imageUrl = item.str("urlImagen") ?: item.str("url_imagen") ?: item.str("imageUrl")
        val isAvailable = item.bool("estaDisponible")
            ?: item.bool("esta_disponible")
            ?: item.bool("disponible")
            ?: true

        MenuProduct(
            id = id,
            name = name,
            description = description,
            price = price,
            emoji = "🍣",
            category = category,
            protein = item.str("proteina") ?: "",
            vegetarian = item.bool("vegetariano") ?: false,
            spicy = item.bool("picante") ?: false,
            preparation = item.str("preparacion") ?: "",
            imageUrl = imageUrl,
            isAvailable = isAvailable
        )
    }
}

private fun JsonObject.str(key: String): String? {
    if (!has(key) || get(key).isJsonNull) return null
    val prim = get(key).asJsonPrimitive
    return if (prim.isString) prim.asString else prim.toString()
}

private fun JsonObject.int(key: String): Int? {
    if (!has(key) || get(key).isJsonNull) return null
    return try {
        get(key).asDouble.toInt()
    } catch (_: Exception) {
        null
    }
}

private fun JsonObject.bool(key: String): Boolean? {
    if (!has(key) || get(key).isJsonNull) return null
    return try {
        get(key).asBoolean
    } catch (_: Exception) {
        null
    }
}