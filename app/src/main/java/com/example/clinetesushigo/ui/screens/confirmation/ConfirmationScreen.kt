package com.example.clinetesushigo.ui.screens.confirmation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.clinetesushigo.data.model.Order

private val Cream = Color(0xFFF8F5F0)
private val WineRed = Color(0xFF9E3038)
private val DarkText = Color(0xFF252525)
private val SoftBrown = Color(0xFF81776D)
private val Beige = Color(0xFFE9E0D5)
private val White = Color(0xFFFFFFFF)
private val SuccessGreen = Color(0xFF3E7B47)
private val SuccessBg = Color(0xFFE8F2E9)

@Composable
fun ConfirmationScreen(
    order: Order,
    onGoHome: () -> Unit,
    onTrackOrder: () -> Unit = {}
) {
    val formattedNumber = "#${order.orderNumber.removePrefix("#")}"
    val totalItems = order.products.sumOf { it.quantity }

    val badgeScale = remember { Animatable(0.65f) }
    LaunchedEffect(Unit) {
        badgeScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessLow
            )
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Cream)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(8.dp))

        // SELLO DE CONFIRMACIÓN ANIMADO
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.graphicsLayer {
                scaleX = badgeScale.value
                scaleY = badgeScale.value
            }
        ) {
            Surface(
                modifier = Modifier.size(94.dp),
                shape = CircleShape,
                color = SuccessBg.copy(alpha = 0.6f)
            ) {}

            Surface(
                modifier = Modifier.size(72.dp),
                shape = CircleShape,
                color = SuccessGreen,
                shadowElevation = 4.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "✓",
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Bold,
                        color = White
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = "¡Pedido confirmado!",
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            color = DarkText,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Tu comanda ya fue enviada a cocina (~${order.estimatedMinutes} min).",
            fontSize = 14.sp,
            color = SoftBrown,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        // TICKET DE ORDEN
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = White),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                // CABECERA DEL TICKET CON NÚMERO DE ORDEN PROTAGONISTA
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = WineRed.copy(alpha = 0.10f)
                    ) {
                        Text(
                            text = "NÚMERO DE ORDEN",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = WineRed,
                            letterSpacing = 1.4.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = formattedNumber,
                        fontSize = 34.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = DarkText,
                        letterSpacing = 2.sp
                    )

                    if (totalItems > 0) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (totalItems == 1) "1 platillo en tu orden" else "$totalItems platillos en tu orden",
                            fontSize = 12.sp,
                            color = SoftBrown
                        )
                    }
                }

                // CORTE PERFORADO DE TICKET
                TicketPerforatedDivider()

                // DETALLES DE LA ORDEN EN CUADRÍCULA
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ConfirmationDetailCell(
                            modifier = Modifier.weight(1f),
                            label = "Estado actual",
                            value = order.status,
                            highlightColor = SuccessGreen
                        )
                        ConfirmationDetailCell(
                            modifier = Modifier.weight(1f),
                            label = "Tiempo estimado",
                            value = "~${order.estimatedMinutes} min"
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ConfirmationDetailCell(
                            modifier = Modifier.weight(1f),
                            label = "Recogida",
                            value = order.pickupTime
                        )
                        ConfirmationDetailCell(
                            modifier = Modifier.weight(1f),
                            label = "Método de pago",
                            value = order.paymentMethod
                        )
                    }

                    HorizontalDivider(color = Beige)

                    // TOTAL
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Total a pagar",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = DarkText
                            )
                            Text(
                                text = "Liquidación en mostrador",
                                fontSize = 11.sp,
                                color = SoftBrown
                            )
                        }

                        Text(
                            text = "$${order.total} MXN",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = WineRed
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // AVISO DESTACADO DE RECOGIDA EN MOSTRADOR
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = WineRed.copy(alpha = 0.07f),
            border = BorderStroke(1.dp, WineRed.copy(alpha = 0.25f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier.size(40.dp),
                    shape = CircleShape,
                    color = WineRed
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "🎟️",
                            fontSize = 18.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Recoge tu pedido en sucursal",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = DarkText
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = buildAnnotatedString {
                            append("Muestra tu número de orden ")
                            withStyle(
                                style = SpanStyle(
                                    fontWeight = FontWeight.Bold,
                                    color = WineRed
                                )
                            ) {
                                append(formattedNumber)
                            }
                            append(" en mostrador para recibir tus platillos.")
                        },
                        fontSize = 12.sp,
                        color = SoftBrown,
                        lineHeight = 16.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // BOTÓN PRINCIPAL: SEGUIMIENTO EN VIVO
        Button(
            onClick = onTrackOrder,
            modifier = Modifier
                .fillMaxWidth()
                .height(53.dp),
            shape = RoundedCornerShape(15.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = WineRed,
                contentColor = White
            )
        ) {
            Text(
                text = "Seguir mi pedido en vivo",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // BOTÓN SECUNDARIO: INICIO
        OutlinedButton(
            onClick = onGoHome,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(15.dp),
            border = BorderStroke(1.2.dp, WineRed),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = WineRed
            )
        ) {
            Text(
                text = "Regresar al inicio",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun TicketPerforatedDivider() {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(22.dp)
    ) {
        val midY = size.height / 2f
        val notchRadius = 11.dp.toPx()

        drawLine(
            color = Beige,
            start = Offset(notchRadius + 6.dp.toPx(), midY),
            end = Offset(size.width - notchRadius - 6.dp.toPx(), midY),
            strokeWidth = 1.5.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
        )

        drawCircle(
            color = Cream,
            radius = notchRadius,
            center = Offset(0f, midY)
        )

        drawCircle(
            color = Cream,
            radius = notchRadius,
            center = Offset(size.width, midY)
        )
    }
}

@Composable
private fun ConfirmationDetailCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    highlightColor: Color = DarkText
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            fontSize = 11.sp,
            color = SoftBrown
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = value,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = highlightColor
        )
    }
}