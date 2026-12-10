package com.example.data

import android.content.Context
import com.example.ml.HousePricePredictor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

class HousePriceRepository(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }

    suspend fun loadAssets(): Pair<ProjectMetrics, HousePricePredictor> = withContext(Dispatchers.IO) {
        val metricsText = context.assets.open("metrics.json").bufferedReader().use { it.readText() }
        val modelText = context.assets.open("model_bundle.json").bufferedReader().use { it.readText() }
        val metrics = json.decodeFromString<ProjectMetrics>(metricsText)
        val predictor = HousePricePredictor(modelText)
        metrics to predictor
    }
}
