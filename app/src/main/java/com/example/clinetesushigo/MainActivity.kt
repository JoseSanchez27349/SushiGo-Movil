package com.example.clinetesushigo

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.core.content.ContextCompat
import com.example.clinetesushigo.data.network.RetrofitClient
import com.example.clinetesushigo.data.repository.OrderManager
import com.example.clinetesushigo.ui.navigation.AppNavigation
import com.example.clinetesushigo.ui.theme.ClineteSushiGoTheme
import com.example.clinetesushigo.util.NotificationHelper

class MainActivity : ComponentActivity() {

    companion object {
        const val EXTRA_TARGET_SCREEN = "extra_target_screen"
    }

    private var pendingScreen by mutableStateOf<String?>(null)

    private val requestNotificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { _ ->
            // Una vez aceptado o rechazado, el interruptor ya queda habilitado en Ajustes del teléfono
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        RetrofitClient.init(applicationContext)
        NotificationHelper.createNotificationChannel(applicationContext)
        OrderManager.init(applicationContext)

        pedirPermisoNotificaciones()
        extractTargetScreen(intent)

        enableEdgeToEdge()

        setContent {
            ClineteSushiGoTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color.White
                ) {
                    AppNavigation(
                        pendingScreen = pendingScreen,
                        onPendingScreenConsumed = { pendingScreen = null }
                    )
                }
            }
        }
    }

    private fun pedirPermisoNotificaciones() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val yaTienePermiso = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

            if (!yaTienePermiso) {
                requestNotificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractTargetScreen(intent)
    }

    private fun extractTargetScreen(intent: Intent?) {
        val target = intent?.getStringExtra(EXTRA_TARGET_SCREEN)
        if (!target.isNullOrBlank()) {
            pendingScreen = target
            intent.removeExtra(EXTRA_TARGET_SCREEN)
        }
    }
}