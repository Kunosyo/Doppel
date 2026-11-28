package dev.doppel.data

import java.security.SecureRandom

/** Random identifier generators. IMEIs are Luhn-valid. */
object Ids {
    private val rnd = SecureRandom()

    private fun hex(n: Int) = buildString { repeat(n) { append("0123456789abcdef"[rnd.nextInt(16)]) } }

    fun androidId() = hex(16)

    /** Top bit cleared so the decimal form fits a positive 64-bit value, like real GSF IDs. */
    fun gsfId(): String { val h = hex(16); return ((h[0].digitToInt(16) and 7).toString(16)) + h.substring(1) }

    fun serial(): String {
        val chars = "0123456789ABCDEFGHJKLMNPQRSTUVWXYZ"
        return buildString { repeat(12) { append(chars[rnd.nextInt(chars.length)]) } }
    }

    fun imei(): String = withCheckDigit("35" + digits(12))

    /** IMEI from a known TAC: 8-digit TAC + 6 random digits + Luhn check digit. */
    fun imeiFromTac(tac: String): String = withCheckDigit(tac + digits(6))

    private fun digits(n: Int) = buildString { repeat(n) { append(rnd.nextInt(10)) } }

    private fun withCheckDigit(body: String): String {
        var sum = 0
        body.reversed().forEachIndexed { i, c ->
            var d = c - '0'
            if (i % 2 == 0) { d *= 2; if (d > 9) d -= 9 }
            sum += d
        }
        return body + ((10 - sum % 10) % 10)
    }
}
