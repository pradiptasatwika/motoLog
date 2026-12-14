package com.example.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.backup.AutoBackupWorker
import com.example.data.backup.BackupResult
import com.example.data.local.FuelPresetEntity
import com.example.data.local.FuelRecordEntity
import com.example.data.local.MotoLogDatabase
import com.example.data.local.ServicePresetEntity
import com.example.data.local.ServiceRecordEntity
import com.example.data.local.VehicleEntity
import com.example.data.preferences.AppFontOption
import com.example.data.preferences.BackupFrequency
import com.example.data.preferences.DashboardTemplate
import com.example.data.preferences.ThemePreset
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.AnalyticsCalculator
import com.example.data.repository.MotoLogRepository
import com.example.data.repository.MonthlyExpensePoint
import com.example.data.repository.VehicleSummary
import com.example.update.AvailableUpdate
import com.example.update.GitHubUpdateManager
import com.example.update.UpdatePhase
import com.example.widget.WidgetSyncManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class MainTab(val route: String, val label: String) {
  DASHBOARD("dashboard", "Dashboard"),
  SERVICES("services", "Servis"),
  FUEL("fuel", "BBM"),
  SETTINGS("settings", "Pengaturan"),
}

data class MotoLogUiState(
  val vehicles: List<VehicleEntity> = emptyList(),
  val activeVehicle: VehicleEntity? = null,
  val activeSummary: VehicleSummary? = null,
  val servicePresets: List<ServicePresetEntity> = emptyList(),
  val fuelPresets: List<FuelPresetEntity> = emptyList(),
  val serviceRecords: List<ServiceRecordEntity> = emptyList(),
  val fuelRecords: List<FuelRecordEntity> = emptyList(),
  val monthlyExpenses: List<MonthlyExpensePoint> = emptyList(),
  val preferences: UserPreferences = UserPreferences(),
  val isLoaded: Boolean = false,
)

class MotoLogViewModel(application: Application) : AndroidViewModel(application) {

  private val db = MotoLogDatabase.getInstance(application)
  private val prefsRepo = UserPreferencesRepository(application)
  private val repo = MotoLogRepository(application, db.motoLogDao(), prefsRepo)
  private val updateManager = GitHubUpdateManager(application)

  private val _toastMessage = MutableStateFlow<String?>(null)
  val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

  private val _updatePhase = MutableStateFlow<UpdatePhase>(UpdatePhase.Idle)
  val updatePhase: StateFlow<UpdatePhase> = _updatePhase.asStateFlow()

  private val _tutorialVisible = MutableStateFlow(false)
  val tutorialVisible: StateFlow<Boolean> = _tutorialVisible.asStateFlow()

  private val _tutorialStepIndex = MutableStateFlow(0)
  val tutorialStepIndex: StateFlow<Int> = _tutorialStepIndex.asStateFlow()

  val uiState: StateFlow<MotoLogUiState> =
    combine(
        repo.vehiclesFlow,
        repo.servicePresetsFlow,
        repo.fuelPresetsFlow,
        repo.serviceRecordsFlow,
        repo.fuelRecordsFlow,
        prefsRepo.preferencesFlow,
      ) { values ->
        @Suppress("UNCHECKED_CAST")
        val vehicles = values[0] as List<VehicleEntity>
        @Suppress("UNCHECKED_CAST")
        val servicePresets = values[1] as List<ServicePresetEntity>
        @Suppress("UNCHECKED_CAST")
        val fuelPresets = values[2] as List<FuelPresetEntity>
        @Suppress("UNCHECKED_CAST")
        val serviceRecords = values[3] as List<ServiceRecordEntity>
        @Suppress("UNCHECKED_CAST")
        val fuelRecords = values[4] as List<FuelRecordEntity>
        val prefs = values[5] as UserPreferences

        val activeVehicle =
          vehicles.firstOrNull { it.id == prefs.selectedVehicleId } ?: vehicles.firstOrNull()

        val activeSummary =
          activeVehicle?.let {
            AnalyticsCalculator.buildVehicleSummary(
              vehicle = it,
              allServices = serviceRecords,
              allFuels = fuelRecords,
              presets = servicePresets,
            )
          }

        val scopedServices =
          if (activeVehicle != null) serviceRecords.filter { it.vehicleId == activeVehicle.id }
          else emptyList()
        val scopedFuels =
          if (activeVehicle != null) fuelRecords.filter { it.vehicleId == activeVehicle.id }
          else emptyList()

        val monthlyExpenses =
          AnalyticsCalculator.computeMonthlyExpenses(
            serviceRecords = scopedServices,
            fuelRecords = scopedFuels,
            monthsCount = 6,
          )

        MotoLogUiState(
          vehicles = vehicles,
          activeVehicle = activeVehicle,
          activeSummary = activeSummary,
          servicePresets = servicePresets,
          fuelPresets = fuelPresets,
          serviceRecords = serviceRecords,
          fuelRecords = fuelRecords,
          monthlyExpenses = monthlyExpenses,
          preferences = prefs,
          isLoaded = true,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MotoLogUiState(),
      )

  init {
    viewModelScope.launch {
      repo.ensureDefaultPresetsSeeded()
      repo.seedSampleData(force = false)
      // Always clean up leftover downloaded APK files from prior completed installs
      updateManager.cleanupUpdateFiles()

      val prefs = prefsRepo.preferencesFlow.first()
      if (!prefs.tutorialCompleted) {
        _tutorialVisible.value = true
      }
      if (prefs.autoCheckUpdateOnLaunch && prefs.githubRepo.isNotBlank()) {
        checkUpdates(silent = true)
      }
    }
  }

  fun consumeToast() {
    _toastMessage.value = null
  }

  fun showToast(message: String) {
    _toastMessage.value = message
  }

  // Tutorial controls
  fun startTutorial() {
    _tutorialStepIndex.value = 0
    _tutorialVisible.value = true
  }

  fun setTutorialStep(step: Int) {
    _tutorialStepIndex.value = step
  }

  fun finishTutorial() {
    _tutorialVisible.value = false
    viewModelScope.launch { prefsRepo.setTutorialCompleted(true) }
  }

  // Vehicle actions
  fun selectVehicle(vehicleId: Long) {
    viewModelScope.launch {
      prefsRepo.setSelectedVehicleId(vehicleId)
      WidgetSyncManager.triggerAsyncRefresh(getApplication())
    }
  }

  fun saveVehicle(vehicle: VehicleEntity, onSaved: (() -> Unit)? = null) {
    viewModelScope.launch {
      val id = repo.saveVehicle(vehicle)
      prefsRepo.setSelectedVehicleId(id)
      WidgetSyncManager.triggerAsyncRefresh(getApplication())
      showToast(if (vehicle.id == 0L) "Kendaraan ditambahkan" else "Data kendaraan diperbarui")
      onSaved?.invoke()
    }
  }

  fun deleteVehicle(vehicle: VehicleEntity) {
    viewModelScope.launch {
      repo.deleteVehicle(vehicle)
      showToast("Kendaraan dihapus")
    }
  }

  // Service & Fuel Records
  fun saveServiceRecord(record: ServiceRecordEntity, onSaved: (() -> Unit)? = null) {
    viewModelScope.launch {
      repo.saveServiceRecord(record)
      showToast(if (record.id == 0L) "Catatan servis disimpan" else "Catatan servis diperbarui")
      onSaved?.invoke()
    }
  }

  fun deleteServiceRecord(record: ServiceRecordEntity) {
    viewModelScope.launch {
      repo.deleteServiceRecord(record)
      showToast("Catatan servis dihapus")
    }
  }

  fun saveFuelRecord(record: FuelRecordEntity, onSaved: (() -> Unit)? = null) {
    viewModelScope.launch {
      repo.saveFuelRecord(record)
      showToast(if (record.id == 0L) "Pembelian BBM disimpan" else "Pembelian BBM diperbarui")
      onSaved?.invoke()
    }
  }

  fun deleteFuelRecord(record: FuelRecordEntity) {
    viewModelScope.launch {
      repo.deleteFuelRecord(record)
      showToast("Catatan BBM dihapus")
    }
  }

  // Presets
  fun saveServicePreset(preset: ServicePresetEntity) {
    viewModelScope.launch {
      repo.saveServicePreset(preset)
      showToast("Preset servis disimpan")
    }
  }

  fun deleteServicePreset(preset: ServicePresetEntity) {
    viewModelScope.launch {
      repo.deleteServicePreset(preset)
      showToast("Preset servis dihapus")
    }
  }

  fun saveFuelPreset(preset: FuelPresetEntity) {
    viewModelScope.launch {
      repo.saveFuelPreset(preset)
      showToast("Preset BBM disimpan")
    }
  }

  fun deleteFuelPreset(preset: FuelPresetEntity) {
    viewModelScope.launch {
      repo.deleteFuelPreset(preset)
      showToast("Preset BBM dihapus")
    }
  }

  // Visual Customization
  fun setThemePreset(preset: ThemePreset) {
    viewModelScope.launch { prefsRepo.setThemePreset(preset) }
  }

  fun setDashboardTemplate(template: DashboardTemplate) {
    viewModelScope.launch { prefsRepo.setDashboardTemplate(template) }
  }

  fun setFontOption(font: AppFontOption) {
    viewModelScope.launch { prefsRepo.setFontOption(font) }
  }

  fun setFontScale(scale: Float) {
    viewModelScope.launch { prefsRepo.setFontScale(scale) }
  }

  fun setCustomTextColorHex(hex: String) {
    viewModelScope.launch { prefsRepo.setCustomTextColorHex(hex) }
  }

  fun setCustomAccentColorHex(hex: String) {
    viewModelScope.launch { prefsRepo.setCustomAccentColorHex(hex) }
  }

  fun resetVisualCustomization() {
    viewModelScope.launch {
      prefsRepo.resetVisualCustomization()
      showToast("Tampilan dikembalikan ke default")
    }
  }

  // Local SAF Backup & Restore
  fun onBackupFolderSelected(uri: Uri) {
    val context = getApplication<Application>()
    try {
      val flags =
        Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
      context.contentResolver.takePersistableUriPermission(uri, flags)
    } catch (_: SecurityException) {
      // Some providers may not support persistable flag; still attempt saving URI
    }
    viewModelScope.launch {
      val uriString = uri.toString()
      prefsRepo.setBackupFolderUri(uriString)
      val prefs = prefsRepo.preferencesFlow.first()
      AutoBackupWorker.schedule(context, prefs.backupFrequency, hasFolder = true)
      val result = repo.performManualBackup(uriString)
      when (result) {
        is BackupResult.Success -> showToast("Folder backup aktif & backup awal tersimpan")
        is BackupResult.Error -> showToast(result.message)
      }
    }
  }

  fun setAutoBackupOnInput(enabled: Boolean) {
    viewModelScope.launch { prefsRepo.setAutoBackupOnInput(enabled) }
  }

  fun setBackupFrequency(frequency: BackupFrequency) {
    viewModelScope.launch {
      prefsRepo.setBackupFrequency(frequency)
      val prefs = prefsRepo.preferencesFlow.first()
      AutoBackupWorker.schedule(
        getApplication(),
        frequency,
        hasFolder = prefs.backupFolderUri.isNotBlank(),
      )
    }
  }

  fun triggerManualBackupNow() {
    viewModelScope.launch {
      val prefs = prefsRepo.preferencesFlow.first()
      when (val result = repo.performManualBackup(prefs.backupFolderUri)) {
        is BackupResult.Success -> showToast("Backup sukses: ${result.fileName}")
        is BackupResult.Error -> showToast(result.message)
      }
    }
  }

  fun restoreBackupFromUri(uri: Uri) {
    viewModelScope.launch {
      when (val result = repo.restoreBackup(uri)) {
        is BackupResult.Success -> showToast("Data dipulihkan (${result.recordCount} item)")
        is BackupResult.Error -> showToast(result.message)
      }
    }
  }

  fun resetAllData() {
    viewModelScope.launch {
      repo.resetAllUserData()
      prefsRepo.setDemoDataSeeded(true)
      showToast("Seluruh catatan telah dihapus")
    }
  }

  fun loadSampleData() {
    viewModelScope.launch {
      repo.seedSampleData(force = true)
      showToast("Data contoh berhasil dimuat")
    }
  }

  // GitHub Auto-Update
  fun setGithubRepo(repoSlug: String) {
    viewModelScope.launch {
      prefsRepo.setGithubRepo(repoSlug)
      showToast("Repositori GitHub disimpan")
    }
  }

  fun setAutoCheckUpdateOnLaunch(enabled: Boolean) {
    viewModelScope.launch { prefsRepo.setAutoCheckUpdateOnLaunch(enabled) }
  }

  fun checkUpdates(silent: Boolean = false) {
    viewModelScope.launch {
      val repoSlug = prefsRepo.preferencesFlow.first().githubRepo
      if (repoSlug.isBlank()) {
        if (!silent) {
          _updatePhase.value =
            UpdatePhase.Error(
              "Repositori GitHub belum diisi. Masukkan owner/repo terlebih dahulu."
            )
        }
        return@launch
      }
      _updatePhase.value = UpdatePhase.Checking
      val result = updateManager.checkLatestRelease(repoSlug)
      result.fold(
        onSuccess = { phase ->
          if (silent && phase is UpdatePhase.UpToDate) {
            _updatePhase.value = UpdatePhase.Idle
          } else {
            _updatePhase.value = phase
          }
        },
        onFailure = { error ->
          if (silent) {
            _updatePhase.value = UpdatePhase.Idle
          } else {
            _updatePhase.value =
              UpdatePhase.Error(error.localizedMessage ?: "Gagal memeriksa pembaruan GitHub.")
          }
        },
      )
    }
  }

  fun startDownloadAndInstall(update: AvailableUpdate) {
    viewModelScope.launch {
      updateManager.downloadUpdate(update).collect { phase ->
        _updatePhase.value = phase
        if (phase is UpdatePhase.ReadyToInstall) {
          proceedToInstall(phase.update, phase.apkFilePath)
        }
      }
    }
  }

  fun proceedToInstall(update: AvailableUpdate, apkFilePath: String) {
    if (!updateManager.canInstallPackages()) {
      _updatePhase.value = UpdatePhase.PermissionRequired(update, apkFilePath)
      return
    }
    _updatePhase.value = UpdatePhase.Installing(update, apkFilePath)
    val launched = updateManager.launchApkInstaller(apkFilePath)
    if (!launched) {
      _updatePhase.value = UpdatePhase.Error("File APK tidak ditemukan untuk diinstal.")
    }
  }

  fun openUnknownSourceSettings() {
    getApplication<Application>().startActivity(updateManager.createUnknownSourcesSettingsIntent())
  }

  fun completeAndCleanUpdateCache() {
    val deleted = updateManager.cleanupUpdateFiles()
    _updatePhase.value = UpdatePhase.CompletedAndCleaned(BuildConfig.VERSION_NAME)
    if (deleted > 0) {
      showToast("File installer sementara dibersihkan otomatis")
    }
  }

  fun dismissUpdateDialog() {
    val current = _updatePhase.value
    if (current !is UpdatePhase.Downloading && current !is UpdatePhase.Verifying) {
      if (current is UpdatePhase.Error || current is UpdatePhase.UpToDate || current is UpdatePhase.CompletedAndCleaned) {
        updateManager.cleanupUpdateFiles()
      }
      _updatePhase.value = UpdatePhase.Idle
    }
  }
}
