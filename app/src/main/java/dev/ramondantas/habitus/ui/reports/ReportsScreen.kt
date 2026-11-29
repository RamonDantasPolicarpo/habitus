package dev.ramondantas.habitus.ui.reports

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.ramondantas.habitus.domain.HabitReportCalculator
import dev.ramondantas.habitus.domain.HabitReportSummary
import dev.ramondantas.habitus.domain.HeatmapCell
import dev.ramondantas.habitus.domain.HeatmapCellState
import dev.ramondantas.habitus.domain.ReportTimeframe
import dev.ramondantas.habitus.ui.theme.LocalHabitusStrings
import dev.ramondantas.habitus.ui.theme.formatUnit
import dev.ramondantas.habitus.ui.theme.reportTimeframeLabel

private const val HEATMAP_ROWS = 7

@Composable
fun ReportsScreen(
    viewModel: ReportsViewModel,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalHabitusStrings.current
    val timeframe by viewModel.timeframe.collectAsStateWithLifecycle()
    val periodOffset by viewModel.periodOffset.collectAsStateWithLifecycle()
    val reports by viewModel.reports.collectAsStateWithLifecycle()

    val periodLabel = HabitReportCalculator.formatPeriodLabel(
        timeframe = timeframe,
        periodOffset = periodOffset
    )

    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onClose) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = strings.close
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = strings.habitReports,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            TimeframeSegmentedControl(
                selected = timeframe,
                onSelect = viewModel::selectTimeframe
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = periodLabel,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { viewModel.shiftPeriod(-1) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = strings.previousPeriod
                        )
                    }
                    TextButton(
                        onClick = viewModel::jumpToToday,
                        enabled = periodOffset != 0
                    ) {
                        Text(strings.today)
                    }
                    IconButton(onClick = { viewModel.shiftPeriod(1) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = strings.nextPeriod
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (reports.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = strings.noActiveHabits,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(reports, key = { it.habit.id }) { summary ->
                        HabitReportCard(summary = summary)
                    }
                }
            }
        }
    }
}

@Composable
private fun TimeframeSegmentedControl(
    selected: ReportTimeframe,
    onSelect: (ReportTimeframe) -> Unit
) {
    val strings = LocalHabitusStrings.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            ReportTimeframe.entries.forEach { option ->
                val isSelected = option == selected
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(8.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.surface else Color.Transparent,
                    onClick = { onSelect(option) }
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = strings.reportTimeframeLabel(option),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HabitReportCard(summary: HabitReportSummary) {
    val strings = LocalHabitusStrings.current
    val habit = summary.habit
    val habitColor = Color(habit.colorArgb)
    val targetText = strings.formatUnit(habit.unit, habit.targetAmount, habit.customUnitLabel)
    val checkTint = if (habitColor.luminance() > 0.55f) Color(0xFF0F172A) else Color.White

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(habitColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = checkTint,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "${habit.name} - $targetText",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${summary.completionPercent}%",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = habitColor
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            HeatmapGrid(
                cells = summary.cells,
                columns = summary.columns,
                habitColor = habitColor
            )
        }
    }
}

@Composable
private fun HeatmapGrid(
    cells: List<HeatmapCell>,
    columns: Int,
    habitColor: Color
) {
    val isCompact = columns > 12
    val cellSize = if (isCompact) 10.dp else 16.dp
    val gap = if (isCompact) 3.dp else 5.dp
    val cornerRadius = if (isCompact) 2.dp else 4.dp

    val emptyColor = MaterialTheme.colorScheme.surfaceVariant
    val skippedColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
    val failedColor = Color(0xFFEF4444)

    val gridWidth = cellSize * columns + gap * (columns - 1).coerceAtLeast(0)
    val gridHeight = cellSize * HEATMAP_ROWS + gap * (HEATMAP_ROWS - 1)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
    ) {
        Canvas(
            modifier = Modifier
                .width(gridWidth)
                .height(gridHeight)
        ) {
            val cellPx = cellSize.toPx()
            val gapPx = gap.toPx()
            val radiusPx = cornerRadius.toPx()
            val strokePx = 1.2.dp.toPx()

            cells.forEachIndexed { index, cell ->
                val col = index / HEATMAP_ROWS
                val row = index % HEATMAP_ROWS
                val left = col * (cellPx + gapPx)
                val top = row * (cellPx + gapPx)
                val topLeft = Offset(left, top)
                val rectSize = Size(cellPx, cellPx)
                val corner = CornerRadius(radiusPx, radiusPx)

                when (cell.state) {
                    HeatmapCellState.EMPTY -> {
                        drawRoundRect(
                            color = emptyColor,
                            topLeft = topLeft,
                            size = rectSize,
                            cornerRadius = corner
                        )
                    }
                    HeatmapCellState.PARTIAL -> {
                        val alpha = when (cell.level) {
                            1 -> 0.28f
                            2 -> 0.52f
                            else -> 0.76f
                        }
                        drawRoundRect(
                            color = habitColor.copy(alpha = alpha),
                            topLeft = topLeft,
                            size = rectSize,
                            cornerRadius = corner
                        )
                    }
                    HeatmapCellState.COMPLETED -> {
                        drawRoundRect(
                            color = habitColor,
                            topLeft = topLeft,
                            size = rectSize,
                            cornerRadius = corner
                        )
                    }
                    HeatmapCellState.SKIPPED -> {
                        drawRoundRect(
                            color = emptyColor,
                            topLeft = topLeft,
                            size = rectSize,
                            cornerRadius = corner
                        )
                        drawRoundRect(
                            color = skippedColor,
                            topLeft = topLeft,
                            size = rectSize,
                            cornerRadius = corner,
                            style = Stroke(width = strokePx)
                        )
                        val midY = top + cellPx / 2f
                        val inset = cellPx * 0.25f
                        drawLine(
                            color = skippedColor,
                            start = Offset(left + inset, midY),
                            end = Offset(left + cellPx - inset, midY),
                            strokeWidth = strokePx,
                            cap = StrokeCap.Round
                        )
                    }
                    HeatmapCellState.FAILED -> {
                        drawRoundRect(
                            color = failedColor.copy(alpha = 0.22f),
                            topLeft = topLeft,
                            size = rectSize,
                            cornerRadius = corner
                        )
                        val inset = cellPx * 0.28f
                        drawLine(
                            color = failedColor,
                            start = Offset(left + inset, top + inset),
                            end = Offset(left + cellPx - inset, top + cellPx - inset),
                            strokeWidth = strokePx,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = failedColor,
                            start = Offset(left + cellPx - inset, top + inset),
                            end = Offset(left + inset, top + cellPx - inset),
                            strokeWidth = strokePx,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
        }
    }
}
