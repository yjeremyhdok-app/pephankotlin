package com.yjorimhdok.pephan.lib

/**
 * Port 1:1 từ: artifacts/pephan/src/lib/storage-keys.ts
 *
 * Nguồn sự thật duy nhất cho tất cả SharedPreferences keys của app.
 * Không hardcode string "pephan_..." ở bất kỳ đâu khác ngoài file này.
 */
object KEYS {
    // ── Auth / identity ──────────────────────────────────────────────────────
    const val currentUid = "pephan_current_uid"
    const val langSelected = "pephan_lang_selected"
    const val language = "pephan_language"
    const val introSeen = "pephan_intro_seen_v1"
    const val tourDone = "pephan_tour_done"
    const val soundEnabled = "pephan_sound_enabled"
    const val deletePin = "pephan_delete_pin"

    // ── Local DB ─────────────────────────────────────────────────────────────
    const val dbWorkers = "pephan_local_workers"
    const val dbGardens = "pephan_local_garden_owners"
    const val dbRecords = "pephan_local_records"
    const val dbNextId = "pephan_local_next_id"

    // ── Custom jobs ──────────────────────────────────────────────────────────
    const val customJobs = "pephan_custom_hai_khoans"
    const val combineMode = "pephan_combine_mode"
    const val secJobNames = "pephan_sec_job_names"
}

// ── Per-user keys (cần uid) ──────────────────────────────────────────────────
object userKeys {
    fun workerId(uid: String): String = "pephan_workerId_$uid"
    fun gardenId(uid: String): String = "pephan_gardenOwnerId_$uid"
    fun jobType(uid: String): String = "pephan_jobType_$uid"
    fun workerCount(uid: String): String = "pephan_workerCount_$uid"
    fun price(uid: String, wid: Int): String = "pephan_price_${uid}_$wid"
    fun haiMode(uid: String, jobType: String?): String = "pephan_hai_mode_${jobType}_$uid"
}

// ── Per-worker / per-garden keys ─────────────────────────────────────────────
object workerKeys {
    fun lcAttendance(uid: String, wid: String, gid: String): String =
        "pephan_lc_attendance_${uid}_w${wid}_g$gid"

    fun haiNgayAttendance(uid: String, wid: String, gid: String, jobType: String): String =
        "pephan_hai_ngay_attendance_${jobType}_${uid}_w${wid}_g$gid"

    fun lcPeriods(uid: String, wid: String, gid: String): String =
        "pephan_lc_periods_${uid}_w${wid}_g$gid"

    fun khoanPeriods(jobType: String, uid: String, wid: String, gid: String): String =
        "pephan_khoan_periods_${jobType}_${uid}_w${wid}_g$gid"

    fun adminSalary(uid: String, wid: String): String = "pephan_lc_admin_salary_${uid}_w$wid"
    fun overtimeRate(uid: String, wid: String): String = "pephan_lc_overtime_rate_${uid}_w$wid"
    fun wslots(uid: String, wid: String, date: String): String =
        "pephan_wslots_${uid}_w${wid}_$date"
}

// ── Hái khoán / tính khoán keys ──────────────────────────────────────────────

/** Prefix cho các calcType giống tính hố */
fun calcTypeStoragePrefix(ct: String? = null): String {
    if (ct == "bao") return "pephan_bao"
    if (ct == "san_luong_kg") return "pephan_slkg"
    return "pephan_ho"
}

object khoanKeys {
    fun extra(jt: String, wid: Int, gid: Int, date: String, ct: String? = null): String =
        if (!ct.isNullOrEmpty()) {
            "pephan_khoan_extra_${jt}_${ct}_${wid}_${gid}_$date"
        } else {
            "pephan_khoan_extra_${jt}_${wid}_${gid}_$date"
        }

    fun session(jt: String, date: String, ct: String? = null): String =
        "${calcTypeStoragePrefix(ct)}_session_${jt}_$date"

    fun count(jt: String, date: String, workerKey: String, ct: String? = null): String =
        "${calcTypeStoragePrefix(ct)}_count_${jt}_${workerKey}_$date"

    fun lamChung(jt: String, date: String, ct: String? = null): String =
        "${calcTypeStoragePrefix(ct)}_lam_chung_${jt}_$date"
}

object dayDeductKeys {
    fun forJob(jobType: String, ownerId: Int, workerId: Int): String =
        "pephan_day_deduct_${jobType}_${ownerId}_$workerId"
}

object priceKeys {
    fun recentPrices(jobType: String): String = "pephan_recent_prices_$jobType"
    fun extraPrices(jobType: String): String = "pephan_extra_prices_$jobType"
}

object secondaryJobKeys {
    fun entry(uid: String, wid: Int, gid: Int, mainJobType: String, date: String): String =
        "pephan_secondary_${uid}_${wid}_${gid}_${mainJobType}_$date"

    fun prefix(uid: String, wid: Int, gid: Int, mainJobType: String): String =
        "pephan_secondary_${uid}_${wid}_${gid}_${mainJobType}_"
}

// ── System notification keys ─────────────────────────────────────────────────
object notifKeys {
    const val lamCongEnabled = "pephan_notif_lam_cong_enabled"
    const val lamCongHour = "pephan_notif_lam_cong_hour"
    const val lamCongMinute = "pephan_notif_lam_cong_minute"
    const val autoAbsentEnabled = "pephan_notif_auto_absent_enabled"
    const val autoAbsentStartDate = "pephan_notif_auto_absent_start_date"
    const val rankingEnabled = "pephan_notif_ranking_enabled"
    const val harvestUpdatesEnabled = "pephan_notif_harvest_updates_enabled"
    const val lastRankingDate = "pephan_notif_last_ranking_date"
    const val lastRankingJob = "pephan_notif_last_ranking_job"
    const val lastRankingOwner = "pephan_notif_last_ranking_owner"
}

