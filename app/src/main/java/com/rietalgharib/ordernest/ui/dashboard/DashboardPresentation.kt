package com.rietalgharib.ordernest.ui.dashboard

enum class DashboardMode { EmptyAccount, CustomersReady, BusinessDashboard }

fun dashboardMode(customerCount: Int, orderCount: Int): DashboardMode = when {
    orderCount > 0 -> DashboardMode.BusinessDashboard
    customerCount > 0 -> DashboardMode.CustomersReady
    else -> DashboardMode.EmptyAccount
}
