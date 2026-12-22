package com.example.data.ai

import com.example.data.analysis.StatisticalAnalysisResult
import com.example.data.model.ActionStep
import com.example.data.model.ForecastHorizon
import com.example.data.model.Industry
import com.example.data.model.OpportunityTier
import com.example.data.model.RiskAlert
import com.example.data.model.RiskSeverity
import kotlinx.coroutines.delay

data class AiNarrativeOutput(
    val executiveSummary: String,
    val topWinnerName: String,
    val topWinnerReason: String,
    val risks: List<RiskAlert>,
    val actionPlan: List<ActionStep>,
    val isSampleOutput: Boolean = true
)

/**
 * Single AI boundary interface for strategic business analysis.
 * Backed by PlaceholderAiAnalystRepository until Firebase AI Logic is enabled.
 */
interface AiAnalystRepository {
    suspend fun generateStrategicOutlook(
        title: String,
        industry: Industry,
        horizon: ForecastHorizon,
        focusQuestion: String,
        stats: StatisticalAnalysisResult
    ): AiNarrativeOutput
}

class PlaceholderAiAnalystRepository : AiAnalystRepository {
    override suspend fun generateStrategicOutlook(
        title: String,
        industry: Industry,
        horizon: ForecastHorizon,
        focusQuestion: String,
        stats: StatisticalAnalysisResult
    ): AiNarrativeOutput {
        // Brief realistic processing pause for smooth progress feedback
        delay(350)

        val winner = stats.segments.firstOrNull()
        val runnerUp = stats.segments.getOrNull(1)
        val weakest = stats.segments.minByOrNull { it.growthPercent }

        val winnerName = winner?.name ?: "Core Business"
        val winnerGrowth = winner?.let { String.format("%.1f%%", it.growthPercent) } ?: "0.0%"
        val projGrowth = String.format("%.1f%%", stats.projectedGrowthPercent)
        val trendPhrase = when {
            stats.projectedGrowthPercent >= 25.0 -> "strong upward trajectory"
            stats.projectedGrowthPercent >= 6.0 -> "steady growth momentum"
            stats.projectedGrowthPercent >= -5.0 -> "flat to mixed demand"
            else -> "contraction risk"
        }

        val questionClause = if (focusQuestion.isNotBlank()) {
            " Focused on \"$focusQuestion\", prioritize $winnerName as the highest-leverage bet."
        } else ""

        val summary = buildString {
            append("[Sample Outlook] $title shows a $trendPhrase with a projected ")
            append("$projGrowth shift over the next ${horizon.label.lowercase()}. ")
            append("$winnerName leads future potential ($winnerGrowth historical pace")
            if (runnerUp != null) {
                append("), followed by ${runnerUp.name}.")
            } else {
                append(").")
            }
            append(questionClause)
        }

        val winnerReason = if (winner != null) {
            val marginNote = winner.marginPercent?.let {
                " and an estimated ${String.format("%.1f%%", it)} margin"
            }.orEmpty()
            "Opportunity score ${winner.opportunityScore}/100 with $winnerGrowth trend$marginNote. " +
                "Outperforms peer segments in ${industry.label} momentum."
        } else {
            "Primary growth driver based on submitted dataset."
        }

        val risks = buildList {
            if (weakest != null && weakest.growthPercent < 0.0) {
                add(
                    RiskAlert(
                        title = "Declining segment: ${weakest.name}",
                        detail = "${weakest.name} dropped ${String.format("%.1f%%", weakest.growthPercent)} across the observed window. Leaving spend unchanged may drag overall margin.",
                        severity = if (weakest.growthPercent < -15.0) RiskSeverity.HIGH else RiskSeverity.MEDIUM,
                        metricHint = "${String.format("%.1f%%", weakest.growthPercent)} trend"
                    )
                )
            }
            if (stats.stats.rSquared < 0.45 && stats.stats.periodCount >= 3) {
                add(
                    RiskAlert(
                        title = "Volatile forecast confidence",
                        detail = "Trend fit (R² = ${String.format("%.2f", stats.stats.rSquared)}) suggests seasonal spikes or uneven execution. Track monthly variance closely.",
                        severity = RiskSeverity.MEDIUM,
                        metricHint = "R² ${String.format("%.2f", stats.stats.rSquared)}"
                    )
                )
            }
            val topShare = winner?.sharePercent ?: 0.0
            if (topShare >= 48.0 && stats.segments.size >= 2) {
                add(
                    RiskAlert(
                        title = "Revenue concentration risk",
                        detail = "$winnerName contributes ${String.format("%.1f%%", topShare)} of total volume. Diversify into secondary growth bets to buffer shocks.",
                        severity = RiskSeverity.LOW,
                        metricHint = "${String.format("%.0f%%", topShare)} share"
                    )
                )
            }
            val lowMarginSeg = stats.segments.firstOrNull { (it.marginPercent ?: 100.0) < 28.0 }
            if (lowMarginSeg != null) {
                add(
                    RiskAlert(
                        title = "Tight margin on ${lowMarginSeg.name}",
                        detail = "Unit margin is ${String.format("%.1f%%", lowMarginSeg.marginPercent ?: 0.0)}. Review pricing, bundling, or supplier terms before scaling.",
                        severity = RiskSeverity.MEDIUM,
                        metricHint = "${String.format("%.1f%%", lowMarginSeg.marginPercent ?: 0.0)} margin"
                    )
                )
            }
            if (isEmpty()) {
                add(
                    RiskAlert(
                        title = "Monitor seasonality & data depth",
                        detail = "Add more historical periods (${stats.stats.periodCount} currently detected) to sharpen ${horizon.label.lowercase()} forecast accuracy.",
                        severity = RiskSeverity.LOW,
                        metricHint = "${stats.stats.periodCount} periods"
                    )
                )
            }
        }

        val watchTarget = stats.segments.firstOrNull { it.tier == OpportunityTier.WATCH }?.name
        val plan = buildList {
            add(
                ActionStep(
                    id = "step_1",
                    phase = "Days 1–30",
                    title = "Scale focus on $winnerName",
                    detail = "Shift top marketing and operational capacity to $winnerName to capture active demand momentum."
                )
            )
            if (runnerUp != null) {
                add(
                    ActionStep(
                        id = "step_2",
                        phase = "Days 1–30",
                        title = "Run growth experiment for ${runnerUp.name}",
                        detail = "Test a targeted offer or retention bundle to lift ${runnerUp.name} from its ${String.format("%.1f%%", runnerUp.sharePercent)} share."
                    )
                )
            }
            add(
                ActionStep(
                    id = "step_3",
                    phase = "Days 31–60",
                    title = if (stats.stats.hasCostData) "Defend high-margin unit economics" else "Add cost data for margin tracking",
                    detail = if (stats.stats.hasCostData) {
                        "Benchmark top-segment margins weekly and negotiate vendor terms on lower-margin lines."
                    } else {
                        "Include a Cost column in your next upload to separate profitable growth from volume-only sales."
                    }
                )
            )
            add(
                ActionStep(
                    id = "step_4",
                    phase = "Days 61–90",
                    title = if (watchTarget != null) "Re-evaluate $watchTarget" else "Review ${horizon.label.lowercase()} forecast checkpoints",
                    detail = if (watchTarget != null) {
                        "Set a turnaround KPI for $watchTarget; reallocate budget if trend stays negative after 60 days."
                    } else {
                        "Compare actual outcomes against projected trend line and refresh your forecast quarterly."
                    }
                )
            )
        }

        return AiNarrativeOutput(
            executiveSummary = summary,
            topWinnerName = winnerName,
            topWinnerReason = winnerReason,
            risks = risks,
            actionPlan = plan,
            isSampleOutput = true
        )
    }
}
