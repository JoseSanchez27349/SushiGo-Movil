package com.example.clinetesushigo.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Cream = Color(0xFFF8F5F0)
private val WineRed = Color(0xFF9E3038)
private val DarkText = Color(0xFF252525)
private val SoftBrown = Color(0xFF81776D)
private val Beige = Color(0xFFE9E0D5)

data class OrderBannerData(
    val id: String,
    val orderNumber: String = "00",
    val statusTag: String = "En cocina",
    val title: String = "",
    val message: String = "",
    val totalAmount: Int = 0,
    val itemsCount: Int = 1,
    val estimatedMinutes: Int = 15,
    val pickupLabel: String = "Sucursal",
    val progress: Float = 0.55f,
    val isCompleted: Boolean = false
)

@Composable
fun SushiGoNotificationBanner(
    banner: OrderBannerData?,
    onDismiss: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    durationMillis: Int = 5000
) {
    val autoCloseTimer = remember(banner?.id, banner?.statusTag) { Animatable(1f) }

    LaunchedEffect(banner) {
        if (banner != null) {
            autoCloseTimer.snapTo(1f)
            autoCloseTimer.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = durationMillis, easing = LinearEasing)
            )
            onDismiss()
        }
    }

    AnimatedVisibility(
        visible = banner != null,
        enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(tween(250)),
        exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(tween(200)),
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        if (banner != null) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onClick() },
                shape = RoundedCornerShape(18.dp),
                color = Cream,
                border = BorderStroke(1.5.dp, WineRed.copy(alpha = 0.25f)),
                shadowElevation = 10.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    // FILA SUPERIOR: Marca + Folio | Píldora central | Total
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = "SushiGo",
                                color = WineRed,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "#${banner.orderNumber}",
                                color = DarkText,
                                fontSize = 26.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "orden",
                                color = SoftBrown,
                                fontSize = 12.sp
                            )
                        }

                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = WineRed
                            ) {
                                Text(
                                    text = banner.statusTag.uppercase(),
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = "$${banner.totalAmount}",
                                color = DarkText,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = "/ ${banner.itemsCount} art.",
                                color = SoftBrown,
                                fontSize = 11.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // FILA INFERIOR: Barra con 3 nodos + Tiempo estimado
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            // Barra de progreso
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 6.dp)
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Beige)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(banner.progress.coerceIn(0f, 1f))
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(WineRed)
                                )
                            }

                            // Nodo 1: Recibido
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .background(WineRed, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Restaurant,
                                    contentDescription = "Recibido",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }

                            // Nodo 2: Cocina (Centro)
                            Box(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .size(34.dp)
                                    .background(Color.White, CircleShape)
                                    .border(2.5.dp, WineRed, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocalFireDepartment,
                                    contentDescription = "En cocina",
                                    tint = WineRed,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        // Tiempo estimado
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = if (banner.isCompleted) "Listo" else "${banner.estimatedMinutes} min",
                                color = DarkText,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = banner.pickupLabel,
                                color = SoftBrown,
                                fontSize = 10.sp
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        // Nodo 3: Listo para recoger
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .background(
                                    color = if (banner.isCompleted) WineRed else Beige,
                                    shape = CircleShape
                                )
                                .border(
                                    width = if (banner.isCompleted) 0.dp else 1.5.dp,
                                    color = if (banner.isCompleted) Color.Transparent else Color(0xFFD4C7B7),
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Listo",
                                tint = if (banner.isCompleted) Color.White else SoftBrown,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}