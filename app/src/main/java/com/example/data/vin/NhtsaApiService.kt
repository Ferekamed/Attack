package com.example.data.vin

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class NhtsaDecodeResponse(
    @Json(name = "Count") val count: Int = 0,
    @Json(name = "Message") val message: String = "",
    @Json(name = "Results") val results: List<NhtsaVehicleResult> = emptyList()
)

@JsonClass(generateAdapter = true)
data class NhtsaVehicleResult(
    @Json(name = "Make") val make: String? = null,
    @Json(name = "Model") val model: String? = null,
    @Json(name = "ModelYear") val modelYear: String? = null,
    @Json(name = "BodyClass") val bodyClass: String? = null,
    @Json(name = "DisplacementL") val displacementL: String? = null,
    @Json(name = "EngineCylinders") val engineCylinders: String? = null,
    @Json(name = "EngineHP") val engineHp: String? = null,
    @Json(name = "EngineModel") val engineModel: String? = null,
    @Json(name = "FuelTypePrimary") val fuelTypePrimary: String? = null,
    @Json(name = "TransmissionStyle") val transmissionStyle: String? = null,
    @Json(name = "TransmissionSpeeds") val transmissionSpeeds: String? = null,
    @Json(name = "PlantCountry") val plantCountry: String? = null,
    @Json(name = "PlantCity") val plantCity: String? = null,
    @Json(name = "Manufacturer") val manufacturer: String? = null,
    @Json(name = "ErrorCode") val errorCode: String? = null,
    @Json(name = "ErrorText") val errorText: String? = null
)

interface NhtsaApiService {
    @GET("vehicles/DecodeVinValues/{vin}?format=json")
    suspend fun decodeVin(@Path("vin") vin: String): NhtsaDecodeResponse

    companion object {
        private const val BASE_URL = "https://vpic.nhtsa.dot.gov/api/"

        fun create(): NhtsaApiService {
            val logging = okhttp3.logging.HttpLoggingInterceptor().apply {
                level = okhttp3.logging.HttpLoggingInterceptor.Level.BASIC
            }
            val client = OkHttpClient.Builder()
                .addInterceptor(logging)
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(12, TimeUnit.SECONDS)
                .build()

            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create())
                .build()
                .create(NhtsaApiService::class.java)
        }
    }
}
