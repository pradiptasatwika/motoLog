package com.example.data.backup

import com.example.data.local.FuelPresetEntity
import com.example.data.local.FuelRecordEntity
import com.example.data.local.MotoLogDatabase
import com.example.data.local.ServicePresetEntity
import com.example.data.local.ServiceRecordEntity
import com.example.data.local.VehicleEntity
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.max
import kotlin.math.round

@JsonClass(generateAdapter = true)
data class LegacyBackupSnapshot(
  val version: Int = 1,
  val timestamp: Long = 0L,
  val motorcycles: List<LegacyMotorcycle>? = emptyList(),
  val maintenanceRecords: List<LegacyMaintenanceRecord>? = emptyList(),
)

@JsonClass(generateAdapter = true)
data class LegacyMotorcycle(
  val id: String = "",
  val userId: String? = "",
  val brand: String? = "",
  val modelName: String? = "",
  val plateNumber: String? = "",
  val year: Int = 0,
  val initialOdometer: Int = 0,
  val currentOdometer: Int = 0,
  val oilChangeInterval: Int = 3000,
  val notes: String? = "",
  val createdAt: Long = 0L,
)

@JsonClass(generateAdapter = true)
data class LegacyMaintenanceItem(
  val id: String? = "",
  val name: String? = "",
  val cost: Double = 0.0,
  val category: String? = "",
)

@JsonClass(generateAdapter = true)
data class LegacyMaintenanceRecord(
  val id: String = "",
  val motorcycleId: String = "",
  val userId: String? = "",
  val dateMillis: Long = 0L,
  val odometerKm: Int = 0,
  val distanceFromLastKm: Int? = null,
  val serviceTypes: List<String>? = emptyList(),
  val items: List<LegacyMaintenanceItem>? = emptyList(),
  val totalCost: Double = 0.0,
  val workshopName: String? = "",
  val notes: String? = "",
  val liters: Double? = null,
  val fuelType: String? = null,
  val createdAt: Long = 0L,
)

object LegacyBackupMigrator {

  private val accentPaletteHex =
    listOf("#FF7A00", "#22D3EE", "#22C55E", "#A855F7", "#F59E0B", "#EC4899")

  private val literRegex = Regex("""\(([0-9]+(?:[.,][0-9]+)?)\s*L\)""", RegexOption.IGNORE_CASE)

  fun isLegacyFormat(moshi: Moshi, jsonText: String): Boolean {
    val mapType =
      Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
    val rootMap = moshi.adapter<Map<String, Any?>>(mapType).fromJson(jsonText) ?: return false
    return (rootMap.containsKey("motorcycles") || rootMap.containsKey("maintenanceRecords")) &&
      !rootMap.containsKey("vehicles")
  }

  fun parseAndConvert(moshi: Moshi, jsonText: String): BackupSnapshot? {
    val legacyAdapter = moshi.adapter(LegacyBackupSnapshot::class.java)
    val legacy = legacyAdapter.fromJson(jsonText) ?: return null
    return convert(legacy)
  }

  fun convert(legacy: LegacyBackupSnapshot): BackupSnapshot {
    val motorcycles = legacy.motorcycles.orEmpty()
    val records = legacy.maintenanceRecords.orEmpty()

    // Seed default presets with explicit sequential IDs so restored records link reliably
    val servicePresets =
      MotoLogDatabase.defaultServicePresets()
        .mapIndexed { idx, preset -> preset.copy(id = (idx + 1).toLong()) }
        .toMutableList()
    var nextServicePresetId = (servicePresets.size + 1).toLong()

    val fuelPresets =
      MotoLogDatabase.defaultFuelPresets()
        .mapIndexed { idx, preset -> preset.copy(id = (idx + 1).toLong()) }
        .toMutableList()
    var nextFuelPresetId = (fuelPresets.size + 1).toLong()

    // Track highest recorded odometer per legacy motorcycle ID
    val maxOdoByMotoId = mutableMapOf<String, Int>()
    records.forEach { rec ->
      if (rec.motorcycleId.isNotBlank() && rec.odometerKm > 0) {
        val current = maxOdoByMotoId[rec.motorcycleId] ?: 0
        if (rec.odometerKm > current) {
          maxOdoByMotoId[rec.motorcycleId] = rec.odometerKm
        }
      }
    }

    val legacyIdToNewVehicleId = mutableMapOf<String, Long>()
    val oilIntervalByVehicleId = mutableMapOf<Long, Int>()
    val vehicles = mutableListOf<VehicleEntity>()
    var nextVehicleId = 1L

    motorcycles.forEachIndexed { idx, moto ->
      val newId = nextVehicleId++
      if (moto.id.isNotBlank()) {
        legacyIdToNewVehicleId[moto.id] = newId
      }
      val brand = moto.brand.orEmpty().trim()
      val model = moto.modelName.orEmpty().trim()
      val combinedName = listOf(brand, model).filter { it.isNotEmpty() }.joinToString(" ").ifBlank { "Motor ${idx + 1}" }
      val maxOdo = max(moto.currentOdometer, maxOdoByMotoId[moto.id] ?: 0).coerceAtLeast(moto.initialOdometer)
      val oilInterval = moto.oilChangeInterval.takeIf { it >= 500 } ?: 3000

      oilIntervalByVehicleId[newId] = oilInterval
      vehicles.add(
        VehicleEntity(
          id = newId,
          name = combinedName,
          type = "MOTOR",
          brandModel = combinedName,
          plateNumber = moto.plateNumber.orEmpty().trim(),
          year = moto.year.takeIf { it > 1900 } ?: 2020,
          currentOdometerKm = maxOdo,
          accentColorHex = accentPaletteHex[idx % accentPaletteHex.size],
          notes = moto.notes.orEmpty().trim(),
          createdAt = moto.createdAt.takeIf { it > 0L } ?: System.currentTimeMillis(),
        )
      )
    }

    // Ensure orphan maintenance records still map cleanly if motorcycle entry was missing
    val serviceRecords = mutableListOf<ServiceRecordEntity>()
    val fuelRecords = mutableListOf<FuelRecordEntity>()
    var nextServiceRecordId = 1L
    var nextFuelRecordId = 1L

    val sortedRecords =
      records.sortedWith(compareBy<LegacyMaintenanceRecord> { it.dateMillis }.thenBy { it.odometerKm })

    sortedRecords.forEach { rec ->
      val targetVehicleId =
        legacyIdToNewVehicleId[rec.motorcycleId]
          ?: run {
            val fallbackId = nextVehicleId++
            if (rec.motorcycleId.isNotBlank()) {
              legacyIdToNewVehicleId[rec.motorcycleId] = fallbackId
            }
            oilIntervalByVehicleId[fallbackId] = 3000
            vehicles.add(
              VehicleEntity(
                id = fallbackId,
                name = "Motor (Backup Lama)",
                type = "MOTOR",
                brandModel = "Motor",
                plateNumber = "",
                year = 2020,
                currentOdometerKm = maxOdoByMotoId[rec.motorcycleId] ?: rec.odometerKm,
                accentColorHex = accentPaletteHex[(vehicles.size) % accentPaletteHex.size],
                createdAt = rec.createdAt.takeIf { it > 0L } ?: System.currentTimeMillis(),
              )
            )
            fallbackId
          }

      val serviceTypes = rec.serviceTypes.orEmpty().map { it.trim() }.filter { it.isNotEmpty() }
      val items = rec.items.orEmpty()
      val isFuel =
        serviceTypes.any { it.contains("BBM", ignoreCase = true) } ||
          (rec.liters != null && rec.liters > 0.0) ||
          !rec.fuelType.isNullOrBlank() ||
          items.any { it.category.orEmpty().equals("BBM", ignoreCase = true) }

      val recordDate =
        rec.dateMillis.takeIf { it > 0L }
          ?: rec.createdAt.takeIf { it > 0L }
          ?: System.currentTimeMillis()
      val recordCost =
        rec.totalCost.takeIf { it > 0.0 }
          ?: items.sumOf { it.cost.coerceAtLeast(0.0) }

      if (isFuel) {
        val rawFuel =
          rec.fuelType?.trim()?.takeIf { it.isNotEmpty() }
            ?: extractFuelNameFromItems(items)
            ?: "Pertalite"

        val matchedFuelPreset =
          findMatchingFuelPreset(rawFuel, fuelPresets)
            ?: FuelPresetEntity(
                id = nextFuelPresetId++,
                name = rawFuel,
                targetType = "MOTOR",
                defaultPricePerLiter = 10_000.0,
                badgeColorHex = "#3B82F6",
                isCustom = true,
              )
              .also { fuelPresets.add(it) }

        val liters =
          (rec.liters?.takeIf { it > 0.0 } ?: extractLitersFromItems(items) ?: 1.0)
            .coerceAtLeast(0.01)
        val pricePerLiter =
          if (recordCost > 0.0 && liters > 0.0) {
            round((recordCost / liters) * 100.0) / 100.0
          } else {
            matchedFuelPreset.defaultPricePerLiter
          }

        fuelRecords.add(
          FuelRecordEntity(
            id = nextFuelRecordId++,
            vehicleId = targetVehicleId,
            presetId = matchedFuelPreset.id,
            fuelName = matchedFuelPreset.name,
            dateMillis = recordDate,
            odometerKm = rec.odometerKm.coerceAtLeast(0),
            liters = liters,
            totalCost = recordCost.coerceAtLeast(0.0),
            pricePerLiter = pricePerLiter,
            isFullTank = true,
            stationName = rec.workshopName.orEmpty().trim(),
            notes = rec.notes.orEmpty().trim(),
          )
        )
      } else {
        val matchedServicePreset =
          findOrCreateServicePreset(
            serviceTypes = serviceTypes,
            items = items,
            presets = servicePresets,
            nextIdProvider = { nextServicePresetId++ },
          )

        val isOilCategory =
          matchedServicePreset.iconKey == "oil" ||
            matchedServicePreset.name.contains("Oli Mesin", ignoreCase = true)
        val intervalKm =
          if (isOilCategory) {
            oilIntervalByVehicleId[targetVehicleId] ?: matchedServicePreset.intervalKm
          } else {
            matchedServicePreset.intervalKm
          }

        val userNote = rec.notes.orEmpty().trim()
        val itemBreakdown = buildItemBreakdownNote(items, matchedServicePreset.name)
        val combinedNotes = listOf(userNote, itemBreakdown).filter { it.isNotEmpty() }.joinToString(" • ")

        serviceRecords.add(
          ServiceRecordEntity(
            id = nextServiceRecordId++,
            vehicleId = targetVehicleId,
            presetId = matchedServicePreset.id,
            categoryName = matchedServicePreset.name,
            dateMillis = recordDate,
            odometerKm = rec.odometerKm.coerceAtLeast(0),
            cost = recordCost.coerceAtLeast(0.0),
            workshop = rec.workshopName.orEmpty().trim(),
            notes = combinedNotes,
            nextIntervalKm = intervalKm.coerceAtLeast(100),
            nextIntervalDays = matchedServicePreset.intervalDays.coerceAtLeast(7),
          )
        )
      }
    }

    return BackupSnapshot(
      schemaVersion = 1,
      appVersion = "legacy-v${legacy.version}",
      exportedAtMillis = legacy.timestamp.takeIf { it > 0L } ?: System.currentTimeMillis(),
      vehicles = vehicles,
      servicePresets = servicePresets,
      fuelPresets = fuelPresets,
      serviceRecords = serviceRecords,
      fuelRecords = fuelRecords,
    )
  }

  private fun findMatchingFuelPreset(
    rawFuel: String,
    presets: List<FuelPresetEntity>,
  ): FuelPresetEntity? {
    val clean = rawFuel.trim()
    return presets.firstOrNull { it.name.equals(clean, ignoreCase = true) }
      ?: presets.firstOrNull {
        it.name.substringBefore(" (").trim().equals(clean, ignoreCase = true)
      }
      ?: presets.firstOrNull {
        it.name.startsWith("$clean ", ignoreCase = true) ||
          it.name.startsWith("$clean(", ignoreCase = true)
      }
      ?: presets.firstOrNull {
        it.name.contains(clean, ignoreCase = true) || clean.contains(it.name, ignoreCase = true)
      }
  }

  private fun findOrCreateServicePreset(
    serviceTypes: List<String>,
    items: List<LegacyMaintenanceItem>,
    presets: MutableList<ServicePresetEntity>,
    nextIdProvider: () -> Long,
  ): ServicePresetEntity {
    val itemNames = items.mapNotNull { it.name?.trim()?.takeIf(String::isNotEmpty) }
    val allHints = (serviceTypes + itemNames).joinToString(" | ").lowercase(Locale.getDefault())
    val primaryType = serviceTypes.firstOrNull().orEmpty()

    val mappedPresetName: String? =
      when {
        primaryType.contains("ganti oli", ignoreCase = true) ||
          allHints.contains("ganti oli") ||
          allHints.contains("oli mesin") -> "Oli Mesin Motor"
        allHints.contains("oli gardan") -> "Oli Gardan / Matic"
        allHints.contains("cvt") || allHints.contains("v-belt") || allHints.contains("vbelt") ->
          "Servis CVT & V-Belt"
        allHints.contains("kampas rem") || allHints.contains("minyak rem") -> "Kampas Rem Motor"
        allHints.contains("rantai") || allHints.contains("gir") -> "Rantai & Gir"
        allHints.contains("busi") -> "Busi Motor"
        allHints.contains("filter udara") -> "Filter Udara Motor"
        allHints.contains("aki") || allHints.contains("kelistrikan") -> "Aki & Kelistrikan"
        allHints.contains("ban") || allHints.contains("velg") -> "Ban & Velg"
        primaryType.contains("servis rutin", ignoreCase = true) ||
          allHints.contains("tune up") ||
          allHints.contains("servis rutin") -> "Tune Up Berkala"
        else -> null
      }

    if (mappedPresetName != null) {
      presets.firstOrNull { it.name.equals(mappedPresetName, ignoreCase = true) }?.let { return it }
    }

    val fallbackName =
      primaryType.takeIf { it.isNotBlank() }
        ?: itemNames.firstOrNull()
        ?: "Servis Umum"

    presets.firstOrNull { it.name.equals(fallbackName, ignoreCase = true) }?.let { return it }

    val custom =
      ServicePresetEntity(
        id = nextIdProvider(),
        name = fallbackName,
        targetType = "MOTOR",
        intervalKm = 3000,
        intervalDays = 90,
        iconKey = "wrench",
        isCustom = true,
      )
    presets.add(custom)
    return custom
  }

  private fun extractFuelNameFromItems(items: List<LegacyMaintenanceItem>): String? {
    val firstName = items.firstOrNull()?.name?.trim() ?: return null
    val withoutPrefix = firstName.removePrefix("BBM").removePrefix("bbm").trim()
    val cleaned = withoutPrefix.replace(literRegex, "").trim()
    return cleaned.takeIf { it.isNotEmpty() }
  }

  private fun extractLitersFromItems(items: List<LegacyMaintenanceItem>): Double? {
    for (item in items) {
      val name = item.name.orEmpty()
      val match = literRegex.find(name) ?: continue
      val parsed = match.groupValues.getOrNull(1)?.replace(",", ".")?.toDoubleOrNull()
      if (parsed != null && parsed > 0.0) return parsed
    }
    return null
  }

  private fun buildItemBreakdownNote(
    items: List<LegacyMaintenanceItem>,
    categoryName: String,
  ): String {
    val cleanItems = items.filter { !it.name.isNullOrBlank() }
    if (cleanItems.isEmpty()) return ""
    if (cleanItems.size == 1) {
      val singleName = cleanItems.first().name.orEmpty().trim()
      if (
        singleName.equals("Oli Mesin", ignoreCase = true) ||
          singleName.equals(categoryName, ignoreCase = true)
      ) {
        return ""
      }
    }
    val parts =
      cleanItems.joinToString(", ") { item ->
        val name = item.name.orEmpty().trim()
        if (item.cost > 0.0) "$name (${formatRupiahPlain(item.cost)})" else name
      }
    return "Rincian: $parts"
  }

  private fun formatRupiahPlain(amount: Double): String {
    val nf = NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID"))
    nf.maximumFractionDigits = 0
    return "Rp ${nf.format(amount.toLong())}"
  }
}
