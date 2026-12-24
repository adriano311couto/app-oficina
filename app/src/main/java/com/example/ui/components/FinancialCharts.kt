package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.RacingOrange
import com.example.ui.theme.RubyCrit
import com.example.ui.theme.SteelBlue
import com.example.ui.theme.VioletWait
import com.example.util.Formatters
import java.util.Locale
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

data class MonthlyFinancialPoint(
  val yearMonthKey: String,
  val shortLabel: String,
  val fullLabel: String,
  val revenuePaid: Double,
  val revenuePending: Double,
  val expensePaid: Double,
  val expensePending: Double
) {
  val totalRevenue: Double get() = revenuePaid + revenuePending
  val totalExpense: Double get() = expensePaid + expensePending

  fun revenue(includePending: Boolean): Double = if (includePending) totalRevenue else revenuePaid
  fun expense(includePending: Boolean): Double = if (includePending) totalExpense else expensePaid
  fun balance(includePending: Boolean): Double = revenue(includePending) - expense(includePending)
}

data class CategorySlice(
  val label: String,
  val amount: Double,
  val percent: Double,
  val color: Color
)

data class PaymentBreakdownItem(
  val label: String,
  val amount: Double,
  val percent: Double,
  val count: Int,
  val color: Color
)

val ChartPalette = listOf(
  RacingOrange,
  SteelBlue,
  EmeraldOk,
  VioletWait,
  AmberWarn,
  RubyCrit,
  Color(0xFF0D9488),
  Color(0xFF6366F1)
)

private val chartsPtBrLocale: Locale = Locale.forLanguageTag("pt-BR")

private fun formatCompactBrl(value: Double): String {
  val abs = kotlin.math.abs(value)
  val sign = if (value < 0) "-" else ""
  return when {
    abs >= 1_000_000 -> "${sign}${String.format(chartsPtBrLocale, "%.1f", abs / 1_000_000)}M"
    abs >= 1_000 -> {
      val k = abs / 1_000
      if (k % 1.0 == 0.0) "${sign}${k.toInt()}k"
      else "${sign}${String.format(chartsPtBrLocale, "%.1f", k)}k"
    }
    else -> "${sign}${abs.toInt()}"
  }
}

private fun niceAxisMax(rawMax: Double): Double {
  if (rawMax <= 0.0) return 1000.0
  val steps = listOf(100.0, 250.0, 500.0, 1000.0, 2000.0, 2500.0, 5000.0, 10000.0, 25000.0, 50000.0, 100000.0)
  val step = steps.firstOrNull { it * 4 >= rawMax } ?: (ceil(rawMax / 40000.0) * 10000.0)
  return ceil(rawMax / step) * step
}

@Composable
fun MonthlyBarComparisonChart(
  data: List<MonthlyFinancialPoint>,
  includePending: Boolean,
  modifier: Modifier = Modifier
) {
  val revenueColor = EmeraldOk
  val expenseColor = RubyCrit
  val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
  val axisTextColor = MaterialTheme.colorScheme.onSurfaceVariant
  val highlightColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)

  var selectedIndex by remember(data) {
    mutableIntStateOf(data.lastIndex.coerceAtLeast(0))
  }
  var animTarget by remember(data, includePending) { mutableFloatStateOf(0f) }
  LaunchedEffect(data, includePending) {
    animTarget = 1f
  }
  val progress by animateFloatAsState(
    targetValue = animTarget,
    animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
    label = "bar_progress"
  )

  val textMeasurer = rememberTextMeasurer()
  val maxVal = remember(data, includePending) {
    val peak = data.maxOfOrNull { max(it.revenue(includePending), it.expense(includePending)) } ?: 0.0
    niceAxisMax(peak)
  }

  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
    // Legend row
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        ChartLegendDot(color = revenueColor, label = if (includePending) "Receitas (Total)" else "Receitas (Pagas)")
        ChartLegendDot(color = expenseColor, label = if (includePending) "Despesas (Total)" else "Despesas (Pagas)")
      }
      Text(
        text = "Toque no mês",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
    }

    // Tooltip card for selected month
    if (data.isNotEmpty()) {
      val safeIdx = selectedIndex.coerceIn(0, data.lastIndex)
      val point = data[safeIdx]
      val rev = point.revenue(includePending)
      val exp = point.expense(includePending)
      val bal = rev - exp
      val margin = if (rev > 0) ((bal / rev) * 100.0) else 0.0

      AnimatedContent(
        targetState = point,
        transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(120)) },
        label = "month_tooltip"
      ) { sel ->
        val sRev = sel.revenue(includePending)
        val sExp = sel.expense(includePending)
        val sBal = sRev - sExp
        val sMargin = if (sRev > 0) ((sBal / sRev) * 100.0) else 0.0
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(
                text = sel.fullLabel,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
              )
              Text(
                text = if (sRev > 0) "Margem: ${String.format(chartsPtBrLocale, "%.1f", sMargin)}%" else "Sem receitas no mês",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
              Column(horizontalAlignment = Alignment.End) {
                Text("Receita", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(Formatters.brl(sRev), style = MaterialTheme.typography.labelMedium, color = revenueColor, fontWeight = FontWeight.Bold)
              }
              Column(horizontalAlignment = Alignment.End) {
                Text("Despesa", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(Formatters.brl(sExp), style = MaterialTheme.typography.labelMedium, color = expenseColor, fontWeight = FontWeight.Bold)
              }
              Column(horizontalAlignment = Alignment.End) {
                Text("Saldo", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                  Formatters.brl(sBal),
                  style = MaterialTheme.typography.labelMedium,
                  color = if (sBal >= 0) revenueColor else expenseColor,
                  fontWeight = FontWeight.ExtraBold
                )
              }
            }
          }
        }
      }
    }

    // Canvas chart
    Canvas(
      modifier = Modifier
        .fillMaxWidth()
        .height(220.dp)
        .pointerInput(data) {
          detectTapGestures { tapOffset ->
            if (data.isEmpty()) return@detectTapGestures
            val leftPad = 44.dp.toPx()
            val chartWidth = (size.width - leftPad - 8.dp.toPx()).coerceAtLeast(1f)
            val slotWidth = chartWidth / data.size
            val idx = ((tapOffset.x - leftPad) / slotWidth).toInt().coerceIn(0, data.lastIndex)
            selectedIndex = idx
          }
        }
    ) {
      if (data.isEmpty()) return@Canvas

      val leftPad = 44.dp.toPx()
      val rightPad = 8.dp.toPx()
      val topPad = 10.dp.toPx()
      val bottomPad = 28.dp.toPx()
      val chartW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
      val chartH = (size.height - topPad - bottomPad).coerceAtLeast(1f)
      val baselineY = topPad + chartH

      val axisStyle = TextStyle(color = axisTextColor, fontSize = 10.sp, fontWeight = FontWeight.Medium)
      val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)

      // 4 horizontal grid steps
      val gridSteps = 4
      for (i in 0..gridSteps) {
        val ratio = i.toFloat() / gridSteps
        val y = baselineY - ratio * chartH
        drawLine(
          color = gridColor,
          start = Offset(leftPad, y),
          end = Offset(size.width - rightPad, y),
          strokeWidth = if (i == 0) 1.5.dp.toPx() else 1.dp.toPx(),
          pathEffect = if (i == 0) null else dashEffect
        )
        val labelValue = maxVal * ratio
        val measured = textMeasurer.measure(formatCompactBrl(labelValue), style = axisStyle)
        drawText(
          textLayoutResult = measured,
          topLeft = Offset(leftPad - measured.size.width - 6.dp.toPx(), y - measured.size.height / 2f)
        )
      }

      val slotW = chartW / data.size
      val groupW = min(slotW * 0.72f, 46.dp.toPx())
      val gapBetweenBars = max(2.dp.toPx(), groupW * 0.12f)
      val barW = ((groupW - gapBetweenBars) / 2f).coerceAtLeast(4.dp.toPx())

      val safeSelected = selectedIndex.coerceIn(0, data.lastIndex)

      data.forEachIndexed { idx, point ->
        val slotLeft = leftPad + idx * slotW
        val slotCenter = slotLeft + slotW / 2f

        // Selected column band
        if (idx == safeSelected) {
          drawRoundRect(
            color = highlightColor,
            topLeft = Offset(slotLeft + 2.dp.toPx(), topPad - 4.dp.toPx()),
            size = Size((slotW - 4.dp.toPx()).coerceAtLeast(4f), chartH + 8.dp.toPx()),
            cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
          )
        }

        val revVal = point.revenue(includePending)
        val expVal = point.expense(includePending)
        val revH = ((revVal / maxVal).toFloat().coerceIn(0f, 1f)) * chartH * progress
        val expH = ((expVal / maxVal).toFloat().coerceIn(0f, 1f)) * chartH * progress

        val revX = slotCenter - gapBetweenBars / 2f - barW
        val expX = slotCenter + gapBetweenBars / 2f
        val barCorner = CornerRadius(4.dp.toPx(), 4.dp.toPx())

        if (revH > 1f) {
          drawRoundRect(
            brush = Brush.verticalGradient(
              colors = listOf(revenueColor, revenueColor.copy(alpha = 0.72f)),
              startY = baselineY - revH,
              endY = baselineY
            ),
            topLeft = Offset(revX, baselineY - revH),
            size = Size(barW, revH),
            cornerRadius = barCorner
          )
        }
        if (expH > 1f) {
          drawRoundRect(
            brush = Brush.verticalGradient(
              colors = listOf(expenseColor, expenseColor.copy(alpha = 0.72f)),
              startY = baselineY - expH,
              endY = baselineY
            ),
            topLeft = Offset(expX, baselineY - expH),
            size = Size(barW, expH),
            cornerRadius = barCorner
          )
        }

        // Month X-axis label
        val labelStyle = TextStyle(
          color = if (idx == safeSelected) axisTextColor.copy(alpha = 1f) else axisTextColor.copy(alpha = 0.78f),
          fontSize = if (data.size > 8) 8.5.sp else 10.sp,
          fontWeight = if (idx == safeSelected) FontWeight.Bold else FontWeight.Normal
        )
        val measuredMonth = textMeasurer.measure(point.shortLabel, style = labelStyle)
        drawText(
          textLayoutResult = measuredMonth,
          topLeft = Offset(slotCenter - measuredMonth.size.width / 2f, baselineY + 8.dp.toPx())
        )
      }
    }
  }
}

@Composable
fun CashFlowAreaChart(
  data: List<MonthlyFinancialPoint>,
  includePending: Boolean,
  modifier: Modifier = Modifier
) {
  val positiveColor = SteelBlue
  val negativeColor = RubyCrit
  val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
  val axisTextColor = MaterialTheme.colorScheme.onSurfaceVariant
  val surfaceBg = MaterialTheme.colorScheme.surface

  val cumulativeSeries = remember(data, includePending) {
    var running = 0.0
    data.map { point ->
      val net = point.balance(includePending)
      running += net
      Triple(point, net, running)
    }
  }

  var selectedIndex by remember(cumulativeSeries) {
    mutableIntStateOf(cumulativeSeries.lastIndex.coerceAtLeast(0))
  }
  var animTarget by remember(cumulativeSeries) { mutableFloatStateOf(0f) }
  LaunchedEffect(cumulativeSeries) { animTarget = 1f }
  val progress by animateFloatAsState(
    targetValue = animTarget,
    animationSpec = tween(durationMillis = 560, easing = FastOutSlowInEasing),
    label = "area_progress"
  )

  val textMeasurer = rememberTextMeasurer()

  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
    if (cumulativeSeries.isNotEmpty()) {
      val sel = cumulativeSeries[selectedIndex.coerceIn(0, cumulativeSeries.lastIndex)]
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        ChartLegendDot(color = positiveColor, label = "Saldo Acumulado")
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = (if (sel.third >= 0) positiveColor else negativeColor).copy(alpha = 0.12f)
        ) {
          Text(
            text = "${sel.first.fullLabel}: ${Formatters.brl(sel.third)}",
            style = MaterialTheme.typography.labelMedium,
            color = if (sel.third >= 0) positiveColor else negativeColor,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
          )
        }
      }
    }

    Canvas(
      modifier = Modifier
        .fillMaxWidth()
        .height(176.dp)
        .pointerInput(cumulativeSeries) {
          detectTapGestures { tapOffset ->
            if (cumulativeSeries.isEmpty()) return@detectTapGestures
            val leftPad = 46.dp.toPx()
            val chartW = (size.width - leftPad - 12.dp.toPx()).coerceAtLeast(1f)
            val stepX = if (cumulativeSeries.size <= 1) chartW else chartW / (cumulativeSeries.size - 1)
            val idx = if (cumulativeSeries.size <= 1) 0
            else (((tapOffset.x - leftPad) / stepX) + 0.5f).toInt().coerceIn(0, cumulativeSeries.lastIndex)
            selectedIndex = idx
          }
        }
    ) {
      if (cumulativeSeries.isEmpty()) return@Canvas

      val leftPad = 46.dp.toPx()
      val rightPad = 12.dp.toPx()
      val topPad = 12.dp.toPx()
      val bottomPad = 26.dp.toPx()
      val chartW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
      val chartH = (size.height - topPad - bottomPad).coerceAtLeast(1f)

      val values = cumulativeSeries.map { it.third }
      val rawMin = min(0.0, values.minOrNull() ?: 0.0)
      val rawMax = max(0.0, values.maxOrNull() ?: 0.0)
      val span = (rawMax - rawMin).let { if (it <= 0.0) 1000.0 else it }
      val paddedMin = if (rawMin < 0.0) rawMin - span * 0.12 else 0.0
      val paddedMax = rawMax + span * 0.15
      val range = (paddedMax - paddedMin).coerceAtLeast(1.0)

      fun yFor(v: Double): Float = topPad + (1f - ((v - paddedMin) / range).toFloat()) * chartH

      val axisStyle = TextStyle(color = axisTextColor, fontSize = 10.sp)
      val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)

      for (i in 0..3) {
        val ratio = i / 3.0
        val v = paddedMin + (paddedMax - paddedMin) * ratio
        val y = yFor(v)
        drawLine(
          color = gridColor,
          start = Offset(leftPad, y),
          end = Offset(size.width - rightPad, y),
          strokeWidth = 1.dp.toPx(),
          pathEffect = dashEffect
        )
        val label = textMeasurer.measure(formatCompactBrl(v), style = axisStyle)
        drawText(
          textLayoutResult = label,
          topLeft = Offset(leftPad - label.size.width - 6.dp.toPx(), y - label.size.height / 2f)
        )
      }

      // Zero baseline
      val zeroY = yFor(0.0)
      drawLine(
        color = axisTextColor.copy(alpha = 0.4f),
        start = Offset(leftPad, zeroY),
        end = Offset(size.width - rightPad, zeroY),
        strokeWidth = 1.2.dp.toPx()
      )

      val points = cumulativeSeries.mapIndexed { idx, item ->
        val x = if (cumulativeSeries.size == 1) leftPad + chartW / 2f
        else leftPad + (idx.toFloat() / (cumulativeSeries.size - 1)) * chartW
        val targetY = yFor(item.third)
        val animatedY = zeroY + (targetY - zeroY) * progress
        Offset(x, animatedY)
      }

      val linePath = Path()
      val fillPath = Path()

      if (points.isNotEmpty()) {
        linePath.moveTo(points.first().x, points.first().y)
        fillPath.moveTo(points.first().x, zeroY)
        fillPath.lineTo(points.first().x, points.first().y)

        for (i in 0 until points.lastIndex) {
          val p0 = points[i]
          val p1 = points[i + 1]
          val cx = (p0.x + p1.x) / 2f
          linePath.cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
          fillPath.cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
        }

        fillPath.lineTo(points.last().x, zeroY)
        fillPath.close()

        val lastIsPositive = cumulativeSeries.last().third >= 0.0
        val mainColor = if (lastIsPositive) positiveColor else negativeColor

        drawPath(
          path = fillPath,
          brush = Brush.verticalGradient(
            colors = listOf(mainColor.copy(alpha = 0.28f), mainColor.copy(alpha = 0.02f)),
            startY = topPad,
            endY = topPad + chartH
          )
        )
        drawPath(
          path = linePath,
          color = mainColor,
          style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        val safeIdx = selectedIndex.coerceIn(0, points.lastIndex)
        points.forEachIndexed { idx, pt ->
          val dotColor = if (cumulativeSeries[idx].third >= 0.0) positiveColor else negativeColor
          val isSel = idx == safeIdx
          if (isSel) {
            drawLine(
              color = dotColor.copy(alpha = 0.35f),
              start = Offset(pt.x, topPad),
              end = Offset(pt.x, topPad + chartH),
              strokeWidth = 1.2.dp.toPx(),
              pathEffect = dashEffect
            )
            drawCircle(color = dotColor.copy(alpha = 0.22f), radius = 10.dp.toPx(), center = pt)
          }
          drawCircle(color = surfaceBg, radius = if (isSel) 5.5.dp.toPx() else 3.8.dp.toPx(), center = pt)
          drawCircle(color = dotColor, radius = if (isSel) 4.dp.toPx() else 2.5.dp.toPx(), center = pt)

          val lblStyle = TextStyle(
            color = if (isSel) axisTextColor else axisTextColor.copy(alpha = 0.72f),
            fontSize = if (points.size > 8) 8.5.sp else 9.5.sp,
            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal
          )
          val measuredLbl = textMeasurer.measure(cumulativeSeries[idx].first.shortLabel, style = lblStyle)
          drawText(
            textLayoutResult = measuredLbl,
            topLeft = Offset(pt.x - measuredLbl.size.width / 2f, topPad + chartH + 6.dp.toPx())
          )
        }
      }
    }
  }
}

@Composable
fun CategoryDonutChart(
  slices: List<CategorySlice>,
  centerTitle: String,
  modifier: Modifier = Modifier
) {
  val total = remember(slices) { slices.sumOf { it.amount } }
  var selectedIdx by remember(slices) { mutableIntStateOf(-1) }
  var animTarget by remember(slices) { mutableFloatStateOf(0f) }
  LaunchedEffect(slices) { animTarget = 1f }
  val sweepProgress by animateFloatAsState(
    targetValue = animTarget,
    animationSpec = tween(durationMillis = 560, easing = FastOutSlowInEasing),
    label = "donut_progress"
  )

  if (slices.isEmpty() || total <= 0.0) {
    Text(
      text = "Sem lançamentos registrados para esta categoria no período.",
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.padding(vertical = 12.dp)
    )
    return
  }

  val activeSlice = slices.getOrNull(selectedIdx)
  val trackBg = MaterialTheme.colorScheme.surfaceContainerHighest

  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
    Box(
      modifier = Modifier.fillMaxWidth(),
      contentAlignment = Alignment.Center
    ) {
      Canvas(
        modifier = Modifier
          .size(188.dp)
          .pointerInput(slices) {
            detectTapGestures { offset ->
              val cx = size.width / 2f
              val cy = size.height / 2f
              val dx = offset.x - cx
              val dy = offset.y - cy
              val dist = hypot(dx, dy)
              if (dist < size.width * 0.22f || dist > size.width * 0.52f) {
                selectedIdx = -1
                return@detectTapGestures
              }
              var angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat() + 90f
              if (angle < 0f) angle += 360f
              var acc = 0f
              val hit = slices.indexOfFirst { s ->
                val sweep = ((s.amount / total) * 360.0).toFloat()
                val matches = angle >= acc && angle <= acc + sweep
                acc += sweep
                matches
              }
              selectedIdx = if (hit == selectedIdx) -1 else hit
            }
          }
      ) {
        val strokeBase = 26.dp.toPx()
        val inset = strokeBase / 2f + 6.dp.toPx()
        val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)

        drawArc(
          color = trackBg.copy(alpha = 0.45f),
          startAngle = 0f,
          sweepAngle = 360f,
          useCenter = false,
          topLeft = Offset(inset, inset),
          size = arcSize,
          style = Stroke(width = strokeBase, cap = StrokeCap.Butt)
        )

        var startAngle = -90f
        val gap = if (slices.size > 1) 2.2f else 0f
        slices.forEachIndexed { idx, slice ->
          val fullSweep = ((slice.amount / total) * 360.0).toFloat() * sweepProgress
          val drawSweep = (fullSweep - gap).coerceAtLeast(0.8f)
          val isSelected = idx == selectedIdx
          val alpha = if (selectedIdx == -1 || isSelected) 1f else 0.35f
          drawArc(
            color = slice.color.copy(alpha = alpha),
            startAngle = startAngle + gap / 2f,
            sweepAngle = drawSweep,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = arcSize,
            style = Stroke(
              width = if (isSelected) strokeBase + 6.dp.toPx() else strokeBase,
              cap = StrokeCap.Butt
            )
          )
          startAngle += fullSweep
        }
      }

      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
          text = activeSlice?.label ?: centerTitle,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.padding(horizontal = 24.dp)
        )
        Text(
          text = Formatters.brl(activeSlice?.amount ?: total),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.ExtraBold,
          color = activeSlice?.color ?: MaterialTheme.colorScheme.onSurface
        )
        Text(
          text = if (activeSlice != null) "${String.format(chartsPtBrLocale, "%.1f", activeSlice.percent)}%"
          else "${slices.size} categoria(s)",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
    }

    // Legend rows with proportional bar
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      slices.forEachIndexed { idx, slice ->
        val isSelected = idx == selectedIdx
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(if (isSelected) slice.color.copy(alpha = 0.12f) else Color.Transparent)
            .clickable { selectedIdx = if (isSelected) -1 else idx }
            .padding(horizontal = 6.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Box(
            modifier = Modifier
              .size(10.dp)
              .background(slice.color, CircleShape)
          )
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text(
                text = slice.label,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
              )
              Spacer(Modifier.width(8.dp))
              Text(
                text = "${Formatters.brl(slice.amount)} (${String.format(chartsPtBrLocale, "%.0f", slice.percent)}%)",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
              )
            }
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(99.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            ) {
              Box(
                modifier = Modifier
                  .fillMaxWidth((slice.percent / 100.0).toFloat().coerceIn(0.02f, 1f) * sweepProgress)
                  .height(6.dp)
                  .clip(RoundedCornerShape(99.dp))
                  .background(slice.color)
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun PaymentMethodBreakdownCard(
  items: List<PaymentBreakdownItem>,
  modifier: Modifier = Modifier
) {
  Card(
    modifier = modifier.fillMaxWidth(),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Text("Recebimentos por Forma de Pagamento", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
      if (items.isEmpty()) {
        Text(
          "Nenhuma receita registrada no período selecionado.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      } else {
        items.forEach { item ->
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text(
                "${item.label} (${item.count})",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium
              )
              Text(
                "${Formatters.brl(item.amount)} • ${String.format(chartsPtBrLocale, "%.0f", item.percent)}%",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold
              )
            }
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(99.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            ) {
              Box(
                modifier = Modifier
                  .fillMaxWidth((item.percent / 100.0).toFloat().coerceIn(0.03f, 1f))
                  .height(8.dp)
                  .clip(RoundedCornerShape(99.dp))
                  .background(item.color)
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ChartLegendDot(color: Color, label: String) {
  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
    Box(
      modifier = Modifier
        .size(9.dp)
        .background(color, CircleShape)
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 1
    )
  }
}
