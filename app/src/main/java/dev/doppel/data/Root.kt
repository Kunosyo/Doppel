package dev.doppel.data

/** Root-only helpers. Needs the person to grant Doppel superuser access. */
object Root {
    private fun run(cmd: String): Pair<Int, String> = runCatching {
        val p = ProcessBuilder("su", "-c", cmd).redirectErrorStream(true).start()
        val out = p.inputStream.bufferedReader().readText()
        p.waitFor() to out.trim()
    }.getOrElse { -1 to (it.message ?: "su not available") }

    /** Deletes the Google Services Framework database (gservices.db). A new GSF ID is issued at the next check-in. */
    fun resetGsf(): Pair<Boolean, String> {
        val (code, out) = run("am force-stop com.google.android.gsf; pm clear com.google.android.gsf; am force-stop com.google.android.gms")
        return (code == 0) to out
    }

    fun reboot() = run("reboot")
}
