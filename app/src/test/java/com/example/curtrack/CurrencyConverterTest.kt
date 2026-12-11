package com.example.curtrack

import com.example.curtrack.domain.CurrencyConverter
import org.junit.Assert.*
import org.junit.Test

class CurrencyConverterTest {

    private val rates = mapOf(
        "USD" to 1.0,
        "TRY" to 50.0,
        "EUR" to 0.8,
        "GBP" to 0.5,
        "JPY" to 150.0,
        "CHF" to 0.8,
        "CAD" to 1.25,
        "AUD" to 1.5
    )

    @Test
    fun convert_usdToTry() {

        val result = CurrencyConverter.convert(
            "100", "USD", "TRY", rates
        )

        assertEquals(5000.0, result, 0.000001)
    }

    @Test
    fun convert_betweenForeignCurrencies() {

        val result = CurrencyConverter.convert(
            "100", "EUR", "GBP", rates
        )

        assertEquals(62.5, result, 0.000001)
    }

    @Test
    fun convert_sameCurrencyReturnsAmount() {

        val result = CurrencyConverter.convert(
            "125.75", "EUR", "EUR", emptyMap()
        )

        assertEquals(125.75, result, 0.000001)
    }

    @Test
    fun convert_acceptsZeroAmount() {

        val result = CurrencyConverter.convert(
            "0", "USD", "TRY", rates
        )

        assertEquals(0.0, result, 0.000001)
    }

    @Test
    fun convert_acceptsCommaAndDot() {

        for (amount in listOf(
            "1,5", "1.5", " 1,5 "
        )) {

            val result = CurrencyConverter.convert(
                amount, "USD", "TRY", rates
            )

            assertEquals(75.0, result, 0.000001)
        }
    }

    @Test
    fun convert_rejectsInvalidAmounts() {

        val invalidAmounts = listOf(
            "",
            " ",
            "-10",
            "abc",
            "NaN",
            "Infinity",
            "1,2.3",
            "1 000",
            "1e3",
            "10,",
            "9".repeat(65)
        )

        for (amount in invalidAmounts) {

            try {

                CurrencyConverter.convert(
                    amount, "USD", "TRY", rates
                )

                fail("Invalid amount accepted: $amount")

            } catch (_: IllegalArgumentException) {
                // Expected.
            }
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun convert_rejectsUnsupportedCurrency() {

        CurrencyConverter.convert(
            "100", "INR", "TRY", rates
        )
    }

    @Test
    fun convert_rejectsMissingOrInvalidRates() {

        val invalidTables = listOf(
            emptyMap<String, Double>(),
            rates - "TRY",
            rates + ("TRY" to 0.0),
            rates + ("TRY" to -1.0),
            rates + ("TRY" to Double.NaN),
            rates + ("TRY" to Double.POSITIVE_INFINITY)
        )

        for (table in invalidTables) {

            try {

                CurrencyConverter.convert(
                    "100", "USD", "TRY", table
                )

                fail("Invalid exchange rate accepted.")

            } catch (_: IllegalStateException) {
                // Expected.
            }
        }
    }

    @Test
    fun convert_rejectsOverflowAndUnderflow() {

        val tables = listOf(
            mapOf(
                "USD" to 1e-300,
                "TRY" to 1e300
            ),
            mapOf(
                "USD" to 1e300,
                "TRY" to 1e-300
            )
        )

        for (table in tables) {

            try {

                CurrencyConverter.convert(
                    "1", "USD", "TRY", table
                )

                fail("Invalid result accepted.")

            } catch (_: IllegalArgumentException) {
                // Expected.
            }
        }
    }
}
