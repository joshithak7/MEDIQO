package com.example.mediqo.navigation

import android.net.Uri

/**
 * Central route registry for all 10 MEDIQO modules (50 screens) plus Workspace Settings.
 */
object Routes {
    // Module 1: MediSecure – Authentication (Screens 1–5)
    const val AUTH_WELCOME = "auth/welcome"
    const val AUTH_LOGIN = "auth/login"
    const val AUTH_REGISTER = "auth/register"
    const val AUTH_FORGOT = "auth/forgot"
    const val AUTH_RESET = "auth/reset/{email}/{demoCode}"
    const val AUTH_SUCCESS = "auth/success"

    fun authReset(email: String, demoCode: String = "") =
        "auth/reset/${Uri.encode(email)}/${Uri.encode(demoCode.ifBlank { "NONE" })}"

    // Module 2: MediDashboard – Central Dashboard (Screens 6–10)
    const val DASHBOARD_MAIN = "dashboard/main"
    const val DASHBOARD_SALES = "dashboard/sales"
    const val DASHBOARD_INVENTORY = "dashboard/inventory"
    const val DASHBOARD_TRANSACTIONS = "dashboard/transactions"
    const val DASHBOARD_NOTIFICATIONS = "dashboard/notifications"

    // Module 3: MediScan AI – Prescription OCR (Screens 11–15)
    const val RX_CAMERA = "prescription/camera"
    const val RX_UPLOAD = "prescription/upload"
    const val RX_PROCESSING = "prescription/processing"
    const val RX_REVIEW = "prescription/review/{id}"
    const val RX_VERIFY = "prescription/verify/{id}"

    fun rxReview(id: Long) = "prescription/review/$id"
    fun rxVerify(id: Long) = "prescription/verify/$id"

    // Module 4: StockSync – Inventory Management (Screens 16–20)
    const val INVENTORY_OVERVIEW = "inventory/overview"
    const val INVENTORY_DETAIL = "inventory/detail/{id}"
    const val INVENTORY_ADD = "inventory/add"
    const val INVENTORY_EDIT = "inventory/edit/{id}"
    const val INVENTORY_MOVEMENTS = "inventory/movements"

    fun inventoryDetail(id: Long) = "inventory/detail/$id"
    fun inventoryEdit(id: Long) = "inventory/edit/$id"

    // Module 5: ExpiryShield – Expiry Monitoring (Screens 21–25)
    const val EXPIRY_DASHBOARD = "expiry/dashboard"
    const val EXPIRY_EXPIRED = "expiry/expired"
    const val EXPIRY_UPCOMING = "expiry/upcoming"
    const val EXPIRY_BATCH = "expiry/batch/{batchId}"
    const val EXPIRY_SETTINGS = "expiry/settings"

    fun expiryBatch(batchId: Long) = "expiry/batch/$batchId"

    // Module 6: StockPulse – Low-Stock Alerts (Screens 26–30)
    const val LOWSTOCK_DASHBOARD = "lowstock/dashboard"
    const val LOWSTOCK_CRITICAL = "lowstock/critical"
    const val LOWSTOCK_THRESHOLDS = "lowstock/thresholds"
    const val LOWSTOCK_REORDER = "lowstock/reorder"
    const val LOWSTOCK_HISTORY = "lowstock/history"

    // Module 7: SupplierConnect – Supplier Management (Screens 31–35)
    const val SUPPLIER_DIRECTORY = "supplier/directory"
    const val SUPPLIER_PROFILE = "supplier/profile/{id}"
    const val SUPPLIER_ADD = "supplier/add"
    const val SUPPLIER_EDIT = "supplier/edit/{id}"
    const val SUPPLIER_HISTORY = "supplier/history/{id}"

    fun supplierProfile(id: Long) = "supplier/profile/$id"
    fun supplierEdit(id: Long) = "supplier/edit/$id"
    fun supplierHistory(id: Long) = "supplier/history/$id"

    // Module 8: MediPurchase – Purchase Management (Screens 36–40)
    const val PURCHASE_DASHBOARD = "purchase/dashboard"
    const val PURCHASE_NEW = "purchase/new"
    const val PURCHASE_ITEMS = "purchase/items"
    const val PURCHASE_INVOICE = "purchase/invoice/{id}"
    const val PURCHASE_HISTORY = "purchase/history"

    fun purchaseInvoice(id: Long) = "purchase/invoice/$id"

    // Module 9: QuickBill – Billing & Sales (Screens 41–45)
    const val BILLING_CREATE = "billing/create"
    const val BILLING_SEARCH = "billing/search"
    const val BILLING_CART = "billing/cart"
    const val BILLING_PREVIEW = "billing/preview"
    const val BILLING_GENERATED = "billing/generated/{saleId}"

    fun billingGenerated(saleId: Long) = "billing/generated/$saleId"

    // Module 10: ProfitVision – Analytics (Screens 46–50)
    const val ANALYTICS_DASHBOARD = "analytics/dashboard"
    const val ANALYTICS_COMPARISON = "analytics/comparison"
    const val ANALYTICS_MEDICINES = "analytics/medicines"
    const val ANALYTICS_PROFIT = "analytics/profit"
    const val ANALYTICS_EXPORT = "analytics/export"

    // More Hub & Workspace Settings
    const val MORE = "more"
    const val SETTINGS_HUB = "settings/hub"
    const val SETTINGS_PROFILE = "settings/profile"
    const val SETTINGS_TEAM = "settings/team"
    const val SETTINGS_SECURITY = "settings/security"
    const val SETTINGS_PASSWORD = "settings/password"
    const val SETTINGS_HELP = "settings/help"

    val bottomNavRoutes = setOf(
        DASHBOARD_MAIN,
        INVENTORY_OVERVIEW,
        RX_CAMERA,
        BILLING_CREATE,
        MORE
    )
}
