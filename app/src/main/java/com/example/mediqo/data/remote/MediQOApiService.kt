package com.example.mediqo.data.remote

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

data class ApiEnvelope<T>(
    val success: Boolean,
    val message: String? = null,
    val data: T? = null
)

data class LoginRequest(val email: String, val password: String)
data class RegisterRequest(
    val full_name: String,
    val email: String,
    val phone: String,
    val license_number: String,
    val password: String,
    val role: String
)
data class AuthResponseDto(
    val token: String,
    val expires_in_seconds: Long,
    val pharmacist: PharmacistDto
)
data class PharmacistDto(
    val id: Long,
    val full_name: String,
    val email: String,
    val phone: String,
    val license_number: String,
    val role: String,
    val is_active: Boolean
)
data class MedicineDto(
    val id: Long,
    val name: String,
    val generic_name: String,
    val category: String,
    val manufacturer: String,
    val min_stock_threshold: Int,
    val purchase_price: Double,
    val selling_price: Double,
    val gst_percent: Double,
    val supplier_id: Long?
)
data class SupplierDto(
    val id: Long,
    val supplier_code: String,
    val business_name: String,
    val contact_person: String,
    val phone: String,
    val email: String,
    val city: String,
    val state: String,
    val address: String,
    val lead_time_days: Int,
    val payment_terms: String,
    val is_active: Boolean
)
data class DashboardDto(
    val today_sales: Double,
    val weekly_revenue: Double,
    val monthly_revenue: Double,
    val active_medicines: Int,
    val inventory_value: Double,
    val low_stock_count: Int,
    val expired_batches: Int
)

/**
 * Retrofit contract matching the MEDIQO Python Flask REST API (`/api/...`).
 */
interface MediQOApiService {
    @GET("health")
    suspend fun healthCheck(): ApiEnvelope<Map<String, String>>

    @POST("auth/login")
    suspend fun login(@Body body: LoginRequest): ApiEnvelope<AuthResponseDto>

    @POST("auth/register")
    suspend fun register(@Body body: RegisterRequest): ApiEnvelope<AuthResponseDto>

    @POST("auth/forgot-password")
    suspend fun forgotPassword(@Body body: Map<String, String>): ApiEnvelope<Map<String, String>>

    @POST("auth/reset-password")
    suspend fun resetPassword(@Body body: Map<String, String>): ApiEnvelope<Map<String, String>>

    @GET("dashboard/summary")
    suspend fun getDashboard(): ApiEnvelope<DashboardDto>

    @GET("medicines")
    suspend fun getMedicines(): ApiEnvelope<List<MedicineDto>>

    @POST("medicines")
    suspend fun createMedicine(@Body body: Map<String, Any?>): ApiEnvelope<MedicineDto>

    @PUT("medicines/{id}")
    suspend fun updateMedicine(@Path("id") id: Long, @Body body: Map<String, Any?>): ApiEnvelope<MedicineDto>

    @DELETE("medicines/{id}")
    suspend fun deleteMedicine(@Path("id") id: Long): ApiEnvelope<Map<String, Any>>

    @GET("suppliers")
    suspend fun getSuppliers(): ApiEnvelope<List<SupplierDto>>

    @POST("suppliers")
    suspend fun createSupplier(@Body body: Map<String, Any?>): ApiEnvelope<SupplierDto>

    @POST("purchases")
    suspend fun createPurchase(@Body body: Map<String, Any?>): ApiEnvelope<Map<String, Any>>

    @POST("sales")
    suspend fun createSale(@Body body: Map<String, Any?>): ApiEnvelope<Map<String, Any>>

    @GET("analytics/profit")
    suspend fun getProfitAnalytics(): ApiEnvelope<Map<String, Any>>

    @GET("notifications")
    suspend fun getNotifications(): ApiEnvelope<List<Map<String, Any>>>

    @GET("expiry/summary")
    suspend fun getExpirySummary(): ApiEnvelope<Map<String, Any>>

    @GET("lowstock/alerts")
    suspend fun getLowStockAlerts(): ApiEnvelope<List<Map<String, Any>>>

    @POST("prescriptions")
    suspend fun submitPrescription(@Body body: Map<String, Any?>): ApiEnvelope<Map<String, Any>>
}
