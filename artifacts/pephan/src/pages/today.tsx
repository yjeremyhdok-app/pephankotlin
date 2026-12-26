import { useState, useEffect, useRef, useCallback, useMemo } from "react";
import { createPortal } from "react-dom";
import PinDialog from "@/components/PinDialog";
import { hasPin } from "@/lib/pin";
import { useAppState } from "@/hooks/use-app-state";
import TodayLamCongPage from "./today-lam-cong";
import { SwitchFAB, GardenSwitchFAB, CombineModeFAB, WorkerAvatarIcon, OwnerAvatarIcon } from "@/components/SwitchFAB";
import { TeamRankingCard } from "@/components/TeamRankingCard";
import { useGetRecords, useCreateRecord, useUpdateRecord, useDeleteRecord, getGetRecordsQueryKey, useGetWorkers, useGetGardenOwners } from "@/lib/local-api-hooks";
import { format, parseISO } from "date-fns";
import { getDayName } from "@/lib/day-utils";
import { Plus, Minus, CheckCircle, ChevronDown, ChevronRight, X, Divide, Trash2, Hash, Check, RotateCcw, Square, Volume2 } from "lucide-react";
import { IcoDollar, IcoAlertCircle, IcoLeaf, IcoBox, IcoEraser, IcoGear, IcoTinhHo, IcoTinhKg, IcoTinhHecta, IcoXoa, IcoPlus, IcoClose, IcoCaPheLogo, IcoTieuLogo, IcoKetHop, IcoHopTac, IcoVolumeOn, IcoVolumeOff, IcoSliders } from "@/components/icons/AppIcons";
import { IconLich, IconHomNay, IconNguoi } from "@/components/icons";
import { getSecondaryJob, setSecondaryJob, clearSecondaryJob, calcSecondaryTotal, getLatestSecondaryJob, type SecondaryJobData } from "@/lib/secondary-job";
import { useQueryClient } from "@tanstack/react-query";
import { cn } from "@/lib/utils";
import { motion, AnimatePresence } from "framer-motion";
import { useT } from "@/hooks/use-language";
import { translations } from "@/i18n/translations";
import { useUITheme } from "@/hooks/use-ui-theme";
import { useLocalData } from "@/hooks/use-local-data";
import { useHarvestNotifications } from "@/hooks/use-harvest-notifications";
import { workerKeys } from "@/lib/storage-keys";
import { KhoanPeriodControls } from "@/components/KhoanPeriodControls";
import { CN } from "@/theme/cornerNook";
import { normalizeColBags, computeTotalBags, normalizeColCellBags, computeColBagsFromCells, normalizeBagValue, formatBagCount, getRecordPrice, getRecordCoopCount, getRecordPartnerIds } from "@/lib/local-db";
import { CornerNookDatePicker } from "@/components/ui/CornerNookDatePicker";
import {
  SPEECH_RATE_MIN,
  SPEECH_RATE_MAX,
  SPEECH_RATE_STEP,
  SPEECH_RATE_DEFAULT,
  SPEECH_SETTINGS_EVENT,
  loadSpeechRate,
  saveSpeechRate,
  formatSpeechRate,
  speakSingle,
  speakSequence,
  stopSpeaking,
  isSpeechSupported,
  formatNumberForSpeech,
  type SpeechSequenceItem,
} from "@/lib/speech-reader";
import { isCellAdvanceKey, isCellPrevKey, hasCellSeparator, stripNonDigits, focusNextCell, focusPrevCell } from "@/lib/cell-nav";

const SHOW_TODAY_BAG_BADGE = false;

const DEFAULT_BAG_PRESETS = [2, 0.5, 2.5];
const CUSTOM_BAG_PRESETS_KEY = "pephan_custom_bag_presets";

function loadCustomBagPresets(): number[] {
  try {
    const raw = JSON.parse(localStorage.getItem(CUSTOM_BAG_PRESETS_KEY) || "[]");
    if (!Array.isArray(raw)) return [];
    const seen = new Set<number>(DEFAULT_BAG_PRESETS);
    const out: number[] = [];
    for (const item of raw) {
      const n = Math.round(Number(item) * 100) / 100;
      if (Number.isFinite(n) && n > 0 && n <= 50 && !seen.has(n)) {
        seen.add(n);
        out.push(n);
      }
    }
    return out;
  } catch {
    return [];
  }
}

function saveCustomBagPresets(list: number[]) {
  try {
    localStorage.setItem(CUSTOM_BAG_PRESETS_KEY, JSON.stringify(list));
  } catch {}
}

const PRICES_CA_PHE = Array.from({ length: 31 }, (_, i) => parseFloat((1 + i * 0.1).toFixed(1)));
const PRICES_TIEU   = Array.from({ length: 101 }, (_, i) => parseFloat((2 + i * 0.1).toFixed(1)));
const PRICES_CUSTOM = Array.from({ length: 91 }, (_, i) =>
  parseFloat(((10 + i) / 10).toFixed(1))
);

// ─── Recent prices helpers ────────────────────────────────────────────────────
const RECENT_PRICES_MAX = 4;
function recentPricesKey(jobType: string) { return `pephan_recent_prices_${jobType}`; }
function loadRecentPrices(jobType: string): number[] {
  try { return JSON.parse(localStorage.getItem(recentPricesKey(jobType)) || "[]"); } catch { return []; }
}
function saveRecentPrice(jobType: string, price: number) {
  const list = [price, ...loadRecentPrices(jobType).filter(p => p !== price)].slice(0, RECENT_PRICES_MAX);
  try { localStorage.setItem(recentPricesKey(jobType), JSON.stringify(list)); } catch {}
}

const CUSTOM_JOBS_KEY = "pephan_custom_hai_khoans";
function getCustomJobList(): { key: string; label: string }[] {
  try { return JSON.parse(localStorage.getItem(CUSTOM_JOBS_KEY) || "[]"); }
  catch { return []; }
}

// ── Combine mode ──────────────────────────────────────────────────────────
const COMBINE_KEY = "pephan_combine_mode";
function loadCombineMode(): { enabled: boolean; jobs: string[] } {
  try { return JSON.parse(localStorage.getItem(COMBINE_KEY) || '{"enabled":false,"jobs":[]}'); }
  catch { return { enabled: false, jobs: [] }; }
}
function getCustomJobLabel(key: string): string {
  return getCustomJobList().find(j => j.key === key)?.label ?? key;
}
type KhoanCalcType = "ho" | "sao_hecta" | "kg" | "bao" | "san_luong_kg";
function getCustomJobCalcType(key: string): KhoanCalcType | null {
  try {
    const jobs: { key: string; calcType?: string }[] = JSON.parse(localStorage.getItem(CUSTOM_JOBS_KEY) || "[]");
    const ct = jobs.find(j => j.key === key)?.calcType;
    return (ct as KhoanCalcType) || null;
  } catch { return null; }
}
function updateCustomJobCalcType(key: string, calcType: KhoanCalcType) {
  try {
    const jobs: { key: string; label: string; calcType?: string }[] = JSON.parse(localStorage.getItem(CUSTOM_JOBS_KEY) || "[]");
    localStorage.setItem(CUSTOM_JOBS_KEY, JSON.stringify(jobs.map(j => j.key === key ? { ...j, calcType } : j)));
  } catch {}
}
type KhoanExtraData = { holeCount?: number; pricePerHole?: number; areaValue?: number; pricePerArea?: number; workerCount?: number; lamChung?: boolean };
function khoanExtraKey(jt: string, wid: number, gid: number, date: string, ct?: string | null): string {
  return ct ? `pephan_khoan_extra_${jt}_${ct}_${wid}_${gid}_${date}` : `pephan_khoan_extra_${jt}_${wid}_${gid}_${date}`;
}
function loadKhoanExtra(jt: string, wid: number, gid: number, date: string, ct?: string | null): KhoanExtraData {
  try {
    if (ct) {
      // Only read ct-specific key to avoid cross-contamination between calcTypes
      return JSON.parse(localStorage.getItem(khoanExtraKey(jt, wid, gid, date, ct)) || "{}");
    }
    return JSON.parse(localStorage.getItem(khoanExtraKey(jt, wid, gid, date)) || "{}");
  } catch { return {}; }
}
function saveKhoanExtra(jt: string, wid: number, gid: number, date: string, data: KhoanExtraData, ct?: string | null) {
  try {
    const key = khoanExtraKey(jt, wid, gid, date, ct);
    const existing: KhoanExtraData = JSON.parse(localStorage.getItem(key) || "{}");
    localStorage.setItem(key, JSON.stringify({ ...existing, ...data }));
  } catch {}
}
// Returns a unique localStorage prefix for each ho-like calcType.
// ho  → "pephan_ho"   (original keys, backward compat)
// bao → "pephan_bao"
// san_luong_kg → "pephan_slkg"
// null/undefined → "pephan_ho" (legacy fallback)
function hoLikePrefix(ct?: string | null): string {
  if (ct === "bao") return "pephan_bao";
  if (ct === "san_luong_kg") return "pephan_slkg";
  return "pephan_ho";
}
function saveLamChung(jt: string, date: string, val: boolean, ct?: string | null) {
  const k = `${hoLikePrefix(ct)}_lam_chung_${jt}_${date}`;
  try { localStorage.setItem(k, JSON.stringify(val)); } catch {}
}
function loadLamChung(jt: string, date: string, ct?: string | null): boolean | null {
  const k = `${hoLikePrefix(ct)}_lam_chung_${jt}_${date}`;
  try {
    const v = localStorage.getItem(k);
    return v !== null ? (JSON.parse(v) as boolean) : null;
  } catch { return null; }
}
function getHoWorkerKey(workerIds: number[]): string {
  return [...workerIds].sort((a, b) => a - b).join('-');
}
type HoSession = { workerIds?: number[]; gardenId?: number };
type HoCount = { holeCount?: number; pricePerHole?: number };
function loadHoSession(jt: string, date: string, ct?: string | null): HoSession {
  const k = `${hoLikePrefix(ct)}_session_${jt}_${date}`;
  try { return JSON.parse(localStorage.getItem(k) || "{}"); }
  catch { return {}; }
}
function saveHoSession(jt: string, date: string, data: HoSession, ct?: string | null) {
  const k = `${hoLikePrefix(ct)}_session_${jt}_${date}`;
  try { localStorage.setItem(k, JSON.stringify(data)); }
  catch {}
}
function loadHoCount(jt: string, date: string, workerIds: number[], ct?: string | null): HoCount {
  if (!workerIds.length) return {};
  const wk = getHoWorkerKey(workerIds);
  const k = `${hoLikePrefix(ct)}_count_${jt}_${wk}_${date}`;
  try { return JSON.parse(localStorage.getItem(k) || "{}"); }
  catch { return {}; }
}
function saveHoCount(jt: string, date: string, workerIds: number[], data: HoCount, ct?: string | null) {
  if (!workerIds.length) return;
  const wk = getHoWorkerKey(workerIds);
  const k = `${hoLikePrefix(ct)}_count_${jt}_${wk}_${date}`;
  try { localStorage.setItem(k, JSON.stringify(data)); }
  catch {}
}

function getJobLabel(jobType: string | null, t: (k: any) => string) {
  if (jobType === "hai_ca_phe") return { label: t("job_hai_ca_phe"), icon: IcoCaPheLogo, color: "amber" };
  if (jobType === "hai_tieu")   return { label: t("job_hai_tieu"),   icon: IcoTieuLogo, color: "green" };
  const label = jobType ? getCustomJobLabel(jobType) : "";
  return { label, icon: IcoLeaf, color: "emerald" };
}

function PriceDialog({ prices, selected, onSelect, onClose, t, jobType }: {
  prices: number[];
  selected: number | null;
  onSelect: (p: number) => void;
  onClose: () => void;
  t: (k: any) => string;
  jobType: string;
}) {
  const storageKey = `pephan_extra_prices_${jobType}`;
  const [showCustom, setShowCustom] = useState(false);
  const [customVal, setCustomVal] = useState("");
  const [extraPrices, setExtraPrices] = useState<number[]>(() => {
    try { return JSON.parse(localStorage.getItem(storageKey) || "[]"); }
    catch { return []; }
  });
  const [recentPrices, setRecentPrices] = useState<number[]>(() => loadRecentPrices(jobType));
  const customRef = useRef<HTMLInputElement>(null);

  const handleSelect = (price: number) => {
    saveRecentPrice(jobType, price);
    setRecentPrices(loadRecentPrices(jobType));
    onSelect(price);
    onClose();
  };

  useEffect(() => {
    if (showCustom) setTimeout(() => customRef.current?.focus(), 80);
  }, [showCustom]);

  const confirmCustom = () => {
    const cleaned = customVal.trim().replace(/,/g, ".");
    const val = Math.round(Number(cleaned) * 100) / 100;
    if (cleaned && Number.isFinite(val) && val > 0) {
      if (!prices.includes(val) && !extraPrices.includes(val)) {
        const updated = [...extraPrices, val].sort((a, b) => a - b);
        setExtraPrices(updated);
        localStorage.setItem(storageKey, JSON.stringify(updated));
      }
      setCustomVal("");
      setShowCustom(false);
      handleSelect(val);
    }
  };

  const customOnlyPrices = extraPrices.filter(p => !prices.includes(p));

  const content = (
    <motion.div
      initial={{ opacity: 0 }}
      animate={{ opacity: 1 }}
      exit={{ opacity: 0 }}
      onClick={onClose}
      className="fixed inset-0 z-[120] flex items-end justify-center"
      style={{
        background: "rgba(21, 23, 28, 0.38)",
        backdropFilter: "blur(4px)",
        WebkitBackdropFilter: "blur(4px)",
      }}
    >
      <motion.div
        initial={{ y: "100%" }}
        animate={{ y: 0 }}
        exit={{ y: "100%" }}
        transition={{ type: "spring", damping: 28, stiffness: 260 }}
        onClick={(e) => e.stopPropagation()}
        className="w-full max-w-md rounded-t-[30px] p-5 flex flex-col"
        style={{
          maxHeight: "78dvh",
          paddingBottom: "max(1.5rem, var(--safe-bottom, 0px))",
          background: CN.surface,
          boxShadow: CN.dockShadow,
        }}
      >
        <div className="w-10 h-1 rounded-full mx-auto mb-3 shrink-0" style={{ background: CN.well }} />
        <div className="flex justify-between items-center mb-2 shrink-0">
          <h3 className="font-extrabold text-[19px] tracking-[-0.015em]" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>{t("price_dialog_title")}</h3>
          <button
            type="button"
            onClick={onClose}
            className="w-9 h-9 rounded-full flex items-center justify-center active:scale-95 transition-transform"
            style={{ background: CN.well, color: CN.ink }}
            aria-label={t("cancel_btn")}
          >
            <IcoClose className="w-3.5 h-3.5" />
          </button>
        </div>

        <p className="text-[12px] mb-3 shrink-0" style={{ color: CN.secondary, fontFamily: CN.fontBody }}>{t("price_hint")}</p>
        <div className="overflow-y-auto flex-1 min-h-0 hide-scrollbar">
          <div className="grid grid-cols-4 gap-2 pb-1">
            {prices.map(price => {
              const isSel = selected === price;
              return (
                <button key={price} type="button" onClick={() => handleSelect(price)}
                  className="py-3 rounded-[16px] text-[14px] font-bold tabular-nums transition-all active:scale-95"
                  style={{
                    background: isSel ? CN.ink : CN.well,
                    color: isSel ? CN.surface : CN.ink,
                    fontFamily: CN.fontRounded,
                  }}
                >
                  {price}
                </button>
              );
            })}
            {customOnlyPrices.map(price => {
              const isSel = selected === price;
              return (
                <button key={`extra-${price}`} type="button" onClick={() => handleSelect(price)}
                  className="py-3 rounded-[16px] text-[14px] font-bold tabular-nums transition-all active:scale-95"
                  style={{
                    background: isSel ? CN.accent : CN.accentSoft,
                    color: isSel ? "#FFFFFF" : CN.accent,
                    fontFamily: CN.fontRounded,
                  }}
                >
                  {price}
                </button>
              );
            })}
          </div>
        </div>

        <div className="pt-3 mt-3 shrink-0" style={{ borderTop: `1px solid ${CN.hairline}` }}>
          {!showCustom ? (
            <button
              type="button"
              onClick={() => setShowCustom(true)}
              className="w-full h-11 flex items-center justify-center gap-2 rounded-full text-[13px] font-extrabold transition-all active:scale-[0.98]"
              style={{
                background: CN.canvas,
                border: `1px solid ${CN.hairline}`,
                color: CN.ink,
                fontFamily: CN.fontRounded,
              }}
            >
              <IcoPlus className="w-3.5 h-3.5" />
              {t("add_custom_price")}
            </button>
          ) : (
            <form
              onSubmit={(e) => {
                e.preventDefault();
                confirmCustom();
              }}
              className="flex items-center gap-1.5 rounded-full p-1.5 pl-4"
              style={{
                background: CN.canvas,
                border: `1px solid ${CN.hairline}`,
              }}
            >
              <input
                ref={customRef}
                type="text"
                inputMode="decimal"
                value={customVal}
                onChange={e => setCustomVal(e.target.value)}
                placeholder={t("custom_price_placeholder")}
                className="flex-1 min-w-0 h-8 bg-transparent text-[16px] font-bold tabular-nums focus:outline-none"
                style={{ color: CN.ink, fontFamily: CN.fontRounded }}
              />
              <button
                type="button"
                onClick={() => { setShowCustom(false); setCustomVal(""); }}
                className="w-8 h-8 rounded-full flex items-center justify-center shrink-0 active:scale-95 transition-transform"
                style={{ background: CN.surface, color: CN.secondary }}
                aria-label={t("cancel_btn")}
              >
                <IcoClose className="w-3 h-3" />
              </button>
              <button
                type="submit"
                className="h-8 px-4 rounded-full font-extrabold text-[13px] active:scale-95 transition-transform shrink-0"
                style={{ background: CN.accent, color: "#FFFFFF", fontFamily: CN.fontRounded }}
              >
                {t("action_add")}
              </button>
            </form>
          )}
        </div>
      </motion.div>
    </motion.div>
  );

  return typeof document !== "undefined" ? createPortal(content, document.body) : content;
}

const SEC_NAMES_KEY = "pephan_sec_job_names";
function getSecJobNameSuggestions(): string[] {
  try { return JSON.parse(localStorage.getItem(SEC_NAMES_KEY) || "[]"); } catch { return []; }
}
function saveSecJobNameSuggestion(name: string): void {
  if (!name.trim()) return;
  const current = getSecJobNameSuggestions();
  const updated = [name.trim(), ...current.filter(n => n !== name.trim())].slice(0, 8);
  try { localStorage.setItem(SEC_NAMES_KEY, JSON.stringify(updated)); } catch {}
}

function SecondaryJobDialog({
  mainJobType, workerId, gardenOwnerId, date, onClose, onSaved, t,
}: {
  mainJobType: string | null; workerId: number; gardenOwnerId: number;
  date: string; onClose: () => void; onSaved: () => void; t: (k: any) => string;
}) {
  const customJobsList = getCustomJobList();
  const ALL_KHOAN_TYPES = [
    { key: "hai_ca_phe", label: t("job_hai_ca_phe") },
    { key: "hai_tieu",   label: t("job_hai_tieu") },
    ...customJobsList.map(j => ({ key: j.key, label: j.label })),
  ].filter(j => j.key !== mainJobType);

  const [selJobType, setSelJobType] = useState<string | null>(ALL_KHOAN_TYPES[0]?.key ?? null);
  const [columns, setColumns] = useState<number[][]>([[0,0,0,0,0]]);
  const [colCellBags, setColCellBags] = useState<number[][]>([[1,1,1,1,1]]);
  const [pendingBagWeight, setPendingBagWeight] = useState<number | null>(null);
  const [customBagPresets, setCustomBagPresets] = useState<number[]>(loadCustomBagPresets);
  const [showAddBagDialog, setShowAddBagDialog] = useState(false);
  const [newBagDraft, setNewBagDraft] = useState("");
  const [bagPresetError, setBagPresetError] = useState<string | null>(null);
  const [focusedCell, setFocusedCell] = useState<{ col: number; row: number } | null>(null);
  const allBagPresets = useMemo(() => [...DEFAULT_BAG_PRESETS, ...customBagPresets], [customBagPresets]);

  const [price, setPrice] = useState<number | null>(null);
  const [jobName, setJobName] = useState("");
  const [showPriceDialog, setShowPriceDialog] = useState(false);
  const [suggestions, setSuggestions] = useState<string[]>(() => getSecJobNameSuggestions());
  const [validationMsg, setValidationMsg] = useState<string | null>(null);

  const [readNumbersMode, setReadNumbersMode] = useState(false);
  const [speakingCellKey, setSpeakingCellKey] = useState<string | null>(null);
  const [readingScope, setReadingScope] = useState<null | "all" | "total" | number>(null);
  const stopSeqRef = useRef<(() => void) | null>(null);
  const speakFlashTimerRef = useRef<ReturnType<typeof setTimeout> | null>(null);
  const speakDebounceTimerRef = useRef<ReturnType<typeof setTimeout> | null>(null);
  const pendingSpeakRef = useRef<{ key: string; value: number } | null>(null);
  const columnsRef = useRef(columns);
  const colCellBagsRef = useRef(colCellBags);
  const readNumbersModeRef = useRef(readNumbersMode);
  const speechRateRef = useRef(loadSpeechRate("today"));
  columnsRef.current = columns;
  colCellBagsRef.current = colCellBags;
  readNumbersModeRef.current = readNumbersMode;

  const clearPendingSpeak = useCallback(() => {
    if (speakDebounceTimerRef.current) {
      clearTimeout(speakDebounceTimerRef.current);
      speakDebounceTimerRef.current = null;
    }
    pendingSpeakRef.current = null;
  }, []);

  const stopAllReading = useCallback(() => {
    clearPendingSpeak();
    if (speakFlashTimerRef.current) {
      clearTimeout(speakFlashTimerRef.current);
      speakFlashTimerRef.current = null;
    }
    if (stopSeqRef.current) {
      stopSeqRef.current();
      stopSeqRef.current = null;
    } else {
      stopSpeaking();
    }
    setReadingScope(null);
    setSpeakingCellKey(null);
  }, [clearPendingSpeak]);

  useEffect(() => () => stopAllReading(), [stopAllReading]);

  const flashSpeakingKey = useCallback((key: string, ms = 1100) => {
    setSpeakingCellKey(key);
    if (speakFlashTimerRef.current) clearTimeout(speakFlashTimerRef.current);
    speakFlashTimerRef.current = setTimeout(() => {
      setSpeakingCellKey(prev => (prev === key ? null : prev));
    }, ms);
  }, []);

  const speakValueNow = useCallback((key: string, val: number) => {
    if (val <= 0 || !isSpeechSupported()) return;
    if (stopSeqRef.current) { stopSeqRef.current(); stopSeqRef.current = null; }
    setReadingScope(null);
    flashSpeakingKey(key, 1100);
    speakSingle(formatNumberForSpeech(val), speechRateRef.current, () => {
      setSpeakingCellKey(prev => (prev === key ? null : prev));
    });
  }, [flashSpeakingKey]);

  const buildColumnSpeechItems = useCallback((cIdx: number, includeHeader = true): SpeechSequenceItem[] => {
    const col = columnsRef.current[cIdx];
    if (!col) return [];
    const nonZero = col.map((v, rIdx) => ({ rIdx, v })).filter(x => x.v > 0);
    if (nonZero.length === 0) return [];
    const items: SpeechSequenceItem[] = [];
    if (includeHeader) {
      items.push({ text: `${translations.vi.read_col_word} ${cIdx + 1}`, key: `col-head-${cIdx}`, pauseMs: 220 });
    }
    for (const { rIdx, v } of nonZero) {
      items.push({ text: formatNumberForSpeech(v), key: `${cIdx}-${rIdx}`, pauseMs: 160 });
    }
    const sum = nonZero.reduce((s, x) => s + x.v, 0);
    items.push({ text: `${translations.vi.read_equals_word} ${formatNumberForSpeech(sum)}`, key: `col-sum-${cIdx}`, pauseMs: 260 });
    return items;
  }, []);

  const runSpeechSequence = useCallback((items: SpeechSequenceItem[], scope: "all" | number) => {
    stopAllReading();
    if (items.length === 0) return;
    setReadingScope(scope);
    stopSeqRef.current = speakSequence(items, {
      rate: speechRateRef.current,
      onItem: (key) => setSpeakingCellKey(key ?? null),
      onDone: () => {
        stopSeqRef.current = null;
        setReadingScope(null);
        setSpeakingCellKey(null);
      },
    });
  }, [stopAllReading]);

  const handleToggleReadColumn = useCallback((cIdx: number) => {
    if (readingScope === cIdx) { stopAllReading(); return; }
    if (!isSpeechSupported()) { setValidationMsg(t("read_unsupported")); return; }
    const items = buildColumnSpeechItems(cIdx, true);
    if (items.length === 0) { setValidationMsg(t("read_col_empty")); return; }
    runSpeechSequence(items, cIdx);
  }, [buildColumnSpeechItems, readingScope, runSpeechSequence, stopAllReading, t]);

  const handleToggleRereadAll = useCallback(() => {
    if (readingScope === "all") { stopAllReading(); return; }
    if (!isSpeechSupported()) { setValidationMsg(t("read_unsupported")); return; }
    const cols = columnsRef.current;
    const nonEmptyCount = cols.filter(col => col.some(v => v > 0)).length;
    if (nonEmptyCount === 0) { setValidationMsg(t("read_no_nums")); return; }
    const hasMultiple = nonEmptyCount > 1;
    const items: SpeechSequenceItem[] = [];
    let grandTotalKg = 0;
    cols.forEach((col, cIdx) => {
      const colItems = buildColumnSpeechItems(cIdx, hasMultiple);
      if (colItems.length > 0) {
        items.push(...colItems);
        grandTotalKg += col.reduce((s, v) => s + (v > 0 ? v : 0), 0);
      }
    });
    if (hasMultiple) {
      const bags = computeTotalBags(computeColBagsFromCells(cols, colCellBagsRef.current));
      const bagPart = bags > 0 ? `, ${formatNumberForSpeech(bags)} ${translations.vi.bao_unit}` : "";
      items.push({ text: `${translations.vi.read_total_word} ${formatNumberForSpeech(grandTotalKg)} ki lô gam${bagPart}`, key: "grand-total", pauseMs: 200 });
    }
    runSpeechSequence(items, "all");
  }, [buildColumnSpeechItems, readingScope, runSpeechSequence, stopAllReading, t]);

  const flushPendingSpeak = useCallback((onlyKey?: string) => {
    const p = pendingSpeakRef.current;
    if (!p || (onlyKey && p.key !== onlyKey)) return;
    clearPendingSpeak();
    if (readNumbersModeRef.current && p.value > 0) speakValueNow(p.key, p.value);
  }, [clearPendingSpeak, speakValueNow]);

  const scheduleSpeakOnInput = useCallback((cIdx: number, rIdx: number, value: number) => {
    if (!readNumbersModeRef.current) return;
    const key = `${cIdx}-${rIdx}`;
    clearPendingSpeak();
    if (value <= 0) return;
    pendingSpeakRef.current = { key, value };
    speakDebounceTimerRef.current = setTimeout(() => {
      const cur = pendingSpeakRef.current;
      clearPendingSpeak();
      if (cur && cur.key === key && cur.value > 0) speakValueNow(key, cur.value);
    }, 450);
  }, [clearPendingSpeak, speakValueNow]);

  useEffect(() => {
    if (!mainJobType) return;
    const existing = getSecondaryJob(workerId, gardenOwnerId, date, mainJobType);
    const prefill = existing ?? getLatestSecondaryJob(workerId, gardenOwnerId, mainJobType);
    if (prefill) {
      const validJobType = ALL_KHOAN_TYPES.find(j => j.key === prefill.jobType)?.key ?? ALL_KHOAN_TYPES[0]?.key ?? null;
      setSelJobType(validJobType);
      const loadedCols = existing && prefill.columns.length > 0 ? prefill.columns : [[0,0,0,0,0]];
      setColumns(loadedCols);
      setColCellBags(existing ? normalizeColCellBags(loadedCols, prefill.colCellBags) : normalizeColCellBags(loadedCols, null));
      setPrice(prefill.price);
      setJobName(prefill.name ?? "");
    }
  }, []);

  const totalKg = columns.reduce((s, col) => s + col.reduce((cs, v) => cs + (v || 0), 0), 0);
  const computedColBags = computeColBagsFromCells(columns, colCellBags);
  const totalBags = computeTotalBags(computedColBags);
  const pendingTarget = useMemo(() => {
    if (pendingBagWeight === null) return null;
    const startCol = focusedCell && focusedCell.col >= 0 && focusedCell.col < columns.length ? focusedCell.col : columns.length - 1;
    const order = [startCol, ...columns.map((_, i) => i).filter(i => i !== startCol)];
    for (const c of order) {
      const r = columns[c].findIndex(v => !(v > 0));
      if (r !== -1) return { col: c, row: r };
    }
    return null;
  }, [pendingBagWeight, focusedCell, columns]);
  const displayTotalBags = pendingTarget && pendingBagWeight !== null
    ? Math.round((totalBags + pendingBagWeight) * 100) / 100
    : totalBags;
  const income = totalKg * (price ?? 0) * 1000;

  const addColumn = () => {
    setColumns(c => [...c, [0,0,0,0,0]]);
    setColCellBags(b => [...normalizeColCellBags(columns, b), [1,1,1,1,1]]);
  };
  const updateCell = (cIdx: number, rIdx: number, val: number) => {
    const prevVal = columns[cIdx]?.[rIdx] ?? 0;
    const nextVal = isNaN(val) || val < 0 ? 0 : val;
    const nextCols = columns.map((c, ci) => ci === cIdx ? c.map((v, ri) => ri === rIdx ? nextVal : v) : c);
    const nextBags = normalizeColCellBags(nextCols, colCellBags).map((c, ci) =>
      ci === cIdx ? c.map((w, ri) => {
        if (ri !== rIdx) return w;
        if (nextVal > 0 && prevVal <= 0 && pendingBagWeight !== null) return pendingBagWeight;
        if (nextVal <= 0) return 1;
        return w;
      }) : c
    );
    if (nextVal > 0 && prevVal <= 0 && pendingBagWeight !== null) setPendingBagWeight(null);
    setColumns(nextCols);
    setColCellBags(nextBags);
  };

  const handleSpeakTotal = () => {
    if (readingScope === "total" || speakingCellKey === "grand-total") {
      stopAllReading();
      return;
    }
    if (!isSpeechSupported()) { setValidationMsg(t("read_unsupported")); return; }
    if (totalKg <= 0) { setValidationMsg(t("read_no_nums")); return; }
    const bagPart = totalBags > 0 ? `, ${formatNumberForSpeech(totalBags)} ${translations.vi.bao_unit}` : "";
    const phrase = `${translations.vi.read_total_word} ${formatNumberForSpeech(totalKg)} ki lô gam${bagPart}`;
    if (stopSeqRef.current) { stopSeqRef.current(); stopSeqRef.current = null; }
    setReadingScope("total");
    flashSpeakingKey("grand-total", 1400);
    speakSingle(phrase, speechRateRef.current, () => {
      setSpeakingCellKey(prev => (prev === "grand-total" ? null : prev));
      setReadingScope(prev => (prev === "total" ? null : prev));
    });
  };

  const handleAddBagPreset = () => {
    const cleaned = newBagDraft.trim().replace(",", ".");
    const parsed = Number(cleaned);
    if (!cleaned || !Number.isFinite(parsed) || parsed <= 0) {
      setBagPresetError("Nhập số bao hợp lệ (lớn hơn 0)");
      return;
    }
    const rounded = Math.round(parsed * 100) / 100;
    if (rounded > 50) {
      setBagPresetError("Số bao tối đa là 50");
      return;
    }
    if (allBagPresets.includes(rounded)) {
      setBagPresetError(`Đã có mức ${formatBagCount(rounded)} bao`);
      return;
    }
    const next = [...customBagPresets, rounded];
    setCustomBagPresets(next);
    saveCustomBagPresets(next);
    setBagPresetError(null);
    setNewBagDraft("");
    setShowAddBagDialog(false);
    setPendingBagWeight(rounded);
  };

  const handleRemoveBagPreset = (val: number) => {
    const next = customBagPresets.filter(v => v !== val);
    setCustomBagPresets(next);
    saveCustomBagPresets(next);
    if (pendingBagWeight === val) setPendingBagWeight(null);
  };

  const priceOptions = selJobType === "hai_tieu" ? PRICES_TIEU
    : selJobType === "hai_ca_phe" ? PRICES_CA_PHE
    : PRICES_CUSTOM;

  const handleSave = () => {
    if (!selJobType || !mainJobType) return;
    stopAllReading();
    if (jobName.trim()) saveSecJobNameSuggestion(jobName.trim());
    setSecondaryJob(workerId, gardenOwnerId, date, mainJobType, {
      jobType: selJobType,
      columns,
      price,
      name: jobName.trim() || undefined,
      colCellBags: normalizeColCellBags(columns, colCellBags),
    });
    onSaved(); onClose();
  };
  const handleClear = () => {
    if (!mainJobType) return;
    stopAllReading();
    clearSecondaryJob(workerId, gardenOwnerId, date, mainJobType);
    onSaved(); onClose();
  };

  return createPortal(
    <>
      <motion.div initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }}
        onClick={onClose} className="fixed inset-0 bg-black/35 backdrop-blur-[2px]" style={{ zIndex: 9998 }} />
      <motion.div
        initial={{ y: "100%" }} animate={{ y: 0 }} exit={{ y: "100%" }}
        transition={{ type: "spring", damping: 28, stiffness: 280 }}
        className="fixed bottom-0 left-1/2 -translate-x-1/2 w-full max-w-md rounded-t-[30px] flex flex-col"
        style={{ maxHeight: "90vh", zIndex: 9999, background: CN.surface, boxShadow: CN.dockShadow, fontFamily: CN.fontBody }}
      >
        <div className="w-10 h-1.5 rounded-full mx-auto mt-3 shrink-0" style={{ background: CN.well }} />

        {/* Header */}
        <div className="flex items-center justify-between gap-3 px-5 pt-3 pb-3 shrink-0">
          <h3
            className="font-extrabold text-[19px] tracking-[-0.015em] flex items-center gap-2.5 min-w-0"
            style={{ color: CN.ink, fontFamily: CN.fontRounded }}
          >
            <span
              className="w-8 h-8 rounded-full flex items-center justify-center shrink-0"
              style={{ background: CN.well, color: CN.ink }}
            >
              <IcoBox className="w-4 h-4" />
            </span>
            <span className="truncate">{t("secondary_job_title")}</span>
          </h3>
          <button
            type="button"
            onClick={onClose}
            className="w-9 h-9 rounded-full flex items-center justify-center shrink-0 active:scale-95 transition-transform cursor-pointer"
            style={{ background: CN.well, color: CN.ink }}
          >
            <X className="w-4 h-4" strokeWidth={2.4} />
          </button>
        </div>

        {/* Scrollable content */}
        <div className="flex-1 overflow-y-auto px-5 pb-3 space-y-2.5">
          {/* Custom name input + suggestions */}
          <div className="rounded-[24px] p-3.5" style={{ background: CN.canvas }}>
            <p className="text-[12px] font-semibold mb-2 px-0.5" style={{ color: CN.secondary, fontFamily: CN.fontBody }}>
              {t("secondary_job_name_label")}
            </p>
            <input
              type="text"
              value={jobName}
              onChange={e => setJobName(e.target.value)}
              placeholder={t("secondary_job_name_ph")}
              className="w-full px-4 py-2.5 rounded-full text-[14px] font-semibold focus:outline-none transition-all"
              style={{ background: CN.surface, color: CN.ink, fontFamily: CN.fontBody }}
            />
            {suggestions.length > 0 && (
              <div className="flex flex-wrap gap-1.5 mt-2.5">
                {suggestions.map(s => (
                  <button
                    key={s}
                    type="button"
                    onClick={() => setJobName(s)}
                    className="px-3 py-1 rounded-full text-[12px] font-bold transition-colors active:scale-95 cursor-pointer"
                    style={{
                      background: jobName === s ? CN.ink : CN.surface,
                      color: jobName === s ? CN.inkInverse : CN.secondary,
                      fontFamily: CN.fontRounded,
                    }}
                  >
                    {s}
                  </button>
                ))}
              </div>
            )}
          </div>

          {/* Price selector row */}
          <div className="flex items-center justify-between gap-2.5 rounded-[20px] px-3.5 py-2.5" style={{ background: CN.canvas }}>
            <span className="text-[12.5px] font-semibold" style={{ color: CN.secondary, fontFamily: CN.fontBody }}>
              {t("price_placeholder")}
            </span>
            <button
              type="button"
              onClick={() => setShowPriceDialog(true)}
              className="flex items-center gap-1.5 px-3.5 py-2 rounded-full text-[12.5px] font-bold tabular-nums active:scale-95 transition-transform cursor-pointer shrink-0"
              style={{
                background: price === null ? CN.accentSoft : CN.ink,
                color: price === null ? CN.accent : CN.inkInverse,
                fontFamily: CN.fontRounded,
              }}
            >
              <IcoDollar className="w-3.5 h-3.5" />
              {price === null ? t("price_placeholder") : `${price} ${t("price_unit")}`}
            </button>
          </div>

          {/* Toolbar: bags badge + split read/reread + column count */}
          <div className="flex items-center justify-between gap-2">
            <div className="flex items-center gap-1.5">
              <span
                className="h-7 px-2.5 rounded-full inline-flex items-center text-[10.5px] font-extrabold tabular-nums whitespace-nowrap"
                style={{
                  background: displayTotalBags > 0 ? CN.accentSoft : CN.well,
                  color: displayTotalBags > 0 ? CN.accent : CN.secondary,
                  fontFamily: CN.fontRounded,
                }}
              >
                {formatBagCount(displayTotalBags)} {t("bao_unit")}
              </span>
              <div
                className="h-7 rounded-full inline-flex items-center overflow-hidden"
                style={{
                  background: CN.well,
                  border: `1px solid ${readNumbersMode || readingScope === "all" ? CN.accent : CN.hairline}`,
                }}
              >
                <button
                  type="button"
                  onClick={() => {
                    const next = !readNumbersMode;
                    setReadNumbersMode(next);
                    if (!next) stopAllReading();
                  }}
                  aria-label={t("read_nums_btn")}
                  className="h-full pl-2 pr-1.5 flex items-center gap-1 text-[10.5px] font-extrabold whitespace-nowrap cursor-pointer"
                  style={{
                    background: readNumbersMode ? CN.accent : "transparent",
                    color: readNumbersMode ? "#FFFFFF" : CN.secondary,
                    fontFamily: CN.fontRounded,
                  }}
                >
                  {readNumbersMode ? <IcoVolumeOn className="w-3.5 h-3.5" /> : <IcoVolumeOff className="w-3.5 h-3.5" />}
                  <span>{t("read_nums_btn")}</span>
                </button>
                <span className="w-px h-4 shrink-0" style={{ background: readNumbersMode && readingScope === "all" ? "rgba(255,255,255,0.35)" : CN.hairline }} />
                <button
                  type="button"
                  onClick={handleToggleRereadAll}
                  className="h-full px-2 flex items-center justify-center cursor-pointer"
                  style={{
                    background: readingScope === "all" ? CN.accent : readNumbersMode ? CN.accentSoft : "transparent",
                    color: readingScope === "all" ? "#FFFFFF" : readNumbersMode ? CN.accent : CN.secondary,
                  }}
                >
                  {readingScope === "all" ? <Square className="w-2.5 h-2.5 fill-current" /> : <RotateCcw className="w-3 h-3" />}
                </button>
              </div>
            </div>
            <span
              className="h-7 px-2 rounded-full inline-flex items-center text-[10.5px] font-bold tabular-nums whitespace-nowrap"
              style={{ background: CN.well, color: CN.secondary, fontFamily: CN.fontRounded }}
            >
              {columns.length} {t("col_label")}
            </span>
          </div>

          {/* Bag preset selector row */}
          <div className="space-y-1">
            <div className="flex items-center justify-between px-1">
              <span className="text-[10.5px] font-bold" style={{ color: CN.secondary, fontFamily: CN.fontRounded }}>
                {t("bag_preset_group_label")}
              </span>
              {readNumbersMode && (
                <span className="inline-flex items-center gap-1 text-[10px] font-bold" style={{ color: CN.accent, fontFamily: CN.fontRounded }}>
                  <IcoVolumeOn className="w-3 h-3" />
                  {t("read_nums_on_hint")}
                </span>
              )}
            </div>
            <div className="inline-flex items-center gap-1 p-1 rounded-full overflow-x-auto max-w-full hide-scrollbar" style={{ background: CN.canvas }}>
              {allBagPresets.map(w => {
                const active = pendingBagWeight === w;
                return (
                  <button
                    key={w}
                    type="button"
                    onClick={() => setPendingBagWeight(prev => prev === w ? null : w)}
                    className="h-[22px] min-w-[26px] px-2 rounded-full text-[11px] font-extrabold tabular-nums transition-transform active:scale-95 cursor-pointer"
                    style={{
                      background: active ? CN.accent : CN.surface,
                      color: active ? "#FFFFFF" : CN.ink,
                      fontFamily: CN.fontRounded,
                    }}
                  >
                    {formatBagCount(w)}
                  </button>
                );
              })}
              <button
                type="button"
                onClick={() => { setNewBagDraft(""); setBagPresetError(null); setShowAddBagDialog(true); }}
                className="w-[22px] h-[22px] rounded-full flex items-center justify-center active:scale-95 cursor-pointer shrink-0"
                style={{ background: CN.surface, color: CN.ink }}
              >
                <Plus className="w-3 h-3" strokeWidth={2.5} />
              </button>
            </div>
          </div>

          {/* Column grid — matched to main Sô̆ mrô Kg pĕ table */}
          <div className="overflow-x-auto hide-scrollbar">
            <div className="flex gap-2 min-w-max items-stretch">
              {columns.map((col, cIdx) => {
                const baseColBags = computedColBags[cIdx] ?? 0;
                const hasPendingInCol = pendingTarget?.col === cIdx && pendingBagWeight !== null;
                const displayBagCount = hasPendingInCol && pendingBagWeight !== null
                  ? Math.round((baseColBags + pendingBagWeight) * 100) / 100
                  : baseColBags;
                const isReadingCol = readingScope === cIdx;
                const isColHeadSpeaking = speakingCellKey === `col-head-${cIdx}`;
                const isColSumSpeaking = speakingCellKey === `col-sum-${cIdx}`;
                return (
                <div key={cIdx} className="w-[96px] shrink-0 rounded-[20px] p-1.5 flex flex-col" style={{ background: CN.canvas }}>
                  <div
                    className="flex items-center gap-1 mb-1.5 pl-2 pr-1 h-7 rounded-[10px]"
                    style={{
                      background: isColHeadSpeaking ? CN.accent : displayBagCount > 0 ? CN.accentSoft : CN.well,
                      color: isColHeadSpeaking ? "#FFFFFF" : displayBagCount > 0 ? CN.accent : CN.secondary,
                      boxShadow: hasPendingInCol ? `inset 0 0 0 1.5px ${CN.accent}` : "none",
                    }}
                  >
                    <span className="flex-1 text-[11px] font-extrabold tabular-nums truncate" style={{ fontFamily: CN.fontRounded }}>
                      {formatBagCount(displayBagCount)} {t("bao_unit")}
                    </span>
                    <button
                      type="button"
                      onClick={() => handleToggleReadColumn(cIdx)}
                      className="w-5 h-5 rounded-[7px] flex items-center justify-center shrink-0 cursor-pointer"
                      style={{
                        background: isReadingCol ? "#FFFFFF" : isColHeadSpeaking ? "rgba(255,255,255,0.22)" : "rgba(0,0,0,0.06)",
                        color: isReadingCol ? CN.accent : isColHeadSpeaking ? "#FFFFFF" : displayBagCount > 0 ? CN.accent : CN.secondary,
                      }}
                    >
                      {isReadingCol ? <Square className="w-2.5 h-2.5 fill-current" /> : <Volume2 className="w-3 h-3" />}
                    </button>
                  </div>
                  <div className="space-y-1">
                    {col.map((val, rIdx) => {
                      const cellKey = `${cIdx}-${rIdx}`;
                      const cellWeight = normalizeBagValue(colCellBags[cIdx]?.[rIdx]) || 1;
                      const isPendingCell = hasPendingInCol && pendingTarget?.row === rIdx;
                      const isSpeakingThis = speakingCellKey === cellKey;
                      const badgeWeight = val > 0 && cellWeight !== 1 ? cellWeight : isPendingCell && pendingBagWeight !== null ? pendingBagWeight : null;
                      return (
                      <div key={`s-${cIdx}-${rIdx}`} className="relative">
                      <input
                        type="text"
                        inputMode="decimal"
                        enterKeyHint="next"
                        autoComplete="off"
                        data-sec-entry-col={cIdx}
                        data-sec-entry-row={rIdx}
                        value={val || ''}
                        onChange={(e) => {
                          const raw = e.target.value;
                          const digits = stripNonDigits(raw);
                          const nextNum = digits ? Number(digits) : 0;
                          updateCell(cIdx, rIdx, nextNum);
                          if (hasCellSeparator(raw)) {
                            flushPendingSpeak(cellKey);
                            focusNextCell({
                              colAttr: "data-sec-entry-col",
                              rowAttr: "data-sec-entry-row",
                              col: cIdx,
                              row: rIdx,
                              rowCount: col.length,
                              colCount: columns.length,
                              onAddColumn: addColumn,
                            });
                          } else if (readNumbersModeRef.current) {
                            scheduleSpeakOnInput(cIdx, rIdx, nextNum);
                          }
                        }}
                        onKeyDown={(e) => {
                          if (isCellAdvanceKey(e.key)) {
                            e.preventDefault();
                            flushPendingSpeak(cellKey);
                            focusNextCell({
                              colAttr: "data-sec-entry-col",
                              rowAttr: "data-sec-entry-row",
                              col: cIdx,
                              row: rIdx,
                              rowCount: col.length,
                              colCount: columns.length,
                              onAddColumn: addColumn,
                            });
                            return;
                          }
                          if (isCellPrevKey(e.key)) {
                            e.preventDefault();
                            flushPendingSpeak(cellKey);
                            focusPrevCell({
                              colAttr: "data-sec-entry-col",
                              rowAttr: "data-sec-entry-row",
                              col: cIdx,
                              row: rIdx,
                              getRowCount: (idx) => columns[idx]?.length ?? 0,
                            });
                            return;
                          }
                          if (e.ctrlKey || e.metaKey || e.altKey) return;
                          if (e.key.length === 1 && !/[0-9]/.test(e.key)) e.preventDefault();
                        }}
                        className="w-full h-9 text-center text-[15px] font-bold tabular-nums rounded-[11px] outline-none transition-all"
                        style={{
                          background: isSpeakingThis ? CN.accentSoft : CN.surface,
                          color: isSpeakingThis ? CN.accent : CN.ink,
                          fontFamily: CN.fontRounded,
                          boxShadow: isSpeakingThis ? `0 0 0 2px ${CN.accent}` : isPendingCell ? `0 0 0 1.5px ${CN.accent}` : "none",
                        }}
                        onFocus={e => {
                          flushPendingSpeak();
                          setFocusedCell({ col: cIdx, row: rIdx });
                          e.target.style.boxShadow = `0 0 0 2px ${isPendingCell || isSpeakingThis ? CN.accent : CN.ink}`;
                        }}
                        onBlur={e => {
                          flushPendingSpeak(cellKey);
                          e.target.style.boxShadow = isSpeakingThis ? `0 0 0 2px ${CN.accent}` : isPendingCell ? `0 0 0 1.5px ${CN.accent}` : "none";
                        }}
                        placeholder="—"
                      />
                      {badgeWeight !== null && (
                        <span
                          className="pointer-events-none absolute top-0.5 right-1 px-1 rounded-full text-[8px] font-black leading-tight tabular-nums"
                          style={{
                            background: isPendingCell ? CN.accent : CN.accentSoft,
                            color: isPendingCell ? "#FFFFFF" : CN.accent,
                            fontFamily: CN.fontRounded,
                          }}
                        >
                          {formatBagCount(badgeWeight)}
                        </span>
                      )}
                      </div>
                      );
                    })}
                  </div>
                  <div
                    className="mt-1.5 pt-1.5 py-0.5 rounded-[8px] text-center text-[12px] font-extrabold tabular-nums"
                    style={{
                      borderTop: `1px solid ${CN.hairline}`,
                      background: isColSumSpeaking ? CN.accentSoft : "transparent",
                      color: isColSumSpeaking ? CN.accent : CN.ink,
                      boxShadow: isColSumSpeaking ? `inset 0 0 0 1.5px ${CN.accent}` : "none",
                      fontFamily: CN.fontRounded,
                    }}
                  >
                    {col.reduce((s, v) => s + (v || 0), 0)}{" "}
                    <span className="text-[10px] font-semibold" style={{ color: isColSumSpeaking ? CN.accent : CN.secondary }}>kg</span>
                  </div>
                </div>
                );
              })}
              <button
                type="button"
                onClick={addColumn}
                className="w-[84px] shrink-0 flex flex-col items-center justify-center gap-1.5 rounded-[20px] px-2 active:scale-95 transition-transform cursor-pointer"
                style={{ border: `2px dashed ${CN.hairline}`, color: CN.secondary, minHeight: "140px" }}
              >
                <div className="w-8 h-8 rounded-full flex items-center justify-center" style={{ background: CN.well, color: CN.ink }}>
                  <Plus className="w-4 h-4" strokeWidth={2.5} />
                </div>
                <span className="text-[11px] font-bold leading-tight text-center" style={{ fontFamily: CN.fontRounded }}>
                  {t("add_col")}
                </span>
              </button>
            </div>
          </div>

          {/* Total + income Ink card + speaker button */}
          <div
            className="px-4 py-3 rounded-[24px] flex items-center justify-between gap-3"
            style={{
              background: CN.cardInkBg,
              color: CN.cardInkFg,
              boxShadow: speakingCellKey === "grand-total" ? `0 0 0 2.5px ${CN.accent}` : "none",
            }}
          >
            <div className="min-w-0">
              <div className="flex items-center gap-1.5 flex-wrap">
                <p className="text-[12px] font-semibold" style={{ color: CN.cardInkMuted, fontFamily: CN.fontBody }}>
                  {t("secondary_job_total")}
                </p>
                {totalBags > 0 && (
                  <span
                    className="inline-flex items-center gap-1 px-2 py-0.5 rounded-full text-[10.5px] font-extrabold tabular-nums"
                    style={{ background: "rgba(255,255,255,0.12)", color: CN.cardInkFg, fontFamily: CN.fontRounded }}
                  >
                    <span className="w-1.5 h-1.5 rounded-full" style={{ background: CN.accent }} />
                    {formatBagCount(totalBags)} {t("bao_unit")}
                  </span>
                )}
              </div>
              {price !== null && totalKg > 0 && (
                <p className="text-[13px] font-bold tabular-nums mt-0.5" style={{ color: CN.accent, fontFamily: CN.fontRounded }}>
                  = {income.toLocaleString("vi-VN")} đ
                </p>
              )}
            </div>
            <div className="flex items-center gap-2.5 shrink-0">
              <p className="text-[24px] font-extrabold tabular-nums leading-none" style={{ fontFamily: CN.fontRounded }}>
                {totalKg} <span className="text-[13px] font-bold" style={{ color: CN.cardInkMuted }}>kg</span>
              </p>
              <button
                type="button"
                onClick={handleSpeakTotal}
                className="w-9 h-9 rounded-full flex items-center justify-center active:scale-95 transition-transform cursor-pointer"
                style={{
                  background: speakingCellKey === "grand-total" ? CN.accent : totalKg > 0 ? "rgba(255,255,255,0.14)" : "rgba(255,255,255,0.06)",
                  color: speakingCellKey === "grand-total" ? "#FFFFFF" : totalKg > 0 ? CN.cardInkFg : "rgba(255,255,255,0.45)",
                }}
              >
                {speakingCellKey === "grand-total" ? <Square className="w-3 h-3 fill-current" /> : <IcoVolumeOn className="w-4 h-4" />}
              </button>
            </div>
          </div>
        </div>

        {/* Action footer */}
        <div className="px-5 pt-2.5 pb-8 shrink-0 flex gap-2" style={{ background: CN.surface }}>
          <button
            type="button"
            onClick={handleSave}
            disabled={!selJobType}
            className="flex-1 h-12 rounded-full disabled:opacity-40 font-extrabold text-[15px] active:scale-[0.97] transition-transform cursor-pointer"
            style={{ background: CN.accent, color: "#FFFFFF", fontFamily: CN.fontRounded }}
          >
            {t("secondary_job_save")}
          </button>
        </div>

        {/* Nested Price Dialog */}
        <AnimatePresence>
          {showPriceDialog && (
            <PriceDialog prices={priceOptions} selected={price} onSelect={setPrice}
              onClose={() => setShowPriceDialog(false)} t={t} jobType={selJobType ?? "custom"} />
          )}
        </AnimatePresence>

        {/* Nested Add Bag Preset Dialog */}
        <AnimatePresence>
          {showAddBagDialog && (
            <div className="fixed inset-0 flex items-center justify-center px-6" style={{ zIndex: 10002, background: "rgba(21,23,28,0.38)" }} onClick={() => setShowAddBagDialog(false)}>
              <div className="w-full max-w-sm rounded-[30px] p-6 space-y-4" style={{ background: CN.surface, boxShadow: CN.dockShadow }} onClick={e => e.stopPropagation()}>
                <div className="flex items-center justify-between">
                  <h4 className="text-[18px] font-extrabold" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>{t("custom_bag_dialog_title")}</h4>
                  <button type="button" onClick={() => setShowAddBagDialog(false)} className="w-8 h-8 rounded-full flex items-center justify-center cursor-pointer" style={{ background: CN.well, color: CN.ink }}>
                    <IcoClose className="w-3.5 h-3.5" />
                  </button>
                </div>
                <div>
                  <input
                    type="text"
                    inputMode="decimal"
                    value={newBagDraft}
                    onChange={e => { setNewBagDraft(e.target.value); if (bagPresetError) setBagPresetError(null); }}
                    onKeyDown={e => { if (e.key === "Enter") handleAddBagPreset(); }}
                    placeholder={t("custom_bag_example_hint")}
                    className="w-full h-12 px-4 rounded-[16px] text-[16px] font-bold tabular-nums outline-none"
                    style={{ background: CN.well, color: CN.ink, border: bagPresetError ? `1.5px solid ${CN.accent}` : "none", fontFamily: CN.fontRounded }}
                  />
                  {bagPresetError && <p className="mt-2 ml-1 text-[12px] font-semibold" style={{ color: CN.accent }}>{bagPresetError}</p>}
                </div>
                <div className="flex gap-2.5">
                  <button type="button" onClick={() => setShowAddBagDialog(false)} className="flex-1 h-11 rounded-full text-[14px] font-bold cursor-pointer" style={{ background: CN.well, color: CN.ink, fontFamily: CN.fontRounded }}>{t("cancel_btn")}</button>
                  <button type="button" onClick={handleAddBagPreset} className="flex-1 h-11 rounded-full text-[14px] font-bold text-white cursor-pointer" style={{ background: CN.accent, fontFamily: CN.fontRounded }}>{t("add_btn")}</button>
                </div>
                {customBagPresets.length > 0 && (
                  <div className="pt-3 space-y-2" style={{ borderTop: `1px solid ${CN.hairline}` }}>
                    <p className="text-[12px] font-bold" style={{ color: CN.secondary, fontFamily: CN.fontRounded }}>Mức đã thêm</p>
                    <div className="flex flex-wrap gap-2">
                      {customBagPresets.map(val => (
                        <span key={val} className="h-8 pl-3 pr-1.5 rounded-full inline-flex items-center gap-1.5 text-[12px] font-extrabold" style={{ background: CN.well, color: CN.ink, fontFamily: CN.fontRounded }}>
                          {formatBagCount(val)} {t("bao_unit")}
                          <button type="button" onClick={() => handleRemoveBagPreset(val)} className="w-5 h-5 rounded-full flex items-center justify-center cursor-pointer" style={{ background: CN.accentSoft, color: CN.accent }}>
                            <IcoXoa className="w-3 h-3" />
                          </button>
                        </span>
                      ))}
                    </div>
                  </div>
                )}
              </div>
            </div>
          )}
        </AnimatePresence>
      </motion.div>

      <AnimatePresence>
        {validationMsg && <ValidationToast message={validationMsg} onDismiss={() => setValidationMsg(null)} />}
      </AnimatePresence>
    </>,
    document.body
  );
}

function ValidationToast({ message, onDismiss }: { message: string; onDismiss: () => void }) {
  useEffect(() => {
    const timer = setTimeout(onDismiss, 2500);
    return () => clearTimeout(timer);
  }, [message, onDismiss]);
  return (
    <motion.div
      initial={{ opacity: 0, y: 20 }}
      animate={{ opacity: 1, y: 0 }}
      exit={{ opacity: 0, y: 20 }}
      className="fixed left-1/2 -translate-x-1/2 z-[9990] max-w-[92vw] px-5 py-2.5 rounded-full text-[13px] font-bold flex items-center gap-2 text-center pointer-events-none"
      style={{ bottom: "calc(max(14px, var(--safe-bottom, 0px)) + 142px)", background: CN.cardInkBg, color: CN.cardInkFg, boxShadow: CN.dockShadow, fontFamily: CN.fontRounded }}
    >
      <IcoAlertCircle className="w-4 h-4 shrink-0" style={{ color: CN.accent }} />
      <span>{message}</span>
    </motion.div>
  );
}


function HaiKhoanPage({ onToggleMode, haiMode }: { onToggleMode?: () => void; haiMode?: "khoan" | "ngay" }) {
  const { workerId, setWorkerId, gardenOwnerId, setGardenOwnerId, selectedDate, setSelectedDate, jobType, setJobType, selectedPrice, setSelectedPrice } = useAppState();
  const queryClient = useQueryClient();
  const t = useT();
  const { preset } = useUITheme();
  const [showDatePicker, setShowDatePicker] = useState(false);
  const isCustomJob = jobType !== null && jobType !== "hai_ca_phe" && jobType !== "hai_tieu" && jobType !== "lam_cong";

  // Custom job calc type — derived directly from jobType each render so switching
  // jobs or changing calc type is always reflected immediately (no stale state).
  const [_calcTypeVersion, setCalcTypeVersion] = useState(0);
  const calcType: KhoanCalcType | null = useMemo(
    () => isCustomJob && jobType ? getCustomJobCalcType(jobType) : null,
    // eslint-disable-next-line react-hooks/exhaustive-deps
    [jobType, isCustomJob, _calcTypeVersion]
  );

  const { upsertRecord, snapshotLegacyRecordPrices, setDayCoopWorkers } = useLocalData();
  const { data: workers, isFetched: workersFetched } = useGetWorkers();
  const { data: gardenOwners, isFetched: gardensFetched } = useGetGardenOwners();

  const activeWorker = (workers as any[])?.find((w: any) => w.id === workerId);
  const activeGarden = (gardenOwners as any[])?.find((g: any) => g.id === gardenOwnerId);

  const { data: allWorkerRecords } = useGetRecords(
    { workerId: workerId ?? undefined },
    { query: { enabled: !!workerId } as any }
  );

  const { data: records, isLoading } = useGetRecords(
    {
      workerId: workerId ?? undefined,
      gardenOwnerId: gardenOwnerId ?? undefined,
      jobType: jobType ?? undefined,
      calcType: isCustomJob ? calcType : undefined,
    },
    // eslint-disable-next-line @typescript-eslint/no-explicit-any
    { query: { enabled: !!workerId && !!gardenOwnerId } as any }
  );

  const todayRecord = records?.find(r => r.date === selectedDate);
  const [columns, setColumns] = useState<number[][]>([[0,0,0,0,0]]);
  const [colBags, setColBags] = useState<number[]>([0]);
  const [colCellBags, setColCellBags] = useState<number[][]>([[1,1,1,1,1]]);
  const [pendingBagWeight, setPendingBagWeight] = useState<number | null>(null);
  const [customBagPresets, setCustomBagPresets] = useState<number[]>(loadCustomBagPresets);
  const [showAddBagDialog, setShowAddBagDialog] = useState(false);
  const [newBagDraft, setNewBagDraft] = useState("");
  const [bagPresetError, setBagPresetError] = useState<string | null>(null);
  const allBagPresets = useMemo(
    () => [...DEFAULT_BAG_PRESETS, ...customBagPresets],
    [customBagPresets]
  );
  const [focusedCell, setFocusedCell] = useState<{ c: number; r: number } | null>(null);
  const [showPriceDialog, setShowPriceDialog] = useState(false);
  const [showJobDialog, setShowJobDialog] = useState(false);
  const [showIncome, setShowIncome] = useState(false);
  const [divideBy, setDivideBy] = useState<number | null>(null);
  const [showCustomDivide, setShowCustomDivide] = useState(false);
  const [customDivideInput, setCustomDivideInput] = useState("");
  const [validationMsg, setValidationMsg] = useState<string | null>(null);

  // Advanced menu
  const [showAdvMenu, setShowAdvMenu] = useState(false);
  const [readNumbersMode, setReadNumbersMode] = useState(false);
  const [showTodayAudioSettings, setShowTodayAudioSettings] = useState(false);
  const [todaySpeechRate, setTodaySpeechRate] = useState<number>(() => loadSpeechRate("today"));
  const [speakingCellKey, setSpeakingCellKey] = useState<string | null>(null);
  const [readingScope, setReadingScope] = useState<null | "all" | number | "swipe">(null);
  const [swipeHighlightKeys, setSwipeHighlightKeys] = useState<Set<string>>(() => new Set());
  const speakFlashTimerRef = useRef<number | null>(null);
  const speakDebounceTimerRef = useRef<number | null>(null);
  const pendingSpeakCellRef = useRef<{ key: string; value: number } | null>(null);
  const stopSeqRef = useRef<(() => void) | null>(null);
  const columnsRef = useRef(columns);
  columnsRef.current = columns;
  const colCellBagsRef = useRef(colCellBags);
  colCellBagsRef.current = colCellBags;
  const todaySpeechRateRef = useRef(todaySpeechRate);
  todaySpeechRateRef.current = todaySpeechRate;
  const readNumbersModeRef = useRef(readNumbersMode);
  readNumbersModeRef.current = readNumbersMode;

  const activePointerIdRef = useRef<number | null>(null);
  const swipeStartRef = useRef<{ x: number; y: number } | null>(null);
  const swipeDraggedRef = useRef(false);
  const swipeVisitedKeysRef = useRef<Set<string>>(new Set());
  const swipeVisitedItemsRef = useRef<SpeechSequenceItem[]>([]);

  useEffect(() => {
    const onRateChange = (e: Event) => {
      const detail = (e as CustomEvent<{ scope?: string; rate?: number }>).detail;
      if (detail?.scope !== "today") return;
      if (typeof detail?.rate === "number") setTodaySpeechRate(detail.rate);
    };
    window.addEventListener(SPEECH_SETTINGS_EVENT, onRateChange);
    return () => window.removeEventListener(SPEECH_SETTINGS_EVENT, onRateChange);
  }, []);

  const clearPendingSpeak = useCallback(() => {
    if (speakDebounceTimerRef.current !== null) {
      window.clearTimeout(speakDebounceTimerRef.current);
      speakDebounceTimerRef.current = null;
    }
    pendingSpeakCellRef.current = null;
  }, []);

  const stopAllReading = useCallback(() => {
    clearPendingSpeak();
    if (speakFlashTimerRef.current !== null) {
      window.clearTimeout(speakFlashTimerRef.current);
      speakFlashTimerRef.current = null;
    }
    if (stopSeqRef.current) {
      const stopFn = stopSeqRef.current;
      stopSeqRef.current = null;
      stopFn();
    } else {
      stopSpeaking();
    }
    setReadingScope(null);
    setSpeakingCellKey(null);
    setSwipeHighlightKeys(prev => (prev.size === 0 ? prev : new Set()));
  }, [clearPendingSpeak]);

  useEffect(() => {
    return () => {
      if (speakFlashTimerRef.current !== null) {
        window.clearTimeout(speakFlashTimerRef.current);
      }
      if (stopSeqRef.current) {
        stopSeqRef.current();
        stopSeqRef.current = null;
      }
      clearPendingSpeak();
      stopSpeaking();
    };
  }, [clearPendingSpeak]);

  const flashSpeakingKey = useCallback((key: string, durationMs = 750) => {
    setSpeakingCellKey(key);
    if (speakFlashTimerRef.current !== null) {
      window.clearTimeout(speakFlashTimerRef.current);
    }
    speakFlashTimerRef.current = window.setTimeout(() => {
      setSpeakingCellKey(prev => (prev === key ? null : prev));
    }, durationMs);
  }, []);

  const speakValueNow = useCallback((key: string, val: number) => {
    if (!val || val <= 0) return;
    if (stopSeqRef.current) {
      stopSeqRef.current();
      stopSeqRef.current = null;
    }
    setReadingScope(null);
    setSwipeHighlightKeys(prev => (prev.size === 0 ? prev : new Set()));
    flashSpeakingKey(key, 1100);
    speakSingle(formatNumberForSpeech(val), todaySpeechRateRef.current, () => {
      setSpeakingCellKey(prev => (prev === key ? null : prev));
    });
  }, [flashSpeakingKey]);

  const buildColumnSpeechItems = useCallback((cIdx: number, includeHeader = true): SpeechSequenceItem[] => {
    const col = columnsRef.current[cIdx];
    if (!col) return [];
    const nonZeroCells: Array<{ rIdx: number; val: number }> = [];
    col.forEach((val, rIdx) => {
      if (val && val > 0) nonZeroCells.push({ rIdx, val });
    });
    if (nonZeroCells.length === 0) return [];
    const items: SpeechSequenceItem[] = [];
    if (includeHeader) {
      items.push({
        text: `${translations.vi.read_col_word} ${cIdx + 1}`,
        key: `col-head-${cIdx}`,
        pauseMs: 220,
      });
    }
    for (const { rIdx, val } of nonZeroCells) {
      items.push({
        text: formatNumberForSpeech(val),
        key: `${cIdx}-${rIdx}`,
        pauseMs: 160,
      });
    }
    const colSum = nonZeroCells.reduce((s, item) => s + item.val, 0);
    items.push({
      text: `${translations.vi.read_equals_word} ${formatNumberForSpeech(colSum)}`,
      key: `col-sum-${cIdx}`,
      pauseMs: 260,
    });
    return items;
  }, []);

  const runSpeechSequence = useCallback((
    items: SpeechSequenceItem[],
    scope: "all" | number | "swipe",
    keepHighlights?: Set<string>
  ) => {
    stopAllReading();
    if (items.length === 0) return;
    setReadingScope(scope);
    if (keepHighlights && keepHighlights.size > 0) {
      setSwipeHighlightKeys(new Set(keepHighlights));
    }
    stopSeqRef.current = speakSequence(items, {
      rate: todaySpeechRateRef.current,
      onItem: (key) => {
        setSpeakingCellKey(key);
      },
      onDone: () => {
        stopSeqRef.current = null;
        setReadingScope(null);
        setSpeakingCellKey(null);
        setSwipeHighlightKeys(prev => (prev.size === 0 ? prev : new Set()));
      },
    });
  }, [stopAllReading]);

  const handleToggleReadColumn = useCallback((cIdx: number) => {
    if (readingScope === cIdx) {
      stopAllReading();
      return;
    }
    if (!isSpeechSupported()) {
      setValidationMsg(t("read_unsupported"));
      return;
    }
    const items = buildColumnSpeechItems(cIdx, true);
    if (items.length === 0) {
      setValidationMsg(t("read_col_empty"));
      return;
    }
    runSpeechSequence(items, cIdx);
  }, [buildColumnSpeechItems, readingScope, runSpeechSequence, stopAllReading, t]);

  const handleToggleRereadAll = useCallback(() => {
    if (readingScope === "all") {
      stopAllReading();
      return;
    }
    if (!isSpeechSupported()) {
      setValidationMsg(t("read_unsupported"));
      return;
    }
    const cols = columnsRef.current;
    const nonEmptyCount = cols.filter(col => col.some(v => v > 0)).length;
    if (nonEmptyCount === 0) {
      setValidationMsg(t("read_no_nums"));
      return;
    }
    const hasMultiple = nonEmptyCount > 1;
    const items: SpeechSequenceItem[] = [];
    let grandTotalKg = 0;
    cols.forEach((col, cIdx) => {
      const colItems = buildColumnSpeechItems(cIdx, hasMultiple);
      if (colItems.length > 0) {
        items.push(...colItems);
        grandTotalKg += col.reduce((s, v) => s + (v > 0 ? v : 0), 0);
      }
    });
    if (hasMultiple) {
      const totalBags = computeTotalBags(computeColBagsFromCells(cols, colCellBagsRef.current));
      const bagPart = totalBags > 0 ? `, ${formatNumberForSpeech(totalBags)} ${translations.vi.bao_unit}` : "";
      items.push({
        text: `${translations.vi.read_total_word} ${formatNumberForSpeech(grandTotalKg)} ki lô gam${bagPart}`,
        key: "grand-total",
        pauseMs: 200,
      });
    }
    runSpeechSequence(items, "all");
  }, [buildColumnSpeechItems, readingScope, runSpeechSequence, stopAllReading, t]);

  const getCellAtPoint = useCallback((clientX: number, clientY: number) => {
    const el = document.elementFromPoint(clientX, clientY)?.closest<HTMLElement>("[data-col][data-row]");
    if (!el) return null;
    const c = Number(el.getAttribute("data-col"));
    const r = Number(el.getAttribute("data-row"));
    if (!Number.isInteger(c) || !Number.isInteger(r)) return null;
    const val = columnsRef.current[c]?.[r] ?? 0;
    return { c, r, key: `${c}-${r}`, val };
  }, []);

  const recordSwipeCell = useCallback((clientX: number, clientY: number) => {
    const cell = getCellAtPoint(clientX, clientY);
    if (!cell || !cell.val || cell.val <= 0) return;
    if (swipeVisitedKeysRef.current.has(cell.key)) return;
    swipeVisitedKeysRef.current.add(cell.key);
    swipeVisitedItemsRef.current.push({
      text: formatNumberForSpeech(cell.val),
      key: cell.key,
      pauseMs: 160,
    });
    setSwipeHighlightKeys(new Set(swipeVisitedKeysRef.current));
  }, [getCellAtPoint]);

  const finishSwipeRead = useCallback(() => {
    if (activePointerIdRef.current === null) return;
    activePointerIdRef.current = null;
    swipeStartRef.current = null;
    const wasDragged = swipeDraggedRef.current;
    swipeDraggedRef.current = false;
    const collected = swipeVisitedItemsRef.current;
    const collectedKeys = new Set(swipeVisitedKeysRef.current);
    swipeVisitedItemsRef.current = [];
    swipeVisitedKeysRef.current = new Set();

    if (!readNumbersModeRef.current || collected.length === 0) {
      setSwipeHighlightKeys(prev => (prev.size === 0 ? prev : new Set()));
      return;
    }
    if (!isSpeechSupported()) {
      setSwipeHighlightKeys(prev => (prev.size === 0 ? prev : new Set()));
      setValidationMsg(t("read_unsupported"));
      return;
    }
    if (collected.length === 1 && !wasDragged) {
      const only = collected[0];
      if (only.key) {
        const [cStr, rStr] = only.key.split("-");
        const val = columnsRef.current[Number(cStr)]?.[Number(rStr)] ?? 0;
        if (val > 0) {
          speakValueNow(only.key, val);
          return;
        }
      }
    }
    runSpeechSequence(collected, "swipe", collectedKeys);
  }, [runSpeechSequence, speakValueNow, t]);

  useEffect(() => {
    const onWinPointerUp = (e: PointerEvent) => {
      if (activePointerIdRef.current !== null && e.pointerId === activePointerIdRef.current) {
        finishSwipeRead();
      }
    };
    window.addEventListener("pointerup", onWinPointerUp);
    window.addEventListener("pointercancel", onWinPointerUp);
    return () => {
      window.removeEventListener("pointerup", onWinPointerUp);
      window.removeEventListener("pointercancel", onWinPointerUp);
    };
  }, [finishSwipeRead]);

  const handleCellGridPointerDown = useCallback((e: React.PointerEvent<HTMLDivElement>) => {
    if (!readNumbersModeRef.current) return;
    if (e.pointerType === "mouse" && e.button !== 0) return;
    const cell = getCellAtPoint(e.clientX, e.clientY);
    if (!cell) return;
    activePointerIdRef.current = e.pointerId;
    swipeStartRef.current = { x: e.clientX, y: e.clientY };
    swipeDraggedRef.current = false;
    swipeVisitedKeysRef.current = new Set();
    swipeVisitedItemsRef.current = [];
    if (cell.val > 0) {
      swipeVisitedKeysRef.current.add(cell.key);
      swipeVisitedItemsRef.current.push({
        text: formatNumberForSpeech(cell.val),
        key: cell.key,
        pauseMs: 160,
      });
      setSwipeHighlightKeys(new Set(swipeVisitedKeysRef.current));
    } else {
      setSwipeHighlightKeys(prev => (prev.size === 0 ? prev : new Set()));
    }
  }, [getCellAtPoint]);

  const handleCellGridPointerMove = useCallback((e: React.PointerEvent<HTMLDivElement>) => {
    if (activePointerIdRef.current === null || e.pointerId !== activePointerIdRef.current) return;
    if (!readNumbersModeRef.current) return;
    const start = swipeStartRef.current;
    if (start && !swipeDraggedRef.current && Math.hypot(e.clientX - start.x, e.clientY - start.y) > 10) {
      swipeDraggedRef.current = true;
      if (stopSeqRef.current) {
        stopSeqRef.current();
        stopSeqRef.current = null;
        setReadingScope(null);
        setSpeakingCellKey(null);
      }
      const activeEl = document.activeElement as HTMLElement | null;
      if (activeEl && activeEl.hasAttribute("data-col")) {
        activeEl.blur();
      }
    }
    if (swipeDraggedRef.current) {
      recordSwipeCell(e.clientX, e.clientY);
    }
  }, [recordSwipeCell]);

  const handleChangeTodaySpeechRate = useCallback((next: number) => {
    const saved = saveSpeechRate(next, "today");
    setTodaySpeechRate(saved);
  }, []);

  const handleTestTodaySpeechRate = useCallback(() => {
    if (!isSpeechSupported()) {
      setValidationMsg(t("read_unsupported"));
      return;
    }
    stopAllReading();
    speakSingle(translations.vi.audio_test_phrase, todaySpeechRate);
  }, [stopAllReading, t, todaySpeechRate]);

  const flushPendingSpeak = useCallback((onlyKey?: string) => {
    const pending = pendingSpeakCellRef.current;
    if (!pending) return;
    if (onlyKey && pending.key !== onlyKey) return;
    clearPendingSpeak();
    if (readNumbersMode && pending.value > 0) {
      speakValueNow(pending.key, pending.value);
    }
  }, [clearPendingSpeak, readNumbersMode, speakValueNow]);

  const scheduleSpeakOnInput = useCallback((cIdx: number, rIdx: number, val: number) => {
    if (!readNumbersMode) return;
    const key = `${cIdx}-${rIdx}`;
    clearPendingSpeak();
    if (!val || val <= 0) return;
    pendingSpeakCellRef.current = { key, value: val };
    speakDebounceTimerRef.current = window.setTimeout(() => {
      const current = pendingSpeakCellRef.current;
      clearPendingSpeak();
      if (current && current.key === key && current.value > 0) {
        speakValueNow(key, current.value);
      }
    }, 450);
  }, [clearPendingSpeak, readNumbersMode, speakValueNow]);

  const handleToggleReadNumbers = useCallback(() => {
    if (!readNumbersMode && !isSpeechSupported()) {
      setValidationMsg(t("read_unsupported"));
      return;
    }
    setReadNumbersMode(prev => {
      const next = !prev;
      if (!next) {
        stopAllReading();
      }
      return next;
    });
  }, [readNumbersMode, stopAllReading, t]);
  const [showCalcTypeDialog, setShowCalcTypeDialog] = useState(false);
  const [holeCount, setHoleCount] = useState(0);
  const [pricePerHole, setPricePerHole] = useState(0);
  const [areaValue, setAreaValue] = useState(0);
  const [areaUnit, setAreaUnit] = useState<"met" | "sao" | "hecta">("sao");
  const [pricePerArea, setPricePerArea] = useState(0);
  const [workerCount, setWorkerCount] = useState(1);
  const [hoWorkerIds, setHoWorkerIds] = useState<number[]>([]);
  const [lamChung, setLamChung] = useState(false);

  // Secondary job (Việc phụ)
  const [showSecondaryDialog, setShowSecondaryDialog] = useState(false);
  const [secondaryJobData, setSecondaryJobData] = useState<SecondaryJobData | null>(null);
  const [secNameInput, setSecNameInput] = useState("");
  const [showSecSuggestions, setShowSecSuggestions] = useState(false);
  const secNameRef = useRef<HTMLInputElement>(null);

  const DEFAULT_SEC_SUGGESTIONS = ["Làm cỏ", "Tưới cây", "Bón phân", "Phun thuốc", "Cưa nhánh", "Gom cành", "Đào hố", "Trồng cây"];

  const secSuggestions = useMemo(() => {
    const saved = getSecJobNameSuggestions();
    const all = [...new Set([...saved, ...DEFAULT_SEC_SUGGESTIONS])];
    const q = secNameInput.trim().toLowerCase();
    return q ? all.filter(s => s.toLowerCase().includes(q) && s.toLowerCase() !== q) : all;
  }, [secNameInput]);

  useEffect(() => {
    if (workerId && gardenOwnerId && jobType) {
      const data = getSecondaryJob(workerId, gardenOwnerId, selectedDate, jobType);
      setSecondaryJobData(data);
      setSecNameInput(data?.name ?? "");
    } else {
      setSecondaryJobData(null);
      setSecNameInput("");
    }
    setShowSecSuggestions(false);
  }, [workerId, gardenOwnerId, selectedDate, jobType]);

  // calcType is now derived via useMemo (see declaration above) — no sync effect needed.

  // For bao/san_luong_kg modes: restore session (workers + làm chung + count) like tính hố.
  // Each worker-group key is independent, so tapping a different chip shows different data.
  useEffect(() => {
    if (!isCustomJob || !jobType || calcType === "ho" || calcType === "sao_hecta" || !calcType) return;
    const session = loadHoSession(jobType, selectedDate, calcType);
    const savedLc = loadLamChung(jobType, selectedDate, calcType);

    // 3-tier lamChung restore (same pattern as tính hố)
    let lc = false;
    if (savedLc !== null) {
      lc = savedLc;
    } else if ((session.workerIds ?? []).length > 0 && session.gardenId) {
      const extra = loadKhoanExtra(jobType, (session.workerIds ?? [])[0], session.gardenId, selectedDate, calcType);
      lc = extra.lamChung ?? false;
    }

    // Restore the worker group: full group if làm chung, else just the first worker
    const sessionIds = (session.workerIds ?? []).filter(Boolean);
    const ids = (lc && sessionIds.length > 1)
      ? sessionIds
      : sessionIds.length > 0 ? [sessionIds[0]] : workerId ? [workerId] : [];

    setHoWorkerIds(ids);
    if (ids.length > 0) { setWorkerId(ids[0]); setWorkerCount(ids.length); }
    if (session.gardenId) setGardenOwnerId(session.gardenId);
    setLamChung(lc);

    // Load the count data keyed by the worker group (same mechanism as tính hố)
    if (ids.length > 0) {
      const c = loadHoCount(jobType, selectedDate, ids, calcType);
      setHoleCount(c.holeCount ?? 0);
      setPricePerHole(c.pricePerHole ?? 0);
    }
  // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [isCustomJob, jobType, calcType, selectedDate]);

  // Sync global workerId → hoWorkerIds for bao/san_luong_kg when the top-level
  // worker dropdown changes. The session restore above sets both hoWorkerIds[0]
  // and workerId to the same value, so the guard below prevents a circular loop.
  useEffect(() => {
    if (!isCustomJob || !jobType || (calcType !== "bao" && calcType !== "san_luong_kg")) return;
    if (!workerId) return;
    if (hoWorkerIds[0] === workerId) return; // already in sync (or triggered by session restore)

    // If lamChung is ON and the saved session already contains this worker in a
    // multi-worker group, the session restore will (or already did) set the full
    // group — do not collapse it to a single worker here.
    const savedLc = loadLamChung(jobType, selectedDate, calcType);
    const savedSession = loadHoSession(jobType, selectedDate, calcType);
    const sessionIds = (savedSession.workerIds ?? []).filter(Boolean);
    if (savedLc && sessionIds.length > 1 && sessionIds.includes(workerId)) return;

    const newIds = [workerId];
    setHoWorkerIds(newIds);
    setWorkerCount(1);
    const c = loadHoCount(jobType, selectedDate, newIds, calcType);
    setHoleCount(c.holeCount ?? 0);
    setPricePerHole(c.pricePerHole ?? 0);
    // Re-read lamChung from localStorage so this sync never clobbers the saved toggle state
    if (savedLc !== null) setLamChung(savedLc);
    didHoEdit.current = false;
    saveHoSession(jobType, selectedDate, { workerIds: newIds, gardenId: gardenOwnerId ?? undefined }, calcType);
  // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [workerId]);

  // Load ho data (tính hố mode — worker + garden stored inline, no global IDs needed as key)
  useEffect(() => {
    if (!isCustomJob || !jobType || calcType !== "ho") return;
    const session = loadHoSession(jobType, selectedDate, calcType);
    const ids = session.workerIds ?? [];
    setHoWorkerIds(ids);
    if (ids.length > 0) { setWorkerId(ids[0]); setWorkerCount(ids.length); }
    else { setHoWorkerIds([]); }
    if (session.gardenId) setGardenOwnerId(session.gardenId);
    const count = loadHoCount(jobType, selectedDate, ids, calcType);
    setHoleCount(count.holeCount ?? 0);
    setPricePerHole(count.pricePerHole ?? 0);
    const savedLc = loadLamChung(jobType, selectedDate, calcType);
    if (savedLc !== null) {
      setLamChung(savedLc);
    } else if (ids.length > 0 && session.gardenId) {
      const extra = loadKhoanExtra(jobType, ids[0], session.gardenId, selectedDate, calcType);
      setLamChung(extra.lamChung ?? false);
    } else {
      setLamChung(false);
    }
    // Only restore khoan_extra cache — do NOT create DB records here to avoid duplicates on mount.
    // The auto-save useEffect handles DB writes when the user actually edits data.
    if (ids.length > 0 && session.gardenId && (count.holeCount ?? 0) > 0) {
      saveKhoanExtra(jobType!, ids[0], session.gardenId, selectedDate, { holeCount: count.holeCount ?? 0, pricePerHole: count.pricePerHole ?? 0, workerCount: ids.length || 1 }, calcType);
    }
  // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [isCustomJob, jobType, calcType, selectedDate]);

  // Load extra data (holes / area) from localStorage — sao_hecta & kg modes only
  // (bao and san_luong_kg are handled above via session restore like tính hố)
  useEffect(() => {
    if (!isCustomJob || !jobType || calcType === "ho" || calcType === "bao" || calcType === "san_luong_kg" || !workerId || !gardenOwnerId) return;
    const extra = loadKhoanExtra(jobType, workerId, gardenOwnerId, selectedDate, calcType);
    setHoleCount(extra.holeCount ?? 0);
    setPricePerHole(extra.pricePerHole ?? 0);
    setAreaValue(extra.areaValue ?? 0);
    setPricePerArea(extra.pricePerArea ?? 0);
    setWorkerCount(extra.workerCount ?? 1);
  }, [isCustomJob, jobType, calcType, workerId, gardenOwnerId, selectedDate]);

  const handleSecNameBlur = () => {
    setTimeout(() => setShowSecSuggestions(false), 150);
    if (!workerId || !gardenOwnerId || !jobType || !secondaryJobData) return;
    const trimmed = secNameInput.trim();
    const updated: SecondaryJobData = { ...secondaryJobData, name: trimmed || undefined };
    setSecondaryJob(workerId, gardenOwnerId, selectedDate, jobType, updated);
    setSecondaryJobData(updated);
    if (trimmed) saveSecJobNameSuggestion(trimmed);
  };

  const pickSecSuggestion = (name: string) => {
    setSecNameInput(name);
    setShowSecSuggestions(false);
    if (!workerId || !gardenOwnerId || !jobType || !secondaryJobData) return;
    const updated: SecondaryJobData = { ...secondaryJobData, name };
    setSecondaryJob(workerId, gardenOwnerId, selectedDate, jobType, updated);
    setSecondaryJobData(updated);
    saveSecJobNameSuggestion(name);
  };

  // Column delete
  const [colToDelete, setColToDelete] = useState<number | null>(null);
  const [showDeleteColConfirm, setShowDeleteColConfirm] = useState(false);
  const [showEraseConfirm, setShowEraseConfirm] = useState(false);
  const [dupWarn, setDupWarn] = useState<{ dateStr: string; jobLabel: string; pendingFn: () => void } | null>(null);
  const colPressTimer = useRef<ReturnType<typeof setTimeout> | null>(null);
  const colLongPressCol = useRef<number | null>(null);

  const createMutation = useCreateRecord();
  const updateMutation = useUpdateRecord();
  const deleteMutation = useDeleteRecord();
  const pendingNewCol = useRef<number | null>(null);
  const autoSaveTimer = useRef<ReturnType<typeof setTimeout> | null>(null);
  const didUserEdit = useRef(false);
  const didSaoEdit = useRef(false);
  const didHoEdit = useRef(false);
  const hoLastTap = useRef<{ id: number; time: number } | null>(null);
  const [hoToast, setHoToast] = useState<string | null>(null);
  const [autoSaveStatus, setAutoSaveStatus] = useState<"idle" | "saving" | "saved">("idle");
  const latestSaveParams = useRef({ workerId, gardenOwnerId, selectedDate, jobType, calcType, todayRecord: undefined as typeof todayRecord, columns, colBags, colCellBags, pricePerKg: null as number | null, allWorkerRecords: undefined as any[] | undefined });
  const latestSaoParams = useRef({ workerId, gardenOwnerId, selectedDate, jobType, calcType, todayRecord: undefined as typeof todayRecord, areaValue, areaUnit, pricePerArea, workerCount, allWorkerRecords: undefined as any[] | undefined });
  const latestHoParams = useRef({ workerId, gardenOwnerId, selectedDate, jobType, calcType, todayRecord: undefined as typeof todayRecord, holeCount, pricePerHole, workerCount, hoWorkerIds, lamChung: false, allWorkerRecords: undefined as any[] | undefined });

  const customJobsList = getCustomJobList();
  const ALL_JOB_TYPES = [
    { key: "hai_ca_phe", label: t("job_hai_ca_phe") },
    { key: "hai_tieu",   label: t("job_hai_tieu") },
    ...customJobsList.map(j => ({ key: j.key, label: j.label })),
    { key: "lam_cong",   label: t("job_lam_cong") },
  ];

  // Detect if selected date already has a record from a different job type or mode
  const crossJobConflict = useMemo(() => {
    if (!workerId || !selectedDate) return null;

    // Check lc_attendance for same harvest job type in "hái ngày" mode
    if (jobType === "hai_ca_phe" || jobType === "hai_tieu") {
      try {
        const uid = localStorage.getItem("pephan_current_uid") || "guest";
        const wid = workerId.toString();
        const gid = (gardenOwnerId ?? "none").toString();
        let legacyAtt: Record<string, { status?: string; jobType?: string }> = {};
        let separateAtt: Record<string, { status?: string; jobType?: string }> = {};
        try {
          legacyAtt = JSON.parse(
            localStorage.getItem(workerKeys.lcAttendance(uid, wid, gid)) || "{}"
          );
          separateAtt = JSON.parse(
            localStorage.getItem(workerKeys.haiNgayAttendance(uid, wid, gid, jobType)) || "{}"
          );
        } catch {}
        const ngayEntry = separateAtt[selectedDate] ?? legacyAtt[selectedDate];
        if (ngayEntry?.status === "worked" && ngayEntry.jobType === jobType) {
          const baseLabel = ALL_JOB_TYPES.find(j => j.key === jobType)?.label ?? jobType;
          return `${baseLabel} – ${t("badge_hai_ngay")}`;
        }
      } catch {}
    }

    // Check allWorkerRecords for cross-job type conflicts (same garden, non-zero data only)
    const allRecs = allWorkerRecords as any[] | undefined;
    const conflict = allRecs?.find((r: any) =>
      r.date === selectedDate &&
      r.gardenOwnerId === gardenOwnerId &&
      r.jobType != null && r.jobType !== (jobType ?? "hai_ca_phe") &&
      ((r.totalKg ?? 0) > 0 || (r.columns as number[][])?.flat()?.reduce((s: number, v: number) => s + (v || 0), 0) > 0)
    );
    if (!conflict) return null;
    const cjt = conflict.jobType || "hai_ca_phe";
    const baseLabel = ALL_JOB_TYPES.find(j => j.key === cjt)?.label
      ?? (cjt === "lam_cong" ? t("job_lam_cong") : cjt === "hai_tieu" ? t("job_hai_tieu") : t("job_hai_ca_phe"));
    // Records in allWorkerRecords for harvest types are always from hái khoán mode
    return (cjt === "hai_ca_phe" || cjt === "hai_tieu")
      ? `${baseLabel} – ${t("badge_hai_khoan")}`
      : baseLabel;
  // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [allWorkerRecords, selectedDate, jobType, workerId, gardenOwnerId]);

  // Keep refs with the freshest values so debounce callbacks never read stale closures
  const isKgBasedMode = !(isCustomJob && (calcType === "ho" || calcType === "bao" || calcType === "san_luong_kg" || calcType === "sao_hecta"));
  const activeDayPrice: number | null = isKgBasedMode && todayRecord?.pricePerKg && todayRecord.pricePerKg > 0
    ? todayRecord.pricePerKg
    : selectedPrice;

  useEffect(() => {
    const allRecs = allWorkerRecords as any[] | undefined;
    latestSaveParams.current = { workerId, gardenOwnerId, selectedDate, jobType, calcType, todayRecord, columns, colBags, colCellBags, pricePerKg: activeDayPrice, allWorkerRecords: allRecs };
    latestSaoParams.current = { workerId, gardenOwnerId, selectedDate, jobType, calcType, todayRecord, areaValue, areaUnit, pricePerArea, workerCount, allWorkerRecords: allRecs };
    latestHoParams.current = { workerId, gardenOwnerId, selectedDate, jobType, calcType, todayRecord, holeCount, pricePerHole, workerCount, hoWorkerIds, lamChung, allWorkerRecords: allRecs };
  });

  useEffect(() => {
    didUserEdit.current = false;
    didSaoEdit.current = false;
    didHoEdit.current = false;
    if (autoSaveTimer.current) clearTimeout(autoSaveTimer.current);
    setAutoSaveStatus("idle");
    setPendingBagWeight(null);
    setFocusedCell(null);
    if (todayRecord) {
      const nextCols = todayRecord.columns;
      const nextCellBags = normalizeColCellBags(nextCols, todayRecord.colCellBags);
      setColumns(nextCols);
      setColCellBags(nextCellBags);
      setColBags(computeColBagsFromCells(nextCols, nextCellBags));
    } else {
      setColumns([[0,0,0,0,0]]);
      setColCellBags([[1,1,1,1,1]]);
      setColBags([0]);
    }
    setShowIncome(false);
  }, [todayRecord?.id, selectedDate]);

  useEffect(() => {
    if (!didUserEdit.current) return;
    if (autoSaveTimer.current) clearTimeout(autoSaveTimer.current);
    setAutoSaveStatus("saving");
    autoSaveTimer.current = setTimeout(async () => {
      const { workerId: wid, gardenOwnerId: gid, selectedDate: date, jobType: jt, calcType: ct, todayRecord: rec, columns: cols, colCellBags: cellBags, pricePerKg: priceSnap, allWorkerRecords: allRecs } = latestSaveParams.current;
      if (!wid || !gid) { setAutoSaveStatus("idle"); return; }
      const normalizedCellBags = normalizeColCellBags(cols, cellBags);
      const computedBags = computeColBagsFromCells(cols, normalizedCellBags);
      const pricePayload = priceSnap && priceSnap > 0 ? priceSnap : undefined;
      try {
        if (rec) {
          await updateMutation.mutateAsync({ id: rec.id, data: { workerId: wid, gardenOwnerId: gid, date, columns: cols, colBags: computedBags, colCellBags: normalizedCellBags, jobType: jt ?? undefined, calcType: ct ?? undefined, pricePerKg: pricePayload } });
          const existingPartners = getRecordPartnerIds(rec);
          if (existingPartners.length > 0) {
            setDayCoopWorkers({ workerId: wid, gardenOwnerId: gid, date, jobType: jt ?? undefined, calcType: ct ?? undefined, partnerIds: existingPartners, fallbackPricePerKg: pricePayload });
          }
        } else {
          const total = cols.flat().reduce((s: number, v: number) => s + (v || 0), 0);
          if (total === 0) { setAutoSaveStatus("idle"); return; }
          const conflict = (allRecs as any[])?.find((r: any) => r.date === date && r.gardenOwnerId === gid && r.jobType != null && r.jobType !== (jt ?? "hai_ca_phe"));
          if (conflict) {
            const cjt = conflict.jobType || "hai_ca_phe";
            const jobLabel = getCustomJobList().find((j: any) => j.key === cjt)?.label
              ?? (cjt === "lam_cong" ? t("job_lam_cong") : cjt === "hai_tieu" ? t("job_hai_tieu") : t("job_hai_ca_phe"));
            setDupWarn({ dateStr: date, jobLabel, pendingFn: async () => {
              await createMutation.mutateAsync({ data: { workerId: wid, gardenOwnerId: gid, date, columns: cols, colBags: computedBags, colCellBags: normalizedCellBags, jobType: jt ?? undefined, calcType: ct ?? undefined, pricePerKg: pricePayload } });
              queryClient.invalidateQueries({ queryKey: getGetRecordsQueryKey() });
              setAutoSaveStatus("saved");
              setTimeout(() => setAutoSaveStatus("idle"), 2000);
            }});
            setAutoSaveStatus("idle");
            return;
          }
          await createMutation.mutateAsync({ data: { workerId: wid, gardenOwnerId: gid, date, columns: cols, colBags: computedBags, colCellBags: normalizedCellBags, jobType: jt ?? undefined, calcType: ct ?? undefined, pricePerKg: pricePayload } });
        }
        queryClient.invalidateQueries({ queryKey: getGetRecordsQueryKey() });
        setAutoSaveStatus("saved");
        setTimeout(() => setAutoSaveStatus("idle"), 2000);
      } catch {
        setAutoSaveStatus("idle");
      }
    }, 800);
  }, [columns, colBags, colCellBags]);

  // Auto-save for sao_hecta mode
  useEffect(() => {
    if (!didSaoEdit.current) return;
    if (autoSaveTimer.current) clearTimeout(autoSaveTimer.current);
    setAutoSaveStatus("saving");
    autoSaveTimer.current = setTimeout(async () => {
      const { workerId: wid, gardenOwnerId: gid, selectedDate: date, jobType: jt, calcType: ct, todayRecord: rec, areaValue: av, areaUnit: au, pricePerArea: pa, workerCount: wc, allWorkerRecords: allRecs } = latestSaoParams.current;
      if (!wid || !gid) { setAutoSaveStatus("idle"); return; }
      saveKhoanExtra(jt!, wid, gid, date, { areaValue: av, pricePerArea: pa ?? 0, workerCount: wc }, ct);
      const cols = [[av]];
      try {
        if (rec) {
          await updateMutation.mutateAsync({ id: rec.id, data: { workerId: wid, gardenOwnerId: gid, date, columns: cols, jobType: jt ?? undefined, calcType: ct ?? undefined } });
        } else {
          if (av === 0) { setAutoSaveStatus("idle"); return; }
          const conflict = (allRecs as any[])?.find((r: any) => r.date === date && r.gardenOwnerId === gid && r.jobType != null && r.jobType !== (jt ?? "hai_ca_phe"));
          if (conflict) {
            const cjt = conflict.jobType || "hai_ca_phe";
            const jobLabel = getCustomJobList().find((j: any) => j.key === cjt)?.label
              ?? (cjt === "lam_cong" ? t("job_lam_cong") : cjt === "hai_tieu" ? t("job_hai_tieu") : t("job_hai_ca_phe"));
            setDupWarn({ dateStr: date, jobLabel, pendingFn: async () => {
              await createMutation.mutateAsync({ data: { workerId: wid, gardenOwnerId: gid, date, columns: cols, jobType: jt ?? undefined, calcType: ct ?? undefined } });
              queryClient.invalidateQueries({ queryKey: getGetRecordsQueryKey() });
              setAutoSaveStatus("saved");
              setTimeout(() => setAutoSaveStatus("idle"), 2000);
            }});
            setAutoSaveStatus("idle");
            return;
          }
          await createMutation.mutateAsync({ data: { workerId: wid, gardenOwnerId: gid, date, columns: cols, jobType: jt ?? undefined, calcType: ct ?? undefined } });
        }
        queryClient.invalidateQueries({ queryKey: getGetRecordsQueryKey() });
        setAutoSaveStatus("saved");
        setTimeout(() => setAutoSaveStatus("idle"), 2000);
      } catch {
        setAutoSaveStatus("idle");
      }
    }, 800);
  }, [areaValue, areaUnit, pricePerArea, workerCount]);

  // Auto-save for ho / bao / san_luong_kg modes
  useEffect(() => {
    if (!didHoEdit.current) return;
    if (autoSaveTimer.current) clearTimeout(autoSaveTimer.current);
    setAutoSaveStatus("saving");
    // Capture jobType NOW (before the 800 ms debounce) so a mid-flight job
    // switch cannot write this session's data into the new job's storage keys.
    const editedJobType = latestHoParams.current.jobType;
    autoSaveTimer.current = setTimeout(async () => {
      const { workerId: wid, gardenOwnerId: gid, selectedDate: date, jobType: jt, calcType: ct, todayRecord: rec, holeCount: hc, pricePerHole: pph, hoWorkerIds: hwids, lamChung: lc, allWorkerRecords: allRecs } = latestHoParams.current;
      // If the user navigated to a different job before the timer fired, abort.
      if (jt !== editedJobType) { setAutoSaveStatus("idle"); return; }
      if (!wid || !gid) { setAutoSaveStatus("idle"); return; }
      saveHoSession(jt!, date, { workerIds: hwids, gardenId: gid }, ct);
      saveHoCount(jt!, date, hwids, { holeCount: hc, pricePerHole: pph }, ct);
      const wc = hwids.length || 1;
      saveKhoanExtra(jt!, wid, gid, date, { holeCount: hc, pricePerHole: pph, workerCount: wc, lamChung: lc }, ct);
      saveLamChung(jt!, date, lc, ct);
      // Save khoanExtra + upsert record for every co-worker in the group
      for (const coId of hwids.filter(id => id !== wid)) {
        saveKhoanExtra(jt!, coId, gid, date, { holeCount: hc, pricePerHole: pph, workerCount: wc, lamChung: true }, ct);
        upsertRecord({ workerId: coId, gardenOwnerId: gid, date, columns: [[hc]], jobType: jt ?? undefined, calcType: ct ?? undefined });
      }
      const cols = [[hc]];
      try {
        if (hc === 0) { setAutoSaveStatus("idle"); return; }
        await upsertRecord({ workerId: wid, gardenOwnerId: gid, date, columns: cols, jobType: jt ?? undefined, calcType: ct ?? undefined });
        queryClient.invalidateQueries({ queryKey: getGetRecordsQueryKey() });
        setAutoSaveStatus("saved");
        setTimeout(() => setAutoSaveStatus("idle"), 2000);
      } catch {
        setAutoSaveStatus("idle");
      }
    }, 800);
  }, [holeCount, pricePerHole, workerCount]);

  useEffect(() => {
    if (pendingNewCol.current !== null) {
      const colIdx = pendingNewCol.current;
      pendingNewCol.current = null;
      setTimeout(() => {
        const el = document.querySelector<HTMLInputElement>(`input[data-col="${colIdx}"][data-row="0"]`);
        el?.focus();
        el?.scrollIntoView({ behavior: "smooth", block: "nearest", inline: "center" });
      }, 50);
    }
  }, [columns.length]);

  const getNextEmptyCell = (cols: number[][], preferredCol?: number | null): { c: number; r: number } | null => {
    const startCol = preferredCol !== null && preferredCol !== undefined && preferredCol >= 0 && preferredCol < cols.length
      ? preferredCol
      : cols.length - 1;
    const order = [startCol, ...cols.map((_, i) => i).filter(i => i !== startCol)];
    for (const c of order) {
      const r = cols[c].findIndex(v => !v || v <= 0);
      if (r !== -1) return { c, r };
    }
    return null;
  };

  const pendingTarget = pendingBagWeight !== null
    ? getNextEmptyCell(columns, focusedCell?.c ?? null)
    : null;

  const toggleNextBagWeight = (weight: number) => {
    if (!workerId || !gardenOwnerId) { showValidation(t(!workerId ? (isCustomJob ? "val_need_worker_khoan" : "val_need_worker_hai") : "val_need_garden")); return; }
    if (pendingBagWeight === weight) {
      setPendingBagWeight(null);
      return;
    }
    setPendingBagWeight(weight);
    const target = getNextEmptyCell(columns, focusedCell?.c ?? null);
    if (target) {
      setFocusedCell(target);
      setTimeout(() => {
        const el = document.querySelector<HTMLInputElement>(`input[data-col="${target.c}"][data-row="${target.r}"]`);
        el?.focus();
      }, 0);
    }
  };

  const handleOpenAddBagDialog = () => {
    setNewBagDraft("");
    setBagPresetError(null);
    setShowAddBagDialog(true);
  };

  const handleAddCustomBagPreset = () => {
    const cleaned = newBagDraft.trim().replace(/,/g, ".");
    const parsed = Number(cleaned);
    if (!cleaned || !Number.isFinite(parsed) || parsed <= 0) {
      setBagPresetError("Nhập số bao hợp lệ (lớn hơn 0)");
      return;
    }
    const rounded = Math.round(parsed * 100) / 100;
    if (rounded > 50) {
      setBagPresetError("Số bao tối đa là 50");
      return;
    }
    if (allBagPresets.includes(rounded)) {
      setBagPresetError(`Đã có mức ${formatBagCount(rounded)} bao`);
      return;
    }
    const next = [...customBagPresets, rounded];
    setCustomBagPresets(next);
    saveCustomBagPresets(next);
    setBagPresetError(null);
    setNewBagDraft("");
    setShowAddBagDialog(false);
    if (workerId && gardenOwnerId) {
      setPendingBagWeight(rounded);
      const target = getNextEmptyCell(columns, focusedCell?.c ?? null);
      if (target) {
        setFocusedCell(target);
        setTimeout(() => {
          const el = document.querySelector<HTMLInputElement>(`input[data-col="${target.c}"][data-row="${target.r}"]`);
          el?.focus();
        }, 0);
      }
    }
  };

  const handleRemoveCustomBagPreset = (value: number) => {
    const next = customBagPresets.filter((p) => p !== value);
    setCustomBagPresets(next);
    saveCustomBagPresets(next);
    if (pendingBagWeight === value) {
      setPendingBagWeight(null);
    }
  };

  const addColumn = () => {
    if (!workerId || !gardenOwnerId) { showValidation(t(!workerId ? (isCustomJob ? "val_need_worker_khoan" : "val_need_worker_hai") : "val_need_garden")); return; }
    didUserEdit.current = true;
    pendingNewCol.current = columns.length;
    setColumns(c => [...c, [0,0,0,0,0]]);
    setColCellBags(cb => [...normalizeColCellBags(columns, cb), [1,1,1,1,1]]);
    setColBags(b => [...normalizeColBags(columns.length, b), 0]);
  };

  const deleteColumn = (idx: number) => {
    if (columns.length <= 1) return;
    if (!workerId || !gardenOwnerId) return;
    didUserEdit.current = true;
    setColumns(c => c.filter((_, i) => i !== idx));
    setColCellBags(cb => normalizeColCellBags(columns, cb).filter((_, i) => i !== idx));
    setColBags(b => normalizeColBags(columns.length, b).filter((_, i) => i !== idx));
  };

  const updateCell = (colIdx: number, rowIdx: number, val: number) => {
    if (!workerId || !gardenOwnerId) { showValidation(t(!workerId ? (isCustomJob ? "val_need_worker_khoan" : "val_need_worker_hai") : "val_need_garden")); return; }
    didUserEdit.current = true;
    const prevVal = columns[colIdx]?.[rowIdx] ?? 0;
    const nextVal = isNaN(val) || val < 0 ? 0 : val;
    const newCols = columns.map((col, ci) =>
      ci === colIdx ? col.map((v, ri) => (ri === rowIdx ? nextVal : v)) : col
    );
    const nextCellBags = normalizeColCellBags(newCols, colCellBags);
    if (nextVal > 0 && prevVal <= 0 && pendingBagWeight !== null) {
      nextCellBags[colIdx][rowIdx] = pendingBagWeight;
      setPendingBagWeight(null);
    } else if (nextVal <= 0) {
      nextCellBags[colIdx][rowIdx] = 1;
    }
    setColumns(newCols);
    setColCellBags(nextCellBags);
    setColBags(computeColBagsFromCells(newCols, nextCellBags));
  };

  const [showPinVerify, setShowPinVerify] = useState(false);
  const pendingPinAction = useRef<(() => void) | null>(null);

  const requirePin = useCallback((action: () => void) => {
    if (hasPin()) {
      pendingPinAction.current = action;
      setShowPinVerify(true);
    } else {
      action();
    }
  }, []);

  const showValidation = (msg: string) => setValidationMsg(msg);

  const validateBeforeAction = (): boolean => {
    if (!workersFetched || !gardensFetched) { showValidation(t("val_loading")); return false; }
    if (!workerId || !activeWorker)           { showValidation(isCustomJob ? t("val_need_worker_khoan") : t("val_need_worker_hai")); return false; }
    if (!gardenOwnerId || !activeGarden)      { showValidation(t("val_need_garden")); return false; }
    if (isCustomJob && (calcType === "ho" || calcType === "bao" || calcType === "san_luong_kg" || calcType === "sao_hecta")) return true;
    if (!activeDayPrice)                       { showValidation(t("val_need_price")); return false; }
    return true;
  };

  const handleSelectPrice = async (newPrice: number) => {
    const todayStr = format(new Date(), "yyyy-MM-dd");
    const isEditingPastRecord = Boolean(todayRecord && selectedDate < todayStr);

    if (workerId && selectedPrice && selectedPrice > 0 && selectedPrice !== newPrice) {
      snapshotLegacyRecordPrices(workerId, selectedPrice, todayRecord?.id);
    }

    if (isEditingPastRecord && todayRecord && isKgBasedMode) {
      const normalizedCellBags = normalizeColCellBags(todayRecord.columns, todayRecord.colCellBags);
      const computedBags = computeColBagsFromCells(todayRecord.columns, normalizedCellBags);
      await updateMutation.mutateAsync({
        id: todayRecord.id,
        data: {
          workerId: todayRecord.workerId,
          gardenOwnerId: todayRecord.gardenOwnerId,
          date: todayRecord.date,
          columns: todayRecord.columns,
          colBags: computedBags,
          colCellBags: normalizedCellBags,
          jobType: todayRecord.jobType ?? undefined,
          calcType: todayRecord.calcType ?? undefined,
          pricePerKg: newPrice,
        },
      });
      const pastPartners = getRecordPartnerIds(todayRecord);
      if (pastPartners.length > 0) {
        setDayCoopWorkers({ workerId: todayRecord.workerId, gardenOwnerId: todayRecord.gardenOwnerId, date: todayRecord.date, jobType: todayRecord.jobType ?? undefined, calcType: todayRecord.calcType ?? undefined, partnerIds: pastPartners, fallbackPricePerKg: newPrice });
      }
      queryClient.invalidateQueries({ queryKey: getGetRecordsQueryKey() });
      return;
    }

    setSelectedPrice(newPrice);
    if (todayRecord && isKgBasedMode) {
      const normalizedCellBags = normalizeColCellBags(todayRecord.columns, todayRecord.colCellBags);
      const computedBags = computeColBagsFromCells(todayRecord.columns, normalizedCellBags);
      await updateMutation.mutateAsync({
        id: todayRecord.id,
        data: {
          workerId: todayRecord.workerId,
          gardenOwnerId: todayRecord.gardenOwnerId,
          date: todayRecord.date,
          columns: todayRecord.columns,
          colBags: computedBags,
          colCellBags: normalizedCellBags,
          jobType: todayRecord.jobType ?? undefined,
          calcType: todayRecord.calcType ?? undefined,
          pricePerKg: newPrice,
        },
      });
      const curPartners = getRecordPartnerIds(todayRecord);
      if (curPartners.length > 0) {
        setDayCoopWorkers({ workerId: todayRecord.workerId, gardenOwnerId: todayRecord.gardenOwnerId, date: todayRecord.date, jobType: todayRecord.jobType ?? undefined, calcType: todayRecord.calcType ?? undefined, partnerIds: curPartners, fallbackPricePerKg: newPrice });
      }
      queryClient.invalidateQueries({ queryKey: getGetRecordsQueryKey() });
    }
  };

  const handleSelectCalcType = (type: KhoanCalcType) => {
    if (!jobType) return;
    updateCustomJobCalcType(jobType, type);
    setCalcTypeVersion(v => v + 1);
    window.dispatchEvent(new Event("pephan:calctype-changed"));
    setShowCalcTypeDialog(false);
  };

  const calculateColumnTotal = (col: number[]): number =>
    col.reduce((sum, val) => sum + (val || 0), 0);

  const calculateDailyTotal = (cols: number[][]): number =>
    cols.reduce((sum, col) => sum + calculateColumnTotal(col), 0);

  const handleToggleIncome = () => {
    if (!validateBeforeAction()) return;
    setShowIncome(!showIncome);
  };

  const handleSave = async () => {
    if (!workerId || !gardenOwnerId) { showValidation(t("val_need_worker_khoan")); return; }
    if (isCustomJob && (calcType === "ho" || calcType === "bao" || calcType === "san_luong_kg")) {
      const wc = hoWorkerIds.length || 1;
      saveHoSession(jobType!, selectedDate, { workerIds: hoWorkerIds, gardenId: gardenOwnerId ?? undefined }, calcType);
      saveHoCount(jobType!, selectedDate, hoWorkerIds, { holeCount, pricePerHole }, calcType);
      saveKhoanExtra(jobType!, workerId, gardenOwnerId, selectedDate, { holeCount, pricePerHole, workerCount: wc, lamChung: wc > 1 }, calcType);
      // Upsert records for co-workers
      for (const coId of hoWorkerIds.filter(id => id !== workerId)) {
        saveKhoanExtra(jobType!, coId, gardenOwnerId, selectedDate, { holeCount, pricePerHole, workerCount: wc, lamChung: true }, calcType);
        upsertRecord({ workerId: coId, gardenOwnerId, date: selectedDate, columns: [[holeCount]], jobType: jobType ?? undefined, calcType: calcType ?? undefined });
      }
      const cols = [[holeCount]];
      try {
        if (todayRecord) await updateMutation.mutateAsync({ id: todayRecord.id, data: { workerId, gardenOwnerId, date: selectedDate, columns: cols, jobType: jobType ?? undefined, calcType: calcType ?? undefined } });
        else await createMutation.mutateAsync({ data: { workerId, gardenOwnerId, date: selectedDate, columns: cols, jobType: jobType ?? undefined, calcType: calcType ?? undefined } });
        queryClient.invalidateQueries({ queryKey: getGetRecordsQueryKey() });
      } catch (e) { console.error(e); }
      return;
    }
    if (isCustomJob && calcType === "sao_hecta") {
      saveKhoanExtra(jobType!, workerId, gardenOwnerId, selectedDate, { areaValue, pricePerArea, workerCount }, calcType);
      const cols = [[areaValue]];
      try {
        if (todayRecord) await updateMutation.mutateAsync({ id: todayRecord.id, data: { workerId, gardenOwnerId, date: selectedDate, columns: cols, jobType: jobType ?? undefined, calcType: calcType ?? undefined } });
        else await createMutation.mutateAsync({ data: { workerId, gardenOwnerId, date: selectedDate, columns: cols, jobType: jobType ?? undefined, calcType: calcType ?? undefined } });
        queryClient.invalidateQueries({ queryKey: getGetRecordsQueryKey() });
      } catch (e) { console.error(e); }
      return;
    }
    if (!validateBeforeAction()) return;
    try {
      const normalizedCellBags = normalizeColCellBags(columns, colCellBags);
      const computedBags = computeColBagsFromCells(columns, normalizedCellBags);
      const pricePayload = activeDayPrice && activeDayPrice > 0 ? activeDayPrice : undefined;
      if (todayRecord) {
        await updateMutation.mutateAsync({ id: todayRecord.id, data: { workerId: workerId!, gardenOwnerId: gardenOwnerId!, date: selectedDate, columns, colBags: computedBags, colCellBags: normalizedCellBags, jobType: jobType ?? undefined, calcType: calcType ?? undefined, pricePerKg: pricePayload } });
        const existingPartners = getRecordPartnerIds(todayRecord);
        if (existingPartners.length > 0) {
          setDayCoopWorkers({ workerId: workerId!, gardenOwnerId: gardenOwnerId!, date: selectedDate, jobType: jobType ?? undefined, calcType: calcType ?? undefined, partnerIds: existingPartners, fallbackPricePerKg: pricePayload });
        }
      } else {
        await createMutation.mutateAsync({ data: { workerId: workerId!, gardenOwnerId: gardenOwnerId!, date: selectedDate, columns, colBags: computedBags, colCellBags: normalizedCellBags, jobType: jobType ?? undefined, calcType: calcType ?? undefined, pricePerKg: pricePayload } });
      }
      queryClient.invalidateQueries({ queryKey: getGetRecordsQueryKey() });
      window.dispatchEvent(new Event("pephan:records-changed"));
    } catch (e) {
      console.error(e);
    }
  };

  const formattedDate = () => {
    try {
      const d = parseISO(selectedDate);
      return `${getDayName(d, t)}, ${format(d, "dd/MM/yyyy")}`;
    }
    catch { return selectedDate; }
  };

  // Column long-press handlers — only allows delete if column is all-zero
  const startColPress = (cIdx: number) => {
    colLongPressCol.current = cIdx;
    colPressTimer.current = setTimeout(() => {
      const col = columns[cIdx];
      const isEmpty = !col || col.every(v => !v || v === 0);
      if (isEmpty && columns.length > 1) {
        deleteColumn(cIdx);
      }
      // If column has data, long-press does nothing
    }, 600);
  };
  const endColPress = () => {
    if (colPressTimer.current) clearTimeout(colPressTimer.current);
    colPressTimer.current = null;
  };

  const isPending = createMutation.isPending || updateMutation.isPending;
  const dailyTotal = calculateDailyTotal(columns);
  const computedColBags = computeColBagsFromCells(columns, colCellBags);
  const dailyTotalBags = computeTotalBags(computedColBags);
  const displayDailyTotalBags = pendingTarget && pendingBagWeight !== null
    ? Math.round((dailyTotalBags + pendingBagWeight) * 100) / 100
    : dailyTotalBags;
  const priceOptions = jobType === "hai_tieu"   ? PRICES_TIEU
    : jobType === "hai_ca_phe" ? PRICES_CA_PHE
    : PRICES_CUSTOM;
  const secTotalKg = secondaryJobData ? calcSecondaryTotal(secondaryJobData.columns) : 0;
  const secIncome = secondaryJobData && secondaryJobData.price !== null ? secTotalKg * (secondaryJobData.price ?? 0) * 1000 : 0;
  const coopPartnerIds = todayRecord ? getRecordPartnerIds(todayRecord) : [];
  const coopCount = todayRecord ? getRecordCoopCount(todayRecord) : 1;
  const coopPartnerNames = coopPartnerIds
    .map(id => (workers as any[])?.find((w: any) => w.id === id)?.name)
    .filter(Boolean) as string[];
  const grossRawIncome = dailyTotal * getRecordPrice(todayRecord, selectedPrice) * 1000;
  const rawIncome = Math.round(grossRawIncome / coopCount);
  const combinedIncome = rawIncome + secIncome;
  const displayIncome = divideBy ? Math.round(combinedIncome / divideBy) : combinedIncome;
  const jobInfo = getJobLabel(jobType, t);
  const JobIcon = jobInfo.icon;

  const missingInfo = !workerId || !gardenOwnerId;

  return (
    <div className="px-5 pt-2 pb-6 space-y-4 md:max-w-2xl md:mx-auto">
      <AnimatePresence>
        {validationMsg && (
          <ValidationToast message={validationMsg} onDismiss={() => setValidationMsg(null)} />
        )}
      </AnimatePresence>

      {/* Job type + Price selector row */}
      <div className="flex items-end gap-2">
        <div className="flex flex-col items-start gap-1 max-w-[56%]">
          <span className="text-[11px] font-medium pl-1 leading-none" style={{ color: CN.secondary, fontFamily: CN.fontBody }}>{t("hint_switch_job")}</span>
          <button
            onClick={() => setShowJobDialog(true)}
            className="flex items-center gap-2 px-4 py-2.5 rounded-full text-[13px] font-bold transition-all active:scale-95 w-full"
            style={{ background: CN.surface, color: CN.ink, fontFamily: CN.fontRounded }}
          >
            {jobType === "hai_ca_phe"
              ? <IcoCaPheLogo className="w-4 h-4 shrink-0" />
              : jobType === "hai_tieu"
                ? <IcoTieuLogo className="w-4 h-4 shrink-0" />
                : <IcoLeaf className="w-3.5 h-3.5 shrink-0" style={{ color: CN.ink }} />}
            <span className="truncate">{jobInfo.label}</span>
            <ChevronRight className="w-3.5 h-3.5 shrink-0" style={{ color: CN.tertiary }} />
          </button>
        </div>

        {!isCustomJob && onToggleMode && (
          <div className="flex flex-col items-center gap-1">
            <span className="text-[11px] font-medium leading-none" style={{ color: CN.secondary, fontFamily: CN.fontBody }}>{t("hint_switch_mode")}</span>
            <div className="flex rounded-full p-1" style={{ background: CN.well }}>
              <button
                onClick={() => haiMode === "ngay" && onToggleMode()}
                className="p-1.5 rounded-full transition-all"
                style={haiMode !== "ngay"
                  ? { background: CN.ink, color: CN.surface }
                  : { color: CN.tertiary }}
                title={t("hai_mode_khoan")}
              >
                <IcoBox className="w-3.5 h-3.5" />
              </button>
              <button
                onClick={() => haiMode !== "ngay" && onToggleMode()}
                className="p-1.5 rounded-full transition-all"
                style={haiMode === "ngay"
                  ? { background: CN.ink, color: CN.surface }
                  : { color: CN.tertiary }}
                title={t("hai_mode_ngay")}
              >
                <IconLich className="w-3.5 h-3.5" />
              </button>
            </div>
          </div>
        )}
        {!(isCustomJob && (calcType === "sao_hecta" || calcType === "ho" || calcType === "bao" || calcType === "san_luong_kg")) && (
          <button onClick={() => setShowPriceDialog(true)}
            className={cn(
              "flex items-center gap-1.5 px-4 py-2.5 rounded-full text-[13px] font-bold tabular-nums transition-all active:scale-95 ml-auto",
              activeDayPrice === null && "animate-pulse"
            )}
            style={{
              background: activeDayPrice === null ? CN.accentSoft : CN.ink,
              color: activeDayPrice === null ? CN.accent : CN.surface,
              fontFamily: CN.fontRounded,
            }}
          >
            <IcoDollar className="w-3.5 h-3.5" />
            {activeDayPrice === null ? t("price_placeholder") : `${activeDayPrice} ${t("price_unit")}`}
            <ChevronDown className="w-3 h-3" />
          </button>
        )}
        {isCustomJob && (calcType === "ho" || calcType === "bao" || calcType === "san_luong_kg" || calcType === "sao_hecta") && (
          <button
            type="button"
            onClick={() => {
              setShowDatePicker(true);
            }}
            className="flex items-center gap-1.5 px-4 py-2.5 rounded-full ml-auto active:scale-95 transition-transform"
            style={{ background: CN.surface, color: CN.ink, fontFamily: CN.fontRounded }}
          >
            <IconHomNay className="w-3.5 h-3.5" style={{ color: CN.ink }} />
            <span className="text-[12px] font-bold capitalize">{formattedDate()}</span>
          </button>
        )}
      </div>

      {/* Missing worker/garden warning — inline card so it never overlaps SwitchFAB or dialogs */}
      {missingInfo && !(isCustomJob && (calcType === "ho" || calcType === "bao" || calcType === "san_luong_kg")) && (
        <div className="rounded-[22px] p-3.5 flex items-center gap-2.5" style={{ background: CN.accentSoft }}>
          <IcoAlertCircle className="w-4 h-4 shrink-0" style={{ color: CN.accent }} />
          <p className="text-[12px] font-semibold" style={{ color: CN.accent, fontFamily: CN.fontBody }}>
            {!workerId ? (isCustomJob ? t("warn_need_worker_khoan") : t("warn_need_worker_hai")) : t("warn_need_garden")}
          </p>
        </div>
      )}

      {/* Cross-job conflict warning */}
      {crossJobConflict && !missingInfo && (
        <div className="rounded-[22px] p-3.5 flex items-center gap-2.5" style={{ background: CN.accentSoft }}>
          <IcoAlertCircle className="w-4 h-4 shrink-0" style={{ color: CN.accent }} />
          <p className="text-[12px] font-semibold" style={{ color: CN.accent, fontFamily: CN.fontBody }}>
            {t("day_num")} {parseInt(selectedDate.split("-")[2])} {t("dup_warn_body_mid")} <span className="font-bold">{crossJobConflict}</span>
          </p>
        </div>
      )}

      {/* Secondary job (Việc phụ) button */}
      {!isCustomJob && jobType !== "lam_cong" && workerId && gardenOwnerId && (
        <div
          className="flex items-center gap-2.5 px-4 py-3 rounded-[22px] text-[13px] font-semibold transition-all w-full"
          style={secondaryJobData
            ? { background: CN.ink, color: CN.surface, fontFamily: CN.fontRounded }
            : { background: CN.surface, color: CN.secondary, fontFamily: CN.fontRounded }}
        >
          {secondaryJobData ? (
            <>
              <button
                type="button"
                onClick={() => setShowSecondaryDialog(true)}
                className="flex items-center gap-1.5 shrink-0 active:opacity-70"
              >
                <IcoKetHop className="w-4 h-4" />
                <span className="font-bold">{t("secondary_job_edit")}</span>
              </button>
              <span className="flex-1 min-w-0 truncate text-[12px] font-medium opacity-80">
                {secondaryJobData.name || getJobLabel(secondaryJobData.jobType, t).label}
              </span>
              <span className="ml-2 font-extrabold tabular-nums shrink-0" style={{ color: CN.accent }}>
                {calcSecondaryTotal(secondaryJobData.columns)} kg
              </span>
            </>
          ) : (
            <button
              type="button"
              onClick={() => setShowSecondaryDialog(true)}
              className="flex items-center gap-2 w-full"
            >
              <IcoKetHop className="w-4 h-4 shrink-0" />
              <span>{t("secondary_job_add")}</span>
              <Plus className="w-4 h-4 ml-auto" style={{ color: CN.ink }} />
            </button>
          )}
        </div>
      )}

      {/* Date Selector */}
      {!(isCustomJob && (calcType === "ho" || calcType === "sao_hecta" || calcType === "bao" || calcType === "san_luong_kg")) && (
        <button
          type="button"
          onClick={() => {
            setShowDatePicker(true);
          }}
          className="w-full flex items-center px-4 py-3.5 rounded-[24px] cursor-pointer text-left active:scale-[0.985] transition-transform"
          style={{ background: CN.surface }}
        >
          <div className="w-9 h-9 rounded-full flex items-center justify-center mr-3 shrink-0"
            style={{ background: CN.well, color: CN.ink }}>
            <IconHomNay className="w-4 h-4" />
          </div>
          <span className="font-bold text-[15px] capitalize flex-1"
            style={{ color: CN.ink, fontFamily: CN.fontRounded }}>{formattedDate()}</span>
          <ChevronRight className="w-4 h-4" style={{ color: CN.tertiary }} />
        </button>
      )}

      <CornerNookDatePicker
        open={showDatePicker}
        value={selectedDate}
        onChange={(ymd) => setSelectedDate(ymd)}
        onClose={() => setShowDatePicker(false)}
      />

      {/* Price Dialog */}
      <AnimatePresence>
        {showPriceDialog && (
          <PriceDialog prices={priceOptions} selected={activeDayPrice} onSelect={handleSelectPrice} onClose={() => setShowPriceDialog(false)} t={t} jobType={jobType ?? "custom"} />
        )}
      </AnimatePresence>

      {/* Secondary Job Dialog */}
      <AnimatePresence>
        {showSecondaryDialog && workerId && gardenOwnerId && (
          <SecondaryJobDialog
            mainJobType={jobType}
            workerId={workerId}
            gardenOwnerId={gardenOwnerId}
            date={selectedDate}
            onClose={() => setShowSecondaryDialog(false)}
            onSaved={() => {
              if (workerId && gardenOwnerId && jobType) {
                setSecondaryJobData(getSecondaryJob(workerId, gardenOwnerId, selectedDate, jobType));
              }
            }}
            t={t}
          />
        )}
      </AnimatePresence>

      {/* Job Switcher Dialog */}
      <AnimatePresence>
        {showJobDialog && (
          <>
            <motion.div initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }}
              onClick={() => setShowJobDialog(false)} className="fixed inset-0 bg-black/35 backdrop-blur-[2px] z-40" />
            <motion.div
              initial={{ y: "100%" }} animate={{ y: 0 }} exit={{ y: "100%" }}
              transition={{ type: "spring", damping: 28, stiffness: 260 }}
              className="fixed bottom-0 left-1/2 -translate-x-1/2 w-full max-w-md rounded-t-[30px] z-50 p-5 pb-8"
              style={{ background: CN.surface, boxShadow: CN.dockShadow }}
            >
              <div className="w-10 h-1 rounded-full mx-auto mb-3" style={{ background: CN.well }} />
              <div className="flex justify-between items-center mb-4">
                <h3 className="font-extrabold text-[19px] tracking-[-0.015em]" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>{t("job_dialog_title")}</h3>
                <button onClick={() => setShowJobDialog(false)} className="w-9 h-9 rounded-full flex items-center justify-center active:scale-95 transition-transform" style={{ background: CN.well, color: CN.ink }}>
                  <X className="w-4 h-4" strokeWidth={2.2} />
                </button>
              </div>
              <div className="space-y-2">
                <button onClick={() => { setJobType("hai_ca_phe"); setShowJobDialog(false); }}
                  className="w-full text-left p-4 rounded-[22px] font-bold transition-all flex items-center gap-3 active:scale-[0.98]"
                  style={{
                    background: jobType === "hai_ca_phe" ? CN.ink : CN.well,
                    color: jobType === "hai_ca_phe" ? CN.surface : CN.ink,
                    fontFamily: CN.fontRounded,
                  }}
                >
                  <IcoCaPheLogo className="w-7 h-7 shrink-0" />
                  <span className="flex-1">{t("job_hai_ca_phe")}</span>
                  {jobType === "hai_ca_phe" && <span className="w-6 h-6 rounded-full flex items-center justify-center text-[12px]" style={{ background: CN.accent, color: "#FFFFFF" }}>✓</span>}
                </button>

                <button onClick={() => { setJobType("hai_tieu"); setShowJobDialog(false); }}
                  className="w-full text-left p-4 rounded-[22px] font-bold transition-all flex items-center gap-3 active:scale-[0.98]"
                  style={{
                    background: jobType === "hai_tieu" ? CN.ink : CN.well,
                    color: jobType === "hai_tieu" ? CN.surface : CN.ink,
                    fontFamily: CN.fontRounded,
                  }}
                >
                  <IcoTieuLogo className="w-7 h-7 shrink-0" />
                  <span className="flex-1">{t("job_hai_tieu")}</span>
                  {jobType === "hai_tieu" && <span className="w-6 h-6 rounded-full flex items-center justify-center text-[12px]" style={{ background: CN.accent, color: "#FFFFFF" }}>✓</span>}
                </button>

                {customJobsList.map(j => (
                  <button key={j.key} onClick={() => { setJobType(j.key); setShowJobDialog(false); }}
                    className="w-full text-left p-4 rounded-[22px] font-bold transition-all flex items-center gap-2 active:scale-[0.98]"
                    style={{
                      background: jobType === j.key ? CN.ink : CN.well,
                      color: jobType === j.key ? CN.surface : CN.ink,
                      fontFamily: CN.fontRounded,
                    }}
                  >
                    <span className="flex-1">{j.label}</span>
                    {jobType === j.key && <span className="w-6 h-6 rounded-full flex items-center justify-center text-[12px]" style={{ background: CN.accent, color: "#FFFFFF" }}>✓</span>}
                  </button>
                ))}

                <div className="h-2" />

                <button onClick={() => { setJobType("lam_cong"); setShowJobDialog(false); }}
                  className="w-full text-left p-4 rounded-[22px] font-bold transition-all flex items-center gap-2 active:scale-[0.98]"
                  style={{
                    background: jobType === "lam_cong" ? CN.ink : CN.well,
                    color: jobType === "lam_cong" ? CN.surface : CN.ink,
                    fontFamily: CN.fontRounded,
                  }}
                >
                  <span className="flex-1">{t("job_lam_cong")}</span>
                  {jobType === "lam_cong" && <span className="w-6 h-6 rounded-full flex items-center justify-center text-[12px]" style={{ background: CN.accent, color: "#FFFFFF" }}>✓</span>}
                </button>
              </div>
            </motion.div>
          </>
        )}
      </AnimatePresence>

      {isLoading ? (
        <div className="flex justify-center p-10">
          <div className="w-8 h-8 border-4 rounded-full animate-spin" style={{ borderColor: CN.well, borderTopColor: CN.ink }}></div>
        </div>
      ) : (
        <div
          className="rounded-[30px] overflow-hidden flex flex-col"
          style={{ background: CN.surface }}
        >
          <div className="px-3.5 py-3 flex justify-between items-center gap-1.5">
            <div className="flex items-center gap-1.5 min-w-0 shrink-0">
              <h3 className="font-extrabold text-[15px] tracking-[-0.015em] whitespace-nowrap shrink-0" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                {isCustomJob && calcType === "ho"
                  ? <span className="text-[12px] font-bold px-2.5 py-1 rounded-full" style={{ background: CN.well, color: CN.ink }}>{t("calc_type_label_ho")}</span>
                  : isCustomJob && calcType === "bao"
                  ? <span className="text-[12px] font-bold px-2.5 py-1 rounded-full" style={{ background: CN.well, color: CN.ink }}>{t("calc_type_label_bao")}</span>
                  : isCustomJob && calcType === "san_luong_kg"
                  ? <span className="text-[12px] font-bold px-2.5 py-1 rounded-full" style={{ background: CN.well, color: CN.ink }}>{t("calc_type_label_sl_kg")}</span>
                  : isCustomJob && calcType === "sao_hecta"
                  ? <span className="text-[12px] font-bold px-2.5 py-1 rounded-full" style={{ background: CN.well, color: CN.ink }}>{t("calc_type_label_sao")}</span>
                  : isCustomJob && calcType === "kg"
                  ? <span className="text-[12px] font-bold px-2.5 py-1 rounded-full" style={{ background: CN.well, color: CN.ink }}>{t("calc_type_label_kg")}</span>
                  : isCustomJob ? t("kg_total_label_khoan") : t("kg_total_label")}
              </h3>
              {(!isCustomJob || calcType === "kg") && (
                <span
                  className="h-7 px-2 rounded-full inline-flex items-center justify-center text-[11px] font-extrabold tabular-nums whitespace-nowrap shrink-0 transition-colors"
                  style={{
                    background: displayDailyTotalBags > 0 ? CN.accentSoft : CN.well,
                    color: displayDailyTotalBags > 0 ? CN.accent : CN.secondary,
                    fontFamily: CN.fontRounded,
                  }}
                >
                  {formatBagCount(displayDailyTotalBags)} {t("bao_unit")}
                </span>
              )}
              {(!isCustomJob || calcType === "kg") && (
                <>
                  <div
                    className="inline-flex items-center h-7 rounded-full overflow-hidden shrink-0 transition-all"
                    style={{
                      background: CN.well,
                      border: `1px solid ${readNumbersMode || readingScope === "all" ? CN.accent : CN.hairline}`,
                      boxShadow: readNumbersMode || readingScope === "all" ? `0 0 0 1.5px ${CN.accentSoft}` : "none",
                    }}
                  >
                    <button
                      type="button"
                      onClick={handleToggleReadNumbers}
                      aria-pressed={readNumbersMode}
                      aria-label={t("read_nums_btn")}
                      title={readNumbersMode ? t("read_stop_btn") : t("read_nums_btn")}
                      className="h-full pl-2 pr-1.5 inline-flex items-center justify-center gap-1 text-[11px] font-extrabold whitespace-nowrap active:scale-95 transition-all cursor-pointer"
                      style={{
                        background: readNumbersMode ? CN.accent : "transparent",
                        color: readNumbersMode ? "#FFFFFF" : CN.secondary,
                        fontFamily: CN.fontRounded,
                      }}
                    >
                      {readNumbersMode ? (
                        <IcoVolumeOn className="w-3.5 h-3.5 shrink-0" />
                      ) : (
                        <IcoVolumeOff className="w-3.5 h-3.5 shrink-0" />
                      )}
                      <span>{t("read_nums_btn")}</span>
                    </button>
                    <span
                      aria-hidden="true"
                      className="w-px h-4 shrink-0"
                      style={{
                        background: readNumbersMode && readingScope === "all"
                          ? "rgba(255,255,255,0.35)"
                          : readNumbersMode || readingScope === "all"
                            ? CN.accentSoft
                            : CN.hairline,
                      }}
                    />
                    <button
                      type="button"
                      onClick={handleToggleRereadAll}
                      aria-pressed={readingScope === "all"}
                      aria-label={readingScope === "all" ? t("read_stop_btn") : "Đọc lại"}
                      title={readingScope === "all" ? t("read_stop_btn") : "Đọc lại các ô vừa nhập"}
                      className="h-full px-1.5 inline-flex items-center justify-center active:scale-95 transition-all cursor-pointer"
                      style={{
                        background: readingScope === "all" ? CN.accent : readNumbersMode ? CN.accentSoft : "transparent",
                        color: readingScope === "all" ? "#FFFFFF" : readNumbersMode ? CN.accent : CN.secondary,
                      }}
                    >
                      {readingScope === "all" ? (
                        <Square className="w-2.5 h-2.5 fill-current shrink-0" />
                      ) : (
                        <RotateCcw className="w-3 h-3 shrink-0" />
                      )}
                    </button>
                  </div>
                  <button
                    type="button"
                    onClick={() => setShowTodayAudioSettings(p => !p)}
                    aria-pressed={showTodayAudioSettings}
                    aria-label={t("audio_settings_title")}
                    title={t("audio_settings_title")}
                    className="relative w-7 h-7 rounded-full flex items-center justify-center shrink-0 transition-all active:scale-95 cursor-pointer"
                    style={{
                      backgroundColor: showTodayAudioSettings ? CN.ink : CN.well,
                      color: showTodayAudioSettings ? CN.inkInverse : CN.ink,
                    }}
                  >
                    <IcoSliders className="w-3.5 h-3.5" />
                    {!showTodayAudioSettings && todaySpeechRate !== SPEECH_RATE_DEFAULT && (
                      <span
                        className="absolute top-0 right-0 w-2 h-2 rounded-full"
                        style={{ backgroundColor: CN.accent, boxShadow: `0 0 0 1.5px ${CN.surface}` }}
                      />
                    )}
                  </button>
                </>
              )}
            </div>
            <div className="flex items-center gap-1 shrink-0">
              {isCustomJob && !calcType && (
                <div className="flex items-center gap-1 px-2.5 py-1 rounded-full text-[11px] font-bold" style={{ background: CN.accentSoft, color: CN.accent, fontFamily: CN.fontRounded }}>
                  <IcoAlertCircle className="w-3 h-3 shrink-0" />
                  {t("calc_type_choose_btn")}
                </div>
              )}
              {(!isCustomJob || calcType === "kg" || !calcType) && (
                <div
                  className="text-[11px] font-bold tabular-nums px-2 py-1 rounded-full whitespace-nowrap"
                  style={{ background: CN.well, color: CN.secondary, fontFamily: CN.fontRounded }}
                >
                  {columns.length} {t("col_label")}
                </div>
              )}
              {/* Advanced menu */}
              <div className="relative flex flex-col items-center">
                <button
                  onClick={() => setShowAdvMenu(p => !p)}
                  className="w-8 h-8 rounded-full flex items-center justify-center active:scale-95 transition-transform"
                  style={{ background: CN.well, color: CN.ink }}
                  title={t("hint_reset")}
                >
                  <IcoGear className="w-3.5 h-3.5" />
                </button>
                <AnimatePresence>
                  {showAdvMenu && (
                    <>
                      <motion.div
                        initial={{ opacity: 0 }}
                        animate={{ opacity: 1 }}
                        exit={{ opacity: 0 }}
                        onClick={() => setShowAdvMenu(false)}
                        data-popover-backdrop="true"
                        className="fixed inset-0 z-40"
                      />
                      <motion.div
                        initial={{ opacity: 0, scale: 0.92, transformOrigin: "top right" }}
                        animate={{ opacity: 1, scale: 1 }}
                        exit={{ opacity: 0, scale: 0.92 }}
                        className="absolute top-11 right-0 rounded-[22px] py-2 w-52 z-50"
                        style={{ background: CN.surface, boxShadow: CN.dockShadow }}
                      >
                        {workerId && gardenOwnerId && jobType && haiMode !== "ngay" && (
                          <>
                            <KhoanPeriodControls
                              recordDates={(records ?? []).map(r => r.date)}
                              compact
                            />
                            <div className="h-px mx-3 my-1" style={{ background: CN.hairline }} />
                          </>
                        )}
                        {isCustomJob && (
                          <button
                            onClick={() => {
                              setShowAdvMenu(false);
                              requirePin(() => setShowCalcTypeDialog(true));
                            }}
                            className="w-full text-left px-4 py-3 text-[13px] font-bold transition-colors flex items-center gap-2.5"
                            style={{ color: CN.ink, fontFamily: CN.fontRounded }}
                          >
                            <IcoGear className="w-4 h-4 shrink-0" />
                            <div className="flex flex-col min-w-0">
                              <span>{t("change_calc_type_btn")}</span>
                              {calcType && (
                                <span className="text-[11px] font-medium mt-0.5" style={{ color: CN.secondary }}>
                                  {calcType === "ho" ? t("calc_type_label_ho") : calcType === "sao_hecta" ? t("calc_type_label_sao") : calcType === "bao" ? t("calc_type_bao") : calcType === "san_luong_kg" ? t("calc_type_sl_kg") : t("calc_type_label_kg")}
                                </span>
                              )}
                            </div>
                          </button>
                        )}
                        <button
                          onClick={() => {
                            setShowAdvMenu(false);
                            setShowEraseConfirm(true);
                          }}
                          className="w-full text-left px-4 py-3 text-[13px] font-bold transition-colors flex items-center gap-2.5"
                          style={{ color: CN.accent, fontFamily: CN.fontRounded }}
                        >
                          <IcoEraser className="w-4 h-4" />
                          {t("erase_nums")}
                        </button>
                      </motion.div>
                    </>
                  )}
                </AnimatePresence>
              </div>
            </div>
          </div>

          {/* Today Audio Settings Panel (independent from Reconcile) */}
          <AnimatePresence initial={false}>
            {(!isCustomJob || calcType === "kg") && showTodayAudioSettings && (
              <motion.div
                initial={{ height: 0, opacity: 0 }}
                animate={{ height: "auto", opacity: 1 }}
                exit={{ height: 0, opacity: 0 }}
                transition={{ duration: 0.2 }}
                className="overflow-hidden shrink-0"
              >
                <div className="px-3.5 pb-2.5">
                  <div
                    className="rounded-[22px] px-4 py-3.5 space-y-3"
                    style={{ backgroundColor: CN.canvas }}
                  >
                    <div className="flex items-center justify-between gap-2">
                      <div className="flex items-center gap-2 min-w-0">
                        <IcoVolumeOn className="w-4 h-4 shrink-0" style={{ color: CN.accent }} />
                        <span
                          className="text-[13px] font-extrabold truncate"
                          style={{ color: CN.ink, fontFamily: CN.fontRounded }}
                        >
                          {t("audio_settings_title")}
                        </span>
                      </div>
                      <span
                        className="text-[11.5px] font-extrabold tabular-nums px-2.5 py-0.5 rounded-full shrink-0"
                        style={{ backgroundColor: CN.accentSoft, color: CN.accent, fontFamily: CN.fontRounded }}
                      >
                        {formatSpeechRate(todaySpeechRate)}
                      </span>
                    </div>

                    <div className="flex items-center gap-1.5">
                      {[
                        { label: t("audio_speed_slow"), val: 0.7 },
                        { label: t("audio_speed_normal"), val: 1.0 },
                        { label: t("audio_speed_fast"), val: 1.3 },
                        { label: t("audio_speed_very_fast"), val: 1.7 },
                      ].map((preset) => {
                        const active = Math.abs(todaySpeechRate - preset.val) < 0.05;
                        return (
                          <button
                            key={preset.val}
                            type="button"
                            onClick={() => handleChangeTodaySpeechRate(preset.val)}
                            className="flex-1 h-8 px-1.5 rounded-full text-[11px] font-extrabold whitespace-nowrap transition-all active:scale-95 cursor-pointer"
                            style={{
                              backgroundColor: active ? CN.ink : CN.surface,
                              color: active ? CN.inkInverse : CN.secondary,
                              fontFamily: CN.fontRounded,
                            }}
                          >
                            {preset.label}
                          </button>
                        );
                      })}
                    </div>

                    <div className="space-y-1.5">
                      <div className="flex items-center justify-between text-[11px] font-bold" style={{ color: CN.secondary, fontFamily: CN.fontRounded }}>
                        <span>{t("audio_speed_slow")}</span>
                        <span>{t("audio_speed_label")}</span>
                        <span>{t("audio_speed_fast")}</span>
                      </div>
                      <input
                        type="range"
                        min={SPEECH_RATE_MIN}
                        max={SPEECH_RATE_MAX}
                        step={SPEECH_RATE_STEP}
                        value={todaySpeechRate}
                        onChange={(e) => handleChangeTodaySpeechRate(parseFloat(e.target.value))}
                        className="w-full h-2 rounded-full cursor-pointer"
                        style={{ accentColor: CN.accent }}
                        aria-label={t("audio_speed_label")}
                      />
                    </div>

                    <div className="flex justify-end">
                      <button
                        type="button"
                        onClick={handleTestTodaySpeechRate}
                        className="h-8 px-3.5 rounded-full inline-flex items-center gap-1.5 text-[11.5px] font-extrabold transition-transform active:scale-95 cursor-pointer"
                        style={{ backgroundColor: CN.accent, color: "#FFFFFF", fontFamily: CN.fontRounded }}
                      >
                        <IcoVolumeOn className="w-3.5 h-3.5" />
                        {t("audio_test_btn")}
                      </button>
                    </div>
                  </div>
                </div>
              </motion.div>
            )}
          </AnimatePresence>

          {(!isCustomJob || calcType === "kg") && (
            <div className="px-3.5 pb-2.5 flex flex-col items-start gap-1">
              <div className="w-full flex items-center justify-between gap-2 pl-1">
                <span
                  className="text-[10.5px] font-bold leading-none"
                  style={{ color: CN.secondary, fontFamily: CN.fontRounded }}
                >
                  {t("bag_preset_group_label")}
                </span>
                {readNumbersMode && (
                  <span
                    className="inline-flex items-center gap-1 text-[10px] font-bold leading-none truncate"
                    style={{ color: CN.accent, fontFamily: CN.fontRounded }}
                  >
                    <IcoVolumeOn className="w-3 h-3 shrink-0" />
                    <span className="truncate">{t("read_nums_on_hint")}</span>
                  </span>
                )}
              </div>
              <div
                className="inline-flex items-center gap-1 max-w-full overflow-x-auto hide-scrollbar rounded-full p-1"
                style={{
                  background: CN.canvas,
                  border: `1px solid ${CN.hairline}`,
                }}
              >
                {allBagPresets.map((w) => {
                  const active = pendingBagWeight === w;
                  return (
                    <button
                      key={w}
                      type="button"
                      onMouseDown={(e) => e.preventDefault()}
                      onClick={() => toggleNextBagWeight(w)}
                      className="h-[22px] min-w-[26px] px-2 rounded-full text-[11px] font-extrabold tabular-nums whitespace-nowrap shrink-0 active:scale-95 transition-all"
                      style={{
                        background: active ? CN.accent : CN.surface,
                        color: active ? "#FFFFFF" : CN.ink,
                        fontFamily: CN.fontRounded,
                        boxShadow: active ? `0 0 0 1.5px ${CN.accentSoft}` : "none",
                      }}
                      aria-pressed={active}
                      aria-label={`${formatBagCount(w)} ${t("bao_unit")}`}
                    >
                      {formatBagCount(w)}
                    </button>
                  );
                })}
                <button
                  type="button"
                  onClick={handleOpenAddBagDialog}
                  className="w-[22px] h-[22px] rounded-full inline-flex items-center justify-center shrink-0 active:scale-95 transition-transform"
                  style={{ background: CN.surface, color: CN.ink }}
                  aria-label="Thêm số bao tùy chỉnh"
                  title="Thêm số bao tùy chỉnh"
                >
                  <IcoPlus className="w-2.5 h-2.5" />
                </button>
              </div>
            </div>
          )}

          {/* ── Custom job input modes ── */}
          {isCustomJob && !calcType && (
            <div className="px-6 py-8 text-center space-y-4">
              <div className="w-14 h-14 rounded-full mx-auto flex items-center justify-center" style={{ background: CN.accentSoft }}>
                <IcoAlertCircle className="w-7 h-7" style={{ color: CN.accent }} />
              </div>
              <p className="font-semibold text-[14px]" style={{ color: CN.text, fontFamily: CN.fontBody }}>{t("calc_type_required")}</p>
              <button onClick={() => requirePin(() => setShowCalcTypeDialog(true))}
                className="px-6 py-3 rounded-full font-bold text-[14px] transition-all active:scale-[0.98]"
                style={{ background: CN.accent, color: "#FFFFFF", fontFamily: CN.fontRounded }}>
                {t("calc_type_choose_btn")}
              </button>
            </div>
          )}
          {isCustomJob && (calcType === "ho" || calcType === "bao" || calcType === "san_luong_kg") && (
            <>
              <div className="px-4 pb-4 space-y-3">
                <div className="grid grid-cols-2 gap-3">
                  <div className="rounded-[24px] p-4 text-center" style={{ background: CN.canvas }}>
                    <label className="text-[12px] font-semibold block mb-2" style={{ color: CN.secondary, fontFamily: CN.fontBody }}>
                      {calcType === "bao" ? t("bao_count_label") : calcType === "san_luong_kg" ? t("sl_kg_count_label") : t("ho_count_label")}
                    </label>
                    <input type="number" inputMode="numeric" min="0"
                      value={holeCount || ''}
                      onChange={e => { if (!workerId || !gardenOwnerId) { showValidation(t(!workerId ? (isCustomJob ? "val_need_worker_khoan" : "val_need_worker_hai") : "val_need_garden")); return; } didHoEdit.current = true; setHoleCount(Math.max(0, Number(e.target.value) || 0)); }}
                      className="w-full text-center text-[32px] font-extrabold tabular-nums bg-transparent outline-none"
                      style={{ color: CN.ink, fontFamily: CN.fontRounded }}
                      placeholder="0" />
                    <p className="text-[12px] mt-1 font-medium" style={{ color: CN.tertiary, fontFamily: CN.fontBody }}>
                      {calcType === "bao" ? t("bao_unit") : calcType === "san_luong_kg" ? "kg" : t("ho_unit")}
                    </p>
                  </div>
                  <div className="rounded-[24px] p-4 text-center" style={{ background: CN.canvas }}>
                    <label className="text-[12px] font-semibold block mb-2" style={{ color: CN.secondary, fontFamily: CN.fontBody }}>
                      {calcType === "bao" ? t("bao_price_label") : calcType === "san_luong_kg" ? t("sl_kg_price_label") : t("ho_price_label")}
                    </label>
                    <input type="number" inputMode="decimal" min="0" step="0.1"
                      value={pricePerHole || ''}
                      onChange={e => { if (!workerId || !gardenOwnerId) { showValidation(t(!workerId ? (isCustomJob ? "val_need_worker_khoan" : "val_need_worker_hai") : "val_need_garden")); return; } didHoEdit.current = true; setPricePerHole(Math.max(0, Number(e.target.value) || 0)); }}
                      className="w-full text-center text-[32px] font-extrabold tabular-nums bg-transparent outline-none"
                      style={{ color: CN.ink, fontFamily: CN.fontRounded }}
                      placeholder="0" />
                    <p className="text-[12px] mt-1 font-medium" style={{ color: CN.tertiary, fontFamily: CN.fontBody }}>
                      {t("currency_nghin")} / {calcType === "bao" ? t("bao_unit") : calcType === "san_luong_kg" ? "kg" : t("ho_unit")}
                    </p>
                  </div>
                </div>
                <>
                <div className="rounded-[24px] p-4" style={{ background: CN.canvas }}>
                  <label className="text-[12px] font-semibold block mb-3" style={{ color: CN.secondary, fontFamily: CN.fontBody }}>{calcType === "ho" ? t("garden_label_lc") : calcType === "bao" ? t("lc_owner_fallback") : t("garden_label")}</label>
                  <div className="flex flex-wrap gap-2">
                    {(gardenOwners as any[])?.map((g: any) => (
                      <button key={g.id}
                        onClick={async () => {
                          setGardenOwnerId(g.id);
                          saveHoSession(jobType!, selectedDate, { workerIds: hoWorkerIds, gardenId: g.id }, calcType);
                          saveHoCount(jobType!, selectedDate, hoWorkerIds, { holeCount, pricePerHole }, calcType);
                          if (hoWorkerIds.length > 0 && holeCount > 0) {
                            try {
                              saveKhoanExtra(jobType!, hoWorkerIds[0], g.id, selectedDate, { holeCount, pricePerHole, workerCount: hoWorkerIds.length || 1 }, calcType);
                              await createMutation.mutateAsync({ data: { workerId: hoWorkerIds[0], gardenOwnerId: g.id, date: selectedDate, columns: [[holeCount]], jobType: jobType ?? undefined, calcType: calcType ?? undefined } });
                              queryClient.invalidateQueries({ queryKey: getGetRecordsQueryKey() });
                            } catch {}
                          }
                        }}
                        className="pl-2 pr-3.5 py-1.5 rounded-full text-[13px] font-bold transition-all flex items-center gap-2 active:scale-95"
                        style={{
                          background: gardenOwnerId === g.id ? CN.ink : CN.surface,
                          color: gardenOwnerId === g.id ? CN.surface : CN.ink,
                          fontFamily: CN.fontRounded,
                        }}
                      >
                        <OwnerAvatarIcon size={22} onWell={gardenOwnerId === g.id} ownerId={g.id} />
                        {g.name}
                      </button>
                    ))}
                    {!(gardenOwners as any[])?.length && (
                      <p className="text-[12px] italic" style={{ color: CN.tertiary }}>{t("no_gardens_ho")}</p>
                    )}
                  </div>
                </div>
                <div className="rounded-[24px] p-4" style={{ background: CN.canvas }}>
                  <label className="text-[12px] font-semibold block mb-3" style={{ color: CN.secondary, fontFamily: CN.fontBody }}>
                    {t("worker_label_khoan")}
                    <span className="font-normal ml-1" style={{ color: CN.tertiary }}>{t("ho_worker_double_tap_hint")}</span>
                  </label>
                  <div className="flex flex-wrap gap-2">
                    {(workers as any[])?.map((w: any) => {
                      const sel = hoWorkerIds.includes(w.id);
                      return (
                        <button key={w.id}
                          onClick={() => {
                            let next: number[];
                            if (lamChung) {
                              next = sel
                                ? hoWorkerIds.filter(id => id !== w.id)
                                : [...hoWorkerIds, w.id];
                              if (next.length === 0) next = [w.id];
                            } else {
                              const now = Date.now();
                              const last = hoLastTap.current;
                              const isDoubleTap = last && last.id === w.id && now - last.time < 350;
                              hoLastTap.current = { id: w.id, time: now };

                              if (isDoubleTap) {
                                next = sel
                                  ? hoWorkerIds.filter(id => id !== w.id)
                                  : [...hoWorkerIds, w.id];
                                const msg = next.length > 1
                                  ? `Đã chọn tốp ${next.length}`
                                  : next.length === 1 ? "Chỉ 1 người" : "Bỏ chọn";
                                setHoToast(msg);
                                setTimeout(() => setHoToast(null), 2000);
                              } else {
                                next = [w.id];
                              }
                            }

                            const c = loadHoCount(jobType!, selectedDate, next, calcType);
                            setHoleCount(c.holeCount ?? 0);
                            setPricePerHole(c.pricePerHole ?? 0);
                            didHoEdit.current = false;

                            setHoWorkerIds(next);
                            setWorkerId(next[0] ?? null);
                            setWorkerCount(next.length || 1);
                            saveHoSession(jobType!, selectedDate, { workerIds: next, gardenId: gardenOwnerId ?? undefined }, calcType);

                            if (next.length > 0 && gardenOwnerId && (c.holeCount ?? 0) > 0) {
                              saveKhoanExtra(jobType!, next[0], gardenOwnerId, selectedDate, { holeCount: c.holeCount ?? 0, pricePerHole: c.pricePerHole ?? 0, workerCount: next.length || 1 }, calcType);
                              createMutation.mutateAsync({ data: { workerId: next[0], gardenOwnerId, date: selectedDate, columns: [[c.holeCount ?? 0]], jobType: jobType ?? undefined } })
                                .then(() => queryClient.invalidateQueries({ queryKey: getGetRecordsQueryKey() }))
                                .catch(() => {});
                            }
                          }}
                          className="pl-2 pr-3.5 py-1.5 rounded-full text-[13px] font-bold transition-all flex items-center gap-2 active:scale-95"
                          style={{
                            background: sel ? CN.ink : CN.surface,
                            color: sel ? CN.surface : CN.ink,
                            fontFamily: CN.fontRounded,
                          }}
                        >
                          <WorkerAvatarIcon size={22} inverted={sel} workerId={w.id} />
                          <span>{w.name}</span>
                          {sel && <Check className="w-3.5 h-3.5 shrink-0" strokeWidth={2.6} />}
                        </button>
                      );
                    })}
                    {!(workers as any[])?.length && (
                      <p className="text-[12px] italic" style={{ color: CN.tertiary }}>{t("no_workers_ho")}</p>
                    )}
                  </div>
                  {hoWorkerIds.length > 1 && (
                    <p className="text-[12px] font-bold mt-2.5 text-center" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                      {hoWorkerIds.length} {t("ho_split_hint")}
                    </p>
                  )}
                  <div className="mt-3 pt-3 flex items-center justify-between" style={{ borderTop: `1px solid ${CN.hairline}` }}>
                    <div>
                      <span className="text-[13px] font-bold" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>{t("lam_chung_label")}</span>
                      <p className="text-[11px] mt-0.5" style={{ color: CN.secondary, fontFamily: CN.fontBody }}>{t("lam_chung_hint")}</p>
                    </div>
                    <div className="flex flex-col items-center gap-1">
                      <p className="text-[10px] font-bold" style={{ color: lamChung ? CN.accent : CN.tertiary, fontFamily: CN.fontRounded }}>
                        {lamChung ? t("lam_chung_on") : t("lam_chung_off")}
                      </p>
                      <button
                        onClick={() => {
                          const next = !lamChung;
                          setLamChung(next);
                          if (jobType) {
                            saveLamChung(jobType, selectedDate, next, calcType);
                            if (hoWorkerIds.length > 0 && gardenOwnerId) {
                              saveKhoanExtra(jobType, hoWorkerIds[0], gardenOwnerId, selectedDate, { lamChung: next }, calcType);
                              saveHoSession(jobType, selectedDate, { workerIds: hoWorkerIds, gardenId: gardenOwnerId }, calcType);
                            }
                          }
                        }}
                        className="relative w-12 h-7 rounded-full overflow-hidden transition-colors duration-200"
                        style={{ background: lamChung ? CN.ink : CN.well }}
                      >
                        <span
                          className="absolute top-1 left-0 w-5 h-5 rounded-full transition-transform duration-200"
                          style={{ background: CN.surface, transform: lamChung ? "translateX(24px)" : "translateX(4px)" }}
                        />
                      </button>
                    </div>
                  </div>
                </div>
                </>
              </div>
              <div className="mx-4 mb-3 p-5 rounded-[26px] text-center" style={{ background: CN.cardInkBg, color: CN.cardInkFg }}>
                <p className="text-[12px] font-semibold mb-1" style={{ color: CN.cardInkMuted, fontFamily: CN.fontBody }}>{t("today_khoan_total")}</p>
                <p className="text-[40px] font-extrabold tabular-nums leading-none" style={{ fontFamily: CN.fontRounded }}>
                  {holeCount}{" "}
                  <span className="text-[16px] font-semibold" style={{ color: CN.cardInkMuted }}>
                    {calcType === "bao" ? t("bao_unit") : calcType === "san_luong_kg" ? "kg" : t("ho_unit")}
                  </span>
                </p>
                {pricePerHole > 0 && holeCount > 0 && (
                  <>
                    <p className="text-[13px] mt-2 font-semibold tabular-nums" style={{ color: CN.cardInkMuted }}>
                      {holeCount} × {pricePerHole} {t("currency_nghin")} ={" "}
                      <span className="font-extrabold" style={{ color: CN.accent }}>
                        {(holeCount * pricePerHole * 1000).toLocaleString("vi-VN")} đ
                      </span>
                    </p>
                    {hoWorkerIds.length > 1 && (
                      <>
                        <p className="text-[12px] mt-1" style={{ color: CN.cardInkMuted }}>÷ {hoWorkerIds.length} {t("worker_unit_person")} ({t("doi_label")})</p>
                        <p className="text-[15px] font-extrabold tabular-nums mt-1" style={{ color: CN.cardInkFg, fontFamily: CN.fontRounded }}>
                          {t("per_person_label")}: {Math.round((holeCount * pricePerHole * 1000) / hoWorkerIds.length).toLocaleString("vi-VN")} đ
                        </p>
                      </>
                    )}
                  </>
                )}
              </div>
              <div className="px-4 pb-4 pt-1 flex items-center justify-center min-h-[38px]">
                {autoSaveStatus === "saving" && (
                  <span className="flex items-center gap-1.5 text-[12px] font-medium" style={{ color: CN.secondary }}>
                    <div className="w-3.5 h-3.5 border-2 rounded-full animate-spin" style={{ borderColor: CN.well, borderTopColor: CN.ink }} />
                    {t("auto_saving")}
                  </span>
                )}
                {autoSaveStatus === "saved" && (
                  <span className="flex items-center gap-1.5 text-[12px] font-bold" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                    <CheckCircle className="w-3.5 h-3.5" />
                    {t("auto_saved")}
                  </span>
                )}
                {autoSaveStatus === "idle" && (!workerId || !gardenOwnerId) && (
                  <span className="text-[12px]" style={{ color: CN.tertiary }}>{t("auto_save_hint")}</span>
                )}
              </div>
            </>
          )}
          {isCustomJob && calcType === "sao_hecta" && (
            <>
              <div className="px-4 pb-4 space-y-3">
                <div className="grid grid-cols-2 gap-3">
                  <div className="rounded-[24px] p-4 text-center" style={{ background: CN.canvas }}>
                    <label className="text-[12px] font-semibold block mb-2" style={{ color: CN.secondary, fontFamily: CN.fontBody }}>{t("sao_area_label")}</label>
                    <input type="number" inputMode="decimal" min="0" step="0.1"
                      value={areaValue || ''}
                      onChange={e => { if (!workerId || !gardenOwnerId) { showValidation(t(!workerId ? (isCustomJob ? "val_need_worker_khoan" : "val_need_worker_hai") : "val_need_garden")); return; } didSaoEdit.current = true; setAreaValue(Math.max(0, Number(e.target.value) || 0)); }}
                      className="w-full text-center text-[32px] font-extrabold tabular-nums bg-transparent outline-none"
                      style={{ color: CN.ink, fontFamily: CN.fontRounded }}
                      placeholder="0" />
                    <div className="flex justify-center gap-1.5 mt-2">
                      {(["met", "sao", "hecta"] as const).map(u => (
                        <button key={u} onClick={() => { if (!workerId || !gardenOwnerId) return; didSaoEdit.current = true; setAreaUnit(u); }}
                          className="text-[11px] font-bold px-2.5 py-1 rounded-full transition-colors"
                          style={areaUnit === u
                            ? { background: CN.ink, color: CN.surface, fontFamily: CN.fontRounded }
                            : { background: CN.surface, color: CN.secondary, fontFamily: CN.fontRounded }}>
                          {t(`unit_${u}` as any)}
                        </button>
                      ))}
                    </div>
                  </div>
                  <div className="rounded-[24px] p-4 text-center" style={{ background: CN.canvas }}>
                    <label className="text-[12px] font-semibold block mb-2" style={{ color: CN.secondary, fontFamily: CN.fontBody }}>{t("sao_price_label")}</label>
                    <input
                      type="number" inputMode="decimal" min="0" step="1"
                      value={(pricePerArea > 0) ? pricePerArea : ''}
                      onChange={e => {
                        if (!workerId || !gardenOwnerId) { showValidation(t(!workerId ? (isCustomJob ? "val_need_worker_khoan" : "val_need_worker_hai") : "val_need_garden")); return; }
                        didSaoEdit.current = true;
                        const v = parseFloat(e.target.value);
                        if (!isNaN(v) && v > 0) setPricePerArea(v);
                        else if (e.target.value === '') setPricePerArea(0);
                      }}
                      className="w-full text-center text-[32px] font-extrabold tabular-nums bg-transparent outline-none"
                      style={{ color: CN.ink, fontFamily: CN.fontRounded }}
                      placeholder="0"
                    />
                    <p className="text-[11px] mt-2 font-medium" style={{ color: CN.tertiary, fontFamily: CN.fontBody }}>{t("currency_nghin")} đ/{t("unit_met")}·{t("unit_sao")}·{t("unit_hecta")}</p>
                  </div>
                </div>
                <div className="rounded-[24px] p-4" style={{ background: CN.canvas }}>
                  <label className="text-[12px] font-semibold block mb-3 text-center" style={{ color: CN.secondary, fontFamily: CN.fontBody }}>{t("sao_workers_label")}</label>
                  <div className="flex items-center justify-center gap-4">
                    <button onClick={() => { if (!workerId || !gardenOwnerId) return; didSaoEdit.current = true; setWorkerCount(w => Math.max(1, w - 1)); }}
                      className="w-11 h-11 rounded-full font-extrabold text-2xl transition-transform active:scale-95"
                      style={{ background: CN.surface, color: CN.ink, fontFamily: CN.fontRounded }}>−</button>
                    <input
                      type="number"
                      inputMode="numeric"
                      min="1"
                      value={workerCount}
                      onChange={e => {
                        if (!workerId || !gardenOwnerId) return;
                        didSaoEdit.current = true;
                        const v = parseInt(e.target.value, 10);
                        if (!isNaN(v) && v >= 1) setWorkerCount(v);
                        else if (e.target.value === "") setWorkerCount(1);
                      }}
                      className="text-[32px] font-extrabold tabular-nums w-16 text-center bg-transparent outline-none"
                      style={{ color: CN.ink, fontFamily: CN.fontRounded }}
                    />
                    <button onClick={() => { if (!workerId || !gardenOwnerId) return; didSaoEdit.current = true; setWorkerCount(w => w + 1); }}
                      className="w-11 h-11 rounded-full font-extrabold text-2xl transition-transform active:scale-95"
                      style={{ background: CN.ink, color: CN.surface, fontFamily: CN.fontRounded }}>+</button>
                  </div>
                  <p className="text-center text-[12px] mt-2" style={{ color: CN.tertiary }}>{t("worker_unit_person")}</p>
                </div>
              </div>
              <div className="mx-4 mb-3 p-5 rounded-[26px] text-center" style={{ background: CN.cardInkBg, color: CN.cardInkFg }}>
                <p className="text-[12px] font-semibold mb-1" style={{ color: CN.cardInkMuted, fontFamily: CN.fontBody }}>{t("today_khoan_total")}</p>
                {pricePerArea > 0 ? (
                  <>
                    <p className="text-[38px] font-extrabold tabular-nums leading-none" style={{ fontFamily: CN.fontRounded }}>
                      {(pricePerArea * 1000).toLocaleString("vi-VN")} <span className="text-[16px] font-semibold" style={{ color: CN.cardInkMuted }}>đ</span>
                    </p>
                    {workerCount > 1 && (
                      <>
                        <p className="text-[12px] mt-1.5" style={{ color: CN.cardInkMuted }}>÷ {workerCount} {t("worker_unit_person")}</p>
                        <p className="text-[15px] font-extrabold tabular-nums mt-1" style={{ color: CN.accent, fontFamily: CN.fontRounded }}>
                          {t("per_person_label")}: {Math.round((pricePerArea * 1000) / workerCount).toLocaleString("vi-VN")} đ
                        </p>
                      </>
                    )}
                  </>
                ) : (
                  <p className="text-[38px] font-extrabold tabular-nums leading-none" style={{ fontFamily: CN.fontRounded }}>{areaValue} <span className="text-[16px] font-semibold" style={{ color: CN.cardInkMuted }}>{t(`unit_${areaUnit}` as any)}</span></p>
                )}
              </div>
              <div className="px-4 pb-4 pt-1 flex items-center justify-center min-h-[38px]">
                {autoSaveStatus === "saving" && (
                  <span className="flex items-center gap-1.5 text-[12px] font-medium" style={{ color: CN.secondary }}>
                    <div className="w-3.5 h-3.5 border-2 rounded-full animate-spin" style={{ borderColor: CN.well, borderTopColor: CN.ink }} />
                    {t("auto_saving")}
                  </span>
                )}
                {autoSaveStatus === "saved" && (
                  <span className="flex items-center gap-1.5 text-[12px] font-bold" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                    <CheckCircle className="w-3.5 h-3.5" />
                    {t("auto_saved")}
                  </span>
                )}
                {autoSaveStatus === "idle" && (!workerId || !gardenOwnerId) && (
                  <span className="text-[12px]" style={{ color: CN.tertiary }}>{t("auto_save_hint")}</span>
                )}
              </div>
            </>
          )}
          {(!isCustomJob || calcType === "kg") && (<>
          {/* Column delete hint bar */}
          <AnimatePresence>
            {colToDelete !== null && (
              <motion.div
                initial={{ opacity: 0, height: 0 }}
                animate={{ opacity: 1, height: "auto" }}
                exit={{ opacity: 0, height: 0 }}
                className="overflow-hidden"
              >
                <div className="mx-4 mb-2 px-4 py-2.5 rounded-[18px] flex items-center gap-2" style={{ background: CN.accentSoft }}>
                  <Trash2 className="w-4 h-4 shrink-0" style={{ color: CN.accent }} />
                  <span className="text-[12px] font-bold flex-1" style={{ color: CN.accent, fontFamily: CN.fontRounded }}>
                    {t("delete_col")} {colToDelete + 1}?
                  </span>
                  <button
                    onClick={() => { setShowDeleteColConfirm(true); }}
                    className="px-3.5 py-1.5 text-[12px] font-bold rounded-full active:scale-95 transition-transform"
                    style={{ background: CN.accent, color: "#FFFFFF", fontFamily: CN.fontRounded }}
                  >
                    {t("delete_col")}
                  </button>
                  <button
                    onClick={() => setColToDelete(null)}
                    className="p-1.5 rounded-full"
                    style={{ color: CN.accent }}
                  >
                    <X className="w-3.5 h-3.5" />
                  </button>
                </div>
              </motion.div>
            )}
          </AnimatePresence>

          <div className="px-3 pb-4 overflow-x-auto hide-scrollbar snap-x snap-mandatory">
            <div
              className="flex gap-2 min-w-max px-0.5"
              onPointerDown={handleCellGridPointerDown}
              onPointerMove={handleCellGridPointerMove}
            >
              <AnimatePresence>
                {columns.map((col, cIdx) => {
                  const colTotal = calculateColumnTotal(col);
                  const baseColBags = computeColBagsFromCells(columns, colCellBags)[cIdx] ?? 0;
                  const hasPendingInCol = pendingTarget?.c === cIdx && pendingBagWeight !== null;
                  const displayBagCount = hasPendingInCol
                    ? Math.round((baseColBags + pendingBagWeight) * 100) / 100
                    : baseColBags;
                  const isDel = colToDelete === cIdx;
                  const isReadingCol = readingScope === cIdx;
                  const isColHeadSpeaking = speakingCellKey === `col-head-${cIdx}`;
                  const isColSumSpeaking = speakingCellKey === `col-sum-${cIdx}`;
                  return (
                    <motion.div initial={{ opacity: 0, x: 20 }} animate={{ opacity: 1, x: 0 }} key={`col-${cIdx}`}
                      className="w-[96px] shrink-0 snap-center rounded-[18px] p-1.5"
                      style={{ background: isDel ? CN.accentSoft : CN.canvas }}
                    >
                      <div
                        className="flex items-center justify-center gap-1 h-7 pl-2 pr-1 rounded-[10px] mb-1.5 select-none cursor-pointer transition-all"
                        style={{
                          background: isDel
                            ? CN.accent
                            : isColHeadSpeaking
                              ? CN.accent
                              : displayBagCount > 0
                                ? CN.accentSoft
                                : CN.well,
                          boxShadow: isColHeadSpeaking && !isDel
                            ? `0 0 0 1.5px ${CN.accentSoft}`
                            : hasPendingInCol && !isDel
                              ? `0 0 0 1.5px ${CN.accent}`
                              : "none",
                        }}
                        onMouseDown={() => startColPress(cIdx)}
                        onMouseUp={endColPress}
                        onMouseLeave={endColPress}
                        onTouchStart={() => startColPress(cIdx)}
                        onTouchEnd={endColPress}
                        title="Giữ để xoá cột"
                      >
                        <span
                          className="text-[11px] font-extrabold leading-none tabular-nums min-w-0 truncate"
                          style={{
                            color: isDel || isColHeadSpeaking
                              ? "#FFFFFF"
                              : displayBagCount > 0
                                ? CN.accent
                                : CN.secondary,
                            fontFamily: CN.fontRounded,
                          }}
                        >
                          {formatBagCount(displayBagCount)} {t("bao_unit")}
                        </span>
                        <button
                          type="button"
                          onPointerDown={(e) => e.stopPropagation()}
                          onMouseDown={(e) => e.stopPropagation()}
                          onMouseUp={(e) => e.stopPropagation()}
                          onTouchStart={(e) => e.stopPropagation()}
                          onTouchEnd={(e) => e.stopPropagation()}
                          onClick={(e) => {
                            e.stopPropagation();
                            handleToggleReadColumn(cIdx);
                          }}
                          aria-pressed={isReadingCol}
                          aria-label={isReadingCol ? t("read_stop_btn") : `Đọc cột ${cIdx + 1}`}
                          title={isReadingCol ? t("read_stop_btn") : `Đọc cột ${cIdx + 1}`}
                          className="w-5 h-5 rounded-[7px] flex items-center justify-center shrink-0 active:scale-90 transition-all cursor-pointer"
                          style={{
                            background: isReadingCol
                              ? "#FFFFFF"
                              : isDel || isColHeadSpeaking
                                ? "rgba(255,255,255,0.22)"
                                : "rgba(0,0,0,0.06)",
                            color: isReadingCol
                              ? CN.accent
                              : isDel || isColHeadSpeaking
                                ? "#FFFFFF"
                                : displayBagCount > 0
                                  ? CN.accent
                                  : CN.secondary,
                          }}
                        >
                          {isReadingCol ? (
                            <Square className="w-2.5 h-2.5 fill-current" />
                          ) : (
                            <Volume2 className="w-3 h-3" />
                          )}
                        </button>
                      </div>
                      <div className="space-y-1" style={readNumbersMode ? { touchAction: "none" } : undefined}>
                        {col.map((val, rIdx) => {
                          const cellWeight = normalizeBagValue(colCellBags[cIdx]?.[rIdx]) || 1;
                          const isPendingCell = hasPendingInCol && pendingTarget?.r === rIdx;
                          const cellKey = `${cIdx}-${rIdx}`;
                          const isSpeakingThis = speakingCellKey === cellKey;
                          const isSwipeQueued = !isSpeakingThis && swipeHighlightKeys.has(cellKey);
                          const badgeWeight = val > 0 && cellWeight !== 1
                            ? cellWeight
                            : isPendingCell && pendingBagWeight !== null
                              ? pendingBagWeight
                              : null;
                          return (
                            <div key={`cell-${cIdx}-${rIdx}`} className="relative">
                              <input
                                type="text"
                                inputMode="decimal"
                                enterKeyHint="next"
                                autoComplete="off"
                                value={val || ''}
                                onChange={(e) => {
                                  const raw = e.target.value;
                                  const digits = stripNonDigits(raw);
                                  const nextNum = digits ? Number(digits) : 0;
                                  updateCell(cIdx, rIdx, nextNum);
                                  if (hasCellSeparator(raw)) {
                                    flushPendingSpeak(cellKey);
                                    focusNextCell({
                                      colAttr: "data-col",
                                      rowAttr: "data-row",
                                      col: cIdx,
                                      row: rIdx,
                                      rowCount: col.length,
                                      colCount: columns.length,
                                      onAddColumn: addColumn,
                                    });
                                    return;
                                  }
                                  if (readNumbersMode) {
                                    scheduleSpeakOnInput(cIdx, rIdx, nextNum);
                                  }
                                }}
                                data-col={cIdx} data-row={rIdx}
                                onKeyDown={(e) => {
                                  if (isCellAdvanceKey(e.key)) {
                                    e.preventDefault();
                                    flushPendingSpeak(cellKey);
                                    focusNextCell({
                                      colAttr: "data-col",
                                      rowAttr: "data-row",
                                      col: cIdx,
                                      row: rIdx,
                                      rowCount: col.length,
                                      colCount: columns.length,
                                      onAddColumn: addColumn,
                                    });
                                    return;
                                  }
                                  if (isCellPrevKey(e.key)) {
                                    e.preventDefault();
                                    flushPendingSpeak(cellKey);
                                    focusPrevCell({
                                      colAttr: "data-col",
                                      rowAttr: "data-row",
                                      col: cIdx,
                                      row: rIdx,
                                      getRowCount: (idx) => columns[idx]?.length ?? 0,
                                    });
                                    return;
                                  }
                                  if (e.ctrlKey || e.metaKey || e.altKey) return;
                                  if (e.key.length === 1 && !/[0-9]/.test(e.key)) e.preventDefault();
                                }}
                                className="w-full h-9 text-center text-[15px] font-bold tabular-nums rounded-[11px] outline-none transition-all"
                                style={{
                                  background: isSpeakingThis || isSwipeQueued ? CN.accentSoft : CN.surface,
                                  color: isSpeakingThis ? CN.accent : CN.ink,
                                  fontFamily: CN.fontRounded,
                                  touchAction: readNumbersMode ? "none" : undefined,
                                  boxShadow: isSpeakingThis
                                    ? `0 0 0 2px ${CN.accent}`
                                    : isSwipeQueued
                                      ? `0 0 0 1.5px ${CN.accent}`
                                      : isPendingCell
                                        ? `0 0 0 1.5px ${CN.accent}`
                                        : "none",
                                }}
                                onFocus={e => {
                                  flushPendingSpeak();
                                  setFocusedCell({ c: cIdx, r: rIdx });
                                  e.target.style.boxShadow = `0 0 0 2px ${isPendingCell || isSpeakingThis || isSwipeQueued ? CN.accent : CN.ink}`;
                                }}
                                onBlur={e => {
                                  flushPendingSpeak(cellKey);
                                  if (isSpeakingThis || isSwipeQueued) return;
                                  e.target.style.boxShadow = isPendingCell ? `0 0 0 1.5px ${CN.accent}` : "none";
                                }}
                                placeholder="—"
                              />
                              {badgeWeight !== null && (
                                <span
                                  className="pointer-events-none absolute top-0.5 right-1 text-[8px] font-black leading-none px-1 py-0.5 rounded-full tabular-nums"
                                  style={{
                                    background: isPendingCell ? CN.accent : CN.accentSoft,
                                    color: isPendingCell ? "#FFFFFF" : CN.accent,
                                    fontFamily: CN.fontRounded,
                                  }}
                                >
                                  {formatBagCount(badgeWeight)}
                                </span>
                              )}
                            </div>
                          );
                        })}
                      </div>
                      <div className="mt-1.5 pt-1.5" style={{ borderTop: `1px solid ${CN.hairline}` }}>
                        <div
                          className="text-center text-[12px] font-extrabold tabular-nums rounded-[8px] py-0.5 transition-all"
                          style={{
                            color: isColSumSpeaking ? CN.accent : CN.ink,
                            background: isColSumSpeaking ? CN.accentSoft : "transparent",
                            boxShadow: isColSumSpeaking ? `0 0 0 1.5px ${CN.accent}` : "none",
                            fontFamily: CN.fontRounded,
                          }}
                        >
                          {colTotal} <span className="text-[10px] font-semibold" style={{ color: isColSumSpeaking ? CN.accent : CN.secondary }}>kg</span>
                        </div>
                      </div>
                    </motion.div>
                  );
                })}
              </AnimatePresence>
              <button
                onClick={addColumn}
                className="w-[78px] shrink-0 flex flex-col items-center justify-center gap-1.5 rounded-[18px] active:scale-95 transition-all"
                style={{
                  border: `2px dashed ${CN.hairline}`,
                  color: CN.secondary,
                  minHeight: "120px",
                }}
              >
                <div className="w-8 h-8 rounded-full flex items-center justify-center" style={{ background: CN.well, color: CN.ink }}>
                  <Plus className="w-4 h-4" />
                </div>
                <span className="text-[11px] font-bold" style={{ fontFamily: CN.fontRounded }}>{t("add_col")}</span>
              </button>
            </div>
          </div>

          {/* Daily Total — Ink Summary Card */}
          <div
            className="mx-4 mb-3 px-5 py-5 rounded-[26px] transition-all"
            style={{
              background: CN.cardInkBg,
              color: CN.cardInkFg,
              boxShadow: speakingCellKey === "grand-total" ? `0 0 0 2.5px ${CN.accent}` : "none",
            }}
          >
            <div className="flex items-center justify-center gap-4">
              <div className="text-center">
                <p className="text-[12px] font-semibold" style={{ color: CN.cardInkMuted, fontFamily: CN.fontBody }}>{t("daily_total")}</p>
                <p className="text-[44px] font-extrabold tabular-nums leading-none mt-1 tracking-[-0.03em]" style={{ fontFamily: CN.fontRounded }}>
                  {dailyTotal}
                  <span className="text-[16px] font-semibold ml-1.5" style={{ color: CN.cardInkMuted }}>kg</span>
                </p>
                {SHOW_TODAY_BAG_BADGE && dailyTotalBags > 0 && (
                  <div className="mt-2 inline-flex items-center gap-1.5 px-3 py-1 rounded-full text-[12px] font-extrabold tabular-nums"
                    style={{ background: "rgba(255,255,255,0.12)", color: CN.cardInkFg, fontFamily: CN.fontRounded }}
                  >
                    <span className="w-1.5 h-1.5 rounded-full" style={{ background: CN.accent }} />
                    {formatBagCount(dailyTotalBags)} {t("bao_unit")}
                  </div>
                )}
              </div>
              {secondaryJobData && secTotalKg > 0 && (
                <div className="rounded-[20px] px-3.5 py-2.5 text-right" style={{ background: "rgba(255,255,255,0.10)" }}>
                  <p className="text-[10px] font-semibold flex items-center gap-1 justify-end" style={{ color: CN.cardInkMuted }}>
                    <IcoKetHop className="w-3 h-3" />
                    {secondaryJobData.name || t("secondary_job_label")}
                  </p>
                  <p className="text-[18px] font-extrabold tabular-nums mt-0.5" style={{ color: CN.accent, fontFamily: CN.fontRounded }}>
                    {secTotalKg} <span className="text-[11px] font-semibold">kg</span>
                  </p>
                </div>
              )}
            </div>
            {coopCount > 1 && (
              <div className="mt-2.5 flex justify-center">
                <span
                  className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full text-[11px] font-bold"
                  style={{ background: "rgba(255,255,255,0.12)", color: CN.cardInkFg, fontFamily: CN.fontRounded }}
                >
                  <IcoHopTac className="w-3.5 h-3.5 shrink-0" style={{ color: CN.accent }} />
                  <span>{t("coop_with_label")} {coopPartnerNames.join(", ")} (÷{coopCount})</span>
                </span>
              </div>
            )}
          </div>

          {/* Income Calculator */}
          <div className="px-4 pb-3 space-y-3">
            <button
              onClick={handleToggleIncome}
              className="w-full h-12 rounded-full font-bold text-[14px] flex items-center justify-center gap-2 active:scale-[0.98] transition-all"
              style={{
                background: CN.accent,
                color: "#FFFFFF",
                fontFamily: CN.fontRounded,
              }}
            >
              <IcoDollar className="w-4 h-4" />
              {t("calc_income")}
            </button>

            <AnimatePresence>
              {showIncome && activeDayPrice && (
                <motion.div initial={{ opacity: 0, height: 0 }} animate={{ opacity: 1, height: "auto" }} exit={{ opacity: 0, height: 0 }}
                  className="rounded-[24px] p-4 overflow-hidden space-y-3"
                  style={{ background: CN.canvas }}
                >
                  <div className="text-center">
                    <p className="text-[13px] font-medium tabular-nums mb-1" style={{ color: CN.secondary, fontFamily: CN.fontBody }}>
                      {dailyTotal} kg × {activeDayPrice} {t("price_unit")}
                    </p>
                    {coopCount > 1 && (
                      <p className="text-[12px] font-semibold tabular-nums mb-1 inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full" style={{ background: CN.accentSoft, color: CN.accent, fontFamily: CN.fontRounded }}>
                        <IcoHopTac className="w-3 h-3 shrink-0" />
                        <span>{t("coop_gross_label")}: {Math.round(grossRawIncome).toLocaleString("vi-VN")} đ ÷ {coopCount}</span>
                      </p>
                    )}
                    {secondaryJobData && secTotalKg > 0 && secIncome > 0 && (
                      <p className="text-[12px] tabular-nums mb-1" style={{ color: CN.secondary }}>
                        + {secTotalKg} kg × {secondaryJobData.price} {t("price_unit")} ({secondaryJobData.name || t("secondary_job_label")})
                      </p>
                    )}
                    <p className="text-[12px] font-semibold mb-1" style={{ color: CN.secondary, fontFamily: CN.fontBody }}>{coopCount > 1 ? t("per_person_label") : t("today_income")}</p>
                    <p className="text-[30px] font-extrabold tabular-nums tracking-[-0.02em]" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                      {displayIncome.toLocaleString("vi-VN")} đ
                    </p>
                    {divideBy && (
                      <p className="text-[12px] font-semibold tabular-nums mt-1" style={{ color: CN.accent }}>÷ {divideBy} = {displayIncome.toLocaleString("vi-VN")} đ</p>
                    )}
                  </div>
                  <div className="flex items-center gap-2 pt-2.5" style={{ borderTop: `1px solid ${CN.hairline}` }}>
                    <Divide className="w-4 h-4 shrink-0" style={{ color: CN.secondary }} />
                    <span className="text-[13px] font-semibold" style={{ color: CN.secondary, fontFamily: CN.fontBody }}>{t("divide_label")}</span>
                    {[2, 3, 4].map(n => (
                      <button key={n} onClick={() => { setDivideBy(divideBy === n ? null : n); setShowCustomDivide(false); setCustomDivideInput(""); }}
                        className="px-4 py-2 rounded-full text-[13px] font-bold tabular-nums transition-all active:scale-95"
                        style={{
                          background: divideBy === n ? CN.ink : CN.surface,
                          color: divideBy === n ? CN.surface : CN.ink,
                          fontFamily: CN.fontRounded,
                        }}
                      >
                        {n}
                      </button>
                    ))}
                    {showCustomDivide ? (
                      <input
                        autoFocus
                        type="number"
                        inputMode="numeric"
                        min={2}
                        value={customDivideInput}
                        onChange={e => setCustomDivideInput(e.target.value)}
                        onKeyDown={e => {
                          if (e.key === "Enter") {
                            const v = parseInt(customDivideInput);
                            if (v >= 2) { setDivideBy(v); setShowCustomDivide(false); setCustomDivideInput(""); }
                          }
                          if (e.key === "Escape") { setShowCustomDivide(false); setCustomDivideInput(""); }
                        }}
                        onBlur={() => {
                          const v = parseInt(customDivideInput);
                          if (v >= 2) setDivideBy(v);
                          setShowCustomDivide(false); setCustomDivideInput("");
                        }}
                        placeholder="?"
                        className="w-14 px-2 py-2 rounded-full text-[13px] font-bold tabular-nums text-center outline-none"
                        style={{ background: CN.surface, color: CN.ink, boxShadow: `0 0 0 2px ${CN.ink}`, fontFamily: CN.fontRounded }}
                      />
                    ) : (
                      <button onClick={() => { setShowCustomDivide(true); setCustomDivideInput(""); }}
                        className="px-3.5 py-2 rounded-full text-[13px] font-bold transition-all active:scale-95"
                        style={{
                          background: divideBy && ![2,3,4].includes(divideBy) ? CN.ink : CN.surface,
                          color: divideBy && ![2,3,4].includes(divideBy) ? CN.surface : CN.ink,
                          fontFamily: CN.fontRounded,
                        }}
                      >
                        {divideBy && ![2,3,4].includes(divideBy) ? `${divideBy}` : "+"}
                      </button>
                    )}
                    {divideBy && (
                      <button onClick={() => { setDivideBy(null); setShowCustomDivide(false); setCustomDivideInput(""); }} className="ml-auto p-1" style={{ color: CN.tertiary }}>
                        <X className="w-4 h-4" />
                      </button>
                    )}
                  </div>
                </motion.div>
              )}
            </AnimatePresence>
          </div>

          <div className="px-4 pb-4 pt-1 flex items-center justify-center min-h-[38px]">
            {autoSaveStatus === "saving" && (
              <span className="flex items-center gap-1.5 text-[12px] font-medium" style={{ color: CN.secondary }}>
                <div className="w-3.5 h-3.5 border-2 rounded-full animate-spin" style={{ borderColor: CN.well, borderTopColor: CN.ink }} />
                {t("auto_saving")}
              </span>
            )}
            {autoSaveStatus === "saved" && (
              <span className="flex items-center gap-1.5 text-[12px] font-bold" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                <CheckCircle className="w-3.5 h-3.5" />
                {t("auto_saved")}
              </span>
            )}
            {autoSaveStatus === "idle" && (!workerId || !gardenOwnerId) && (
              <span className="text-[12px]" style={{ color: CN.tertiary }}>{t("auto_save_hint")}</span>
            )}
          </div>
          </>)}
        </div>
      )}

      {(!isCustomJob || calcType === "kg") && (
        <TeamRankingCard
          selectedDate={selectedDate}
          jobType={jobType}
          calcType={isCustomJob ? calcType : null}
          activeWorkerId={workerId}
          activeGardenOwnerId={gardenOwnerId}
          liveDailyTotalKg={dailyTotal}
          activeSelectedPrice={activeDayPrice}
        />
      )}

      {/* ── Chọn kiểu tính khoán Dialog ── */}
      <AnimatePresence>
        {showCalcTypeDialog && isCustomJob && (
          <motion.div className="fixed inset-0 z-50 flex items-end justify-center"
            initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }}>
            <div onClick={() => setShowCalcTypeDialog(false)} className="absolute inset-0 bg-black/35 backdrop-blur-[2px]" />
            <motion.div className="relative rounded-t-[30px] w-full max-w-md p-5 pb-10 z-10"
              style={{ background: CN.surface, boxShadow: CN.dockShadow }}
              initial={{ y: "100%" }} animate={{ y: 0 }} exit={{ y: "100%" }}
              transition={{ type: "spring", damping: 28, stiffness: 260 }}>
              <div className="w-10 h-1 rounded-full mx-auto mb-3" style={{ background: CN.well }} />
              <div className="flex justify-between items-center mb-4">
                <h3 className="font-extrabold text-[19px] tracking-[-0.015em]" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>{t("calc_type_dialog_title")}</h3>
                <button onClick={() => setShowCalcTypeDialog(false)} className="w-9 h-9 rounded-full flex items-center justify-center" style={{ background: CN.well, color: CN.ink }}>
                  <X className="w-4 h-4" strokeWidth={2.2} />
                </button>
              </div>
              <div className="space-y-2.5">
                {([
                  { key: "ho" as const, icon: <IcoTinhHo className="w-6 h-6" />, title: t("calc_type_ho"), desc: t("calc_type_ho_desc") },
                  { key: "sao_hecta" as const, icon: <IcoTinhHecta className="w-6 h-6" />, title: t("calc_type_sao"), desc: t("calc_type_sao_desc") },
                  { key: "kg" as const, icon: <IcoTinhKg className="w-6 h-6" />, title: t("calc_type_kg"), desc: t("calc_type_kg_desc") },
                  { key: "bao" as const, icon: <IcoBox className="w-5 h-5" />, title: t("calc_type_bao"), desc: t("calc_type_bao_desc") },
                  { key: "san_luong_kg" as const, icon: <IcoTinhKg className="w-6 h-6" />, title: t("calc_type_sl_kg"), desc: t("calc_type_sl_kg_desc") },
                ]).map(opt => {
                  const isSel = calcType === opt.key;
                  return (
                    <button key={opt.key} onClick={() => handleSelectCalcType(opt.key)}
                      className="w-full flex items-center gap-3.5 p-4 rounded-[22px] transition-all text-left active:scale-[0.98]"
                      style={{
                        background: isSel ? CN.ink : CN.well,
                        color: isSel ? CN.surface : CN.ink,
                      }}>
                      <div className="w-10 h-10 rounded-full flex items-center justify-center shrink-0"
                        style={{ background: isSel ? "rgba(255,255,255,0.14)" : CN.surface }}>
                        {opt.icon}
                      </div>
                      <div className="flex-1 min-w-0">
                        <p className="font-bold text-[15px]" style={{ fontFamily: CN.fontRounded }}>{opt.title}</p>
                        <p className="text-[12px] mt-0.5 opacity-75" style={{ fontFamily: CN.fontBody }}>{opt.desc}</p>
                      </div>
                      {isSel && <CheckCircle className="w-5 h-5 shrink-0" style={{ color: CN.accent }} />}
                    </button>
                  );
                })}
              </div>
            </motion.div>
          </motion.div>
        )}
      </AnimatePresence>

      {/* Delete Column Confirmation Dialog */}
      <AnimatePresence>
        {showDeleteColConfirm && colToDelete !== null && (
          <>
            <motion.div initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }}
              onClick={() => setShowDeleteColConfirm(false)} className="fixed inset-0 bg-black/40 backdrop-blur-[2px] z-40" />
            <motion.div
              initial={{ opacity: 0, scale: 0.92, y: 20 }}
              animate={{ opacity: 1, scale: 1, y: 0 }}
              exit={{ opacity: 0, scale: 0.92, y: 20 }}
              transition={{ type: "spring", damping: 26, stiffness: 280 }}
              className="fixed inset-0 z-50 flex items-center justify-center px-6"
            >
              <div className="rounded-[30px] p-6 w-full max-w-sm" style={{ background: CN.surface, boxShadow: CN.dockShadow }}>
                <div className="flex flex-col items-center text-center gap-3 mb-5">
                  <div className="w-16 h-16 rounded-full flex items-center justify-center" style={{ background: CN.accentSoft, color: CN.accent }}>
                    <IcoXoa className="w-8 h-8" />
                  </div>
                  <div>
                    <h3 className="font-extrabold text-[19px]" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>{t("delete_col")} {colToDelete + 1}?</h3>
                    <p className="text-[13px] mt-1" style={{ color: CN.secondary, fontFamily: CN.fontBody }}>{t("delete_col_body")}</p>
                  </div>
                </div>
                <div className="flex gap-2.5">
                  <button
                    onClick={() => { setShowDeleteColConfirm(false); setColToDelete(null); }}
                    className="flex-1 py-3 rounded-full font-bold text-[14px] transition-all active:scale-95"
                    style={{ background: CN.well, color: CN.ink, fontFamily: CN.fontRounded }}
                  >
                    {t("cancel_btn")}
                  </button>
                  <button
                    onClick={() => requirePin(() => {
                      deleteColumn(colToDelete);
                      setShowDeleteColConfirm(false);
                      setColToDelete(null);
                    })}
                    className="flex-1 py-3 rounded-full font-bold text-[14px] transition-all active:scale-95"
                    style={{ background: CN.accent, color: "#FFFFFF", fontFamily: CN.fontRounded }}
                  >
                    {t("del_job_confirm")}
                  </button>
                </div>
              </div>
            </motion.div>
          </>
        )}
      </AnimatePresence>

      {/* Erase All Data Confirmation Dialog */}
      <AnimatePresence>
        {showEraseConfirm && (
          <>
            <motion.div initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }}
              onClick={() => setShowEraseConfirm(false)} className="fixed inset-0 bg-black/40 backdrop-blur-[2px] z-40" />
            <motion.div
              initial={{ opacity: 0, scale: 0.92, y: 20 }}
              animate={{ opacity: 1, scale: 1, y: 0 }}
              exit={{ opacity: 0, scale: 0.92, y: 20 }}
              transition={{ type: "spring", damping: 26, stiffness: 280 }}
              className="fixed inset-0 z-50 flex items-center justify-center px-6"
            >
              <div className="rounded-[30px] p-6 w-full max-w-sm" style={{ background: CN.surface, boxShadow: CN.dockShadow }}>
                <div className="flex flex-col items-center text-center gap-3 mb-5">
                  <div className="w-16 h-16 rounded-full flex items-center justify-center" style={{ background: CN.accentSoft, color: CN.accent }}>
                    <IcoXoa className="w-8 h-8" />
                  </div>
                  <div>
                    <h3 className="font-extrabold text-[19px]" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>{t("erase_nums")}?</h3>
                    <p className="text-[13px] mt-1" style={{ color: CN.secondary, fontFamily: CN.fontBody }}>{t("erase_nums_body")}</p>
                  </div>
                </div>
                <div className="flex gap-2.5">
                  <button
                    onClick={() => setShowEraseConfirm(false)}
                    className="flex-1 py-3 rounded-full font-bold text-[14px] transition-all active:scale-95"
                    style={{ background: CN.well, color: CN.ink, fontFamily: CN.fontRounded }}
                  >
                    {t("cancel_btn")}
                  </button>
                  <button
                    onClick={() => requirePin(async () => {
                      if (isCustomJob && (calcType === "ho" || calcType === "bao" || calcType === "san_luong_kg")) {
                        setHoleCount(0);
                        setPricePerHole(0);
                        didHoEdit.current = false;
                        const allWids = hoWorkerIds.length > 0 ? hoWorkerIds : (workerId ? [workerId] : []);
                        for (const wid of allWids) {
                          if (gardenOwnerId) {
                            localStorage.removeItem(`pephan_khoan_extra_${jobType}_${calcType}_${wid}_${gardenOwnerId}_${selectedDate}`);
                            localStorage.removeItem(`pephan_khoan_extra_${jobType}_${wid}_${gardenOwnerId}_${selectedDate}`);
                          }
                        }
                        if (jobType) {
                          localStorage.removeItem(`${hoLikePrefix(calcType)}_session_${jobType}_${selectedDate}`);
                          if (allWids.length > 0) {
                            const key = [...allWids].sort((a, b) => a - b).join('-');
                            localStorage.removeItem(`${hoLikePrefix(calcType)}_count_${jobType}_${key}_${selectedDate}`);
                          }
                        }
                        if (todayRecord) {
                          try { await deleteMutation.mutateAsync({ id: todayRecord.id }); } catch {}
                        }
                        const coWorkerRecs = (allWorkerRecords as any[])?.filter((r: any) =>
                          r.date === selectedDate && r.jobType === jobType && r.workerId !== workerId && (r.calcType ?? null) === (calcType ?? null)
                        ) ?? [];
                        for (const r of coWorkerRecs) {
                          try { await deleteMutation.mutateAsync({ id: r.id }); } catch {}
                        }
                        queryClient.invalidateQueries({ queryKey: getGetRecordsQueryKey() });
                      } else if (isCustomJob && calcType === "sao_hecta") {
                        setAreaValue(0);
                        setPricePerArea(0);
                        didSaoEdit.current = false;
                        if (workerId && gardenOwnerId && jobType) {
                          localStorage.removeItem(`pephan_khoan_extra_${jobType}_sao_hecta_${workerId}_${gardenOwnerId}_${selectedDate}`);
                          localStorage.removeItem(`pephan_khoan_extra_${jobType}_${workerId}_${gardenOwnerId}_${selectedDate}`);
                        }
                        if (todayRecord) {
                          try { await deleteMutation.mutateAsync({ id: todayRecord.id }); } catch {}
                          queryClient.invalidateQueries({ queryKey: getGetRecordsQueryKey() });
                        }
                      } else {
                        setColumns(columns.map(() => [0,0,0,0,0]));
                        setColCellBags(columns.map(c => c.map(() => 1)));
                        setColBags(columns.map(() => 0));
                        setPendingBagWeight(null);
                        if (todayRecord) {
                          try { await deleteMutation.mutateAsync({ id: todayRecord.id }); } catch {}
                          queryClient.invalidateQueries({ queryKey: getGetRecordsQueryKey() });
                        }
                      }
                      setShowEraseConfirm(false);
                    })}
                    className="flex-1 py-3 rounded-full font-bold text-[14px] transition-all active:scale-95"
                    style={{ background: CN.accent, color: "#FFFFFF", fontFamily: CN.fontRounded }}
                  >
                    {t("del_job_confirm")}
                  </button>
                </div>
              </div>
            </motion.div>
          </>
        )}
      </AnimatePresence>

      {/* Duplicate day warning dialog */}
      <AnimatePresence>
        {dupWarn && (
          <>
            <motion.div initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }}
              onClick={() => setDupWarn(null)} className="fixed inset-0 bg-black/40 backdrop-blur-[2px] z-[60]" />
            <motion.div
              initial={{ y: "100%" }} animate={{ y: 0 }} exit={{ y: "100%" }}
              transition={{ type: "spring", damping: 28, stiffness: 260 }}
              className="fixed bottom-0 left-1/2 -translate-x-1/2 w-full max-w-md rounded-t-[30px] z-[61] p-5 pb-10"
              style={{ background: CN.surface, boxShadow: CN.dockShadow }}
            >
              <div className="w-10 h-1 rounded-full mx-auto mb-3" style={{ background: CN.well }} />
              <div className="flex items-center gap-3 mb-4">
                <div className="w-10 h-10 rounded-full flex items-center justify-center shrink-0" style={{ background: CN.accentSoft }}>
                  <IcoAlertCircle className="w-5 h-5" style={{ color: CN.accent }} />
                </div>
                <div>
                  <h3 className="font-extrabold text-[17px]" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>{t("dup_warn_title")}</h3>
                  <p className="text-[12px] tabular-nums" style={{ color: CN.secondary }}>
                    {format(parseISO(dupWarn.dateStr), "dd/MM/yyyy")}
                  </p>
                </div>
              </div>
              <div className="rounded-[22px] p-4 mb-5" style={{ background: CN.accentSoft }}>
                <p className="text-[13px] leading-relaxed" style={{ color: CN.accent, fontFamily: CN.fontBody }}>
                  {t("day_num")} <span className="font-bold">{parseInt(dupWarn.dateStr.split("-")[2])}</span> {t("dup_warn_body_mid")}{" "}
                  <span className="font-bold">{dupWarn.jobLabel}</span>.{"\n"}
                  {t("dup_warn_body_q")}
                </p>
              </div>
              <div className="flex gap-2.5">
                <button
                  onClick={() => setDupWarn(null)}
                  className="flex-1 py-3 rounded-full font-bold text-[14px] active:scale-[0.97] transition-all"
                  style={{ background: CN.well, color: CN.ink, fontFamily: CN.fontRounded }}
                >
                  {t("cancel_btn")}
                </button>
                <button
                  onClick={() => { dupWarn.pendingFn(); setDupWarn(null); }}
                  className="flex-1 py-3 rounded-full font-bold text-[14px] active:scale-[0.97] transition-all"
                  style={{ background: CN.accent, color: "#FFFFFF", fontFamily: CN.fontRounded }}
                >
                  {t("dup_warn_confirm")}
                </button>
              </div>
            </motion.div>
          </>
        )}
      </AnimatePresence>

      {showPinVerify && (
        <PinDialog
          flow="verify"
          onSuccess={() => {
            setShowPinVerify(false);
            pendingPinAction.current?.();
            pendingPinAction.current = null;
          }}
          onCancel={() => {
            setShowPinVerify(false);
            pendingPinAction.current = null;
          }}
        />
      )}
      <AnimatePresence>
        {hoToast && (
          <motion.div
            key="ho-toast"
            initial={{ opacity: 0, y: 30 }}
            animate={{ opacity: 1, y: 0 }}
            exit={{ opacity: 0, y: 30 }}
            className="fixed left-1/2 -translate-x-1/2 z-[9990] max-w-[92vw] px-5 py-2.5 rounded-full text-[13px] font-bold flex items-center gap-2 text-center pointer-events-none"
            style={{ bottom: 'calc(max(14px, var(--safe-bottom, 0px)) + 142px)', background: CN.cardInkBg, color: CN.cardInkFg, boxShadow: CN.dockShadow, fontFamily: CN.fontRounded }}
          >
            <IconNguoi className="w-4 h-4" />
            {hoToast}
          </motion.div>
        )}
      </AnimatePresence>
      {typeof document !== "undefined" && createPortal(
        <AnimatePresence>
          {showAddBagDialog && (
            <motion.div
              key="add-bag-preset-modal"
              initial={{ opacity: 0 }}
              animate={{ opacity: 1 }}
              exit={{ opacity: 0 }}
              onClick={() => setShowAddBagDialog(false)}
              className="fixed inset-0 z-[120] flex items-center justify-center px-6"
              style={{ background: "rgba(21, 23, 28, 0.38)", backdropFilter: "blur(4px)", WebkitBackdropFilter: "blur(4px)" }}
            >
              <motion.div
                initial={{ opacity: 0, scale: 0.94, y: 12 }}
                animate={{ opacity: 1, scale: 1, y: 0 }}
                exit={{ opacity: 0, scale: 0.94, y: 12 }}
                transition={{ type: "spring", damping: 26, stiffness: 320 }}
                onClick={(e) => e.stopPropagation()}
                className="w-full max-w-sm rounded-[30px] p-6"
                style={{ background: CN.surface, boxShadow: CN.dockShadow }}
              >
                <div className="flex items-center justify-between gap-3 mb-4">
                  <h3 className="font-extrabold text-[18px]" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                    Thêm số bao tùy chỉnh
                  </h3>
                  <button
                    type="button"
                    onClick={() => setShowAddBagDialog(false)}
                    className="w-8 h-8 rounded-full flex items-center justify-center active:scale-95 transition-transform shrink-0"
                    style={{ background: CN.well, color: CN.ink }}
                    aria-label={t("cancel_btn")}
                  >
                    <IcoClose className="w-3.5 h-3.5" />
                  </button>
                </div>
                <form
                  onSubmit={(e) => {
                    e.preventDefault();
                    handleAddCustomBagPreset();
                  }}
                >
                  <input
                    type="text"
                    inputMode="decimal"
                    autoFocus
                    value={newBagDraft}
                    onChange={(e) => {
                      setNewBagDraft(e.target.value);
                      if (bagPresetError) setBagPresetError(null);
                    }}
                    placeholder="Ví dụ: 1,5 hoặc 3"
                    className="w-full h-12 px-4 rounded-2xl text-[16px] font-bold outline-none tabular-nums"
                    style={{
                      background: CN.well,
                      color: CN.ink,
                      fontFamily: CN.fontRounded,
                      boxShadow: bagPresetError ? `0 0 0 1.5px ${CN.accent}` : "none",
                    }}
                  />
                  {bagPresetError && (
                    <p className="text-[12px] font-semibold mt-2 px-1" style={{ color: CN.accent, fontFamily: CN.fontBody }}>
                      {bagPresetError}
                    </p>
                  )}
                  <div className="flex gap-2.5 mt-4">
                    <button
                      type="button"
                      onClick={() => setShowAddBagDialog(false)}
                      className="flex-1 py-3 rounded-full font-bold text-[14px] active:scale-95 transition-transform"
                      style={{ background: CN.well, color: CN.ink, fontFamily: CN.fontRounded }}
                    >
                      {t("cancel_btn")}
                    </button>
                    <button
                      type="submit"
                      className="flex-1 py-3 rounded-full font-bold text-[14px] active:scale-95 transition-transform"
                      style={{ background: CN.accent, color: "#FFFFFF", fontFamily: CN.fontRounded }}
                    >
                      Thêm
                    </button>
                  </div>
                </form>
                {customBagPresets.length > 0 && (
                  <div className="mt-5 pt-4" style={{ borderTop: `1px solid ${CN.hairline}` }}>
                    <p className="text-[12px] font-bold mb-2.5" style={{ color: CN.secondary, fontFamily: CN.fontRounded }}>
                      Mức đã thêm
                    </p>
                    <div className="flex flex-wrap gap-2">
                      {customBagPresets.map((val) => (
                        <div
                          key={val}
                          className="h-8 pl-3 pr-1.5 rounded-full inline-flex items-center gap-1.5 text-[12px] font-extrabold tabular-nums"
                          style={{ background: CN.well, color: CN.ink, fontFamily: CN.fontRounded }}
                        >
                          <span>{formatBagCount(val)} {t("bao_unit")}</span>
                          <button
                            type="button"
                            onClick={() => handleRemoveCustomBagPreset(val)}
                            className="w-5 h-5 rounded-full flex items-center justify-center active:scale-90 transition-transform"
                            style={{ background: CN.accentSoft, color: CN.accent }}
                            aria-label={`Xoá ${formatBagCount(val)} ${t("bao_unit")}`}
                          >
                            <IcoXoa className="w-3 h-3" />
                          </button>
                        </div>
                      ))}
                    </div>
                  </div>
                )}
              </motion.div>
            </motion.div>
          )}
        </AnimatePresence>,
        document.body
      )}
    </div>
  );
}

function getHaiModeKey(jobType: string | null): string {
  const uid = (() => { try { return localStorage.getItem("pephan_current_uid") || "guest"; } catch { return "guest"; } })();
  return `pephan_hai_mode_${jobType}_${uid}`;
}

export default function TodayPage() {
  const { jobType, setJobType, workerId, gardenOwnerId } = useAppState();
  const t = useT();
  const isHarvestJob = jobType === "hai_ca_phe" || jobType === "hai_tieu";
  useHarvestNotifications(isHarvestJob);

  // ── Combine bar ──────────────────────────────────────────────
  const [combineMode, setCombineModeLocal] = useState(loadCombineMode);
  useEffect(() => {
    const handler = () => setCombineModeLocal(loadCombineMode());
    window.addEventListener("pephan:combine-changed", handler);
    return () => window.removeEventListener("pephan:combine-changed", handler);
  }, []);

  const [haiMode, setHaiModeState] = useState<"khoan" | "ngay">(() => {
    if (!isHarvestJob) return "khoan";
    try { return (localStorage.getItem(getHaiModeKey(jobType)) as "khoan" | "ngay") || "khoan"; }
    catch { return "khoan"; }
  });

  const [modeToast, setModeToast] = useState<string | null>(null);

  useEffect(() => {
    if (!isHarvestJob) { setHaiModeState("khoan"); return; }
    try { setHaiModeState((localStorage.getItem(getHaiModeKey(jobType)) as "khoan" | "ngay") || "khoan"); }
    catch { setHaiModeState("khoan"); }
  }, [jobType]);

  const toggleHaiMode = () => {
    if (!isHarvestJob) return;
    const newMode: "khoan" | "ngay" = haiMode === "khoan" ? "ngay" : "khoan";
    setHaiModeState(newMode);
    try { localStorage.setItem(getHaiModeKey(jobType), newMode); } catch {}
    const msg = newMode === "ngay" ? t("toast_mode_ngay") : t("toast_mode_khoan");
    setModeToast(msg);
    setTimeout(() => setModeToast(null), 2200);
  };

  const showLamCong = jobType === "lam_cong" || (isHarvestJob && haiMode === "ngay");

  return (
    <>
      {showLamCong
        ? <TodayLamCongPage onToggleMode={isHarvestJob ? toggleHaiMode : undefined} haiMode={haiMode} />
        : <HaiKhoanPage onToggleMode={isHarvestJob ? toggleHaiMode : undefined} haiMode={haiMode} />
      }
      <SwitchFAB />
      <GardenSwitchFAB />
      <CombineModeFAB />

      <AnimatePresence>
        {modeToast && (
          <motion.div
            key="mode-toast"
            initial={{ opacity: 0, y: 30 }}
            animate={{ opacity: 1, y: 0 }}
            exit={{ opacity: 0, y: 30 }}
            className="fixed left-1/2 -translate-x-1/2 z-[9990] max-w-[92vw] px-5 py-2.5 rounded-full text-[13px] font-bold flex items-center gap-2 text-center pointer-events-none"
            style={{ bottom: 'calc(max(14px, var(--safe-bottom, 0px)) + 142px)', background: CN.cardInkBg, color: CN.cardInkFg, boxShadow: CN.dockShadow, fontFamily: CN.fontRounded }}
          >
            {haiMode === "ngay" ? <IconLich className="w-4 h-4" /> : <IcoBox className="w-4 h-4" />}
            {modeToast}
          </motion.div>
        )}
      </AnimatePresence>

    </>
  );
}
