package com.papacenter.app.ui.common

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

/** 0 → 1 при появлении и при каждой смене [key]. */
@Composable
fun appear(key: Any?, duration: Int = 700): Float {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(key) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(duration, easing = FastOutSlowInEasing))
    }
    return progress.value
}

/** Сумма, плавно «набегающая» до нового значения. */
@Composable
fun animatedAmount(target: Long): Long {
    var shown by remember { mutableLongStateOf(0L) }
    LaunchedEffect(target) {
        val from = shown
        Animatable(0f).animateTo(1f, tween(600)) {
            shown = if (value >= 1f) target else from + ((target - from) * value.toDouble()).toLong()
        }
    }
    return shown
}
