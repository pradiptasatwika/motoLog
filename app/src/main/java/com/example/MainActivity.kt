package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.LocalGasStation
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.FuelRecordEntity
import com.example.data.local.ServiceRecordEntity
import com.example.data.local.VehicleEntity
import com.example.ui.MainTab
import com.example.ui.MotoLogViewModel
import com.example.ui.components.FloatingOverlayHostState
import com.example.ui.components.FloatingOverlayLayer
import com.example.ui.components.GitHubUpdateDialog
import com.example.ui.components.InteractiveTutorialOverlay
import com.example.ui.components.LocalFloatingOverlayHost
import com.example.ui.components.MotoAppHeader
import com.example.ui.components.SettingsFanAndBurstOverlay
import com.example.ui.screens.AnimatedSplashScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FuelHistoryScreen
import com.example.ui.screens.FuelRecordFormDialog
import com.example.ui.screens.ServiceHistoryScreen
import com.example.ui.screens.ServiceRecordFormDialog
import com.example.ui.screens.SettingsCallbacks
import com.example.ui.screens.SettingsSubCategory
import com.example.ui.screens.VehicleFormDialog
import com.example.ui.theme.LocalMotoPalette
import com.example.ui.theme.MotoLogTheme
import com.example.update.GitHubUpdateManager
import com.example.widget.MotoLogWidgetIntents
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class PendingWidgetLaunch(
  val action: String,
  val vehicleId: Long,
  val token: Long = System.nanoTime(),
)

class MainActivity : ComponentActivity() {

  private val viewModel: MotoLogViewModel by viewModels()
  private val _pendingWidgetLaunch = MutableStateFlow<PendingWidgetLaunch?>(null)
  private val pendingWidgetLaunch = _pendingWidgetLaunch.asStateFlow()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    handleWidgetIntent(intent)
    setContent {
      val uiState by viewModel.uiState.collectAsStateWithLifecycle()
      val updatePhase by viewModel.updatePhase.collectAsStateWithLifecycle()
      val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
      val tutorialVisible by viewModel.tutorialVisible.collectAsStateWithLifecycle()
      val tutorialStep by viewModel.tutorialStepIndex.collectAsStateWithLifecycle()
      val widgetLaunch by pendingWidgetLaunch.collectAsStateWithLifecycle()

      var showSplash by remember { mutableStateOf(widgetLaunch == null) }

      LaunchedEffect(widgetLaunch) {
        if (widgetLaunch != null) showSplash = false
      }

      MotoLogTheme(prefs = uiState.preferences) {
        if (showSplash) {
          AnimatedSplashScreen(onFinished = { showSplash = false })
        } else {
          MotoLogAppShell(
            viewModel = viewModel,
            uiState = uiState,
            updatePhase = updatePhase,
            toastMessage = toastMessage,
            tutorialVisible = tutorialVisible,
            tutorialStep = tutorialStep,
            pendingWidgetLaunch = widgetLaunch,
            onConsumeWidgetLaunch = { _pendingWidgetLaunch.value = null },
          )
        }
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    handleWidgetIntent(intent)
  }

  private fun handleWidgetIntent(intent: Intent?) {
    val widgetAction =
      intent?.getStringExtra(MotoLogWidgetIntents.EXTRA_WIDGET_ACTION)
        ?: intent?.action?.takeIf {
          it == MotoLogWidgetIntents.ACTION_OPEN_DASHBOARD ||
            it == MotoLogWidgetIntents.ACTION_ADD_FUEL ||
            it == MotoLogWidgetIntents.ACTION_ADD_SERVICE
        }
        ?: return
    val vehicleId = intent?.getLongExtra(MotoLogWidgetIntents.EXTRA_VEHICLE_ID, -1L) ?: -1L
    _pendingWidgetLaunch.value = PendingWidgetLaunch(action = widgetAction, vehicleId = vehicleId)
  }

  override fun onResume() {
    super.onResume()
    // Ensure leftover update cache is cleaned if user finished/returned from system installer
    GitHubUpdateManager(applicationContext).cleanupUpdateFiles()
  }
}

@Composable
private fun MotoLogAppShell(
  viewModel: MotoLogViewModel,
  uiState: com.example.ui.MotoLogUiState,
  updatePhase: com.example.update.UpdatePhase,
  toastMessage: String?,
  tutorialVisible: Boolean,
  tutorialStep: Int,
  pendingWidgetLaunch: PendingWidgetLaunch?,
  onConsumeWidgetLaunch: () -> Unit,
) {
  val palette = LocalMotoPalette.current
  val snackbarHostState = remember { SnackbarHostState() }
  var currentTab by remember { mutableStateOf(MainTab.DASHBOARD) }

  // Radial Settings Fan & Sub-Category Burst States
  var isSettingsFanOpen by remember { mutableStateOf(false) }
  var activeSettingsSubCategory by remember { mutableStateOf<SettingsSubCategory?>(null) }
  var settingsAnchorCenterInRoot by remember { mutableStateOf<Offset?>(null) }

  // Modal form states
  var showVehicleForm by remember { mutableStateOf(false) }
  var editingVehicle by remember { mutableStateOf<VehicleEntity?>(null) }

  var showServiceForm by remember { mutableStateOf(false) }
  var editingService by remember { mutableStateOf<ServiceRecordEntity?>(null) }

  var showFuelForm by remember { mutableStateOf(false) }
  var editingFuel by remember { mutableStateOf<FuelRecordEntity?>(null) }

  val tutorialBounds = remember { mutableStateMapOf<String, Rect>() }

  // SAF Folder Picker & Restore File Picker
  val backupFolderLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
      if (uri != null) viewModel.onBackupFolderSelected(uri)
    }

  val restoreFileLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) viewModel.restoreBackupFromUri(uri)
    }

  LaunchedEffect(toastMessage) {
    if (toastMessage != null) {
      snackbarHostState.showSnackbar(toastMessage)
      viewModel.consumeToast()
    }
  }

  LaunchedEffect(pendingWidgetLaunch, uiState.isLoaded) {
    val req = pendingWidgetLaunch ?: return@LaunchedEffect
    if (!uiState.isLoaded) return@LaunchedEffect

    activeSettingsSubCategory = null
    isSettingsFanOpen = false
    currentTab = MainTab.DASHBOARD

    if (req.vehicleId > 0L && uiState.vehicles.any { it.id == req.vehicleId }) {
      viewModel.selectVehicle(req.vehicleId)
    }

    when (req.action) {
      MotoLogWidgetIntents.ACTION_ADD_FUEL -> {
        if (uiState.vehicles.isEmpty()) {
          editingVehicle = null
          showVehicleForm = true
          viewModel.showToast("Tambahkan kendaraan terlebih dahulu")
        } else {
          editingFuel = null
          showServiceForm = false
          showFuelForm = true
        }
      }
      MotoLogWidgetIntents.ACTION_ADD_SERVICE -> {
        if (uiState.vehicles.isEmpty()) {
          editingVehicle = null
          showVehicleForm = true
          viewModel.showToast("Tambahkan kendaraan terlebih dahulu")
        } else {
          editingService = null
          showFuelForm = false
          showServiceForm = true
        }
      }
      MotoLogWidgetIntents.ACTION_OPEN_DASHBOARD -> Unit
    }
    onConsumeWidgetLaunch()
  }

  // Back button from secondary tabs returns to Dashboard cleanly
  BackHandler(enabled = currentTab != MainTab.DASHBOARD) {
    currentTab = MainTab.DASHBOARD
  }

  val density = LocalDensity.current
  val isImeVisible = WindowInsets.ime.getBottom(density) > 0
  val floatingHostState = remember { FloatingOverlayHostState() }

  CompositionLocalProvider(LocalFloatingOverlayHost provides floatingHostState) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val useNavigationRail = maxWidth >= 600.dp

    val settingsOverlayOpen = isSettingsFanOpen || activeSettingsSubCategory != null
    val gearRotation by animateFloatAsState(
      targetValue = if (settingsOverlayOpen) 90f else 0f,
      animationSpec = tween(260),
      label = "settings_gear_rotation",
    )

    Row(modifier = Modifier.fillMaxSize()) {
      if (useNavigationRail) {
        NavigationRail(
          containerColor = palette.surface,
          modifier = Modifier.navigationBarsPadding(),
        ) {
          MainTab.entries.forEach { tab ->
            val isSettingsBtn = tab == MainTab.SETTINGS
            val selected = if (isSettingsBtn) settingsOverlayOpen else (!settingsOverlayOpen && currentTab == tab)
            NavigationRailItem(
              selected = selected,
              onClick = {
                if (isSettingsBtn) {
                  if (settingsOverlayOpen) {
                    activeSettingsSubCategory = null
                    isSettingsFanOpen = false
                  } else {
                    isSettingsFanOpen = true
                  }
                } else {
                  activeSettingsSubCategory = null
                  isSettingsFanOpen = false
                  currentTab = tab
                }
              },
              icon = {
                Box(
                  modifier =
                    if (isSettingsBtn) {
                      Modifier.onGloballyPositioned { coords ->
                        settingsAnchorCenterInRoot = coords.boundsInRoot().center
                      }
                    } else {
                      Modifier
                    }
                ) {
                  Icon(
                    imageVector = tabIcon(tab, selected),
                    contentDescription = tab.label,
                    modifier = if (isSettingsBtn) Modifier.graphicsLayer { rotationZ = gearRotation } else Modifier,
                  )
                }
              },
              label = { Text(tab.label) },
              modifier = Modifier.testTag("nav_tab_${tab.route}"),
            )
          }
        }
      }

      Scaffold(
        modifier = Modifier.weight(1f),
        containerColor = palette.background,
        snackbarHost = {
          SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.imePadding(),
          )
        },
        topBar = {
          MotoAppHeader(
            onStartTutorial = {
              activeSettingsSubCategory = null
              isSettingsFanOpen = false
              currentTab = MainTab.DASHBOARD
              viewModel.startTutorial()
            },
            onRegisterHelpBounds = { rect -> tutorialBounds["tutorial_trigger_button"] = rect },
          )
        },
        bottomBar = {
          if (!useNavigationRail && !isImeVisible) {
            NavigationBar(
              containerColor = palette.surface,
              modifier =
                Modifier.onGloballyPositioned { tutorialBounds["bottom_nav_bar"] = it.boundsInRoot() },
            ) {
              MainTab.entries.forEach { tab ->
                val isSettingsBtn = tab == MainTab.SETTINGS
                val selected = if (isSettingsBtn) settingsOverlayOpen else (!settingsOverlayOpen && currentTab == tab)
                NavigationBarItem(
                  selected = selected,
                  onClick = {
                    if (isSettingsBtn) {
                      if (settingsOverlayOpen) {
                        activeSettingsSubCategory = null
                        isSettingsFanOpen = false
                      } else {
                        isSettingsFanOpen = true
                      }
                    } else {
                      activeSettingsSubCategory = null
                      isSettingsFanOpen = false
                      currentTab = tab
                    }
                  },
                  icon = {
                    Box(
                      modifier =
                        if (isSettingsBtn) {
                          Modifier.onGloballyPositioned { coords ->
                            settingsAnchorCenterInRoot = coords.boundsInRoot().center
                          }
                        } else {
                          Modifier
                        }
                    ) {
                      Icon(
                        imageVector = tabIcon(tab, selected),
                        contentDescription = tab.label,
                        modifier = if (isSettingsBtn) Modifier.graphicsLayer { rotationZ = gearRotation } else Modifier,
                      )
                    }
                  },
                  label = { Text(tab.label) },
                  colors =
                    NavigationBarItemDefaults.colors(
                      selectedIconColor = palette.primary,
                      selectedTextColor = palette.primary,
                      indicatorColor = palette.primary.copy(alpha = 0.16f),
                      unselectedIconColor = palette.textMuted,
                      unselectedTextColor = palette.textMuted,
                    ),
                  modifier = Modifier.testTag("nav_tab_${tab.route}"),
                )
              }
            }
          }
        },
      ) { innerPadding ->
        Box(
          modifier =
            Modifier.fillMaxSize()
              .padding(innerPadding)
              .imePadding()
        ) {
          when (currentTab) {
            MainTab.DASHBOARD -> {
              val activeSteps =
                com.example.ui.components.activeTutorialStepsFor(
                  hasVehicle = uiState.activeVehicle != null,
                  targetBounds = tutorialBounds,
                )
              val activeTargetKey =
                if (tutorialVisible && activeSteps.isNotEmpty()) {
                  activeSteps[tutorialStep.coerceIn(0, activeSteps.lastIndex)].targetKey
                } else null

              DashboardScreen(
                uiState = uiState,
                onSelectVehicle = viewModel::selectVehicle,
                onAddVehicle = {
                  editingVehicle = null
                  showVehicleForm = true
                },
                onEditVehicle = {
                  editingVehicle = it
                  showVehicleForm = true
                },
                onAddService = {
                  if (uiState.vehicles.isEmpty()) {
                    editingVehicle = null
                    showVehicleForm = true
                    viewModel.showToast("Tambahkan kendaraan terlebih dahulu")
                  } else {
                    editingService = null
                    showServiceForm = true
                  }
                },
                onAddFuel = {
                  if (uiState.vehicles.isEmpty()) {
                    editingVehicle = null
                    showVehicleForm = true
                    viewModel.showToast("Tambahkan kendaraan terlebih dahulu")
                  } else {
                    editingFuel = null
                    showFuelForm = true
                  }
                },
                onOpenServiceHistory = { currentTab = MainTab.SERVICES },
                onOpenFuelHistory = { currentTab = MainTab.FUEL },
                onRegisterTutorialBounds = { key, rect ->
                  if (rect == null) tutorialBounds.remove(key) else tutorialBounds[key] = rect
                },
                activeTutorialTargetKey = activeTargetKey,
              )
            }

            MainTab.SERVICES -> {
              ServiceHistoryScreen(
                uiState = uiState,
                onAddService = {
                  if (uiState.vehicles.isEmpty()) {
                    editingVehicle = null
                    showVehicleForm = true
                    viewModel.showToast("Tambahkan kendaraan terlebih dahulu")
                  } else {
                    editingService = null
                    showServiceForm = true
                  }
                },
                onEditService = {
                  editingService = it
                  showServiceForm = true
                },
                onDeleteService = viewModel::deleteServiceRecord,
              )
            }

            MainTab.FUEL -> {
              FuelHistoryScreen(
                uiState = uiState,
                onAddFuel = {
                  if (uiState.vehicles.isEmpty()) {
                    editingVehicle = null
                    showVehicleForm = true
                    viewModel.showToast("Tambahkan kendaraan terlebih dahulu")
                  } else {
                    editingFuel = null
                    showFuelForm = true
                  }
                },
                onEditFuel = {
                  editingFuel = it
                  showFuelForm = true
                },
                onDeleteFuel = viewModel::deleteFuelRecord,
              )
            }

            MainTab.SETTINGS -> {
              // Fan settings overlay floats directly over the active tab
            }
          }
        }
      }
    }

    // Interactive Tutorial Spotlight Overlay (active on Dashboard)
    AnimatedVisibility(
      visible = tutorialVisible && currentTab == MainTab.DASHBOARD,
      enter = fadeIn(),
      exit = fadeOut(),
    ) {
      InteractiveTutorialOverlay(
        visible = true,
        hasVehicle = uiState.activeVehicle != null,
        stepIndex = tutorialStep,
        targetBounds = tutorialBounds,
        onStepChange = viewModel::setTutorialStep,
        onFinish = viewModel::finishTutorial,
      )
    }

    val settingsCallbacks =
      remember(viewModel) {
        SettingsCallbacks(
          onAddVehicle = {
            editingVehicle = null
            showVehicleForm = true
          },
          onEditVehicle = {
            editingVehicle = it
            showVehicleForm = true
          },
          onSaveServicePreset = viewModel::saveServicePreset,
          onDeleteServicePreset = viewModel::deleteServicePreset,
          onSaveFuelPreset = viewModel::saveFuelPreset,
          onDeleteFuelPreset = viewModel::deleteFuelPreset,
          onSelectTheme = viewModel::setThemePreset,
          onSelectDashboardTemplate = viewModel::setDashboardTemplate,
          onSelectFont = viewModel::setFontOption,
          onChangeFontScale = viewModel::setFontScale,
          onSelectTextColorHex = viewModel::setCustomTextColorHex,
          onSelectAccentColorHex = viewModel::setCustomAccentColorHex,
          onResetVisual = viewModel::resetVisualCustomization,
          onPickBackupFolder = { backupFolderLauncher.launch(null) },
          onToggleAutoBackupOnInput = viewModel::setAutoBackupOnInput,
          onSelectBackupFrequency = viewModel::setBackupFrequency,
          onManualBackupNow = viewModel::triggerManualBackupNow,
          onPickRestoreFile = {
            restoreFileLauncher.launch(arrayOf("application/json", "*/*"))
          },
          onLoadSampleData = viewModel::loadSampleData,
          onResetAllData = viewModel::resetAllData,
          onSaveGithubRepo = viewModel::setGithubRepo,
          onToggleAutoCheckUpdate = viewModel::setAutoCheckUpdateOnLaunch,
          onCheckUpdatesNow = { viewModel.checkUpdates(silent = false) },
          onRestartTutorial = {
            activeSettingsSubCategory = null
            isSettingsFanOpen = false
            currentTab = MainTab.DASHBOARD
            viewModel.startTutorial()
          },
        )
      }

    // Radial Fan Settings + Origin-Burst Sub-Category Panels
    SettingsFanAndBurstOverlay(
      isFanOpen = isSettingsFanOpen,
      selectedCategory = activeSettingsSubCategory,
      anchorCenterInRoot = settingsAnchorCenterInRoot,
      useNavigationRail = useNavigationRail,
      uiState = uiState,
      callbacks = settingsCallbacks,
      onDismissFan = { isSettingsFanOpen = false },
      onSelectSubCategory = { activeSettingsSubCategory = it },
      onDismissSubCategory = { activeSettingsSubCategory = null },
      onCloseAll = {
        activeSettingsSubCategory = null
        isSettingsFanOpen = false
      },
      onClearExternalTrigger = {
        activeSettingsSubCategory = null
        isSettingsFanOpen = false
      },
    )

    // CRUD Forms (all IME-safe so buttons never get covered by keyboard)
    if (showVehicleForm) {
      VehicleFormDialog(
        initial = editingVehicle,
        onDismiss = { showVehicleForm = false },
        onSave = { vehicle ->
          viewModel.saveVehicle(vehicle) { showVehicleForm = false }
        },
        onDelete = { vehicle ->
          viewModel.deleteVehicle(vehicle)
          showVehicleForm = false
        },
      )
    }

    if (showServiceForm) {
      ServiceRecordFormDialog(
        vehicles = uiState.vehicles,
        presets = uiState.servicePresets,
        defaultVehicleId = uiState.activeVehicle?.id ?: -1L,
        initial = editingService,
        onDismiss = { showServiceForm = false },
        onSave = { record ->
          viewModel.saveServiceRecord(record) { showServiceForm = false }
        },
        onDelete = { record ->
          viewModel.deleteServiceRecord(record)
          showServiceForm = false
        },
      )
    }

    if (showFuelForm) {
      FuelRecordFormDialog(
        vehicles = uiState.vehicles,
        presets = uiState.fuelPresets,
        defaultVehicleId = uiState.activeVehicle?.id ?: -1L,
        initial = editingFuel,
        onDismiss = { showFuelForm = false },
        onSave = { record ->
          viewModel.saveFuelRecord(record) { showFuelForm = false }
        },
        onDelete = { record ->
          viewModel.deleteFuelRecord(record)
          showFuelForm = false
        },
      )
    }

    // GitHub In-App Update Dialog
    GitHubUpdateDialog(
      phase = updatePhase,
      onStartDownload = viewModel::startDownloadAndInstall,
      onInstallNow = viewModel::proceedToInstall,
      onOpenUnknownSources = viewModel::openUnknownSourceSettings,
      onCleanAndFinish = viewModel::completeAndCleanUpdateCache,
      onDismiss = viewModel::dismissUpdateDialog,
    )

    // Root-window floating overlay layer (IME-safe + animated enter/exit)
    FloatingOverlayLayer(state = floatingHostState)
    }
  }
}

private fun tabIcon(tab: MainTab, selected: Boolean) =
  when (tab) {
    MainTab.DASHBOARD -> if (selected) Icons.Rounded.Dashboard else Icons.Outlined.Dashboard
    MainTab.SERVICES -> if (selected) Icons.Rounded.Build else Icons.Outlined.Build
    MainTab.FUEL -> if (selected) Icons.Rounded.LocalGasStation else Icons.Outlined.LocalGasStation
    MainTab.SETTINGS -> if (selected) Icons.Rounded.Settings else Icons.Outlined.Settings
  }
