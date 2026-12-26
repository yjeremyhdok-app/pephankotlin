import LZString from "lz-string";
import type { LocalGardenOwner, LocalRecord, LocalWorker } from "@/lib/local-db";

export type ReconcileQrMode = "full" | "kg";

export interface ReconcileQrDay {
  /** Canonical YYYY-MM-DD */
  d: string;
  /** Individual non-zero cell values per column (present when mode === "full") */
  c?: number[][];
  /** Total kg per column */
  s: number[];
  /** Day total kg */
  t: number;
}

export interface ReconcileQrWorker {
  /** Worker display name from the source device */
  n: string;
  /** Sorted days for this worker */
  r: ReconcileQrDay[];
  /** Sum of totalKg across all days in this payload */
  totalKg: number;
}

export interface ReconcileQrPayload {
  /** Schema version */
  v: 1;
  /** Canonical job type (language-independent) */
  j: string;
  /** Optional calc type for custom jobs */
  ct: string | null;
  /** Garden owner display name from source device (null if multi-owner/unspecified) */
  g: string | null;
  /** Comparison mode encoded in this QR */
  m: ReconcileQrMode;
  /** Encoded workers and their records */
  w: ReconcileQrWorker[];
  /** ISO timestamp when QR was generated */
  ts: number;
}

// Wire-compact representation to minimize QR version & improve camera scan speed
type WireDay = [string, number[], number] | [string, number[][], number[], number];
type WireWorker = [string, WireDay[]];
interface WirePayload {
  v: 1;
  j: string;
  ct?: string | null;
  g?: string | null;
  m: "f" | "k";
  w: WireWorker[];
  ts?: number;
}

const QR_PREFIX = "PEPHAN1:";
/** Safe threshold where QR stays crisp and fast to scan on mobile cameras */
export const QR_MAX_RECOMMENDED_BYTES = 1800;
/** Hard limit for QR code generation (Version 40 Low ≈ 2953 alphanumeric/byte chars) */
export const QR_MAX_HARD_BYTES = 2600;

export function roundKg(n: number): number {
  if (!Number.isFinite(n)) return 0;
  return Math.round(n * 100) / 100;
}

function compactDate(isoDate: string): string {
  return isoDate.replace(/-/g, "").slice(0, 8);
}

function expandDate(raw: string): string {
  if (/^\d{8}$/.test(raw)) {
    return `${raw.slice(0, 4)}-${raw.slice(4, 6)}-${raw.slice(6, 8)}`;
  }
  return raw;
}

export function cleanColumns(columns?: number[][] | null): number[][] {
  if (!Array.isArray(columns)) return [];
  return columns.map((col) =>
    Array.isArray(col)
      ? col
          .map((v) => roundKg(Number(v)))
          .filter((v) => Number.isFinite(v) && v !== 0)
      : []
  );
}

/** Trim trailing completely empty columns so [ [25, 25], [] ] matches [ [25, 25] ] */
export function trimTrailingEmptyColumns(cols: number[][]): number[][] {
  const out = cols.slice();
  while (out.length > 0 && out[out.length - 1].length === 0) {
    out.pop();
  }
  return out;
}

export function trimTrailingZeroSums(sums: number[]): number[] {
  const out = sums.slice();
  while (out.length > 0 && roundKg(out[out.length - 1]) === 0) {
    out.pop();
  }
  return out;
}

export function computeColumnSums(columns: number[][]): number[] {
  return columns.map((col) => roundKg(col.reduce((acc, v) => acc + (v || 0), 0)));
}

export function normalizeNameKey(name: string): string {
  return name.trim().toLowerCase().replace(/\s+/g, " ");
}

export function foldDiacritics(name: string): string {
  return normalizeNameKey(name)
    .normalize("NFD")
    .replace(/[\u0300-\u036f]/g, "")
    .replace(/đ/g, "d")
    .replace(/['’‘`˘̆]/g, "")
    .replace(/\s+/g, " ")
    .trim();
}

export function findBestLocalWorkerMatch(
  remoteName: string,
  localWorkers: LocalWorker[]
): LocalWorker | null {
  if (!remoteName || localWorkers.length === 0) return null;
  const exactKey = normalizeNameKey(remoteName);
  const exact = localWorkers.find((w) => normalizeNameKey(w.name) === exactKey);
  if (exact) return exact;

  const foldedKey = foldDiacritics(remoteName);
  if (!foldedKey) return null;
  return localWorkers.find((w) => foldDiacritics(w.name) === foldedKey) ?? null;
}

function foldOcrConfusables(s: string): string {
  return s
    .replace(/rn/g, "m")
    .replace(/nn/g, "m")
    .replace(/cl/g, "d")
    .replace(/vv/g, "w")
    .replace(/1/g, "i")
    .replace(/0/g, "o")
    .replace(/5/g, "s")
    .replace(/8/g, "b");
}

function damerauLevenshtein(a: string, b: string): number {
  const m = a.length;
  const n = b.length;
  if (m === 0) return n;
  if (n === 0) return m;
  const dp: number[][] = Array.from({ length: m + 1 }, () => new Array<number>(n + 1).fill(0));
  for (let i = 0; i <= m; i++) dp[i][0] = i;
  for (let j = 0; j <= n; j++) dp[0][j] = j;
  for (let i = 1; i <= m; i++) {
    for (let j = 1; j <= n; j++) {
      const cost = a[i - 1] === b[j - 1] ? 0 : 1;
      let v = Math.min(dp[i - 1][j] + 1, dp[i][j - 1] + 1, dp[i - 1][j - 1] + cost);
      if (i > 1 && j > 1 && a[i - 1] === b[j - 2] && a[i - 2] === b[j - 1]) {
        v = Math.min(v, dp[i - 2][j - 2] + 1);
      }
      dp[i][j] = v;
    }
  }
  return dp[m][n];
}

const OCR_CONFUSABLE_GROUPS = [
  "mnw",
  "ilj1",
  "uvy",
  "oae0",
  "ceg",
  "dbp",
  "hkn",
  "sz5",
  "rvn",
];

function isOcrSingleSubstConfusable(a: string, b: string): boolean {
  if (a.length !== b.length) return false;
  const diffs: number[] = [];
  for (let i = 0; i < a.length; i++) {
    if (a[i] !== b[i]) diffs.push(i);
  }
  if (diffs.length !== 1) return false;
  const i = diffs[0];
  const c1 = a[i];
  const c2 = b[i];
  return OCR_CONFUSABLE_GROUPS.some((g) => g.includes(c1) && g.includes(c2));
}

function cleanMatchToken(s: string): string {
  return foldDiacritics(s)
    .replace(/[^a-z0-9\s]/g, " ")
    .replace(/\s+/g, " ")
    .trim();
}

function scoreNamePair(query: string, candidate: string): number {
  if (query.length < 2 || candidate.length < 2) return 0;
  if (query === candidate) return 0.98;

  const qo = foldOcrConfusables(query);
  const co = foldOcrConfusables(candidate);
  if (qo === co) return 0.95;

  const maxLen = Math.max(qo.length, co.length);
  const minLen = Math.min(qo.length, co.length);

  // Strong prefix match (e.g. "Ri" -> "Rim", "Min" -> "Minh")
  if (co.startsWith(qo) || qo.startsWith(co)) {
    const ratio = minLen / maxLen;
    if (ratio >= 0.48) {
      return 0.78 + 0.16 * ratio;
    }
  }

  const dist = damerauLevenshtein(qo, co);
  const sim = 1 - dist / maxLen;
  const sameFirst = qo[0] === co[0];

  if (maxLen <= 2) return 0;
  if (maxLen === 3) {
    if (dist === 1 && sameFirst) return 0.86;
    if (dist === 1 && isOcrSingleSubstConfusable(qo, co)) return 0.82;
    return 0;
  }
  if (maxLen >= 4 && maxLen <= 5) {
    if (dist === 1) return sameFirst ? 0.86 : 0.80;
    if (dist === 2 && sameFirst && (isOcrSingleSubstConfusable(qo, co) || sim >= 0.55)) {
      return 0.70 + 0.10 * sim;
    }
    return 0;
  }
  return sim >= 0.62 ? 0.65 + 0.25 * sim : 0;
}

/**
 * Matches a scanned/OCR worker name to the closest saved worker in the app.
 * 1. Exact case/whitespace normalized match
 * 2. Exact diacritic-folded match
 * 3. Fuzzy guess (OCR digraphs, prefixes like "Ri"->"Rim", typos like "Rin"->"Rim")
 * Returns null when no saved worker is close enough or when there is an exact tie.
 */
export function guessLocalWorkerMatch<T extends { id: number; name: string }>(
  scannedName: string,
  localWorkers: T[]
): T | null {
  if (!scannedName.trim() || localWorkers.length === 0) return null;
  const exact = findBestLocalWorkerMatch(scannedName, localWorkers as unknown as LocalWorker[]);
  if (exact) return exact as unknown as T;

  const qClean = cleanMatchToken(scannedName);
  if (qClean.length < 2) return null;

  let bestWorker: T | null = null;
  let bestScore = 0;
  let tied = false;

  for (const w of localWorkers) {
    const wClean = cleanMatchToken(w.name);
    if (wClean.length < 2) continue;

    let score = scoreNamePair(qClean, wClean);
    const qRawTokens = qClean.split(" ").filter(Boolean);
    const wRawTokens = wClean.split(" ").filter(Boolean);
    const qTokensLocal = qRawTokens.filter((t) => t.length >= 2);
    const wTokens = wRawTokens.filter((t) => t.length >= 2);

    // Also compare single-word scans against tokens of multi-word saved names (e.g. "Rin" -> "Y Rim")
    if (wRawTokens.length > 1 && qRawTokens.length === 1 && wTokens.length > 0) {
      const tokenBest = Math.max(...wTokens.map((t) => scoreNamePair(qClean, t)));
      if (tokenBest > 0) score = Math.max(score, tokenBest - 0.02);
    } else if (qRawTokens.length > 1 && wRawTokens.length === 1 && qTokensLocal.length > 0) {
      const tokenBest = Math.max(...qTokensLocal.map((t) => scoreNamePair(t, wClean)));
      if (tokenBest > 0) score = Math.max(score, tokenBest - 0.03);
    } else if (qRawTokens.length > 1 && wRawTokens.length > 1 && qTokensLocal.length > 0 && wTokens.length > 0) {
      // Compare last given-name tokens too (e.g. "Y Rin" -> "Y Rim")
      const lastScore = scoreNamePair(qTokensLocal[qTokensLocal.length - 1], wTokens[wTokens.length - 1]);
      if (lastScore >= 0.80) score = Math.max(score, lastScore - 0.04);
    }

    if (score >= 0.70) {
      if (score > bestScore + 0.005) {
        bestScore = score;
        bestWorker = w;
        tied = false;
      } else if (Math.abs(score - bestScore) <= 0.005 && bestWorker?.id !== w.id) {
        tied = true;
      }
    }
  }

  return tied ? null : bestWorker;
}

export function findBestLocalOwnerMatch(
  remoteOwnerName: string | null,
  localOwners: LocalGardenOwner[]
): LocalGardenOwner | null {
  if (!remoteOwnerName || localOwners.length === 0) return null;
  const exactKey = normalizeNameKey(remoteOwnerName);
  const exact = localOwners.find((g) => normalizeNameKey(g.name) === exactKey);
  if (exact) return exact;

  const foldedKey = foldDiacritics(remoteOwnerName);
  if (!foldedKey) return null;
  return localOwners.find((g) => foldDiacritics(g.name) === foldedKey) ?? null;
}

export interface BuildQrPayloadParams {
  records: LocalRecord[];
  workers: LocalWorker[];
  gardenOwners: LocalGardenOwner[];
  jobType: string;
  calcType?: string | null;
  ownerId: number | null;
  workerId: number | null;
  mode: ReconcileQrMode;
}

/**
 * Merges multiple records of the same worker on the same date (if any) into a single
 * canonical day entry.
 */
function aggregateWorkerDays(
  workerRecords: LocalRecord[],
  mode: ReconcileQrMode
): ReconcileQrDay[] {
  const byDate = new Map<string, LocalRecord[]>();
  for (const r of workerRecords) {
    const list = byDate.get(r.date) ?? [];
    list.push(r);
    byDate.set(r.date, list);
  }

  const days: ReconcileQrDay[] = [];
  const sortedDates = Array.from(byDate.keys()).sort((a, b) => a.localeCompare(b));

  for (const date of sortedDates) {
    const list = byDate.get(date)!;
    let mergedCols: number[][] = [];
    let totalKg = 0;

    if (list.length === 1) {
      mergedCols = trimTrailingEmptyColumns(cleanColumns(list[0].columns));
      const computedSum = roundKg(
        mergedCols.reduce((sum, col) => sum + col.reduce((s, v) => s + v, 0), 0)
      );
      totalKg = roundKg(Number(list[0].totalKg) || computedSum);
    } else {
      for (const rec of list) {
        const cols = cleanColumns(rec.columns);
        cols.forEach((col, ci) => {
          if (!mergedCols[ci]) mergedCols[ci] = [];
          mergedCols[ci].push(...col);
        });
        const recTotal = Number(rec.totalKg);
        totalKg = roundKg(
          totalKg + (Number.isFinite(recTotal) ? recTotal : 0)
        );
      }
      mergedCols = trimTrailingEmptyColumns(mergedCols);
    }

    const colSums = trimTrailingZeroSums(computeColumnSums(mergedCols));
    if (totalKg === 0 && colSums.length > 0) {
      totalKg = roundKg(colSums.reduce((a, b) => a + b, 0));
    }

    days.push(
      mode === "full"
        ? { d: date, c: mergedCols, s: colSums, t: totalKg }
        : { d: date, s: colSums, t: totalKg }
    );
  }

  return days;
}

export function buildReconcileQrPayload(
  params: BuildQrPayloadParams
): ReconcileQrPayload {
  const { records, workers, gardenOwners, jobType, calcType, ownerId, workerId, mode } =
    params;

  const isCustomJob =
    jobType !== "hai_ca_phe" && jobType !== "hai_tieu" && jobType !== "lam_cong";

  const filtered = records.filter((r) => {
    const rJob = r.jobType || "hai_ca_phe";
    if (rJob !== jobType) return false;
    if (isCustomJob && (r.calcType ?? null) !== (calcType ?? null)) return false;
    if (ownerId !== null && r.gardenOwnerId !== ownerId) return false;
    if (workerId !== null && r.workerId !== workerId) return false;
    return true;
  });

  const workerMap = new Map<number, LocalWorker>();
  for (const w of workers) workerMap.set(w.id, w);

  const byWorker = new Map<number, LocalRecord[]>();
  for (const r of filtered) {
    const list = byWorker.get(r.workerId) ?? [];
    list.push(r);
    byWorker.set(r.workerId, list);
  }

  const encodedWorkers: ReconcileQrWorker[] = [];
  for (const [wId, wRecs] of byWorker.entries()) {
    const wInfo = workerMap.get(wId);
    const wName = wInfo?.name?.trim() || `#${wId}`;
    const days = aggregateWorkerDays(wRecs, mode);
    if (days.length === 0) continue;
    const totalKg = roundKg(days.reduce((sum, day) => sum + day.t, 0));
    encodedWorkers.push({ n: wName, r: days, totalKg });
  }

  encodedWorkers.sort((a, b) => a.n.localeCompare(b.n, "vi"));

  const ownerName =
    ownerId !== null
      ? gardenOwners.find((g) => g.id === ownerId)?.name?.trim() ?? null
      : null;

  return {
    v: 1,
    j: jobType,
    ct: isCustomJob ? calcType ?? null : null,
    g: ownerName,
    m: mode,
    w: encodedWorkers,
    ts: Date.now(),
  };
}

export function encodeReconcilePayload(payload: ReconcileQrPayload): string {
  const wire: WirePayload = {
    v: 1,
    j: payload.j,
    m: payload.m === "full" ? "f" : "k",
    w: payload.w.map((w) => [
      w.n,
      w.r.map((day) => {
        const d = compactDate(day.d);
        if (payload.m === "full") {
          return [d, day.c ?? [], day.s, day.t];
        }
        return [d, day.s, day.t];
      }),
    ]),
    ts: payload.ts,
  };
  if (payload.ct) wire.ct = payload.ct;
  if (payload.g) wire.g = payload.g;

  const json = JSON.stringify(wire);
  const compressed = LZString.compressToEncodedURIComponent(json);
  return `${QR_PREFIX}${compressed}`;
}

export function decodeReconcilePayload(rawInput: string): ReconcileQrPayload | null {
  const raw = rawInput.trim();
  if (!raw) return null;

  let jsonStr: string | null = null;

  if (raw.startsWith(QR_PREFIX)) {
    const body = raw.slice(QR_PREFIX.length).trim();
    jsonStr = LZString.decompressFromEncodedURIComponent(body);
  } else if (raw.startsWith("{")) {
    jsonStr = raw;
  }

  if (!jsonStr) return null;

  try {
    const parsed = JSON.parse(jsonStr) as Partial<WirePayload>;
    if (parsed.v !== 1 || !Array.isArray(parsed.w) || typeof parsed.j !== "string") {
      return null;
    }

    const mode: ReconcileQrMode = parsed.m === "k" ? "kg" : "full";
    const decodedWorkers: ReconcileQrWorker[] = [];

    for (const entry of parsed.w) {
      if (!Array.isArray(entry) || typeof entry[0] !== "string" || !Array.isArray(entry[1])) {
        continue;
      }
      const name = entry[0].trim();
      if (!name) continue;

      const days: ReconcileQrDay[] = [];
      for (const wd of entry[1]) {
        if (!Array.isArray(wd) || typeof wd[0] !== "string") continue;
        const dateStr = expandDate(wd[0]);
        if (!/^\d{4}-\d{2}-\d{2}$/.test(dateStr)) continue;

        if (mode === "full" && wd.length >= 4 && Array.isArray(wd[1]) && Array.isArray(wd[2])) {
          const cols = trimTrailingEmptyColumns(cleanColumns(wd[1] as number[][]));
          const sums = trimTrailingZeroSums(
            (wd[2] as number[]).map((x) => roundKg(Number(x)))
          );
          const totalKg = roundKg(Number(wd[3]));
          days.push({ d: dateStr, c: cols, s: sums, t: totalKg });
        } else if (wd.length >= 3 && Array.isArray(wd[1])) {
          const sums = trimTrailingZeroSums(
            (wd[1] as number[]).map((x) => roundKg(Number(x)))
          );
          const totalKg = roundKg(Number(wd[2]));
          days.push({ d: dateStr, s: sums, t: totalKg });
        }
      }

      days.sort((a, b) => a.d.localeCompare(b.d));
      const totalKg = roundKg(days.reduce((sum, day) => sum + day.t, 0));
      decodedWorkers.push({ n: name, r: days, totalKg });
    }

    return {
      v: 1,
      j: parsed.j,
      ct: parsed.ct ?? null,
      g: typeof parsed.g === "string" && parsed.g.trim() ? parsed.g.trim() : null,
      m: mode,
      w: decodedWorkers,
      ts: typeof parsed.ts === "number" ? parsed.ts : Date.now(),
    };
  } catch {
    return null;
  }
}

// ── Comparison Engine ────────────────────────────────────────────────────────

export type DayCompareStatus = "match" | "mismatch" | "only_local" | "only_remote";

export interface ColumnComparison {
  colIndex: number;
  status: "match" | "mismatch";
  localValues: number[];
  remoteValues: number[];
  localSum: number;
  remoteSum: number;
  sumDiff: number;
  /** True when the individual sequence of cell values differs (only checked in "full" mode) */
  valuesMismatch: boolean;
  /** True when the column sum differs */
  sumMismatch: boolean;
  /** Per-cell mismatch flags aligned with max(localValues.length, remoteValues.length) */
  cellMismatches: boolean[];
}

export interface DayComparison {
  date: string;
  status: DayCompareStatus;
  localTotalKg: number;
  remoteTotalKg: number;
  totalDiff: number;
  columns: ColumnComparison[];
}

export interface WorkerComparisonResult {
  isAllMatch: boolean;
  mode: ReconcileQrMode;
  matchedDays: number;
  mismatchedDays: number;
  onlyLocalDays: number;
  onlyRemoteDays: number;
  localTotalKg: number;
  remoteTotalKg: number;
  diffKg: number;
  days: DayComparison[];
}

function compareArrays(a: number[], b: number[]): { mismatch: boolean; flags: boolean[] } {
  const maxLen = Math.max(a.length, b.length);
  const flags: boolean[] = [];
  let mismatch = false;
  for (let i = 0; i < maxLen; i++) {
    const va = a[i];
    const vb = b[i];
    const diff = va === undefined || vb === undefined || roundKg(va) !== roundKg(vb);
    flags.push(diff);
    if (diff) mismatch = true;
  }
  return { mismatch, flags };
}

export function compareWorkerRecords(params: {
  remoteWorker: ReconcileQrWorker;
  remoteMode: ReconcileQrMode;
  localRecords: LocalRecord[];
}): WorkerComparisonResult {
  const { remoteWorker, remoteMode, localRecords } = params;

  const localDays = aggregateWorkerDays(localRecords, "full");
  const localByDate = new Map<string, ReconcileQrDay>();
  for (const d of localDays) localByDate.set(d.d, d);

  const remoteByDate = new Map<string, ReconcileQrDay>();
  for (const d of remoteWorker.r) remoteByDate.set(d.d, d);

  const allDates = Array.from(
    new Set([...localByDate.keys(), ...remoteByDate.keys()])
  ).sort((a, b) => a.localeCompare(b));

  const days: DayComparison[] = [];
  let matchedDays = 0;
  let mismatchedDays = 0;
  let onlyLocalDays = 0;
  let onlyRemoteDays = 0;
  let localTotalKg = 0;
  let remoteTotalKg = 0;

  for (const date of allDates) {
    const localDay = localByDate.get(date);
    const remoteDay = remoteByDate.get(date);

    const lTotal = localDay ? roundKg(localDay.t) : 0;
    const rTotal = remoteDay ? roundKg(remoteDay.t) : 0;
    localTotalKg = roundKg(localTotalKg + lTotal);
    remoteTotalKg = roundKg(remoteTotalKg + rTotal);

    const lCols = localDay?.c ?? [];
    const rCols = remoteDay?.c ?? [];
    const lSums = localDay?.s ?? [];
    const rSums = remoteDay?.s ?? [];

    const maxCols = Math.max(lCols.length, rCols.length, lSums.length, rSums.length);
    const columns: ColumnComparison[] = [];
    let anyColMismatch = false;

    for (let ci = 0; ci < maxCols; ci++) {
      const lv = lCols[ci] ?? [];
      const rv = rCols[ci] ?? [];
      const ls = roundKg(lSums[ci] ?? lv.reduce((a, b) => a + b, 0));
      const rs = roundKg(rSums[ci] ?? rv.reduce((a, b) => a + b, 0));
      const sumMismatch = ls !== rs;
      const sumDiff = roundKg(ls - rs);

      let valuesMismatch = false;
      let cellMismatches: boolean[] = [];

      if (remoteMode === "full") {
        const cmp = compareArrays(lv, rv);
        valuesMismatch = cmp.mismatch;
        cellMismatches = cmp.flags;
      }

      const colMismatch = sumMismatch || valuesMismatch;
      if (colMismatch) anyColMismatch = true;

      columns.push({
        colIndex: ci,
        status: colMismatch ? "mismatch" : "match",
        localValues: lv,
        remoteValues: rv,
        localSum: ls,
        remoteSum: rs,
        sumDiff,
        valuesMismatch,
        sumMismatch,
        cellMismatches,
      });
    }

    const totalDiff = roundKg(lTotal - rTotal);

    if (localDay && !remoteDay) {
      onlyLocalDays++;
      days.push({
        date,
        status: "only_local",
        localTotalKg: lTotal,
        remoteTotalKg: 0,
        totalDiff,
        columns,
      });
    } else if (!localDay && remoteDay) {
      onlyRemoteDays++;
      days.push({
        date,
        status: "only_remote",
        localTotalKg: 0,
        remoteTotalKg: rTotal,
        totalDiff,
        columns,
      });
    } else if (anyColMismatch || totalDiff !== 0) {
      mismatchedDays++;
      days.push({
        date,
        status: "mismatch",
        localTotalKg: lTotal,
        remoteTotalKg: rTotal,
        totalDiff,
        columns,
      });
    } else {
      matchedDays++;
      days.push({
        date,
        status: "match",
        localTotalKg: lTotal,
        remoteTotalKg: rTotal,
        totalDiff: 0,
        columns,
      });
    }
  }

  const diffKg = roundKg(localTotalKg - remoteTotalKg);
  const isAllMatch =
    allDates.length > 0 &&
    mismatchedDays === 0 &&
    onlyLocalDays === 0 &&
    onlyRemoteDays === 0 &&
    diffKg === 0;

  return {
    isAllMatch,
    mode: remoteMode,
    matchedDays,
    mismatchedDays,
    onlyLocalDays,
    onlyRemoteDays,
    localTotalKg,
    remoteTotalKg,
    diffKg,
    days,
  };
}

export function formatSignedKg(diff: number): string {
  const r = roundKg(diff);
  if (r > 0) return `+${r} kg`;
  return `${r} kg`;
}
