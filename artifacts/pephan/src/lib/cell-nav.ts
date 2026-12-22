/**
 * Cross-OS numeric cell navigation helpers.
 *
 * iOS virtual numeric keyboards (`inputMode="numeric"` or `pattern="[0-9]*"`)
 * omit the Enter/Next key completely. By using `type="text" inputMode="decimal"`
 * with `enterKeyHint="next"` (no `pattern`):
 * - iOS shows the decimal key (`.` or `,` depending on locale) in the bottom-left
 *   corner of the numeric pad — tapping it jumps straight to the next cell.
 * - Android shows BOTH the native Next/Enter action key AND `.` / `,`.
 * - Desktop/hardware keyboards support Enter, `.`, `,`, `;`, ArrowDown, ArrowUp.
 */

const ADVANCE_KEYS = new Set([
  "Enter",
  "NumpadEnter",
  ".",
  ",",
  ";",
  "NumpadDecimal",
  "ArrowDown",
]);

const SEPARATOR_RE = /[.,;\n\r]/;

export function isCellAdvanceKey(key: string): boolean {
  return ADVANCE_KEYS.has(key);
}

export function isCellPrevKey(key: string): boolean {
  return key === "ArrowUp";
}

export function hasCellSeparator(rawValue: string): boolean {
  return SEPARATOR_RE.test(rawValue);
}

export function stripNonDigits(rawValue: string): string {
  return rawValue.replace(/\D/g, "");
}

export function focusGridInput(selector: string): boolean {
  const el = document.querySelector<HTMLInputElement>(selector);
  if (!el) return false;
  el.focus();
  try {
    el.scrollIntoView({ block: "nearest", inline: "nearest" });
  } catch {
    // ignore on older WebViews
  }
  return true;
}

export function focusNextCell(params: {
  colAttr: string;
  rowAttr: string;
  col: number;
  row: number;
  rowCount: number;
  colCount: number;
  onAddColumn?: () => void;
}): void {
  const { colAttr, rowAttr, col, row, rowCount, colCount, onAddColumn } = params;
  const nextRow = row + 1;
  if (nextRow < rowCount) {
    focusGridInput(`input[${colAttr}="${col}"][${rowAttr}="${nextRow}"]`);
    return;
  }
  const nextCol = col + 1;
  if (nextCol < colCount) {
    focusGridInput(`input[${colAttr}="${nextCol}"][${rowAttr}="0"]`);
    return;
  }
  if (onAddColumn) {
    onAddColumn();
    setTimeout(() => {
      focusGridInput(`input[${colAttr}="${nextCol}"][${rowAttr}="0"]`);
    }, 60);
  }
}

export function focusPrevCell(params: {
  colAttr: string;
  rowAttr: string;
  col: number;
  row: number;
  getRowCount: (colIdx: number) => number;
}): void {
  const { colAttr, rowAttr, col, row, getRowCount } = params;
  if (row > 0) {
    focusGridInput(`input[${colAttr}="${col}"][${rowAttr}="${row - 1}"]`);
    return;
  }
  if (col > 0) {
    const prevCol = col - 1;
    const prevLastRow = Math.max(0, getRowCount(prevCol) - 1);
    focusGridInput(`input[${colAttr}="${prevCol}"][${rowAttr}="${prevLastRow}"]`);
  }
}
