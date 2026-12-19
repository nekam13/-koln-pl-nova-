package cz.skolnicek.app.data.model

import java.math.BigDecimal
import java.math.RoundingMode

object Formatters {
    fun decimal(value: Double, places: Int = 1): String =
        BigDecimal.valueOf(value)
            .setScale(places, RoundingMode.HALF_UP)
            .toPlainString()
            .replace('.', ',')

    fun percent(value: Double, places: Int = 1): String = "${decimal(value, places)} %"
}
