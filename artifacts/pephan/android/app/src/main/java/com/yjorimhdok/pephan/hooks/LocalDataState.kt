package com.yjorimhdok.pephan.hooks

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import com.yjorimhdok.pephan.lib.LocalDb
import com.yjorimhdok.pephan.lib.LocalGardenOwner
import com.yjorimhdok.pephan.lib.LocalRecord
import com.yjorimhdok.pephan.lib.LocalRecordWithRelations
import com.yjorimhdok.pephan.lib.LocalWorker
import com.yjorimhdok.pephan.lib.RecordInput
import com.yjorimhdok.pephan.lib.SetDayCoopResult

/**
 * Port 1:1 từ: artifacts/pephan/src/hooks/use-local-data.tsx
 */
@Stable
class LocalDataStateHolder(val db: LocalDb) {
    var workers: List<LocalWorker> by mutableStateOf(db.getWorkers())
        private set

    var gardenOwners: List<LocalGardenOwner> by mutableStateOf(db.getGardenOwners())
        private set

    var allRecords: List<LocalRecord> by mutableStateOf(db.getAllRecords())
        private set

    fun reloadAll() {
        workers = db.getWorkers()
        gardenOwners = db.getGardenOwners()
        allRecords = db.getAllRecords()
    }

    fun createWorker(name: String): LocalWorker {
        val w = db.createWorker(name)
        workers = db.getWorkers()
        return w
    }

    fun updateWorker(id: Int, name: String) {
        db.updateWorker(id, name)
        workers = db.getWorkers()
    }

    fun deleteWorker(id: Int) {
        db.deleteWorker(id)
        workers = db.getWorkers()
        allRecords = db.getAllRecords()
    }

    fun createGardenOwner(name: String): LocalGardenOwner {
        val g = db.createGardenOwner(name)
        gardenOwners = db.getGardenOwners()
        return g
    }

    fun updateGardenOwner(id: Int, name: String) {
        db.updateGardenOwner(id, name)
        gardenOwners = db.getGardenOwners()
    }

    fun deleteGardenOwner(id: Int) {
        db.deleteGardenOwner(id)
        gardenOwners = db.getGardenOwners()
        allRecords = db.getAllRecords()
    }

    fun upsertRecord(input: RecordInput): LocalRecordWithRelations {
        val r = db.upsertRecord(input)
        allRecords = db.getAllRecords()
        return r
    }

    fun updateRecord(id: Int, input: RecordInput): LocalRecordWithRelations? {
        val r = db.updateRecord(id, input)
        allRecords = db.getAllRecords()
        return r
    }

    fun snapshotLegacyRecordPrices(
        workerId: Int,
        price: Double,
        excludeRecordId: Int? = null,
    ): Boolean {
        val changed = db.snapshotLegacyRecordPrices(workerId, price, excludeRecordId)
        if (changed) allRecords = db.getAllRecords()
        return changed
    }

    fun setDayCoopWorkers(
        workerId: Int,
        gardenOwnerId: Int,
        date: String,
        jobType: String? = null,
        calcType: String? = null,
        partnerIds: List<Int>,
        fallbackPricePerKg: Double? = null,
    ): SetDayCoopResult {
        val res = db.setDayCoopWorkers(
            workerId = workerId,
            gardenOwnerId = gardenOwnerId,
            date = date,
            jobType = jobType,
            calcType = calcType,
            partnerIds = partnerIds,
            fallbackPricePerKg = fallbackPricePerKg,
        )
        if (res.updated) allRecords = db.getAllRecords()
        return res
    }

    fun deleteRecord(id: Int) {
        db.deleteRecord(id)
        allRecords = db.getAllRecords()
    }
}

val LocalDataContext = staticCompositionLocalOf<LocalDataStateHolder> {
    error("useLocalData must be inside LocalDataProvider")
}

@Composable
fun LocalDataProvider(
    state: LocalDataStateHolder,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalDataContext provides state, content = content)
}

@Composable
fun useLocalData(): LocalDataStateHolder = LocalDataContext.current
