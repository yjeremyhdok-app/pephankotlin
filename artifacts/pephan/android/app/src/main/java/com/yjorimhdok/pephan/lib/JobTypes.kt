package com.yjorimhdok.pephan.lib

/**
 * Port 1:1 từ: artifacts/pephan/src/lib/job-types.ts
 *
 * Constants cho tất cả job type strings.
 * Không hardcode "hai_ca_phe", "lam_cong"... ở nơi khác.
 */
object JOB_TYPES {
    const val HAI_CA_PHE = "hai_ca_phe"
    const val HAI_TIEU = "hai_tieu"
    const val LAM_CONG = "lam_cong"

    val ALL: Set<String> = setOf(HAI_CA_PHE, HAI_TIEU, LAM_CONG)
}

object CALC_TYPES {
    const val KG = "kg"
    const val HO = "ho"
    const val SAO_HECTA = "sao_hecta"
    const val BAO = "bao"
    const val SAN_LUONG_KG = "san_luong_kg"
}

/** Kiểm tra có phải job hái (cà phê hoặc tiêu) không */
fun isHarvestJob(jobType: String?): Boolean =
    jobType == JOB_TYPES.HAI_CA_PHE || jobType == JOB_TYPES.HAI_TIEU

/** Kiểm tra có phải custom job (không phải builtin) không */
fun isCustomJob(jobType: String?): Boolean {
    if (jobType.isNullOrEmpty()) return false
    return jobType !in JOB_TYPES.ALL
}

/** Các calcType dùng UI kiểu "tính hố" (nhập số đếm + đơn giá) */
val HO_LIKE_CALC_TYPES: List<String> = listOf(
    CALC_TYPES.HO,
    CALC_TYPES.BAO,
    CALC_TYPES.SAN_LUONG_KG,
)

fun isHoLikeCalcType(ct: String?): Boolean =
    ct != null && ct in HO_LIKE_CALC_TYPES
