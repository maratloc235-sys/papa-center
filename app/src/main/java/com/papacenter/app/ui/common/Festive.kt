package com.papacenter.app.ui.common

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.papacenter.app.R
import kotlin.random.Random

/** Включена ли праздничная тема. */
val LocalFestive = staticCompositionLocalOf { false }

/** Открывает экран поздравления. */
val LocalShowGreeting = staticCompositionLocalOf<() -> Unit> { {} }

private val partyColors = listOf(
    Color(0xFFFF5C8A), Color(0xFFFFC94A), Color(0xFF3ECFC0), Color(0xFF8E7CFF), Color(0xFFFF8A4C),
)

/** Гирлянда из флажков под заголовком. */
@Composable
fun Garland(modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxWidth().height(22.dp)) {
        val step = 28.dp.toPx()
        var x = 0f
        var i = 0
        while (x < size.width) {
            val flag = Path().apply {
                moveTo(x + 3.dp.toPx(), 0f)
                lineTo(x + step - 3.dp.toPx(), 0f)
                lineTo(x + step / 2, size.height)
                close()
            }
            drawPath(flag, partyColors[i % partyColors.size])
            x += step
            i++
        }
    }
}

private class Piece(val x: Float, val y: Float, val speed: Int, val spin: Float, val color: Color)

@Composable
private fun Confetti() {
    val pieces = remember {
        val random = Random(7)
        List(90) {
            Piece(random.nextFloat(), random.nextFloat(), random.nextInt(1, 4), random.nextFloat() * 360, partyColors[it % partyColors.size])
        }
    }
    val time by rememberInfiniteTransition(label = "confetti").animateFloat(
        0f, 1f, infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart), label = "fall",
    )
    Canvas(Modifier.fillMaxSize()) {
        val piece = Size(8.dp.toPx(), 14.dp.toPx())
        pieces.forEach {
            // Целая скорость, чтобы на повторе анимации не было скачка.
            val at = Offset(it.x * size.width, (it.y + time * it.speed) % 1f * size.height)
            rotate(it.spin + time * 1080, at) { drawRect(it.color, at, piece) }
        }
    }
}

@Composable
private fun Balloons() {
    val sway by rememberInfiniteTransition(label = "balloons").animateFloat(
        -1f, 1f, infiniteRepeatable(tween(2200), RepeatMode.Reverse), label = "sway",
    )
    Canvas(Modifier.fillMaxWidth().height(190.dp)) {
        val width = 70.dp.toPx()
        val height = 88.dp.toPx()
        listOf(0.2f to 30.dp.toPx(), 0.5f to 0f, 0.8f to 40.dp.toPx()).forEachIndexed { i, (x, top) ->
            val shift = sway * 7.dp.toPx() * if (i % 2 == 0) 1 else -1
            val left = size.width * x - width / 2 + shift
            val bottom = Offset(size.width * x + shift, top + height)
            drawLine(Color.Gray, bottom, Offset(size.width / 2, size.height), 2.dp.toPx())
            drawOval(partyColors[i], Offset(left, top), Size(width, height))
            drawOval(Color.White.copy(alpha = 0.35f), Offset(left + width * 0.18f, top + height * 0.14f), Size(width * 0.2f, height * 0.28f))
            drawCircle(partyColors[i], 5.dp.toPx(), bottom, style = Stroke(5.dp.toPx()))
        }
    }
}

@Composable
fun BirthdayGreeting(onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    val pop = remember { Animatable(0.6f) }
    LaunchedEffect(Unit) { pop.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)) }
    Surface(Modifier.fillMaxSize()) {
        Box {
            Confetti()
            Column(
                Modifier.fillMaxSize().graphicsLayer { scaleX = pop.value; scaleY = pop.value }.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Balloons()
                Text(
                    stringResource(R.string.birthday_title), textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.primary,
                )
                Text("🎂", style = MaterialTheme.typography.displayLarge)
                Text(stringResource(R.string.birthday_message), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleLarge)
                Button(onClose, Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text("Спасибо! 🎉") }
            }
        }
    }
}
