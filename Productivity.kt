package uz.dinova.app.core

import uz.dinova.app.data.TaskEntity

/** Kunlik progress: haqiqiy bajarilgan / jami vazifalar. Hech qachon yaxlitlab oshirilmaydi. */
data class DayProgress(val done: Int, val total: Int) {
    val remaining: Int get() = (total - done).coerceAtLeast(0)
    /** 0..1; vazifa yo'q bo'lsa 0 (soxta to'liq halqa ko'rsatilmaydi). */
    val fraction: Float get() = if (total <= 0) 0f else done.toFloat() / total
    /** Butun foiz, pastga yaxlitlanadi: 2/3 → 66%. */
    val percent: Int get() = if (total <= 0) 0 else (done * 100) / total
}

object Productivity {
    fun of(tasks: List<TaskEntity>): DayProgress = DayProgress(done = tasks.count { it.completed }, total = tasks.size)
}

/** Valyuta konvertatsiyasi: kurslar 1 birlik uchun so'mda (UZS uchun 1.0). */
object CurrencyMath {
    fun convert(amount: Double, fromPerUnit: Double, toPerUnit: Double): Double? {
        if (fromPerUnit <= 0.0 || toPerUnit <= 0.0 || amount.isNaN() || amount.isInfinite()) return null
        return amount * fromPerUnit / toPerUnit
    }

    /** "1 234,5" / "1234.5" / "1 234" kabi kiritishni o'qish. Noto'g'ri bo'lsa null. */
    fun parseAmount(text: String): Double? {
        val t = text.trim().replace(" ", "").replace(" ", "").replace(',', '.')
        if (t.isEmpty() || t.count { it == '.' } > 1) return null
        return t.toDoubleOrNull()?.takeIf { it >= 0.0 }
    }
}
