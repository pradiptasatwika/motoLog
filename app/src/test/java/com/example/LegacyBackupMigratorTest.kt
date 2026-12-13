package com.example

import com.example.data.backup.LegacyBackupMigrator
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LegacyBackupMigratorTest {

  private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()

  @Test
  fun detectsLegacyBackupAndSeparatesVehiclesServicesAndFuel() {
    val legacyJson =
      """
      {
        "version": 1,
        "timestamp": 1797156911230,
        "motorcycles": [
          {
            "id": "moto-1",
            "userId": "",
            "brand": "Yamaha",
            "modelName": "Vixion",
            "plateNumber": "AD 4094 LU",
            "year": 2017,
            "initialOdometer": 124137,
            "currentOdometer": 124137,
            "oilChangeInterval": 3000,
            "notes": "",
            "createdAt": 1791211099877
          },
          {
            "id": "moto-2",
            "userId": "",
            "brand": "Honda",
            "modelName": "Vario 125",
            "plateNumber": "AD 6123 GU",
            "year": 2016,
            "initialOdometer": 0,
            "currentOdometer": 110828,
            "oilChangeInterval": 3000,
            "notes": "",
            "createdAt": 1788092074244
          }
        ],
        "maintenanceRecords": [
          {
            "id": "rec-fuel-1",
            "motorcycleId": "moto-2",
            "dateMillis": 1796780211675,
            "odometerKm": 112112,
            "distanceFromLastKm": 242,
            "serviceTypes": ["Pembelian BBM"],
            "items": [
              {"id": "i1", "name": "BBM Pertalite (5.0 L)", "cost": 50000, "category": "BBM"}
            ],
            "totalCost": 50000,
            "workshopName": "Pucangsawit",
            "notes": "",
            "liters": 5.0,
            "fuelType": "Pertalite",
            "createdAt": 1796780234062
          },
          {
            "id": "rec-fuel-2",
            "motorcycleId": "moto-1",
            "dateMillis": 1794788408212,
            "odometerKm": 24208,
            "serviceTypes": ["Pembelian BBM"],
            "items": [
              {"id": "i2", "name": "BBM Pertamax (3.13 L)", "cost": 50000, "category": "BBM"}
            ],
            "totalCost": 50000,
            "workshopName": "manahan",
            "notes": "",
            "liters": 3.13,
            "fuelType": "Pertamax",
            "createdAt": 1794788431443
          },
          {
            "id": "rec-svc-1",
            "motorcycleId": "moto-2",
            "dateMillis": 1794290867454,
            "odometerKm": 110828,
            "distanceFromLastKm": 3567,
            "serviceTypes": ["Ganti Oli"],
            "items": [
              {"id": "i3", "name": "Oli Mesin", "cost": 60000, "category": "Oli"}
            ],
            "totalCost": 60000,
            "workshopName": "dunia motor",
            "notes": "federal",
            "createdAt": 1794290942871
          },
          {
            "id": "rec-svc-2",
            "motorcycleId": "moto-2",
            "dateMillis": 1769791117100,
            "odometerKm": 98340,
            "distanceFromLastKm": 3765,
            "serviceTypes": ["Ganti Oli", "Servis Rutin", "Ganti Sparepart"],
            "items": [
              {"id": "i4", "name": "Oli Mesin", "cost": 70000, "category": "Oli"},
              {"id": "i5", "name": "Jasa Servis", "cost": 60000, "category": "Servis"},
              {"id": "i6", "name": "V-Belt", "cost": 140000, "category": "Sparepart"}
            ],
            "totalCost": 270000,
            "workshopName": "",
            "notes": "",
            "createdAt": 1788108021850
          }
        ]
      }
      """.trimIndent()

    assertTrue(LegacyBackupMigrator.isLegacyFormat(moshi, legacyJson))

    val snapshot = LegacyBackupMigrator.parseAndConvert(moshi, legacyJson)
    assertNotNull(snapshot)
    snapshot!!

    assertEquals(2, snapshot.vehicles.size)
    val vixion = snapshot.vehicles[0]
    val vario = snapshot.vehicles[1]
    assertEquals("Yamaha Vixion", vixion.name)
    assertEquals(124137, vixion.currentOdometerKm)
    assertEquals("Honda Vario 125", vario.name)
    assertEquals(112112, vario.currentOdometerKm)

    assertEquals(2, snapshot.fuelRecords.size)
    val pertamaxEntry = snapshot.fuelRecords.first { it.vehicleId == vixion.id }
    val pertaliteEntry = snapshot.fuelRecords.first { it.vehicleId == vario.id }
    assertEquals("Pertamax (RON 92)", pertamaxEntry.fuelName)
    assertEquals("manahan", pertamaxEntry.stationName)
    assertEquals("Pertalite (RON 90)", pertaliteEntry.fuelName)
    assertEquals(10000.0, pertaliteEntry.pricePerLiter, 0.01)

    assertEquals(2, snapshot.serviceRecords.size)
    val singleOilVisit = snapshot.serviceRecords.first { it.odometerKm == 110828 }
    assertEquals("Oli Mesin Motor", singleOilVisit.categoryName)
    assertEquals("dunia motor", singleOilVisit.workshop)
    assertEquals("federal", singleOilVisit.notes)
    assertEquals(3000, singleOilVisit.nextIntervalKm)

    val multiItemVisit = snapshot.serviceRecords.first { it.odometerKm == 98340 }
    assertEquals("Oli Mesin Motor", multiItemVisit.categoryName)
    assertEquals(270000.0, multiItemVisit.cost, 0.01)
    assertTrue(multiItemVisit.notes.contains("V-Belt"))
    assertTrue(multiItemVisit.notes.contains("Jasa Servis"))
  }

  @Test
  fun doesNotMisidentifyNewSnapshotFormatAsLegacy() {
    val newJson =
      """
      {
        "schemaVersion": 1,
        "appVersion": "1.0",
        "exportedAtMillis": 1700000000000,
        "vehicles": [],
        "servicePresets": [],
        "fuelPresets": [],
        "serviceRecords": [],
        "fuelRecords": []
      }
      """.trimIndent()

    assertFalse(LegacyBackupMigrator.isLegacyFormat(moshi, newJson))
  }
}
