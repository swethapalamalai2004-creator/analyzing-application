package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.ai.AiAnalystRepository
import com.example.data.analysis.LocalDataAnalyzer
import com.example.data.analysis.SampleDatasets
import com.example.data.model.BusinessReport
import com.example.data.model.DatasetTemplate
import com.example.data.model.ForecastHorizon
import com.example.data.model.Industry
import com.example.data.model.ParsedPreview
import com.example.data.repository.AnalysisRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

enum class AppTab {
    HOME,
    ANALYZE,
    OPPORTUNITIES,
    HISTORY
}

data class AnalyzeFormState(
    val title: String = "",
    val industry: Industry = Industry.RETAIL,
    val horizon: ForecastHorizon = ForecastHorizon.TWELVE_MONTHS,
    val rawData: String = "",
    val focusQuestion: String = "",
    val preview: ParsedPreview = LocalDataAnalyzer.preview(""),
    val isAnalyzing: Boolean = false,
    val errorMessage: String? = null
)

class ForesightViewModel(
    private val repository: AnalysisRepository,
    private val aiRepository: AiAnalystRepository
) : ViewModel() {

    val reports: StateFlow<List<BusinessReport>> = repository.reports.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    private val _currentTab = MutableStateFlow(AppTab.HOME)
    val currentTab: StateFlow<AppTab> = _currentTab.asStateFlow()

    private val _activeReportId = MutableStateFlow<String?>(null)
    val activeReportId: StateFlow<String?> = _activeReportId.asStateFlow()

    val activeReport: StateFlow<BusinessReport?> = combine(reports, _activeReportId) { list, id ->
        if (id == null) null else list.firstOrNull { it.id == id }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = null
    )

    private val _formState = MutableStateFlow(AnalyzeFormState())
    val formState: StateFlow<AnalyzeFormState> = _formState.asStateFlow()

    fun selectTab(tab: AppTab) {
        _activeReportId.value = null
        _currentTab.value = tab
    }

    fun openReport(reportId: String) {
        _activeReportId.value = reportId
    }

    fun closeReport() {
        _activeReportId.value = null
    }

    fun updateTitle(value: String) {
        _formState.update { it.copy(title = value, errorMessage = null) }
    }

    fun updateIndustry(value: Industry) {
        _formState.update { it.copy(industry = value, errorMessage = null) }
    }

    fun updateHorizon(value: ForecastHorizon) {
        _formState.update { it.copy(horizon = value, errorMessage = null) }
    }

    fun updateFocusQuestion(value: String) {
        _formState.update { it.copy(focusQuestion = value) }
    }

    fun updateRawData(value: String) {
        val preview = LocalDataAnalyzer.preview(value)
        _formState.update { it.copy(rawData = value, preview = preview, errorMessage = null) }
    }

    fun clearForm() {
        _formState.value = AnalyzeFormState()
    }

    fun loadSampleForCurrentIndustry() {
        val current = _formState.value
        val template = SampleDatasets.forIndustry(current.industry)
        applyTemplate(template, switchToAnalyze = false)
    }

    fun applyTemplate(template: DatasetTemplate, switchToAnalyze: Boolean = true) {
        val preview = LocalDataAnalyzer.preview(template.csvData)
        _formState.value = AnalyzeFormState(
            title = template.title,
            industry = template.industry,
            horizon = template.horizon,
            rawData = template.csvData,
            focusQuestion = template.focusQuestion,
            preview = preview,
            isAnalyzing = false,
            errorMessage = null
        )
        if (switchToAnalyze) {
            _activeReportId.value = null
            _currentTab.value = AppTab.ANALYZE
        }
    }

    fun runTemplateImmediately(template: DatasetTemplate) {
        applyTemplate(template, switchToAnalyze = false)
        runAnalysis()
    }

    fun runAnalysis() {
        val form = _formState.value
        if (form.isAnalyzing) return

        val cleanedData = form.rawData.trim()
        if (cleanedData.isEmpty()) {
            _formState.update { it.copy(errorMessage = "Please paste business data or tap Sample Data to begin.") }
            return
        }

        viewModelScope.launch {
            _formState.update { it.copy(isAnalyzing = true, errorMessage = null) }
            try {
                val stats = withContext(Dispatchers.Default) {
                    LocalDataAnalyzer.analyze(cleanedData, form.horizon)
                }
                val effectiveTitle = form.title.trim().ifBlank {
                    "${form.industry.label} Forecast"
                }
                val narrative = aiRepository.generateStrategicOutlook(
                    title = effectiveTitle,
                    industry = form.industry,
                    horizon = form.horizon,
                    focusQuestion = form.focusQuestion.trim(),
                    stats = stats
                )
                val report = BusinessReport(
                    id = UUID.randomUUID().toString(),
                    title = effectiveTitle,
                    industry = form.industry,
                    horizon = form.horizon,
                    focusQuestion = form.focusQuestion.trim(),
                    rawData = cleanedData,
                    createdAt = System.currentTimeMillis(),
                    isPinned = false,
                    isSampleAiOutlook = narrative.isSampleOutput,
                    healthScore = stats.healthScore,
                    projectedGrowthPercent = stats.projectedGrowthPercent,
                    overallGrowthPercent = stats.overallGrowthPercent,
                    trendDirection = stats.trendDirection,
                    executiveSummary = narrative.executiveSummary,
                    topWinnerName = narrative.topWinnerName,
                    topWinnerReason = narrative.topWinnerReason,
                    currencySymbol = stats.currencySymbol,
                    timelinePoints = stats.timelinePoints,
                    segments = stats.segments,
                    risks = narrative.risks,
                    actionPlan = narrative.actionPlan,
                    stats = stats.stats
                )
                repository.save(report)
                _formState.update { it.copy(isAnalyzing = false, errorMessage = null) }
                _activeReportId.value = report.id
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _formState.update {
                    it.copy(
                        isAnalyzing = false,
                        errorMessage = e.message ?: "Unable to parse numeric metrics from this input."
                    )
                }
            }
        }
    }

    fun togglePin(report: BusinessReport) {
        viewModelScope.launch {
            repository.setPinned(report, !report.isPinned)
        }
    }

    fun deleteReport(id: String) {
        viewModelScope.launch {
            if (_activeReportId.value == id) {
                _activeReportId.value = null
            }
            repository.delete(id)
        }
    }

    fun toggleActionStep(report: BusinessReport, stepId: String) {
        viewModelScope.launch {
            val updatedPlan = report.actionPlan.map { step ->
                if (step.id == stepId) step.copy(isDone = !step.isDone) else step
            }
            repository.save(report.copy(actionPlan = updatedPlan))
        }
    }

    fun reportImportError(message: String) {
        _formState.update { it.copy(errorMessage = message) }
    }

    class Factory(
        private val repository: AnalysisRepository,
        private val aiRepository: AiAnalystRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ForesightViewModel(repository, aiRepository) as T
        }
    }
}
