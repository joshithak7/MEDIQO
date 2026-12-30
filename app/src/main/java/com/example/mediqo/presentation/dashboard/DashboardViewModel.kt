package com.example.mediqo.presentation.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mediqo.domain.model.AppNotification
import com.example.mediqo.domain.model.DashboardSummary
import com.example.mediqo.domain.model.MedicineWithBatches
import com.example.mediqo.domain.model.Sale
import com.example.mediqo.domain.repository.BillingRepository
import com.example.mediqo.domain.repository.DashboardRepository
import com.example.mediqo.domain.repository.InventoryRepository
import com.example.mediqo.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DashboardUiState(
    val summary: DashboardSummary? = null,
    val pharmacyName: String = "MediQO Care Pharmacy",
    val currencySymbol: String = "₹",
    val notifications: List<AppNotification> = emptyList(),
    val medicines: List<MedicineWithBatches> = emptyList(),
    val allSales: List<Sale> = emptyList(),
    val isLoading: Boolean = true
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val dashboardRepository: DashboardRepository,
    inventoryRepository: InventoryRepository,
    billingRepository: BillingRepository,
    settingsRepository: SettingsRepository
) : ViewModel() {

    val uiState: StateFlow<DashboardUiState> = combine(
        dashboardRepository.observeDashboardSummary(),
        dashboardRepository.observeNotifications(),
        inventoryRepository.observeMedicinesWithBatches(),
        billingRepository.observeSales(),
        settingsRepository.pharmacyProfileFlow
    ) { summary, notifications, medicines, sales, profile ->
        DashboardUiState(
            summary = summary,
            pharmacyName = profile.pharmacyName,
            notifications = notifications,
            medicines = medicines,
            allSales = sales,
            isLoading = false
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardUiState())

    fun markNotificationRead(id: Long) {
        viewModelScope.launch { dashboardRepository.markNotificationRead(id) }
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch { dashboardRepository.markAllNotificationsRead() }
    }

    fun clearReadNotifications() {
        viewModelScope.launch { dashboardRepository.clearReadNotifications() }
    }
}
