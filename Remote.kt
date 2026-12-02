package uz.dinova.app.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

// ---------------- O'zbekiston Markaziy banki (cbu.uz) ----------------

@Serializable
data class CbuRateDto(
    @SerialName("Ccy") val ccy: String,
    @SerialName("CcyNm_UZ") val nameUz: String = "",
    @SerialName("CcyNm_RU") val nameRu: String = "",
    @SerialName("CcyNm_EN") val nameEn: String = "",
    @SerialName("Nominal") val nominal: String = "1",
    @SerialName("Rate") val rate: String,
    @SerialName("Diff") val diff: String = "0",
    @SerialName("Date") val date: String,
)

interface CbuApi {
    /** Joriy kurslar (barcha valyutalar) */
    @GET("uz/arkhiv-kursov-valyut/json/")
    suspend fun latest(): List<CbuRateDto>

    /** Bitta valyuta, ko'rsatilgan sana bo'yicha (yyyy-MM-dd) */
    @GET("uz/arkhiv-kursov-valyut/json/{ccy}/{date}/")
    suspend fun onDate(@Path("ccy") ccy: String, @Path("date") date: String): List<CbuRateDto>
}

// ---------------- Open-Meteo: ob-havo ----------------

@Serializable
data class ForecastDto(
    val timezone: String = "",
    val current: CurrentDto? = null,
    val hourly: HourlyDto? = null,
    val daily: DailyDto? = null,
)

@Serializable
data class CurrentDto(
    val time: String = "",
    @SerialName("temperature_2m") val temperature: Double? = null,
    @SerialName("relative_humidity_2m") val humidity: Double? = null,
    @SerialName("apparent_temperature") val feelsLike: Double? = null,
    @SerialName("is_day") val isDay: Int? = 1,
    @SerialName("weather_code") val code: Int? = null,
    @SerialName("wind_speed_10m") val wind: Double? = null,
    @SerialName("surface_pressure") val pressure: Double? = null,
)

@Serializable
data class HourlyDto(
    val time: List<String> = emptyList(),
    @SerialName("temperature_2m") val temperature: List<Double?> = emptyList(),
    @SerialName("weather_code") val code: List<Int?> = emptyList(),
    @SerialName("precipitation_probability") val precip: List<Int?> = emptyList(),
    @SerialName("is_day") val isDay: List<Int?> = emptyList(),
)

@Serializable
data class DailyDto(
    val time: List<String> = emptyList(),
    @SerialName("weather_code") val code: List<Int?> = emptyList(),
    @SerialName("temperature_2m_max") val max: List<Double?> = emptyList(),
    @SerialName("temperature_2m_min") val min: List<Double?> = emptyList(),
    val sunrise: List<String> = emptyList(),
    val sunset: List<String> = emptyList(),
    @SerialName("precipitation_probability_max") val precipMax: List<Int?> = emptyList(),
)

interface WeatherApi {
    @GET("v1/forecast")
    suspend fun forecast(
        @Query("latitude") lat: Double,
        @Query("longitude") lon: Double,
        @Query("current") current: String = "temperature_2m,relative_humidity_2m,apparent_temperature,is_day,weather_code,wind_speed_10m,surface_pressure",
        @Query("hourly") hourly: String = "temperature_2m,weather_code,precipitation_probability,is_day",
        @Query("daily") daily: String = "weather_code,temperature_2m_max,temperature_2m_min,sunrise,sunset,precipitation_probability_max",
        @Query("timezone") timezone: String = "auto",
        @Query("forecast_days") days: Int = 6,
        @Query("wind_speed_unit") windUnit: String = "ms",
    ): ForecastDto
}

// ---------------- Open-Meteo: shahar qidirish ----------------

@Serializable
data class GeoResponseDto(val results: List<GeoPlaceDto> = emptyList())

@Serializable
data class GeoPlaceDto(
    val id: Long = 0,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val country: String = "",
    @SerialName("admin1") val region: String = "",
)

interface GeoApi {
    @GET("v1/search")
    suspend fun search(
        @Query("name") name: String,
        @Query("count") count: Int = 10,
        @Query("language") language: String = "en",
        @Query("format") format: String = "json",
    ): GeoResponseDto
}

// ---------------- Tarmoq moduli ----------------

object Network {
    val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .addInterceptor { chain ->
                chain.proceed(
                    chain.request().newBuilder()
                        .header("User-Agent", "DINOVA-Android/3.0")
                        .header("Accept", "application/json")
                        .build()
                )
            }
            .build()
    }

    private fun retrofit(baseUrl: String): Retrofit = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()

    val cbu: CbuApi by lazy { retrofit("https://cbu.uz/").create(CbuApi::class.java) }
    val weather: WeatherApi by lazy { retrofit("https://api.open-meteo.com/").create(WeatherApi::class.java) }
    val geo: GeoApi by lazy { retrofit("https://geocoding-api.open-meteo.com/").create(GeoApi::class.java) }
}
