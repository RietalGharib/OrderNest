package com.rietalgharib.ordernest

import com.rietalgharib.ordernest.ui.dashboard.DashboardMode
import com.rietalgharib.ordernest.ui.dashboard.dashboardMode
import org.junit.Assert.assertEquals
import org.junit.Test

class DashboardPresentationTest {
    @Test fun noCustomersAndNoOrdersShowsEmptyActivation() {
        assertEquals(DashboardMode.EmptyAccount, dashboardMode(0, 0))
    }

    @Test fun customersWithoutOrdersShowsCustomersReadyActivation() {
        assertEquals(DashboardMode.CustomersReady, dashboardMode(2, 0))
    }

    @Test fun anyExistingOrderShowsNormalDashboard() {
        assertEquals(DashboardMode.BusinessDashboard, dashboardMode(0, 1))
        assertEquals(DashboardMode.BusinessDashboard, dashboardMode(3, 4))
    }
}
