package com.example.ml

import com.example.data.ClusterProfile
import com.example.data.ProjectMetrics
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.double
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

data class BlockInput(
    val medInc: Double = 3.5,
    val houseAge: Int = 29,
    val aveRooms: Double = 5.2,
    val aveBedrms: Double = 1.05,
    val population: Int = 1166,
    val aveOccup: Double = 2.8,
    val latitude: Double = 34.26,
    val longitude: Double = -118.49
)

data class PredictionResult(
    val input: BlockInput,
    val predictedUsd: Double,
    val maeUsd: Double,
    val isExpensive: Boolean,
    val expensiveProbability: Double,
    val thresholdUsd: Double,
    val clusterId: Int,
    val clusterProfile: ClusterProfile?,
    val isNearCap: Boolean,
    val minCityDistKm: Double
)

private class CompactTree(
    val isLeaf: BooleanArray,
    val featureIdx: IntArray,
    val threshold: DoubleArray,
    val left: IntArray,
    val right: IntArray,
    val value: DoubleArray
) {
    fun evaluate(z: DoubleArray): Double {
        var idx = 0
        while (!isLeaf[idx]) {
            idx = if (z[featureIdx[idx]] <= threshold[idx]) left[idx] else right[idx]
        }
        return value[idx]
    }
}

private class HgbEnsemble(
    val baseline: Double,
    val trees: List<CompactTree>
) {
    fun predictRaw(z: DoubleArray): Double {
        var sum = baseline
        for (tree in trees) {
            sum += tree.evaluate(z)
        }
        return sum
    }
}

class HousePricePredictor(modelJsonText: String) {
    private val capsAveRooms: Pair<Double, Double>
    private val capsAveBedrms: Pair<Double, Double>
    private val capsAveOccup: Pair<Double, Double>
    private val capsPopulation: Pair<Double, Double>
    private val scalerMean: DoubleArray
    private val scalerScale: DoubleArray
    private val regressor: HgbEnsemble
    private val classifier: HgbEnsemble
    private val kmeansCenters: Array<DoubleArray>

    init {
        val root = Json.parseToJsonElement(modelJsonText).jsonObject
        val caps = root["caps"]!!.jsonObject
        capsAveRooms = caps["AveRooms"]!!.jsonArray.let {
            it[0].jsonPrimitive.double to it[1].jsonPrimitive.double
        }
        capsAveBedrms = caps["AveBedrms"]!!.jsonArray.let {
            it[0].jsonPrimitive.double to it[1].jsonPrimitive.double
        }
        capsAveOccup = caps["AveOccup"]!!.jsonArray.let {
            it[0].jsonPrimitive.double to it[1].jsonPrimitive.double
        }
        capsPopulation = caps["Population"]!!.jsonArray.let {
            it[0].jsonPrimitive.double to it[1].jsonPrimitive.double
        }

        scalerMean = root["scaler_mean"]!!.jsonArray.map { it.jsonPrimitive.double }.toDoubleArray()
        scalerScale = root["scaler_scale"]!!.jsonArray.map { it.jsonPrimitive.double }.toDoubleArray()

        regressor = parseEnsemble(root["regressor"]!!.jsonObject)
        classifier = parseEnsemble(root["classifier"]!!.jsonObject)

        val centersJson = root["kmeans_centers"]!!.jsonArray
        kmeansCenters = Array(centersJson.size) { c ->
            centersJson[c].jsonArray.map { it.jsonPrimitive.double }.toDoubleArray()
        }
    }

    fun predict(input: BlockInput, metrics: ProjectMetrics): PredictionResult {
        val clippedRooms = input.aveRooms.coerceIn(capsAveRooms.first, capsAveRooms.second)
        val clippedBedrms = input.aveBedrms.coerceIn(capsAveBedrms.first, capsAveBedrms.second)
        val clippedOccup = input.aveOccup.coerceIn(capsAveOccup.first, capsAveOccup.second)
        val clippedPop = input.population.toDouble().coerceIn(capsPopulation.first, capsPopulation.second)

        val roomsPerPerson = clippedRooms / clippedOccup
        val bedroomRatio = clippedBedrms / clippedRooms
        val households = clippedPop / clippedOccup
        val minCityDistKm = kmToNearestCity(input.latitude, input.longitude)

        val features = doubleArrayOf(
            input.medInc,
            input.houseAge.toDouble(),
            clippedRooms,
            clippedBedrms,
            clippedPop,
            clippedOccup,
            input.latitude,
            input.longitude,
            roomsPerPerson,
            bedroomRatio,
            households,
            minCityDistKm
        )

        val z = DoubleArray(12) { i ->
            (features[i] - scalerMean[i]) / scalerScale[i]
        }

        val priceUnit = regressor.predictRaw(z)
        val predictedUsd = priceUnit * USD_MULTIPLIER

        val logit = classifier.predictRaw(z)
        val probExpensive = 1.0 / (1.0 + exp(-logit))

        var bestCluster = 0
        var bestDist = Double.POSITIVE_INFINITY
        for (c in kmeansCenters.indices) {
            val center = kmeansCenters[c]
            var d2 = 0.0
            for (j in 0 until 12) {
                val diff = z[j] - center[j]
                d2 += diff * diff
            }
            if (d2 < bestDist) {
                bestDist = d2
                bestCluster = c
            }
        }

        val maeUsd = metrics.regression.bestMetrics.maeUsd
        val thresholdUsd = metrics.classification.threshold * USD_MULTIPLIER
        val profile = metrics.clustering.profiles.firstOrNull { it.cluster == bestCluster }

        return PredictionResult(
            input = input,
            predictedUsd = predictedUsd,
            maeUsd = maeUsd,
            isExpensive = probExpensive >= 0.5,
            expensiveProbability = probExpensive,
            thresholdUsd = thresholdUsd,
            clusterId = bestCluster,
            clusterProfile = profile,
            isNearCap = predictedUsd >= 450_000.0,
            minCityDistKm = minCityDistKm
        )
    }

    companion object {
        const val USD_MULTIPLIER = 100_000.0

        val CALIFORNIA_CITIES = listOf(
            CityPoint("Los Angeles", 34.05, -118.24),
            CityPoint("San Francisco", 37.77, -122.42),
            CityPoint("San Diego", 32.72, -117.16),
            CityPoint("San Jose", 37.34, -121.89),
            CityPoint("Sacramento", 38.58, -121.49),
            CityPoint("Fresno", 36.74, -119.79)
        )

        fun kmToNearestCity(lat: Double, lon: Double): Double {
            var best = Double.POSITIVE_INFINITY
            val latRad = Math.toRadians(lat)
            for (city in CALIFORNIA_CITIES) {
                val clatRad = Math.toRadians(city.lat)
                val dlat = Math.toRadians(lat - city.lat)
                val dlon = Math.toRadians(lon - city.lon)
                val sinDlat = sin(dlat / 2.0)
                val sinDlon = sin(dlon / 2.0)
                val a = sinDlat * sinDlat + cos(clatRad) * cos(latRad) * sinDlon * sinDlon
                val d = 6371.0 * 2.0 * asin(sqrt(min(1.0, a)))
                if (d < best) best = d
            }
            return best
        }

        private fun parseEnsemble(obj: Map<String, kotlinx.serialization.json.JsonElement>): HgbEnsemble {
            val baseline = obj["baseline"]!!.jsonPrimitive.double
            val treesJson = obj["trees"]!!.jsonArray
            val trees = ArrayList<CompactTree>(treesJson.size)
            for (tEl in treesJson) {
                val nodesJson = tEl.jsonArray
                val count = nodesJson.size
                val isLeaf = BooleanArray(count)
                val featureIdx = IntArray(count)
                val threshold = DoubleArray(count)
                val left = IntArray(count)
                val right = IntArray(count)
                val value = DoubleArray(count)
                for (i in 0 until count) {
                    val node: JsonArray = nodesJson[i].jsonArray
                    if (node[0].jsonPrimitive.int == 1) {
                        isLeaf[i] = true
                        value[i] = node[1].jsonPrimitive.double
                    } else {
                        isLeaf[i] = false
                        featureIdx[i] = node[1].jsonPrimitive.int
                        threshold[i] = node[2].jsonPrimitive.double
                        left[i] = node[3].jsonPrimitive.int
                        right[i] = node[4].jsonPrimitive.int
                    }
                }
                trees.add(CompactTree(isLeaf, featureIdx, threshold, left, right, value))
            }
            return HgbEnsemble(baseline, trees)
        }
    }
}

data class CityPoint(
    val name: String,
    val lat: Double,
    val lon: Double
)
