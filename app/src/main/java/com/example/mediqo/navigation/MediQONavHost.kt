package com.example.mediqo.navigation

import android.net.Uri
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import com.example.mediqo.presentation.analytics.AnalyticsDashboardScreen
import com.example.mediqo.presentation.analytics.CogsProfitBreakdownScreen
import com.example.mediqo.presentation.analytics.ExportReportsScreen
import com.example.mediqo.presentation.analytics.MedicineSalesAnalysisScreen
import com.example.mediqo.presentation.analytics.SalesComparisonScreen
import com.example.mediqo.presentation.authentication.AuthViewModel
import com.example.mediqo.presentation.authentication.ForgotPasswordScreen
import com.example.mediqo.presentation.authentication.LoginSuccessScreen
import com.example.mediqo.presentation.authentication.PharmacistLoginScreen
import com.example.mediqo.presentation.authentication.RegisterPharmacistScreen
import com.example.mediqo.presentation.authentication.ResetPasswordScreen
import com.example.mediqo.presentation.authentication.WelcomeScreen
import com.example.mediqo.presentation.billing.BillingCartScreen
import com.example.mediqo.presentation.billing.BillingViewModel
import com.example.mediqo.presentation.billing.CreateNewBillScreen
import com.example.mediqo.presentation.billing.GeneratedBillScreen
import com.example.mediqo.presentation.billing.InvoicePreviewScreen
import com.example.mediqo.presentation.billing.MedicineSearchBillScreen
import com.example.mediqo.presentation.components.AppBottomNavigation
import com.example.mediqo.presentation.components.MoreMenuScreen
import com.example.mediqo.presentation.dashboard.InventorySummaryScreen
import com.example.mediqo.presentation.dashboard.MainDashboardScreen
import com.example.mediqo.presentation.dashboard.NotificationsScreen
import com.example.mediqo.presentation.dashboard.RecentTransactionsScreen
import com.example.mediqo.presentation.dashboard.SalesOverviewScreen
import com.example.mediqo.presentation.expiry.BatchDetailsScreen
import com.example.mediqo.presentation.expiry.ExpiredBatchesScreen
import com.example.mediqo.presentation.expiry.ExpiryDashboardScreen
import com.example.mediqo.presentation.expiry.ExpiryReminderSettingsScreen
import com.example.mediqo.presentation.expiry.UpcomingExpiryAlertsScreen
import com.example.mediqo.presentation.inventory.AddNewMedicineScreen
import com.example.mediqo.presentation.inventory.EditMedicineStockScreen
import com.example.mediqo.presentation.inventory.InventoryOverviewScreen
import com.example.mediqo.presentation.inventory.MedicineDetailsScreen
import com.example.mediqo.presentation.inventory.StockMovementHistoryScreen
import com.example.mediqo.presentation.lowstock.AlertHistoryScreen
import com.example.mediqo.presentation.lowstock.CriticalStockAlertsScreen
import com.example.mediqo.presentation.lowstock.LowStockDashboardScreen
import com.example.mediqo.presentation.lowstock.ReorderSuggestionsScreen
import com.example.mediqo.presentation.lowstock.StockThresholdSettingsScreen
import com.example.mediqo.presentation.prescription.ExtractedPrescriptionReviewScreen
import com.example.mediqo.presentation.prescription.OcrProcessingScreen
import com.example.mediqo.presentation.prescription.PharmacistVerificationScreen
import com.example.mediqo.presentation.prescription.PrescriptionCameraScreen
import com.example.mediqo.presentation.prescription.PrescriptionViewModel
import com.example.mediqo.presentation.prescription.UploadPrescriptionScreen
import com.example.mediqo.presentation.purchase.AddPurchaseItemsScreen
import com.example.mediqo.presentation.purchase.NewPurchaseEntryScreen
import com.example.mediqo.presentation.purchase.PurchaseDashboardScreen
import com.example.mediqo.presentation.purchase.PurchaseHistoryScreen
import com.example.mediqo.presentation.purchase.PurchaseInvoiceScreen
import com.example.mediqo.presentation.purchase.PurchaseViewModel
import com.example.mediqo.presentation.settings.ChangePasswordScreen
import com.example.mediqo.presentation.settings.HelpSupportScreen
import com.example.mediqo.presentation.settings.NotificationsSecurityScreen
import com.example.mediqo.presentation.settings.PharmacyProfileScreen
import com.example.mediqo.presentation.settings.SettingsHubScreen
import com.example.mediqo.presentation.settings.TeamPermissionsScreen
import com.example.mediqo.presentation.supplier.AddSupplierScreen
import com.example.mediqo.presentation.supplier.EditSupplierScreen
import com.example.mediqo.presentation.supplier.SupplierDirectoryScreen
import com.example.mediqo.presentation.supplier.SupplierProfileScreen
import com.example.mediqo.presentation.supplier.SupplierPurchaseHistoryScreen
import com.example.mediqo.theme.AppColors

@Composable
fun MediQONavHost() {
    val navController = rememberNavController()
    val authViewModel: AuthViewModel = hiltViewModel()
    val prescriptionViewModel: PrescriptionViewModel = hiltViewModel()
    val purchaseViewModel: PurchaseViewModel = hiltViewModel()
    val billingViewModel: BillingViewModel = hiltViewModel()

    val session by authViewModel.session.collectAsState()
    val isSessionChecked by authViewModel.isSessionChecked.collectAsState()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute in Routes.bottomNavRoutes

    val navigateTo: (String) -> Unit = { route ->
        navController.navigate(route) { launchSingleTop = true }
    }

    val signOutAndReset: () -> Unit = {
        authViewModel.logout()
        navController.navigate(Routes.AUTH_WELCOME) {
            popUpTo(0) { inclusive = true }
            launchSingleTop = true
        }
    }

    // Protected route guard & automatic session restore
    androidx.compose.runtime.LaunchedEffect(isSessionChecked, session, currentRoute) {
        if (!isSessionChecked) return@LaunchedEffect
        val isAuthRoute = currentRoute == null || currentRoute.startsWith("auth/")
        if (session == null && !isAuthRoute) {
            navController.navigate(Routes.AUTH_WELCOME) {
                popUpTo(0) { inclusive = true }
                launchSingleTop = true
            }
        } else if (session != null && currentRoute == Routes.AUTH_WELCOME) {
            navController.navigate(Routes.DASHBOARD_MAIN) {
                popUpTo(Routes.AUTH_WELCOME) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    val startDestination = Routes.AUTH_WELCOME

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = AppColors.Background,
        bottomBar = {
            if (showBottomBar) {
                AppBottomNavigation(
                    currentRoute = currentRoute,
                    onItemSelected = { item ->
                        navController.navigate(item.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            enterTransition = { fadeIn(tween(180)) },
            exitTransition = { fadeOut(tween(140)) },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { ExitTransition.None }
        ) {
            // ================= MODULE 1: MediSecure Authentication (Screens 1–5) =================
            composable(Routes.AUTH_WELCOME) {
                WelcomeScreen(
                    onGoToLogin = { navigateTo(Routes.AUTH_LOGIN) },
                    onGoToRegister = { navigateTo(Routes.AUTH_REGISTER) },
                    onLoginSuccess = {
                        navController.navigate(Routes.AUTH_SUCCESS) {
                            popUpTo(Routes.AUTH_WELCOME) { inclusive = true }
                        }
                    },
                    viewModel = authViewModel
                )
            }
            composable(Routes.AUTH_LOGIN) {
                PharmacistLoginScreen(
                    onBack = { navController.popBackStack() },
                    onForgotPassword = { navigateTo(Routes.AUTH_FORGOT) },
                    onGoToRegister = { navigateTo(Routes.AUTH_REGISTER) },
                    onLoginSuccess = {
                        navController.navigate(Routes.AUTH_SUCCESS) {
                            popUpTo(Routes.AUTH_WELCOME) { inclusive = true }
                        }
                    },
                    viewModel = authViewModel
                )
            }
            composable(Routes.AUTH_REGISTER) {
                RegisterPharmacistScreen(
                    onBack = { navController.popBackStack() },
                    onLoginSuccess = {
                        navController.navigate(Routes.AUTH_SUCCESS) {
                            popUpTo(Routes.AUTH_WELCOME) { inclusive = true }
                        }
                    },
                    viewModel = authViewModel
                )
            }
            composable(Routes.AUTH_FORGOT) {
                ForgotPasswordScreen(
                    onBack = { navController.popBackStack() },
                    onCodeGenerated = { email, code -> navigateTo(Routes.authReset(email, code)) },
                    viewModel = authViewModel
                )
            }
            composable(
                route = Routes.AUTH_RESET,
                arguments = listOf(
                    navArgument("email") { type = NavType.StringType },
                    navArgument("demoCode") { type = NavType.StringType }
                )
            ) { entry ->
                val email = Uri.decode(entry.arguments?.getString("email").orEmpty())
                val code = Uri.decode(entry.arguments?.getString("demoCode").orEmpty())
                ResetPasswordScreen(
                    email = email,
                    demoCode = code,
                    onBack = { navController.popBackStack() },
                    onPasswordResetDone = {
                        navController.navigate(Routes.AUTH_LOGIN) {
                            popUpTo(Routes.AUTH_WELCOME) { inclusive = false }
                        }
                    },
                    viewModel = authViewModel
                )
            }
            composable(Routes.AUTH_SUCCESS) {
                LoginSuccessScreen(
                    onEnterDashboard = {
                        navController.navigate(Routes.DASHBOARD_MAIN) {
                            popUpTo(0) { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                    viewModel = authViewModel
                )
            }

            // ================= MODULE 2: MediDashboard (Screens 6–10) =================
            composable(Routes.DASHBOARD_MAIN) {
                MainDashboardScreen(onNavigate = navigateTo, innerPadding = innerPadding)
            }
            composable(Routes.DASHBOARD_SALES) {
                SalesOverviewScreen(onBack = { navController.popBackStack() }, onNavigate = navigateTo)
            }
            composable(Routes.DASHBOARD_INVENTORY) {
                InventorySummaryScreen(onBack = { navController.popBackStack() }, onNavigate = navigateTo)
            }
            composable(Routes.DASHBOARD_TRANSACTIONS) {
                RecentTransactionsScreen(onBack = { navController.popBackStack() }, onNavigate = navigateTo)
            }
            composable(Routes.DASHBOARD_NOTIFICATIONS) {
                NotificationsScreen(onBack = { navController.popBackStack() }, onNavigate = navigateTo)
            }

            // ================= MODULE 3: MediScan AI OCR (Screens 11–15) =================
            composable(Routes.RX_CAMERA) {
                PrescriptionCameraScreen(
                    onNavigate = navigateTo,
                    innerPadding = innerPadding,
                    viewModel = prescriptionViewModel
                )
            }
            composable(Routes.RX_UPLOAD) {
                UploadPrescriptionScreen(
                    onBack = { navController.popBackStack() },
                    onStartProcessing = { navigateTo(Routes.RX_PROCESSING) },
                    viewModel = prescriptionViewModel
                )
            }
            composable(Routes.RX_PROCESSING) {
                OcrProcessingScreen(
                    onBack = { navController.popBackStack() },
                    onReviewReady = { id ->
                        navController.navigate(Routes.rxReview(id)) {
                            popUpTo(Routes.RX_PROCESSING) { inclusive = true }
                        }
                    },
                    viewModel = prescriptionViewModel
                )
            }
            composable(
                route = Routes.RX_REVIEW,
                arguments = listOf(navArgument("id") { type = NavType.LongType }),
                deepLinks = listOf(navDeepLink { uriPattern = "mediqo://app/prescription/{id}" })
            ) { entry ->
                ExtractedPrescriptionReviewScreen(
                    prescriptionId = entry.arguments?.getLong("id") ?: 0L,
                    onBack = { navController.popBackStack() },
                    onProceedToVerify = { id -> navigateTo(Routes.rxVerify(id)) },
                    viewModel = prescriptionViewModel
                )
            }
            composable(
                route = Routes.RX_VERIFY,
                arguments = listOf(navArgument("id") { type = NavType.LongType })
            ) { entry ->
                PharmacistVerificationScreen(
                    prescriptionId = entry.arguments?.getLong("id") ?: 0L,
                    onBack = { navController.popBackStack() },
                    onCompleted = {
                        navController.navigate(Routes.RX_CAMERA) {
                            popUpTo(Routes.RX_CAMERA) { inclusive = true }
                        }
                    },
                    viewModel = prescriptionViewModel
                )
            }

            // ================= MODULE 4: StockSync Inventory (Screens 16–20) =================
            composable(Routes.INVENTORY_OVERVIEW) {
                InventoryOverviewScreen(onNavigate = navigateTo, innerPadding = innerPadding)
            }
            composable(
                route = Routes.INVENTORY_DETAIL,
                arguments = listOf(navArgument("id") { type = NavType.LongType }),
                deepLinks = listOf(navDeepLink { uriPattern = "mediqo://app/inventory/{id}" })
            ) { entry ->
                MedicineDetailsScreen(
                    medicineId = entry.arguments?.getLong("id") ?: 0L,
                    onBack = { navController.popBackStack() },
                    onEdit = { id -> navigateTo(Routes.inventoryEdit(id)) },
                    onOpenBatch = { bId -> navigateTo(Routes.expiryBatch(bId)) }
                )
            }
            composable(Routes.INVENTORY_ADD) {
                AddNewMedicineScreen(
                    onBack = { navController.popBackStack() },
                    onSaved = { navController.popBackStack() }
                )
            }
            composable(
                route = Routes.INVENTORY_EDIT,
                arguments = listOf(navArgument("id") { type = NavType.LongType })
            ) { entry ->
                EditMedicineStockScreen(
                    medicineId = entry.arguments?.getLong("id") ?: 0L,
                    onBack = { navController.popBackStack() },
                    onSaved = { navController.popBackStack() }
                )
            }
            composable(Routes.INVENTORY_MOVEMENTS) {
                StockMovementHistoryScreen(onBack = { navController.popBackStack() })
            }

            // ================= MODULE 5: ExpiryShield (Screens 21–25) =================
            composable(
                route = Routes.EXPIRY_DASHBOARD,
                deepLinks = listOf(navDeepLink { uriPattern = "mediqo://app/expiry" })
            ) {
                ExpiryDashboardScreen(onBack = { navController.popBackStack() }, onNavigate = navigateTo)
            }
            composable(Routes.EXPIRY_EXPIRED) {
                ExpiredBatchesScreen(
                    onBack = { navController.popBackStack() },
                    onOpenBatch = { bId -> navigateTo(Routes.expiryBatch(bId)) }
                )
            }
            composable(Routes.EXPIRY_UPCOMING) {
                UpcomingExpiryAlertsScreen(
                    onBack = { navController.popBackStack() },
                    onOpenBatch = { bId -> navigateTo(Routes.expiryBatch(bId)) }
                )
            }
            composable(
                route = Routes.EXPIRY_BATCH,
                arguments = listOf(navArgument("batchId") { type = NavType.LongType })
            ) { entry ->
                BatchDetailsScreen(
                    batchId = entry.arguments?.getLong("batchId") ?: 0L,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(Routes.EXPIRY_SETTINGS) {
                ExpiryReminderSettingsScreen(onBack = { navController.popBackStack() })
            }

            // ================= MODULE 6: StockPulse Low-Stock (Screens 26–30) =================
            composable(
                route = Routes.LOWSTOCK_DASHBOARD,
                deepLinks = listOf(navDeepLink { uriPattern = "mediqo://app/lowstock" })
            ) {
                LowStockDashboardScreen(onBack = { navController.popBackStack() }, onNavigate = navigateTo)
            }
            composable(Routes.LOWSTOCK_CRITICAL) {
                CriticalStockAlertsScreen(
                    onBack = { navController.popBackStack() },
                    onCreatePurchase = { navigateTo(Routes.PURCHASE_NEW) }
                )
            }
            composable(Routes.LOWSTOCK_THRESHOLDS) {
                StockThresholdSettingsScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.LOWSTOCK_REORDER) {
                ReorderSuggestionsScreen(
                    onBack = { navController.popBackStack() },
                    onConfirmGoToPurchase = { navigateTo(Routes.PURCHASE_NEW) }
                )
            }
            composable(Routes.LOWSTOCK_HISTORY) {
                AlertHistoryScreen(onBack = { navController.popBackStack() })
            }

            // ================= MODULE 7: SupplierConnect (Screens 31–35) =================
            composable(Routes.SUPPLIER_DIRECTORY) {
                SupplierDirectoryScreen(onBack = { navController.popBackStack() }, onNavigate = navigateTo)
            }
            composable(
                route = Routes.SUPPLIER_PROFILE,
                arguments = listOf(navArgument("id") { type = NavType.LongType })
            ) { entry ->
                SupplierProfileScreen(
                    supplierId = entry.arguments?.getLong("id") ?: 0L,
                    onBack = { navController.popBackStack() },
                    onEdit = { id -> navigateTo(Routes.supplierEdit(id)) },
                    onViewHistory = { id -> navigateTo(Routes.supplierHistory(id)) }
                )
            }
            composable(Routes.SUPPLIER_ADD) {
                AddSupplierScreen(onBack = { navController.popBackStack() }, onSaved = { navController.popBackStack() })
            }
            composable(
                route = Routes.SUPPLIER_EDIT,
                arguments = listOf(navArgument("id") { type = NavType.LongType })
            ) { entry ->
                EditSupplierScreen(
                    supplierId = entry.arguments?.getLong("id") ?: 0L,
                    onBack = { navController.popBackStack() },
                    onSaved = { navController.popBackStack() }
                )
            }
            composable(
                route = Routes.SUPPLIER_HISTORY,
                arguments = listOf(navArgument("id") { type = NavType.LongType })
            ) { entry ->
                SupplierPurchaseHistoryScreen(
                    supplierId = entry.arguments?.getLong("id") ?: 0L,
                    onBack = { navController.popBackStack() },
                    onOpenInvoice = { id -> navigateTo(Routes.purchaseInvoice(id)) }
                )
            }

            // ================= MODULE 8: MediPurchase (Screens 36–40) =================
            composable(Routes.PURCHASE_DASHBOARD) {
                PurchaseDashboardScreen(onBack = { navController.popBackStack() }, onNavigate = navigateTo, viewModel = purchaseViewModel)
            }
            composable(Routes.PURCHASE_NEW) {
                NewPurchaseEntryScreen(
                    onBack = { navController.popBackStack() },
                    onAddItems = { navigateTo(Routes.PURCHASE_ITEMS) },
                    onCreatedInvoice = { id ->
                        navController.navigate(Routes.purchaseInvoice(id)) {
                            popUpTo(Routes.PURCHASE_NEW) { inclusive = true }
                        }
                    },
                    viewModel = purchaseViewModel
                )
            }
            composable(Routes.PURCHASE_ITEMS) {
                AddPurchaseItemsScreen(onBack = { navController.popBackStack() }, viewModel = purchaseViewModel)
            }
            composable(
                route = Routes.PURCHASE_INVOICE,
                arguments = listOf(navArgument("id") { type = NavType.LongType })
            ) { entry ->
                PurchaseInvoiceScreen(
                    purchaseId = entry.arguments?.getLong("id") ?: 0L,
                    onBack = { navController.popBackStack() },
                    viewModel = purchaseViewModel
                )
            }
            composable(Routes.PURCHASE_HISTORY) {
                PurchaseHistoryScreen(
                    onBack = { navController.popBackStack() },
                    onOpenInvoice = { id -> navigateTo(Routes.purchaseInvoice(id)) },
                    viewModel = purchaseViewModel
                )
            }

            // ================= MODULE 9: QuickBill Billing & Sales (Screens 41–45) =================
            composable(Routes.BILLING_CREATE) {
                CreateNewBillScreen(onNavigate = navigateTo, innerPadding = innerPadding, viewModel = billingViewModel)
            }
            composable(Routes.BILLING_SEARCH) {
                MedicineSearchBillScreen(
                    onBack = { navController.popBackStack() },
                    onOpenCart = { navigateTo(Routes.BILLING_CART) },
                    viewModel = billingViewModel
                )
            }
            composable(Routes.BILLING_CART) {
                BillingCartScreen(
                    onBack = { navController.popBackStack() },
                    onAddMore = { navigateTo(Routes.BILLING_SEARCH) },
                    onPreview = { navigateTo(Routes.BILLING_PREVIEW) },
                    viewModel = billingViewModel
                )
            }
            composable(Routes.BILLING_PREVIEW) {
                InvoicePreviewScreen(
                    onBack = { navController.popBackStack() },
                    onSaleGenerated = { saleId ->
                        navController.navigate(Routes.billingGenerated(saleId)) {
                            popUpTo(Routes.BILLING_CREATE) { inclusive = false }
                        }
                    },
                    viewModel = billingViewModel
                )
            }
            composable(
                route = Routes.BILLING_GENERATED,
                arguments = listOf(navArgument("saleId") { type = NavType.LongType }),
                deepLinks = listOf(navDeepLink { uriPattern = "mediqo://app/invoice/{saleId}" })
            ) { entry ->
                GeneratedBillScreen(
                    saleId = entry.arguments?.getLong("saleId") ?: 0L,
                    onDone = {
                        navController.navigate(Routes.BILLING_CREATE) {
                            popUpTo(Routes.BILLING_CREATE) { inclusive = true }
                        }
                    },
                    viewModel = billingViewModel
                )
            }

            // ================= MODULE 10: ProfitVision Analytics (Screens 46–50) =================
            composable(Routes.ANALYTICS_DASHBOARD) {
                AnalyticsDashboardScreen(onBack = { navController.popBackStack() }, onNavigate = navigateTo)
            }
            composable(Routes.ANALYTICS_COMPARISON) {
                SalesComparisonScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.ANALYTICS_MEDICINES) {
                MedicineSalesAnalysisScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.ANALYTICS_PROFIT) {
                CogsProfitBreakdownScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.ANALYTICS_EXPORT) {
                ExportReportsScreen(onBack = { navController.popBackStack() })
            }

            // ================= More Hub & Workspace Settings =================
            composable(Routes.MORE) {
                MoreMenuScreen(
                    onNavigate = navigateTo,
                    onSignOut = signOutAndReset,
                    innerPadding = innerPadding
                )
            }
            composable(Routes.SETTINGS_HUB) {
                SettingsHubScreen(
                    onBack = { navController.popBackStack() },
                    onNavigate = navigateTo,
                    onSignOut = signOutAndReset
                )
            }
            composable(Routes.SETTINGS_PROFILE) {
                PharmacyProfileScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.SETTINGS_TEAM) {
                TeamPermissionsScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.SETTINGS_SECURITY) {
                NotificationsSecurityScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.SETTINGS_PASSWORD) {
                ChangePasswordScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.SETTINGS_HELP) {
                HelpSupportScreen(onBack = { navController.popBackStack() })
            }
        }
    }
}
