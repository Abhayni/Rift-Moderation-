package com.example.data

import android.annotation.SuppressLint
import android.content.Context
import android.location.LocationManager
import com.example.core.model.WeatherLocationConfig
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class OpenMeteoResponse(
    val current: CurrentWeatherDto? = null,
    val hourly: HourlyWeatherDto? = null,
    val daily: DailyWeatherDto? = null
)

@JsonClass(generateAdapter = true)
data class CurrentWeatherDto(
    @Json(name = "temperature_2m") val temperature2m: Double = 0.0,
    @Json(name = "weather_code") val weatherCode: Int = 0
)

@JsonClass(generateAdapter = true)
data class HourlyWeatherDto(
    val time: List<String> = emptyList(),
    @Json(name = "temperature_2m") val temperature2m: List<Double> = emptyList(),
    @Json(name = "weather_code") val weatherCode: List<Int> = emptyList(),
    @Json(name = "precipitation_probability") val precipProb: List<Int> = emptyList()
)

@JsonClass(generateAdapter = true)
data class DailyWeatherDto(
    val time: List<String> = emptyList(),
    @Json(name = "temperature_2m_max") val tempMax: List<Double> = emptyList(),
    @Json(name = "temperature_2m_min") val tempMin: List<Double> = emptyList(),
    @Json(name = "weather_code") val weatherCode: List<Int> = emptyList(),
    val sunrise: List<String> = emptyList(),
    val sunset: List<String> = emptyList()
)

@JsonClass(generateAdapter = true)
data class AirQualityResponse(
    val current: AirQualityCurrentDto? = null
)

@JsonClass(generateAdapter = true)
data class AirQualityCurrentDto(
    @Json(name = "us_aqi") val usAqi: Int? = null,
    @Json(name = "pm2_5") val pm25: Double? = null,
    val pm10: Double? = null
)

interface OpenMeteoService {
    @GET("v1/forecast")
    suspend fun getForecast(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String = "temperature_2m,weather_code",
        @Query("hourly") hourly: String = "temperature_2m,weather_code,precipitation_probability",
        @Query("daily") daily: String = "temperature_2m_max,temperature_2m_min,weather_code,sunrise,sunset",
        @Query("forecast_days") forecastDays: Int = 5,
        @Query("timezone") timezone: String = "auto"
    ): OpenMeteoResponse
}

interface OpenMeteoAirQualityService {
    @GET("v1/air-quality")
    suspend fun getAirQuality(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String = "us_aqi,pm2_5,pm10"
    ): AirQualityResponse
}

data class HourlySlot(val timeLabel: String, val tempC: Int, val code: Int, val rainChancePct: Int = 0)
data class DailySlot(val dayLabel: String, val maxC: Int, val minC: Int, val code: Int)

sealed interface WeatherDataState {
    data object Unconfigured : WeatherDataState
    data object Loading : WeatherDataState
    data class Error(val message: String) : WeatherDataState
    data class Live(
        val cityName: String,
        val latitude: Double,
        val longitude: Double,
        val tempC: Int,
        val highC: Int,
        val lowC: Int,
        val condition: String,
        val weatherCode: Int,
        val sunrise: String,
        val sunset: String,
        val hourly: List<HourlySlot>,
        val daily: List<DailySlot>,
        val usAqi: Int? = null,
        val pm25: Double? = null,
        val pm10: Double? = null
    ) : WeatherDataState
}

data class CityCoordinatePreset(val name: String, val lat: Double, val lon: Double)

data class MoonPhaseInfo(
    val phaseName: String,
    val illuminationPercent: Int,
    val cycleFraction: Float // 0f..1f (0=New, 0.5=Full)
)

class WeatherRepository(private val context: Context) {

    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val service: OpenMeteoService = Retrofit.Builder()
        .baseUrl("https://api.open-meteo.com/")
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(OpenMeteoService::class.java)

    private val airService: OpenMeteoAirQualityService = Retrofit.Builder()
        .baseUrl("https://air-quality-api.open-meteo.com/")
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(OpenMeteoAirQualityService::class.java)

    val cityPresets = listOf(
        CityCoordinatePreset("San Francisco", 37.7749, -122.4194),
        CityCoordinatePreset("New York", 40.7128, -74.0060),
        CityCoordinatePreset("London", 51.5072, -0.1276),
        CityCoordinatePreset("Tokyo", 35.6762, 139.6503),
        CityCoordinatePreset("Bengaluru", 12.9716, 77.5946),
        CityCoordinatePreset("Zurich", 47.3769, 8.5417)
    )

    @SuppressLint("MissingPermission")
    fun readCoarseDeviceLocation(): Pair<Double, Double>? {
        return runCatching {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            val loc = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                ?: lm.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER)
                ?: lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
            loc?.let { it.latitude to it.longitude }
        }.getOrNull()
    }

    suspend fun fetchWeather(config: WeatherLocationConfig): WeatherDataState {
        if (!config.configured) return WeatherDataState.Unconfigured
        return withContext(Dispatchers.IO) {
            runCatching {
                val res = service.getForecast(config.latitude, config.longitude)
                val aq = runCatching { airService.getAirQuality(config.latitude, config.longitude) }.getOrNull()

                val currentTemp = res.current?.temperature2m?.toInt() ?: 0
                val code = res.current?.weatherCode ?: 0
                val high = res.daily?.tempMax?.firstOrNull()?.toInt() ?: currentTemp
                val low = res.daily?.tempMin?.firstOrNull()?.toInt() ?: currentTemp
                val sunrise = res.daily?.sunrise?.firstOrNull()?.substringAfter("T") ?: "--:--"
                val sunset = res.daily?.sunset?.firstOrNull()?.substringAfter("T") ?: "--:--"

                val hourlyList = res.hourly?.let { h ->
                    h.time.take(6).mapIndexed { index, t ->
                        HourlySlot(
                            timeLabel = t.substringAfter("T").take(5),
                            tempC = h.temperature2m.getOrNull(index)?.toInt() ?: currentTemp,
                            code = h.weatherCode.getOrNull(index) ?: code,
                            rainChancePct = h.precipProb.getOrNull(index)?.coerceIn(0, 100) ?: 0
                        )
                    }
                }.orEmpty()

                val dailyList = res.daily?.let { d ->
                    d.time.take(5).mapIndexed { index, date ->
                        DailySlot(
                            dayLabel = date.takeLast(5),
                            maxC = d.tempMax.getOrNull(index)?.toInt() ?: high,
                            minC = d.tempMin.getOrNull(index)?.toInt() ?: low,
                            code = d.weatherCode.getOrNull(index) ?: code
                        )
                    }
                }.orEmpty()

                WeatherDataState.Live(
                    cityName = config.cityName.ifBlank { "Current Location" },
                    latitude = config.latitude,
                    longitude = config.longitude,
                    tempC = currentTemp,
                    highC = high,
                    lowC = low,
                    condition = weatherCodeToLabel(code),
                    weatherCode = code,
                    sunrise = sunrise,
                    sunset = sunset,
                    hourly = hourlyList,
                    daily = dailyList,
                    usAqi = aq?.current?.usAqi,
                    pm25 = aq?.current?.pm25,
                    pm10 = aq?.current?.pm10
                )
            }.getOrElse { err ->
                WeatherDataState.Error(err.localizedMessage ?: "Unable to fetch live weather")
            }
        }
    }

    fun weatherCodeToLabel(code: Int): String = when (code) {
        0 -> "Clear Sky"
        1, 2 -> "Partly Cloudy"
        3 -> "Overcast"
        45, 48 -> "Foggy"
        51, 53, 55, 61, 63, 65 -> "Rain"
        71, 73, 75 -> "Snow"
        80, 81, 82 -> "Showers"
        95, 96, 99 -> "Thunderstorm"
        else -> "Cloudy"
    }

    companion object {
        // Real astronomical synodic lunar phase calculation from UTC timestamp (no mocked values)
        fun computeMoonPhase(nowMillis: Long = System.currentTimeMillis()): MoonPhaseInfo {
            val epochNewMoonMs = 947182440000L // 2000-01-06 18:14 UTC
            val synodicCycleMs = 29.530588853 * 86_400_000.0
            val diff = (nowMillis - epochNewMoonMs).toDouble()
            val fraction = (((diff % synodicCycleMs) + synodicCycleMs) % synodicCycleMs) / synodicCycleMs
            val illum = ((1.0 - kotlin.math.cos(2.0 * kotlin.math.PI * fraction)) / 2.0 * 100.0).toInt().coerceIn(0, 100)
            val name = when {
                fraction < 0.0625 || fraction >= 0.9375 -> "New Moon"
                fraction < 0.1875 -> "Waxing Crescent"
                fraction < 0.3125 -> "First Quarter"
                fraction < 0.4375 -> "Waxing Gibbous"
                fraction < 0.5625 -> "Full Moon"
                fraction < 0.6875 -> "Waning Gibbous"
                fraction < 0.8125 -> "Last Quarter"
                else -> "Waning Crescent"
            }
            return MoonPhaseInfo(name, illum, fraction.toFloat())
        }
    }
}
