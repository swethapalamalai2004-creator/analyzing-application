package com.example.data.repository

import com.example.data.local.AnalysisDao
import com.example.data.local.AnalysisEntity
import com.example.data.local.ReportJsonSerializer
import com.example.data.model.BusinessReport
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class AnalysisRepository(private val dao: AnalysisDao) {
    val reports: Flow<List<BusinessReport>> = dao.observeAll().map { entities ->
        entities.mapNotNull { ReportJsonSerializer.fromJson(it.reportJson) }
    }

    suspend fun save(report: BusinessReport) {
        dao.upsert(
            AnalysisEntity(
                id = report.id,
                title = report.title,
                industryName = report.industry.name,
                createdAt = report.createdAt,
                isPinned = report.isPinned,
                healthScore = report.healthScore,
                projectedGrowthPercent = report.projectedGrowthPercent,
                topWinnerName = report.topWinnerName,
                reportJson = ReportJsonSerializer.toJson(report)
            )
        )
    }

    suspend fun setPinned(report: BusinessReport, pinned: Boolean) {
        val updated = report.copy(isPinned = pinned)
        save(updated)
    }

    suspend fun delete(id: String) {
        dao.deleteById(id)
    }
}
