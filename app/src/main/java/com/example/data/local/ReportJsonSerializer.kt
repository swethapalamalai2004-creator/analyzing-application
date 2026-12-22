package com.example.data.local

import com.example.data.model.ActionStep
import com.example.data.model.BusinessReport
import com.example.data.model.DataQualityStats
import com.example.data.model.ForecastHorizon
import com.example.data.model.Industry
import com.example.data.model.OpportunityTier
import com.example.data.model.PeriodPoint
import com.example.data.model.RiskAlert
import com.example.data.model.RiskSeverity
import com.example.data.model.SegmentInsight
import com.example.data.model.TrendDirection
import org.json.JSONArray
import org.json.JSONObject

object ReportJsonSerializer {

    fun toJson(report: BusinessReport): String {
        val root = JSONObject().apply {
            put("id", report.id)
            put("title", report.title)
            put("industry", report.industry.name)
            put("horizon", report.horizon.name)
            put("focusQuestion", report.focusQuestion)
            put("rawData", report.rawData)
            put("createdAt", report.createdAt)
            put("isPinned", report.isPinned)
            put("isSampleAiOutlook", report.isSampleAiOutlook)
            put("healthScore", report.healthScore)
            put("projectedGrowthPercent", report.projectedGrowthPercent)
            put("overallGrowthPercent", report.overallGrowthPercent)
            put("trendDirection", report.trendDirection.name)
            put("executiveSummary", report.executiveSummary)
            put("topWinnerName", report.topWinnerName)
            put("topWinnerReason", report.topWinnerReason)
            put("currencySymbol", report.currencySymbol)

            put("timelinePoints", JSONArray().apply {
                report.timelinePoints.forEach { p ->
                    put(JSONObject().apply {
                        put("label", p.label)
                        put("value", p.value)
                        put("isForecast", p.isForecast)
                        put("lowBound", p.lowBound)
                        put("highBound", p.highBound)
                    })
                }
            })

            put("segments", JSONArray().apply {
                report.segments.forEach { s ->
                    put(JSONObject().apply {
                        put("name", s.name)
                        put("totalValue", s.totalValue)
                        put("latestValue", s.latestValue)
                        put("sharePercent", s.sharePercent)
                        put("growthPercent", s.growthPercent)
                        if (s.marginPercent != null) put("marginPercent", s.marginPercent)
                        put("volatilityPercent", s.volatilityPercent)
                        put("opportunityScore", s.opportunityScore)
                        put("tier", s.tier.name)
                        put("confidence", s.confidence)
                        put("rationale", s.rationale)
                        put("recommendation", s.recommendation)
                        put("history", JSONArray().apply {
                            s.history.forEach { put(it) }
                        })
                    })
                }
            })

            put("risks", JSONArray().apply {
                report.risks.forEach { r ->
                    put(JSONObject().apply {
                        put("title", r.title)
                        put("detail", r.detail)
                        put("severity", r.severity.name)
                        put("metricHint", r.metricHint)
                    })
                }
            })

            put("actionPlan", JSONArray().apply {
                report.actionPlan.forEach { a ->
                    put(JSONObject().apply {
                        put("id", a.id)
                        put("phase", a.phase)
                        put("title", a.title)
                        put("detail", a.detail)
                        put("isDone", a.isDone)
                    })
                }
            })

            put("stats", JSONObject().apply {
                val st = report.stats
                put("rowCount", st.rowCount)
                put("columnCount", st.columnCount)
                put("detectedFormat", st.detectedFormat)
                put("metricName", st.metricName)
                put("hasCostData", st.hasCostData)
                put("totalValue", st.totalValue)
                put("averageValue", st.averageValue)
                put("medianValue", st.medianValue)
                put("minValue", st.minValue)
                put("maxValue", st.maxValue)
                put("stdDev", st.stdDev)
                put("slopePerPeriod", st.slopePerPeriod)
                put("rSquared", st.rSquared)
                put("periodCount", st.periodCount)
                put("segmentCount", st.segmentCount)
            })
        }
        return root.toString()
    }

    fun fromJson(json: String): BusinessReport? = runCatching {
        val root = JSONObject(json)
        val timelineArr = root.optJSONArray("timelinePoints") ?: JSONArray()
        val timeline = (0 until timelineArr.length()).map { i ->
            val o = timelineArr.getJSONObject(i)
            PeriodPoint(
                label = o.optString("label"),
                value = o.optDouble("value", 0.0),
                isForecast = o.optBoolean("isForecast", false),
                lowBound = o.optDouble("lowBound", o.optDouble("value", 0.0)),
                highBound = o.optDouble("highBound", o.optDouble("value", 0.0))
            )
        }

        val segArr = root.optJSONArray("segments") ?: JSONArray()
        val segments = (0 until segArr.length()).map { i ->
            val o = segArr.getJSONObject(i)
            val histArr = o.optJSONArray("history") ?: JSONArray()
            val history = (0 until histArr.length()).map { h -> histArr.optDouble(h, 0.0) }
            SegmentInsight(
                name = o.optString("name"),
                totalValue = o.optDouble("totalValue", 0.0),
                latestValue = o.optDouble("latestValue", 0.0),
                sharePercent = o.optDouble("sharePercent", 0.0),
                growthPercent = o.optDouble("growthPercent", 0.0),
                marginPercent = if (o.has("marginPercent") && !o.isNull("marginPercent")) o.optDouble("marginPercent") else null,
                volatilityPercent = o.optDouble("volatilityPercent", 0.0),
                opportunityScore = o.optInt("opportunityScore", 50),
                tier = OpportunityTier.entries.firstOrNull { it.name == o.optString("tier") } ?: OpportunityTier.RISING_BET,
                confidence = o.optString("confidence", "Medium"),
                rationale = o.optString("rationale"),
                recommendation = o.optString("recommendation"),
                history = history
            )
        }

        val riskArr = root.optJSONArray("risks") ?: JSONArray()
        val risks = (0 until riskArr.length()).map { i ->
            val o = riskArr.getJSONObject(i)
            RiskAlert(
                title = o.optString("title"),
                detail = o.optString("detail"),
                severity = RiskSeverity.entries.firstOrNull { it.name == o.optString("severity") } ?: RiskSeverity.MEDIUM,
                metricHint = o.optString("metricHint")
            )
        }

        val planArr = root.optJSONArray("actionPlan") ?: JSONArray()
        val plan = (0 until planArr.length()).map { i ->
            val o = planArr.getJSONObject(i)
            ActionStep(
                id = o.optString("id"),
                phase = o.optString("phase"),
                title = o.optString("title"),
                detail = o.optString("detail"),
                isDone = o.optBoolean("isDone", false)
            )
        }

        val stObj = root.optJSONObject("stats") ?: JSONObject()
        val stats = DataQualityStats(
            rowCount = stObj.optInt("rowCount", 0),
            columnCount = stObj.optInt("columnCount", 0),
            detectedFormat = stObj.optString("detectedFormat", "CSV"),
            metricName = stObj.optString("metricName", "Value"),
            hasCostData = stObj.optBoolean("hasCostData", false),
            totalValue = stObj.optDouble("totalValue", 0.0),
            averageValue = stObj.optDouble("averageValue", 0.0),
            medianValue = stObj.optDouble("medianValue", 0.0),
            minValue = stObj.optDouble("minValue", 0.0),
            maxValue = stObj.optDouble("maxValue", 0.0),
            stdDev = stObj.optDouble("stdDev", 0.0),
            slopePerPeriod = stObj.optDouble("slopePerPeriod", 0.0),
            rSquared = stObj.optDouble("rSquared", 0.0),
            periodCount = stObj.optInt("periodCount", 0),
            segmentCount = stObj.optInt("segmentCount", 0)
        )

        BusinessReport(
            id = root.optString("id"),
            title = root.optString("title"),
            industry = Industry.entries.firstOrNull { it.name == root.optString("industry") } ?: Industry.OTHER,
            horizon = ForecastHorizon.entries.firstOrNull { it.name == root.optString("horizon") } ?: ForecastHorizon.TWELVE_MONTHS,
            focusQuestion = root.optString("focusQuestion"),
            rawData = root.optString("rawData"),
            createdAt = root.optLong("createdAt", System.currentTimeMillis()),
            isPinned = root.optBoolean("isPinned", false),
            isSampleAiOutlook = root.optBoolean("isSampleAiOutlook", true),
            healthScore = root.optInt("healthScore", 50),
            projectedGrowthPercent = root.optDouble("projectedGrowthPercent", 0.0),
            overallGrowthPercent = root.optDouble("overallGrowthPercent", 0.0),
            trendDirection = TrendDirection.entries.firstOrNull { it.name == root.optString("trendDirection") } ?: TrendDirection.FLAT_MIXED,
            executiveSummary = root.optString("executiveSummary"),
            topWinnerName = root.optString("topWinnerName"),
            topWinnerReason = root.optString("topWinnerReason"),
            currencySymbol = root.optString("currencySymbol"),
            timelinePoints = timeline,
            segments = segments,
            risks = risks,
            actionPlan = plan,
            stats = stats
        )
    }.getOrNull()
}
