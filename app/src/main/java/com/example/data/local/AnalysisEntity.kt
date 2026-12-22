package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "analyses")
data class AnalysisEntity(
    @PrimaryKey val id: String,
    val title: String,
    val industryName: String,
    val createdAt: Long,
    val isPinned: Boolean,
    val healthScore: Int,
    val projectedGrowthPercent: Double,
    val topWinnerName: String,
    val reportJson: String
)
