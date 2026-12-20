package com.expensetracker.app.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
data object DashboardRoute : NavKey

@Serializable
data class AddEditTransactionRoute(val transactionId: Long? = null) : NavKey

@Serializable
data object SettingsRoute : NavKey

@Serializable
data object BackupRoute : NavKey

@Serializable
data object MonthDetailsRoute : NavKey

@Serializable
data object InsightsRoute : NavKey

@Serializable
data object ActivityRoute : NavKey
