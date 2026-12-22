package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingFlat
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.BusinessReport
import com.example.data.model.OpportunityTier
import com.example.data.model.RiskSeverity
import com.example.ui.theme.ForesightTheme
import com.example.ui.theme.MonoFontFamily

@Composable
fun SampleAiNoticeBanner(
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val ext = ForesightTheme.extendedColors
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = ext.warningContainer.copy(alpha = 0.65f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, ext.warning.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = if (compact) 8.dp else 11.dp),
            verticalAlignment = if (compact) Alignment.CenterVertically else Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = null,
                tint = ext.onWarningContainer,
                modifier = Modifier.size(18.dp).padding(top = if (compact) 0.dp else 1.dp)
            )
            if (compact) {
                Text(
                    text = stringResource(R.string.notice_sample_ai_short),
                    style = MaterialTheme.typography.labelMedium,
                    color = ext.onWarningContainer
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.notice_sample_ai_title),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = ext.onWarningContainer
                    )
                    Text(
                        text = stringResource(R.string.notice_sample_ai_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.onWarningContainer.copy(alpha = 0.92f)
                    )
                }
            }
        }
    }
}

@Composable
fun TierBadge(tier: OpportunityTier, modifier: Modifier = Modifier) {
    val ext = ForesightTheme.extendedColors
    val (bg, fg) = when (tier) {
        OpportunityTier.STAR -> ext.positiveContainer to ext.onPositiveContainer
        OpportunityTier.RISING_BET -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        OpportunityTier.CASH_COW -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
        OpportunityTier.WATCH -> ext.warningContainer to ext.onWarningContainer
    }
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = tier.label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun SeverityBadge(severity: RiskSeverity, modifier: Modifier = Modifier) {
    val ext = ForesightTheme.extendedColors
    val (bg, fg) = when (severity) {
        RiskSeverity.HIGH -> ext.negativeContainer to ext.onNegativeContainer
        RiskSeverity.MEDIUM -> ext.warningContainer to ext.onWarningContainer
        RiskSeverity.LOW -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = severity.label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun TrendPill(growthPercent: Double, modifier: Modifier = Modifier) {
    val ext = ForesightTheme.extendedColors
    val (bg, fg, icon) = when {
        growthPercent >= 5.0 -> Triple(
            ext.positiveContainer,
            ext.onPositiveContainer,
            Icons.AutoMirrored.Rounded.TrendingUp
        )
        growthPercent <= -5.0 -> Triple(
            ext.negativeContainer,
            ext.onNegativeContainer,
            Icons.AutoMirrored.Rounded.TrendingDown
        )
        else -> Triple(
            ext.warningContainer,
            ext.onWarningContainer,
            Icons.AutoMirrored.Rounded.TrendingFlat
        )
    }
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(20.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = Formatters.signedPercent(growthPercent),
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                fontWeight = FontWeight.Bold,
                color = fg
            )
        }
    }
}

@Composable
fun MetricStatTile(
    label: String,
    value: String,
    accentPositive: Boolean = false,
    modifier: Modifier = Modifier
) {
    val ext = ForesightTheme.extendedColors
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily),
                fontWeight = FontWeight.Bold,
                color = if (accentPositive) ext.positive else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ReportSummaryCard(
    report: BusinessReport,
    onClick: () -> Unit,
    onPinToggle: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    isSelectedForCompare: Boolean = false,
    modifier: Modifier = Modifier
) {
    val ext = ForesightTheme.extendedColors
    Card(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .testTag("report_card_${report.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelectedForCompare) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        border = BorderStroke(
            width = if (isSelectedForCompare) 2.dp else 1.dp,
            color = if (isSelectedForCompare) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (report.isPinned) {
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = "Pinned",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = report.industry.label.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "· ${report.horizon.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = report.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                TrendPill(growthPercent = report.projectedGrowthPercent)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = ext.positive,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Top future bet: ${report.topWinnerName}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "Health ${report.healthScore}/100 · ${Formatters.shortDate(report.createdAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                SparklineChart(
                    points = report.timelinePoints.map { it.value },
                    isPositive = report.projectedGrowthPercent >= 0.0
                )
            }

            if (onPinToggle != null || onDelete != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onPinToggle != null) {
                        IconButton(onClick = onPinToggle) {
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = if (report.isPinned) stringResource(R.string.report_unpin) else stringResource(R.string.report_pin),
                                tint = if (report.isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    if (onDelete != null) {
                        IconButton(onClick = onDelete) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = stringResource(R.string.report_delete),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
