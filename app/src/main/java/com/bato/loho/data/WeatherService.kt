package com.bato.loho.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class WeatherData(
    val currentTemp: Int = 11,
    val windSpeed: Int = 12,
    val conditionText: String = "Parçalı Bulutlu",
    val dailyForecast: List<Pair<String, String>> = emptyList()
)

object WeatherService {
    suspend fun fetchIstanbulWeather(): WeatherData = withContext(Dispatchers.IO) {
        try {
            val url = URL("https://api.open-meteo.com/v1/forecast?latitude=40.90&longitude=29.19&current_weather=true&daily=temperature_2m_max,temperature_2m_min&timezone=auto&forecast_days=5")
            val conn = url.openConnection() as HttpURLConnection
            conn.connectTimeout = 5000
            conn.readTimeout = 5000
            val jsonStr = conn.inputStream.bufferedReader().use { it.readText() }
            val root = JSONObject(jsonStr)
            val current = root.getJSONObject("current_weather")
            val temp = current.getDouble("temperature").toInt()
            val wind = current.getDouble("windspeed").toInt()
            val code = current.getInt("weathercode")

            val cond = when (code) {
                0 -> "Açık"
                in 1..3 -> "Parçalı Bulutlu"
                in 45..48 -> "Sisli"
                in 51..67 -> "Yağmurlu"
                in 71..77 -> "Karlı"
                in 80..99 -> "Sağanak Yağışlı"
                else -> "Bulutlu"
            }

            val daily = root.getJSONObject("daily")
            val times = daily.getJSONArray("time")
            val maxs = daily.getJSONArray("temperature_2m_max")
            val mins = daily.getJSONArray("temperature_2m_min")
            val list = mutableListOf<Pair<String, String>>()
            for (i in 0 until times.length()) {
                val date = times.getString(i).substring(5)
                val range = "${maxs.getDouble(i).toInt()}° /${mins.getDouble(i).toInt()}°"
                list.add(date to range)
            }
            WeatherData(temp, wind, cond, list)
        } catch (_: Exception) {
            WeatherData()
        }
    }
}
