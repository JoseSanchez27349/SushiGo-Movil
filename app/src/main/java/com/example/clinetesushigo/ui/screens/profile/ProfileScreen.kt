package com.example.clinetesushigo.ui.screens.profile

import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.clinetesushigo.data.repository.OrderManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val Cream = Color(0xFFF8F5F0)
private val WineRed = Color(0xFF9E3038)
private val DarkText = Color(0xFF252525)
private val SoftBrown = Color(0xFF81776D)
private val Beige = Color(0xFFE9E0D5)
private val White = Color.White

@Composable
fun ProfileScreen(
    onBack: () -> Unit,
    onViewOrders: () -> Unit,
    onLogout: () -> Unit
) {
    val context = LocalContext.current

    var name by remember { mutableStateOf("Cliente SushiGo") }
    var email by remember { mutableStateOf("cliente@email.com") }
    var phone by remember { mutableStateOf("") }

    // Respaldo temporal por si el usuario cancela la edición
    var draftName by remember { mutableStateOf(name) }
    var draftEmail by remember { mutableStateOf(email) }
    var draftPhone by remember { mutableStateOf(phone) }

    var editing by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var savePulse by remember { mutableIntStateOf(0) }

    val totalOrdersCount = OrderManager.orders.size

    // INICIALES DINÁMICAS PARA EL AVATAR
    val initials = remember(name) {
        val parts = name.trim().split("\\s+".toRegex()).filter { it.isNotBlank() }
        when {
            parts.size >= 2 -> "${parts[0].first()}${parts[1].first()}".uppercase()
            parts.size == 1 -> parts[0].take(2).uppercase()
            else -> "SG"
        }
    }

    // ANIMACIÓN DE ENTRADA
    val contentAlpha = remember { Animatable(0f) }
    val contentOffsetY = remember { Animatable(24f) }

    LaunchedEffect(Unit) {
        launch {
            contentAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)
            )
        }
        launch {
            contentOffsetY.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
    }

    // REBOTE DEL AVATAR AL GUARDAR CAMBIOS
    val avatarScale = remember { Animatable(1f) }
    LaunchedEffect(savePulse) {
        if (savePulse > 0) {
            avatarScale.animateTo(1.08f, tween(110))
            avatarScale.animateTo(
                1f,
                spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
        }
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            containerColor = White,
            shape = RoundedCornerShape(20.dp),
            title = {
                Text(
                    text = "Cerrar sesión",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = DarkText
                )
            },
            text = {
                Text(
                    text = "¿Seguro que deseas salir de tu cuenta? Tendrás que iniciar sesión nuevamente para realizar pedidos.",
                    fontSize = 14.sp,
                    color = SoftBrown,
                    lineHeight = 20.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutDialog = false
                        onLogout()
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = WineRed,
                        contentColor = White
                    )
                ) {
                    Text("Sí, salir", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text(
                        text = "Cancelar",
                        color = SoftBrown,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Cream)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 20.dp)
            .graphicsLayer {
                alpha = contentAlpha.value
                translationY = contentOffsetY.value
            }
    ) {
        // BARRA SUPERIOR
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Mi perfil",
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold,
                    color = DarkText
                )
                Text(
                    text = "Gestiona tu cuenta y preferencias",
                    fontSize = 12.sp,
                    color = SoftBrown
                )
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = WineRed.copy(alpha = 0.10f)
            ) {
                Text(
                    text = "SUSHIGO",
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = WineRed,
                    letterSpacing = 1.5.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // TARJETA PRINCIPAL DE AVATAR Y RESUMEN
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = White),
            border = BorderStroke(1.dp, Beige.copy(alpha = 0.75f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // AVATAR CON ANILLO DECORATIVO
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.graphicsLayer {
                        scaleX = avatarScale.value
                        scaleY = avatarScale.value
                    }
                ) {
                    Surface(
                        modifier = Modifier.size(96.dp),
                        shape = CircleShape,
                        color = WineRed.copy(alpha = 0.12f)
                    ) {}

                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(WineRed, Color(0xFF7B2128))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = initials,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = White,
                            letterSpacing = 1.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = name,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = DarkText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(3.dp))

                Text(
                    text = email,
                    fontSize = 13.sp,
                    color = SoftBrown,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(16.dp))

                HorizontalDivider(color = Beige)

                Spacer(modifier = Modifier.height(14.dp))

                // MÉTRICAS RÁPIDAS DEL CLIENTE
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ProfileStatItem(
                        value = "$totalOrdersCount",
                        label = if (totalOrdersCount == 1) "Pedido" else "Pedidos"
                    )

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(28.dp)
                            .background(Beige)
                    )

                    ProfileStatItem(
                        value = "Activo",
                        label = "Estado de cuenta",
                        valueColor = Color(0xFF2E7D32)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // TARJETA DE INFORMACIÓN PERSONAL (LECTURA / EDICIÓN)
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "INFORMACIÓN PERSONAL",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = SoftBrown,
                        letterSpacing = 1.sp
                    )

                    if (!editing) {
                        Text(
                            text = "Editar",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = WineRed,
                            modifier = Modifier.clickable {
                                draftName = name
                                draftEmail = email
                                draftPhone = phone
                                editing = true
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                AnimatedContent(
                    targetState = editing,
                    transitionSpec = {
                        fadeIn(tween(200)).togetherWith(fadeOut(tween(160)))
                    },
                    label = "profileEditMode"
                ) { isEditing ->
                    if (isEditing) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedTextField(
                                value = draftName,
                                onValueChange = { draftName = it },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("Nombre completo", fontSize = 12.sp) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = profileTextFieldColors()
                            )

                            OutlinedTextField(
                                value = draftEmail,
                                onValueChange = { draftEmail = it },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("Correo electrónico", fontSize = 12.sp) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                shape = RoundedCornerShape(14.dp),
                                colors = profileTextFieldColors()
                            )

                            OutlinedTextField(
                                value = draftPhone,
                                onValueChange = { draftPhone = it },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("Teléfono (10 dígitos)", fontSize = 12.sp) },
                                placeholder = { Text("Ej. 33 1234 5678", fontSize = 13.sp, color = SoftBrown) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                shape = RoundedCornerShape(14.dp),
                                colors = profileTextFieldColors()
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { editing = false },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp),
                                    shape = RoundedCornerShape(13.dp),
                                    border = BorderStroke(1.dp, Beige),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = SoftBrown
                                    )
                                ) {
                                    Text(
                                        text = "Cancelar",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }

                                Button(
                                    onClick = {
                                        if (draftName.trim().isBlank()) {
                                            Toast.makeText(
                                                context,
                                                "Ingresa tu nombre",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                            return@Button
                                        }
                                        name = draftName.trim()
                                        email = draftEmail.trim()
                                        phone = draftPhone.trim()
                                        editing = false
                                        savePulse++
                                        Toast.makeText(
                                            context,
                                            "Perfil actualizado",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    },
                                    modifier = Modifier
                                        .weight(1.3f)
                                        .height(48.dp),
                                    shape = RoundedCornerShape(13.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = WineRed,
                                        contentColor = White
                                    )
                                ) {
                                    Text(
                                        text = "Guardar cambios",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            ProfileInfoRow(
                                icon = "👤",
                                label = "Nombre",
                                value = name
                            )
                            HorizontalDivider(color = Beige.copy(alpha = 0.6f))
                            ProfileInfoRow(
                                icon = "✉️",
                                label = "Correo electrónico",
                                value = email
                            )
                            HorizontalDivider(color = Beige.copy(alpha = 0.6f))
                            ProfileInfoRow(
                                icon = "📱",
                                label = "Teléfono",
                                value = phone.ifBlank { "Sin teléfono registrado" },
                                isPlaceholder = phone.isBlank()
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // ACCESO DIRECTO AL HISTORIAL DE PEDIDOS
        Surface(
            onClick = onViewOrders,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = White,
            border = BorderStroke(1.dp, Beige.copy(alpha = 0.75f)),
            shadowElevation = 1.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 15.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier.size(42.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = Cream
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(text = "🍣", fontSize = 20.sp)
                    }
                }

                Spacer(modifier = Modifier.width(13.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Mis pedidos anteriores",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = DarkText
                    )
                    Text(
                        text = "Consulta tu historial y vuelve a pedir",
                        fontSize = 11.sp,
                        color = SoftBrown
                    )
                }

                Text(
                    text = "›",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = WineRed
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // BOTÓN CERRAR SESIÓN
        val logoutInteraction = remember { MutableInteractionSource() }
        val isLogoutPressed by logoutInteraction.collectIsPressedAsState()
        val logoutScale by animateFloatAsState(
            targetValue = if (isLogoutPressed) 0.97f else 1f,
            animationSpec = spring(stiffness = Spring.StiffnessMedium),
            label = "logoutScale"
        )

        OutlinedButton(
            onClick = { showLogoutDialog = true },
            interactionSource = logoutInteraction,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .graphicsLayer {
                    scaleX = logoutScale
                    scaleY = logoutScale
                },
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.2.dp, WineRed.copy(alpha = 0.6f)),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = White,
                contentColor = WineRed
            )
        ) {
            Text(
                text = "Cerrar sesión",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun ProfileStatItem(
    value: String,
    label: String,
    valueColor: Color = DarkText
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            fontSize = 16.sp,
            fontWeight = FontWeight.ExtraBold,
            color = valueColor
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            color = SoftBrown
        )
    }
}

@Composable
private fun ProfileInfoRow(
    icon: String,
    label: String,
    value: String,
    isPlaceholder: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier.size(36.dp),
            shape = CircleShape,
            color = Cream
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(text = icon, fontSize = 16.sp)
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                fontSize = 11.sp,
                color = SoftBrown
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                fontSize = 14.sp,
                fontWeight = if (isPlaceholder) FontWeight.Normal else FontWeight.SemiBold,
                color = if (isPlaceholder) SoftBrown else DarkText
            )
        }
    }
}

@Composable
private fun profileTextFieldColors() = OutlinedTextFieldDefaults.colors(
    unfocusedContainerColor = Cream.copy(alpha = 0.55f),
    focusedContainerColor = White,
    unfocusedBorderColor = Beige,
    focusedBorderColor = WineRed,
    focusedLabelColor = WineRed,
    unfocusedLabelColor = SoftBrown,
    focusedTextColor = DarkText,
    unfocusedTextColor = DarkText,
    cursorColor = WineRed
)