package com.example.airportsapp

import android.app.Application
import com.example.airportsapp.data.local.AppDatabase
import com.example.airportsapp.data.preferences.UserPreferences

class AirportsApp : Application() {
    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val userPreferences: UserPreferences by lazy { UserPreferences(this) }
}