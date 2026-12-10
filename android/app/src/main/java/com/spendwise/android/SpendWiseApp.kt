package com.spendwise.android

import android.app.Application
import com.spendwise.android.data.AppDatabase

class SpendWiseApp : Application() {
    val database: AppDatabase by lazy { AppDatabase.get(this) }
}
