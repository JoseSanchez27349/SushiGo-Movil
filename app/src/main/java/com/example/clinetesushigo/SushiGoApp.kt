package com.example.clinetesushigo

import android.app.Application
import com.example.clinetesushigo.data.network.RetrofitClient

class SushiGoApp : Application() {
    override fun onCreate() {
        super.onCreate()
        RetrofitClient.init(this)
    }
}