package com.expensetracker.app

import android.app.Application
import com.expensetracker.app.di.AppContainer

class ExpenseTrackerApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
