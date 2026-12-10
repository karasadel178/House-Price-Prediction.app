package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ProjectMetrics
import com.example.ui.components.BarDatum
import com.example.ui.components.FigureExpander
import com.example.ui.components.HorizontalBarChart
import com.example.ui.components.formatDecimal
import com.example.ui.components.formatInt
import com.example.ui.components.formatUsd
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PositiveGreen
import com.example.ui.theme.PositiveGreenContainer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModelComparisonScreen(
    metrics: ProjectMetrics,
    modifier: Modifier = Modifier
) {
    val ds = metrics.dataset
    val sp = metrics.split
    val rg = metrics.regression
    val bm = rg.bestMetrics
    val tn = rg.tuning
    val cls = metrics.classification

    var selectedScoreTab by rememberSaveable { mutableIntStateOf(0) }
    var paramsExpanded by rememberSaveable { mutableStateOf(false) }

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
                    text = stringResource(R.string.models_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = stringResource(R.string.models_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = "${formatInt(ds.rows)} blocks • ${formatInt(sp.nTrain)} train / " +
                            "${formatInt(sp.nTest)} test • ${formatInt(ds.cappedRows)} rows at the $500,000 cap",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // Regression Section
        item {
            SectionCard(
                title = stringResource(R.string.section_regression),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 920.dp)
            ) {
                Text(
                    text = "Final model: ${rg.bestModel} — test R² ${formatDecimal(bm.r2, 3)} " +
                        "(train R² ${formatDecimal(bm.trainR2, 3)}), average error ${formatUsd(bm.maeUsd)}",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = "5-fold CV RMSE (lower is better)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                HorizontalBarChart(
                    data = rg.cv.map { row ->
                        BarDatum(
                            label = row.model,
                            value = row.cvRmse,
                            isBest = row.model == rg.bestModel,
                            isBaseline = row.model.startsWith("Baseline")
                        )
                    }
                )

                PrimaryTabRow(selectedTabIndex = selectedScoreTab) {
                    Tab(
                        selected = selectedScoreTab == 0,
                        onClick = { selectedScoreTab = 0 },
                        modifier = Modifier.testTag("tab_cv_scores"),
                        text = { Text(stringResource(R.string.tab_cv), maxLines = 1) }
                    )
                    Tab(
                        selected = selectedScoreTab == 1,
                        onClick = { selectedScoreTab = 1 },
                        modifier = Modifier.testTag("tab_test_scores"),
                        text = { Text(stringResource(R.string.tab_test), maxLines = 1) }
                    )
                }

                if (selectedScoreTab == 0) {
                    ScrollableTable(
                        headers = listOf("Model" to 170.dp, "CV RMSE" to 92.dp, "CV std" to 88.dp),
                        rows = rg.cv.map { r ->
                            listOf(
                                r.model to 170.dp,
                                formatDecimal(r.cvRmse, 4) to 92.dp,
                                (r.cvStd?.let { formatDecimal(it, 4) } ?: "—") to 88.dp
                            )
                        }
                    )
                } else {
                    ScrollableTable(
                        headers = listOf(
                            "Model" to 165.dp,
                            "MAE" to 72.dp,
                            "RMSE" to 76.dp,
                            "R²" to 72.dp,
                            "MAE (USD)" to 96.dp
                        ),
                        rows = rg.test.map { r ->
                            listOf(
                                r.model to 165.dp,
                                formatDecimal(r.mae, 4) to 72.dp,
                                formatDecimal(r.rmse, 4) to 76.dp,
                                formatDecimal(r.r2, 4) to 72.dp,
                                formatUsd(r.maeUsd) to 96.dp
                            )
                        }
                    )
                }

                Text(
                    text = "Tuning: CV RMSE ${formatDecimal(tn.untunedCvRmse, 4)} → ${formatDecimal(tn.tunedCvRmse, 4)} " +
                        "(${if (tn.usedTuned) "tuned model used" else "tuning did not help, untuned model used"})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp)),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { paramsExpanded = !paramsExpanded }
                                .padding(12.dp)
                                .testTag("expand_hyperparams"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Tune,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = stringResource(R.string.best_hyperparameters),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                            Icon(
                                imageVector = if (paramsExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null
                            )
                        }
                        AnimatedVisibility(visible = paramsExpanded) {
                            Column(
                                modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                tn.bestParams.forEach { (k, v) ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = k.removePrefix("model__"),
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFamily = JetBrainsMonoFontFamily
                                            ),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = v?.let { formatDecimal(it, 2) } ?: "null",
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Text(
                    text = stringResource(R.string.error_by_band_title),
                    style = MaterialTheme.typography.titleMedium
                )
                ScrollableTable(
                    headers = listOf("Band" to 100.dp, "Blocks" to 85.dp, "Mean Abs Error" to 130.dp),
                    rows = rg.errorByBand.map { b ->
                        listOf(
                            b.band to 100.dp,
                            formatInt(b.count) to 85.dp,
                            formatUsd(b.meanAbsErrUsd) to 130.dp
                        )
                    }
                )

                val ce = rg.cappedEffect
                Text(
                    text = "R² with all test rows: ${formatDecimal(ce.allRows.r2, 3)} | " +
                        "without the capped rows: ${formatDecimal(ce.withoutCapped.r2, 3)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Classification Section
        item {
            SectionCard(
                title = stringResource(R.string.section_classification),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 920.dp)
            ) {
                Text(
                    text = "Best model (chosen by CV F1): ${cls.bestModel}",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                )

                ScrollableTable(
                    headers = listOf(
                        "Model" to 165.dp,
                        "Acc" to 68.dp,
                        "Prec" to 68.dp,
                        "Rec" to 68.dp,
                        "F1" to 68.dp,
                        "AUC" to 68.dp
                    ),
                    rows = cls.results.map { r ->
                        listOf(
                            r.model to 165.dp,
                            formatDecimal(r.accuracy, 3) to 68.dp,
                            formatDecimal(r.precision, 3) to 68.dp,
                            formatDecimal(r.recall, 3) to 68.dp,
                            formatDecimal(r.f1, 3) to 68.dp,
                            formatDecimal(r.rocAuc, 3) to 68.dp
                        )
                    }
                )

                Text(
                    text = stringResource(R.string.confusion_matrix_title),
                    style = MaterialTheme.typography.titleMedium
                )
                ConfusionMatrixGrid(cls.confusion)
            }
        }

        // Figures Section
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 920.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.section_figures),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                FigureExpander(
                    title = stringResource(R.string.fig_predicted_vs_actual),
                    drawableResId = R.drawable.fig_06_predicted_vs_actual,
                    testTag = "fig_06_expander"
                )
                FigureExpander(
                    title = stringResource(R.string.fig_feature_importance),
                    drawableResId = R.drawable.fig_07_feature_importance,
                    testTag = "fig_07_expander"
                )
                FigureExpander(
                    title = stringResource(R.string.fig_classification),
                    drawableResId = R.drawable.fig_08_classification,
                    testTag = "fig_08_expander"
                )
            }
        }
    }
}

@Composable
fun SectionCard(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier.border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            content()
        }
    }
}

@Composable
fun ScrollableTable(
    headers: List<Pair<String, Dp>>,
    rows: List<List<Pair<String, Dp>>>,
    modifier: Modifier = Modifier
) {
    val scroll = rememberScrollState()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
            .horizontalScroll(scroll)
    ) {
        Row(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            headers.forEachIndexed { idx, (label, width) ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = if (idx == 0) TextAlign.Start else TextAlign.End,
                    modifier = Modifier.width(width)
                )
            }
        }
        rows.forEachIndexed { rIdx, row ->
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                row.forEachIndexed { cIdx, (cell, width) ->
                    Text(
                        text = cell,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = if (cIdx == 0) MaterialTheme.typography.bodySmall.fontFamily else JetBrainsMonoFontFamily,
                            fontWeight = if (rIdx == 0 && cIdx == 0) FontWeight.SemiBold else FontWeight.Normal
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = if (cIdx == 0) TextAlign.Start else TextAlign.End,
                        modifier = Modifier.width(width)
                    )
                }
            }
        }
    }
}

@Composable
private fun ConfusionMatrixGrid(confusion: List<List<Int>>) {
    if (confusion.size < 2 || confusion[0].size < 2 || confusion[1].size < 2) return
    val tn = confusion[0][0]
    val fp = confusion[0][1]
    val fn = confusion[1][0]
    val tp = confusion[1][1]

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(modifier = Modifier.weight(0.9f))
            Text(
                text = "Pred: Not exp.",
                style = MaterialTheme.typography.labelMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "Pred: Expensive",
                style = MaterialTheme.typography.labelMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Actual:\nNot exp.",
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.weight(0.9f)
            )
            MatrixCell(
                value = formatInt(tn),
                isCorrect = true,
                modifier = Modifier.weight(1f)
            )
            MatrixCell(
                value = formatInt(fp),
                isCorrect = false,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Actual:\nExpensive",
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.weight(0.9f)
            )
            MatrixCell(
                value = formatInt(fn),
                isCorrect = false,
                modifier = Modifier.weight(1f)
            )
            MatrixCell(
                value = formatInt(tp),
                isCorrect = true,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun MatrixCell(
    value: String,
    isCorrect: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = if (isCorrect) PositiveGreenContainer else MaterialTheme.colorScheme.tertiaryContainer
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold
            ),
            color = if (isCorrect) PositiveGreen else MaterialTheme.colorScheme.tertiary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(vertical = 12.dp)
        )
    }
}
