package com.example.clinetesushigo.data.network

import android.content.Context
import android.util.Log
import com.example.clinetesushigo.data.api.AuthApiService
import com.example.clinetesushigo.data.api.CartApiService
import com.example.clinetesushigo.data.api.MenuApiService
import com.example.clinetesushigo.data.api.OrderApiService
import com.example.clinetesushigo.data.model.TokenManager
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitClient {

    const val BASE_URL = "http://172.20.10.9:3000/"

    @Volatile
    private var tokenManager: TokenManager? = null

    fun init(context: Context) {
        if (tokenManager == null) {
            synchronized(this) {
                if (tokenManager == null) {
                    tokenManager = TokenManager(context.applicationContext)
                }
            }
        }
    }

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            val originalRequest = chain.request()
            val requestBuilder = originalRequest.newBuilder()
            val token = tokenManager?.obtenerToken()

            Log.d("API_AUTH", "URL: ${originalRequest.url} | Token presente: ${!token.isNullOrBlank()}")

            if (!token.isNullOrBlank() && originalRequest.header("Authorization").isNullOrBlank()) {
                val cleanToken = token.trim()
                val bearer = if (cleanToken.startsWith("Bearer ", ignoreCase = true)) {
                    cleanToken
                } else {
                    "Bearer $cleanToken"
                }
                requestBuilder.addHeader("Authorization", bearer)
            }

            if (originalRequest.header("x-app-origen").isNullOrBlank()) {
                requestBuilder.addHeader("x-app-origen", "movil")
            }

            chain.proceed(requestBuilder.build())
        }
        .build()

    private val retrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    val authApiService: AuthApiService by lazy {
        retrofit.create(AuthApiService::class.java)
    }

    val menuApiService: MenuApiService by lazy {
        retrofit.create(MenuApiService::class.java)
    }

    val cartApiService: CartApiService by lazy {
        retrofit.create(CartApiService::class.java)
    }

    val orderApiService: OrderApiService by lazy {
        retrofit.create(OrderApiService::class.java)
    }

    fun resolveImageUrl(path: String?): String? {
        if (path.isNullOrBlank() || path == "null") return null
        if (path.startsWith("http://") || path.startsWith("https://")) return path
        val cleanBase = BASE_URL.trimEnd('/')
        val cleanPath = if (path.startsWith("/")) path else "/$path"
        return "$cleanBase$cleanPath"
    }
}