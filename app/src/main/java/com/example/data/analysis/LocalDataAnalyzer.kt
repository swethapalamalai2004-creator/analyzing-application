package com.example.data.analysis

import com.example.data.model.DataQualityStats
import com.example.data.model.ForecastHorizon
import com.example.data.model.OpportunityTier
import com.example.data.model.ParsedPreview
import com.example.data.model.PeriodPoint
import com.example.data.model.SegmentInsight
import com.example.data.model.TrendDirection
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class StatisticalAnalysisResult(
    val currencySymbol: String,
    val healthScore: Int,
    val projectedGrowthPercent: Double,
    val overallGrowthPercent: Double,
    val trendDirection: TrendDirection,
    val timelinePoints: List<PeriodPoint>,
    val segments: List<SegmentInsight>,
    val stats: DataQualityStats
)

object LocalDataAnalyzer {

    private val currencyRegex = Regex("[₹$€£]")
    private val numberCleanRegex = Regex("[^0-9.-]")

    private val costHeaderKeywords = listOf("cost", "expense", "spend", "cogs", "budget", "loss")
    private val valueHeaderKeywords = listOf(
        "revenue", "sales", "mrr", "arr", "gmv", "income", "profit",
        "value", "amount", "total", "units", "orders", "users", "patients",
        "enrollments", "fees", "output", "demand", "bookings"
    )
    private val periodHeaderKeywords = listOf(
        "month", "quarter", "year", "week", "date", "period", "day", "time", "fy", "yr"
    )
    private val categoryHeaderKeywords = listOf(
        "category", "segment", "product", "branch", "service", "line", "channel",
        "region", "area", "department", "plan", "tier", "item", "name", "unit", "outlet"
    )

    fun detectCurrency(raw: String): String {
        return when {
            raw.contains("₹") -> "₹"
            raw.contains("€") -> "€"
            raw.contains("£") -> "£"
            raw.contains("$") -> "$"
            else -> ""
        }
    }

    fun preview(rawData: String): ParsedPreview {
        val cleaned = rawData.trim()
        if (cleaned.isEmpty()) {
            return ParsedPreview(
                isValid = false,
                rowCount = 0,
                columnCount = 0,
                segmentCount = 0,
                periodCount = 0,
                detectedFormat = "Empty",
                errorMessage = "Paste CSV, table rows, or key:value metrics."
            )
        }
        return runCatching {
            val result = analyze(cleaned, ForecastHorizon.TWELVE_MONTHS)
            ParsedPreview(
                isValid = true,
                rowCount = result.stats.rowCount,
                columnCount = result.stats.columnCount,
                segmentCount = result.stats.segmentCount,
                periodCount = result.stats.periodCount,
                detectedFormat = result.stats.detectedFormat
            )
        }.getOrElse { ex ->
            ParsedPreview(
                isValid = false,
                rowCount = 0,
                columnCount = 0,
                segmentCount = 0,
                periodCount = 0,
                detectedFormat = "Unrecognized",
                errorMessage = ex.message ?: "No numeric metrics detected."
            )
        }
    }

    fun analyze(
        rawData: String,
        horizon: ForecastHorizon
    ): StatisticalAnalysisResult {
        val lines = rawData.lines()
            .map { it.trim() }
            .filter { it.isNotBlank() && !it.startsWith("#") }

        require(lines.isNotEmpty()) { "Please enter business data containing numbers." }

        val currency = detectCurrency(rawData)
        val delimiter = detectDelimiter(lines)

        // Attempt structured delimited table first
        if (delimiter != null && lines.size >= 2) {
            val table = lines.map { splitRow(it, delimiter) }
                .filter { row -> row.any { it.isNotBlank() } }
            if (table.size >= 2 && table.first().size >= 2) {
                val parsed = parseStructuredTable(table, horizon, currency)
                if (parsed != null) return parsed
            }
        }

        // Fallback: free-form key:value / bullet lines with numbers
        return parseFreeFormLines(lines, horizon, currency)
    }

    private fun detectDelimiter(lines: List<String>): Char? {
        val candidates = listOf(',', '\t', ';', '|')
        var best: Char? = null
        var bestScore = 0
        val sample = lines.take(10)
        for (c in candidates) {
            val counts = sample.map { splitRow(it, c).size }
            val minCount = counts.minOrNull() ?: 0
            val consistent = counts.count { it == counts.first() && it >= 2 }
            if (minCount >= 2 && consistent >= sample.size / 2) {
                val score = consistent * counts.first()
                if (score > bestScore) {
                    bestScore = score
                    best = c
                }
            }
        }
        return best
    }

    private fun splitRow(line: String, delimiter: Char): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        for (ch in line) {
            when {
                ch == '"' -> inQuotes = !inQuotes
                ch == delimiter && !inQuotes -> {
                    result.add(current.toString().trim())
                    current.clear()
                }
                else -> current.append(ch)
            }
        }
        result.add(current.toString().trim())
        return result
    }

    private fun parseNumber(cell: String): Double? {
        val trimmed = cell.trim()
        if (trimmed.isEmpty()) return null
        val isPercent = trimmed.endsWith("%")
        var stripped = trimmed
            .replace(currencyRegex, "")
            .replace(",", "")
            .replace(" ", "")
        var multiplier = 1.0
        when {
            stripped.endsWith("k", ignoreCase = true) -> {
                multiplier = 1_000.0
                stripped = stripped.dropLast(1)
            }
            stripped.endsWith("m", ignoreCase = true) -> {
                multiplier = 1_000_000.0
                stripped = stripped.dropLast(1)
            }
            stripped.endsWith("b", ignoreCase = true) -> {
                multiplier = 1_000_000_000.0
                stripped = stripped.dropLast(1)
            }
        }
        stripped = stripped.replace(numberCleanRegex, "")
        val number = stripped.toDoubleOrNull() ?: return null
        return if (isPercent) number else number * multiplier
    }

    private fun looksLikeHeader(row: List<String>): Boolean {
        val numericCount = row.count { parseNumber(it) != null }
        return numericCount <= row.size / 3
    }

    private fun parseStructuredTable(
        table: List<List<String>>,
        horizon: ForecastHorizon,
        currency: String
    ): StatisticalAnalysisResult? {
        val hasHeader = looksLikeHeader(table.first())
        val headers = if (hasHeader) {
            table.first().mapIndexed { idx, h -> h.ifBlank { "Col ${idx + 1}" } }
        } else {
            List(table.first().size) { idx -> "Col ${idx + 1}" }
        }
        val dataRows = if (hasHeader) table.drop(1) else table
        if (dataRows.isEmpty()) return null

        val colCount = headers.size
        val numericColFlags = BooleanArray(colCount) { col ->
            val values = dataRows.mapNotNull { it.getOrNull(col) }.filter { it.isNotBlank() }
            if (values.isEmpty()) false
            else values.count { parseNumber(it) != null }.toDouble() / values.size >= 0.7
        }

        val numericCols = numericColFlags.indices.filter { numericColFlags[it] }
        if (numericCols.isEmpty()) return null

        val textCols = numericColFlags.indices.filter { !numericColFlags[it] }

        // Detect WIDE format: 1 text col (category) + >= 3 numeric cols representing periods
        val isWidePeriodTable = textCols.size == 1 &&
            numericCols.size >= 3 &&
            numericCols.none { idx ->
                val h = headers[idx].lowercase()
                costHeaderKeywords.any { it in h }
            }

        if (isWidePeriodTable) {
            return buildWidePeriodAnalysis(
                headers = headers,
                dataRows = dataRows,
                categoryCol = textCols.first(),
                periodCols = numericCols,
                horizon = horizon,
                currency = currency
            )
        }

        // Detect LONG format: period col + category col + value col (+ optional cost col)
        val periodCol = textCols.firstOrNull { idx ->
            periodHeaderKeywords.any { it in headers[idx].lowercase() }
        }
        val categoryCol = textCols.firstOrNull { idx ->
            idx != periodCol && categoryHeaderKeywords.any { it in headers[idx].lowercase() }
        } ?: textCols.firstOrNull { it != periodCol }

        val costCol = numericCols.firstOrNull { idx ->
            costHeaderKeywords.any { it in headers[idx].lowercase() }
        }
        val valueCol = numericCols.firstOrNull { idx ->
            idx != costCol && valueHeaderKeywords.any { it in headers[idx].lowercase() }
        } ?: numericCols.firstOrNull { idx -> idx != costCol }
            ?: numericCols.first()

        val metricName = headers.getOrElse(valueCol) { "Value" }

        // Sub-case A: Long format with both period and category columns
        if (periodCol != null && categoryCol != null) {
            return buildLongFormatAnalysis(
                headers = headers,
                dataRows = dataRows,
                periodCol = periodCol,
                categoryCol = categoryCol,
                valueCol = valueCol,
                costCol = costCol,
                metricName = metricName,
                horizon = horizon,
                currency = currency
            )
        }

        // Sub-case B: Single time series or category table (1 text col + value/cost cols)
        val labelCol = periodCol ?: categoryCol ?: 0
        val labels = dataRows.mapIndexed { idx, row ->
            row.getOrNull(labelCol)?.ifBlank { "Row ${idx + 1}" } ?: "Row ${idx + 1}"
        }
        val values = dataRows.map { row -> parseNumber(row.getOrNull(valueCol).orEmpty()) ?: 0.0 }
        val costs = costCol?.let { col ->
            dataRows.map { row -> parseNumber(row.getOrNull(col).orEmpty()) ?: 0.0 }
        }

        val isTimeSeries = periodCol != null || labels.all {
            Regex("^(q[1-4]|fy\\d+|20\\d{2}|jan|feb|mar|apr|may|jun|jul|aug|sep|oct|nov|dec|wk|week|m\\d+|month)", RegexOption.IGNORE_CASE)
                .containsMatchIn(it.trim())
        }

        if (isTimeSeries) {
            // Multiple numeric cols become segments
            val seriesMap = LinkedHashMap<String, MutableList<Double>>()
            val costMap = LinkedHashMap<String, MutableList<Double>>()
            if (numericCols.size >= 2 && costCol == null) {
                for (col in numericCols) {
                    seriesMap[headers[col]] = dataRows.map { parseNumber(it.getOrNull(col).orEmpty()) ?: 0.0 }.toMutableList()
                }
            } else {
                seriesMap[metricName] = values.toMutableList()
                if (costs != null) costMap[metricName] = costs.toMutableList()
            }
            return assembleReportMetrics(
                periodLabels = labels,
                segmentValues = seriesMap,
                segmentCosts = costMap,
                rowCount = dataRows.size,
                colCount = colCount,
                detectedFormat = "Time Series Table",
                metricName = metricName,
                hasCostData = costCol != null,
                horizon = horizon,
                currency = currency
            )
        } else {
            // Category snapshot table (each row is a segment, optional growth/cost cols)
            val total = values.sum().coerceAtLeast(1.0)
            val segments = dataRows.mapIndexed { idx, row ->
                val name = labels[idx]
                val v = values[idx]
                val c = costs?.getOrNull(idx)
                val margin = if (c != null && v > 0.0) ((v - c) / v) * 100.0 else null
                val extraGrowthCol = numericCols.firstOrNull { col ->
                    col != valueCol && col != costCol && headers[col].lowercase().let { "growth" in it || "change" in it || "%" in it }
                }
                val explicitGrowth = extraGrowthCol?.let { parseNumber(row.getOrNull(it).orEmpty()) }
                val growth = explicitGrowth ?: ((v - (values.average())) / values.average().coerceAtLeast(1.0)) * 20.0
                val share = (v / total) * 100.0
                val score = computeOpportunityScore(growth, share, margin, 10.0)
                val tier = classifyTier(growth, share)
                SegmentInsight(
                    name = name,
                    totalValue = v,
                    latestValue = v,
                    sharePercent = share,
                    growthPercent = growth,
                    marginPercent = margin,
                    volatilityPercent = 0.0,
                    opportunityScore = score,
                    tier = tier,
                    confidence = if (explicitGrowth != null) "High" else "Medium",
                    rationale = buildRationale(name, growth, share, margin, tier),
                    recommendation = buildRecommendation(name, tier, margin),
                    history = listOf(v)
                )
            }.sortedByDescending { it.opportunityScore }

            val avgVal = values.average()
            val pseudoTimeline = values.mapIndexed { idx, v ->
                PeriodPoint(label = labels[idx].take(10), value = v)
            }
            val avgGrowth = segments.map { it.growthPercent }.average().takeIf { !it.isNaN() } ?: 0.0
            val health = computeHealthScore(avgGrowth, 12.0, 0.45, segments.mapNotNull { it.marginPercent }.average().takeIf { !it.isNaN() })

            return StatisticalAnalysisResult(
                currencySymbol = currency,
                healthScore = health,
                projectedGrowthPercent = avgGrowth,
                overallGrowthPercent = avgGrowth,
                trendDirection = classifyTrend(avgGrowth),
                timelinePoints = pseudoTimeline,
                segments = segments,
                stats = computeStats(
                    allValues = values,
                    periodSeries = values,
                    rowCount = dataRows.size,
                    colCount = colCount,
                    detectedFormat = "Segment Snapshot Table",
                    metricName = metricName,
                    hasCostData = costCol != null,
                    periodCount = 1,
                    segmentCount = segments.size
                )
            )
        }
    }

    private fun buildWidePeriodAnalysis(
        headers: List<String>,
        dataRows: List<List<String>>,
        categoryCol: Int,
        periodCols: List<Int>,
        horizon: ForecastHorizon,
        currency: String
    ): StatisticalAnalysisResult {
        val periodLabels = periodCols.map { headers[it] }
        val segmentValues = LinkedHashMap<String, MutableList<Double>>()
        for ((idx, row) in dataRows.withIndex()) {
            val category = row.getOrNull(categoryCol)?.ifBlank { "Segment ${idx + 1}" } ?: "Segment ${idx + 1}"
            val list = periodCols.map { col -> parseNumber(row.getOrNull(col).orEmpty()) ?: 0.0 }.toMutableList()
            segmentValues[category] = list
        }
        return assembleReportMetrics(
            periodLabels = periodLabels,
            segmentValues = segmentValues,
            segmentCosts = emptyMap(),
            rowCount = dataRows.size,
            colCount = headers.size,
            detectedFormat = "Wide Period Matrix",
            metricName = "Value",
            hasCostData = false,
            horizon = horizon,
            currency = currency
        )
    }

    private fun buildLongFormatAnalysis(
        headers: List<String>,
        dataRows: List<List<String>>,
        periodCol: Int,
        categoryCol: Int,
        valueCol: Int,
        costCol: Int?,
        metricName: String,
        horizon: ForecastHorizon,
        currency: String
    ): StatisticalAnalysisResult {
        val periodOrder = LinkedHashSet<String>()
        val valueGrid = LinkedHashMap<String, LinkedHashMap<String, Double>>()
        val costGrid = LinkedHashMap<String, LinkedHashMap<String, Double>>()

        for (row in dataRows) {
            val period = row.getOrNull(periodCol)?.trim().orEmpty()
            val category = row.getOrNull(categoryCol)?.trim().orEmpty()
            val value = parseNumber(row.getOrNull(valueCol).orEmpty()) ?: continue
            if (period.isEmpty() || category.isEmpty()) continue
            periodOrder.add(period)
            val segMap = valueGrid.getOrPut(category) { LinkedHashMap() }
            segMap[period] = (segMap[period] ?: 0.0) + value

            if (costCol != null) {
                val cost = parseNumber(row.getOrNull(costCol).orEmpty()) ?: 0.0
                val cMap = costGrid.getOrPut(category) { LinkedHashMap() }
                cMap[period] = (cMap[period] ?: 0.0) + cost
            }
        }

        val periodLabels = periodOrder.toList()
        val segmentValues = LinkedHashMap<String, MutableList<Double>>()
        val segmentCosts = LinkedHashMap<String, MutableList<Double>>()
        for ((cat, pMap) in valueGrid) {
            segmentValues[cat] = periodLabels.map { pMap[it] ?: 0.0 }.toMutableList()
            if (costCol != null) {
                val cMap = costGrid[cat]
                segmentCosts[cat] = periodLabels.map { cMap?.get(it) ?: 0.0 }.toMutableList()
            }
        }

        return assembleReportMetrics(
            periodLabels = periodLabels,
            segmentValues = segmentValues,
            segmentCosts = segmentCosts,
            rowCount = dataRows.size,
            colCount = headers.size,
            detectedFormat = "Long Time-Series CSV",
            metricName = metricName,
            hasCostData = costCol != null,
            horizon = horizon,
            currency = currency
        )
    }

    private fun parseFreeFormLines(
        lines: List<String>,
        horizon: ForecastHorizon,
        currency: String
    ): StatisticalAnalysisResult {
        val numberRegex = Regex("[-+]?[$₹€£]?\\d[\\d,.]*[kKmMbB%]?")
        val parsed = mutableListOf<Triple<String, Double, Double?>>()

        for (line in lines) {
            val matches = numberRegex.findAll(line).map { it.value }.toList()
            if (matches.isEmpty()) continue
            val valueToken = matches.firstOrNull { !it.endsWith("%") } ?: matches.first()
            val growthToken = matches.firstOrNull { it.endsWith("%") }
            val value = parseNumber(valueToken) ?: continue
            val growth = growthToken?.let { parseNumber(it) }
            val rawLabel = line
                .substringBefore(':')
                .substringBefore('=')
                .replace(numberRegex, "")
                .trim(' ', '-', '•', '*', ',', ':', ';')
                .ifBlank { "Item ${parsed.size + 1}" }
            parsed.add(Triple(rawLabel.take(28), value, growth))
        }

        require(parsed.isNotEmpty()) {
            "No numeric values found. Add numbers like revenue, sales, or percentages."
        }

        val values = parsed.map { it.second }
        val total = values.sum().coerceAtLeast(1.0)
        val avg = values.average().coerceAtLeast(1.0)

        val segments = parsed.map { (name, value, explicitGrowth) ->
            val growth = explicitGrowth ?: (((value - avg) / avg) * 18.0)
            val share = (value / total) * 100.0
            val score = computeOpportunityScore(growth, share, null, 12.0)
            val tier = classifyTier(growth, share)
            SegmentInsight(
                name = name,
                totalValue = value,
                latestValue = value,
                sharePercent = share,
                growthPercent = growth,
                marginPercent = null,
                volatilityPercent = 0.0,
                opportunityScore = score,
                tier = tier,
                confidence = if (explicitGrowth != null) "Medium" else "Low",
                rationale = buildRationale(name, growth, share, null, tier),
                recommendation = buildRecommendation(name, tier, null),
                history = listOf(value)
            )
        }.sortedByDescending { it.opportunityScore }

        val avgGrowth = segments.map { it.growthPercent }.average().takeIf { !it.isNaN() } ?: 0.0
        val timeline = parsed.mapIndexed { idx, (label, value, _) ->
            PeriodPoint(label = label.take(8).ifBlank { "P${idx + 1}" }, value = value)
        }
        val health = computeHealthScore(avgGrowth, 14.0, 0.5, null)

        return StatisticalAnalysisResult(
            currencySymbol = currency,
            healthScore = health,
            projectedGrowthPercent = avgGrowth,
            overallGrowthPercent = avgGrowth,
            trendDirection = classifyTrend(avgGrowth),
            timelinePoints = timeline,
            segments = segments,
            stats = computeStats(
                allValues = values,
                periodSeries = values,
                rowCount = parsed.size,
                colCount = 2,
                detectedFormat = "Free-Form Metrics",
                metricName = "Value",
                hasCostData = false,
                periodCount = 1,
                segmentCount = segments.size
            )
        )
    }

    private fun assembleReportMetrics(
        periodLabels: List<String>,
        segmentValues: Map<String, List<Double>>,
        segmentCosts: Map<String, List<Double>>,
        rowCount: Int,
        colCount: Int,
        detectedFormat: String,
        metricName: String,
        hasCostData: Boolean,
        horizon: ForecastHorizon,
        currency: String
    ): StatisticalAnalysisResult {
        require(segmentValues.isNotEmpty() && periodLabels.isNotEmpty()) {
            "Insufficient structured rows to build a forecast."
        }

        val periodTotals = periodLabels.indices.map { pIdx ->
            segmentValues.values.sumOf { it.getOrElse(pIdx) { 0.0 } }
        }

        val reg = linearRegression(periodTotals)
        val residualStd = computeResidualStdDev(periodTotals, reg.slope, reg.intercept)

        val timeline = mutableListOf<PeriodPoint>()
        periodLabels.forEachIndexed { idx, label ->
            timeline.add(
                PeriodPoint(
                    label = label.take(8),
                    value = periodTotals[idx],
                    isForecast = false,
                    lowBound = periodTotals[idx],
                    highBound = periodTotals[idx]
                )
            )
        }

        val forecastSteps = horizon.steps
        val lastIndex = periodTotals.size - 1
        val lastActual = periodTotals.lastOrNull() ?: 0.0
        for (step in 1..forecastSteps) {
            val x = (lastIndex + step).toDouble()
            val rawPred = reg.slope * x + reg.intercept
            val pred = rawPred.coerceAtLeast(0.0)
            val spread = max(residualStd * sqrt(step.toDouble()), abs(pred) * 0.06 * step)
            val fLabel = "${horizon.unitLabel}+$step"
            timeline.add(
                PeriodPoint(
                    label = fLabel,
                    value = pred,
                    isForecast = true,
                    lowBound = (pred - spread).coerceAtLeast(0.0),
                    highBound = pred + spread
                )
            )
        }

        val firstTotal = periodTotals.firstOrNull()?.takeIf { it != 0.0 } ?: 1.0
        val overallGrowth = ((lastActual - firstTotal) / abs(firstTotal)) * 100.0
        val finalForecast = timeline.last().value
        val projectedGrowth = if (lastActual > 0.0) {
            ((finalForecast - lastActual) / lastActual) * 100.0
        } else 0.0

        val grandTotal = segmentValues.values.sumOf { it.sum() }.coerceAtLeast(1.0)
        val insights = segmentValues.map { (name, series) ->
            val segTotal = series.sum()
            val latest = series.lastOrNull() ?: 0.0
            val first = series.firstOrNull()?.takeIf { it != 0.0 }
            val segGrowth = if (first != null && series.size >= 2) {
                ((latest - first) / abs(first)) * 100.0
            } else 0.0
            val share = (segTotal / grandTotal) * 100.0
            val costs = segmentCosts[name]
            val totalCost = costs?.sum()
            val margin = if (totalCost != null && segTotal > 0.0) {
                ((segTotal - totalCost) / segTotal) * 100.0
            } else null
            val mean = series.average().takeIf { !it.isNaN() } ?: 0.0
            val volatility = if (mean > 0.0 && series.size >= 2) {
                (stdDev(series) / mean) * 100.0
            } else 0.0
            val score = computeOpportunityScore(segGrowth, share, margin, volatility)
            val tier = classifyTier(segGrowth, share)
            val confidence = when {
                series.size >= 5 && volatility < 28.0 -> "High"
                series.size >= 3 -> "Medium"
                else -> "Low"
            }

            SegmentInsight(
                name = name,
                totalValue = segTotal,
                latestValue = latest,
                sharePercent = share,
                growthPercent = segGrowth,
                marginPercent = margin,
                volatilityPercent = volatility,
                opportunityScore = score,
                tier = tier,
                confidence = confidence,
                rationale = buildRationale(name, segGrowth, share, margin, tier),
                recommendation = buildRecommendation(name, tier, margin),
                history = series
            )
        }.sortedByDescending { it.opportunityScore }

        val avgMargin = insights.mapNotNull { it.marginPercent }.takeIf { it.isNotEmpty() }?.average()
        val seriesVolatility = if (periodTotals.average() > 0.0) {
            (stdDev(periodTotals) / periodTotals.average()) * 100.0
        } else 0.0
        val health = computeHealthScore(projectedGrowth, seriesVolatility, reg.rSquared, avgMargin)

        val stats = computeStats(
            allValues = segmentValues.values.flatten(),
            periodSeries = periodTotals,
            rowCount = rowCount,
            colCount = colCount,
            detectedFormat = detectedFormat,
            metricName = metricName,
            hasCostData = hasCostData,
            periodCount = periodLabels.size,
            segmentCount = insights.size
        ).copy(
            slopePerPeriod = reg.slope,
            rSquared = reg.rSquared
        )

        return StatisticalAnalysisResult(
            currencySymbol = currency,
            healthScore = health,
            projectedGrowthPercent = projectedGrowth,
            overallGrowthPercent = overallGrowth,
            trendDirection = classifyTrend(projectedGrowth),
            timelinePoints = timeline,
            segments = insights,
            stats = stats
        )
    }

    private data class Regression(val slope: Double, val intercept: Double, val rSquared: Double)

    private fun linearRegression(y: List<Double>): Regression {
        val n = y.size
        if (n < 2) return Regression(0.0, y.firstOrNull() ?: 0.0, 0.0)
        val xMean = (n - 1) / 2.0
        val yMean = y.average()
        var num = 0.0
        var den = 0.0
        for (i in 0 until n) {
            val dx = i - xMean
            num += dx * (y[i] - yMean)
            den += dx * dx
        }
        val slope = if (den != 0.0) num / den else 0.0
        val intercept = yMean - slope * xMean
        var ssTot = 0.0
        var ssRes = 0.0
        for (i in 0 until n) {
            val pred = slope * i + intercept
            ssRes += (y[i] - pred).pow(2)
            ssTot += (y[i] - yMean).pow(2)
        }
        val r2 = if (ssTot > 0.0) (1.0 - ssRes / ssTot).coerceIn(0.0, 1.0) else 0.0
        return Regression(slope, intercept, r2)
    }

    private fun computeResidualStdDev(y: List<Double>, slope: Double, intercept: Double): Double {
        if (y.size < 3) return y.average() * 0.08
        val residuals = y.mapIndexed { idx, value -> value - (slope * idx + intercept) }
        val variance = residuals.sumOf { it * it } / (y.size - 2)
        return sqrt(variance.coerceAtLeast(0.0))
    }

    private fun stdDev(values: List<Double>): Double {
        if (values.size < 2) return 0.0
        val mean = values.average()
        val variance = values.sumOf { (it - mean).pow(2) } / values.size
        return sqrt(variance)
    }

    private fun computeOpportunityScore(
        growthPercent: Double,
        sharePercent: Double,
        marginPercent: Double?,
        volatilityPercent: Double
    ): Int {
        val growthScore = ((growthPercent + 25.0) / 100.0 * 50.0).coerceIn(0.0, 52.0)
        val shareScore = (sharePercent / 40.0 * 24.0).coerceIn(2.0, 24.0)
        val marginScore = if (marginPercent != null) {
            (marginPercent / 60.0 * 18.0).coerceIn(0.0, 18.0)
        } else 10.0
        val stabilityScore = (12.0 - (volatilityPercent / 5.0)).coerceIn(0.0, 12.0)
        return (growthScore + shareScore + marginScore + stabilityScore).roundToInt().coerceIn(8, 98)
    }

    private fun classifyTier(growthPercent: Double, sharePercent: Double): OpportunityTier {
        return when {
            growthPercent >= 18.0 && sharePercent >= 18.0 -> OpportunityTier.STAR
            growthPercent >= 12.0 -> OpportunityTier.RISING_BET
            sharePercent >= 18.0 && growthPercent >= -4.0 -> OpportunityTier.CASH_COW
            else -> OpportunityTier.WATCH
        }
    }

    private fun classifyTrend(growthPercent: Double): TrendDirection {
        return when {
            growthPercent >= 25.0 -> TrendDirection.STRONG_GROWTH
            growthPercent >= 6.0 -> TrendDirection.STEADY_GROWTH
            growthPercent >= -5.0 -> TrendDirection.FLAT_MIXED
            else -> TrendDirection.DECLINING
        }
    }

    private fun computeHealthScore(
        projectedGrowth: Double,
        volatility: Double,
        rSquared: Double,
        avgMargin: Double?
    ): Int {
        val growthPart = ((projectedGrowth + 20.0) / 60.0 * 42.0).coerceIn(4.0, 44.0)
        val consistencyPart = (rSquared * 22.0).coerceIn(4.0, 22.0)
        val stabilityPart = (18.0 - (volatility / 4.0)).coerceIn(4.0, 18.0)
        val marginPart = if (avgMargin != null) {
            (avgMargin / 55.0 * 16.0).coerceIn(2.0, 16.0)
        } else 10.0
        return (growthPart + consistencyPart + stabilityPart + marginPart).roundToInt().coerceIn(15, 97)
    }

    private fun computeStats(
        allValues: List<Double>,
        periodSeries: List<Double>,
        rowCount: Int,
        colCount: Int,
        detectedFormat: String,
        metricName: String,
        hasCostData: Boolean,
        periodCount: Int,
        segmentCount: Int
    ): DataQualityStats {
        val sorted = periodSeries.sorted()
        val median = if (sorted.isEmpty()) 0.0 else if (sorted.size % 2 == 1) {
            sorted[sorted.size / 2]
        } else {
            (sorted[sorted.size / 2 - 1] + sorted[sorted.size / 2]) / 2.0
        }
        val reg = linearRegression(periodSeries)
        return DataQualityStats(
            rowCount = rowCount,
            columnCount = colCount,
            detectedFormat = detectedFormat,
            metricName = metricName,
            hasCostData = hasCostData,
            totalValue = allValues.sum(),
            averageValue = periodSeries.average().takeIf { !it.isNaN() } ?: 0.0,
            medianValue = median,
            minValue = periodSeries.minOrNull() ?: 0.0,
            maxValue = periodSeries.maxOrNull() ?: 0.0,
            stdDev = stdDev(periodSeries),
            slopePerPeriod = reg.slope,
            rSquared = reg.rSquared,
            periodCount = periodCount,
            segmentCount = segmentCount
        )
    }

    private fun buildRationale(
        name: String,
        growth: Double,
        share: Double,
        margin: Double?,
        tier: OpportunityTier
    ): String {
        val gStr = String.format("%.1f%%", growth)
        val sStr = String.format("%.1f%%", share)
        val mPart = margin?.let { " with ${String.format("%.1f%%", it)} margin" }.orEmpty()
        return when (tier) {
            OpportunityTier.STAR -> "$name leads momentum ($gStr change) while holding $sStr share$mPart."
            OpportunityTier.RISING_BET -> "$name is accelerating rapidly ($gStr) from a $sStr base$mPart — strong future upside."
            OpportunityTier.CASH_COW -> "$name drives steady scale ($sStr share) with $gStr movement$mPart."
            OpportunityTier.WATCH -> "$name slowed to $gStr on $sStr share$mPart; needs repositioning or cost control."
        }
    }

    private fun buildRecommendation(name: String, tier: OpportunityTier, margin: Double?): String {
        return when (tier) {
            OpportunityTier.STAR -> "Increase budget and inventory behind $name to capture compounding demand."
            OpportunityTier.RISING_BET -> "Double down on acquisition experiments for $name before competitors follow."
            OpportunityTier.CASH_COW -> if (margin != null && margin < 32.0) {
                "Protect $name share while improving unit margin via pricing or supplier terms."
            } else {
                "Reinvest surplus profit from $name into your fastest-growing segments."
            }
            OpportunityTier.WATCH -> "Audit churn, pricing, and customer fit in $name; prune low-return spend."
        }
    }
}
