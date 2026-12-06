package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BorderLight
import com.example.ui.theme.CanvasWhite
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MintContainer
import com.example.ui.theme.NeutralChipSurface
import com.example.ui.theme.TerracottaContainer
import com.example.ui.theme.TerracottaRed
import com.example.ui.viewmodel.CashierPerformanceStat
import com.example.ui.viewmodel.SalesTrendPoint
import com.example.util.CurrencyFormatter

@Composable
fun SalesTrendCard(
    points: List<SalesTrendPoint>,
    periodLabel: String,
    isSingleDay: Boolean,
    modifier: Modifier = Modifier,
    isCompact: Boolean = false
) {
    val peakPoint = points.maxByOrNull { it.omzet }
    val maxOmzet = (peakPoint?.omzet ?: 0L).coerceAtLeast(1L)
    val totalOmzetTrend = points.sumOf { it.omzet }
    val hasSales = points.any { it.omzet > 0L }

    Card(
        shape = RoundedCornerShape(if (isCompact) 15.dp else 20.dp),
        colors = CardDefaults.cardColors(containerColor = CanvasWhite),
        border = BorderStroke(1.dp, BorderLight),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("sales_trend_card")
    ) {
        Column(
            modifier = Modifier.padding(if (isCompact) 12.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(if (isCompact) 22.dp else 28.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(EmeraldPrimary)
                    )
                    Column {
                        Text(
                            text = "Pergerakan Omzet",
                            fontSize = if (isCompact) 13.5.sp else 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = InkDark
                        )
                        Text(
                            text = if (isSingleDay) "Distribusi per jam • $periodLabel" else "Distribusi harian • $periodLabel",
                            fontSize = if (isCompact) 10.5.sp else 11.sp,
                            color = InkMuted
                        )
                    }
                }

                if (hasSales && peakPoint != null) {
                    Surface(
                        color = MintContainer,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.25f))
                    ) {
                        Row(
                            modifier = Modifier.padding(
                                horizontal = if (isCompact) 8.dp else 9.dp,
                                vertical = if (isCompact) 4.dp else 5.dp
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ShowChart,
                                contentDescription = null,
                                tint = EmeraldDeep,
                                modifier = Modifier.size(if (isCompact) 12.dp else 13.dp)
                            )
                            Text(
                                text = "Puncak ${if (isSingleDay) "${peakPoint.label}:00" else peakPoint.label}",
                                fontSize = if (isCompact) 10.5.sp else 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldDeep
                            )
                        }
                    }
                }
            }

            if (points.isEmpty() || !hasSales) {
                Surface(
                    shape = RoundedCornerShape(if (isCompact) 11.dp else 14.dp),
                    color = NeutralChipSurface.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (isCompact) 80.dp else 104.dp)
                            .padding(if (isCompact) 12.dp else 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Belum ada transaksi penjualan untuk ditampilkan pada grafik.",
                            fontSize = if (isCompact) 11.5.sp else 12.sp,
                            color = InkMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                val primaryColor = EmeraldPrimary
                val deepColor = EmeraldDeep
                val areaTop = EmeraldPrimary.copy(alpha = 0.26f)
                val areaBottom = EmeraldPrimary.copy(alpha = 0.02f)
                val barIdle = EmeraldPrimary.copy(alpha = 0.14f)
                val barPeak = EmeraldPrimary.copy(alpha = 0.34f)
                val gridColor = BorderLight

                Surface(
                    shape = RoundedCornerShape(if (isCompact) 11.dp else 14.dp),
                    color = NeutralChipSurface.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, BorderLight.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(
                            horizontal = if (isCompact) 8.dp else 10.dp,
                            vertical = if (isCompact) 7.dp else 10.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(if (isCompact) 4.dp else 6.dp)
                    ) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(min = 1.dp)
                                .height((if (isCompact) 116.dp else 154.dp).coerceAtLeast(1.dp))
                                .heightIn(min = 1.dp)
                        ) {
                            val w = size.width
                            val h = size.height
                            if (w <= 0f || h <= 0f || points.isEmpty()) return@Canvas

                            val topPad = 12.dp.toPx().coerceAtMost(h * 0.25f)
                            val bottomPad = 6.dp.toPx().coerceAtMost(h * 0.25f)
                            val chartH = (h - topPad - bottomPad).coerceAtLeast(1f)
                            val baseY = topPad + chartH

                            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                            listOf(0f, 0.5f, 1f).forEach { frac ->
                                val y = topPad + chartH * frac
                                drawLine(
                                    color = gridColor,
                                    start = Offset(0f, y),
                                    end = Offset(w, y),
                                    strokeWidth = 1.dp.toPx(),
                                    pathEffect = if (frac < 1f) dashEffect else null
                                )
                            }

                            val n = points.size.coerceAtLeast(1)
                            val stepX = (if (n > 1) w / n else w).coerceAtLeast(1f)
                            val minBarW = 4.dp.toPx().coerceAtMost(stepX)
                            val maxBarW = 18.dp.toPx().coerceAtLeast(minBarW)
                            val barW = (stepX * 0.44f).coerceIn(minBarW, maxBarW)
                            val linePath = Path()
                            val areaPath = Path()
                            val nodePoints = mutableListOf<Pair<Offset, Boolean>>()

                            points.forEachIndexed { idx, pt ->
                                val cx = stepX * idx + stepX / 2f
                                val ratio = (pt.omzet.toFloat() / maxOmzet.toFloat()).coerceIn(0f, 1f)
                                val barH = chartH * ratio
                                val topY = topPad + (chartH - barH)
                                val isPeak = pt == peakPoint && pt.omzet > 0L

                                if (pt.omzet > 0L) {
                                    drawRoundRect(
                                        color = if (isPeak) barPeak else barIdle,
                                        topLeft = Offset(cx - barW / 2f, topY),
                                        size = Size(barW, barH.coerceAtLeast(3.dp.toPx())),
                                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                                    )
                                }

                                val nodePos = Offset(cx, topY)
                                if (idx == 0) {
                                    linePath.moveTo(nodePos.x, nodePos.y)
                                    areaPath.moveTo(nodePos.x, baseY)
                                    areaPath.lineTo(nodePos.x, nodePos.y)
                                } else {
                                    val prevPos = nodePoints[idx - 1].first
                                    val midX = (prevPos.x + nodePos.x) / 2f
                                    linePath.cubicTo(midX, prevPos.y, midX, nodePos.y, nodePos.x, nodePos.y)
                                    areaPath.cubicTo(midX, prevPos.y, midX, nodePos.y, nodePos.x, nodePos.y)
                                }
                                if (idx == points.lastIndex) {
                                    areaPath.lineTo(nodePos.x, baseY)
                                    areaPath.close()
                                }
                                nodePoints += nodePos to isPeak
                            }

                            if (points.size > 1 && baseY > topPad) {
                                drawPath(
                                    path = areaPath,
                                    brush = Brush.verticalGradient(
                                        colors = listOf(areaTop, areaBottom),
                                        startY = topPad,
                                        endY = baseY
                                    )
                                )
                                drawPath(
                                    path = linePath,
                                    color = primaryColor,
                                    style = Stroke(
                                        width = 2.4.dp.toPx(),
                                        cap = StrokeCap.Round,
                                        join = StrokeJoin.Round
                                    )
                                )
                            }

                            nodePoints.forEachIndexed { idx, (pos, isPeak) ->
                                if (points[idx].omzet > 0L || isPeak) {
                                    if (isPeak) {
                                        drawCircle(
                                            color = deepColor.copy(alpha = 0.22f),
                                            radius = 9.dp.toPx(),
                                            center = pos
                                        )
                                    }
                                    val r = if (isPeak) 5.dp.toPx() else 3.2.dp.toPx()
                                    drawCircle(color = if (isPeak) deepColor else primaryColor, radius = r, center = pos)
                                    drawCircle(color = Color.White, radius = r * 0.45f, center = pos)
                                }
                            }
                        }

                        val maxLabels = 7
                        val stepLabel = ((points.size - 1) / (maxLabels - 1).coerceAtLeast(1)).coerceAtLeast(1)
                        val visibleIndices = points.indices.filter { it == 0 || it == points.lastIndex || it % stepLabel == 0 }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            visibleIndices.forEach { idx ->
                                Text(
                                    text = if (isSingleDay) "${points[idx].label}:00" else points[idx].label,
                                    fontSize = 10.sp,
                                    fontWeight = if (points[idx] == peakPoint) FontWeight.Bold else FontWeight.Normal,
                                    color = if (points[idx] == peakPoint) EmeraldDeep else InkMuted,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                if (peakPoint != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MintContainer.copy(alpha = 0.55f),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(
                                    horizontal = 10.dp,
                                    vertical = if (isCompact) 6.dp else 8.dp
                                )
                            ) {
                                Text("Omzet Puncak", fontSize = 10.sp, color = InkMuted)
                                Text(
                                    text = CurrencyFormatter.formatRupiah(peakPoint.omzet),
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = if (isCompact) 11.5.sp else 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldDeep,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = NeutralChipSurface,
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(
                                    horizontal = 10.dp,
                                    vertical = if (isCompact) 6.dp else 8.dp
                                )
                            ) {
                                Text("Aktivitas Puncak", fontSize = 10.sp, color = InkMuted)
                                Text(
                                    text = "${peakPoint.transaksiCount} transaksi",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = if (isCompact) 11.5.sp else 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = InkDark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PerformaKasirCard(
    stats: List<CashierPerformanceStat>,
    modifier: Modifier = Modifier,
    isCompact: Boolean = false
) {
    val totalAllOmzet = stats.sumOf { it.totalOmzet }.coerceAtLeast(1L)

    Card(
        shape = RoundedCornerShape(if (isCompact) 15.dp else 20.dp),
        colors = CardDefaults.cardColors(containerColor = CanvasWhite),
        border = BorderStroke(1.dp, BorderLight),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("performa_kasir_card")
    ) {
        Column(
            modifier = Modifier.padding(if (isCompact) 12.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(if (isCompact) 20.dp else 24.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(EmeraldPrimary)
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Badge,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(if (isCompact) 16.dp else 18.dp)
                        )
                        Text(
                            text = "Kontribusi Kasir",
                            fontSize = if (isCompact) 13.5.sp else 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = InkDark
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = NeutralChipSurface
                ) {
                    Text(
                        text = "${stats.size} kasir",
                        fontSize = if (isCompact) 10.5.sp else 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = InkMuted,
                        modifier = Modifier.padding(
                            horizontal = if (isCompact) 8.dp else 9.dp,
                            vertical = if (isCompact) 3.dp else 4.dp
                        )
                    )
                }
            }

            if (stats.isEmpty()) {
                Text(
                    text = "Belum ada data transaksi per kasir pada periode ini.",
                    fontSize = if (isCompact) 12.sp else 13.sp,
                    color = InkMuted
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(if (isCompact) 7.dp else 10.dp)) {
                    stats.forEachIndexed { idx, stat ->
                        val shareFraction = (stat.totalOmzet.toFloat() / totalAllOmzet.toFloat()).coerceIn(0f, 1f)
                        val sharePercent = (shareFraction * 100f).toInt()
                        Surface(
                            shape = RoundedCornerShape(if (isCompact) 11.dp else 14.dp),
                            color = if (idx == 0) MintContainer.copy(alpha = 0.35f) else NeutralChipSurface.copy(alpha = 0.55f),
                            border = BorderStroke(
                                1.dp,
                                if (idx == 0) EmeraldPrimary.copy(alpha = 0.25f) else BorderLight.copy(alpha = 0.7f)
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(if (isCompact) 9.dp else 12.dp),
                                verticalArrangement = Arrangement.spacedBy(if (isCompact) 5.dp else 7.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(if (isCompact) 24.dp else 28.dp)
                                            .clip(CircleShape)
                                            .background(if (idx == 0) EmeraldPrimary else NeutralChipSurface),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${idx + 1}",
                                            fontSize = if (isCompact) 11.sp else 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (idx == 0) Color.White else InkMuted
                                        )
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = stat.namaKasir,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = if (isCompact) 12.5.sp else 14.sp,
                                                color = InkDark,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (stat.voidCount > 0) {
                                                Surface(
                                                    color = TerracottaContainer,
                                                    shape = RoundedCornerShape(50)
                                                ) {
                                                    Text(
                                                        text = "${stat.voidCount} void",
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = TerracottaRed,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = "${stat.transaksiCount} transaksi • Rata-rata ${CurrencyFormatter.formatRupiah(stat.avgTicket)}",
                                            fontSize = if (isCompact) 10.5.sp else 11.sp,
                                            color = InkMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = CurrencyFormatter.formatRupiah(stat.totalOmzet),
                                            fontFamily = JetBrainsMonoFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = if (isCompact) 12.5.sp else 13.sp,
                                            color = EmeraldDeep
                                        )
                                        Text(
                                            text = "$sharePercent% porsi",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = InkMuted
                                        )
                                    }
                                }

                                LinearProgressIndicator(
                                    progress = { shareFraction },
                                    color = if (idx == 0) EmeraldPrimary else EmeraldDeep.copy(alpha = 0.65f),
                                    trackColor = CanvasWhite,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(if (isCompact) 5.dp else 6.dp)
                                        .clip(RoundedCornerShape(50))
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
