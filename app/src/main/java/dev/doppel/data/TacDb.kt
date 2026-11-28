package dev.doppel.data

import android.content.Context
import android.net.Uri
import java.io.File

/**
 * User-supplied TAC list (e.g. an Osmocom TAC database CSV export).
 * Expected: one row per line, first column an 8-digit TAC, the rest free text naming brand/model.
 */
object TacDb {
    private const val FILE = "tac.csv"

    private fun tacOf(line: String): String? =
        line.substringBefore(',').trim().trim('"').takeIf { it.length == 8 && it.all(Char::isDigit) }

    /** Copies the chosen file into app storage and returns how many TAC rows it holds. */
    fun import(ctx: Context, uri: Uri): Int {
        val dst = File(ctx.filesDir, FILE)
        ctx.contentResolver.openInputStream(uri)?.use { i -> dst.outputStream().use { o -> i.copyTo(o) } }
        return dst.useLines { ls -> ls.count { tacOf(it) != null } }
    }

    fun isLoaded(ctx: Context) = File(ctx.filesDir, FILE).exists()

    /** A random TAC whose row mentions the model (and the brand, when given), or null. */
    fun pick(ctx: Context, brand: String, model: String): String? {
        val f = File(ctx.filesDir, FILE)
        val m = model.trim().lowercase()
        if (!f.exists() || m.isBlank()) return null
        val b = brand.trim().lowercase()
        return f.useLines { ls ->
            ls.mapNotNull { line ->
                val t = tacOf(line) ?: return@mapNotNull null
                val l = line.lowercase()
                if (l.contains(m) && (b.isBlank() || l.contains(b))) t else null
            }.toSet().randomOrNull()
        }
    }
}
