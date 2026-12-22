package com.example.ui.components

import com.example.data.model.BusinessReport
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object Formatters {
    fun compactNumber(value: Double, currency: String = ""): String {
        val sign = if (value < 0) "-" else ""
        val absVal = abs(value)
        val formatted = when {
            absVal >= 1_000_000_000 -> String.format(Locale.US, "%.2fB", absVal / 1_000_000_000)
            absVal >= 1_000_000 -> String.format(Locale.US, "%.2fM", absVal / 1_000_000)
            absVal >= 1_000 -> String.format(Locale.US, "%.1fK", absVal / 1_000)
            absVal >= 100 -> String.format(Locale.US, "%.0f", absVal)
            else -> String.format(Locale.US, "%.1f", absVal)
        }
        return "$sign$currency$formatted"
    }

    fun signedPercent(value: Double): String {
        val prefix = if (value > 0.05) "+" else ""
        return String.format(Locale.US, "%s%.1f%%", prefix, value)
    }

    fun shortDate(timestamp: Long): String {
        return SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date(timestamp))
    }

    fun buildShareSummary(report: BusinessReport): String = buildString {
        appendLine("Foresight Business Analysis: ${report.title}")
        appendLine("Industry: ${report.industry.label} · Horizon: ${report.horizon.label}")
        appendLine("Health Score: ${report.healthScore}/100")
        appendLine("Projected Growth: ${signedPercent(report.projectedGrowthPercent)} (${report.trendDirection.label})")
        appendLine()
        appendLine("Executive Outlook:")
        appendLine(report.executiveSummary)
        appendLine()
        appendLine("Top Future Winning Areas:")
        report.segments.take(4).forEachIndexed { idx, s ->
            appendLine("${idx + 1}. ${s.name} — Score ${s.opportunityScore}/100 (${signedPercent(s.growthPercent)} trend, ${String.format(Locale.US, "%.1f%%", s.sharePercent)} share)")
        }
        if (report.isSampleAiOutlook) {
            appendLine()
            appendLine("Note: Narrative insights are sample outlook templates; statistical metrics and projections were calculated directly from your dataset.")
        }
    }
}
