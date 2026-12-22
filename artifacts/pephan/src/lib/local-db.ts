import { KEYS as STORAGE_KEYS } from "./storage-keys";

const KEYS = {
  workers: STORAGE_KEYS.dbWorkers,
  gardens: STORAGE_KEYS.dbGardens,
  records: STORAGE_KEYS.dbRecords,
  nextId:  STORAGE_KEYS.dbNextId,
};

function nextId(entity: string): number {
  let ids: Record<string, number> = {};
  try { ids = JSON.parse(localStorage.getItem(KEYS.nextId) || "{}"); } catch {}
  const id = (ids[entity] ?? 0) + 1;
  ids[entity] = id;
  localStorage.setItem(KEYS.nextId, JSON.stringify(ids));
  return id;
}

function load<T>(key: string): T[] {
  try { return JSON.parse(localStorage.getItem(key) || "[]"); } catch { return []; }
}

function save<T>(key: string, data: T[]) {
  localStorage.setItem(key, JSON.stringify(data));
}

export type LocalWorker = { id: number; name: string; createdAt: string };
export type LocalGardenOwner = { id: number; name: string; createdAt: string };
export type LocalRecord = {
  id: number;
  workerId: number;
  gardenOwnerId: number;
  date: string;
  columns: number[][];
  colBags?: number[];
  colCellBags?: number[][];
  totalKg: number;
  totalBags?: number;
  jobType?: string | null;
  calcType?: string | null;
  pricePerKg?: number;
  coopWorkerIds?: number[];
  createdAt: string;
  updatedAt: string;
};

function normalizeJobType(jt?: string | null): string {
  return jt || "hai_ca_phe";
}

export type LocalRecordWithRelations = LocalRecord & {
  worker: LocalWorker | null;
  gardenOwner: LocalGardenOwner | null;
};

function computeTotal(columns: number[][]): number {
  return columns.reduce((sum, col) => sum + col.reduce((s, v) => s + (v || 0), 0), 0);
}

export function getRecordPrice(
  record?: { pricePerKg?: number | null } | null,
  fallbackPrice?: number | null
): number {
  const saved = Number(record?.pricePerKg);
  if (Number.isFinite(saved) && saved > 0) return saved;
  const fb = Number(fallbackPrice);
  return Number.isFinite(fb) && fb > 0 ? fb : 0;
}

export function normalizeCoopWorkerIds(ids?: number[] | null): number[] | undefined {
  if (!Array.isArray(ids)) return undefined;
  const unique = Array.from(new Set(ids.map(n => Number(n)).filter(n => Number.isFinite(n) && n > 0))).sort((a, b) => a - b);
  return unique.length > 1 ? unique : undefined;
}

export function getRecordCoopCount(record?: { coopWorkerIds?: number[] } | null): number {
  const normalized = normalizeCoopWorkerIds(record?.coopWorkerIds);
  return normalized ? normalized.length : 1;
}

export function getRecordPartnerIds(record?: { workerId: number; coopWorkerIds?: number[] } | null): number[] {
  if (!record) return [];
  const normalized = normalizeCoopWorkerIds(record.coopWorkerIds);
  return normalized ? normalized.filter(id => id !== record.workerId) : [];
}

const NON_KG_CALC_TYPES = new Set(["ho", "bao", "san_luong_kg", "sao_hecta"]);

/**
 * Backfills `price` onto any existing kg-based records for `workerId` that do not yet
 * have their own `pricePerKg` snapshot, so changing the global price never retroactively
 * alters previous days' earnings.
 */
export function snapshotLegacyRecordPrices(
  workerId: number,
  price: number,
  excludeRecordId?: number
): boolean {
  if (!Number.isFinite(price) || price <= 0) return false;
  const records = getAllRecords();
  let changed = false;
  const next = records.map(r => {
    if (r.workerId !== workerId) return r;
    if (excludeRecordId !== undefined && r.id === excludeRecordId) return r;
    if (r.calcType && NON_KG_CALC_TYPES.has(r.calcType)) return r;
    if (typeof r.pricePerKg === "number" && Number.isFinite(r.pricePerKg) && r.pricePerKg > 0) return r;
    changed = true;
    return { ...r, pricePerKg: price };
  });
  if (changed) save(KEYS.records, next);
  return changed;
}

export const MAX_COL_BAGS = 5;

export function normalizeBagValue(v: unknown): number {
  const n = Number(v);
  if (!Number.isFinite(n) || n <= 0) return 0;
  return Math.round(n * 100) / 100;
}

export function normalizeColBagValue(v: unknown): number {
  return Math.min(MAX_COL_BAGS, normalizeBagValue(v));
}

export function formatBagCount(v: number): string {
  const n = normalizeBagValue(v);
  return n.toLocaleString("vi-VN", { maximumFractionDigits: 2 });
}

export function normalizeColBags(colCount: number, colBags?: number[]): number[] {
  return Array.from({ length: colCount }, (_, i) => normalizeBagValue(colBags?.[i]));
}

export function normalizeColCellBags(columns: number[][], colCellBags?: number[][]): number[][] {
  return columns.map((col, ci) =>
    col.map((_, ri) => {
      const w = normalizeBagValue(colCellBags?.[ci]?.[ri]);
      return w > 0 ? w : 1;
    })
  );
}

export function computeColBagsFromCells(columns: number[][], colCellBags?: number[][]): number[] {
  return columns.map((col, ci) => {
    let sum = 0;
    col.forEach((v, ri) => {
      if (Number(v) > 0) {
        const w = normalizeBagValue(colCellBags?.[ci]?.[ri]);
        sum += w > 0 ? w : 1;
      }
    });
    return Math.round(sum * 100) / 100;
  });
}

export function computeTotalBags(colBags?: number[]): number {
  if (!Array.isArray(colBags)) return 0;
  const total = colBags.reduce((sum, v) => sum + normalizeBagValue(v), 0);
  return Math.round(total * 100) / 100;
}

export function getRecordTotalBags(record?: { colBags?: number[]; totalBags?: number } | null): number {
  if (!record) return 0;
  if (Array.isArray(record.colBags)) return computeTotalBags(record.colBags);
  return normalizeBagValue(record.totalBags);
}

export function getWorkers(): LocalWorker[] {
  return load<LocalWorker>(KEYS.workers).filter(w => w && typeof w.name === "string" && w.name.trim() !== "" && !w.name.trim().startsWith("#"));
}

export function createWorker(name: string): LocalWorker {
  const w: LocalWorker = { id: nextId("workers"), name, createdAt: new Date().toISOString() };
  save(KEYS.workers, [...getWorkers(), w]);
  return w;
}

export function updateWorker(id: number, name: string) {
  const list = getWorkers().map(w => w.id === id ? { ...w, name } : w);
  save(KEYS.workers, list);
}

export function deleteWorker(id: number) {
  save(KEYS.workers, getWorkers().filter(w => w.id !== id));
  // Cascade: xóa records của worker này để tránh orphaned data
  save(KEYS.records, getAllRecords().filter(r => r.workerId !== id));
}

export function getGardenOwners(): LocalGardenOwner[] {
  return load<LocalGardenOwner>(KEYS.gardens).filter(g => g && typeof g.name === "string" && g.name.trim() !== "" && !g.name.trim().startsWith("#"));
}

export function createGardenOwner(name: string): LocalGardenOwner {
  const g: LocalGardenOwner = { id: nextId("gardens"), name, createdAt: new Date().toISOString() };
  save(KEYS.gardens, [...getGardenOwners(), g]);
  return g;
}

export function updateGardenOwner(id: number, name: string) {
  const list = getGardenOwners().map(g => g.id === id ? { ...g, name } : g);
  save(KEYS.gardens, list);
}

export function deleteGardenOwner(id: number) {
  save(KEYS.gardens, getGardenOwners().filter(g => g.id !== id));
  // Cascade: xóa records của vườn này để tránh orphaned data
  save(KEYS.records, getAllRecords().filter(r => r.gardenOwnerId !== id));
}

export function getAllRecords(): LocalRecord[] {
  return load<LocalRecord>(KEYS.records);
}

function attachRelations(r: LocalRecord, workers: LocalWorker[], gardens: LocalGardenOwner[]): LocalRecordWithRelations {
  return {
    ...r,
    worker: workers.find(w => w.id === r.workerId) ?? null,
    gardenOwner: gardens.find(g => g.id === r.gardenOwnerId) ?? null,
  };
}

export function getRecords(params?: { workerId?: number; gardenOwnerId?: number; jobType?: string | null; calcType?: string | null }): LocalRecordWithRelations[] {
  const workers = getWorkers();
  const gardens = getGardenOwners();
  let records = getAllRecords();
  if (params?.workerId !== undefined) records = records.filter(r => r.workerId === params.workerId);
  if (params?.gardenOwnerId !== undefined) records = records.filter(r => r.gardenOwnerId === params.gardenOwnerId);
  if (params?.jobType !== undefined) {
    const jt = normalizeJobType(params.jobType);
    records = records.filter(r => normalizeJobType(r.jobType) === jt);
  }
  if (params?.calcType !== undefined) {
    const ct = params.calcType ?? null;
    records = records.filter(r => (r.calcType ?? null) === ct);
  }
  records.sort((a, b) => b.date.localeCompare(a.date));
  return records.map(r => attachRelations(r, workers, gardens));
}

export function upsertRecord(input: { workerId: number; gardenOwnerId: number; date: string; columns: number[][]; colBags?: number[]; colCellBags?: number[][]; jobType?: string | null; calcType?: string | null; pricePerKg?: number; coopWorkerIds?: number[] | null }): LocalRecordWithRelations {
  const records = getAllRecords();
  const totalKg = computeTotal(input.columns);
  const jt = normalizeJobType(input.jobType);
  const ct = input.calcType ?? null;
  const idx = records.findIndex(r =>
    r.workerId === input.workerId &&
    r.gardenOwnerId === input.gardenOwnerId &&
    r.date === input.date &&
    normalizeJobType(r.jobType) === jt &&
    (r.calcType ?? null) === ct
  );
  const validInputPrice =
    typeof input.pricePerKg === "number" && Number.isFinite(input.pricePerKg) && input.pricePerKg > 0
      ? input.pricePerKg
      : undefined;
  if (idx >= 0) {
    const nextColCellBags = input.colCellBags !== undefined
      ? normalizeColCellBags(input.columns, input.colCellBags)
      : records[idx].colCellBags;
    const nextColBags = input.colCellBags !== undefined
      ? computeColBagsFromCells(input.columns, nextColCellBags)
      : input.colBags !== undefined
        ? normalizeColBags(input.columns.length, input.colBags)
        : records[idx].colBags;
    const totalBags = computeTotalBags(nextColBags);
    const nextPricePerKg = validInputPrice ?? records[idx].pricePerKg;
    const nextCoop = input.coopWorkerIds === null
      ? undefined
      : input.coopWorkerIds !== undefined
        ? normalizeCoopWorkerIds(input.coopWorkerIds)
        : records[idx].coopWorkerIds;
    const updated: LocalRecord = { ...records[idx], ...input, colBags: nextColBags, colCellBags: nextColCellBags, jobType: jt, calcType: ct, pricePerKg: nextPricePerKg, coopWorkerIds: nextCoop, totalKg, totalBags, updatedAt: new Date().toISOString() };
    records[idx] = updated;
    save(KEYS.records, records);
    return attachRelations(updated, getWorkers(), getGardenOwners());
  }
  const nextColCellBags = input.colCellBags !== undefined
    ? normalizeColCellBags(input.columns, input.colCellBags)
    : undefined;
  const nextColBags = input.colCellBags !== undefined
    ? computeColBagsFromCells(input.columns, nextColCellBags)
    : input.colBags !== undefined
      ? normalizeColBags(input.columns.length, input.colBags)
      : undefined;
  const totalBags = computeTotalBags(nextColBags);
  const nextCoop = input.coopWorkerIds === null ? undefined : normalizeCoopWorkerIds(input.coopWorkerIds);
  const r: LocalRecord = {
    id: nextId("records"),
    ...input,
    colBags: nextColBags,
    colCellBags: nextColCellBags,
    jobType: jt,
    calcType: ct,
    pricePerKg: validInputPrice,
    coopWorkerIds: nextCoop,
    totalKg,
    totalBags,
    createdAt: new Date().toISOString(),
    updatedAt: new Date().toISOString(),
  };
  save(KEYS.records, [...records, r]);
  return attachRelations(r, getWorkers(), getGardenOwners());
}

export function updateRecord(id: number, input: { workerId: number; gardenOwnerId: number; date: string; columns: number[][]; colBags?: number[]; colCellBags?: number[][]; jobType?: string | null; calcType?: string | null; pricePerKg?: number; coopWorkerIds?: number[] | null }): LocalRecordWithRelations | null {
  const records = getAllRecords();
  const idx = records.findIndex(r => r.id === id);
  if (idx === -1) return null;
  const totalKg = computeTotal(input.columns);
  const nextColCellBags = input.colCellBags !== undefined
    ? normalizeColCellBags(input.columns, input.colCellBags)
    : records[idx].colCellBags;
  const nextColBags = input.colCellBags !== undefined
    ? computeColBagsFromCells(input.columns, nextColCellBags)
    : input.colBags !== undefined
      ? normalizeColBags(input.columns.length, input.colBags)
      : records[idx].colBags;
  const totalBags = computeTotalBags(nextColBags);
  const jt = input.jobType !== undefined ? normalizeJobType(input.jobType) : records[idx].jobType;
  const validInputPrice =
    typeof input.pricePerKg === "number" && Number.isFinite(input.pricePerKg) && input.pricePerKg > 0
      ? input.pricePerKg
      : undefined;
  const nextPricePerKg = validInputPrice ?? records[idx].pricePerKg;
  const nextCoop = input.coopWorkerIds === null
    ? undefined
    : input.coopWorkerIds !== undefined
      ? normalizeCoopWorkerIds(input.coopWorkerIds)
      : records[idx].coopWorkerIds;
  const updated: LocalRecord = { ...records[idx], ...input, colBags: nextColBags, colCellBags: nextColCellBags, jobType: jt, pricePerKg: nextPricePerKg, coopWorkerIds: nextCoop, totalKg, totalBags, updatedAt: new Date().toISOString() };
  records[idx] = updated;
  save(KEYS.records, records);
  return attachRelations(updated, getWorkers(), getGardenOwners());
}

/**
 * Mirrors kg/bags/price/coopWorkerIds from an anchor record to all cooperating partners
 * and removes unlinked mirror copies for partners removed from cooperation.
 */
export function setDayCoopWorkers(params: {
  workerId: number;
  gardenOwnerId: number;
  date: string;
  jobType?: string | null;
  calcType?: string | null;
  partnerIds: number[];
  fallbackPricePerKg?: number | null;
}): { updated: boolean; coopWorkerIds: number[] | undefined } {
  const jt = normalizeJobType(params.jobType);
  const ct = params.calcType ?? null;
  const nextCoop = normalizeCoopWorkerIds([params.workerId, ...params.partnerIds]);
  const all = getAllRecords();

  const sameSlot = (r: LocalRecord) =>
    r.gardenOwnerId === params.gardenOwnerId &&
    r.date === params.date &&
    normalizeJobType(r.jobType) === jt &&
    (r.calcType ?? null) === ct;

  const anchor = all.find(r => r.workerId === params.workerId && sameSlot(r));
  if (!anchor) {
    return { updated: false, coopWorkerIds: nextCoop };
  }

  const prevCoop = normalizeCoopWorkerIds(anchor.coopWorkerIds) ?? [params.workerId];
  const now = new Date().toISOString();
  const nextSet = new Set(nextCoop ?? [params.workerId]);
  const removed = prevCoop.filter(id => id !== params.workerId && !nextSet.has(id));

  let records = all.filter(r => {
    if (!sameSlot(r)) return true;
    if (removed.includes(r.workerId)) {
      const rCoop = normalizeCoopWorkerIds(r.coopWorkerIds) ?? [];
      if (rCoop.includes(params.workerId)) return false;
    }
    return true;
  });

  const sharedPrice =
    typeof anchor.pricePerKg === "number" && Number.isFinite(anchor.pricePerKg) && anchor.pricePerKg > 0
      ? anchor.pricePerKg
      : (typeof params.fallbackPricePerKg === "number" && Number.isFinite(params.fallbackPricePerKg) && params.fallbackPricePerKg > 0
          ? params.fallbackPricePerKg
          : undefined);

  const targetIds = nextCoop ?? [params.workerId];
  for (const wid of targetIds) {
    const idx = records.findIndex(r => r.workerId === wid && sameSlot(r));
    if (idx >= 0) {
      records[idx] = {
        ...records[idx],
        columns: anchor.columns.map(c => [...c]),
        colBags: anchor.colBags ? [...anchor.colBags] : undefined,
        colCellBags: anchor.colCellBags ? anchor.colCellBags.map(c => [...c]) : undefined,
        totalKg: anchor.totalKg,
        totalBags: anchor.totalBags,
        pricePerKg: sharedPrice ?? records[idx].pricePerKg,
        coopWorkerIds: nextCoop,
        updatedAt: now,
      };
    } else {
      records.push({
        id: nextId("records"),
        workerId: wid,
        gardenOwnerId: params.gardenOwnerId,
        date: params.date,
        columns: anchor.columns.map(c => [...c]),
        colBags: anchor.colBags ? [...anchor.colBags] : undefined,
        colCellBags: anchor.colCellBags ? anchor.colCellBags.map(c => [...c]) : undefined,
        totalKg: anchor.totalKg,
        totalBags: anchor.totalBags,
        jobType: jt,
        calcType: ct,
        pricePerKg: sharedPrice,
        coopWorkerIds: nextCoop,
        createdAt: now,
        updatedAt: now,
      });
    }
  }

  save(KEYS.records, records);
  return { updated: true, coopWorkerIds: nextCoop };
}

export function deleteRecord(id: number) {
  save(KEYS.records, getAllRecords().filter(r => r.id !== id));
}

export function replaceAllData(data: { workers: LocalWorker[]; gardenOwners: LocalGardenOwner[]; records: LocalRecord[] }) {
  save(KEYS.workers, data.workers);
  save(KEYS.gardens, data.gardenOwners);
  save(KEYS.records, data.records);
  const maxId = (arr: { id: number }[]) => arr.reduce((m, x) => Math.max(m, x.id), 0);
  const ids = {
    workers: maxId(data.workers),
    gardens: maxId(data.gardenOwners),
    records: maxId(data.records),
  };
  localStorage.setItem(KEYS.nextId, JSON.stringify(ids));
}
