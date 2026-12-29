package com.papacenter.app.ui.finance

import com.papacenter.app.ui.common.appear
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.papacenter.app.domain.usecase.CategoryShare
import com.papacenter.app.domain.usecase.Money
import kotlin.math.roundToInt

private fun color(hex: String?) =
    hex?.let { runCatching { Color(android.graphics.Color.parseColor(it)) }.getOrNull() } ?: Color.Gray

@Composable
fun PieChart(shares: List<CategoryShare>, colors: Map<String, String>) {
    val grow = appear(shares)
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(220.dp).semantics { contentDescription = "Диаграмма расходов по категориям, значения ниже" }) {
            val width = 34.dp.toPx()
            val ring = Size(size.width - width, size.height - width)
            var start = -90f
            shares.forEach {
                val sweep = it.fraction * 360f * grow
                drawArc(
                    color(colors[it.category]), start, sweep, useCenter = false,
                    topLeft = Offset(width / 2, width / 2), size = ring, style = Stroke(width),
                )
                start += sweep
            }
        }
        Text("Расходы")
        }
        shares.forEach {
            val percent = (it.fraction * 100).roundToInt()
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(16.dp).background(color(colors[it.category]), CircleShape))
                Text("${it.category} — ${if (percent == 0) "<1" else percent}%", Modifier.weight(1f).padding(horizontal = 8.dp))
                Text(Money.format(it.sum))
            }
        }
    }
}
