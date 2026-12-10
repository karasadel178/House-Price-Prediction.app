package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.outlined.HomeWork
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ml.BlockInput
import com.example.ml.PredictionResult
import com.example.ui.PredictUiState
import com.example.ui.components.CaliforniaMapCard
import com.example.ui.components.formatDecimal
import com.example.ui.components.formatInt
import com.example.ui.components.formatPercent
import com.example.ui.components.formatUsd
import com.example.ui.theme.InfoContainerDark
import com.example.ui.theme.InfoContainerLight
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OnInfoContainerDark
import com.example.ui.theme.OnInfoContainerLight
import com.example.ui.theme.OnWarningContainerDark
import com.example.ui.theme.OnWarningContainerLight
import com.example.ui.theme.PositiveGreen
import com.example.ui.theme.PositiveGreenContainer
import com.example.ui.theme.WarningContainerDark
import com.example.ui.theme.WarningContainerLight
import kotlin.math.roundToInt

@Composable
fun PredictScreen(
    state: PredictUiState,
    isWideScreen: Boolean,
    onMedIncChange: (Double) -> Unit,
    onHouseAgeChange: (Int) -> Unit,
    onAveRoomsChange: (Double) -> Unit,
    onAveBedrmsChange: (Double) -> Unit,
    onPopulationChange: (Int) -> Unit,
    onAveOccupChange: (Double) -> Unit,
    onLatitudeChange: (Double) -> Unit,
    onLongitudeChange: (Double) -> Unit,
    onPredictClick: () -> Unit,
    modifier: Modifier = Modifier
) {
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
                    text = stringResource(R.string.predict_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = stringResource(R.string.predict_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 920.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (isWideScreen) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        HousingCard(
                            input = state.input,
                            onMedIncChange = onMedIncChange,
                            onHouseAgeChange = onHouseAgeChange,
                            onAveRoomsChange = onAveRoomsChange,
                            onAveBedrmsChange = onAveBedrmsChange,
                            modifier = Modifier.weight(1f)
                        )
                        DemographicsLocationCard(
                            input = state.input,
                            onPopulationChange = onPopulationChange,
                            onAveOccupChange = onAveOccupChange,
                            onLatitudeChange = onLatitudeChange,
                            onLongitudeChange = onLongitudeChange,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    HousingCard(
                        input = state.input,
                        onMedIncChange = onMedIncChange,
                        onHouseAgeChange = onHouseAgeChange,
                        onAveRoomsChange = onAveRoomsChange,
                        onAveBedrmsChange = onAveBedrmsChange
                    )
                    DemographicsLocationCard(
                        input = state.input,
                        onPopulationChange = onPopulationChange,
                        onAveOccupChange = onAveOccupChange,
                        onLatitudeChange = onLatitudeChange,
                        onLongitudeChange = onLongitudeChange
                    )
                }

                Button(
                    onClick = onPredictClick,
                    enabled = !state.isPredicting,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("predict_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    if (state.isPredicting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(stringResource(R.string.predict_calculating))
                    } else {
                        Icon(
                            imageVector = Icons.Default.AutoGraph,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.predict_button),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }

        if (state.prediction != null) {
            item {
                AnimatedVisibility(
                    visible = true,
                    enter = fadeIn() + slideInVertically { it / 8 }
                ) {
                    PredictionResultSection(
                        result = state.prediction,
                        isWideScreen = isWideScreen,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 920.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun HousingCard(
    input: BlockInput,
    onMedIncChange: (Double) -> Unit,
    onHouseAgeChange: (Int) -> Unit,
    onAveRoomsChange: (Double) -> Unit,
    onAveBedrmsChange: (Double) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.HomeWork,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Income & housing stock",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            FeatureSlider(
                label = stringResource(R.string.label_med_inc),
                valueText = "${formatDecimal(input.medInc, 1)} (${formatUsd(input.medInc * 10_000)})",
                value = input.medInc.toFloat(),
                range = 0.5f..15.0f,
                onValueChange = { onMedIncChange(it.toDouble()) },
                testTag = "slider_med_inc"
            )
            FeatureSlider(
                label = stringResource(R.string.label_house_age),
                valueText = "${input.houseAge} yrs",
                value = input.houseAge.toFloat(),
                range = 1f..52f,
                onValueChange = { onHouseAgeChange(it.roundToInt()) },
                testTag = "slider_house_age"
            )
            FeatureSlider(
                label = stringResource(R.string.label_ave_rooms),
                valueText = formatDecimal(input.aveRooms, 1),
                value = input.aveRooms.toFloat(),
                range = 1.0f..10.0f,
                onValueChange = { onAveRoomsChange(it.toDouble()) },
                testTag = "slider_ave_rooms"
            )
            FeatureSlider(
                label = stringResource(R.string.label_ave_bedrms),
                valueText = formatDecimal(input.aveBedrms, 2),
                value = input.aveBedrms.toFloat(),
                range = 0.5f..2.0f,
                onValueChange = { onAveBedrmsChange(it.toDouble()) },
                testTag = "slider_ave_bedrms"
            )
        }
    }
}

@Composable
private fun DemographicsLocationCard(
    input: BlockInput,
    onPopulationChange: (Int) -> Unit,
    onAveOccupChange: (Double) -> Unit,
    onLatitudeChange: (Double) -> Unit,
    onLongitudeChange: (Double) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary
                )
                Text(
                    text = "Demographics & coordinates",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            FeatureSlider(
                label = stringResource(R.string.label_population),
                valueText = formatInt(input.population),
                value = input.population.toFloat(),
                range = 3f..5700f,
                onValueChange = { onPopulationChange(it.roundToInt()) },
                testTag = "slider_population"
            )
            FeatureSlider(
                label = stringResource(R.string.label_ave_occup),
                valueText = formatDecimal(input.aveOccup, 1),
                value = input.aveOccup.toFloat(),
                range = 1.0f..6.0f,
                onValueChange = { onAveOccupChange(it.toDouble()) },
                testTag = "slider_ave_occup"
            )
            FeatureSlider(
                label = stringResource(R.string.label_latitude),
                valueText = "${formatDecimal(input.latitude, 2)}°",
                value = input.latitude.toFloat(),
                range = 32.5f..42.0f,
                onValueChange = { onLatitudeChange(it.toDouble()) },
                testTag = "slider_latitude"
            )
            FeatureSlider(
                label = stringResource(R.string.label_longitude),
                valueText = "${formatDecimal(input.longitude, 2)}°",
                value = input.longitude.toFloat(),
                range = -124.4f..-114.3f,
                onValueChange = { onLongitudeChange(it.toDouble()) },
                testTag = "slider_longitude"
            )
        }
    }
}

@Composable
private fun FeatureSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    testTag: String
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.SemiBold
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag),
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        )
    }
}

@Composable
private fun PredictionResultSection(
    result: PredictionResult,
    isWideScreen: Boolean,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val warningBg = if (isDark) WarningContainerDark else WarningContainerLight
    val warningFg = if (isDark) OnWarningContainerDark else OnWarningContainerLight
    val infoBg = if (isDark) InfoContainerDark else InfoContainerLight
    val infoFg = if (isDark) OnInfoContainerDark else OnInfoContainerLight

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Primary Predicted Value Hero Card
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), RoundedCornerShape(18.dp)),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stringResource(R.string.metric_predicted_value),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = formatUsd(result.predictedUsd),
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontFamily = JetBrainsMonoFontFamily
                    ),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.testTag("predicted_price_text")
                )
                Text(
                    text = "typical error ±${formatUsd(result.maeUsd)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                )
            }
        }

        // Class + Market Segment Row
        val classTitle = if (result.isExpensive) {
            stringResource(R.string.class_expensive)
        } else {
            stringResource(R.string.class_not_expensive)
        }

        if (isWideScreen) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricTile(
                    title = stringResource(R.string.metric_class),
                    value = classTitle,
                    subtitle = "${formatPercent(result.expensiveProbability)} probability expensive",
                    accentColor = if (result.isExpensive) MaterialTheme.colorScheme.tertiary else PositiveGreen,
                    badgeBg = if (result.isExpensive) MaterialTheme.colorScheme.tertiaryContainer else PositiveGreenContainer,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    title = stringResource(R.string.metric_market_segment),
                    value = "Cluster ${result.clusterId}",
                    subtitle = "K-Means unsupervised segment",
                    accentColor = MaterialTheme.colorScheme.secondary,
                    badgeBg = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricTile(
                    title = stringResource(R.string.metric_class),
                    value = classTitle,
                    subtitle = "${formatPercent(result.expensiveProbability)} expensive",
                    accentColor = if (result.isExpensive) MaterialTheme.colorScheme.tertiary else PositiveGreen,
                    badgeBg = if (result.isExpensive) MaterialTheme.colorScheme.tertiaryContainer else PositiveGreenContainer,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    title = stringResource(R.string.metric_market_segment),
                    value = "Cluster ${result.clusterId}",
                    subtitle = "K-Means segment",
                    accentColor = MaterialTheme.colorScheme.secondary,
                    badgeBg = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Text(
            text = "'Expensive' means above the training median price (${formatUsd(result.thresholdUsd)}).",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (result.isNearCap) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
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
                        text = stringResource(R.string.warning_price_cap),
                        style = MaterialTheme.typography.bodySmall,
                        color = warningFg
                    )
                }
            }
        }

        val profile = result.clusterProfile
        if (profile != null) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = infoBg
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = infoFg
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Cluster ${profile.cluster} (${formatInt(profile.nBlocks)} training blocks)",
                            style = MaterialTheme.typography.titleMedium,
                            color = infoFg
                        )
                        HorizontalDivider(color = infoFg.copy(alpha = 0.2f))
                        Text(
                            text = "Average price ${formatUsd(profile.meanPrice * 100_000)} • " +
                                "average income ${formatUsd(profile.meanIncome * 10_000)} • " +
                                "average house age ${profile.meanAge.roundToInt()} years",
                            style = MaterialTheme.typography.bodySmall,
                            color = infoFg
                        )
                    }
                }
            }
        }

        CaliforniaMapCard(
            latitude = result.input.latitude,
            longitude = result.input.longitude,
            nearestCityKm = result.minCityDistKm
        )
    }
}

@Composable
private fun MetricTile(
    title: String,
    value: String,
    subtitle: String,
    accentColor: androidx.compose.ui.graphics.Color,
    badgeBg: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = badgeBg
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = accentColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
