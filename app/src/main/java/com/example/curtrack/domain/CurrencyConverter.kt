package com.example.curtrack.domain

import java.math.BigDecimal
import java.math.MathContext

object CurrencyConverter {

    private val supportedCurrencies =
        (QuoteNormalizer.currencies + "TRY").toSet()

    private val amountPattern =
        Regex("[0-9]+([.,][0-9]+)?")

    private val mathContext = MathContext.DECIMAL128

    fun parseAmount(input: String): BigDecimal {

        val text = input.trim()

        require(text.isNotEmpty()) {
            "Lutfen bir miktar giriniz."
        }

        require(text.length <= 64) {
            "Girilen miktar cok uzun."
        }

        require(amountPattern.matches(text)) {
            "Gecerli bir pozitif miktar veya sifir giriniz."
        }

        val amount = text
            .replace(',', '.')
            .toBigDecimalOrNull()
            ?: throw IllegalArgumentException(
                "Gecersiz miktar."
            )

        require(amount.signum() >= 0) {
            "Miktar negatif olamaz."
        }

        return amount
    }

    private fun validRate(
        currency: String,
        rates: Map<String, Double>
    ): BigDecimal {

        val rate = rates[currency]

        check(
            rate != null &&
            rate.isFinite() &&
            rate > 0.0
        ) {
            "$currency icin gecerli kur bulunamadi."
        }

        return BigDecimal.valueOf(rate)
    }

    fun convert(
        amount: String,
        fromCurrency: String,
        toCurrency: String,
        rates: Map<String, Double>
    ): Double {

        val value = parseAmount(amount)

        require(
            fromCurrency in supportedCurrencies &&
            toCurrency in supportedCurrencies
        ) {
            "Desteklenmeyen para birimi."
        }

        val result = if (fromCurrency == toCurrency) {

            value

        } else {

            val fromRate = validRate(
                fromCurrency,
                rates
            )

            val toRate = validRate(
                toCurrency,
                rates
            )

            value
                .divide(fromRate, mathContext)
                .multiply(toRate, mathContext)
        }

        val output = result.toDouble()

        require(output.isFinite()) {
            "Hesaplama sonucu izin verilen araligin disinda."
        }

        require(
            result.signum() == 0 ||
            output > 0.0
        ) {
            "Hesaplama sonucu cok kucuk."
        }

        return output
    }
}
