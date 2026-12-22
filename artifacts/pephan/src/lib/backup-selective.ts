import type { LocalWorker, LocalGardenOwner, LocalRecord } from "@/lib/local-db";
import { calcDayIncome } from "@/hooks/use-lam-cong";
import { saveTextFileNative } from "@/lib/native-utils";

const LS_WORKERS = "pephan_local_workers";
const LS_GARDENS = "pephan_local_garden_owners";
const LS_RECORDS = "pephan_local_records";
const LS_NEXT_ID = "pephan_local_next_id";
const CUSTOM_JOBS_KEY = "pephan_custom_hai_khoans";
const PIN_KEY = "pephan_delete_pin";

function isAdvanceKey(key: string): boolean {
  return key.startsWith("pephan_advances_") || key.startsWith("pephan_day_deduct_");
}

export type BackupWorkerSummary = {
  id: number;
  name: string;
  createdAt: string;
  recordCount: number;
  totalKg: number;
  advanceCount: number;
  advanceTotal: number;
  attendanceDays: number;
  gardenOwnerIds: number[];
  gardenOwnerNames: string[];
  jobTypes: string[];
  recentRecords: {
    date: string;
    gardenName: string;
    totalKg: number;
    jobType: string;
  }[];
  recentAdvances: {
    date: string;
    amount: number;
    note?: string;
    gardenName: string;
  }[];
};

export type ParsedBackup = {
  fileName: string;
  exportedAt?: string;
  raw: Record<string, unknown>;
  workers: LocalWorker[];
  gardenOwners: LocalGardenOwner[];
  records: LocalRecord[];
  customJobs: { key: string; label: string; calcType?: string }[];
  legacyChamCong: any[];
  workerSummaries: BackupWorkerSummary[];
  hasDeletePin: boolean;
  hasAdvances: boolean;
};

export type AppliedImportSummary = {
  importedWorkers: BackupWorkerSummary[];
  primaryWorkerId: number | null;
  primaryGardenOwnerId: number | null;
  totalRecords: number;
  totalAdvances: number;
  totalAttendanceDays: number;
  isFullRestore: boolean;
  importedPin: boolean;
};

function getCurrentUid(): string {
  try { return localStorage.getItem("pephan_current_uid") || "guest"; }
  catch { return "guest"; }
}

function safeParse<T>(value: unknown, fallback: T): T {
  if (value === undefined || value === null) return fallback;
  if (typeof value === "string") {
    try { return JSON.parse(value) as T; } catch { return fallback; }
  }
  return value as T;
}

function readAllRawPephanKeys(): Record<string, unknown> {
  const raw: Record<string, unknown> = {};
  for (let i = 0; i < localStorage.length; i++) {
    const key = localStorage.key(i);
    if (key && key.startsWith("pephan_")) {
      const val = localStorage.getItem(key);
      if (val !== null) {
        try { raw[key] = JSON.parse(val); }
        catch { raw[key] = val; }
      }
    }
  }
  return raw;
}

/**
 * Keys that represent core DB tables or user session state (not arbitrary per-worker keys).
 */
const DB_KEYS = new Set([LS_WORKERS, LS_GARDENS, LS_RECORDS, LS_NEXT_ID]);

const GLOBAL_CONFIG_PREFIXES = [
  "pephan_custom_hai_khoans",
  "pephan_combine_mode",
  "pephan_sec_job_names",
  "pephan_recent_prices_",
  "pephan_extra_prices_",
  "pephan_custom_salaries",
  "pephan_custom_rates",
  "pephan_custom_ot_hours",
  "pephan_slot_extra_hours",
  "pephan_slot_extra_ot",
  "pephan_hai_mode_",
];

function isGlobalConfigKey(key: string): boolean {
  return GLOBAL_CONFIG_PREFIXES.some(p => key === p || key.startsWith(p));
}

type KeyOwnerMatch = {
  workerId: number | null;
  gardenOwnerId: number | null;
  remap: (newWid: number, newGid: number | null, currentUid: string) => string;
};

/**
 * Recognizes every per-worker localStorage key pattern used across PEPHAN
 * and provides a safe remapper for selective imports across devices/UIDs.
 */
function parseWorkerScopedKey(key: string): KeyOwnerMatch | null {
  let m: RegExpMatchArray | null;

  // pephan_advances_{ownerId}_{workerId}
  if ((m = key.match(/^pephan_advances_(\d+)_(\d+)$/))) {
    const gid = Number(m[1]);
    const wid = Number(m[2]);
    return {
      workerId: wid,
      gardenOwnerId: gid,
      remap: (nw, ng) => `pephan_advances_${ng ?? gid}_${nw}`,
    };
  }

  // pephan_price_{uid}_{workerId}
  if ((m = key.match(/^pephan_price_([^_]+)_(\d+)$/))) {
    const wid = Number(m[2]);
    return {
      workerId: wid,
      gardenOwnerId: null,
      remap: (nw, _ng, uid) => `pephan_price_${uid}_${nw}`,
    };
  }

  // pephan_lc_attendance_{uid}_w{wid}_g{gid}
  if ((m = key.match(/^pephan_lc_attendance_([^_]+)_w(\d+)_g(\d+)$/))) {
    const wid = Number(m[2]);
    const gid = Number(m[3]);
    return {
      workerId: wid,
      gardenOwnerId: gid,
      remap: (nw, ng, uid) => `pephan_lc_attendance_${uid}_w${nw}_g${ng ?? gid}`,
    };
  }

  // pephan_hai_ngay_attendance_{jobType}_{uid}_w{wid}_g{gid}
  if ((m = key.match(/^pephan_hai_ngay_attendance_(.+)_([^_]+)_w(\d+)_g(\d+)$/))) {
    const jobType = m[1];
    const wid = Number(m[3]);
    const gid = Number(m[4]);
    return {
      workerId: wid,
      gardenOwnerId: gid,
      remap: (nw, ng, uid) => `pephan_hai_ngay_attendance_${jobType}_${uid}_w${nw}_g${ng ?? gid}`,
    };
  }

  // pephan_lc_periods_{uid}_w{wid}_g{gid}
  if ((m = key.match(/^pephan_lc_periods_([^_]+)_w(\d+)_g(\d+)$/))) {
    const wid = Number(m[2]);
    const gid = Number(m[3]);
    return {
      workerId: wid,
      gardenOwnerId: gid,
      remap: (nw, ng, uid) => `pephan_lc_periods_${uid}_w${nw}_g${ng ?? gid}`,
    };
  }

  // pephan_khoan_periods_{jobType}_{uid}_w{wid}_g{gid}
  if ((m = key.match(/^pephan_khoan_periods_(.+)_([^_]+)_w(\d+)_g(\d+)$/))) {
    const jobType = m[1];
    const wid = Number(m[3]);
    const gid = Number(m[4]);
    return {
      workerId: wid,
      gardenOwnerId: gid,
      remap: (nw, ng, uid) => `pephan_khoan_periods_${jobType}_${uid}_w${nw}_g${ng ?? gid}`,
    };
  }

  // pephan_lc_admin_salary_{uid}_w{wid}
  if ((m = key.match(/^pephan_lc_admin_salary_([^_]+)_w(\d+)$/))) {
    const wid = Number(m[2]);
    return {
      workerId: wid,
      gardenOwnerId: null,
      remap: (nw, _ng, uid) => `pephan_lc_admin_salary_${uid}_w${nw}`,
    };
  }

  // pephan_lc_overtime_rate_{uid}_w{wid}
  if ((m = key.match(/^pephan_lc_overtime_rate_([^_]+)_w(\d+)$/))) {
    const wid = Number(m[2]);
    return {
      workerId: wid,
      gardenOwnerId: null,
      remap: (nw, _ng, uid) => `pephan_lc_overtime_rate_${uid}_w${nw}`,
    };
  }

  // legacy: pephan_lc_attendance_{uid}_{wid}
  if ((m = key.match(/^pephan_lc_attendance_([^_]+)_(\d+)$/))) {
    const wid = Number(m[2]);
    return {
      workerId: wid,
      gardenOwnerId: null,
      remap: (nw, _ng, uid) => `pephan_lc_attendance_${uid}_${nw}`,
    };
  }

  // legacy: pephan_lc_salary_{uid}_{wid} / pephan_lc_ot_{uid}_{wid}
  if ((m = key.match(/^pephan_lc_(salary|ot)_([^_]+)_(\d+)$/))) {
    const kind = m[1];
    const wid = Number(m[3]);
    return {
      workerId: wid,
      gardenOwnerId: null,
      remap: (nw, _ng, uid) => `pephan_lc_${kind}_${uid}_${nw}`,
    };
  }

  // pephan_wslots_{uid}_w{wid}_{date}
  if ((m = key.match(/^pephan_wslots_([^_]+)_w(\d+)_(.+)$/))) {
    const wid = Number(m[2]);
    const date = m[3];
    return {
      workerId: wid,
      gardenOwnerId: null,
      remap: (nw, _ng, uid) => `pephan_wslots_${uid}_w${nw}_${date}`,
    };
  }

  // pephan_day_deduct_{jobType}_{ownerId}_{workerId}
  if ((m = key.match(/^pephan_day_deduct_(.+)_(\d+)_(\d+)$/)) && !key.startsWith("pephan_day_deduct_keys_") && !key.startsWith("pephan_day_deduct_amounts_")) {
    const jobType = m[1];
    const gid = Number(m[2]);
    const wid = Number(m[3]);
    return {
      workerId: wid,
      gardenOwnerId: gid,
      remap: (nw, ng) => `pephan_day_deduct_${jobType}_${ng ?? gid}_${nw}`,
    };
  }

  // pephan_khoan_extra_{jt}_{wid}_{gid}_{date} OR pephan_khoan_extra_{jt}_{ct}_{wid}_{gid}_{date}
  if ((m = key.match(/^pephan_khoan_extra_(.+)_(\d+)_(\d+)_(\d{4}-\d{2}-\d{2})$/))) {
    const prefix = m[1];
    const wid = Number(m[2]);
    const gid = Number(m[3]);
    const date = m[4];
    return {
      workerId: wid,
      gardenOwnerId: gid,
      remap: (nw, ng) => `pephan_khoan_extra_${prefix}_${nw}_${ng ?? gid}_${date}`,
    };
  }

  // pephan_ho_count_ / pephan_bao_count_ / pephan_slkg_count_{jt}_{workerKey}_{date}
  if ((m = key.match(/^(pephan_(?:ho|bao|slkg)_count)_(.+)_(\d+)_(\d{4}-\d{2}-\d{2})$/))) {
    const base = m[1];
    const jt = m[2];
    const wid = Number(m[3]);
    const date = m[4];
    return {
      workerId: wid,
      gardenOwnerId: null,
      remap: (nw) => `${base}_${jt}_${nw}_${date}`,
    };
  }

  // pephan_secondary_{uid}_{wid}_{gid}_{mainJobType}_{date}
  if ((m = key.match(/^pephan_secondary_([^_]+)_(\d+)_(\d+)_(.+)_(\d{4}-\d{2}-\d{2})$/))) {
    const wid = Number(m[2]);
    const gid = Number(m[3]);
    const jt = m[4];
    const date = m[5];
    return {
      workerId: wid,
      gardenOwnerId: gid,
      remap: (nw, ng, uid) => `pephan_secondary_${uid}_${nw}_${ng ?? gid}_${jt}_${date}`,
    };
  }

  return null;
}

function normalizeName(name: string): string {
  return name.trim().toLowerCase().replace(/\s+/g, " ");
}

function slugifyFilePart(name: string): string {
  return name
    .normalize("NFD")
    .replace(/[\u0300-\u036f]/g, "")
    .replace(/[^a-zA-Z0-9]+/g, "-")
    .replace(/^-+|-+$/g, "")
    .toLowerCase()
    .slice(0, 28) || "nguoi-lam";
}

function recordTotalKg(r: LocalRecord): number {
  if (typeof r.totalKg === "number" && Number.isFinite(r.totalKg) && r.totalKg > 0) return r.totalKg;
  if (!Array.isArray(r.columns)) return 0;
  return r.columns.reduce(
    (sum, col) => sum + (Array.isArray(col) ? col.reduce((s, v) => s + (Number(v) || 0), 0) : 0),
    0,
  );
}

function isInvalidHashName(name: unknown): boolean {
  return typeof name !== "string" || !name.trim() || name.trim().startsWith("#");
}

export function buildWorkerSummaries(
  workers: LocalWorker[],
  gardenOwners: LocalGardenOwner[],
  records: LocalRecord[],
  raw: Record<string, unknown>,
  legacyChamCong: any[] = [],
): BackupWorkerSummary[] {
  const gardenMap = new Map<number, string>();
  gardenOwners.forEach(g => {
    if (g && typeof g.id === "number" && !isInvalidHashName(g.name)) {
      gardenMap.set(g.id, g.name.trim());
    }
  });

  // Only list real workers from the workers table (ignore empty or #... names)
  const workerMap = new Map<number, LocalWorker>();
  for (const w of workers) {
    if (w && typeof w.id === "number" && !isInvalidHashName(w.name)) {
      workerMap.set(w.id, { ...w, name: w.name.trim() });
    }
  }

  const summaries: BackupWorkerSummary[] = [];

  for (const w of Array.from(workerMap.values())) {
    const wRecords = records
      .filter(r => r.workerId === w.id)
      .sort((a, b) => (b.date || "").localeCompare(a.date || ""));

    const gIds = new Set<number>();
    const jobSet = new Set<string>();
    let totalKg = 0;

    for (const r of wRecords) {
      totalKg += recordTotalKg(r);
      if (typeof r.gardenOwnerId === "number" && r.gardenOwnerId > 0) gIds.add(r.gardenOwnerId);
      jobSet.add(r.jobType || "hai_ca_phe");
    }

    let advanceCount = 0;
    let advanceTotal = 0;
    const advEntries: { date: string; amount: number; note?: string; gardenName: string }[] = [];
    let attendanceDays = 0;

    for (const [key, val] of Object.entries(raw)) {
      const match = parseWorkerScopedKey(key);
      if (!match || match.workerId !== w.id) continue;

      if (match.gardenOwnerId != null && match.gardenOwnerId > 0) {
        gIds.add(match.gardenOwnerId);
      }

      if (key.startsWith("pephan_advances_")) {
        const list = safeParse<any[]>(val, []);
        if (Array.isArray(list)) {
          for (const item of list) {
            if (!item || typeof item !== "object") continue;
            const amount = Number(item.amount) || 0;
            advanceCount++;
            advanceTotal += amount;
            advEntries.push({
              date: String(item.date || ""),
              amount,
              note: item.note ? String(item.note) : undefined,
              gardenName: match.gardenOwnerId != null ? (gardenMap.get(match.gardenOwnerId) ?? "") : "",
            });
          }
        }
      } else if (key.startsWith("pephan_lc_attendance_") || key.startsWith("pephan_hai_ngay_attendance_")) {
        const att = safeParse<Record<string, any>>(val, {});
        if (att && typeof att === "object" && !Array.isArray(att)) {
          const worked = Object.values(att).filter((rec: any) => rec && rec.status === "worked").length;
          attendanceDays += worked;
          if (worked > 0) jobSet.add(key.startsWith("pephan_lc_attendance_") ? "lam_cong" : "hai_ca_phe");
        }
      }
    }

    // Fallback check on legacy single-map cham_cong matched by name
    if (attendanceDays === 0 && Array.isArray(legacyChamCong) && legacyChamCong.length > 0) {
      const normW = normalizeName(w.name);
      const matchedDays = legacyChamCong.filter(
        row => row && row.trang_thai === "da_lam" && normalizeName(String(row.cong_nhan || "")) === normW,
      ).length;
      attendanceDays += matchedDays;
      if (matchedDays > 0) jobSet.add("lam_cong");
    }

    advEntries.sort((a, b) => (b.date || "").localeCompare(a.date || ""));

    summaries.push({
      id: w.id,
      name: w.name,
      createdAt: w.createdAt || new Date().toISOString(),
      recordCount: wRecords.length,
      totalKg: Math.round(totalKg * 10) / 10,
      advanceCount,
      advanceTotal,
      attendanceDays,
      gardenOwnerIds: Array.from(gIds),
      gardenOwnerNames: Array.from(gIds)
        .map(id => gardenMap.get(id))
        .filter((n): n is string => Boolean(n)),
      jobTypes: Array.from(jobSet),
      recentRecords: wRecords.slice(0, 6).map(r => ({
        date: r.date,
        gardenName: gardenMap.get(r.gardenOwnerId) ?? `#${r.gardenOwnerId}`,
        totalKg: Math.round(recordTotalKg(r) * 10) / 10,
        jobType: r.jobType || "hai_ca_phe",
      })),
      recentAdvances: advEntries.slice(0, 6),
    });
  }

  return summaries;
}

export function getCurrentWorkerSummaries(
  workers: LocalWorker[],
  gardenOwners: LocalGardenOwner[],
  records: LocalRecord[],
): BackupWorkerSummary[] {
  const raw = readAllRawPephanKeys();
  return buildWorkerSummaries(workers, gardenOwners, records, raw);
}

export function exportSelectedBackup(params: {
  allWorkers: LocalWorker[];
  allGardens: LocalGardenOwner[];
  allRecords: LocalRecord[];
  selectedWorkerIds: number[];
  selectAll: boolean;
  attendance: Record<string, any>;
  adminSalary: number;
  overtimeRate: number;
}): { fileName: string; exportedWorkers: number } {
  const {
    allWorkers,
    allGardens,
    allRecords,
    selectedWorkerIds,
    selectAll,
    attendance,
    adminSalary,
    overtimeRate,
  } = params;

  const uid = getCurrentUid();
  if (selectAll) {
    localStorage.setItem(`pephan_lc_attendance_${uid}`, JSON.stringify(attendance));
  }

  const allRaw = readAllRawPephanKeys();
  const cleanAllWorkers = allWorkers.filter(w => w && !isInvalidHashName(w.name));
  const cleanAllGardens = allGardens.filter(g => g && !isInvalidHashName(g.name));
  const validWorkerIds = new Set(cleanAllWorkers.map(w => w.id));
  const cleanAllRecords = allRecords.filter(r => r && validWorkerIds.has(r.workerId));

  const selectedSet = new Set(selectAll ? cleanAllWorkers.map(w => w.id) : selectedWorkerIds.filter(id => validWorkerIds.has(id)));
  const summaries = buildWorkerSummaries(cleanAllWorkers, cleanAllGardens, cleanAllRecords, allRaw);

  const exportedWorkers = selectAll
    ? cleanAllWorkers
    : cleanAllWorkers.filter(w => selectedSet.has(w.id));

  const exportedRecords = selectAll
    ? cleanAllRecords
    : cleanAllRecords.filter(r => selectedSet.has(r.workerId));

  const referencedGardenIds = new Set<number>();
  if (selectAll) {
    cleanAllGardens.forEach(g => referencedGardenIds.add(g.id));
  } else {
    for (const s of summaries) {
      if (selectedSet.has(s.id)) {
        s.gardenOwnerIds.forEach(gid => referencedGardenIds.add(gid));
      }
    }
    exportedRecords.forEach(r => referencedGardenIds.add(r.gardenOwnerId));
  }

  const exportedGardens = selectAll
    ? cleanAllGardens
    : cleanAllGardens.filter(g => referencedGardenIds.has(g.id));

  const selectedNamesNorm = new Set(exportedWorkers.map(w => normalizeName(w.name)));

  const haiRecords = exportedRecords.map((r: any) => {
    const worker = exportedWorkers.find((w: any) => w.id === r.workerId);
    const garden = exportedGardens.find((g: any) => g.id === r.gardenOwnerId);
    return {
      ngay: r.date,
      cong_nhan: worker?.name ?? `#${r.workerId}`,
      chu_vuon: garden?.name ?? `#${r.gardenOwnerId}`,
      loai_viec: r.jobType ?? "hai_ca_phe",
      so_kg: recordTotalKg(r),
    };
  }).sort((a: any, b: any) => a.ngay.localeCompare(b.ngay));

  const chamCong = Object.entries(attendance)
    .sort(([a], [b]) => a.localeCompare(b))
    .filter(([, rec]: [string, any]) => {
      if (selectAll) return true;
      return selectedNamesNorm.has(normalizeName(String(rec?.workerName || "")));
    })
    .map(([date, rec]: [string, any]) => {
      const income = calcDayIncome(adminSalary, overtimeRate, rec.overtimeHours ?? 0, rec.customHours);
      return {
        ngay: date,
        trang_thai: rec.status === "worked" ? "da_lam" : "vang",
        cong_nhan: rec.workerName ?? "",
        chu_vuon: rec.gardenOwnerName ?? "",
        so_nguoi: rec.workerCount ?? 1,
        gio_tang_ca: rec.overtimeHours ?? 0,
        gio_tuy_chinh: rec.customHours ?? null,
        thu_nhap_moi_ca: income,
        thu_nhap_thuc: Math.round(income * (rec.workerCount ?? 1)),
      };
    });

  // Build filtered raw localStorage snapshot
  const filteredRaw: Record<string, unknown> = {};
  if (selectAll) {
    Object.assign(filteredRaw, allRaw);
  } else {
    for (const [key, value] of Object.entries(allRaw)) {
      if (DB_KEYS.has(key)) continue;
      if (isGlobalConfigKey(key)) {
        filteredRaw[key] = value;
        continue;
      }
      const parsedKey = parseWorkerScopedKey(key);
      if (parsedKey?.workerId != null && selectedSet.has(parsedKey.workerId)) {
        filteredRaw[key] = value;
      }
    }
    const maxId = (arr: { id: number }[]) => arr.reduce((m, x) => Math.max(m, x.id || 0), 0);
    filteredRaw[LS_WORKERS] = exportedWorkers;
    filteredRaw[LS_GARDENS] = exportedGardens;
    filteredRaw[LS_RECORDS] = exportedRecords;
    filteredRaw[LS_NEXT_ID] = {
      workers: maxId(exportedWorkers),
      gardens: maxId(exportedGardens),
      records: maxId(exportedRecords),
    };
  }

  const tongThuNhapLamCong = chamCong.filter(d => d.trang_thai === "da_lam").reduce((sum, d) => sum + d.thu_nhap_thuc, 0);
  const tongNgayLam = chamCong.filter(d => d.trang_thai === "da_lam").length;
  const tongNgayVang = chamCong.filter(d => d.trang_thai === "vang").length;

  const payload = {
    appName: "PEPHAN",
    version: "2.1",
    exportScope: selectAll ? "all" : "selected",
    exportedAt: new Date().toISOString(),
    cong_nhan: exportedWorkers.map((w: any) => ({ id: w.id, ten: w.name })),
    chu_vuon: exportedGardens.map((g: any) => ({ id: g.id, ten: g.name })),
    ghi_chep_hai: haiRecords,
    cham_cong: chamCong,
    tong_ket_lam_cong: {
      luong_hanh_chinh: adminSalary,
      tien_tang_ca_moi_gio: overtimeRate,
      tong_ngay_lam: tongNgayLam,
      tong_ngay_vang: tongNgayVang,
      tong_thu_nhap: tongThuNhapLamCong,
    },
    data: {
      workers: exportedWorkers,
      gardenOwners: exportedGardens,
      records: exportedRecords,
      customJobs: safeParse(allRaw[CUSTOM_JOBS_KEY], []),
    },
    raw: filteredRaw,
  };

  const datePart = new Date().toISOString().slice(0, 10);
  const fileName = !selectAll && exportedWorkers.length === 1
    ? `pephan-${slugifyFilePart(exportedWorkers[0].name)}-${datePart}.json`
    : `pephan-backup-${datePart}.json`;

  void saveTextFileNative(fileName, JSON.stringify(payload, null, 2), "application/json");

  return { fileName, exportedWorkers: exportedWorkers.length };
}

export async function parseBackupFile(file: File): Promise<{ ok: true; data: ParsedBackup } | { ok: false; error: string }> {
  try {
    const text = await file.text();
    const parsed = JSON.parse(text);
    if (!parsed || typeof parsed !== "object") {
      return { ok: false, error: "File dữ liệu không hợp lệ." };
    }

    const raw: Record<string, unknown> =
      parsed.raw && typeof parsed.raw === "object" && !Array.isArray(parsed.raw)
        ? (parsed.raw as Record<string, unknown>)
        : {};

    const v1Data = parsed.data && typeof parsed.data === "object" && !Array.isArray(parsed.data)
      ? parsed.data
      : parsed;

    // Extract workers from raw -> data -> cong_nhan
    let workers: LocalWorker[] = [];
    const rawWorkers = safeParse<any[]>(raw[LS_WORKERS], []);
    if (Array.isArray(rawWorkers) && rawWorkers.length > 0) {
      workers = rawWorkers;
    } else if (Array.isArray(v1Data.workers) && v1Data.workers.length > 0) {
      workers = v1Data.workers;
    } else if (Array.isArray(parsed.cong_nhan) && parsed.cong_nhan.length > 0) {
      workers = parsed.cong_nhan.map((w: any, i: number) => ({
        id: Number(w.id) || i + 1,
        name: String(w.ten || w.name || `#${i + 1}`),
        createdAt: new Date().toISOString(),
      }));
    }

    // Extract garden owners
    let gardenOwners: LocalGardenOwner[] = [];
    const rawGardens = safeParse<any[]>(raw[LS_GARDENS], []);
    if (Array.isArray(rawGardens) && rawGardens.length > 0) {
      gardenOwners = rawGardens;
    } else if (Array.isArray(v1Data.gardenOwners) && v1Data.gardenOwners.length > 0) {
      gardenOwners = v1Data.gardenOwners;
    } else if (Array.isArray(parsed.chu_vuon) && parsed.chu_vuon.length > 0) {
      gardenOwners = parsed.chu_vuon.map((g: any, i: number) => ({
        id: Number(g.id) || i + 1,
        name: String(g.ten || g.name || `#${i + 1}`),
        createdAt: new Date().toISOString(),
      }));
    }

    // Filter out any workers / garden owners whose name starts with "#"
    workers = workers
      .filter(w => w && typeof w.id === "number" && !isInvalidHashName(w.name))
      .map(w => ({ ...w, name: w.name.trim() }));
    gardenOwners = gardenOwners
      .filter(g => g && typeof g.id === "number" && !isInvalidHashName(g.name))
      .map(g => ({ ...g, name: g.name.trim() }));

    const allowedWorkerIds = new Set(workers.map(w => w.id));
    const allowedGardenIds = new Set(gardenOwners.map(g => g.id));

    // Extract records and drop orphaned records belonging to skipped #... workers
    let records: LocalRecord[] = [];
    const rawRecords = safeParse<any[]>(raw[LS_RECORDS], []);
    if (Array.isArray(rawRecords) && rawRecords.length > 0) {
      records = rawRecords;
    } else if (Array.isArray(v1Data.records) && v1Data.records.length > 0) {
      records = v1Data.records;
    }
    if (allowedWorkerIds.size > 0) {
      records = records.filter(r => r && allowedWorkerIds.has(r.workerId));
    }

    // Keep raw snapshot sanitized so full restore never writes #... entries back
    raw[LS_WORKERS] = workers;
    raw[LS_GARDENS] = gardenOwners;
    raw[LS_RECORDS] = records;
    for (const key of Object.keys(raw)) {
      const m = parseWorkerScopedKey(key);
      if (m?.workerId != null && !allowedWorkerIds.has(m.workerId)) {
        delete raw[key];
      } else if (m?.gardenOwnerId != null && allowedGardenIds.size > 0 && !allowedGardenIds.has(m.gardenOwnerId)) {
        delete raw[key];
      }
    }

    // Extract custom jobs
    const customJobs: { key: string; label: string; calcType?: string }[] = (() => {
      const fromRaw = safeParse<any[]>(raw[CUSTOM_JOBS_KEY], []);
      if (Array.isArray(fromRaw) && fromRaw.length > 0) return fromRaw;
      if (Array.isArray(v1Data.customJobs)) return v1Data.customJobs;
      return [];
    })();

    const legacyChamCong = (Array.isArray(parsed.cham_cong) ? parsed.cham_cong : [])
      .filter((row: any) => row && !String(row.cong_nhan || "").trim().startsWith("#"));

    // Rebuild synthetic raw legacy attendance if needed
    const hasPerWorkerLcAtt = Object.keys(raw).some(k => /^pephan_lc_attendance_[^_]+_w\d+_g\d+$/.test(k));
    if (!hasPerWorkerLcAtt && Array.isArray(legacyChamCong) && legacyChamCong.length > 0) {
      const uid = getCurrentUid();
      const attKey = `pephan_lc_attendance_${uid}`;
      if (!raw[attKey]) {
        const rebuilt: Record<string, unknown> = {};
        for (const row of legacyChamCong) {
          if (!row?.ngay) continue;
          rebuilt[row.ngay] = {
            status: row.trang_thai === "da_lam" ? "worked" : "absent",
            overtimeHours: row.gio_tang_ca ?? 0,
            workerCount: row.so_nguoi ?? 1,
            customHours: row.gio_tuy_chinh ?? undefined,
            workerName: row.cong_nhan ?? "",
            gardenOwnerName: row.chu_vuon ?? "",
          };
        }
        raw[attKey] = rebuilt;
      }
    }

    // Validate this looks like a PEPHAN backup
    const hasPephanIdentity =
      parsed.appName === "PEPHAN" ||
      Object.keys(raw).some(k => k.startsWith("pephan_")) ||
      workers.length > 0 ||
      records.length > 0;
    if (!hasPephanIdentity) {
      return { ok: false, error: "File không phải bản sao lưu hợp lệ của PEPHAN." };
    }

    const workerSummaries = buildWorkerSummaries(workers, gardenOwners, records, raw, legacyChamCong);
    const rawPin = raw[PIN_KEY];
    const hasDeletePin = typeof rawPin === "string" ? rawPin.trim().length > 0 : Boolean(rawPin && String(rawPin).trim().length > 0);
    const hasAdvances =
      workerSummaries.some(w => w.advanceCount > 0) ||
      Object.entries(raw).some(([k, v]) => {
        if (!k.startsWith("pephan_advances_")) return false;
        const list = safeParse<any[]>(v, []);
        return Array.isArray(list) && list.length > 0;
      });

    return {
      ok: true,
      data: {
        fileName: file.name,
        exportedAt: typeof parsed.exportedAt === "string" ? parsed.exportedAt : undefined,
        raw,
        workers,
        gardenOwners,
        records,
        customJobs,
        legacyChamCong,
        workerSummaries,
        hasDeletePin,
        hasAdvances,
      },
    };
  } catch {
    return { ok: false, error: "Không thể đọc file — file JSON có thể bị hỏng." };
  }
}

export function applySelectiveImport(params: {
  parsed: ParsedBackup;
  selectedWorkerIds: number[];
  selectAll: boolean;
  includePin?: boolean;
  includeAdvances?: boolean;
}): AppliedImportSummary {
  const { parsed, selectedWorkerIds, selectAll, includePin = false, includeAdvances = false } = params;
  const uid = getCurrentUid();
  const currentLang = localStorage.getItem("pephan_language");
  const currentLangSel = localStorage.getItem("pephan_lang_selected");

  const existingLocalWorkers = safeParse<LocalWorker[]>(localStorage.getItem(LS_WORKERS), []);
  const isFullRestore = selectAll && (parsed.workerSummaries.length === 0 || existingLocalWorkers.length === 0);
  let importedPin = false;

  if (isFullRestore) {
    // Restore full backup safely while keeping active uid & language
    // Never auto-import delete PIN or advances unless explicitly opted in.
    const currentUidVal = localStorage.getItem("pephan_current_uid");
    for (const [key, value] of Object.entries(parsed.raw)) {
      if (!key.startsWith("pephan_")) continue;
      if (key === "pephan_language" || key === "pephan_lang_selected" || key === "pephan_current_uid") continue;
      if (key === PIN_KEY) {
        if (!includePin) continue;
        const pinStr = typeof value === "string" ? value.trim() : String(value ?? "").trim();
        if (!pinStr) continue;
        localStorage.setItem(PIN_KEY, pinStr);
        importedPin = true;
        continue;
      }
      if (isAdvanceKey(key) && !includeAdvances) continue;
      localStorage.setItem(key, typeof value === "string" ? value : JSON.stringify(value));
    }

    // Ensure DB tables exist even for v1 backups without raw
    if (!parsed.raw[LS_WORKERS]) localStorage.setItem(LS_WORKERS, JSON.stringify(parsed.workers));
    if (!parsed.raw[LS_GARDENS]) localStorage.setItem(LS_GARDENS, JSON.stringify(parsed.gardenOwners));
    if (!parsed.raw[LS_RECORDS]) localStorage.setItem(LS_RECORDS, JSON.stringify(parsed.records));
    if (parsed.customJobs.length > 0 && !parsed.raw[CUSTOM_JOBS_KEY]) {
      localStorage.setItem(CUSTOM_JOBS_KEY, JSON.stringify(parsed.customJobs));
    }

    const finalWorkers = safeParse<LocalWorker[]>(localStorage.getItem(LS_WORKERS), parsed.workers)
      .filter(w => w && !isInvalidHashName(w.name));
    const finalGardens = safeParse<LocalGardenOwner[]>(localStorage.getItem(LS_GARDENS), parsed.gardenOwners)
      .filter(g => g && !isInvalidHashName(g.name));
    const finalWorkerIds = new Set(finalWorkers.map(w => w.id));
    const finalRecords = safeParse<LocalRecord[]>(localStorage.getItem(LS_RECORDS), parsed.records)
      .filter(r => r && finalWorkerIds.has(r.workerId));
    localStorage.setItem(LS_WORKERS, JSON.stringify(finalWorkers));
    localStorage.setItem(LS_GARDENS, JSON.stringify(finalGardens));
    localStorage.setItem(LS_RECORDS, JSON.stringify(finalRecords));

    const maxId = (arr: { id: number }[]) => arr.reduce((m, x) => Math.max(m, Number(x?.id) || 0), 0);
    localStorage.setItem(LS_NEXT_ID, JSON.stringify({
      workers: maxId(finalWorkers),
      gardens: maxId(finalGardens),
      records: maxId(finalRecords),
    }));

    if (currentUidVal) localStorage.setItem("pephan_current_uid", currentUidVal);
    if (currentLang) localStorage.setItem("pephan_language", currentLang);
    if (currentLangSel) localStorage.setItem("pephan_lang_selected", currentLangSel);

    const refreshedRaw = readAllRawPephanKeys();
    const summaries = buildWorkerSummaries(finalWorkers, finalGardens, finalRecords, refreshedRaw, parsed.legacyChamCong);
    const totalRecords = summaries.reduce((s, w) => s + w.recordCount, 0);
    const totalAdvances = summaries.reduce((s, w) => s + w.advanceCount, 0);
    const totalAttendanceDays = summaries.reduce((s, w) => s + w.attendanceDays, 0);

    const primaryWorkerId = summaries[0]?.id ?? null;
    const primaryGardenOwnerId = summaries[0]?.gardenOwnerIds[0] ?? finalGardens[0]?.id ?? null;
    if (primaryWorkerId != null) localStorage.setItem(`pephan_workerId_${uid}`, String(primaryWorkerId));
    if (primaryGardenOwnerId != null) localStorage.setItem(`pephan_gardenOwnerId_${uid}`, String(primaryGardenOwnerId));

    return {
      importedWorkers: summaries,
      primaryWorkerId,
      primaryGardenOwnerId,
      totalRecords,
      totalAdvances,
      totalAttendanceDays,
      isFullRestore: true,
      importedPin,
    };
  }

  // Selective merge import (also used when importing all workers into a non-empty DB so unrelated workers are preserved)
  const selectedSet = new Set(selectAll ? parsed.workerSummaries.map(w => w.id) : selectedWorkerIds);
  const existingWorkers = safeParse<LocalWorker[]>(localStorage.getItem(LS_WORKERS), [])
    .filter(w => w && !isInvalidHashName(w.name));
  const existingGardens = safeParse<LocalGardenOwner[]>(localStorage.getItem(LS_GARDENS), [])
    .filter(g => g && !isInvalidHashName(g.name));
  const existingWorkerIds = new Set(existingWorkers.map(w => w.id));
  const existingRecords = safeParse<LocalRecord[]>(localStorage.getItem(LS_RECORDS), [])
    .filter(r => r && existingWorkerIds.has(r.workerId));
  const nextIdObj = safeParse<Record<string, number>>(localStorage.getItem(LS_NEXT_ID), {});

  let maxWorkerId = Math.max(
    Number(nextIdObj.workers) || 0,
    ...existingWorkers.map(w => Number(w.id) || 0),
    0,
  );
  let maxGardenId = Math.max(
    Number(nextIdObj.gardens) || 0,
    ...existingGardens.map(g => Number(g.id) || 0),
    0,
  );
  let maxRecordId = Math.max(
    Number(nextIdObj.records) || 0,
    ...existingRecords.map(r => Number(r.id) || 0),
    0,
  );

  const workerIdMap = new Map<number, number>();
  const mergedWorkers = [...existingWorkers];

  for (const summary of parsed.workerSummaries) {
    if (!selectedSet.has(summary.id)) continue;
    const srcWorker = parsed.workers.find(w => w.id === summary.id) ?? {
      id: summary.id,
      name: summary.name,
      createdAt: summary.createdAt || new Date().toISOString(),
    };
    const normSrcName = normalizeName(srcWorker.name);

    // Match existing worker by normalized name first to avoid duplicates
    const existingByName = mergedWorkers.find(w => normalizeName(w.name) === normSrcName);
    if (existingByName) {
      workerIdMap.set(srcWorker.id, existingByName.id);
      continue;
    }

    // Reuse original id if free, otherwise allocate fresh id
    const idTaken = mergedWorkers.some(w => w.id === srcWorker.id);
    const assignedId = idTaken ? ++maxWorkerId : srcWorker.id;
    maxWorkerId = Math.max(maxWorkerId, assignedId);

    mergedWorkers.push({
      id: assignedId,
      name: srcWorker.name,
      createdAt: srcWorker.createdAt || new Date().toISOString(),
    });
    workerIdMap.set(srcWorker.id, assignedId);
  }

  // Merge garden owners referenced by selected workers
  const neededGardenIds = new Set<number>();
  for (const summary of parsed.workerSummaries) {
    if (selectedSet.has(summary.id)) {
      summary.gardenOwnerIds.forEach(gid => neededGardenIds.add(gid));
    }
  }
  for (const r of parsed.records) {
    if (selectedSet.has(r.workerId) && typeof r.gardenOwnerId === "number") {
      neededGardenIds.add(r.gardenOwnerId);
    }
  }

  const gardenIdMap = new Map<number, number>();
  const mergedGardens = [...existingGardens];

  for (const gid of Array.from(neededGardenIds)) {
    const srcGarden = parsed.gardenOwners.find(g => g.id === gid);
    if (!srcGarden) continue;
    const normGName = normalizeName(srcGarden.name);
    const existingByName = mergedGardens.find(g => normalizeName(g.name) === normGName);
    if (existingByName) {
      gardenIdMap.set(srcGarden.id, existingByName.id);
      continue;
    }
    const idTaken = mergedGardens.some(g => g.id === srcGarden.id);
    const assignedId = idTaken ? ++maxGardenId : srcGarden.id;
    maxGardenId = Math.max(maxGardenId, assignedId);

    mergedGardens.push({
      id: assignedId,
      name: srcGarden.name,
      createdAt: srcGarden.createdAt || new Date().toISOString(),
    });
    gardenIdMap.set(srcGarden.id, assignedId);
  }

  // Upsert all records belonging to selected workers
  const mergedRecords = [...existingRecords];
  for (const r of parsed.records) {
    if (!selectedSet.has(r.workerId)) continue;
    const newWid = workerIdMap.get(r.workerId);
    if (newWid == null) continue;
    const newGid = gardenIdMap.get(r.gardenOwnerId) ?? r.gardenOwnerId;
    const jt = r.jobType || "hai_ca_phe";
    const ct = r.calcType ?? null;

    const dupIdx = mergedRecords.findIndex(
      er =>
        er.workerId === newWid &&
        er.gardenOwnerId === newGid &&
        er.date === r.date &&
        (er.jobType || "hai_ca_phe") === jt &&
        (er.calcType ?? null) === ct,
    );

    if (dupIdx >= 0) {
      mergedRecords[dupIdx] = {
        ...r,
        id: mergedRecords[dupIdx].id,
        workerId: newWid,
        gardenOwnerId: newGid,
        jobType: jt,
        calcType: ct,
        updatedAt: new Date().toISOString(),
      };
    } else {
      const assignedRecId = ++maxRecordId;
      mergedRecords.push({
        ...r,
        id: assignedRecId,
        workerId: newWid,
        gardenOwnerId: newGid,
        jobType: jt,
        calcType: ct,
      });
    }
  }

  // Save merged DB tables
  localStorage.setItem(LS_WORKERS, JSON.stringify(mergedWorkers));
  localStorage.setItem(LS_GARDENS, JSON.stringify(mergedGardens));
  localStorage.setItem(LS_RECORDS, JSON.stringify(mergedRecords));
  localStorage.setItem(LS_NEXT_ID, JSON.stringify({
    ...nextIdObj,
    workers: maxWorkerId,
    gardens: maxGardenId,
    records: maxRecordId,
  }));

  // Merge custom jobs referenced by imported data
  if (parsed.customJobs.length > 0) {
    const existingJobs = safeParse<{ key: string; label: string; calcType?: string }[]>(localStorage.getItem(CUSTOM_JOBS_KEY), []);
    const seenKeys = new Set(existingJobs.map(j => j.key));
    const combinedJobs = [...existingJobs];
    for (const job of parsed.customJobs) {
      if (job?.key && !seenKeys.has(job.key)) {
        combinedJobs.push(job);
        seenKeys.add(job.key);
      }
    }
    localStorage.setItem(CUSTOM_JOBS_KEY, JSON.stringify(combinedJobs));
  }

  // Remap & copy all per-worker keys (prices, attendance, periods, salaries, khoan extras, secondary jobs)
  // Advances & day deductions are skipped unless explicitly opted in.
  for (const [key, value] of Object.entries(parsed.raw)) {
    if (DB_KEYS.has(key)) continue;
    if (isAdvanceKey(key) && !includeAdvances) continue;
    const match = parseWorkerScopedKey(key);
    if (!match || match.workerId == null || !selectedSet.has(match.workerId)) continue;
    const newWid = workerIdMap.get(match.workerId);
    if (newWid == null) continue;
    const newGid = match.gardenOwnerId != null ? (gardenIdMap.get(match.gardenOwnerId) ?? match.gardenOwnerId) : null;
    const targetKey = match.remap(newWid, newGid, uid);
    localStorage.setItem(targetKey, typeof value === "string" ? value : JSON.stringify(value));
  }

  // Only import delete PIN if explicitly opted in
  if (includePin && parsed.raw[PIN_KEY] !== undefined) {
    const rawPin = parsed.raw[PIN_KEY];
    const pinStr = typeof rawPin === "string" ? rawPin.trim() : String(rawPin ?? "").trim();
    if (pinStr) {
      localStorage.setItem(PIN_KEY, pinStr);
      importedPin = true;
    }
  }

  // Also preserve legacy single-map attendance entries for selected worker names
  if (Array.isArray(parsed.legacyChamCong) && parsed.legacyChamCong.length > 0) {
    const selectedNamesNorm = new Set(
      parsed.workerSummaries.filter(w => selectedSet.has(w.id)).map(w => normalizeName(w.name)),
    );
    const attKey = `pephan_lc_attendance_${uid}`;
    const existingAtt = safeParse<Record<string, any>>(localStorage.getItem(attKey), {});
    let updatedAtt = false;
    for (const row of parsed.legacyChamCong) {
      if (!row?.ngay) continue;
      if (selectedNamesNorm.has(normalizeName(String(row.cong_nhan || "")))) {
        existingAtt[row.ngay] = {
          status: row.trang_thai === "da_lam" ? "worked" : "absent",
          overtimeHours: row.gio_tang_ca ?? 0,
          workerCount: row.so_nguoi ?? 1,
          customHours: row.gio_tuy_chinh ?? undefined,
          workerName: row.cong_nhan ?? "",
          gardenOwnerName: row.chu_vuon ?? "",
        };
        updatedAtt = true;
      }
    }
    if (updatedAtt) {
      localStorage.setItem(attKey, JSON.stringify(existingAtt));
    }
  }

  // Compute fresh summaries for the imported workers so the user sees their full data immediately
  const refreshedRaw = readAllRawPephanKeys();
  const importedNewIds = Array.from(workerIdMap.values());
  const allFreshSummaries = buildWorkerSummaries(mergedWorkers, mergedGardens, mergedRecords, refreshedRaw, parsed.legacyChamCong);
  const importedWorkers = allFreshSummaries.filter(s => importedNewIds.includes(s.id));

  const primaryWorkerId = importedWorkers[0]?.id ?? null;
  const primaryGardenOwnerId = importedWorkers[0]?.gardenOwnerIds[0] ?? null;

  if (primaryWorkerId != null) localStorage.setItem(`pephan_workerId_${uid}`, String(primaryWorkerId));
  if (primaryGardenOwnerId != null) localStorage.setItem(`pephan_gardenOwnerId_${uid}`, String(primaryGardenOwnerId));

  return {
    importedWorkers,
    primaryWorkerId,
    primaryGardenOwnerId,
    totalRecords: importedWorkers.reduce((s, w) => s + w.recordCount, 0),
    totalAdvances: importedWorkers.reduce((s, w) => s + w.advanceCount, 0),
    totalAttendanceDays: importedWorkers.reduce((s, w) => s + w.attendanceDays, 0),
    isFullRestore: false,
    importedPin,
  };
}
