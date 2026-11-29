package com.example.clinetesushigo.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.clinetesushigo.data.model.TokenManager
import com.example.clinetesushigo.data.repository.OrderManager
import com.example.clinetesushigo.util.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

class OrderTrackingService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var pollingJob: Job? = null

    companion object {
        const val FOREGROUND_NOTIFICATION_ID = 9001
        private const val POLLING_INTERVAL_MS = 10_000L
        private const val MAX_EMPTY_CYCLES = 3

        private val isServiceActive = AtomicBoolean(false)

        fun start(context: Context) {
            if (isServiceActive.get()) return
            val appCtx = context.applicationContext
            val intent = Intent(appCtx, OrderTrackingService::class.java)
            try {
                isServiceActive.set(true)
                ContextCompat.startForegroundService(appCtx, intent)
            } catch (e: Exception) {
                isServiceActive.set(false)
                e.printStackTrace()
            }
        }

        fun stop(context: Context) {
            isServiceActive.set(false)
            val appCtx = context.applicationContext
            appCtx.stopService(Intent(appCtx, OrderTrackingService::class.java))
        }
    }

    override fun onCreate() {
        super.onCreate()
        isServiceActive.set(true)
        OrderManager.init(applicationContext)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        isServiceActive.set(true)

        val initialNotification = buildLiveTrackerNotification()
        val serviceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
        } else {
            0
        }

        ServiceCompat.startForeground(
            this,
            FOREGROUND_NOTIFICATION_ID,
            initialNotification,
            serviceType
        )

        startPollingLoop()
        return START_STICKY
    }

    private fun startPollingLoop() {
        if (pollingJob?.isActive == true) return

        pollingJob = serviceScope.launch {
            val tokenManager = TokenManager(applicationContext)
            var emptyCycles = 0

            while (isActive) {
                if (!tokenManager.haySesionActiva()) {
                    stopSelf()
                    break
                }

                try {
                    OrderManager.fetchMyOrders(silent = true)
                } catch (e: Exception) {
                    e.printStackTrace()
                }

                val activeOrder = OrderManager.orders.firstOrNull {
                    OrderManager.isActiveOrderStatus(it.rawStatus)
                }

                if (activeOrder == null) {
                    emptyCycles++
                    if (emptyCycles >= MAX_EMPTY_CYCLES) {
                        stopSelf()
                        break
                    }
                } else {
                    emptyCycles = 0
                    actualizarNotificacionSegura()
                }

                delay(POLLING_INTERVAL_MS)
            }
        }
    }

    private fun actualizarNotificacionSegura() {
        try {
            NotificationManagerCompat.from(applicationContext)
                .notify(FOREGROUND_NOTIFICATION_ID, buildLiveTrackerNotification())
        } catch (_: SecurityException) {
            // Sin permiso POST_NOTIFICATIONS en Android 13+
        }
    }

    private fun buildLiveTrackerNotification() = run {
        val activeOrder = OrderManager.orders.firstOrNull {
            OrderManager.isActiveOrderStatus(it.rawStatus)
        }

        if (activeOrder != null) {
            val snapshot = OrderManager.computeLiveProgress(activeOrder)
            val itemsCount = activeOrder.products.sumOf { it.quantity }.coerceAtLeast(1)

            NotificationHelper.buildOrderNotification(
                context = applicationContext,
                notificationId = FOREGROUND_NOTIFICATION_ID,
                orderNumber = activeOrder.orderNumber,
                statusTag = snapshot.statusTag,
                title = "Pedido #${activeOrder.orderNumber}",
                message = activeOrder.status,
                totalAmount = activeOrder.total,
                itemsCount = itemsCount,
                estimatedMinutes = snapshot.remainingMinutes,
                pickupLabel = snapshot.pickupLabel,
                progressPercent = snapshot.progressPercent,
                currentStep = snapshot.currentStep,
                isCompleted = snapshot.isCompleted,
                isOngoingTracker = true,
                targetRoute = "orders"
            )
        } else {
            NotificationHelper.buildOrderNotification(
                context = applicationContext,
                notificationId = FOREGROUND_NOTIFICATION_ID,
                orderNumber = "SushiGo",
                statusTag = "Recibido",
                title = "Siguiendo tu pedido",
                message = "Consultando estado en cocina...",
                totalAmount = 0,
                itemsCount = 1,
                estimatedMinutes = 15,
                pickupLabel = "Sucursal",
                progressPercent = 15,
                currentStep = 1,
                isCompleted = false,
                isOngoingTracker = true,
                targetRoute = "orders"
            )
        }
    }

    override fun onDestroy() {
        isServiceActive.set(false)
        pollingJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}