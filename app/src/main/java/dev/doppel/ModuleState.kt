package dev.doppel

import androidx.annotation.Keep

/** The hook replaces isActive() with `true` inside this app's own process. */
@Keep
object ModuleState {
    @JvmStatic
    fun isActive(): Boolean = false
}
