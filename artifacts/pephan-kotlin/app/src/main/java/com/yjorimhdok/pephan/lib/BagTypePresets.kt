package com.yjorimhdok.pephan.lib

import android.content.SharedPreferences

/**
 * 5 standard bag-size classifications requested by user:
 * 1) Small (45–50 kg): 30–35 kg (<= 35) -> 0.5 bag
 * 2) 55–65 kg: 35–45 kg (<= 45) -> 0.5 bag
 * 3) 60–75 kg: 50–55 kg (<= 55) -> 0.5 bag
 * 4) 70–85 kg: 55–60 kg (<= 60) -> 0.5 bag
 * 5) 85–100+ kg: 65–75 kg (<= 75) -> 0.5 bag
 */
enum class BagTypePresetId(val key: String) {
    SMALL_45_50("small_45_50"),
    STD_55_65("std_55_65"),
    STD_60_75("std_60_75"),
    LARGE_70_85("large_70_85"),
    XL_85_100("xl_85_100"),
    ;

    companion object {
        fun fromKey(key: String?): BagTypePresetId? =
            entries.find { it.key == key }
    }
}

data class BagTypePreset(
    val id: BagTypePresetId,
    val titleKey: String,
    val ruleKey: String,
    val halfMaxKg: Double,
    val fullMinKg: Double,
) {
    /** Classify a cell's kg value into 0.5 (half bag) or 1.0 (full bag). Returns 0.0 for empty cells. */
    fun classifyKg(kg: Double): Double = when {
        !kg.isFinite() || kg <= 0.0 -> 0.0
        kg <= halfMaxKg -> 0.5
        else -> 1.0
    }
}

val BAG_TYPE_PRESETS: List<BagTypePreset> = listOf(
    BagTypePreset(
        id = BagTypePresetId.SMALL_45_50,
        titleKey = "bag_type_small_45_50",
        ruleKey = "bag_type_small_45_50_sub",
        halfMaxKg = 35.0,
        fullMinKg = 45.0,
    ),
    BagTypePreset(
        id = BagTypePresetId.STD_55_65,
        titleKey = "bag_type_std_55_65",
        ruleKey = "bag_type_std_55_65_sub",
        halfMaxKg = 45.0,
        fullMinKg = 55.0,
    ),
    BagTypePreset(
        id = BagTypePresetId.STD_60_75,
        titleKey = "bag_type_std_60_75",
        ruleKey = "bag_type_std_60_75_sub",
        halfMaxKg = 55.0,
        fullMinKg = 60.0,
    ),
    BagTypePreset(
        id = BagTypePresetId.LARGE_70_85,
        titleKey = "bag_type_large_70_85",
        ruleKey = "bag_type_large_70_85_sub",
        halfMaxKg = 60.0,
        fullMinKg = 70.0,
    ),
    BagTypePreset(
        id = BagTypePresetId.XL_85_100,
        titleKey = "bag_type_xl_85_100",
        ruleKey = "bag_type_xl_85_100_sub",
        halfMaxKg = 75.0,
        fullMinKg = 85.0,
    ),
)

private const val KEY_BAG_TYPE_PRESET = "pephan_bag_type_preset"

fun loadSelectedBagTypePreset(prefs: SharedPreferences): BagTypePreset? {
    val raw = prefs.getString(KEY_BAG_TYPE_PRESET, null)
    val id = BagTypePresetId.fromKey(raw) ?: return null
    return BAG_TYPE_PRESETS.find { it.id == id }
}

fun saveSelectedBagTypePreset(prefs: SharedPreferences, preset: BagTypePreset?) {
    if (preset == null) {
        prefs.edit().remove(KEY_BAG_TYPE_PRESET).apply()
    } else {
        prefs.edit().putString(KEY_BAG_TYPE_PRESET, preset.id.key).apply()
    }
}

fun computeCellBagsForPreset(
    columns: List<List<Double>>,
    preset: BagTypePreset?,
): List<List<Double>> {
    if (preset == null) {
        return columns.map { col -> col.map { 1.0 } }
    }
    var sheetMaxKg = 0.0
    for (col in columns) {
        for (kg in col) {
            if (kg.isFinite() && kg > sheetMaxKg) {
                sheetMaxKg = kg
            }
        }
    }
    // Guard: if not a single bag in the entire sheet reaches this bag type's full range
    // (e.g. picking "Bao 85-100+ kg" on a sheet of ~70 kg bags), do not mark every cell as 0.5.
    if (sheetMaxKg < preset.fullMinKg) {
        return columns.map { col -> col.map { 1.0 } }
    }
    return columns.map { col ->
        var nonEmptyCount = 0
        var colMaxKg = 0.0
        var halfCount = 0
        for (kg in col) {
            if (kg.isFinite() && kg > 0.0) {
                nonEmptyCount++
                if (kg > colMaxKg) colMaxKg = kg
                if (kg <= preset.halfMaxKg) halfCount++
            }
        }
        // Guard: if an entire 3+ row column has zero full-size bags and every cell would be 0.5,
        // keep that column as full bags instead of filling the whole column with 0.5.
        val skipColumn = nonEmptyCount >= 3 && colMaxKg < preset.fullMinKg && halfCount == nonEmptyCount
        col.map { kg ->
            when {
                !kg.isFinite() || kg <= 0.0 -> 1.0
                skipColumn -> 1.0
                else -> preset.classifyKg(kg)
            }
        }
    }
}
