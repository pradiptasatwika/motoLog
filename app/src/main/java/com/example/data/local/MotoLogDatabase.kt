package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities =
    [
      VehicleEntity::class,
      ServicePresetEntity::class,
      FuelPresetEntity::class,
      ServiceRecordEntity::class,
      FuelRecordEntity::class,
    ],
  version = 1,
  exportSchema = false,
)
abstract class MotoLogDatabase : RoomDatabase() {
  abstract fun motoLogDao(): MotoLogDao

  companion object {
    @Volatile private var INSTANCE: MotoLogDatabase? = null

    fun getInstance(context: Context): MotoLogDatabase {
      return INSTANCE
        ?: synchronized(this) {
          val instance =
            Room.databaseBuilder(
                context.applicationContext,
                MotoLogDatabase::class.java,
                "motolog_sql.db",
              )
              .fallbackToDestructiveMigration(dropAllTables = true)
              .build()
          INSTANCE = instance
          instance
        }
    }

    fun defaultServicePresets(): List<ServicePresetEntity> =
      listOf(
        // Sepeda Motor
        ServicePresetEntity(
          name = "Oli Mesin Motor",
          targetType = "MOTOR",
          intervalKm = 2000,
          intervalDays = 60,
          iconKey = "oil",
        ),
        ServicePresetEntity(
          name = "Oli Gardan / Matic",
          targetType = "MOTOR",
          intervalKm = 6000,
          intervalDays = 180,
          iconKey = "gear",
        ),
        ServicePresetEntity(
          name = "Servis CVT & V-Belt",
          targetType = "MOTOR",
          intervalKm = 8000,
          intervalDays = 180,
          iconKey = "transmission",
        ),
        ServicePresetEntity(
          name = "Rantai & Gir",
          targetType = "MOTOR",
          intervalKm = 2500,
          intervalDays = 60,
          iconKey = "chain",
        ),
        ServicePresetEntity(
          name = "Kampas Rem Motor",
          targetType = "MOTOR",
          intervalKm = 10000,
          intervalDays = 240,
          iconKey = "brake",
        ),
        ServicePresetEntity(
          name = "Busi Motor",
          targetType = "MOTOR",
          intervalKm = 8000,
          intervalDays = 180,
          iconKey = "spark",
        ),
        ServicePresetEntity(
          name = "Filter Udara Motor",
          targetType = "MOTOR",
          intervalKm = 12000,
          intervalDays = 270,
          iconKey = "air",
        ),
        // Mobil
        ServicePresetEntity(
          name = "Oli Mesin Mobil",
          targetType = "MOBIL",
          intervalKm = 5000,
          intervalDays = 180,
          iconKey = "oil",
        ),
        ServicePresetEntity(
          name = "Filter Oli & Udara Mobil",
          targetType = "MOBIL",
          intervalKm = 10000,
          intervalDays = 180,
          iconKey = "air",
        ),
        ServicePresetEntity(
          name = "Spooring & Balancing",
          targetType = "MOBIL",
          intervalKm = 10000,
          intervalDays = 180,
          iconKey = "tire",
        ),
        ServicePresetEntity(
          name = "Servis Rem & Minyak Rem",
          targetType = "MOBIL",
          intervalKm = 20000,
          intervalDays = 365,
          iconKey = "brake",
        ),
        ServicePresetEntity(
          name = "Servis AC & Filter Kabin",
          targetType = "MOBIL",
          intervalKm = 10000,
          intervalDays = 180,
          iconKey = "ac",
        ),
        ServicePresetEntity(
          name = "Oli Transmisi / Matic Mobil",
          targetType = "MOBIL",
          intervalKm = 40000,
          intervalDays = 730,
          iconKey = "transmission",
        ),
        // Umum
        ServicePresetEntity(
          name = "Aki & Kelistrikan",
          targetType = "ALL",
          intervalKm = 20000,
          intervalDays = 365,
          iconKey = "battery",
        ),
        ServicePresetEntity(
          name = "Ban & Velg",
          targetType = "ALL",
          intervalKm = 15000,
          intervalDays = 365,
          iconKey = "tire",
        ),
        ServicePresetEntity(
          name = "Tune Up Berkala",
          targetType = "ALL",
          intervalKm = 10000,
          intervalDays = 180,
          iconKey = "wrench",
        ),
      )

    fun defaultFuelPresets(): List<FuelPresetEntity> =
      listOf(
        FuelPresetEntity(
          name = "Pertalite (RON 90)",
          targetType = "ALL",
          defaultPricePerLiter = 10000.0,
          badgeColorHex = "#22C55E",
        ),
        FuelPresetEntity(
          name = "Pertamax (RON 92)",
          targetType = "ALL",
          defaultPricePerLiter = 12950.0,
          badgeColorHex = "#3B82F6",
        ),
        FuelPresetEntity(
          name = "Pertamax Green 95",
          targetType = "ALL",
          defaultPricePerLiter = 13900.0,
          badgeColorHex = "#A855F7",
        ),
        FuelPresetEntity(
          name = "Pertamax Turbo (RON 98)",
          targetType = "ALL",
          defaultPricePerLiter = 14400.0,
          badgeColorHex = "#EF4444",
        ),
        FuelPresetEntity(
          name = "Shell Super (RON 92)",
          targetType = "ALL",
          defaultPricePerLiter = 13200.0,
          badgeColorHex = "#F59E0B",
        ),
        FuelPresetEntity(
          name = "Shell V-Power (RON 95)",
          targetType = "ALL",
          defaultPricePerLiter = 14100.0,
          badgeColorHex = "#DC2626",
        ),
        FuelPresetEntity(
          name = "Dexlite (CN 51)",
          targetType = "MOBIL",
          defaultPricePerLiter = 14050.0,
          badgeColorHex = "#64748B",
        ),
        FuelPresetEntity(
          name = "Pertamina Dex (CN 53)",
          targetType = "MOBIL",
          defaultPricePerLiter = 14350.0,
          badgeColorHex = "#0EA5E9",
        ),
      )
  }
}
