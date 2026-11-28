package dev.doppel.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.min

@Composable
fun Panel(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val pal = LocalPal.current
    val shape = RoundedCornerShape(28.dp)
    Column(
        modifier.fillMaxWidth().clip(shape).background(pal.panel).border(1.dp, pal.line, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(20.dp),
        content = content,
    )
}

@Composable
fun Label(text: String, modifier: Modifier = Modifier) =
    Text(text, modifier, color = LocalPal.current.dim, style = T.label)

@Composable
fun Pill(text: String, onClick: () -> Unit, filled: Boolean = true, modifier: Modifier = Modifier) {
    val pal = LocalPal.current
    val shape = CircleShape
    Box(
        modifier.clip(shape)
            .then(if (filled) Modifier.background(pal.red) else Modifier.border(1.dp, pal.line, shape))
            .clickable(onClick = onClick).padding(horizontal = 18.dp, vertical = 11.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = T.data, color = if (filled) androidx.compose.ui.graphics.Color.White else pal.ink) }
}

@Composable
fun StatusDot(on: Boolean) {
    val pal = LocalPal.current
    Box(Modifier.size(10.dp).clip(CircleShape).background(if (on) pal.red else pal.line))
}

/** Dot-matrix strip. When active, a red pulse sweeps across it. */
@Composable
fun DotWave(active: Boolean, modifier: Modifier = Modifier) {
    val pal = LocalPal.current
    val t by rememberInfiniteTransition(label = "wave").animateFloat(
        0f, 1f, infiniteRepeatable(tween(2800, easing = LinearEasing)), label = "phase",
    )
    Canvas(modifier) {
        val cols = 30; val rows = 7
        val gap = size.width / cols
        val r = gap * 0.2f
        for (c in 0 until cols) for (row in 0 until rows) {
            val x = gap * (c + 0.5f)
            val y = size.height / 2f + (row - (rows - 1) / 2f) * gap
            val d = abs(c / (cols - 1f) - t).let { min(it, 1f - it) }
            val centre = 1f - abs(row - 3) / 3.5f
            val lit = if (active) ((1f - d * 5f).coerceIn(0f, 1f) * centre) else 0f
            drawCircle(lerp(pal.line, pal.red, lit), r * (1f + lit * 0.7f), Offset(x, y))
        }
    }
}

@Composable
fun AppIcon(pkg: String, size: Int = 44) {
    val ctx = LocalContext.current
    val bmp by produceState<ImageBitmap?>(null, pkg) {
        value = withContext(Dispatchers.IO) {
            runCatching { ctx.packageManager.getApplicationIcon(pkg).toBitmap(96, 96).asImageBitmap() }.getOrNull()
        }
    }
    Box(Modifier.size(size.dp).clip(CircleShape).background(LocalPal.current.line)) {
        bmp?.let { Image(it, null, Modifier.fillMaxSize()) }
    }
}
