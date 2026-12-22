package com.example.data.model

enum class Industry(val label: String, val unitHint: String) {
    RETAIL("Retail", "Sales / Units"),
    SAAS("SaaS & Tech", "MRR / Users"),
    FOOD("Food & Café", "Revenue / Orders"),
    ECOMMERCE("E-Commerce", "GMV / Orders"),
    HEALTHCARE("Healthcare", "Patients / Revenue"),
    MANUFACTURING("Manufacturing", "Output / Cost"),
    EDUCATION("Education", "Enrollments / Fees"),
    OTHER("Other", "Value / Metric")
}

enum class ForecastHorizon(val label: String, val steps: Int, val unitLabel: String) {
    THREE_MONTHS("3 Months", 3, "Mo"),
    SIX_MONTHS("6 Months", 4, "P"),
    TWELVE_MONTHS("12 Months", 4, "Q"),
    THREE_YEARS("3 Years", 3, "Yr")
}

enum class TrendDirection(val label: String) {
    STRONG_GROWTH("Strong Growth"),
    STEADY_GROWTH("Steady Growth"),
    FLAT_MIXED("Mixed / Flat"),
    DECLINING("Needs Attention")
}

enum class OpportunityTier(val label: String, val quadrant: String) {
    STAR("Scale Now", "Star"),
    RISING_BET("High Potential", "Rising Bet"),
    CASH_COW("Optimize Margin", "Cash Cow"),
    WATCH("Review / Pivot", "Watch")
}

enum class RiskSeverity(val label: String) {
    HIGH("High"),
    MEDIUM("Medium"),
    LOW("Low")
}

data class PeriodPoint(
    val label: String,
    val value: Double,
    val isForecast: Boolean = false,
    val lowBound: Double = value,
    val highBound: Double = value
)

data class SegmentInsight(
    val name: String,
    val totalValue: Double,
    val latestValue: Double,
    val sharePercent: Double,
    val growthPercent: Double,
    val marginPercent: Double?,
    val volatilityPercent: Double,
    val opportunityScore: Int, // 0..100
    val tier: OpportunityTier,
    val confidence: String, // "High", "Medium", "Low"
    val rationale: String,
    val recommendation: String,
    val history: List<Double> = emptyList()
)

data class RiskAlert(
    val title: String,
    val detail: String,
    val severity: RiskSeverity,
    val metricHint: String
)

data class ActionStep(
    val id: String,
    val phase: String, // "Days 1–30", "Days 31–60", "Days 61–90"
    val title: String,
    val detail: String,
    val isDone: Boolean = false
)

data class DataQualityStats(
    val rowCount: Int,
    val columnCount: Int,
    val detectedFormat: String,
    val metricName: String,
    val hasCostData: Boolean,
    val totalValue: Double,
    val averageValue: Double,
    val medianValue: Double,
    val minValue: Double,
    val maxValue: Double,
    val stdDev: Double,
    val slopePerPeriod: Double,
    val rSquared: Double,
    val periodCount: Int,
    val segmentCount: Int
)

data class BusinessReport(
    val id: String,
    val title: String,
    val industry: Industry,
    val horizon: ForecastHorizon,
    val focusQuestion: String,
    val rawData: String,
    val createdAt: Long,
    val isPinned: Boolean = false,
    val isSampleAiOutlook: Boolean = true,
    val healthScore: Int, // 0..100
    val projectedGrowthPercent: Double,
    val overallGrowthPercent: Double,
    val trendDirection: TrendDirection,
    val executiveSummary: String,
    val topWinnerName: String,
    val topWinnerReason: String,
    val currencySymbol: String,
    val timelinePoints: List<PeriodPoint>,
    val segments: List<SegmentInsight>,
    val risks: List<RiskAlert>,
    val actionPlan: List<ActionStep>,
    val stats: DataQualityStats
)

data class DatasetTemplate(
    val id: String,
    val title: String,
    val subtitle: String,
    val industry: Industry,
    val horizon: ForecastHorizon,
    val focusQuestion: String,
    val csvData: String
)

data class ParsedPreview(
    val isValid: Boolean,
    val rowCount: Int,
    val columnCount: Int,
    val segmentCount: Int,
    val periodCount: Int,
    val detectedFormat: String,
    val errorMessage: String? = null
)
