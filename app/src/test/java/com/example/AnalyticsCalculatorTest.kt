package com.example

import com.example.data.local.FuelRecordEntity
import com.example.data.local.ServicePresetEntity
import com.example.data.local.ServiceRecordEntity
import com.example.data.local.VehicleEntity
import com.example.data.repository.AnalyticsCalculator
import com.example.data.repository.ServiceUrgency
import com.example.update.GitHubUpdateManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AnalyticsCalculatorTest {

  @Test
  fun serviceEstimateDetectsOverdueByKmOrDays() {
    val now = 1_700_000_000_000L
    val dayMs = 86_400_000L
    val vehicle =
      VehicleEntity(
        id = 1L,
        name = "Vario 160",
        type = "MOTOR",
        brandModel = "Honda Vario 160",
        plateNumber = "B 1234 ABC",
        year = 2024,
        currentOdometerKm = 12_100,
      )
    val service =
      ServiceRecordEntity(
        id = 10L,
        vehicleId = 1L,
        categoryName = "Oli Mesin Motor",
        dateMillis = now - (30L * dayMs),
        odometerKm = 10_000,
        cost = 85_000.0,
        nextIntervalKm = 2000,
        nextIntervalDays = 60,
      )
    val presets =
      listOf(
        ServicePresetEntity(
          id = 1L,
          name = "Oli Mesin Motor",
          targetType = "MOTOR",
          intervalKm = 2000,
          intervalDays = 60,
        )
      )

    val estimates = AnalyticsCalculator.computeServiceEstimates(vehicle, listOf(service), presets, now)
    assertEquals(1, estimates.size)
    assertEquals(ServiceUrgency.OVERDUE, estimates.first().urgency)
    assertEquals(-100, estimates.first().remainingKm)
    assertEquals(30, estimates.first().remainingDays)
  }

  @Test
  fun fuelEfficiencyComputesKmPerLiter() {
    val records =
      listOf(
        FuelRecordEntity(
          id = 1L,
          vehicleId = 1L,
          fuelName = "Pertamax",
          dateMillis = 1000L,
          odometerKm = 1000,
          liters = 4.0,
          totalCost = 52_000.0,
          pricePerLiter = 13_000.0,
        ),
        FuelRecordEntity(
          id = 2L,
          vehicleId = 1L,
          fuelName = "Pertamax",
          dateMillis = 2000L,
          odometerKm = 1225,
          liters = 5.0,
          totalCost = 65_000.0,
          pricePerLiter = 13_000.0,
        ),
      )

    val avg = AnalyticsCalculator.computeAverageKmPerLiter(records)
    assertNotNull(avg)
    assertEquals(45.0, avg!!, 0.01)
  }

  @Test
  fun githubVersionComparisonWorksForSemanticTags() {
    assertTrue(GitHubUpdateManager.compareVersions("v1.0.1", "1.0") > 0)
    assertEquals(0, GitHubUpdateManager.compareVersions("v1.0.0", "1.0"))
    assertEquals("ekofebri/motolog", GitHubUpdateManager.normalizeRepoSlug("https://github.com/ekofebri/motolog.git"))
  }
}
