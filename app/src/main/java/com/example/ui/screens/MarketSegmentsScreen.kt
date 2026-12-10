package com.example.ui.screens

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ProjectMetrics
import com.example.ui.components.FigureExpander
import com.example.ui.components.LineChartPoint
import com.example.ui.components.MetricLineChartCard
import com.example.ui.components.formatDecimal
import com.example.ui.components.formatInt
import com.example.ui.components.formatUsd
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.OnWarningContainerDark
import com.example.ui.theme.OnWarningContainerLight
import com.example.ui.theme.SteelBlue
import com.example.ui.theme.WarningContainerDark
import com.example.ui.theme.WarningContainerLight
import kotlin.math.roundToInt

@Composable
fun MarketSegmentsScreen(
    metrics: ProjectMetrics,
    isWideScreen: Boolean,
    modifier: Modifier = Modifier
) {
    val cl = metrics.clustering
    val isDark = isSystemInDarkTheme()
    val warningBg = if (isDark) WarningContainerDark else WarningContainerLight
    val warningFg = if (isDark) OnWarningContainerDark else OnWarningContainerLight

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 920.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stringResource(R.string.segments_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Chosen k = ${cl.k} by silhouette score (${formatDecimal(cl.silhouette, 3)}). " +
                        "The price is not an input; it is only used to describe each segment.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            val silhouettePoints = cl.byK.map {
                LineChartPoint(
                    xLabel = it.k.toString(),
                    yValue = it.silhouette,
                    highlight = it.k == cl.k
                )
            }
            val inertiaPoints = cl.byK.map {
                LineChartPoint(
                    xLabel = it.k.toString(),
                    yValue = it.inertia,
                    highlight = it.k == cl.k
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 920.dp)
            ) {
                if (isWideScreen) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MetricLineChartCard(
                            title = stringResource(R.string.chart_silhouette_title),
                            points = silhouettePoints,
                            lineColor = CrimsonAccent,
                            valueFormatter = { formatDecimal(it, 2) },
                            modifier = Modifier.weight(1f)
                        )
                        MetricLineChartCard(
                            title = stringResource(R.string.chart_inertia_title),
                            points = inertiaPoints,
                            lineColor = SteelBlue,
                            valueFormatter = { "${(it / 1000.0).roundToInt()}k" },
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        MetricLineChartCard(
                            title = stringResource(R.string.chart_silhouette_title),
                            points = silhouettePoints,
                            lineColor = CrimsonAccent,
                            valueFormatter = { formatDecimal(it, 2) }
                        )
                        MetricLineChartCard(
                            title = stringResource(R.string.chart_inertia_title),
                            points = inertiaPoints,
                            lineColor = SteelBlue,
                            valueFormatter = { "${(it / 1000.0).roundToInt()}k" }
                        )
                    }
                }
            }
        }

        item {
            SectionCard(
                title = "Cluster profiles",
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 920.dp)
            ) {
                ScrollableTable(
                    headers = listOf(
                        "Cluster" to 72.dp,
                        "Blocks" to 76.dp,
                        "Mean price" to 105.dp,
                        "Mean income" to 105.dp,
                        "Mean age" to 82.dp,
                        "Rooms" to 72.dp
                    ),
                    rows = cl.profiles.map { p ->
                        listOf(
                            "Cluster ${p.cluster}" to 72.dp,
                            formatInt(p.nBlocks) to 76.dp,
                            formatUsd(p.meanPrice * 100_000) to 105.dp,
                            formatUsd(p.meanIncome * 10_000) to 105.dp,
                            "${formatDecimal(p.meanAge, 1)} yr" to 82.dp,
                            formatDecimal(p.meanRooms, 2) to 72.dp
                        )
                    }
                )
            }
        }

        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 920.dp),
                shape = RoundedCornerShape(14.dp),
                color = warningBg
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Outlined.WarningAmber,
                        contentDescription = null,
                        tint = warningFg
                    )
                    Text(
                        text = stringResource(R.string.warning_silhouette_overlap),
                        style = MaterialTheme.typography.bodySmall,
                        color = warningFg
                    )
                }
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 920.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FigureExpander(
                    title = stringResource(R.string.fig_clusters_pca),
                    drawableResId = R.drawable.fig_10_clusters_pca,
                    testTag = "fig_10_expander"
                )
                FigureExpander(
                    title = stringResource(R.string.fig_clusters_map),
                    drawableResId = R.drawable.fig_11_clusters_map,
                    testTag = "fig_11_expander"
                )
            }
        }
    }
}
