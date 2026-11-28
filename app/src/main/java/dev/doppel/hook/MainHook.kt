package dev.doppel.hook

import android.content.ContentResolver
import android.database.MatrixCursor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.telephony.TelephonyManager
import java.math.BigInteger
import dev.doppel.BuildConfig
import dev.doppel.ModuleState
import dev.doppel.data.ConfigStore
import dev.doppel.data.Profile
import de.robv.android.xposed.IXposedHookLoadPackage
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XC_MethodReplacement
import de.robv.android.xposed.XSharedPreferences
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import de.robv.android.xposed.callbacks.XC_LoadPackage

class MainHook : IXposedHookLoadPackage {

    override fun handleLoadPackage(lpparam: XC_LoadPackage.LoadPackageParam) {
        val pkg = lpparam.packageName
        if (pkg == BuildConfig.APPLICATION_ID) {
            // Lets the companion UI show "active".
            XposedHelpers.findAndHookMethod(ModuleState::class.java.name, lpparam.classLoader, "isActive",
                XC_MethodReplacement.returnConstant(true))
            return
        }
        if (pkg == "android") return // never touch the framework

        val prefs = XSharedPreferences(BuildConfig.APPLICATION_ID, ConfigStore.PREFS).apply { reload() }
        val profile = ConfigStore.parse(prefs.getString(ConfigStore.KEY, null)).profileFor(pkg) ?: return

        runCatching { spoofBuildFields(profile) }.onFailure { XposedBridge.log("Doppel: Build fields: $it") }
        runCatching { hookSystemProperties(profile) }.onFailure { XposedBridge.log("Doppel: SystemProperties: $it") }
        runCatching { hookIdentifiers(profile) }.onFailure { XposedBridge.log("Doppel: identifiers: $it") }
    }

    // Build.VERSION is deliberately never touched, so the app always sees the real Android 15.
    private fun spoofBuildFields(p: Profile) {
        mapOf(
            "MANUFACTURER" to p.manufacturer, "BRAND" to p.brand, "MODEL" to p.model, "DEVICE" to p.device,
            "PRODUCT" to p.product, "BOARD" to p.board, "HARDWARE" to p.hardware,
            "FINGERPRINT" to p.fingerprint, "ID" to p.buildId, "DISPLAY" to p.display,
        ).forEach { (field, value) ->
            if (value.isNotBlank()) runCatching { XposedHelpers.setStaticObjectField(Build::class.java, field, value) }
        }
    }

    private val productRx = Regex("""ro\.product(?:\.(?:system|system_ext|vendor|odm|product|bootimage))?\.(model|brand|name|device|manufacturer)""")
    private val fpRx = Regex("""ro\.(?:system\.|system_ext\.|vendor\.|odm\.|product\.|bootimage\.)?build\.fingerprint""")

    private fun resolve(key: String, p: Profile): String? {
        productRx.matchEntire(key)?.let {
            return when (it.groupValues[1]) {
                "model" -> p.model; "brand" -> p.brand; "name" -> p.product
                "device" -> p.device; else -> p.manufacturer
            }.ifBlank { null }
        }
        if (fpRx.matches(key)) return p.fingerprint.ifBlank { null }
        return when (key) {
            "ro.product.board" -> p.board
            "ro.hardware" -> p.hardware
            "ro.build.id" -> p.buildId
            "ro.build.display.id" -> p.display
            "ro.serialno", "ro.boot.serialno" -> p.serial
            else -> ""
        }.ifBlank { null }
    }

    private fun hookSystemProperties(p: Profile) {
        val cls = XposedHelpers.findClass("android.os.SystemProperties", null)
        XposedBridge.hookAllMethods(cls, "get", object : XC_MethodHook() {
            override fun beforeHookedMethod(param: MethodHookParam) {
                val key = param.args.getOrNull(0) as? String ?: return
                resolve(key, p)?.let { param.result = it }
            }
        })
    }

    // Blank identifier = leave the real one alone. These only change what the hooked app is told;
    // the phone's real IMEI and serial are untouched.
    private fun hookIdentifiers(p: Profile) {
        if (p.androidId.isNotBlank()) {
            val cb = object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    if (param.args.getOrNull(1) == "android_id") param.result = p.androidId
                }
            }
            runCatching { XposedBridge.hookAllMethods(Settings.Secure::class.java, "getString", cb) }
            runCatching { XposedBridge.hookAllMethods(Settings.Secure::class.java, "getStringForUser", cb) }
        }
        if (p.serial.isNotBlank()) {
            runCatching { XposedHelpers.setStaticObjectField(Build::class.java, "SERIAL", p.serial) }
            runCatching { XposedBridge.hookAllMethods(Build::class.java, "getSerial", XC_MethodReplacement.returnConstant(p.serial)) }
        }
        if (p.imei.isNotBlank()) {
            val cb = object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val slot = param.args.getOrNull(0) as? Int ?: 0
                    if (slot == 0) param.result = p.imei // returning here also skips the permission check
                }
            }
            for (name in listOf("getImei", "getDeviceId")) {
                runCatching { XposedBridge.hookAllMethods(TelephonyManager::class.java, name, cb) }
            }
        }
        // GSF ID: apps read it from the Google Services Framework content provider.
        val gsfDecimal = p.gsfId.takeIf { it.isNotBlank() }?.let { runCatching { BigInteger(it, 16).toString() }.getOrNull() }
        if (gsfDecimal != null) {
            XposedBridge.hookAllMethods(ContentResolver::class.java, "query", object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val uri = param.args.getOrNull(0) as? Uri ?: return
                    if (uri.authority != "com.google.android.gsf.gservices") return
                    val wantsId = param.args.any { a ->
                        (a is Array<*> && a.any { it == "android_id" }) ||
                            (a is Bundle && a.getStringArray(ContentResolver.QUERY_ARG_SQL_SELECTION_ARGS)?.any { it == "android_id" } == true)
                    }
                    if (!wantsId) return
                    param.result = MatrixCursor(arrayOf("key", "value")).apply { addRow(arrayOf("android_id", gsfDecimal)) }
                }
            })
        }
    }
}
