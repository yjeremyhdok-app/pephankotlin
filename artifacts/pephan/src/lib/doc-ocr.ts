import type { LocalGardenOwner, LocalWorker } from "@/lib/local-db";
import { findBestLocalOwnerMatch, foldDiacritics, guessLocalWorkerMatch, roundKg } from "@/lib/reconcile-qr";

export const DOC_ROWS_PER_COL = 5;

export interface ParsedDocumentResult {
  date: string | null;
  workerName: string;
  matchedWorkerId: number | null;
  ownerName: string;
  matchedOwnerId: number | null;
  /** Grid columns — every column has exactly DOC_ROWS_PER_COL (5) string entries */
  columns: string[][];
  rawText: string;
}

function padColumnToFive(col: string[]): string[] {
  const out = col.slice(0, DOC_ROWS_PER_COL);
  while (out.length < DOC_ROWS_PER_COL) out.push("");
  return out;
}

/**
 * Normalize Vietnamese date patterns into canonical YYYY-MM-DD.
 */
export function extractDateFromOcrText(text: string): string | null {
  const normalized = text
    .replace(/\bng[aàáảãạ]y\s*/gi, "ngày ")
    .replace(/[|!]/g, "/");

  const nowYear = new Date().getFullYear();

  const patterns: Array<{ re: RegExp; order: "dmy" | "ymd" }> = [
    { re: /\b(\d{4})[\/\-\.](\d{1,2})[\/\-\.](\d{1,2})\b/, order: "ymd" },
    { re: /\b(\d{1,2})[\/\-\.](\d{1,2})[\/\-\.](\d{4})\b/, order: "dmy" },
    { re: /\b(\d{1,2})[\/\-\.](\d{1,2})[\/\-\.](\d{2})\b/, order: "dmy" },
    { re: /ngày\s*(\d{1,2})\s*tháng\s*(\d{1,2})(?:\s*năm\s*(\d{2,4}))?/i, order: "dmy" },
    { re: /ngày\s*(\d{1,2})[\/\-\.\s]+(\d{1,2})(?:[\/\-\.\s]+(\d{2,4}))?/i, order: "dmy" },
    { re: /\b(\d{1,2})[\/\-\.](\d{1,2})\b/, order: "dmy" },
  ];

  for (const { re, order } of patterns) {
    const m = normalized.match(re);
    if (!m) continue;
    let day = 0;
    let month = 0;
    let year = nowYear;

    if (order === "ymd") {
      year = parseInt(m[1], 10);
      month = parseInt(m[2], 10);
      day = parseInt(m[3], 10);
    } else {
      day = parseInt(m[1], 10);
      month = parseInt(m[2], 10);
      if (m[3]) {
        const y = parseInt(m[3], 10);
        year = y < 100 ? 2000 + y : y;
      }
    }

    if (
      day >= 1 &&
      day <= 31 &&
      month >= 1 &&
      month <= 12 &&
      year >= 2000 &&
      year <= 2100
    ) {
      return `${year}-${String(month).padStart(2, "0")}-${String(day).padStart(2, "0")}`;
    }
  }
  return null;
}

function stripDateTokensFromLine(line: string): string {
  return line
    .replace(/\b\d{4}[\/\-\.]\d{1,2}[\/\-\.]\d{1,2}\b/g, " ")
    .replace(/\b\d{1,2}[\/\-\.]\d{1,2}[\/\-\.]\d{2,4}\b/g, " ")
    .replace(/ngày\s*\d{1,2}\s*tháng\s*\d{1,2}(?:\s*năm\s*\d{2,4})?/gi, " ")
    .replace(/ngày\s*\d{1,2}[\/\-\.\s]+\d{1,2}(?:[\/\-\.\s]+\d{2,4})?/gi, " ")
    .replace(/\b\d{1,2}[\/\-\.]\d{1,2}\b/g, " ")
    .replace(/\s+/g, " ")
    .trim();
}

function extractNumbersFromLine(line: string): number[] {
  // Ignore obvious summary/total lines and header lines like "Cột 1: ..."
  const folded = foldDiacritics(line);
  if (/\b(tong|total|cong|sum|bao|ngay|nam|thang|sdt|dt|gia|tien|vnd)\b/.test(folded)) {
    // Still allow lines shaped like "Cột 1: 74 76 76 75 72 = 373" by stripping prefix & suffix
    if (!/^cot\s*\d+\s*[:.]/.test(folded)) return [];
  }

  let working = stripDateTokensFromLine(line);
  // Strip "Cột 1:" prefix if present
  working = working.replace(/^\s*c[oộô]t\s*\d+\s*[:.\-)]?\s*/i, " ");
  // Strip trailing "= 373" / "= 373 kg" column total
  working = working.replace(/=\s*\d+(?:[.,]\d+)?\s*(?:kg)?\s*$/i, " ");
  // Strip "kg" suffixes
  working = working.replace(/kg/gi, " ");

  const matches = working.match(/\d+(?:[.,]\d{1,2})?/g);
  if (!matches) return [];

  const nums: number[] = [];
  for (const tok of matches) {
    const val = roundKg(parseFloat(tok.replace(",", ".")));
    // Reasonable single harvest bag/weighing value (ignore 0, years, huge concatenated totals)
    if (Number.isFinite(val) && val > 0 && val <= 999) {
      nums.push(val);
    }
  }
  return nums;
}

function detectLabelValue(lines: string[], labelRegex: RegExp): string {
  for (const line of lines) {
    const m = line.match(labelRegex);
    if (m && m[1]) {
      const candidate = stripDateTokensFromLine(m[1])
        .replace(/[:\-–—_=|]+/g, " ")
        .replace(/\d+/g, " ")
        .replace(/\s+/g, " ")
        .trim();
      if (candidate.length >= 2) return candidate;
    }
  }
  return "";
}

function cleanCandidateName(line: string): string {
  return stripDateTokensFromLine(line)
    .replace(/\b(ten|nguoi\s*lam|top\s*hai|top|chu\s*vuon|chu|ngay|cot|tong|cong|kg|bao)\b/gi, " ")
    .replace(/[:\-–—_=|.,;()\[\]]+/g, " ")
    .replace(/\d+/g, " ")
    .replace(/\s+/g, " ")
    .trim();
}

/**
 * Find the best matching local worker/owner mentioned anywhere in the OCR text.
 */
function findMentionedEntity<T extends { id: number; name: string }>(
  text: string,
  entities: T[],
  exactMatcher: (name: string, list: T[]) => T | null
): T | null {
  const foldedText = ` ${foldDiacritics(text)} `;
  if (foldedText.trim().length === 0) return null;

  // Prefer longer names first so "Anh Thắng" beats "Anh"
  const sorted = entities.slice().sort((a, b) => b.name.length - a.name.length);
  for (const e of sorted) {
    const fn = foldDiacritics(e.name);
    if (fn.length >= 2 && foldedText.includes(` ${fn} `)) return e;
  }

  for (const line of text.split(/\r?\n/)) {
    const cleaned = cleanCandidateName(line);
    if (cleaned.length >= 2) {
      const m = exactMatcher(cleaned, entities);
      if (m) return m;
    }
  }
  return null;
}

/**
 * Parse raw OCR text into editable PEPHAN columns where EVERY column has 5 rows.
 */
export function parseDocumentOcrText(params: {
  text: string;
  workers: LocalWorker[];
  gardenOwners: LocalGardenOwner[];
  fallbackWorkerId?: number | null;
  fallbackOwnerId?: number | null;
  fallbackDate?: string;
}): ParsedDocumentResult {
  const { text, workers, gardenOwners, fallbackWorkerId = null, fallbackOwnerId = null } = params;
  const rawLines = text
    .split(/\r?\n/)
    .map((l) => l.trim())
    .filter(Boolean);

  const detectedDate = extractDateFromOcrText(text) ?? params.fallbackDate ?? null;

  // 1) Detect garden owner
  const labeledOwner = detectLabelValue(rawLines, /^(?:chủ\s*vườn|chu\s*vuon|chủ|chu)\s*[:\-]\s*(.+)$/i);
  let matchedOwner = labeledOwner ? findBestLocalOwnerMatch(labeledOwner, gardenOwners) : null;
  if (!matchedOwner) {
    matchedOwner = findMentionedEntity(text, gardenOwners, findBestLocalOwnerMatch);
  }
  const ownerName = labeledOwner || matchedOwner?.name || (fallbackOwnerId ? gardenOwners.find((g) => g.id === fallbackOwnerId)?.name || "" : "");

  // 2) Detect worker
  const labeledWorker = detectLabelValue(
    rawLines,
    /^(?:tên|ten|người\s*làm|nguoi\s*lam|tốp\s*hái|top\s*hai|tốp|top|nhân\s*công|nhan\s*cong)\s*[:\-]\s*(.+)$/i
  );
  let matchedWorker = labeledWorker ? guessLocalWorkerMatch(labeledWorker, workers) : null;
  if (!matchedWorker) {
    matchedWorker = findMentionedEntity(text, workers, guessLocalWorkerMatch);
  }

  let fallbackHeaderName = "";
  if (!labeledWorker && !matchedWorker) {
    for (const line of rawLines.slice(0, 6)) {
      const folded = foldDiacritics(line);
      if (/\b(cot|tong|cong|chu\s*vuon|bao|ngay|bang|phieu|so\s*kg)\b/.test(folded)) continue;
      if (/\d{2,}/.test(line.replace(/\d{1,2}[\/\-\.]\d{1,2}(?:[\/\-\.]\d{2,4})?/g, ""))) continue;
      const cleaned = cleanCandidateName(line);
      if (cleaned.length >= 2 && /[a-zA-ZÀ-ỹ]{2,}/.test(cleaned)) {
        fallbackHeaderName = cleaned;
        matchedWorker = guessLocalWorkerMatch(cleaned, workers);
        break;
      }
    }
  }

  const workerName =
    matchedWorker?.name ||
    labeledWorker ||
    fallbackHeaderName ||
    (fallbackWorkerId ? workers.find((w) => w.id === fallbackWorkerId)?.name || "" : "");

  // 3) Extract numeric groups
  const rowArrays: number[][] = [];
  let hasExplicitColRows = false;
  for (const line of rawLines) {
    const folded = foldDiacritics(line);
    if (/^cot\s*\d+\s*[:.]/.test(folded)) {
      const nums = extractNumbersFromLine(line);
      if (nums.length > 0) {
        rowArrays.push(nums);
        hasExplicitColRows = true;
      }
      continue;
    }
    const nums = extractNumbersFromLine(line);
    if (nums.length > 0) {
      rowArrays.push(nums);
    }
  }

  const columns: string[][] = [];

  if (hasExplicitColRows) {
    // Each labeled line "Cột N: ..." is already a column
    for (const row of rowArrays) {
      for (let i = 0; i < row.length; i += DOC_ROWS_PER_COL) {
        columns.push(padColumnToFive(row.slice(i, i + DOC_ROWS_PER_COL).map(String)));
      }
    }
  } else {
    // Check if the document looks like a multi-column vertical table
    // (e.g., 5 rows each having 2–4 numbers side-by-side)
    const multiNumRows = rowArrays.filter((r) => r.length >= 2 && r.length <= 6);
    const hasLeadingMultiCols =
      rowArrays.length >= 2 &&
      rowArrays.length <= DOC_ROWS_PER_COL &&
      rowArrays[0].length >= 2 &&
      rowArrays[0].length <= 6 &&
      rowArrays[1].length >= 2 &&
      rowArrays.every((r, idx) => idx === 0 || r.length <= rowArrays[idx - 1].length);
    const looksLikeTable =
      hasLeadingMultiCols ||
      (multiNumRows.length >= 2 &&
        multiNumRows.length <= DOC_ROWS_PER_COL &&
        rowArrays.length <= DOC_ROWS_PER_COL + 1 &&
        multiNumRows.length >= Math.ceil(rowArrays.length * 0.6));

    if (looksLikeTable) {
      const maxCols = Math.max(...rowArrays.map((r) => r.length));
      for (let c = 0; c < maxCols; c++) {
        const colVals: string[] = [];
        for (let r = 0; r < rowArrays.length && colVals.length < DOC_ROWS_PER_COL; r++) {
          const val = rowArrays[r][c];
          if (val !== undefined) colVals.push(String(val));
        }
        if (colVals.some((v) => v !== "")) {
          columns.push(padColumnToFive(colVals));
        }
      }
    } else {
      // Standard stream/list: strictly group into columns of 5 rows each
      const flat = rowArrays.flat();
      for (let i = 0; i < flat.length; i += DOC_ROWS_PER_COL) {
        columns.push(padColumnToFive(flat.slice(i, i + DOC_ROWS_PER_COL).map(String)));
      }
    }
  }

  if (columns.length === 0) {
    columns.push(Array(DOC_ROWS_PER_COL).fill(""));
  }

  return {
    date: detectedDate,
    workerName,
    matchedWorkerId: matchedWorker?.id ?? (fallbackWorkerId ?? null),
    ownerName,
    matchedOwnerId: matchedOwner?.id ?? (fallbackOwnerId ?? null),
    columns,
    rawText: text,
  };
}

/**
 * Preprocess canvas image for better OCR contrast on paper sheets (grayscale + contrast stretch).
 */
export async function preprocessImageForOcr(source: File | HTMLCanvasElement | HTMLVideoElement): Promise<HTMLCanvasElement> {
  let width = 0;
  let height = 0;
  let drawFn: (ctx: CanvasRenderingContext2D, w: number, h: number) => void;

  if (source instanceof HTMLCanvasElement) {
    width = source.width;
    height = source.height;
    drawFn = (ctx, w, h) => ctx.drawImage(source, 0, 0, w, h);
  } else if (source instanceof HTMLVideoElement) {
    width = source.videoWidth || 1280;
    height = source.videoHeight || 720;
    drawFn = (ctx, w, h) => ctx.drawImage(source, 0, 0, w, h);
  } else {
    const img = await new Promise<HTMLImageElement>((resolve, reject) => {
      const url = URL.createObjectURL(source);
      const el = new Image();
      el.onload = () => {
        URL.revokeObjectURL(url);
        resolve(el);
      };
      el.onerror = (err) => {
        URL.revokeObjectURL(url);
        reject(err);
      };
      el.src = url;
    });
    width = img.naturalWidth || img.width;
    height = img.naturalHeight || img.height;
    drawFn = (ctx, w, h) => ctx.drawImage(img, 0, 0, w, h);
  }

  // Keep image between 900px and 1800px on the longest side for crisp OCR speed & accuracy
  const maxSide = Math.max(width, height, 1);
  let scale = 1;
  if (maxSide > 1800) scale = 1800 / maxSide;
  else if (maxSide < 900) scale = 1200 / maxSide;

  const w = Math.max(1, Math.round(width * scale));
  const h = Math.max(1, Math.round(height * scale));
  const canvas = document.createElement("canvas");
  canvas.width = w;
  canvas.height = h;
  const ctx = canvas.getContext("2d");
  if (!ctx) return canvas;

  ctx.fillStyle = "#FFFFFF";
  ctx.fillRect(0, 0, w, h);
  drawFn(ctx, w, h);

  // Luminance grayscale + percentile contrast boost
  const imgData = ctx.getImageData(0, 0, w, h);
  const d = imgData.data;
  const hist = new Uint32Array(256);
  const gray = new Uint8Array(w * h);

  for (let i = 0, p = 0; i < d.length; i += 4, p++) {
    const lum = Math.min(255, Math.max(0, Math.round(0.299 * d[i] + 0.587 * d[i + 1] + 0.114 * d[i + 2])));
    gray[p] = lum;
    hist[lum]++;
  }

  const total = w * h;
  const lowCut = Math.floor(total * 0.03);
  const highCut = Math.floor(total * 0.97);
  let acc = 0;
  let minV = 0;
  let maxV = 255;
  for (let v = 0; v < 256; v++) {
    acc += hist[v];
    if (acc >= lowCut) {
      minV = v;
      break;
    }
  }
  acc = 0;
  for (let v = 0; v < 256; v++) {
    acc += hist[v];
    if (acc >= highCut) {
      maxV = v;
      break;
    }
  }
  const range = Math.max(20, maxV - minV);

  for (let i = 0, p = 0; i < d.length; i += 4, p++) {
    const stretched = Math.min(255, Math.max(0, Math.round(((gray[p] - minV) / range) * 255)));
    d[i] = stretched;
    d[i + 1] = stretched;
    d[i + 2] = stretched;
    d[i + 3] = 255;
  }
  ctx.putImageData(imgData, 0, 0);
  return canvas;
}

/**
 * Run local browser OCR with Tesseract.js (zero API keys required).
 */
export async function runLocalDocumentOcr(params: {
  source: File | HTMLCanvasElement | HTMLVideoElement;
  onProgress?: (pct: number, stage: string) => void;
}): Promise<string> {
  const { source, onProgress } = params;
  onProgress?.(5, "preparing");

  const canvas = await preprocessImageForOcr(source);
  const { createWorker } = await import("tesseract.js");

  let worker: Awaited<ReturnType<typeof createWorker>> | null = null;
  try {
    const logger = (m: { status?: string; progress?: number }) => {
      if (typeof m.progress === "number") {
        const base = m.status === "recognizing text" ? 45 : 10;
        const span = m.status === "recognizing text" ? 52 : 32;
        onProgress?.(Math.min(99, Math.round(base + m.progress * span)), m.status || "recognizing");
      }
    };

    try {
      worker = await createWorker("vie+eng", undefined, { logger });
    } catch {
      worker = await createWorker("eng", undefined, { logger });
    }

    const result = await worker.recognize(canvas);
    onProgress?.(100, "done");
    return result?.data?.text || "";
  } finally {
    if (worker) {
      try {
        await worker.terminate();
      } catch {}
    }
  }
}

export function stringColumnsToNumeric(columns: string[][]): number[][] {
  return columns
    .map((col) =>
      col
        .map((s) => roundKg(parseFloat(String(s).replace(",", "."))))
        .filter((n) => Number.isFinite(n) && n > 0)
    )
    .filter((col) => col.length > 0);
}
