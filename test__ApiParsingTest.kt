package uz.dinova.app.data

import kotlinx.serialization.builtins.ListSerializer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import uz.dinova.app.data.CurrencyRepository.Companion.toEntity
import uz.dinova.app.data.remote.CbuRateDto
import uz.dinova.app.data.remote.ForecastDto
import uz.dinova.app.data.remote.Network
import java.time.LocalDate

/** CBU va Open-Meteo javoblarini o'qish (namuna JSON — haqiqiy API formatida). */
class ApiParsingTest {

    private val cbuJson = """
        [
          {"id":69,"Code":"840","Ccy":"USD","CcyNm_RU":"Доллар США","CcyNm_UZ":"AQSH dollari","CcyNm_UZC":"АҚШ доллари",
           "CcyNm_EN":"US Dollar","Nominal":"1","Rate":"12022.47","Diff":"-15.33","Date":"02.12.2026"},
          {"id":21,"Code":"978","Ccy":"EUR","CcyNm_RU":"Евро","CcyNm_UZ":"EVRO","CcyNm_UZC":"ЕВРО",
           "CcyNm_EN":"Euro","Nominal":"1","Rate":"13981.06","Diff":"22.4","Date":"02.12.2026"},
          {"id":0,"Code":"000","Ccy":"XXX","CcyNm_RU":"","CcyNm_UZ":"","CcyNm_UZC":"","CcyNm_EN":"",
           "Nominal":"1","Rate":"0","Diff":"0","Date":"02.12.2026"},
          {"id":1,"Code":"001","Ccy":"BAD","Nominal":"1","Rate":"n/a","Diff":"0","Date":"02.12.2026"}
        ]
    """.trimIndent()

    @Test fun cbuRatesAreParsedWithRealDate() {
        val list = Network.json.decodeFromString(ListSerializer(CbuRateDto.serializer()), cbuJson)
        assertEquals(4, list.size)
        val usd = list[0].toEntity()!!
        assertEquals("USD", usd.code)
        assertEquals(LocalDate.of(2026, 12, 2).toEpochDay(), usd.dateEpochDay)
        assertEquals(12022.47, usd.rate, 1e-9)
        assertEquals(-15.33, usd.diff, 1e-9)
        assertEquals(1, usd.nominal)
        assertEquals("AQSH dollari", usd.nameUz)
    }

    @Test fun zeroOrInvalidRatesAreDroppedNotShownAsZero() {
        val list = Network.json.decodeFromString(ListSerializer(CbuRateDto.serializer()), cbuJson)
        assertNull(list[2].toEntity())
        assertNull(list[3].toEntity())
    }

    @Test fun invalidDateIsDropped() {
        val dto = CbuRateDto(ccy = "USD", rate = "12000", date = "2026-12-02")
        assertNull(dto.toEntity())
    }

    private val meteoJson = """
        {"latitude":41.3,"longitude":69.25,"timezone":"Asia/Tashkent",
         "current":{"time":"2026-12-02T12:15","temperature_2m":10.4,"relative_humidity_2m":61,
           "apparent_temperature":8.1,"is_day":1,"weather_code":3,"wind_speed_10m":2.9,"surface_pressure":958.2},
         "hourly":{"time":["2026-12-02T11:00","2026-12-02T12:00","2026-12-02T13:00"],
           "temperature_2m":[9.8,10.4,null],"weather_code":[3,3,2],"precipitation_probability":[0,5,10],"is_day":[1,1,1]},
         "daily":{"time":["2026-12-02","2026-12-03"],"weather_code":[3,61],"temperature_2m_max":[12.1,9.0],
           "temperature_2m_min":[2.3,null],"sunrise":["2026-12-02T07:48","2026-12-03T07:49"],
           "sunset":["2026-12-02T17:04","2026-12-03T17:04"],"precipitation_probability_max":[5,60]}}
    """.trimIndent()

    @Test fun openMeteoIsMapped() {
        val dto = Network.json.decodeFromString(ForecastDto.serializer(), meteoJson)
        val w = WeatherMapper.map(dto, "Toshkent", 41.3, 69.25, now = 1_000L)
        assertEquals(10.4, w.current.temp, 1e-9)
        assertEquals(3, w.current.code)
        assertEquals(61, w.current.humidity)
        assertEquals(958.2, w.current.pressureHpa!!, 1e-9)
        assertEquals("Asia/Tashkent", w.timezone)
        assertEquals(1_000L, w.fetchedAt)
        // Joriy soatdan boshlanadi, harorati yo'q soat tashlab yuboriladi (o'ylab topilmaydi)
        assertEquals(listOf("2026-12-02T12:00"), w.hourly.map { it.time })
        // Minimumi yo'q kun ko'rsatilmaydi
        assertEquals(1, w.daily.size)
        assertEquals(2.3, w.daily[0].min, 1e-9)
    }

    @Test fun missingOptionalValuesStayNullNotZero() {
        val json = """{"timezone":"UTC","current":{"time":"2026-12-02T12:00","temperature_2m":5.0,"weather_code":0}}"""
        val w = WeatherMapper.map(Network.json.decodeFromString(ForecastDto.serializer(), json), "X", 0.0, 0.0, 0L)
        assertNull(w.current.humidity)
        assertNull(w.current.wind)
        assertNull(w.current.pressureHpa)
        assertEquals(5.0, w.current.feelsLike, 1e-9)
    }

    @Test fun missingTemperatureIsAnErrorNotFakeData() {
        val json = """{"timezone":"UTC","current":{"time":"2026-12-02T12:00","weather_code":0}}"""
        val r = runCatching { WeatherMapper.map(Network.json.decodeFromString(ForecastDto.serializer(), json), "X", 0.0, 0.0, 0L) }
        assertTrue(r.isFailure)
    }

    @Test fun missingWeatherCodeIsAnErrorNotClearSky() {
        val json = """{"timezone":"UTC","current":{"time":"2026-12-02T12:00","temperature_2m":5.0}}"""
        val r = runCatching { WeatherMapper.map(Network.json.decodeFromString(ForecastDto.serializer(), json), "X", 0.0, 0.0, 0L) }
        assertTrue(r.isFailure)
    }

    @Test fun cachedWeatherFromV2StillDecodes() {
        // 2.0 keshida humidity/wind/pressure majburiy raqam edi — yangi model uni o'qiy olishi kerak
        val v2 = """{"city":"Toshkent","lat":41.3,"lon":69.2,"fetchedAt":5,"timezone":"Asia/Tashkent",
            "current":{"temp":7.0,"feelsLike":5.0,"humidity":70,"wind":3.0,"pressureHpa":960.0,"code":2,"isDay":true,"time":"t"},
            "hourly":[],"daily":[]}"""
        val w = Network.json.decodeFromString(WeatherData.serializer(), v2)
        assertNotNull(w.current.humidity)
        assertEquals(70, w.current.humidity)
    }
}
