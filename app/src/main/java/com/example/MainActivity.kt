package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddChart
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.rounded.AddChart
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.ai.PlaceholderAiAnalystRepository
import com.example.data.local.ForesightDatabase
import com.example.data.repository.AnalysisRepository
import com.example.ui.screens.AnalyzeScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.OpportunitiesScreen
import com.example.ui.screens.ReportScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.AppTab
import com.example.ui.viewmodel.ForesightViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val db = ForesightDatabase.getInstance(applicationContext)
        val repository = AnalysisRepository(db.analysisDao())
        val aiRepository = PlaceholderAiAnalystRepository()

        setContent {
            MyApplicationTheme {
                val viewModel: ForesightViewModel = viewModel(
                    factory = ForesightViewModel.Factory(repository, aiRepository)
                )
                ForesightApp(viewModel = viewModel)
            }
        }
    }
}

private data class NavDestination(
    val tab: AppTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val navDestinations = listOf(
    NavDestination(
        tab = AppTab.HOME,
        labelRes = R.string.nav_home,
        selectedIcon = Icons.Rounded.Dashboard,
        unselectedIcon = Icons.Outlined.Dashboard,
        testTag = "nav_home"
    ),
    NavDestination(
        tab = AppTab.ANALYZE,
        labelRes = R.string.nav_analyze,
        selectedIcon = Icons.Rounded.AddChart,
        unselectedIcon = Icons.Outlined.AddChart,
        testTag = "nav_analyze"
    ),
    NavDestination(
        tab = AppTab.OPPORTUNITIES,
        labelRes = R.string.nav_opportunities,
        selectedIcon = Icons.Rounded.AutoAwesome,
        unselectedIcon = Icons.Outlined.AutoAwesome,
        testTag = "nav_opportunities"
    ),
    NavDestination(
        tab = AppTab.HISTORY,
        labelRes = R.string.nav_history,
        selectedIcon = Icons.Rounded.FolderOpen,
        unselectedIcon = Icons.Outlined.FolderOpen,
        testTag = "nav_history"
    )
)

@Composable
private fun ForesightApp(viewModel: ForesightViewModel) {
    val reports by viewModel.reports.collectAsStateWithLifecycle()
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val activeReport by viewModel.activeReport.collectAsStateWithLifecycle()
    val formState by viewModel.formState.collectAsStateWithLifecycle()

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        if (activeReport != null) {
            val report = activeReport!!
            ReportScreen(
                report = report,
                onBack = viewModel::closeReport,
                onTogglePin = { viewModel.togglePin(report) },
                onDelete = { viewModel.deleteReport(report.id) },
                onToggleActionStep = { stepId -> viewModel.toggleActionStep(report, stepId) },
                modifier = Modifier.fillMaxSize()
            )
            return@Surface
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            if (useRail) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                ) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        navDestinations.forEach { dest ->
                            val selected = currentTab == dest.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                    TabContent(
                        currentTab = currentTab,
                        reports = reports,
                        formState = formState,
                        viewModel = viewModel,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    containerColor = MaterialTheme.colorScheme.background,
                    bottomBar = {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 2.dp
                        ) {
                            navDestinations.forEach { dest ->
                                val selected = currentTab == dest.tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(dest.tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(dest.labelRes)) },
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    TabContent(
                        currentTab = currentTab,
                        reports = reports,
                        formState = formState,
                        viewModel = viewModel,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    )
                }
            }
        }
    }
}

@Composable
private fun TabContent(
    currentTab: AppTab,
    reports: List<com.example.data.model.BusinessReport>,
    formState: com.example.ui.viewmodel.AnalyzeFormState,
    viewModel: ForesightViewModel,
    modifier: Modifier = Modifier
) {
    when (currentTab) {
        AppTab.HOME -> HomeScreen(
            reports = reports,
            onStartAnalyze = { viewModel.selectTab(AppTab.ANALYZE) },
            onRunTemplate = viewModel::runTemplateImmediately,
            onOpenReport = viewModel::openReport,
            onSeeAllReports = { viewModel.selectTab(AppTab.HISTORY) },
            modifier = modifier
        )

        AppTab.ANALYZE -> AnalyzeScreen(
            formState = formState,
            onTitleChange = viewModel::updateTitle,
            onIndustryChange = viewModel::updateIndustry,
            onHorizonChange = viewModel::updateHorizon,
            onRawDataChange = viewModel::updateRawData,
            onFocusQuestionChange = viewModel::updateFocusQuestion,
            onLoadSample = viewModel::loadSampleForCurrentIndustry,
            onClear = viewModel::clearForm,
            onRunAnalysis = viewModel::runAnalysis,
            onImportError = viewModel::reportImportError,
            modifier = modifier
        )

        AppTab.OPPORTUNITIES -> OpportunitiesScreen(
            reports = reports,
            onOpenReport = viewModel::openReport,
            onStartAnalyze = { viewModel.selectTab(AppTab.ANALYZE) },
            modifier = modifier
        )

        AppTab.HISTORY -> HistoryScreen(
            reports = reports,
            onOpenReport = viewModel::openReport,
            onTogglePin = viewModel::togglePin,
            onDeleteReport = viewModel::deleteReport,
            modifier = modifier
        )
    }
}
