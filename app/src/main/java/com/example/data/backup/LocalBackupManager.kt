package com.example.data.backup

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.example.BuildConfig
import com.example.data.local.MotoLogDao
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class LocalBackupManager(
  private val context: Context,
  private val dao: MotoLogDao,
) {
  private val moshi: Moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
  private val adapter = moshi.adapter(BackupSnapshot::class.java).indent("  ")

  suspend fun createSnapshot(): BackupSnapshot =
    withContext(Dispatchers.IO) {
      BackupSnapshot(
        schemaVersion = 1,
        appVersion = BuildConfig.VERSION_NAME,
        exportedAtMillis = System.currentTimeMillis(),
        vehicles = dao.getAllVehiclesOnce(),
        servicePresets = dao.getAllServicePresetsOnce(),
        fuelPresets = dao.getAllFuelPresetsOnce(),
        serviceRecords = dao.getAllServiceRecordsOnce(),
        fuelRecords = dao.getAllFuelRecordsOnce(),
      )
    }

  suspend fun exportToFolder(folderUriString: String?, isAutoInput: Boolean): BackupResult =
    withContext(Dispatchers.IO) {
      if (folderUriString.isNullOrBlank()) {
        return@withContext BackupResult.Error("Folder backup lokal belum dipilih.")
      }
      try {
        val treeUri = Uri.parse(folderUriString)
        val rootDir =
          DocumentFile.fromTreeUri(context, treeUri)
            ?: return@withContext BackupResult.Error("Folder backup tidak dapat diakses.")

        if (!rootDir.canWrite()) {
          return@withContext BackupResult.Error(
            "Izin tulis ke folder backup kedaluwarsa. Pilih ulang folder."
          )
        }

        val snapshot = createSnapshot()
        val jsonContent = adapter.toJson(snapshot)

        val datePart =
          SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(snapshot.exportedAtMillis))
        val targetFileName =
          if (isAutoInput) "motolog_auto_latest.json" else "motolog_backup_$datePart.json"

        // Replace existing file cleanly so SAF does not append (1), (2), etc.
        rootDir.findFile(targetFileName)?.delete()

        val createdFile =
          rootDir.createFile("application/json", targetFileName)
            ?: return@withContext BackupResult.Error("Gagal membuat file backup di folder tujuan.")

        context.contentResolver.openOutputStream(createdFile.uri, "wt")?.use { output ->
          output.write(jsonContent.toByteArray(Charsets.UTF_8))
          output.flush()
        } ?: return@withContext BackupResult.Error("Gagal menulis data ke file backup.")

        val totalCount =
          snapshot.vehicles.size + snapshot.serviceRecords.size + snapshot.fuelRecords.size
        BackupResult.Success(
          fileName = targetFileName,
          recordCount = totalCount,
          timestampMillis = snapshot.exportedAtMillis,
        )
      } catch (e: Exception) {
        BackupResult.Error(e.localizedMessage ?: "Terjadi kesalahan saat membuat backup.")
      }
    }

  suspend fun restoreFromUri(fileUri: Uri): BackupResult =
    withContext(Dispatchers.IO) {
      try {
        val rawText =
          context.contentResolver.openInputStream(fileUri)?.use { input ->
            input.bufferedReader(Charsets.UTF_8).readText()
          } ?: return@withContext BackupResult.Error("File backup tidak dapat dibaca.")

        val cleanJson = rawText.trimStart('\uFEFF').trim()
        if (cleanJson.isEmpty()) {
          return@withContext BackupResult.Error("File backup kosong.")
        }

        val isLegacy = LegacyBackupMigrator.isLegacyFormat(moshi, cleanJson)
        val snapshot =
          if (isLegacy) {
            LegacyBackupMigrator.parseAndConvert(moshi, cleanJson)
          } else {
            adapter.fromJson(cleanJson)
          }
            ?: return@withContext BackupResult.Error("Format JSON backup tidak valid.")

        dao.clearAndRestoreAll(
          vehicles = snapshot.vehicles,
          servicePresets = snapshot.servicePresets,
          fuelPresets = snapshot.fuelPresets,
          serviceRecords = snapshot.serviceRecords,
          fuelRecords = snapshot.fuelRecords,
        )

        val totalCount =
          snapshot.vehicles.size + snapshot.serviceRecords.size + snapshot.fuelRecords.size
        BackupResult.Success(
          fileName = if (isLegacy) "Restore backup lama selesai" else "Restore selesai",
          recordCount = totalCount,
          timestampMillis = System.currentTimeMillis(),
        )
      } catch (e: Exception) {
        BackupResult.Error(e.localizedMessage ?: "Gagal memulihkan data dari file backup.")
      }
    }
}
