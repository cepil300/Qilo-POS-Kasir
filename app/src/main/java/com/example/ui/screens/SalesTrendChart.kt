package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
    modifier: Modifier = Modifier
) {
    val peakPoint = points.maxByOrNull { it.omzet }
    val maxOmzet = (peakPoint?.omzet ?: 0L).coerceAtLeast(1L)
    val hasSales = points.any { it.omzet > 0L }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = CanvasWhite),
        border = BorderStroke(1.dp, BorderLight),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("sales_trend_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MintContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ShowChart,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Grafik Tren Penjualan",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = InkDark
                        )
                        Text(
                            text = if (isSingleDay) "Per jam • $periodLabel" else "Per hari • $periodLabel",
                            fontSize = 11.sp,
                            color = InkMuted
                        )
                    }
                }

                if (hasSales && peakPoint != null) {
                    Surface(
                        color = MintContainer,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = "Puncak ${if (isSingleDay) "${peakPoint.label}:00" else peakPoint.label}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldDeep,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (points.isEmpty() || !hasSales) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Belum ada transaksi penjualan untuk ditampilkan pada grafik.",
                        fontSize = 12.sp,
                        color = InkMuted,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                val primaryColor = EmeraldPrimary
                val barFill = EmeraldPrimary.copy(alpha = 0.22f)
                val barPeakFill = EmeraldPrimary.copy(alpha = 0.42f)
                val gridColor = BorderLight

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                ) {
                    val w = size.width
                    val h = size.height
                    val topPad = 10.dp.toPx()
                    val bottomPad = 6.dp.toPx()
                    val chartH = (h - topPad - bottomPad).coerceAtLeast(1f)

                    // Horizontal dashed grid lines
                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                    listOf(0f, 0.5f, 1f).forEach { frac ->
                        val y = topPad + chartH * frac
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, y),
                            end = Offset(w, y),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = dashEffect
                        )
                    }

                    val n = points.size
                    val stepX = if (n > 1) w / n else w
                    val barW = (stepX * 0.52f).coerceIn(4.dp.toPx(), 24.dp.toPx())
                    val linePath = Path()
                    val nodePoints = mutableListOf<Pair<Offset, Boolean>>()

                    points.forEachIndexed { idx, pt ->
                        val cx = stepX * idx + stepX / 2f
                        val ratio = (pt.omzet.toFloat() / maxOmzet.toFloat()).coerceIn(0f, 1f)
                        val barH = chartH * ratio
                        val topY = topPad + (chartH - barH)
                        val isPeak = pt == peakPoint && pt.omzet > 0L

                        if (pt.omzet > 0L) {
                            drawRoundRect(
                                color = if (isPeak) barPeakFill else barFill,
                                topLeft = Offset(cx - barW / 2f, topY),
                                size = Size(barW, barH.coerceAtLeast(3.dp.toPx())),
                                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                            )
                        }

                        val nodePos = Offset(cx, topY)
                        if (idx == 0) {
                            linePath.moveTo(nodePos.x, nodePos.y)
                        } else {
                            linePath.lineTo(nodePos.x, nodePos.y)
                        }
                        nodePoints += nodePos to isPeak
                    }

                    drawPath(
                        path = linePath,
                        color = primaryColor,
                        style = Stroke(
                            width = 2.2.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )

                    nodePoints.forEachIndexed { idx, (pos, isPeak) ->
                        if (points[idx].omzet > 0L || isPeak) {
                            val r = if (isPeak) 5.dp.toPx() else 3.2.dp.toPx()
                            drawCircle(color = primaryColor, radius = r, center = pos)
                            drawCircle(color = Color.White, radius = r * 0.45f, center = pos)
                        }
                    }
                }

                // Sample X-axis labels cleanly so they don't crowd on small screens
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
                            color = InkMuted,
                            maxLines = 1
                        )
                    }
                }

                if (peakPoint != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Omzet puncak: ${CurrencyFormatter.formatRupiah(peakPoint.omzet)}",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldDeep
                        )
                        Text(
                            text = "${peakPoint.transaksiCount} transaksi pada puncak",
                            fontSize = 11.sp,
                            color = InkMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PerformaKasirCard(
    stats: List<CashierPerformanceStat>,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = CanvasWhite),
        border = BorderStroke(1.dp, BorderLight),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("performa_kasir_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MintContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Badge,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = "Performa Kasir",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = InkDark
                    )
                }
                Text(
                    text = "${stats.size} kasir",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = InkMuted
                )
            }

            if (stats.isEmpty()) {
                Text(
                    text = "Belum ada data transaksi per kasir pada periode ini.",
                    fontSize = 13.sp,
                    color = InkMuted
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    stats.forEachIndexed { idx, stat ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (idx == 0) MintContainer else NeutralChipSurface),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "#${idx + 1}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (idx == 0) EmeraldDeep else InkMuted
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = stat.namaKasir,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp,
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
                                    fontSize = 12.sp,
                                    color = InkMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Text(
                                text = CurrencyFormatter.formatRupiah(stat.totalOmzet),
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = EmeraldPrimary
                            )
                        }
                        if (idx < stats.lastIndex) {
                            HorizontalDivider(color = BorderLight.copy(alpha = 0.6f))
                        }
                    }
                }
            }
        }
    }
}
