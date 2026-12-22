export const DEFAULT_WORKER_HEADCOUNT = 2;
const WORKER_HEADCOUNT_KEY = "pephan_worker_headcounts";

export type AdvanceShareLike = {
  price: number;
  sharedWorkerIds?: number[];
  sharedWorkerCounts?: Record<number, number>;
};

export function clampHeadcount(v: unknown): number {
  const n = Math.round(Number(v));
  if (!Number.isFinite(n) || n < 1) return DEFAULT_WORKER_HEADCOUNT;
  return Math.min(10, Math.max(1, n));
}

export function loadWorkerHeadcounts(): Record<number, number> {
  try {
    const raw = localStorage.getItem(WORKER_HEADCOUNT_KEY);
    if (!raw) return {};
    const parsed = JSON.parse(raw);
    const out: Record<number, number> = {};
    for (const [k, v] of Object.entries(parsed)) {
      const id = Number(k);
      if (Number.isFinite(id)) out[id] = clampHeadcount(v);
    }
    return out;
  } catch {
    return {};
  }
}

export function saveWorkerHeadcounts(map: Record<number, number>) {
  try {
    localStorage.setItem(WORKER_HEADCOUNT_KEY, JSON.stringify(map));
  } catch {
    // ignore storage errors
  }
}

export function getWorkerHeadcount(map: Record<number, number>, workerId: number): number {
  return clampHeadcount(map[workerId] ?? DEFAULT_WORKER_HEADCOUNT);
}

/**
 * Compute share amount and metadata for one worker on a shared advance.
 * - New items store `sharedWorkerCounts` (default 2 people per team).
 * - Legacy items without `sharedWorkerCounts` split equally by `sharedWorkerIds.length`.
 */
export function computeAdvanceShare(item: AdvanceShareLike, workerId: number | null) {
  const ids = item.sharedWorkerIds ?? [];
  if (ids.length <= 1) {
    return { shareAmt: item.price, totalParts: 1, workerParts: 1, isShared: false, hasWeights: false };
  }
  const hasWeights = !!item.sharedWorkerCounts && Object.keys(item.sharedWorkerCounts).length > 0;
  if (!hasWeights) {
    return {
      shareAmt: Math.round(item.price / ids.length),
      totalParts: ids.length,
      workerParts: 1,
      isShared: true,
      hasWeights: false,
    };
  }
  const counts = item.sharedWorkerCounts!;
  const totalParts = ids.reduce((s, id) => s + clampHeadcount(counts[id] ?? DEFAULT_WORKER_HEADCOUNT), 0);
  const workerParts = workerId !== null
    ? clampHeadcount(counts[workerId] ?? DEFAULT_WORKER_HEADCOUNT)
    : DEFAULT_WORKER_HEADCOUNT;
  const shareAmt = totalParts > 0 ? Math.round((item.price * workerParts) / totalParts) : item.price;
  return { shareAmt, totalParts, workerParts, isShared: true, hasWeights: true };
}
