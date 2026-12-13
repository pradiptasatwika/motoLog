package com.example.data.backup

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.local.MotoLogDatabase
import com.example.data.preferences.BackupFrequency
import com.example.data.preferences.UserPreferencesRepository
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first

class AutoBackupWorker(
  appContext: Context,
  workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

  override suspend fun doWork(): Result {
    val prefsRepo = UserPreferencesRepository(applicationContext)
    val prefs = prefsRepo.preferencesFlow.first()

    if (prefs.backupFolderUri.isBlank() || prefs.backupFrequency == BackupFrequency.OFF) {
      return Result.success()
    }

    val dao = MotoLogDatabase.getInstance(applicationContext).motoLogDao()
    val backupManager = LocalBackupManager(applicationContext, dao)

    return when (val result = backupManager.exportToFolder(prefs.backupFolderUri, isAutoInput = false)) {
      is BackupResult.Success -> {
        prefsRepo.recordBackupStatus(
          timestampMillis = result.timestampMillis,
          statusText = "Backup berkala sukses: ${result.fileName}",
        )
        Result.success()
      }
      is BackupResult.Error -> {
        prefsRepo.recordBackupStatus(
          timestampMillis = System.currentTimeMillis(),
          statusText = "Backup berkala gagal: ${result.message}",
        )
        Result.retry()
      }
    }
  }

  companion object {
    private const val WORK_NAME = "motolog_periodic_local_backup"

    fun schedule(context: Context, frequency: BackupFrequency, hasFolder: Boolean) {
      val workManager = WorkManager.getInstance(context)
      if (!hasFolder || frequency == BackupFrequency.OFF) {
        workManager.cancelUniqueWork(WORK_NAME)
        return
      }

      val intervalHours =
        when (frequency) {
          BackupFrequency.DAILY -> 24L
          BackupFrequency.EVERY_3_DAYS -> 72L
          BackupFrequency.WEEKLY -> 168L
          BackupFrequency.OFF -> return
        }

      val request =
        PeriodicWorkRequestBuilder<AutoBackupWorker>(intervalHours, TimeUnit.HOURS).build()

      workManager.enqueueUniquePeriodicWork(
        WORK_NAME,
        ExistingPeriodicWorkPolicy.UPDATE,
        request,
      )
    }
  }
}
