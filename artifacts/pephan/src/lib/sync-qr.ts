import LZString from "lz-string";
import {
  createGardenOwner,
  createWorker,
  getAllRecords,
  getGardenOwners,
  getWorkers,
  upsertRecord,
  type LocalGardenOwner,
  type LocalRecord,
  type LocalWorker,
} from "@/lib/local-db";
import {
  cleanColumns,
  findBestLocalOwnerMatch,
  findBestLocalWorkerMatch,
  roundKg,
  trimTrailingEmptyColumns,
} from "@/lib/reconcile-qr";

export const SYNC_QR_PREFIX = "PEPHAN-SYNC1:";
export const SYNC_QR_MAX_RECOMMENDED_BYTES = 1800;
export const SYNC_QR_MAX_HARD_BYTES = 2600;

export interface SyncQrDay {
  /** YYYY-MM-DD */
  d: string;
  /** Harvest columns (array of arrays of kg values) */
  c: number[][];
  /** Optional bags per column */
  b?: number[];
  /** Optional bags per cell */
  cb?: number[][];
  /** Optional saved unit price per kg */
  p?: number;
  /** Total kg */
  t: number;
}

export interface SyncQrPayload {
  v: 1;
  /** Canonical job type (hái khoán only) */
  j: string;
  /** Optional calc type for custom jobs (only kg or null) */
  ct: string | null;
  /** Garden owner display name */
  g: string;
  /** Worker display name */
  n: string;
  /** Included day records sorted ascending */
  r: SyncQrDay[];
  /** Generation timestamp */
  ts: number;
}

// Compact wire representation for fast mobile camera scanning
type WireSyncDay = [
  string, // compact YYYYMMDD
  number[][], // columns
  number[] | 0, // colBags or 0
  number[][] | 0, // colCellBags or 0
  number | 0, // pricePerKg or 0
];

interface WireSyncPayload {
  v: 1;
  j: string;
  ct?: string | null;
  g: string;
  n: string;
  r: WireSyncDay[];
  ts?: number;
}

export type DecodeSyncResult =
  | { ok: true; payload: SyncQrPayload }
  | { ok: false; reason: "empty" | "invalid" | "is_reconcile_qr" | "not_khoan" };

function compactDate(isoDate: string): string {
  return isoDate.replace(/-/g, "").slice(0, 8);
}

function expandDate(raw: string): string {
  if (/^\d{8}$/.test(raw)) {
    return `${raw.slice(0, 4)}-${raw.slice(4, 6)}-${raw.slice(6, 8)}`;
  }
  return raw;
}

function getCustomCalcType(jobType: string): string | null {
  try {
    const raw = localStorage.getItem("pephan_custom_hai_khoans");
    if (!raw) return null;
    const list = JSON.parse(raw) as Array<{ key?: string; calcType?: string }>;
    if (!Array.isArray(list)) return null;
    return list.find((item) => item?.key === jobType)?.calcType ?? null;
  } catch {
    return null;
  }
}

/**
 * Only hái khoán records (coffee, pepper, or custom kg-based hái khoán) are eligible.
 * Explicitly excludes lam_cong and non-kg custom job types.
 */
export function isHaiKhoanJob(jobType?: string | null, calcType?: string | null): boolean {
  const jt = jobType || "hai_ca_phe";
  if (jt === "lam_cong") return false;
  if (jt === "hai_ca_phe" || jt === "hai_tieu") return true;
  const effectiveCt = calcType ?? getCustomCalcType(jt);
  return !effectiveCt || effectiveCt === "kg";
}

export function isHaiKhoanRecord(r: LocalRecord): boolean {
  return isHaiKhoanJob(r.jobType, r.calcType ?? null);
}

export function computeColumnsTotalKg(columns: number[][]): number {
  let sum = 0;
  for (const col of columns) {
    if (!Array.isArray(col)) continue;
    for (const v of col) {
      const n = Number(v);
      if (Number.isFinite(n)) sum += n;
    }
  }
  return roundKg(sum);
}

export function getKhoanRecordsForPair(params: {
  records: LocalRecord[];
  workerId: number | null;
  ownerId: number | null;
  jobType?: string | null;
  calcType?: string | null;
}): LocalRecord[] {
  const { records, workerId, ownerId, jobType, calcType } = params;
  if (workerId === null || ownerId === null) return [];
  const targetJob = jobType && isHaiKhoanJob(jobType, calcType) ? jobType : null;
  const isCustomTarget =
    targetJob !== null && targetJob !== "hai_ca_phe" && targetJob !== "hai_tieu";

  return records
    .filter((r) => {
      if (!isHaiKhoanRecord(r)) return false;
      if (r.workerId !== workerId || r.gardenOwnerId !== ownerId) return false;
      if (targetJob) {
        const rJob = r.jobType || "hai_ca_phe";
        if (rJob !== targetJob) return false;
        if (isCustomTarget && (r.calcType ?? null) !== (calcType ?? null)) return false;
      }
      return true;
    })
    .sort((a, b) => a.date.localeCompare(b.date));
}

export function buildSyncQrPayload(params: {
  records: LocalRecord[];
  worker: LocalWorker;
  owner: LocalGardenOwner;
  jobType: string;
  calcType?: string | null;
  selectedDate: string | null;
  allDates: boolean;
}): SyncQrPayload {
  const { records, worker, owner, jobType, calcType = null, selectedDate, allDates } = params;
  const safeJob = isHaiKhoanJob(jobType, calcType) ? jobType : "hai_ca_phe";
  const isCustom = safeJob !== "hai_ca_phe" && safeJob !== "hai_tieu";

  const filtered = records
    .filter((r) => {
      if (!isHaiKhoanRecord(r)) return false;
      const rJob = r.jobType || "hai_ca_phe";
      if (rJob !== safeJob) return false;
      if (isCustom && (r.calcType ?? null) !== (calcType ?? null)) return false;
      if (r.workerId !== worker.id || r.gardenOwnerId !== owner.id) return false;
      if (!allDates && selectedDate) return r.date === selectedDate;
      return true;
    })
    .sort((a, b) => a.date.localeCompare(b.date));

  const byDate = new Map<string, SyncQrDay>();
  for (const r of filtered) {
    const cleaned = trimTrailingEmptyColumns(cleanColumns(r.columns));
    const totalKg = computeColumnsTotalKg(cleaned);
    if (cleaned.length === 0 && totalKg <= 0) continue;

    const existing = byDate.get(r.date);
    if (!existing) {
      const day: SyncQrDay = { d: r.date, c: cleaned, t: totalKg };
      if (Array.isArray(r.colBags) && r.colBags.some((v) => Number(v) > 0)) {
        day.b = r.colBags.slice(0, cleaned.length).map((v) => roundKg(Number(v) || 0));
      }
      if (
        Array.isArray(r.colCellBags) &&
        r.colCellBags.some((col) => Array.isArray(col) && col.some((v) => Number(v) !== 1 && Number(v) > 0))
      ) {
        day.cb = r.colCellBags.slice(0, cleaned.length).map((col) =>
          Array.isArray(col) ? col.map((v) => roundKg(Number(v) || 1)) : []
        );
      }
      if (typeof r.pricePerKg === "number" && Number.isFinite(r.pricePerKg) && r.pricePerKg > 0) {
        day.p = roundKg(r.pricePerKg);
      }
      byDate.set(r.date, day);
    } else {
      existing.c.push(...cleaned);
      existing.t = roundKg(existing.t + totalKg);
      if (dayHasPositivePrice(r.pricePerKg) && !existing.p) {
        existing.p = roundKg(r.pricePerKg);
      }
      existing.b = undefined;
      existing.cb = undefined;
    }
  }

  return {
    v: 1,
    j: safeJob,
    ct: isCustom ? calcType ?? null : null,
    g: owner.name.trim(),
    n: worker.name.trim(),
    r: Array.from(byDate.values()).sort((a, b) => a.d.localeCompare(b.d)),
    ts: Date.now(),
  };
}

function dayHasPositivePrice(price?: number | null): price is number {
  return typeof price === "number" && Number.isFinite(price) && price > 0;
}

export function encodeSyncPayload(payload: SyncQrPayload): string {
  const wire: WireSyncPayload = {
    v: 1,
    j: payload.j,
    g: payload.g,
    n: payload.n,
    r: payload.r.map((day) => [
      compactDate(day.d),
      day.c,
      day.b && day.b.length > 0 ? day.b : 0,
      day.cb && day.cb.length > 0 ? day.cb : 0,
      day.p && day.p > 0 ? day.p : 0,
    ]),
    ts: payload.ts,
  };
  if (payload.ct) wire.ct = payload.ct;
  const compressed = LZString.compressToEncodedURIComponent(JSON.stringify(wire));
  return `${SYNC_QR_PREFIX}${compressed}`;
}

export function decodeSyncPayload(rawInput: string): DecodeSyncResult {
  const raw = rawInput.trim();
  if (!raw) return { ok: false, reason: "empty" };
  if (raw.startsWith("PEPHAN1:")) {
    return { ok: false, reason: "is_reconcile_qr" };
  }

  let jsonStr: string | null = null;
  if (raw.startsWith(SYNC_QR_PREFIX)) {
    const body = raw.slice(SYNC_QR_PREFIX.length).trim();
    jsonStr = LZString.decompressFromEncodedURIComponent(body);
  } else {
    return { ok: false, reason: "invalid" };
  }

  if (!jsonStr) return { ok: false, reason: "invalid" };

  try {
    const parsed = JSON.parse(jsonStr) as Partial<WireSyncPayload>;
    if (
      parsed.v !== 1 ||
      typeof parsed.j !== "string" ||
      typeof parsed.g !== "string" ||
      typeof parsed.n !== "string" ||
      !Array.isArray(parsed.r)
    ) {
      return { ok: false, reason: "invalid" };
    }

    const ct = typeof parsed.ct === "string" ? parsed.ct : null;
    if (!isHaiKhoanJob(parsed.j, ct)) {
      return { ok: false, reason: "not_khoan" };
    }

    const workerName = parsed.n.trim();
    const ownerName = parsed.g.trim();
    if (!workerName || !ownerName) return { ok: false, reason: "invalid" };

    const days: SyncQrDay[] = [];
    for (const wd of parsed.r.slice(0, 400)) {
      if (!Array.isArray(wd) || typeof wd[0] !== "string" || !Array.isArray(wd[1])) {
        continue;
      }
      const d = expandDate(wd[0]);
      if (!/^\d{4}-\d{2}-\d{2}$/.test(d)) continue;

      const cols = trimTrailingEmptyColumns(
        cleanColumns((wd[1] as number[][]).slice(0, 40))
      );
      const t = computeColumnsTotalKg(cols);
      if (cols.length === 0 && t <= 0) continue;

      const day: SyncQrDay = { d, c: cols, t };
      if (Array.isArray(wd[2])) {
        day.b = (wd[2] as number[])
          .slice(0, cols.length)
          .map((x) => {
            const n = roundKg(Number(x));
            return Number.isFinite(n) && n >= 0 ? n : 0;
          });
      }
      if (Array.isArray(wd[3])) {
        day.cb = (wd[3] as number[][])
          .slice(0, cols.length)
          .map((col) =>
            Array.isArray(col)
              ? col.slice(0, 20).map((x) => {
                  const n = roundKg(Number(x));
                  return Number.isFinite(n) && n >= 0 ? n : 1;
                })
              : []
          );
      }
      if (typeof wd[4] === "number" && Number.isFinite(wd[4]) && wd[4] > 0) {
        day.p = roundKg(wd[4]);
      }
      days.push(day);
    }

    if (days.length === 0) return { ok: false, reason: "invalid" };
    days.sort((a, b) => a.d.localeCompare(b.d));

    return {
      ok: true,
      payload: {
        v: 1,
        j: parsed.j,
        ct,
        g: ownerName,
        n: workerName,
        r: days,
        ts: typeof parsed.ts === "number" ? parsed.ts : Date.now(),
      },
    };
  } catch {
    return { ok: false, reason: "invalid" };
  }
}

function columnsEqual(a: number[][], b: number[][]): boolean {
  const ca = trimTrailingEmptyColumns(cleanColumns(a));
  const cb = trimTrailingEmptyColumns(cleanColumns(b));
  if (ca.length !== cb.length) return false;
  for (let i = 0; i < ca.length; i++) {
    if (ca[i].length !== cb[i].length) return false;
    for (let j = 0; j < ca[i].length; j++) {
      if (roundKg(ca[i][j]) !== roundKg(cb[i][j])) return false;
    }
  }
  return true;
}

export interface SyncImportSummary {
  workerId: number;
  ownerId: number;
  workerName: string;
  ownerName: string;
  createdWorker: boolean;
  createdOwner: boolean;
  jobType: string;
  calcType: string | null;
  addedDays: number;
  updatedDays: number;
  unchangedDays: number;
  conflictDays: SyncQrDay[];
  addedKg: number;
  totalDaysInPayload: number;
}

export function importSyncPayloadIntoLocalDb(
  payload: SyncQrPayload,
  options: { overwriteConflicts?: boolean } = {}
): SyncImportSummary {
  const { overwriteConflicts = false } = options;

  let localWorkers = getWorkers();
  let matchedWorker = findBestLocalWorkerMatch(payload.n, localWorkers);
  let createdWorker = false;
  if (!matchedWorker) {
    matchedWorker = createWorker(payload.n);
    createdWorker = true;
    localWorkers = getWorkers();
  }

  let localOwners = getGardenOwners();
  let matchedOwner = findBestLocalOwnerMatch(payload.g, localOwners);
  let createdOwner = false;
  if (!matchedOwner) {
    matchedOwner = createGardenOwner(payload.g);
    createdOwner = true;
    localOwners = getGardenOwners();
  }

  const allRecords = getAllRecords();
  const targetJob = payload.j || "hai_ca_phe";
  const targetCt = payload.ct ?? null;

  let addedDays = 0;
  let updatedDays = 0;
  let unchangedDays = 0;
  let addedKg = 0;
  const conflictDays: SyncQrDay[] = [];

  for (const day of payload.r) {
    const existing = allRecords.find(
      (r) =>
        r.workerId === matchedWorker!.id &&
        r.gardenOwnerId === matchedOwner!.id &&
        r.date === day.d &&
        (r.jobType || "hai_ca_phe") === targetJob &&
        (r.calcType ?? null) === targetCt
    );

    if (!existing) {
      upsertRecord({
        workerId: matchedWorker.id,
        gardenOwnerId: matchedOwner.id,
        date: day.d,
        columns: day.c,
        colBags: day.b,
        colCellBags: day.cb,
        jobType: targetJob,
        calcType: targetCt,
        pricePerKg: day.p,
      });
      addedDays++;
      addedKg = roundKg(addedKg + day.t);
      continue;
    }

    const sameCols = columnsEqual(existing.columns, day.c);
    if (sameCols) {
      unchangedDays++;
      continue;
    }

    if (overwriteConflicts) {
      upsertRecord({
        workerId: matchedWorker.id,
        gardenOwnerId: matchedOwner.id,
        date: day.d,
        columns: day.c,
        colBags: day.b,
        colCellBags: day.cb,
        jobType: targetJob,
        calcType: targetCt,
        pricePerKg: day.p,
      });
      updatedDays++;
      addedKg = roundKg(addedKg + day.t);
    } else {
      conflictDays.push(day);
    }
  }

  return {
    workerId: matchedWorker.id,
    ownerId: matchedOwner.id,
    workerName: matchedWorker.name,
    ownerName: matchedOwner.name,
    createdWorker,
    createdOwner,
    jobType: targetJob,
    calcType: targetCt,
    addedDays,
    updatedDays,
    unchangedDays,
    conflictDays,
    addedKg,
    totalDaysInPayload: payload.r.length,
  };
}
