package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.HousePriceRepository
import com.example.data.ProjectMetrics
import com.example.ml.BlockInput
import com.example.ml.HousePricePredictor
import com.example.ml.PredictionResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

sealed interface AppLoadState {
    data object Loading : AppLoadState
    data class Ready(val metrics: ProjectMetrics) : AppLoadState
    data class Error(val message: String) : AppLoadState
}

data class PredictUiState(
    val input: BlockInput = BlockInput(),
    val prediction: PredictionResult? = null,
    val isPredicting: Boolean = false
)

class HousePriceViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = HousePriceRepository(application.applicationContext)
    private var predictor: HousePricePredictor? = null
    private var loadedMetrics: ProjectMetrics? = null

    private val _loadState = MutableStateFlow<AppLoadState>(AppLoadState.Loading)
    val loadState: StateFlow<AppLoadState> = _loadState.asStateFlow()

    private val _predictState = MutableStateFlow(PredictUiState())
    val predictState: StateFlow<PredictUiState> = _predictState.asStateFlow()

    init {
        viewModelScope.launch {
            runCatching {
                repository.loadAssets()
            }.onSuccess { (metrics, model) ->
                loadedMetrics = metrics
                predictor = model
                _loadState.value = AppLoadState.Ready(metrics)
            }.onFailure { err ->
                _loadState.value = AppLoadState.Error(err.localizedMessage ?: "Failed to load model assets.")
            }
        }
    }

    fun updateMedInc(value: Double) {
        val rounded = (value * 10.0).roundToInt() / 10.0
        _predictState.update { it.copy(input = it.input.copy(medInc = rounded)) }
    }

    fun updateHouseAge(value: Int) {
        _predictState.update { it.copy(input = it.input.copy(houseAge = value)) }
    }

    fun updateAveRooms(value: Double) {
        val rounded = (value * 10.0).roundToInt() / 10.0
        _predictState.update { it.copy(input = it.input.copy(aveRooms = rounded)) }
    }

    fun updateAveBedrms(value: Double) {
        val rounded = (value * 20.0).roundToInt() / 20.0
        _predictState.update { it.copy(input = it.input.copy(aveBedrms = rounded)) }
    }

    fun updatePopulation(value: Int) {
        _predictState.update { it.copy(input = it.input.copy(population = value)) }
    }

    fun updateAveOccup(value: Double) {
        val rounded = (value * 10.0).roundToInt() / 10.0
        _predictState.update { it.copy(input = it.input.copy(aveOccup = rounded)) }
    }

    fun updateLatitude(value: Double) {
        val rounded = (value * 100.0).roundToInt() / 100.0
        _predictState.update { it.copy(input = it.input.copy(latitude = rounded)) }
    }

    fun updateLongitude(value: Double) {
        val rounded = (value * 100.0).roundToInt() / 100.0
        _predictState.update { it.copy(input = it.input.copy(longitude = rounded)) }
    }

    fun runPrediction() {
        val model = predictor ?: return
        val metrics = loadedMetrics ?: return
        val currentInput = _predictState.value.input
        _predictState.update { it.copy(isPredicting = true) }
        viewModelScope.launch {
            val result = withContext(Dispatchers.Default) {
                model.predict(currentInput, metrics)
            }
            _predictState.update { it.copy(prediction = result, isPredicting = false) }
        }
    }
}
