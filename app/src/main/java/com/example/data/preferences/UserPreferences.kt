package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "motolog_prefs")

enum class ThemePreset(val label: String, val description: String, val isDark: Boolean) {
  DARK_AUTOMOTIVE("Dark Automotive", "Obsidian gelap & aksen amber mekanik", true),
  MIDNIGHT_NEON("Midnight Neon", "Biru malam pekat & aksen cyan elektrik", true),
  CARBON_SPORT("Carbon Sport", "Karbon abu gelap & merah sporty", true),
  CLEAN_DAYLIGHT("Clean Daylight", "Terang bersih modern & biru kobalt", false),
  TOURING_FOREST("Touring Forest", "Hijau petualang gelap & emas pasir", true),
}

enum class DashboardTemplate(val label: String, val description: String) {
  COCKPIT_MODERN("Cockpit Modern", "Kartu odometer radial & aksi cepat menonjol"),
  MINIMAL_COMPACT("Minimalis Ringkas", "Daftar padat fokus angka & jadwal servis"),
  BENTO_GRID("Bento Grid", "Grid 2 kolom asimetris serba cepat"),
  INSTRUMENT_HUD("Kluster Gauge HUD", "Panel instrumen tanpa card dengan dial servis & odometer besar"),
  VINTAGE_CHROME("Klasik Retro", "Dasbor kayu walnut, dial krem klasik & bezel krom"),
}

enum class AppFontOption(val label: String) {
  PLUS_JAKARTA_SANS("Plus Jakarta Sans"),
  SPACE_GROTESK("Space Grotesk"),
  OUTFIT("Outfit"),
  INTER("Inter"),
  JETBRAINS_MONO("JetBrains Mono"),
  ROBOTO_MONO("Roboto Mono"),
}

enum class BackupFrequency(val label: String) {
  OFF("Nonaktif"),
  DAILY("Setiap Hari"),
  EVERY_3_DAYS("Setiap 3 Hari"),
  WEEKLY("Setiap Minggu"),
}

data class UserPreferences(
  val selectedVehicleId: Long = -1L,
  val themePreset: ThemePreset = ThemePreset.DARK_AUTOMOTIVE,
  val dashboardTemplate: DashboardTemplate = DashboardTemplate.COCKPIT_MODERN,
  val fontOption: AppFontOption = AppFontOption.PLUS_JAKARTA_SANS,
  val fontScale: Float = 1.0f,
  val customTextColorHex: String = "",
  val customAccentColorHex: String = "",
  val backupFolderUri: String = "",
  val autoBackupOnInput: Boolean = true,
  val backupFrequency: BackupFrequency = BackupFrequency.DAILY,
  val lastBackupTimeMillis: Long = 0L,
  val lastBackupStatus: String = "Belum ada backup",
  val githubRepo: String = "", // Kosong secara default sesuai preferensi user
  val autoCheckUpdateOnLaunch: Boolean = true,
  val tutorialCompleted: Boolean = false,
  val demoDataSeeded: Boolean = false,
)

class UserPreferencesRepository(private val context: Context) {

  private object Keys {
    val SELECTED_VEHICLE_ID = longPreferencesKey("selected_vehicle_id")
    val THEME_PRESET = stringPreferencesKey("theme_preset")
    val DASHBOARD_TEMPLATE = stringPreferencesKey("dashboard_template")
    val FONT_OPTION = stringPreferencesKey("font_option")
    val FONT_SCALE = floatPreferencesKey("font_scale")
    val CUSTOM_TEXT_COLOR = stringPreferencesKey("custom_text_color")
    val CUSTOM_ACCENT_COLOR = stringPreferencesKey("custom_accent_color")
    val BACKUP_FOLDER_URI = stringPreferencesKey("backup_folder_uri")
    val AUTO_BACKUP_ON_INPUT = booleanPreferencesKey("auto_backup_on_input")
    val BACKUP_FREQUENCY = stringPreferencesKey("backup_frequency")
    val LAST_BACKUP_TIME = longPreferencesKey("last_backup_time")
    val LAST_BACKUP_STATUS = stringPreferencesKey("last_backup_status")
    val GITHUB_REPO = stringPreferencesKey("github_repo")
    val AUTO_CHECK_UPDATE = booleanPreferencesKey("auto_check_update")
    val TUTORIAL_COMPLETED = booleanPreferencesKey("tutorial_completed")
    val DEMO_DATA_SEEDED = booleanPreferencesKey("demo_data_seeded")
  }

  val preferencesFlow: Flow<UserPreferences> =
    context.dataStore.data.map { prefs ->
      UserPreferences(
        selectedVehicleId = prefs[Keys.SELECTED_VEHICLE_ID] ?: -1L,
        themePreset =
          runCatching { ThemePreset.valueOf(prefs[Keys.THEME_PRESET] ?: "") }
            .getOrDefault(ThemePreset.DARK_AUTOMOTIVE),
        dashboardTemplate =
          runCatching { DashboardTemplate.valueOf(prefs[Keys.DASHBOARD_TEMPLATE] ?: "") }
            .getOrDefault(DashboardTemplate.COCKPIT_MODERN),
        fontOption =
          runCatching { AppFontOption.valueOf(prefs[Keys.FONT_OPTION] ?: "") }
            .getOrDefault(AppFontOption.PLUS_JAKARTA_SANS),
        fontScale = (prefs[Keys.FONT_SCALE] ?: 1.0f).coerceIn(0.85f, 1.25f),
        customTextColorHex = prefs[Keys.CUSTOM_TEXT_COLOR] ?: "",
        customAccentColorHex = prefs[Keys.CUSTOM_ACCENT_COLOR] ?: "",
        backupFolderUri = prefs[Keys.BACKUP_FOLDER_URI] ?: "",
        autoBackupOnInput = prefs[Keys.AUTO_BACKUP_ON_INPUT] ?: true,
        backupFrequency =
          runCatching { BackupFrequency.valueOf(prefs[Keys.BACKUP_FREQUENCY] ?: "") }
            .getOrDefault(BackupFrequency.DAILY),
        lastBackupTimeMillis = prefs[Keys.LAST_BACKUP_TIME] ?: 0L,
        lastBackupStatus = prefs[Keys.LAST_BACKUP_STATUS] ?: "Belum ada backup",
        githubRepo = prefs[Keys.GITHUB_REPO] ?: "",
        autoCheckUpdateOnLaunch = prefs[Keys.AUTO_CHECK_UPDATE] ?: true,
        tutorialCompleted = prefs[Keys.TUTORIAL_COMPLETED] ?: false,
        demoDataSeeded = prefs[Keys.DEMO_DATA_SEEDED] ?: false,
      )
    }

  suspend fun setSelectedVehicleId(id: Long) {
    context.dataStore.edit { it[Keys.SELECTED_VEHICLE_ID] = id }
  }

  suspend fun setThemePreset(preset: ThemePreset) {
    context.dataStore.edit { it[Keys.THEME_PRESET] = preset.name }
  }

  suspend fun setDashboardTemplate(template: DashboardTemplate) {
    context.dataStore.edit { it[Keys.DASHBOARD_TEMPLATE] = template.name }
  }

  suspend fun setFontOption(font: AppFontOption) {
    context.dataStore.edit { it[Keys.FONT_OPTION] = font.name }
  }

  suspend fun setFontScale(scale: Float) {
    context.dataStore.edit { it[Keys.FONT_SCALE] = scale.coerceIn(0.85f, 1.25f) }
  }

  suspend fun setCustomTextColorHex(hex: String) {
    context.dataStore.edit { it[Keys.CUSTOM_TEXT_COLOR] = hex }
  }

  suspend fun setCustomAccentColorHex(hex: String) {
    context.dataStore.edit { it[Keys.CUSTOM_ACCENT_COLOR] = hex }
  }

  suspend fun resetVisualCustomization() {
    context.dataStore.edit {
      it[Keys.THEME_PRESET] = ThemePreset.DARK_AUTOMOTIVE.name
      it[Keys.DASHBOARD_TEMPLATE] = DashboardTemplate.COCKPIT_MODERN.name
      it[Keys.FONT_OPTION] = AppFontOption.PLUS_JAKARTA_SANS.name
      it[Keys.FONT_SCALE] = 1.0f
      it[Keys.CUSTOM_TEXT_COLOR] = ""
      it[Keys.CUSTOM_ACCENT_COLOR] = ""
    }
  }

  suspend fun setBackupFolderUri(uri: String) {
    context.dataStore.edit { it[Keys.BACKUP_FOLDER_URI] = uri }
  }

  suspend fun setAutoBackupOnInput(enabled: Boolean) {
    context.dataStore.edit { it[Keys.AUTO_BACKUP_ON_INPUT] = enabled }
  }

  suspend fun setBackupFrequency(freq: BackupFrequency) {
    context.dataStore.edit { it[Keys.BACKUP_FREQUENCY] = freq.name }
  }

  suspend fun recordBackupStatus(timestampMillis: Long, statusText: String) {
    context.dataStore.edit {
      it[Keys.LAST_BACKUP_TIME] = timestampMillis
      it[Keys.LAST_BACKUP_STATUS] = statusText
    }
  }

  suspend fun setGithubRepo(repo: String) {
    context.dataStore.edit { it[Keys.GITHUB_REPO] = repo.trim() }
  }

  suspend fun setAutoCheckUpdateOnLaunch(enabled: Boolean) {
    context.dataStore.edit { it[Keys.AUTO_CHECK_UPDATE] = enabled }
  }

  suspend fun setTutorialCompleted(completed: Boolean) {
    context.dataStore.edit { it[Keys.TUTORIAL_COMPLETED] = completed }
  }

  suspend fun setDemoDataSeeded(seeded: Boolean) {
    context.dataStore.edit { it[Keys.DEMO_DATA_SEEDED] = seeded }
  }
}
