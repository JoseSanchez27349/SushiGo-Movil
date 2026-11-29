package com.example.clinetesushigo.util

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.widget.RemoteViews
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.clinetesushigo.MainActivity
import com.example.clinetesushigo.R

object NotificationHelper {

    const val CHANNEL_ID = "sushigo_orders_alerts_v2"
    const val TRACKING_CHANNEL_ID = "sushigo_tracking_channel"

    private const val WINE_RED_COLOR = 0xFF9E3038.toInt()
    private const val BEIGE_TRACK_COLOR = 0xFFE9E0D5.toInt()
    private const val SOFT_BROWN_COLOR = 0xFF81776D.toInt()

    private fun getNotificationSoundUri(context: Context): Uri {
        return RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
    }

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java)
            val soundUri = getNotificationSoundUri(context)

            val audioAttributes = AudioAttributes.Builder()
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .build()

            val alertChannel = NotificationChannel(
                CHANNEL_ID,
                "Actualizaciones de Pedidos",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alertas con sonido cuando tu pedido cambia de estado"
                enableLights(true)
                lightColor = WINE_RED_COLOR
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 250, 150, 250)
                setSound(soundUri, audioAttributes)
            }
            manager.createNotificationChannel(alertChannel)

            val trackingChannel = NotificationChannel(
                TRACKING_CHANNEL_ID,
                "Seguimiento en vivo",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Mantiene activo el seguimiento de tu orden en curso"
                setShowBadge(false)
                setSound(null, null)
            }
            manager.createNotificationChannel(trackingChannel)
        }
    }

    private fun createProgressBitmap(progressPercent: Int): Bitmap {
        val width = 500
        val height = 16
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val radius = height / 2f

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = BEIGE_TRACK_COLOR
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(RectF(0f, 0f, width.toFloat(), height.toFloat()), radius, radius, bgPaint)

        val clamped = progressPercent.coerceIn(0, 100)
        if (clamped > 0) {
            val fillWidth = (width * (clamped / 100f)).coerceAtLeast(height.toFloat())
            val fgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = WINE_RED_COLOR
                style = Paint.Style.FILL
            }
            canvas.drawRoundRect(RectF(0f, 0f, fillWidth, height.toFloat()), radius, radius, fgPaint)
        }

        return bitmap
    }

    fun buildOrderNotification(
        context: Context,
        notificationId: Int,
        orderNumber: String = "00",
        statusTag: String = "En cocina",
        title: String = "Seguimiento de pedido",
        message: String = "",
        totalAmount: Int = 0,
        itemsCount: Int = 1,
        estimatedMinutes: Int = 15,
        pickupLabel: String = "Sucursal",
        progressPercent: Int = 55,
        currentStep: Int = 2,
        isCompleted: Boolean = false,
        isOngoingTracker: Boolean = false,
        targetRoute: String = "orders"
    ): Notification {
        createNotificationChannel(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_TARGET_SCREEN, targetRoute)
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val formattedFolio = "#$orderNumber"
        val formattedTotal = "\$$totalAmount"
        val formattedEta = if (isCompleted) "Listo" else "$estimatedMinutes min"
        val formattedItems = "/ $itemsCount art."
        val progressBitmap = createProgressBitmap(progressPercent)

        val collapsedView = RemoteViews(context.packageName, R.layout.notification_sushigo_collapsed).apply {
            setTextViewText(R.id.tv_col_order_number, formattedFolio)
            setTextViewText(R.id.tv_col_status_pill, statusTag.uppercase())
            setTextViewText(R.id.tv_col_eta, formattedEta)
            setTextViewText(R.id.tv_col_total, formattedTotal)
            setImageViewBitmap(R.id.iv_col_order_progress, progressBitmap)
        }

        val midNodeBg = when {
            currentStep >= 3 || isCompleted -> R.drawable.bg_notif_node_solid
            currentStep == 2 -> R.drawable.bg_notif_node_ring
            else -> R.drawable.bg_notif_node_inactive
        }
        val midNodeTint = when {
            currentStep >= 3 || isCompleted -> Color.WHITE
            currentStep == 2 -> WINE_RED_COLOR
            else -> SOFT_BROWN_COLOR
        }

        val endNodeBg = if (currentStep >= 3 || isCompleted) {
            R.drawable.bg_notif_node_solid
        } else {
            R.drawable.bg_notif_node_inactive
        }
        val endNodeTint = if (currentStep >= 3 || isCompleted) {
            Color.WHITE
        } else {
            SOFT_BROWN_COLOR
        }

        val expandedView = RemoteViews(context.packageName, R.layout.notification_sushigo_expanded).apply {
            setTextViewText(R.id.tv_exp_order_number, formattedFolio)
            setTextViewText(R.id.tv_exp_status_pill, statusTag.uppercase())
            setTextViewText(R.id.tv_exp_total, formattedTotal)
            setTextViewText(R.id.tv_exp_items_count, formattedItems)
            setImageViewBitmap(R.id.iv_notif_order_progress, progressBitmap)
            setTextViewText(R.id.tv_exp_eta, formattedEta)
            setTextViewText(R.id.tv_exp_pickup, pickupLabel)

            setInt(R.id.fl_notif_node_mid, "setBackgroundResource", midNodeBg)
            setInt(R.id.iv_exp_node_mid, "setColorFilter", midNodeTint)

            setInt(R.id.fl_notif_node_end, "setBackgroundResource", endNodeBg)
            setInt(R.id.iv_exp_node_end, "setColorFilter", endNodeTint)
        }

        val channelToUse = if (isOngoingTracker) TRACKING_CHANNEL_ID else CHANNEL_ID

        val builder = NotificationCompat.Builder(context, channelToUse)
            .setSmallIcon(R.drawable.ic_notification_sushigo)
            .setColor(WINE_RED_COLOR)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(collapsedView)
            .setCustomBigContentView(expandedView)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setPriority(if (isOngoingTracker) NotificationCompat.PRIORITY_LOW else NotificationCompat.PRIORITY_HIGH)
            .setOnlyAlertOnce(isOngoingTracker)
            .setOngoing(isOngoingTracker)
            .setAutoCancel(!isOngoingTracker)
            .setContentIntent(pendingIntent)

        if (!isOngoingTracker) {
            builder
                .setSound(getNotificationSoundUri(context))
                .setVibrate(longArrayOf(0, 250, 150, 250))
        }

        return builder.build()
    }

    fun showOrderNotification(
        context: Context,
        notificationId: Int,
        orderNumber: String = "00",
        statusTag: String = "Actualización",
        title: String = "Actualización de pedido",
        message: String = "",
        totalAmount: Int = 0,
        itemsCount: Int = 1,
        estimatedMinutes: Int = 15,
        pickupLabel: String = "Sucursal",
        progressPercent: Int = 55,
        currentStep: Int = 2,
        isCompleted: Boolean = false,
        targetRoute: String = "orders"
    ) {
        val notification = buildOrderNotification(
            context = context,
            notificationId = notificationId,
            orderNumber = orderNumber,
            statusTag = statusTag,
            title = title,
            message = message,
            totalAmount = totalAmount,
            itemsCount = itemsCount,
            estimatedMinutes = estimatedMinutes,
            pickupLabel = pickupLabel,
            progressPercent = progressPercent,
            currentStep = currentStep,
            isCompleted = isCompleted,
            isOngoingTracker = false,
            targetRoute = targetRoute
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ActivityCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        NotificationManagerCompat.from(context).notify(notificationId, notification)
    }
}