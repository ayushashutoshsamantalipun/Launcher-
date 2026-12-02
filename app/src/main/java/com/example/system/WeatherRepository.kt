package com.example.system

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.example.data.model.CitySearchResult
import com.example.data.model.WeatherState
import com.google.android.gms.location.LocationServices
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import kotlin.coroutines.resume

@JsonClass(generateAdapter = true)
data class OpenMeteoResponse(
    val current: OpenMeteoCurrent? = null,
    val daily: OpenMeteoDaily? = null
)

@JsonClass(generateAdapter = true)
data class OpenMeteoCurrent(
    @Json(name = "temperature_2m") val temperature2m: Double? = null,
    @Json(name = "weather_code") val weatherCode: Int? = null,
    @Json(name = "wind_speed_10m") val windSpeed10m: Double? = null
)

@JsonClass(generateAdapter = true)
data class OpenMeteoDaily(
    val sunrise: List<String>? = null,
    val sunset: List<String>? = null
)

@JsonClass(generateAdapter = true)
data class GeocodingResponse(
    val results: List<GeocodingItem>? = null
)

@JsonClass(generateAdapter = true)
data class GeocodingItem(
    val name: String,
    val country: String? = null,
    val latitude: Double,
    val longitude: Double
)

interface OpenMeteoForecastApi {
    @GET("v1/forecast")
    suspend fun getForecast(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String = "temperature_2m,weather_code,wind_speed_10m",
        @Query("daily") daily: String = "sunrise,sunset",
        @Query("timezone") timezone: String = "auto",
        @Query("forecast_days") days: Int = 1
    ): OpenMeteoResponse
}

interface OpenMeteoGeocodingApi {
    @GET("v1/search")
    suspend fun searchCity(
        @Query("name") name: String,
        @Query("count") count: Int = 6,
        @Query("language") language: String = "en",
        @Query("format") format: String = "json"
    ): GeocodingResponse
}

class WeatherRepository(private val context: Context) {
    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()

    private val forecastApi: OpenMeteoForecastApi = Retrofit.Builder()
        .baseUrl("https://api.open-meteo.com/")
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(OpenMeteoForecastApi::class.java)

    private val geocodingApi: OpenMeteoGeocodingApi = Retrofit.Builder()
        .baseUrl("https://geocoding-api.open-meteo.com/")
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(OpenMeteoGeocodingApi::class.java)

    suspend fun fetchWeather(cityName: String, latitude: Double, longitude: Double): WeatherState =
        withContext(Dispatchers.IO) {
            runCatching {
                val res = forecastApi.getForecast(latitude, longitude)
                val temp = res.current?.temperature2m
                val code = res.current?.weatherCode ?: 0
                val wind = res.current?.windSpeed10m
                val sunriseHour = parseIsoHour(res.daily?.sunrise?.firstOrNull()) ?: 6.5f
                val sunsetHour = parseIsoHour(res.daily?.sunset?.firstOrNull()) ?: 18.75f
                WeatherState(
                    cityName = cityName,
                    temperatureC = temp,
                    weatherCode = code,
                    conditionLabel = wmoCodeLabel(code),
                    windKmh = wind,
                    sunriseHour = sunriseHour,
                    sunsetHour = sunsetHour,
                    isLoading = false,
                    errorMessage = null,
                    lastUpdatedMillis = System.currentTimeMillis()
                )
            }.getOrElse { err ->
                WeatherState(
                    cityName = cityName,
                    conditionLabel = "Offline",
                    isLoading = false,
                    errorMessage = "Weather unavailable offline (${err.javaClass.simpleName})"
                )
            }
        }

    suspend fun searchCities(query: String): List<CitySearchResult> = withContext(Dispatchers.IO) {
        if (query.trim().length < 2) return@withContext emptyList()
        runCatching {
            geocodingApi.searchCity(query.trim()).results.orEmpty().map {
                CitySearchResult(
                    name = it.name,
                    country = it.country.orEmpty(),
                    latitude = it.latitude,
                    longitude = it.longitude
                )
            }
        }.getOrDefault(emptyList())
    }

    fun hasLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    @SuppressLint("MissingPermission")
    suspend fun getLastKnownCoarseLocation(): Pair<Double, Double>? {
        if (!hasLocationPermission()) return null
        val client = LocationServices.getFusedLocationProviderClient(context)
        return suspendCancellableCoroutine { cont ->
            client.lastLocation
                .addOnSuccessListener { loc ->
                    if (cont.isActive) {
                        cont.resume(if (loc != null) loc.latitude to loc.longitude else null)
                    }
                }
                .addOnFailureListener {
                    if (cont.isActive) cont.resume(null)
                }
        }
    }

    private fun parseIsoHour(iso: String?): Float? {
        if (iso.isNullOrBlank()) return null
        val timePart = iso.substringAfter('T', "")
        val parts = timePart.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: return null
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
        return h + (m / 60f)
    }

    companion object {
        fun wmoCodeLabel(code: Int): String = when (code) {
            0 -> "Clear Sky"
            1, 2 -> "Partly Cloudy"
            3 -> "Overcast"
            45, 48 -> "Foggy"
            51, 53, 55, 56, 57 -> "Drizzle"
            61, 63, 65, 66, 67 -> "Rain"
            71, 73, 75, 77 -> "Snow"
            80, 81, 82 -> "Showers"
            95, 96, 99 -> "Thunderstorm"
            else -> "Fair"
        }

        fun wmoEmoji(code: Int): String = when (code) {
            0 -> "☀️"
            1, 2 -> "⛅"
            3 -> "☁️"
            45, 48 -> "🌫️"
            51, 53, 55, 56, 57, 61, 63, 65, 80, 81, 82 -> "🌧️"
            71, 73, 75, 77 -> "❄️"
            95, 96, 99 -> "⛈️"
            else -> "🌤️"
        }
    }
}
