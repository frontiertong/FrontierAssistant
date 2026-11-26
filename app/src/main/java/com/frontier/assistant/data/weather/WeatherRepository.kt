package com.frontier.assistant.data.weather

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.roundToInt

enum class WeatherConditionType {
    CLEAR,
    PARTLY_CLOUDY,
    CLOUDY,
    FOG,
    RAIN,
    SNOW,
    THUNDERSTORM,
}

data class CityOption(
    val name: String,
    val latitude: Double,
    val longitude: Double,
)

data class WeatherSnapshot(
    val cityName: String,
    val currentTemp: Int,
    val apparentTemp: Int,
    val minTemp: Int,
    val maxTemp: Int,
    val humidity: Int,
    val rainProbability: Int,
    val conditionLabel: String,
    val conditionType: WeatherConditionType,
    val advice: String,
    val sourceLabel: String,
    val updatedAtMillis: Long = System.currentTimeMillis(),
)

/**
 * 天气数据提供者抽象：
 * 说明：小米澎湃 OS / MIUI 内置天气应用（com.miui.weather2）的 ContentProvider
 * 在现代 Android 上已受系统签名权限保护，普通第三方应用无法直接读取。
 * 因此默认采用免 Key 的 Open-Meteo 实时气象源，并保留此接口以便后续无缝切换和风天气等国内源。
 */
interface WeatherProvider {
    suspend fun fetchWeather(cityName: String, latitude: Double, longitude: Double): WeatherSnapshot
}

class OpenMeteoWeatherProvider : WeatherProvider {

    override suspend fun fetchWeather(
        cityName: String,
        latitude: Double,
        longitude: Double,
    ): WeatherSnapshot = withContext(Dispatchers.IO) {
        val urlStr = buildString {
            append("https://api.open-meteo.com/v1/forecast")
            append("?latitude=").append(latitude)
            append("&longitude=").append(longitude)
            append("&current=temperature_2m,relative_humidity_2m,apparent_temperature,weather_code")
            append("&daily=temperature_2m_max,temperature_2m_min,precipitation_probability_max")
            append("&timezone=auto&forecast_days=1")
        }

        val connection = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8000
            readTimeout = 8000
        }

        val body = try {
            if (connection.responseCode !in 200..299) {
                throw IllegalStateException("天气服务响应异常 (${connection.responseCode})")
            }
            connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }

        val root = JSONObject(body)
        val current = root.getJSONObject("current")
        val daily = root.getJSONObject("daily")

        val temp = current.getDouble("temperature_2m").roundToInt()
        val apparent = current.getDouble("apparent_temperature").roundToInt()
        val humidity = current.getInt("relative_humidity_2m")
        val code = current.getInt("weather_code")

        val maxTemp = daily.getJSONArray("temperature_2m_max").getDouble(0).roundToInt()
        val minTemp = daily.getJSONArray("temperature_2m_min").getDouble(0).roundToInt()
        val rainProb = daily.getJSONArray("precipitation_probability_max").optInt(0, 0)

        val (label, type) = mapWmoCode(code)
        val advice = buildAdvice(type, temp, minTemp, maxTemp, rainProb)

        WeatherSnapshot(
            cityName = cityName,
            currentTemp = temp,
            apparentTemp = apparent,
            minTemp = minTemp,
            maxTemp = maxTemp,
            humidity = humidity,
            rainProbability = rainProb,
            conditionLabel = label,
            conditionType = type,
            advice = advice,
            sourceLabel = "Open-Meteo 实时气象",
        )
    }

    private fun mapWmoCode(code: Int): Pair<String, WeatherConditionType> = when (code) {
        0 -> "晴" to WeatherConditionType.CLEAR
        1, 2 -> "多云" to WeatherConditionType.PARTLY_CLOUDY
        3 -> "阴" to WeatherConditionType.CLOUDY
        45, 48 -> "雾" to WeatherConditionType.FOG
        51, 53, 55, 56, 57 -> "毛毛雨" to WeatherConditionType.RAIN
        61, 63, 65, 66, 67, 80, 81, 82 -> "降雨" to WeatherConditionType.RAIN
        71, 73, 75, 77, 85, 86 -> "降雪" to WeatherConditionType.SNOW
        95, 96, 99 -> "雷阵雨" to WeatherConditionType.THUNDERSTORM
        else -> "多云" to WeatherConditionType.PARTLY_CLOUDY
    }

    private fun buildAdvice(
        type: WeatherConditionType,
        current: Int,
        min: Int,
        max: Int,
        rainProb: Int,
    ): String {
        return when {
            type == WeatherConditionType.THUNDERSTORM -> "今日有雷阵雨，外出注意防雷并携带雨具"
            type == WeatherConditionType.RAIN || rainProb >= 55 -> "降水概率 $rainProb%，出门记得带伞"
            type == WeatherConditionType.SNOW -> "今日有降雪，注意保暖与路面防滑"
            max >= 33 -> "气温偏高，注意防晒补水，减少正午户外活动"
            min <= 5 -> "早晚较冷，外出建议增添厚外套保暖"
            (max - min) >= 12 -> "昼夜温差较大（${max - min}°C），建议洋葱式穿搭"
            current in 18..26 -> "体感舒适，适合外出与安排户外活动"
            else -> "天气平稳，祝你今天一切顺利"
        }
    }
}

class WeatherRepository(
    private val context: Context,
    private val provider: WeatherProvider = OpenMeteoWeatherProvider(),
) {
    private val prefs = context.getSharedPreferences("weather_prefs", Context.MODE_PRIVATE)

    val presetCities: List<CityOption> = listOf(
        CityOption("北京", 39.9042, 116.4074),
        CityOption("上海", 31.2304, 121.4737),
        CityOption("深圳", 22.5431, 114.0579),
        CityOption("广州", 23.1291, 113.2644),
        CityOption("杭州", 30.2741, 120.1551),
        CityOption("成都", 30.5728, 104.0668),
        CityOption("武汉", 30.5928, 114.3055),
        CityOption("南京", 32.0603, 118.7969),
        CityOption("西安", 34.3416, 108.9398),
        CityOption("重庆", 29.5630, 106.5516),
    )

    fun getSelectedCity(): CityOption {
        val name = prefs.getString("city_name", "北京") ?: "北京"
        val lat = prefs.getFloat("city_lat", 39.9042f).toDouble()
        val lon = prefs.getFloat("city_lon", 116.4074f).toDouble()
        return CityOption(name, lat, lon)
    }

    fun saveSelectedCity(city: CityOption) {
        prefs.edit()
            .putString("city_name", city.name)
            .putFloat("city_lat", city.latitude.toFloat())
            .putFloat("city_lon", city.longitude.toFloat())
            .putBoolean("use_auto_location", false)
            .apply()
    }

    fun isAutoLocationEnabled(): Boolean = prefs.getBoolean("use_auto_location", false)

    fun setAutoLocationEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("use_auto_location", enabled).apply()
    }

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    suspend fun loadWeather(): Result<WeatherSnapshot> {
        val autoLocation = isAutoLocationEnabled() && hasLocationPermission()
        val target = if (autoLocation) {
            getLastKnownCoordinates()?.let { (lat, lon) ->
                CityOption("当前位置", lat, lon)
            } ?: getSelectedCity()
        } else {
            getSelectedCity()
        }

        return runCatching {
            provider.fetchWeather(target.name, target.latitude, target.longitude)
        }
    }

    @SuppressLint("MissingPermission")
    private fun getLastKnownCoordinates(): Pair<Double, Double>? {
        if (!hasLocationPermission()) return null
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val providers = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)
        for (p in providers) {
            val loc = runCatching { manager.getLastKnownLocation(p) }.getOrNull()
            if (loc != null) {
                return loc.latitude to loc.longitude
            }
        }
        return null
    }
}
