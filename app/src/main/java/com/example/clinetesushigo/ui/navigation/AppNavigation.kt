package com.example.clinetesushigo.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext

import com.example.clinetesushigo.data.model.Order
import com.example.clinetesushigo.data.model.TokenManager
import com.example.clinetesushigo.data.repository.CartManager
import com.example.clinetesushigo.data.repository.OrderManager

import com.example.clinetesushigo.ui.components.SushiGoNavigationDrawer

import com.example.clinetesushigo.ui.screens.MyOrdersScreen
import com.example.clinetesushigo.ui.screens.cart.CartScreen
import com.example.clinetesushigo.ui.screens.checkout.CheckoutScreen
import com.example.clinetesushigo.ui.screens.confirmation.ConfirmationScreen
import com.example.clinetesushigo.ui.screens.contact.ContactScreen
import com.example.clinetesushigo.ui.screens.forgotpassword.ForgotPasswordScreen
import com.example.clinetesushigo.ui.screens.home.HomeScreen
import com.example.clinetesushigo.ui.screens.login.LoginScreen
import com.example.clinetesushigo.ui.screens.productdetail.ProductDetailScreen
import com.example.clinetesushigo.ui.screens.profile.ProfileScreen
import com.example.clinetesushigo.ui.screens.promotions.PromotionsScreen
import com.example.clinetesushigo.ui.screens.register.RegisterScreen
import com.example.clinetesushigo.ui.screens.splash.SplashScreen

import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun AppNavigation(
    pendingScreen: String? = null,
    onPendingScreenConsumed: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tokenManager = remember { TokenManager(context) }

    LaunchedEffect(Unit) {
        OrderManager.init(context)
    }

    var currentScreen by remember {
        val hasSession = tokenManager.haySesionActiva()
        mutableStateOf(
            when {
                hasSession && !pendingScreen.isNullOrBlank() -> pendingScreen
                hasSession -> "home"
                else -> "splash"
            }
        )
    }

    var currentOrder by remember { mutableStateOf<Order?>(null) }

    var selectedProductId by remember { mutableStateOf("") }
    var selectedProductName by remember { mutableStateOf("") }
    var selectedProductDescription by remember { mutableStateOf("") }
    var selectedProductPrice by remember { mutableIntStateOf(0) }
    var selectedProductEmoji by remember { mutableStateOf("") }
    var selectedProductCategory by remember { mutableStateOf("") }
    var selectedProductProtein by remember { mutableStateOf("") }
    var selectedProductVegetarian by remember { mutableStateOf(false) }
    var selectedProductSpicy by remember { mutableStateOf(false) }
    var selectedProductPreparation by remember { mutableStateOf("") }
    var selectedProductImage by remember { mutableStateOf("") }

    LaunchedEffect(pendingScreen) {
        if (!pendingScreen.isNullOrBlank()) {
            if (tokenManager.haySesionActiva()) {
                currentScreen = pendingScreen
            }
            onPendingScreenConsumed()
        }
    }

    val isAuthenticated = currentScreen !in listOf("splash", "login", "register", "forgot")

    LaunchedEffect(isAuthenticated) {
        if (!isAuthenticated) return@LaunchedEffect
        CartManager.syncCart()
        CartManager.refreshPromotionsFromBackend(tokenManager)
        OrderManager.fetchMyOrders(silent = true)
        while (true) {
            delay(5_000)
            val hasActiveOrder = OrderManager.orders.any {
                OrderManager.isActiveOrderStatus(it.rawStatus)
            }
            if (hasActiveOrder) {
                OrderManager.fetchMyOrders(silent = true)
            }
        }
    }

    BackHandler(enabled = currentScreen != "splash" && currentScreen != "home") {
        currentScreen = when (currentScreen) {
            "login" -> "splash"
            "register" -> "login"
            "forgot" -> "login"

            "productdetail" -> "home"
            "branches" -> "home"
            "contact" -> "home"
            "promotions" -> "home"

            "cart" -> "home"
            "checkout" -> "cart"

            "confirmation" -> "home"
            "profile" -> "home"
            "orders" -> "home"

            else -> "home"
        }
    }

    val screenContent: @Composable () -> Unit = {
        when (currentScreen) {
            "splash" -> SplashScreen(
                onStart = {
                    currentScreen = if (tokenManager.haySesionActiva()) "home" else "login"
                }
            )

            "login" -> LoginScreen(
                onLogin = {
                    scope.launch {
                        CartManager.syncCart()
                        CartManager.refreshPromotionsFromBackend(tokenManager)
                        OrderManager.fetchMyOrders(silent = true)
                    }
                    currentScreen = "home"
                },
                onRegister = {
                    currentScreen = "register"
                },
                onForgotPassword = {
                    currentScreen = "forgot"
                }
            )

            "register" -> RegisterScreen(
                onRegister = {
                    currentScreen = "login"
                },
                onLogin = {
                    currentScreen = "login"
                }
            )

            "home" -> HomeScreen(
                bearerToken = tokenManager.obtenerToken(),
                onOpenCart = {
                    currentScreen = "cart"
                },
                onOpenMenu = {},
                onOpenProfile = {
                    currentScreen = "profile"
                },
                onOpenPromotions = {
                    currentScreen = "promotions"
                },
                onOpenProduct = { id, name, description, price, emoji,
                                  category, protein, vegetarian,
                                  spicy, preparation, imageUrl ->
                    selectedProductId = id
                    selectedProductName = name
                    selectedProductDescription = description
                    selectedProductPrice = price
                    selectedProductEmoji = emoji
                    selectedProductCategory = category
                    selectedProductProtein = protein
                    selectedProductVegetarian = vegetarian
                    selectedProductSpicy = spicy
                    selectedProductPreparation = preparation
                    selectedProductImage = imageUrl
                    currentScreen = "productdetail"
                }
            )

            "productdetail" -> ProductDetailScreen(
                name = selectedProductName,
                description = selectedProductDescription,
                price = selectedProductPrice,
                emoji = selectedProductEmoji,
                category = selectedProductCategory,
                protein = selectedProductProtein,
                vegetarian = selectedProductVegetarian,
                spicy = selectedProductSpicy,
                preparation = selectedProductPreparation,
                imageUrl = selectedProductImage,
                onBack = {
                    currentScreen = "home"
                },
                onAddToCart = { quantity ->
                    CartManager.addProduct(
                        productoId = selectedProductId,
                        name = selectedProductName,
                        description = selectedProductDescription,
                        price = selectedProductPrice,
                        emoji = selectedProductEmoji,
                        imageUrl = selectedProductImage.ifBlank { null },
                        quantity = quantity
                    )
                    currentScreen = "cart"
                }
            )

            "contact" -> ContactScreen()

            "promotions" -> PromotionsScreen(
                onBack = {
                    currentScreen = "home"
                },
                onOpenCart = {
                    currentScreen = "cart"
                }
            )

            "cart" -> CartScreen(
                onBack = {
                    currentScreen = "home"
                },
                onContinueShopping = {
                    currentScreen = "checkout"
                }
            )

            "checkout" -> CheckoutScreen(
                onBack = {
                    currentScreen = "cart"
                },
                onConfirmOrder = { createdOrder ->
                    currentOrder = createdOrder
                    currentScreen = "confirmation"
                }
            )

            "confirmation" -> currentOrder?.let { order ->
                ConfirmationScreen(
                    order = order,
                    onGoHome = {
                        currentScreen = "home"
                    },
                    onTrackOrder = {
                        currentScreen = "orders"
                    }
                )
            }

            "profile" -> ProfileScreen(
                onBack = {
                    currentScreen = "home"
                },
                onViewOrders = {
                    currentScreen = "orders"
                },
                onLogout = {
                    tokenManager.cerrarSesion()
                    CartManager.cartItems.clear()
                    CartManager.removerPromocion()
                    OrderManager.clearSession()
                    currentScreen = "login"
                }
            )

            "orders" -> MyOrdersScreen(
                onBack = {
                    currentScreen = "home"
                },
                onOpenCart = {
                    currentScreen = "cart"
                }
            )

            "forgot" -> ForgotPasswordScreen(
                onPasswordResetSuccess = {
                    currentScreen = "login"
                },
                onBackToLogin = {
                    currentScreen = "login"
                }
            )
        }
    }

    val drawerScreens = listOf(
        "home",
        "cart",
        "contact",
        "promotions",
        "profile",
        "orders"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        if (currentScreen in drawerScreens) {
            SushiGoNavigationDrawer(
                currentScreen = currentScreen,
                onNavigate = { destination ->
                    currentScreen = destination
                }
            ) {
                screenContent()
            }
        } else {
            screenContent()
        }
    }
}