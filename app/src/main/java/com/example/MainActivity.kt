package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.auth.AuthScreen
import com.example.auth.authStateFlow
import com.example.auth.signOut
import com.example.firebase.HumanDesignRepository
import com.example.firebase.HumanDesignStore
import com.example.firebase.LabFrameCategory
import com.example.firebase.LocalHumanDesignRepository
import com.example.firebase.ResonanceRepository
import com.example.firebase.StudyLibraryStore
import com.example.firebase.configureAppCheck
import com.example.ui.screens.AiConsultantScreen
import com.example.ui.screens.BodyGraphScreen
import com.example.ui.screens.CyclesAndSynastryScreen
import com.example.ui.screens.ReadingsAndLabScreen
import com.example.ui.theme.AppThemePreset
import com.example.ui.theme.HumanDesignTheme
import com.example.ui.viewmodel.AiConsultantViewModel
import com.example.ui.viewmodel.MainViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth

private enum class TopDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    BODYGRAPH("bodygraph", R.string.nav_bodygraph, Icons.Filled.Hub, Icons.Outlined.Hub),
    READINGS_LAB("readings_lab", R.string.nav_readings_lab, Icons.AutoMirrored.Filled.MenuBook, Icons.AutoMirrored.Outlined.MenuBook),
    CYCLES_SYNASTRY("cycles_synastry", R.string.nav_cycles_synastry, Icons.Filled.Timeline, Icons.Outlined.Timeline),
    AI_CONSULTANT("ai_consultant", R.string.nav_ai_consultant, Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        configureAppCheck(this, intent)
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            var themePreset by remember { mutableStateOf(AppThemePreset.load(this)) }

            HumanDesignTheme(preset = themePreset) {
                val auth = remember { Firebase.auth }
                val user by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
                var showOptionalSignIn by rememberSaveable { mutableStateOf(false) }

                val currentUser = user
                if (showOptionalSignIn && currentUser == null) {
                    BackHandler { showOptionalSignIn = false }
                    AuthScreen(onAuthSuccess = { showOptionalSignIn = false })
                } else {
                    val scopeKey = currentUser?.uid ?: "local-guest"
                    key(scopeKey) {
                        HumanDesignWorkspace(
                            user = currentUser,
                            themePreset = themePreset,
                            onSelectThemePreset = { chosen ->
                                themePreset = chosen
                                AppThemePreset.save(this, chosen)
                            },
                            onRequestSignIn = { showOptionalSignIn = true },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HumanDesignWorkspace(
    user: FirebaseUser?,
    themePreset: AppThemePreset,
    onSelectThemePreset: (AppThemePreset) -> Unit,
    onRequestSignIn: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val effectiveUserId = user?.uid ?: "local-guest"
    val store: HumanDesignStore = remember(context, user?.uid) {
        if (user != null) HumanDesignRepository(context)
        else LocalHumanDesignRepository(context)
    }
    val studyLibrary = remember(context) { StudyLibraryStore(context) }
    val resonanceRepository = remember(context) { ResonanceRepository(context) }

    val mainViewModel: MainViewModel = viewModel(
        key = "main_$effectiveUserId",
        factory = MainViewModel.Factory(context, effectiveUserId, store, studyLibrary, resonanceRepository),
    )
    val aiViewModel: AiConsultantViewModel = viewModel(
        key = "ai_$effectiveUserId",
        factory = AiConsultantViewModel.Factory(effectiveUserId, store, studyLibrary),
    )

    val atlasState by mainViewModel.uiState.collectAsStateWithLifecycle()
    val aiState by aiViewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(
        atlasState.selectedChartId,
        atlasState.calculatedChart,
        atlasState.allFrameCharts,
        atlasState.secondaryProgression,
    ) {
        aiViewModel.bindChart(
            chartId = atlasState.selectedChartId,
            chart = atlasState.calculatedChart,
            frameCharts = atlasState.allFrameCharts,
            progression = atlasState.secondaryProgression,
        )
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(atlasState.snackbarMessage) {
        val msg = atlasState.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        mainViewModel.clearSnackbar()
    }

    var selectedTabName by rememberSaveable { mutableStateOf(TopDestination.BODYGRAPH.name) }
    val activeTab = TopDestination.entries.firstOrNull { it.name == selectedTabName } ?: TopDestination.BODYGRAPH
    val isWideLayout = LocalConfiguration.current.screenWidthDp >= 720
    var accountMenuExpanded by remember { mutableStateOf(false) }
    var themeMenuExpanded by remember { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge,
                        )
                        atlasState.activeFrameChart?.let { chart ->
                            Text(
                                text = "${chart.zodiacFrame.shortLabel} · ${chart.type.name} · ${chart.authority.name} · ${chart.profile.code}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                ),
                actions = {
                    Box {
                        IconButton(
                            onClick = { themeMenuExpanded = true },
                            modifier = Modifier.testTag("theme_menu_button"),
                        ) {
                            Icon(Icons.Outlined.Palette, contentDescription = "Switch app color theme")
                        }
                        DropdownMenu(
                            expanded = themeMenuExpanded,
                            onDismissRequest = { themeMenuExpanded = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("Color Theme") },
                                enabled = false,
                                onClick = {},
                            )
                            AppThemePreset.entries.forEach { preset ->
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(preset.label, style = MaterialTheme.typography.bodyMedium)
                                            Text(
                                                preset.tagline,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    },
                                    leadingIcon = {
                                        Box(
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clip(CircleShape)
                                                .background(preset.swatch)
                                                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
                                        )
                                    },
                                    trailingIcon = {
                                        if (preset == themePreset) {
                                            Icon(Icons.Filled.Check, contentDescription = "Active theme", modifier = Modifier.size(16.dp))
                                        }
                                    },
                                    onClick = {
                                        onSelectThemePreset(preset)
                                        themeMenuExpanded = false
                                    },
                                    modifier = Modifier.testTag("theme_preset_${preset.id}"),
                                )
                            }
                        }
                    }

                    Box {
                        IconButton(
                            onClick = { accountMenuExpanded = true },
                            modifier = Modifier.testTag("account_menu_button"),
                        ) {
                            Icon(Icons.Filled.AccountCircle, contentDescription = "Account menu")
                        }
                        DropdownMenu(
                            expanded = accountMenuExpanded,
                            onDismissRequest = { accountMenuExpanded = false },
                        ) {
                            if (user != null) {
                                DropdownMenuItem(
                                    text = { Text(user.email ?: user.displayName ?: "Cloud Sync Active") },
                                    enabled = false,
                                    onClick = {},
                                )
                                DropdownMenuItem(
                                    text = { Text("Sign out") },
                                    leadingIcon = { Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null) },
                                    onClick = {
                                        accountMenuExpanded = false
                                        signOut(credentialManager, scope)
                                    },
                                    modifier = Modifier.testTag("sign_out_menu_item"),
                                )
                            } else {
                                DropdownMenuItem(
                                    text = { Text("Local Workspace (No Sign-In)") },
                                    enabled = false,
                                    onClick = {},
                                )
                                DropdownMenuItem(
                                    text = { Text("Sign in with Google") },
                                    leadingIcon = { Icon(Icons.AutoMirrored.Outlined.Login, contentDescription = null) },
                                    onClick = {
                                        accountMenuExpanded = false
                                        onRequestSignIn()
                                    },
                                    modifier = Modifier.testTag("optional_sign_in_menu_item"),
                                )
                            }
                        }
                    }
                },
            )
        },
        bottomBar = {
            if (!isWideLayout) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    TopDestination.entries.forEach { dest ->
                        val selected = activeTab == dest
                        NavigationBarItem(
                            selected = selected,
                            onClick = { selectedTabName = dest.name },
                            icon = {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = stringResource(dest.labelRes),
                                )
                            },
                            label = { Text(stringResource(dest.labelRes), maxLines = 1) },
                            modifier = Modifier.testTag("nav_tab_${dest.route}"),
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            if (isWideLayout) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxHeight().padding(top = 8.dp),
                ) {
                    TopDestination.entries.forEach { dest ->
                        val selected = activeTab == dest
                        NavigationRailItem(
                            selected = selected,
                            onClick = { selectedTabName = dest.name },
                            icon = {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = stringResource(dest.labelRes),
                                )
                            },
                            label = { Text(stringResource(dest.labelRes)) },
                            modifier = Modifier.testTag("rail_tab_${dest.route}"),
                        )
                    }
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                when (activeTab) {
                    TopDestination.BODYGRAPH -> BodyGraphScreen(
                        state = atlasState,
                        onSelectChart = mainViewModel::selectChart,
                        onSelectZodiacFrame = mainViewModel::selectZodiacFrame,
                        onSaveChart = mainViewModel::saveChart,
                        onDeleteChart = mainViewModel::deleteChart,
                        onOpenInspector = mainViewModel::openInspector,
                    )

                    TopDestination.READINGS_LAB -> ReadingsAndLabScreen(
                        state = atlasState,
                        onSelectMapKind = mainViewModel::selectMapKind,
                        onSelectQuestionLens = mainViewModel::selectQuestionLens,
                        onSelectTopicFocus = mainViewModel::selectTopicFocus,
                        onAddExperiment = mainViewModel::addExperiment,
                        onUpdateExperiment = mainViewModel::updateExperimentOutcome,
                        onDeleteExperiment = mainViewModel::deleteExperiment,
                        onAddClaimTrial = mainViewModel::addClaimTrial,
                        onResolveClaimTrial = mainViewModel::resolveClaimTrial,
                        onDeleteClaimTrial = mainViewModel::deleteClaimTrial,
                        onSaveResonanceBeacon = mainViewModel::saveResonanceBeaconProfile,
                        onProposeResonanceExchange = mainViewModel::proposeResonanceExchange,
                        onRespondToResonanceLink = mainViewModel::respondToResonanceLink,
                        onAskCoachForExchange = { match ->
                            selectedTabName = TopDestination.AI_CONSULTANT.name
                            aiViewModel.requestCustomExchangeCoachPlan(match)
                        },
                    )

                    TopDestination.CYCLES_SYNASTRY -> CyclesAndSynastryScreen(
                        state = atlasState,
                        onUpdateTransitInstant = mainViewModel::updateTransitInstant,
                        onSelectTransitFrame = mainViewModel::selectTransitFrame,
                        onUpdateProgressionInstant = mainViewModel::updateProgressionInstant,
                        onSelectProgressionFrame = mainViewModel::selectProgressionFrame,
                        onUpdateReturnsYear = mainViewModel::updateReturnsYear,
                        onSelectPartnerSavedChart = mainViewModel::selectPartnerSavedChart,
                        onApplyCustomPartner = mainViewModel::applyCustomPartnerInput,
                    )

                    TopDestination.AI_CONSULTANT -> AiConsultantScreen(
                        chart = atlasState.calculatedChart,
                        state = aiState,
                        isSignedInUser = atlasState.isSignedInUser,
                        onSelectMode = aiViewModel::setMode,
                        onSendMessage = aiViewModel::sendUserMessage,
                        onAnalyzeChoice = aiViewModel::analyzeChoiceDilemma,
                        onSynthesizeManual = aiViewModel::synthesizeSelfManualDraft,
                        onConfirmSaveManual = aiViewModel::saveConsentedSelfManual,
                        onDismissDraftManual = aiViewModel::dismissDraftManual,
                        onDeleteManual = aiViewModel::deleteSelfManual,
                        onDistillResonanceProfile = aiViewModel::distillResonanceProfileFromCoach,
                        onConfirmSaveResonanceProfile = { name, location, goals, offering, seeking, open, publishCloud ->
                            aiViewModel.dismissDraftResonanceProfile()
                            mainViewModel.saveResonanceBeaconProfile(name, location, goals, offering, seeking, open, publishCloud)
                        },
                        onDismissResonanceDraft = aiViewModel::dismissDraftResonanceProfile,
                        onImportStudyUri = aiViewModel::importStudyDocument,
                        onAddStudyNote = aiViewModel::addStudyNote,
                        onToggleStudyDoc = aiViewModel::toggleStudyDoc,
                        onDeleteStudyDoc = aiViewModel::deleteStudyDoc,
                        onSaveClaimToLab = { category: LabFrameCategory, claim: String, criterion: String, confidence: Int ->
                            mainViewModel.addClaimTrial(category, claim, criterion, confidence)
                        },
                        onClearChat = aiViewModel::clearHistory,
                        onDismissInfo = aiViewModel::clearInfoMessage,
                    )
                }
            }
        }
    }
}
