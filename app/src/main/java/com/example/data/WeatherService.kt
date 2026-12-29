package com.example.data

import com.example.model.WeatherSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

class WeatherService {
  private val client = OkHttpClient.Builder()
    .connectTimeout(8, TimeUnit.SECONDS)
    .readTimeout(8, TimeUnit.SECONDS)
    .build()

  suspend fun fetchWeatherForCity(city: String): WeatherSnapshot = withContext(Dispatchers.IO) {
    val cleanCity = city.trim().ifEmpty { "Tunis" }
    try {
      val encoded = URLEncoder.encode(cleanCity, "UTF-8")
      val geoUrl = "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=1&language=en&format=json"
      val geoJson = getJson(geoUrl) ?: return@withContext WeatherSnapshot(
        cityName = cleanCity,
        hasError = true,
      )
      val results = geoJson.optJSONArray("results")
      if (results == null || results.length() == 0) {
        return@withContext WeatherSnapshot(cityName = cleanCity, hasError = true)
      }
      val first = results.getJSONObject(0)
      val lat = first.getDouble("latitude")
      val lon = first.getDouble("longitude")
      val resolvedName = first.optString("name", cleanCity)

      val weatherUrl =
        "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,weather_code&timezone=auto"
      val weatherJson = getJson(weatherUrl) ?: return@withContext WeatherSnapshot(
        cityName = resolvedName,
        hasError = true,
      )
      val current = weatherJson.optJSONObject("current") ?: return@withContext WeatherSnapshot(
        cityName = resolvedName,
        hasError = true,
      )
      val temp = current.optDouble("temperature_2m", Double.NaN)
      val code = current.optInt("weather_code", -1)
      if (temp.isNaN()) {
        return@withContext WeatherSnapshot(cityName = resolvedName, hasError = true)
      }
      WeatherSnapshot(
        cityName = resolvedName,
        temperatureC = temp.roundToInt(),
        weatherCode = code,
        condition = describeWmoCode(code),
        isLoading = false,
        hasError = false,
      )
    } catch (_: Exception) {
      WeatherSnapshot(cityName = cleanCity, isLoading = false, hasError = true)
    }
  }

  private fun getJson(url: String): JSONObject? {
    val request = Request.Builder().url(url).get().build()
    client.newCall(request).execute().use { response ->
      if (!response.isSuccessful) return null
      val body = response.body?.string() ?: return null
      return JSONObject(body)
    }
  }

  private fun describeWmoCode(code: Int): String = when (code) {
    0 -> "Clear"
    1, 2 -> "Partly Cloudy"
    3 -> "Cloudy"
    45, 48 -> "Foggy"
    51, 53, 55, 56, 57 -> "Drizzle"
    61, 63, 65, 66, 67 -> "Rain"
    71, 73, 75, 77 -> "Snow"
    80, 81, 82 -> "Showers"
    85, 86 -> "Snow Showers"
    95, 96, 99 -> "Storm"
    else -> "Sky"
  }
}
