package uz.dinova.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import uz.dinova.app.data.CurrencyRateEntity
import uz.dinova.app.data.TaskEntity
import uz.dinova.app.data.changePercent
import uz.dinova.app.data.perUnit

class ProductivityAndCurrencyTest {

    private fun task(done: Boolean) = TaskEntity(title = "t", dateEpochDay = 0, completed = done)

    // ---------------- Unumdorlik ----------------

    @Test fun noTasksMeansZeroNotFull() {
        val p = Productivity.of(emptyList())
        assertEquals(0, p.total)
        assertEquals(0, p.percent)
        assertEquals(0f, p.fraction, 0f)
        assertEquals(0, p.remaining)
    }

    @Test fun percentIsFlooredNeverInflated() {
        val p = Productivity.of(listOf(task(true), task(true), task(false)))
        assertEquals(2, p.done)
        assertEquals(1, p.remaining)
        assertEquals(66, p.percent)
        assertEquals(2f / 3f, p.fraction, 1e-6f)
    }

    @Test fun allDoneIsHundred() {
        val p = Productivity.of(listOf(task(true), task(true)))
        assertEquals(100, p.percent)
        assertEquals(1f, p.fraction, 0f)
    }

    @Test fun nothingDoneIsZeroPercent() {
        val p = Productivity.of(listOf(task(false), task(false), task(false)))
        assertEquals(0, p.percent)
        assertEquals(3, p.remaining)
    }

    // ---------------- Valyuta ----------------

    private fun rate(code: String, rate: Double, nominal: Int = 1, diff: Double = 0.0) =
        CurrencyRateEntity(code, 20424, rate, diff, nominal, code, code, code, fetchedAt = 0)

    @Test fun usdToUzs() {
        val usd = rate("USD", 12022.47).perUnit()
        assertEquals(1_202_247.0, CurrencyMath.convert(100.0, usd, 1.0)!!, 1e-6)
    }

    @Test fun uzsToUsd() {
        val usd = rate("USD", 12022.47).perUnit()
        assertEquals(1.0, CurrencyMath.convert(12022.47, 1.0, usd)!!, 1e-9)
    }

    @Test fun crossRateViaUzs() {
        val usd = rate("USD", 12000.0).perUnit()
        val eur = rate("EUR", 13200.0).perUnit()
        assertEquals(110.0, CurrencyMath.convert(100.0, eur, usd)!!, 1e-9)
    }

    @Test fun nominalIsRespected() {
        // CBU ba'zi valyutalarni 10 yoki 100 birlik uchun beradi
        assertEquals(23.0, rate("KZT", 230.0, nominal = 10).perUnit(), 1e-9)
    }

    @Test fun invalidRatesGiveNoResult() {
        assertNull(CurrencyMath.convert(100.0, 0.0, 1.0))
        assertNull(CurrencyMath.convert(100.0, 12000.0, -1.0))
        assertNull(CurrencyMath.convert(Double.NaN, 12000.0, 1.0))
    }

    @Test fun amountParsing() {
        assertEquals(1234.5, CurrencyMath.parseAmount("1 234,5")!!, 1e-9)
        assertEquals(100.0, CurrencyMath.parseAmount(" 100 ")!!, 1e-9)
        assertNull(CurrencyMath.parseAmount(""))
        assertNull(CurrencyMath.parseAmount("abc"))
        assertNull(CurrencyMath.parseAmount("-5"))
        assertNull(CurrencyMath.parseAmount("1.2.3"))
    }

    @Test fun changePercentFromCbuDiff() {
        // Bugun 12022.47, o'zgarish -15.33 → kecha 12037.80
        val r = rate("USD", 12022.47, diff = -15.33)
        assertEquals(-15.33 / 12037.80 * 100, r.changePercent(), 1e-9)
    }
}
