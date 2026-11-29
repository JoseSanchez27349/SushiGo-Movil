package com.example.clinetesushigo.ui.screens.productdetail

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.clinetesushigo.data.network.RetrofitClient
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import kotlinx.coroutines.launch

private val Cream = Color(0xFFF8F5F0)
private val WineRed = Color(0xFF9E3038)
private val DarkText = Color(0xFF252525)
private val SoftBrown = Color(0xFF81776D)
private val Beige = Color(0xFFE9E0D5)
private val White = Color(0xFFFFFFFF)

private data class RealProductDetails(
    val id: String,
    val name: String,
    val description: String,
    val price: Int,
    val promoPrice: Int?,
    val category: String,
    val imageUrl: String?,
    val isAvailable: Boolean,
    val availablePortions: Int?,
    val ingredients: List<String>
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProductDetailScreen(
    name: String,
    description: String,
    price: Int,
    emoji: String,
    category: String,
    protein: String = "",
    vegetarian: Boolean = false,
    spicy: Boolean = false,
    preparation: String = "",
    imageUrl: String,
    productId: String = "",
    onBack: () -> Unit,
    onAddToCart: (Int) -> Unit
) {
    var realDetails by remember { mutableStateOf<RealProductDetails?>(null) }
    var isLoadingDetails by remember { mutableStateOf(true) }

    // CARGAR DATOS REALES DEL PLATILLO (RECETA, CATEGORÍA Y DESCRIPCIÓN)
    LaunchedEffect(productId, name) {
        isLoadingDetails = true
        try {
            val response = RetrofitClient.menuApiService.obtenerProductos()
            if (response.isSuccessful) {
                realDetails = findMatchingProductDetails(
                    element = response.body(),
                    targetId = productId,
                    targetName = name
                )
            }
        } catch (_: Exception) {
            // Conserva los datos recibidos por navegación si falla la red
        } finally {
            isLoadingDetails = false
        }
    }

    val displayName = realDetails?.name?.ifBlank { name } ?: name
    val displayDescription = realDetails?.description ?: description
    val displayCategory = realDetails?.category?.ifBlank { category } ?: category
    val displayPrice = realDetails?.promoPrice ?: realDetails?.price ?: price
    val originalPrice = if (realDetails?.promoPrice != null) realDetails?.price else null
    val displayImageRaw = realDetails?.imageUrl ?: imageUrl
    val resolvedImage = remember(displayImageRaw) { RetrofitClient.resolveImageUrl(displayImageRaw) }
    val isAvailable = realDetails?.isAvailable ?: true
    val availablePortions = realDetails?.availablePortions
    val ingredients = realDetails?.ingredients.orEmpty()

    val maxSelectableQty = remember(availablePortions, isAvailable) {
        when {
            !isAvailable -> 1
            availablePortions != null && availablePortions > 0 -> availablePortions.coerceAtMost(20)
            else -> 20
        }
    }

    var quantity by remember { mutableIntStateOf(1) }
    LaunchedEffect(maxSelectableQty) {
        if (quantity > maxSelectableQty) {
            quantity = maxSelectableQty.coerceAtLeast(1)
        }
    }

    val total = displayPrice * quantity
    val scrollState = rememberScrollState()

    val grayscaleFilter = remember {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    }

    // ANIMACIÓN DE ENTRADA DEL PANEL DE DETALLES
    val sheetOffsetY = remember { Animatable(48f) }
    val sheetAlpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch {
            sheetAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)
            )
        }
        launch {
            sheetOffsetY.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
    }

    // ANIMACIÓN SUAVE DEL TOTAL A PAGAR
    val animatedTotal by animateIntAsState(
        targetValue = total,
        animationSpec = tween(durationMillis = 240),
        label = "animatedProductTotal"
    )

    // EFECTO TÁCTIL DEL BOTÓN AGREGAR
    val addBtnInteraction = remember { MutableInteractionSource() }
    val isAddPressed by addBtnInteraction.collectIsPressedAsState()
    val addBtnScale by animateFloatAsState(
        targetValue = if (isAddPressed && isAvailable) 0.96f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "addBtnScale"
    )

    Scaffold(
        containerColor = Cream,
        bottomBar = {
            Surface(
                color = White,
                shadowElevation = 14.dp,
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // SELECTOR DE CANTIDAD
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Cream,
                        border = BorderStroke(1.dp, Beige)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            QuantityStepButton(
                                symbol = "−",
                                enabled = isAvailable && quantity > 1,
                                onClick = { if (quantity > 1) quantity-- }
                            )

                            AnimatedContent(
                                targetState = quantity,
                                transitionSpec = {
                                    if (targetState > initialState) {
                                        (slideInVertically { height -> height } + fadeIn(tween(160)))
                                            .togetherWith(slideOutVertically { height -> -height } + fadeOut(tween(140)))
                                    } else {
                                        (slideInVertically { height -> -height } + fadeIn(tween(160)))
                                            .togetherWith(slideOutVertically { height -> height } + fadeOut(tween(140)))
                                    }
                                },
                                label = "quantityCounter"
                            ) { targetQty ->
                                Text(
                                    text = "$targetQty",
                                    modifier = Modifier.widthIn(min = 34.dp),
                                    textAlign = TextAlign.Center,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isAvailable) DarkText else SoftBrown
                                )
                            }

                            QuantityStepButton(
                                symbol = "+",
                                enabled = isAvailable && quantity < maxSelectableQty,
                                onClick = { if (quantity < maxSelectableQty) quantity++ }
                            )
                        }
                    }

                    // BOTÓN PRINCIPAL AGREGAR AL CARRITO
                    Button(
                        onClick = { if (isAvailable) onAddToCart(quantity) },
                        enabled = isAvailable,
                        interactionSource = addBtnInteraction,
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .graphicsLayer {
                                scaleX = addBtnScale
                                scaleY = addBtnScale
                            },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WineRed,
                            contentColor = White,
                            disabledContainerColor = Beige,
                            disabledContentColor = SoftBrown
                        )
                    ) {
                        Text(
                            text = if (isAvailable) "Agregar · $$animatedTotal" else "Producto agotado",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            // 1. FOTOGRAFÍA PRINCIPAL CON PARALLAX AL HACER SCROLL
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(330.dp)
                    .graphicsLayer {
                        translationY = -scrollState.value * 0.42f
                        alpha = (1f - (scrollState.value / 700f)).coerceIn(0.35f, 1f)
                    }
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFFEDE4D8), Cream)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (!resolvedImage.isNullOrBlank()) {
                    AsyncImage(
                        model = resolvedImage,
                        contentDescription = displayName,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                        colorFilter = if (isAvailable) null else grayscaleFilter
                    )
                } else {
                    Text(
                        text = emoji.ifBlank { "🍣" },
                        fontSize = 96.sp
                    )
                }

                // DEGRADADO SUPERIOR PARA CONTRASTE DEL BOTÓN REGRESAR
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.42f),
                                    Color.Transparent
                                )
                            )
                        )
                )
            }

            // 2. CONTENIDO DESPLAZABLE EN TARJETA REDONDEADA
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
            ) {
                Spacer(modifier = Modifier.height(292.dp))

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            translationY = sheetOffsetY.value
                            alpha = sheetAlpha.value
                        },
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    color = Cream,
                    shadowElevation = 6.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 22.dp, vertical = 18.dp)
                    ) {
                        // INDICADOR VISUAL SUPERIOR
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .width(38.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(Beige)
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // CATEGORÍA REAL
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = WineRed.copy(alpha = 0.11f)
                        ) {
                            Text(
                                text = displayCategory.ifBlank { "PLATILLO" }.uppercase(),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                color = WineRed,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // NOMBRE Y PRECIO REAL
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = displayName,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 12.dp),
                                fontSize = 26.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = DarkText,
                                lineHeight = 31.sp
                            )

                            Column(horizontalAlignment = Alignment.End) {
                                if (originalPrice != null && originalPrice > displayPrice) {
                                    Text(
                                        text = "$$originalPrice",
                                        fontSize = 14.sp,
                                        color = SoftBrown,
                                        textDecoration = TextDecoration.LineThrough
                                    )
                                }
                                Text(
                                    text = "$$displayPrice",
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = WineRed
                                )
                                Text(
                                    text = "MXN",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SoftBrown
                                )
                            }
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 18.dp),
                            color = Beige
                        )

                        // DESCRIPCIÓN REAL
                        if (displayDescription.isNotBlank()) {
                            Text(
                                text = "Descripción",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = DarkText
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = displayDescription,
                                fontSize = 14.sp,
                                color = SoftBrown,
                                lineHeight = 22.sp
                            )

                            Spacer(modifier = Modifier.height(22.dp))
                        }

                        // INGREDIENTES REALES DE LA RECETA
                        if (isLoadingDetails && ingredients.isEmpty()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = WineRed
                                )
                                Text(
                                    text = "Cargando ingredientes...",
                                    fontSize = 12.sp,
                                    color = SoftBrown
                                )
                            }
                        } else if (ingredients.isNotEmpty()) {
                            Text(
                                text = "Ingredientes",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = DarkText
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = "Preparado con los siguientes insumos de nuestra cocina",
                                fontSize = 12.sp,
                                color = SoftBrown
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ingredients.forEach { ingredientName ->
                                    IngredientChip(name = ingredientName)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(28.dp))
                    }
                }
            }

            // 3. BOTÓN FLOTANTE REGRESAR (SIEMPRE ACCESIBLE)
            Surface(
                onClick = onBack,
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 14.dp)
                    .align(Alignment.TopStart),
                shape = RoundedCornerShape(14.dp),
                color = White.copy(alpha = 0.94f),
                shadowElevation = 4.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "‹",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = WineRed
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Regresar",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = DarkText
                    )
                }
            }
        }
    }
}

@Composable
private fun IngredientChip(name: String) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = White,
        border = BorderStroke(1.dp, Beige)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(WineRed)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = name,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = DarkText
            )
        }
    }
}

@Composable
private fun QuantityStepButton(
    symbol: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.85f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "stepScale"
    )

    Surface(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        modifier = Modifier
            .size(36.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        shape = RoundedCornerShape(11.dp),
        color = if (enabled) White else Cream.copy(alpha = 0.5f)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = symbol,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = if (enabled) WineRed else SoftBrown.copy(alpha = 0.4f)
            )
        }
    }
}

// EXTRAER DETALLES REALES DESDE EL JSON DEL BACKEND
private fun findMatchingProductDetails(
    element: JsonElement?,
    targetId: String,
    targetName: String
): RealProductDetails? {
    if (element == null) return null

    val array = when {
        element.isJsonArray -> element.asJsonArray
        element.isJsonObject -> {
            val obj = element.asJsonObject
            when {
                obj.has("productos") && obj.get("productos").isJsonArray ->
                    obj.getAsJsonArray("productos")
                obj.has("data") && obj.get("data").isJsonArray ->
                    obj.getAsJsonArray("data")
                obj.has("data") && obj.get("data").isJsonObject -> {
                    val dataObj = obj.getAsJsonObject("data")
                    if (dataObj.has("productos") && dataObj.get("productos").isJsonArray) {
                        dataObj.getAsJsonArray("productos")
                    } else return null
                }
                else -> return null
            }
        }
        else -> return null
    }

    var matchedObj: JsonObject? = null
    for (entry in array) {
        if (!entry.isJsonObject) continue
        val obj = entry.asJsonObject
        val id = obj.get("id")?.takeIf { !it.isJsonNull }?.asString.orEmpty()
        val nombre = obj.get("nombre")?.takeIf { !it.isJsonNull }?.asString.orEmpty()

        if (targetId.isNotBlank() && id == targetId) {
            matchedObj = obj
            break
        }
        if (matchedObj == null && targetName.isNotBlank() && nombre.equals(targetName, ignoreCase = true)) {
            matchedObj = obj
        }
    }

    val productObj = matchedObj ?: return null

    val id = productObj.get("id")?.takeIf { !it.isJsonNull }?.asString.orEmpty()
    val nombre = productObj.get("nombre")?.takeIf { !it.isJsonNull }?.asString.orEmpty()
    val descripcion = productObj.get("descripcion")?.takeIf { !it.isJsonNull }?.asString.orEmpty()
    val precio = productObj.get("precio")?.takeIf { !it.isJsonNull }?.asDouble?.toInt() ?: 0
    val promoPrice = productObj.get("precioPromocional")
        ?.takeIf { !it.isJsonNull && it.isJsonPrimitive && it.asJsonPrimitive.isNumber }
        ?.asDouble?.toInt()

    val urlImagen = productObj.get("urlImagen")?.takeIf { !it.isJsonNull }?.asString

    val categoria = when (val cat = productObj.get("categoria")) {
        null -> ""
        else -> when {
            cat.isJsonObject -> cat.asJsonObject.get("nombre")?.takeIf { !it.isJsonNull }?.asString.orEmpty()
            cat.isJsonPrimitive -> cat.asString
            else -> ""
        }
    }

    val disponibleParaVenta = productObj.get("disponibleParaVenta")
        ?.takeIf { !it.isJsonNull }
        ?.asBoolean

    val estaDisponible = productObj.get("estaDisponible")
        ?.takeIf { !it.isJsonNull }
        ?.asBoolean ?: true

    val porcionesDisponibles = productObj.get("porcionesDisponibles")
        ?.takeIf { !it.isJsonNull && it.isJsonPrimitive && it.asJsonPrimitive.isNumber }
        ?.asInt

    val tienePorciones = porcionesDisponibles == null || porcionesDisponibles > 0
    val isAvailable = (disponibleParaVenta ?: estaDisponible) && tienePorciones

    val ingredientsList = mutableListOf<String>()
    val recetasArray = productObj.get("recetas")?.takeIf { it.isJsonArray }?.asJsonArray
    if (recetasArray != null) {
        for (recetaEntry in recetasArray) {
            if (!recetaEntry.isJsonObject) continue
            val recetaObj = recetaEntry.asJsonObject
            val ingObj = recetaObj.get("ingrediente")?.takeIf { it.isJsonObject }?.asJsonObject
            val ingName = ingObj?.get("nombre")?.takeIf { !it.isJsonNull }?.asString?.trim().orEmpty()
            if (ingName.isNotBlank() && ingName !in ingredientsList) {
                ingredientsList.add(ingName)
            }
        }
    }

    return RealProductDetails(
        id = id,
        name = nombre,
        description = descripcion,
        price = precio,
        promoPrice = promoPrice,
        category = categoria,
        imageUrl = urlImagen,
        isAvailable = isAvailable,
        availablePortions = porcionesDisponibles,
        ingredients = ingredientsList
    )
}