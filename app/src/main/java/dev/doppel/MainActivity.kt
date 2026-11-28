package dev.doppel

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.doppel.data.Profile
import androidx.compose.runtime.saveable.rememberSaveable
import dev.doppel.ui.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { DoppelTheme { Root() } }
    }
}

private val tabs = listOf("Status", "Profiles", "Apps")

@Composable
private fun Root(vm: AppViewModel = viewModel()) {
    val pal = LocalPal.current
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var editing by remember { mutableStateOf<Profile?>(null) }

    Box(Modifier.fillMaxSize().background(pal.bg)) {
        Scaffold(
            containerColor = pal.bg,
            bottomBar = {
                Row(
                    Modifier.fillMaxWidth().background(pal.bg).navigationBarsPadding().padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    tabs.forEachIndexed { i, name ->
                        Column(
                            Modifier.clickable { tab = i }.padding(horizontal = 24.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(name, style = T.data, color = if (tab == i) pal.ink else pal.dim)
                            Spacer(Modifier.height(6.dp))
                            Box(Modifier.size(5.dp).background(if (tab == i) pal.red else pal.bg, androidx.compose.foundation.shape.CircleShape))
                        }
                    }
                }
            },
        ) { pad ->
            val top = PaddingValues(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding(), bottom = pad.calculateBottomPadding())
            when (tab) {
                0 -> StatusScreen(vm, top)
                1 -> ProfilesScreen(vm, top) { editing = it }
                else -> AppsScreen(vm, top)
            }
        }
        editing?.let { ProfileEditor(it, vm) { editing = null } }
    }
}
