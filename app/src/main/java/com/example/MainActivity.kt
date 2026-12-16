package com.example

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ads.InterstitialAdController
import com.example.data.local.ScriptEntity
import com.example.ui.components.FloatingTeleprompterSheet
import com.example.ui.components.InAppFloatingTeleprompterOverlay
import com.example.ui.components.RecordedTakesSheet
import com.example.ui.screens.CameraTeleprompterScreen
import com.example.ui.screens.EditorScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.PremiumScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StudioPresetsScreen
import com.example.ui.screens.TeleprompterScreen
import com.example.ui.theme.TelePromptTheme
import com.example.viewmodel.TelePromptViewModel

object Routes {
    const val HOME = "home"
    const val LIBRARY = "library"
    const val STUDIO = "studio"
    const val SETTINGS = "settings"
    const val PREMIUM = "premium"
    const val EDITOR = "editor/{scriptId}"
    const val TELEPROMPTER = "teleprompter/{scriptId}"
    const val CAMERA_TELEPROMPTER = "camera_teleprompter/{scriptId}"

    fun editor(scriptId: Long) = "editor/$scriptId"
    fun teleprompter(scriptId: Long) = "teleprompter/$scriptId"
    fun cameraTeleprompter(scriptId: Long) = "camera_teleprompter/$scriptId"
}

private data class TopNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val TopNavItems = listOf(
    TopNavItem(Routes.HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    TopNavItem(Routes.LIBRARY, "Scripts", Icons.Filled.Description, Icons.Outlined.Description, "nav_library"),
    TopNavItem(Routes.STUDIO, "Studio", Icons.Filled.Palette, Icons.Outlined.Palette, "nav_studio"),
    TopNavItem(Routes.SETTINGS, "Settings", Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as TelePromptApplication

        setContent {
            val viewModel: TelePromptViewModel = viewModel(
                factory = TelePromptViewModel.Factory(
                    repository = app.repository,
                    preferencesRepository = app.preferencesRepository
                )
            )
            val preferences by viewModel.preferences.collectAsStateWithLifecycle()

            TelePromptTheme(themeMode = preferences.themeMode) {
                TelePromptRootApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun TelePromptRootApp(viewModel: TelePromptViewModel) {
    val context = LocalContext.current
    val activity = context as? Activity
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val uiState by viewModel.libraryState.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val videoTakes by viewModel.videoTakes.collectAsStateWithLifecycle()

    val interstitialController = remember { InterstitialAdController(context.applicationContext) }
    LaunchedEffect(preferences.isPremium) {
        interstitialController.preloadIfEligible(preferences.isPremium)
    }

    LaunchedEffect(Unit) {
        viewModel.statusMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Floating teleprompter & Recorded takes sheet state
    var floatingConfigScript by remember { mutableStateOf<ScriptEntity?>(null) }
    var activeInAppFloatingScript by remember { mutableStateOf<ScriptEntity?>(null) }
    var showRecordedTakesSheet by remember { mutableStateOf(false) }

    // Pending SAF Export target
    var pendingExportScript by remember { mutableStateOf<ScriptEntity?>(null) }

    val importDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importScriptFromUri(context, uri) { createdId ->
                navController.navigate(Routes.editor(createdId))
            }
        }
    }

    val exportTxtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        val script = pendingExportScript
        if (uri != null && script != null) {
            viewModel.exportScriptAsTxt(context, uri, script) {
                interstitialController.maybeShowAtNavigationPoint(
                    activity = activity,
                    isPremium = preferences.isPremium,
                    isReadingScript = false
                )
            }
        }
        pendingExportScript = null
    }

    val exportPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val script = pendingExportScript
        if (uri != null && script != null) {
            viewModel.exportScriptAsPdf(context, uri, script) {
                interstitialController.maybeShowAtNavigationPoint(
                    activity = activity,
                    isPremium = preferences.isPremium,
                    isReadingScript = false
                )
            }
        }
        pendingExportScript = null
    }

    val backupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.backupLibraryToUri(context, uri)
        }
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.restoreLibraryFromUri(context, uri)
        }
    }

    fun launchImportPicker() {
        importDocumentLauncher.launch(
            arrayOf(
                "text/plain",
                "application/pdf",
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            )
        )
    }

    fun launchBackup() {
        backupLauncher.launch("teleprompt_backup.json")
    }

    fun launchRestore() {
        restoreLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
    }

    fun openEditor(scriptId: Long) {
        viewModel.markScriptOpened(scriptId)
        navController.navigate(Routes.editor(scriptId))
    }

    fun openTeleprompter(scriptId: Long) {
        viewModel.markScriptOpened(scriptId)
        navController.navigate(Routes.teleprompter(scriptId))
    }

    fun openCameraTeleprompter(scriptId: Long) {
        viewModel.markScriptOpened(scriptId)
        navController.navigate(Routes.cameraTeleprompter(scriptId))
    }

    fun createAndEditScript() {
        viewModel.createNewScript { newId ->
            navController.navigate(Routes.editor(newId))
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showTopLevelNav = currentRoute in setOf(Routes.HOME, Routes.LIBRARY, Routes.STUDIO, Routes.SETTINGS)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                contentWindowInsets = if (showTopLevelNav) WindowInsets.safeDrawing else WindowInsets(0, 0, 0, 0),
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (showTopLevelNav && !useNavRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            TopNavItems.forEach { item ->
                                val selected = currentRoute == item.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        if (!selected) {
                                            navController.navigate(item.route) {
                                                popUpTo(Routes.HOME) { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label
                                        )
                                    },
                                    label = { Text(item.label) },
                                    modifier = Modifier.testTag(item.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (showTopLevelNav && useNavRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .statusBarsPadding()
                                .navigationBarsPadding()
                        ) {
                            TopNavItems.forEach { item ->
                                val selected = currentRoute == item.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        if (!selected) {
                                            navController.navigate(item.route) {
                                                popUpTo(Routes.HOME) { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label
                                        )
                                    },
                                    label = { Text(item.label) },
                                    modifier = Modifier.testTag(item.testTag)
                                )
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = Routes.HOME,
                        modifier = Modifier.weight(1f)
                    ) {
                        composable(Routes.HOME) {
                            HomeScreen(
                                uiState = uiState,
                                preferences = preferences,
                                videoTakeCount = videoTakes.size,
                                onCreateNewScript = ::createAndEditScript,
                                onImportScript = ::launchImportPicker,
                                onOpenEditor = ::openEditor,
                                onOpenTeleprompter = ::openTeleprompter,
                                onOpenCameraTeleprompter = ::openCameraTeleprompter,
                                onOpenFloating = { floatingConfigScript = it },
                                onOpenTakes = { showRecordedTakesSheet = true },
                                onOpenLibrary = {
                                    navController.navigate(Routes.LIBRARY) {
                                        popUpTo(Routes.HOME) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                onOpenSettings = {
                                    navController.navigate(Routes.SETTINGS) {
                                        popUpTo(Routes.HOME) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                onOpenPremium = { navController.navigate(Routes.PREMIUM) },
                                onSearchQueryChange = viewModel::onSearchQueryChange,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onRenameScript = viewModel::renameScript,
                                onMoveScriptToFolder = viewModel::moveScriptToFolder,
                                onDuplicateScript = viewModel::duplicateScript,
                                onDeleteScript = viewModel::deleteScript
                            )
                        }

                        composable(Routes.LIBRARY) {
                            LibraryScreen(
                                uiState = uiState,
                                preferences = preferences,
                                onCreateNewScript = ::createAndEditScript,
                                onImportScript = ::launchImportPicker,
                                onBackupLibrary = ::launchBackup,
                                onRestoreLibrary = ::launchRestore,
                                onOpenEditor = ::openEditor,
                                onOpenTeleprompter = ::openTeleprompter,
                                onOpenCameraTeleprompter = ::openCameraTeleprompter,
                                onOpenFloating = { floatingConfigScript = it },
                                onOpenTakes = { showRecordedTakesSheet = true },
                                onOpenPremium = { navController.navigate(Routes.PREMIUM) },
                                onSearchQueryChange = viewModel::onSearchQueryChange,
                                onFilterChange = viewModel::onFilterChange,
                                onSelectFolder = viewModel::onSelectFolder,
                                onSelectCategory = viewModel::onSelectCategory,
                                onCreateFolder = viewModel::createFolder,
                                onDeleteFolder = viewModel::deleteFolder,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onRenameScript = viewModel::renameScript,
                                onMoveScriptToFolder = viewModel::moveScriptToFolder,
                                onDuplicateScript = viewModel::duplicateScript,
                                onDeleteScript = viewModel::deleteScript
                            )
                        }

                        composable(Routes.STUDIO) {
                            StudioPresetsScreen(
                                preferences = preferences,
                                presets = uiState.presets,
                                onUpdateFontKey = viewModel::updateFontKey,
                                onUpdateFontSize = viewModel::updateFontSize,
                                onUpdateScrollSpeed = viewModel::updateScrollSpeed,
                                onUpdateLineSpacing = viewModel::updateLineSpacing,
                                onUpdateHorizontalMargin = viewModel::updateHorizontalMargin,
                                onUpdateTextAlignment = viewModel::updateTextAlignment,
                                onUpdateColors = viewModel::updateColors,
                                onUpdateMirrorMode = viewModel::updateMirrorMode,
                                onUpdateCountdown = viewModel::updateCountdownSeconds,
                                onSavePreset = viewModel::saveCurrentAsPreset,
                                onApplyPreset = viewModel::applyPreset,
                                onDeletePreset = viewModel::deletePreset,
                                onOpenPremium = { navController.navigate(Routes.PREMIUM) }
                            )
                        }

                        composable(Routes.SETTINGS) {
                            SettingsScreen(
                                preferences = preferences,
                                onUpdateThemeMode = viewModel::updateThemeMode,
                                onUpdateDefaultScrollSpeed = viewModel::updateScrollSpeed,
                                onUpdateDefaultFontSize = viewModel::updateFontSize,
                                onUpdateDefaultColors = viewModel::updateColors,
                                onUpdateKeepScreenOn = viewModel::updateKeepScreenOn,
                                onUpdateVoiceSettings = viewModel::updateVoiceSettings,
                                onBackupLibrary = ::launchBackup,
                                onRestoreLibrary = ::launchRestore,
                                onOpenPremium = { navController.navigate(Routes.PREMIUM) }
                            )
                        }

                        composable(Routes.PREMIUM) {
                            PremiumScreen(
                                preferences = preferences,
                                onBack = { navController.popBackStack() },
                                onActivatePremium = { plan ->
                                    viewModel.unlockPremium(plan)
                                    navController.popBackStack()
                                },
                                onSwitchToFree = { viewModel.resetPremiumForTesting() }
                            )
                        }

                        composable(
                            route = Routes.EDITOR,
                            arguments = listOf(navArgument("scriptId") { type = NavType.LongType })
                        ) { entry ->
                            val scriptId = entry.arguments?.getLong("scriptId") ?: 0L
                            val script by viewModel.observeScript(scriptId)
                                .collectAsStateWithLifecycle(initialValue = null)

                            EditorScreen(
                                script = script,
                                folders = uiState.folders,
                                defaultScrollSpeed = preferences.defaultScrollSpeed,
                                onSave = viewModel::saveScript,
                                onBack = {
                                    navController.popBackStack()
                                    // Safe navigation boundary (not reading a script)
                                    interstitialController.maybeShowAtNavigationPoint(
                                        activity = activity,
                                        isPremium = preferences.isPremium,
                                        isReadingScript = false
                                    )
                                },
                                onStartTeleprompter = ::openTeleprompter,
                                onStartCameraTeleprompter = ::openCameraTeleprompter,
                                onStartFloating = { floatingConfigScript = it },
                                onImportFileIntoEditor = ::launchImportPicker,
                                onExportTxt = { s ->
                                    pendingExportScript = s
                                    val safeName = s.title.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "script" }
                                    exportTxtLauncher.launch("$safeName.txt")
                                },
                                onExportPdf = { s ->
                                    pendingExportScript = s
                                    val safeName = s.title.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "script" }
                                    exportPdfLauncher.launch("$safeName.pdf")
                                },
                                onDeleteScript = viewModel::deleteScript
                            )
                        }

                        composable(
                            route = Routes.TELEPROMPTER,
                            arguments = listOf(navArgument("scriptId") { type = NavType.LongType })
                        ) { entry ->
                            val scriptId = entry.arguments?.getLong("scriptId") ?: 0L
                            val script by viewModel.observeScript(scriptId)
                                .collectAsStateWithLifecycle(initialValue = null)

                            // Zero advertisements are ever displayed while reading a script
                            TeleprompterScreen(
                                script = script,
                                preferences = preferences,
                                presets = uiState.presets,
                                onBack = { navController.popBackStack() },
                                onOpenCameraTeleprompter = ::openCameraTeleprompter,
                                onOpenFloating = { floatingConfigScript = it },
                                onUpdateScrollSpeed = viewModel::updateScrollSpeed,
                                onUpdateFontSize = viewModel::updateFontSize,
                                onUpdateLineSpacing = viewModel::updateLineSpacing,
                                onUpdateHorizontalMargin = viewModel::updateHorizontalMargin,
                                onUpdateTextAlignment = viewModel::updateTextAlignment,
                                onUpdateFontKey = viewModel::updateFontKey,
                                onUpdateColors = viewModel::updateColors,
                                onUpdateMirrorMode = viewModel::updateMirrorMode,
                                onUpdateCountdown = viewModel::updateCountdownSeconds,
                                onUpdateKeepScreenOn = viewModel::updateKeepScreenOn,
                                onApplyPreset = viewModel::applyPreset,
                                onOpenPremium = { navController.navigate(Routes.PREMIUM) }
                            )
                        }

                        composable(
                            route = Routes.CAMERA_TELEPROMPTER,
                            arguments = listOf(navArgument("scriptId") { type = NavType.LongType })
                        ) { entry ->
                            val scriptId = entry.arguments?.getLong("scriptId") ?: 0L
                            val script by viewModel.observeScript(scriptId)
                                .collectAsStateWithLifecycle(initialValue = null)

                            // Zero advertisements while reading script & recording video
                            CameraTeleprompterScreen(
                                script = script,
                                preferences = preferences,
                                videoTakes = videoTakes,
                                onBack = { navController.popBackStack() },
                                onTakeSaved = viewModel::recordVideoTakeSaved,
                                onDeleteTake = viewModel::deleteVideoTake,
                                onUpdateScrollSpeed = viewModel::updateScrollSpeed,
                                onUpdateFontSize = viewModel::updateFontSize,
                                onUpdateMirrorMode = viewModel::updateMirrorMode,
                                onUpdateCountdown = viewModel::updateCountdownSeconds
                            )
                        }
                    }
                }
            }

            // Recorded Video Takes Sheet
            if (showRecordedTakesSheet) {
                RecordedTakesSheet(
                    takes = videoTakes,
                    onDismiss = { showRecordedTakesSheet = false },
                    onDeleteTake = viewModel::deleteVideoTake
                )
            }

            // Floating Teleprompter Configuration Sheet
            floatingConfigScript?.let { target ->
                FloatingTeleprompterSheet(
                    script = target,
                    preferences = preferences,
                    onDismiss = { floatingConfigScript = null },
                    onLaunchInAppFloating = { activeInAppFloatingScript = target },
                    onUpdateFloatingSettings = viewModel::updateFloatingSettings
                )
            }

            // Active In-App Draggable & Resizable Floating Window
            activeInAppFloatingScript?.let { activeScript ->
                InAppFloatingTeleprompterOverlay(
                    script = activeScript,
                    preferences = preferences,
                    onClose = { activeInAppFloatingScript = null }
                )
            }
        }
    }
}
