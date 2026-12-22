package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.BusinessReport
import com.example.ui.components.Formatters
import com.example.ui.components.ReportSummaryCard
import com.example.ui.theme.ForesightTheme
import com.example.ui.theme.MonoFontFamily

private enum class ReportSort(val label: String) {
    NEWEST("Newest"),
    HIGHEST_GROWTH("Top Growth"),
    HEALTH_SCORE("Health Score")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    reports: List<BusinessReport>,
    onOpenReport: (String) -> Unit,
    onTogglePin: (BusinessReport) -> Unit,
    onDeleteReport: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    var sort by remember { mutableStateOf(ReportSort.NEWEST) }
    var compareMode by remember { mutableStateOf(false) }
    val selectedCompareIds = remember { mutableStateListOf<String>() }
    var showCompareSheet by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<BusinessReport?>(null) }

    val filtered = remember(reports, query, sort) {
        val q = query.trim().lowercase()
        val matched = if (q.isEmpty()) reports else reports.filter { r ->
            r.title.lowercase().contains(q) ||
                r.industry.label.lowercase().contains(q) ||
                r.topWinnerName.lowercase().contains(q)
        }
        when (sort) {
            ReportSort.NEWEST -> matched.sortedWith(compareByDescending<BusinessReport> { it.isPinned }.thenByDescending { it.createdAt })
            ReportSort.HIGHEST_GROWTH -> matched.sortedByDescending { it.projectedGrowthPercent }
            ReportSort.HEALTH_SCORE -> matched.sortedByDescending { it.healthScore }
        }
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(stringResource(R.string.report_delete_confirm_title)) },
            text = { Text(stringResource(R.string.report_delete_confirm_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteReport(target.id)
                        selectedCompareIds.remove(target.id)
                        pendingDelete = null
                    }
                ) {
                    Text(
                        text = stringResource(R.string.report_delete_confirm),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(stringResource(R.string.report_cancel))
                }
            }
        )
    }

    if (showCompareSheet && selectedCompareIds.size == 2) {
        val first = reports.firstOrNull { it.id == selectedCompareIds[0] }
        val second = reports.firstOrNull { it.id == selectedCompareIds[1] }
        if (first != null && second != null) {
            ModalBottomSheet(onDismissRequest = { showCompareSheet = false }) {
                ComparisonSheetContent(first = first, second = second)
            }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.history_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (reports.size >= 2) {
                    OutlinedButton(
                        onClick = {
                            if (compareMode && selectedCompareIds.size == 2) {
                                showCompareSheet = true
                            } else {
                                compareMode = !compareMode
                                if (!compareMode) selectedCompareIds.clear()
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("history_compare_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CompareArrows,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (compareMode) {
                                if (selectedCompareIds.size == 2) "View (2)" else "Pick (${selectedCompareIds.size}/2)"
                            } else {
                                stringResource(R.string.history_compare)
                            }
                        )
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(stringResource(R.string.history_search_hint)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("history_search_input")
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReportSort.entries.forEach { option ->
                    FilterChip(
                        selected = sort == option,
                        onClick = { sort = option },
                        label = { Text(option.label) }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(38.dp)
                        )
                        Text(
                            text = stringResource(R.string.history_empty_title),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = stringResource(R.string.history_empty_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { report ->
                val isSelected = selectedCompareIds.contains(report.id)
                ReportSummaryCard(
                    report = report,
                    isSelectedForCompare = compareMode && isSelected,
                    onClick = {
                        if (compareMode) {
                            if (isSelected) {
                                selectedCompareIds.remove(report.id)
                            } else if (selectedCompareIds.size < 2) {
                                selectedCompareIds.add(report.id)
                                if (selectedCompareIds.size == 2) {
                                    showCompareSheet = true
                                }
                            }
                        } else {
                            onOpenReport(report.id)
                        }
                    },
                    onPinToggle = if (!compareMode) ({ onTogglePin(report) }) else null,
                    onDelete = if (!compareMode) ({ pendingDelete = report }) else null
                )
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun ComparisonSheetContent(
    first: BusinessReport,
    second: BusinessReport
) {
    val ext = ForesightTheme.extendedColors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = stringResource(R.string.history_compare_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = first.title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = second.title,
                style = MaterialTheme.typography.titleSmall,
                color = ext.positive,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
        CompareRow("Health Score", "${first.healthScore}/100", "${second.healthScore}/100")
        CompareRow("Projected Growth", Formatters.signedPercent(first.projectedGrowthPercent), Formatters.signedPercent(second.projectedGrowthPercent))
        CompareRow("Historical Growth", Formatters.signedPercent(first.overallGrowthPercent), Formatters.signedPercent(second.overallGrowthPercent))
        CompareRow("Horizon", first.horizon.label, second.horizon.label)
        CompareRow("Top Winner", first.topWinnerName, second.topWinnerName)
        CompareRow("Total Volume", Formatters.compactNumber(first.stats.totalValue, first.currencySymbol), Formatters.compactNumber(second.stats.totalValue, second.currencySymbol))
        CompareRow("Fit (R²)", String.format("%.2f", first.stats.rSquared), String.format("%.2f", second.stats.rSquared))
    }
}

@Composable
private fun CompareRow(label: String, left: String, right: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = left,
                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = right,
                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
