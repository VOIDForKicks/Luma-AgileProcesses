package com.example.luma_project

import android.app.Application
import com.google.firebase.FirebaseApp

class LumaApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        try {
            FirebaseApp.initializeApp(this)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
