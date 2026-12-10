package com.example.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ProjectMetrics(
    val dataset: DatasetInfo,
    val split: SplitInfo,
    val regression: RegressionMetrics,
    val classification: ClassificationMetrics,
    val clustering: ClusteringMetrics
)

@Serializable
data class DatasetInfo(
    val rows: Int,
    val features: Int,
    @SerialName("capped_rows") val cappedRows: Int
)

@Serializable
data class SplitInfo(
    @SerialName("n_train") val nTrain: Int,
    @SerialName("n_test") val nTest: Int
)

@Serializable
data class RegressionMetrics(
    @SerialName("best_model") val bestModel: String,
    val cv: List<CvModelResult>,
    val test: List<TestModelResult>,
    val tuning: TuningInfo,
    @SerialName("best_metrics") val bestMetrics: BestMetrics,
    @SerialName("capped_effect") val cappedEffect: CappedEffect,
    @SerialName("error_by_band") val errorByBand: List<ErrorBand>,
    @SerialName("permutation_importance") val permutationImportance: Map<String, Double>
)

@Serializable
data class CvModelResult(
    @SerialName("Model") val model: String,
    @SerialName("CV RMSE") val cvRmse: Double,
    @SerialName("CV std") val cvStd: Double? = null
)

@Serializable
data class TestModelResult(
    @SerialName("Model") val model: String,
    @SerialName("MAE") val mae: Double,
    @SerialName("RMSE") val rmse: Double,
    @SerialName("R2") val r2: Double,
    @SerialName("MAE (USD)") val maeUsd: Double
)

@Serializable
data class TuningInfo(
    @SerialName("best_params") val bestParams: Map<String, Double?>,
    @SerialName("tuned_cv_rmse") val tunedCvRmse: Double,
    @SerialName("untuned_cv_rmse") val untunedCvRmse: Double,
    @SerialName("used_tuned") val usedTuned: Boolean
)

@Serializable
data class BestMetrics(
    @SerialName("MAE") val mae: Double,
    @SerialName("RMSE") val rmse: Double,
    @SerialName("R2") val r2: Double,
    @SerialName("MAE_usd") val maeUsd: Double,
    @SerialName("train_R2") val trainR2: Double
)

@Serializable
data class CappedEffect(
    @SerialName("all_rows") val allRows: SliceScore,
    @SerialName("without_capped") val withoutCapped: SliceScore
)

@Serializable
data class SliceScore(
    @SerialName("RMSE") val rmse: Double,
    @SerialName("R2") val r2: Double
)

@Serializable
data class ErrorBand(
    val band: String,
    val count: Int,
    @SerialName("mean_abs_err_usd") val meanAbsErrUsd: Double
)

@Serializable
data class ClassificationMetrics(
    val threshold: Double,
    @SerialName("best_model") val bestModel: String,
    val cv: List<ClsCvResult>,
    val results: List<ClsTestResult>,
    val confusion: List<List<Int>>
)

@Serializable
data class ClsCvResult(
    @SerialName("Model") val model: String,
    @SerialName("CV F1") val cvF1: Double
)

@Serializable
data class ClsTestResult(
    @SerialName("Model") val model: String,
    @SerialName("Accuracy") val accuracy: Double,
    @SerialName("Precision") val precision: Double,
    @SerialName("Recall") val recall: Double,
    @SerialName("F1") val f1: Double,
    @SerialName("ROC-AUC") val rocAuc: Double
)

@Serializable
data class ClusteringMetrics(
    val k: Int,
    val silhouette: Double,
    @SerialName("by_k") val byK: List<ClusterKPoint>,
    val profiles: List<ClusterProfile>
)

@Serializable
data class ClusterKPoint(
    val k: Int,
    @SerialName("Inertia") val inertia: Double,
    @SerialName("Silhouette") val silhouette: Double
)

@Serializable
data class ClusterProfile(
    @SerialName("Cluster") val cluster: Int,
    @SerialName("n_blocks") val nBlocks: Int,
    @SerialName("mean_price") val meanPrice: Double,
    @SerialName("mean_income") val meanIncome: Double,
    @SerialName("mean_age") val meanAge: Double,
    @SerialName("mean_rooms") val meanRooms: Double
)
