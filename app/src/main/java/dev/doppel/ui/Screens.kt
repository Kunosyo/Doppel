package dev.doppel.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.doppel.AppViewModel
import dev.doppel.ModuleState
import dev.doppel.data.Ids
import dev.doppel.data.Presets
import dev.doppel.data.Root
import dev.doppel.data.TacDb
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import dev.doppel.data.Profile

private fun listPadding(pad: PaddingValues) =
    PaddingValues(20.dp, pad.calculateTopPadding() + 12.dp, 20.dp, pad.calculateBottomPadding() + 24.dp)

// ───────────────────────── Status ─────────────────────────

@Composable
fun StatusScreen(vm: AppViewModel, pad: PaddingValues) {
    val pal = LocalPal.current
    val active = ModuleState.isActive()
    val isPhone2 = Build.MODEL == "A065"
    LazyColumn(contentPadding = listPadding(pad), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            Panel {
                DotWave(active, Modifier.fillMaxWidth().height(96.dp))
                Spacer(Modifier.height(20.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatusDot(active)
                    Text(if (active) "Module active" else "Module not loaded", style = T.title, color = pal.ink)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    if (active) "Profiles apply to assigned apps the next time they start."
                    else "Enable Doppel in LSPosed, then reopen this screen.",
                    style = T.body, color = pal.dim,
                )
            }
        }
        item {
            Panel {
                Label("This phone")
                Spacer(Modifier.height(8.dp))
                Text("${Build.MANUFACTURER} ${Build.MODEL}", style = T.display, color = pal.ink)
                Spacer(Modifier.height(8.dp))
                Text("Android ${Build.VERSION.RELEASE}, API ${Build.VERSION.SDK_INT}", style = T.data, color = pal.dim)
                Text(Build.DISPLAY, style = T.data, color = pal.dim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (!isPhone2) {
                    Spacer(Modifier.height(12.dp))
                    Text("Built for Nothing Phone (2), model A065. Other devices may behave differently.", style = T.body, color = pal.red)
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Panel(Modifier.weight(1f)) {
                    Text("${vm.config.profiles.size}", style = T.display, color = pal.ink)
                    Label("Profiles")
                }
                Panel(Modifier.weight(1f)) {
                    Text("${vm.config.assignments.size}", style = T.display, color = pal.ink)
                    Label("Apps spoofed")
                }
            }
        }
        item {
            var confirm by remember { mutableStateOf(false) }
            var result by remember { mutableStateOf<String?>(null) }
            val scope = rememberCoroutineScope()
            Panel {
                Text("Google Services ID", style = T.title, color = pal.ink)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Deletes the GSF database so Google issues a new GSF ID at the next check-in. Needs root.",
                    style = T.body, color = pal.dim,
                )
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Pill("Delete GSF ID", { confirm = true })
                    Pill("Reboot", { scope.launch(Dispatchers.IO) { Root.reboot() } }, filled = false)
                }
                result?.let { Spacer(Modifier.height(10.dp)); Text(it, style = T.data, color = pal.dim) }
            }
            if (confirm) AlertDialog(
                onDismissRequest = { confirm = false },
                containerColor = pal.panel,
                title = { Text("Delete GSF ID?", style = T.title, color = pal.ink) },
                text = {
                    Text(
                        "This clears Google Services Framework data. Google re-registers the device afterwards, so " +
                            "Play Store and Play services can be slow for a few minutes, and Play Integrity may report a fresh device. " +
                            "Your Google account should stay signed in. Reboot afterwards.",
                        style = T.body, color = pal.dim,
                    )
                },
                confirmButton = {
                    Pill("Delete", {
                        confirm = false
                        scope.launch {
                            val (ok, out) = withContext(Dispatchers.IO) { Root.resetGsf() }
                            result = if (ok) "GSF data cleared. Reboot to finish." else "Failed: ${out.ifBlank { "root access denied" }}"
                        }
                    })
                },
                dismissButton = { Pill("Cancel", { confirm = false }, filled = false) },
            )
        }
        if (!active) item {
            Panel {
                Text("Set up", style = T.title, color = pal.ink)
                Spacer(Modifier.height(10.dp))
                Text(
                    "1. Open LSPosed and switch Doppel on.\n" +
                        "2. Add only the apps you want to spoof to its scope. Leave System Framework unchecked.\n" +
                        "3. Make a profile, assign it to an app, then force stop and reopen that app.",
                    style = T.body, color = pal.dim,
                )
            }
        }
    }
}

// ───────────────────────── Profiles ─────────────────────────

@Composable
fun ProfilesScreen(vm: AppViewModel, pad: PaddingValues, onEdit: (Profile) -> Unit) {
    val pal = LocalPal.current
    LazyColumn(contentPadding = listPadding(pad), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Profiles", style = T.display, color = pal.ink)
                Pill("New profile", { onEdit(Profile()) })
            }
            Spacer(Modifier.height(8.dp))
        }
        if (vm.config.profiles.isEmpty()) item {
            Panel {
                Text("No profiles yet", style = T.title, color = pal.ink)
                Spacer(Modifier.height(6.dp))
                Text("A profile is the device identity an app will see. Start from a preset or copy this phone.", style = T.body, color = pal.dim)
            }
        }
        items(vm.config.profiles, key = { it.id }) { p ->
            val used = vm.config.assignments.count { it.value == p.id }
            Panel(onClick = { onEdit(p) }) {
                Text(p.name.ifBlank { "Untitled" }, style = T.title, color = pal.ink)
                Spacer(Modifier.height(4.dp))
                Text("${p.manufacturer} ${p.model}".trim(), style = T.data, color = pal.dim)
                Spacer(Modifier.height(10.dp))
                Label(if (used == 0) "Not assigned" else "Used by $used app${if (used > 1) "s" else ""}")
            }
        }
    }
}

private class Field(val label: String, val value: String, val roll: (() -> String)? = null, val set: (String) -> Unit)

@Composable
fun ProfileEditor(initial: Profile, vm: AppViewModel, onClose: () -> Unit) {
    val pal = LocalPal.current
    var p by remember { mutableStateOf(initial) }
    BackHandler(onBack = onClose)
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var tacMsg by remember { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            tacMsg = runCatching { withContext(Dispatchers.IO) { TacDb.import(ctx, uri) } }
                .fold({ "Imported $it TAC rows" }, { "Import failed: ${it.message}" })
        }
    }
    val device = listOf(
        Field("Name", p.name) { v -> p = p.copy(name = v) },
        Field("Manufacturer", p.manufacturer) { v -> p = p.copy(manufacturer = v) },
        Field("Brand", p.brand) { v -> p = p.copy(brand = v) },
        Field("Model", p.model) { v -> p = p.copy(model = v) },
        Field("Device codename", p.device) { v -> p = p.copy(device = v) },
        Field("Product", p.product) { v -> p = p.copy(product = v) },
        Field("Board", p.board) { v -> p = p.copy(board = v) },
        Field("Hardware", p.hardware) { v -> p = p.copy(hardware = v) },
        Field("Build fingerprint", p.fingerprint) { v -> p = p.copy(fingerprint = v) },
        Field("Build ID", p.buildId) { v -> p = p.copy(buildId = v) },
        Field("Display ID", p.display) { v -> p = p.copy(display = v) },
    )
    val ids = listOf(
        Field("IMEI", p.imei, Ids::imei) { v -> p = p.copy(imei = v) },
        Field("Serial number", p.serial, Ids::serial) { v -> p = p.copy(serial = v) },
        Field("Android ID", p.androidId, Ids::androidId) { v -> p = p.copy(androidId = v) },
        Field("GSF ID", p.gsfId, Ids::gsfId) { v -> p = p.copy(gsfId = v) },
    )
    @Composable
    fun FieldRow(f: Field) = OutlinedTextField(
        value = f.value, onValueChange = f.set, label = { Text(f.label, style = T.label) },
        textStyle = T.data, singleLine = true, shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
        trailingIcon = if (f.roll != null) ({
            Text("Roll", style = T.label, color = pal.red, modifier = Modifier.clickable { f.set(f.roll.invoke()) }.padding(12.dp))
        }) else null,
        modifier = Modifier.fillMaxWidth(),
    )
    Column(Modifier.fillMaxSize().background(pal.bg).statusBarsPadding().navigationBarsPadding().imePadding()) {
        Row(Modifier.fillMaxWidth().padding(20.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Pill("Close", onClose, filled = false)
            Pill("Save profile", { vm.saveProfile(p); onClose() })
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Label("Start from")
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (listOf(Presets.thisPhone()) + Presets.all).forEach { preset ->
                    Pill(preset.name, { p = preset.copy(id = p.id, imei = p.imei, serial = p.serial, androidId = p.androidId, gsfId = p.gsfId) }, filled = false)
                }
            }
            device.forEach { FieldRow(it) }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Identifiers", style = T.title, color = pal.ink)
                Pill("Roll all", { p = p.copy(imei = Ids.imei(), serial = Ids.serial(), androidId = Ids.androidId(), gsfId = Ids.gsfId()) }, filled = false)
            }
            ids.forEach { FieldRow(it) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill("IMEI from TAC list", {
                    scope.launch {
                        val tac = withContext(Dispatchers.IO) { TacDb.pick(ctx, p.brand, p.model) }
                        if (tac != null) { p = p.copy(imei = Ids.imeiFromTac(tac)); tacMsg = "Used TAC $tac" }
                        else tacMsg = if (TacDb.isLoaded(ctx)) "No TAC row matches this brand and model." else "Import a TAC list first."
                    }
                }, filled = false)
                Pill("Import TAC list", { picker.launch(arrayOf("*/*")) }, filled = false)
            }
            tacMsg?.let { Text(it, style = T.data, color = pal.dim) }
            Text(
                "Blank keeps the real value. Apps are told these values; the phone itself is unchanged. " +
                    "Android 10 and newer already hide the real IMEI and serial from most apps. Android version is never changed.",
                style = T.body, color = pal.dim,
            )
            if (vm.config.profiles.any { it.id == p.id }) {
                Pill("Delete profile", { vm.deleteProfile(p.id); onClose() }, filled = false)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

// ───────────────────────── Apps ─────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppsScreen(vm: AppViewModel, pad: PaddingValues) {
    val pal = LocalPal.current
    val ctx = LocalContext.current
    var picked by remember { mutableStateOf<dev.doppel.AppEntry?>(null) }
    val shown = vm.apps.filter { vm.query.isBlank() || it.label.contains(vm.query, true) || it.pkg.contains(vm.query, true) }

    LazyColumn(contentPadding = listPadding(pad), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        item {
            Text("Apps", style = T.display, color = pal.ink)
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = vm.query, onValueChange = { vm.query = it }, placeholder = { Text("Search apps", style = T.data) },
                singleLine = true, textStyle = T.data, shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))
        }
        items(shown, key = { it.pkg }) { app ->
            val assigned = vm.config.profileFor(app.pkg)
            Row(
                Modifier.fillMaxWidth().clip(androidx.compose.foundation.shape.RoundedCornerShape(20.dp))
                    .clickable { picked = app }.padding(vertical = 10.dp, horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                AppIcon(app.pkg)
                Column(Modifier.weight(1f)) {
                    Text(app.label, style = T.body, color = pal.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(app.pkg, style = T.label, color = pal.dim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (assigned != null) {
                    Text(assigned.name.ifBlank { "Untitled" }, style = T.label, color = pal.red, maxLines = 1)
                    StatusDot(true)
                }
            }
        }
    }

    picked?.let { app ->
        ModalBottomSheet(onDismissRequest = { picked = null }, containerColor = pal.panel) {
            Column(Modifier.padding(horizontal = 24.dp).padding(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(app.label, style = T.title, color = pal.ink)
                Label("Choose the identity this app sees")
                if (vm.config.profiles.isEmpty()) Text("Create a profile first.", style = T.body, color = pal.dim)
                val current = vm.config.assignments[app.pkg]
                vm.config.profiles.forEach { prof ->
                    Pill(prof.name.ifBlank { "Untitled" }, { vm.assign(app.pkg, prof.id); picked = null },
                        filled = current == prof.id, modifier = Modifier.fillMaxWidth())
                }
                if (current != null) Pill("Stop spoofing", { vm.assign(app.pkg, null); picked = null }, filled = false, modifier = Modifier.fillMaxWidth())
                Pill("Open app info to force stop", {
                    ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${app.pkg}")))
                }, filled = false, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}
