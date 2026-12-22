import { useAppState } from "@/hooks/use-app-state";
import { JobTypeBadge } from "@/components/JobTypeBadge";
import { useGetRecords, useGetGardenOwners, useGetWorkers } from "@/lib/local-api-hooks";
import { useLocalData } from "@/hooks/use-local-data";
import { Calendar, ChevronDown, X, Check, CheckCircle, ChevronRight, CheckSquare, Square, Layers, Pencil, ScanLine, QrCode } from "lucide-react";
import { IconTinhTong, IconNguoi, IconLich, IconLichSu, IconKhoan, IconThemChu } from "@/components/icons";
import { IcoCalculator, IcoDollar, IcoPrint, IcoCart, IcoTrophy, IcoScale, IcoAlertCircle, IcoCaPheLogo, IcoTieuLogo, IcoHopTac, IcoSliders, IcoVolumeOn, IcoStopSquare } from "@/components/icons/AppIcons";
import { GuestGate } from "@/components/GuestGate";
import { ReconcileQrCodeModal, ReconcileQrScannerModal } from "@/components/ReconcileQrSheets";
import { motion, AnimatePresence } from "framer-motion";
import { useState, useMemo, useEffect, useRef } from "react";
import { cn } from "@/lib/utils";
import { format, parseISO } from "date-fns";
import { getDayName } from "@/lib/day-utils";
import { useLamCong, calcDayIncome, type DayRecord, type WorkPeriod } from "@/hooks/use-lam-cong";
import { dayDeductKeys, workerKeys } from "@/lib/storage-keys";
import { calcSlotsTotalIncome, getSlotBreakdown } from "@/lib/slots-utils";
import { useT } from "@/hooks/use-language";
import { translations } from "@/i18n/translations";
import { useUITheme } from "@/hooks/use-ui-theme";
import { getSecondaryJob, calcSecondaryTotal } from "@/lib/secondary-job";
import { AnimatedCounter } from "@/components/ui/AnimatedCounter";
import { CN } from "@/theme/cornerNook";
import { getRecordTotalBags, normalizeBagValue, formatBagCount, getRecordPrice, getRecordCoopCount, getRecordPartnerIds } from "@/lib/local-db";
import { SwitchFAB, GardenSwitchFAB, WorkerAvatarIcon, OwnerAvatarIcon } from "@/components/SwitchFAB";
import { computeAdvanceShare } from "@/lib/advance-share";
import { CornerNookDatePicker, formatDisplayDate } from "@/components/ui/CornerNookDatePicker";
import { useWorkerAvatar, useOwnerAvatar } from "@/lib/avatars";
import { openPrintPreview } from "@/lib/print-helper";
import {
  SPEECH_RATE_MIN,
  SPEECH_RATE_MAX,
  SPEECH_RATE_STEP,
  SPEECH_RATE_DEFAULT,
  SPEECH_SETTINGS_EVENT,
  loadSpeechRate,
  saveSpeechRate,
  formatSpeechRate,
  formatNumberForSpeech,
  isSpeechSupported,
  speakSingle,
  speakSequence,
  stopSpeaking,
  type SpeechSequenceItem,
} from "@/lib/speech-reader";

function WorkerFabIcon({ active, size = 36, workerId }: { active: boolean; size?: number; workerId?: number | null }) {
  const src = useWorkerAvatar(workerId);
  const iconSize = Math.max(12, Math.round(size * 0.52));
  if (src) {
    return (
      <div
        className="rounded-full overflow-hidden flex items-center justify-center shrink-0 transition-opacity"
        style={{
          width: size,
          height: size,
          backgroundColor: CN.ink,
          opacity: active ? 1 : 0.45,
          boxShadow: `0 0 0 1px ${CN.hairline}`,
        }}
      >
        <img src={src} alt="" className="w-full h-full object-cover" draggable={false} />
      </div>
    );
  }
  return (
    <div
      className="rounded-full flex items-center justify-center shrink-0 transition-opacity"
      style={{
        width: size,
        height: size,
        backgroundColor: CN.ink,
        color: CN.inkInverse,
        opacity: active ? 1 : 0.45,
      }}
    >
      <svg width={iconSize} height={iconSize} viewBox="0 0 24 24" fill="none">
        <circle cx="12" cy="8" r="4.5" fill="currentColor" />
        <path d="M4.5 20.5C4.5 16.63 7.86 13.5 12 13.5C16.14 13.5 19.5 16.63 19.5 20.5" fill="currentColor" />
      </svg>
    </div>
  );
}

function DeductAdvanceSheet({
  open,
  onClose,
  advanceItems,
  selectedDeductIds,
  toggleDeductItem,
  toggleAllDeduct,
  workerIdForShare,
  advancesTotal,
  t,
  backdropZClass = "z-40",
  sheetZClass = "z-50",
}: {
  open: boolean;
  onClose: () => void;
  advanceItems: AdvanceItem[];
  selectedDeductIds: Set<string>;
  toggleDeductItem: (id: string) => void;
  toggleAllDeduct: () => void;
  workerIdForShare: number | null;
  advancesTotal: number;
  t: (key: any) => string;
  backdropZClass?: string;
  sheetZClass?: string;
}) {
  const allSelected = advanceItems.length > 0 && selectedDeductIds.size === advanceItems.length;

  return (
    <AnimatePresence>
      {open && (
        <>
          <motion.div
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            onClick={onClose}
            className={cn("fixed inset-0", backdropZClass)}
            style={{ backgroundColor: "rgba(21,23,28,0.4)", backdropFilter: "blur(4px)" }}
          />
          <motion.div
            initial={{ y: "100%" }}
            animate={{ y: 0 }}
            exit={{ y: "100%" }}
            transition={{ type: "spring", damping: 28, stiffness: 320 }}
            className={cn(
              "fixed bottom-0 left-1/2 -translate-x-1/2 w-full max-w-md rounded-t-[30px] p-5 pb-9 max-h-[85vh] flex flex-col",
              sheetZClass,
            )}
            style={{ backgroundColor: CN.surface, fontFamily: CN.fontBody }}
          >
            {/* Grab handle */}
            <div className="flex justify-center pb-3 shrink-0">
              <div className="w-10 h-1.5 rounded-full" style={{ backgroundColor: CN.well }} />
            </div>

            {/* Header */}
            <div className="flex justify-between items-center gap-3 mb-1 shrink-0">
              <div className="flex items-center gap-2.5 min-w-0">
                <span
                  className="w-8 h-8 rounded-full flex items-center justify-center shrink-0"
                  style={{ backgroundColor: CN.accentSoft, color: CN.accent }}
                >
                  <Check className="w-4 h-4" strokeWidth={3} />
                </span>
                <h3
                  className="font-extrabold text-[18.5px] tracking-[-0.015em] leading-tight truncate"
                  style={{ color: CN.ink, fontFamily: CN.fontRounded }}
                >
                  {t("pick_deduct_title")}
                </h3>
              </div>
              <button
                type="button"
                onClick={onClose}
                className="w-9 h-9 rounded-full flex items-center justify-center shrink-0 transition-transform active:scale-95 cursor-pointer"
                style={{ backgroundColor: CN.well, color: CN.ink }}
              >
                <X className="w-4 h-4" strokeWidth={2.4} />
              </button>
            </div>
            <p className="text-[13px] font-medium mb-4 pl-[42px] shrink-0" style={{ color: CN.secondary }}>
              {t("pick_deduct_hint")}
            </p>

            {advanceItems.length === 0 ? (
              <div
                className="py-9 px-4 rounded-[24px] flex flex-col items-center justify-center text-center"
                style={{ backgroundColor: CN.canvas }}
              >
                <div
                  className="w-12 h-12 rounded-[16px] border-2 border-dashed flex items-center justify-center mb-2.5"
                  style={{ borderColor: CN.hairline, color: CN.tertiary }}
                >
                  <IcoCart className="w-6 h-6" />
                </div>
                <p className="text-[13.5px] font-semibold" style={{ color: CN.secondary, fontFamily: CN.fontRounded }}>
                  {t("no_advance_items")}
                </p>
              </div>
            ) : (
              <>
                {/* Select all row */}
                <button
                  type="button"
                  onClick={toggleAllDeduct}
                  className="w-full flex items-center justify-between gap-2.5 px-4 py-2.5 mb-2.5 rounded-[20px] transition-transform active:scale-[0.98] cursor-pointer shrink-0"
                  style={{ backgroundColor: CN.canvas }}
                >
                  <span className="flex items-center gap-3 min-w-0">
                    <span
                      className="w-5 h-5 rounded-full flex items-center justify-center shrink-0 transition-colors"
                      style={
                        allSelected
                          ? { backgroundColor: CN.ink, color: CN.inkInverse }
                          : { backgroundColor: CN.surface, boxShadow: `inset 0 0 0 1.5px ${CN.hairline}` }
                      }
                    >
                      {allSelected && <Check className="w-3 h-3" strokeWidth={3} />}
                    </span>
                    <span
                      className="text-[14px] font-bold truncate"
                      style={{ color: CN.ink, fontFamily: CN.fontRounded }}
                    >
                      {allSelected ? t("deselect_all") : t("select_all")}
                    </span>
                  </span>
                  <span
                    className="text-[11.5px] font-bold px-2 py-0.5 rounded-full tabular-nums shrink-0"
                    style={{ backgroundColor: CN.surface, color: CN.secondary, fontFamily: CN.fontRounded }}
                  >
                    {selectedDeductIds.size}/{advanceItems.length}
                  </span>
                </button>

                {/* Item list */}
                <div className="space-y-2 max-h-60 overflow-y-auto pr-0.5">
                  {advanceItems.map(item => {
                    const checked = selectedDeductIds.has(item.id);
                    const share = computeAdvanceShare(item, workerIdForShare);
                    const shareAmt = share.shareAmt;
                    return (
                      <button
                        type="button"
                        key={item.id}
                        onClick={() => toggleDeductItem(item.id)}
                        className="w-full flex items-center gap-3 px-4 py-3.5 rounded-[22px] transition-transform active:scale-[0.98] text-left cursor-pointer"
                        style={{
                          backgroundColor: checked ? CN.accentSoft : CN.canvas,
                        }}
                      >
                        <span
                          className="w-[22px] h-[22px] rounded-full flex items-center justify-center shrink-0 transition-colors"
                          style={
                            checked
                              ? { backgroundColor: CN.accent, color: "#FFFFFF" }
                              : { backgroundColor: CN.surface, boxShadow: `inset 0 0 0 1.5px ${CN.hairline}` }
                          }
                        >
                          {checked && <Check className="w-3.5 h-3.5" strokeWidth={3} />}
                        </span>
                        <div className="flex-1 min-w-0">
                          <div className="flex items-center gap-1.5 flex-wrap">
                            <p
                              className="font-bold text-[14.5px] truncate leading-tight"
                              style={{ color: CN.ink, fontFamily: CN.fontRounded }}
                            >
                              {item.name}{item.quantity > 1 ? ` ×${item.quantity}` : ""}
                            </p>
                            {share.isShared && (
                              <span
                                className="text-[10.5px] font-bold px-2 py-0.5 rounded-full tabular-nums shrink-0"
                                style={{
                                  backgroundColor: checked ? CN.surface : CN.well,
                                  color: checked ? CN.accent : CN.secondary,
                                  fontFamily: CN.fontRounded,
                                }}
                              >
                                {share.hasWeights ? `${share.workerParts}/${share.totalParts}` : `÷${share.totalParts}`}
                              </span>
                            )}
                          </div>
                          <p
                            className="text-[12px] font-medium mt-0.5 tabular-nums"
                            style={{ color: CN.secondary }}
                          >
                            {item.date}
                          </p>
                        </div>
                        <div className="text-right shrink-0">
                          <p
                            className="font-extrabold whitespace-nowrap text-[14.5px] tabular-nums leading-tight"
                            style={{ color: checked ? CN.accent : CN.ink, fontFamily: CN.fontRounded }}
                          >
                            {(shareAmt / 1000).toLocaleString("vi-VN", { maximumFractionDigits: 1 })}k
                          </p>
                          {share.isShared && (
                            <p
                              className="text-[11px] font-medium line-through tabular-nums mt-0.5"
                              style={{ color: CN.tertiary }}
                            >
                              {(item.price / 1000).toLocaleString("vi-VN")}k
                            </p>
                          )}
                        </div>
                      </button>
                    );
                  })}
                </div>

                {/* Summary total bar */}
                <div
                  className="mt-4 rounded-[22px] px-4 py-3.5 flex items-center justify-between gap-2 shrink-0"
                  style={{ backgroundColor: CN.cardInkBg }}
                >
                  <span
                    className="text-[13px] font-semibold truncate"
                    style={{ color: CN.cardInkMuted, fontFamily: CN.fontRounded }}
                  >
                    {t("total_deduct")} ({selectedDeductIds.size} {t("advances_count")})
                  </span>
                  <span
                    className="font-extrabold text-[18px] tabular-nums whitespace-nowrap"
                    style={{ color: CN.cardInkFg, fontFamily: CN.fontRounded }}
                  >
                    {advancesTotal.toLocaleString("vi-VN")} đ
                  </span>
                </div>
              </>
            )}

            <button
              type="button"
              onClick={onClose}
              className="w-full mt-3 h-12 rounded-full font-extrabold text-[15px] transition-transform active:scale-[0.97] shrink-0 cursor-pointer"
              style={{ backgroundColor: CN.accent, color: "#FFFFFF", fontFamily: CN.fontRounded }}
            >
              {t("confirm_deduct")}
            </button>
          </motion.div>
        </>
      )}
    </AnimatePresence>
  );
}

function OwnerFabIcon({ active, ownerId }: { active: boolean; ownerId?: number | null }) {
  const src = useOwnerAvatar(ownerId);
  if (src) {
    return (
      <div
        className="w-9 h-9 rounded-full overflow-hidden flex items-center justify-center shrink-0 transition-opacity"
        style={{
          backgroundColor: CN.well,
          opacity: active ? 1 : 0.45,
          boxShadow: `0 0 0 1px ${CN.accentSoft}`,
        }}
      >
        <img src={src} alt="" className="w-full h-full object-cover" draggable={false} />
      </div>
    );
  }
  return (
    <div
      className="w-9 h-9 rounded-full flex items-center justify-center shrink-0 transition-opacity"
      style={{
        backgroundColor: CN.well,
        color: CN.ink,
        opacity: active ? 1 : 0.45,
      }}
    >
      <svg width={18} height={18} viewBox="0 0 24 24" fill="none">
        <circle cx="11" cy="9.5" r="4" fill="currentColor" />
        <path d="M4 20.5C4 17 7.13 14 11 14C14.87 14 18 17 18 20.5" fill="currentColor" />
        <path d="M15 7.5L16 5L17.8 6.8L19.6 4.5L21 7V10H15V7.5Z" fill={CN.accent} />
      </svg>
    </div>
  );
}


const _KHOAN_JOBS_KEY = "pephan_custom_hai_khoans";
function _getCalcTypeForJob(key: string): string | undefined {
  try { return (JSON.parse(localStorage.getItem(_KHOAN_JOBS_KEY) || "[]") as { key: string; calcType?: string }[]).find(j => j.key === key)?.calcType; }
  catch { return undefined; }
}
// Returns a unique localStorage prefix for each ho-like calcType.
// ho  → "pephan_ho"   (original keys, backward compat)
// bao → "pephan_bao"
// san_luong_kg → "pephan_slkg"
// null/undefined → "pephan_ho" (legacy fallback)
function _hoLikePrefix(ct?: string | null): string {
  if (ct === "bao") return "pephan_bao";
  if (ct === "san_luong_kg") return "pephan_slkg";
  return "pephan_ho";
}
type _KhoanExtra = { holeCount?: number; pricePerHole?: number; areaValue?: number; pricePerArea?: number; workerCount?: number };
function _loadHoSession(jt: string, date: string, ct?: string | null): { workerIds?: number[] } {
  const k = `${_hoLikePrefix(ct)}_session_${jt}_${date}`;
  try { return JSON.parse(localStorage.getItem(k) || "{}"); }
  catch { return {}; }
}
function _loadKhoanExtra(jt: string, wid: number, gid: number, date: string, ct?: string | null): _KhoanExtra {
  try {
    if (ct) {
      const specific: _KhoanExtra = JSON.parse(localStorage.getItem(`pephan_khoan_extra_${jt}_${ct}_${wid}_${gid}_${date}`) || "{}");
      if (specific.holeCount !== undefined || specific.areaValue !== undefined) return specific;
      // Fallback: try prefix-specific session/count keys
      const session: { workerIds?: number[] } = JSON.parse(localStorage.getItem(`${_hoLikePrefix(ct)}_session_${jt}_${date}`) || "{}");
      const workerIds = (session.workerIds && session.workerIds.length > 0) ? session.workerIds : (wid ? [wid] : []);
      if (workerIds.length > 0) {
        const wk = [...workerIds].sort((a, b) => a - b).join('-');
        const hoData: _KhoanExtra = JSON.parse(localStorage.getItem(`${_hoLikePrefix(ct)}_count_${jt}_${wk}_${date}`) || "{}");
        if (hoData.holeCount !== undefined || hoData.pricePerHole !== undefined) {
          return { ...hoData, workerCount: hoData.workerCount ?? workerIds.length };
        }
      }
      return specific;
    }
    const old: _KhoanExtra = JSON.parse(localStorage.getItem(`pephan_khoan_extra_${jt}_${wid}_${gid}_${date}`) || "{}");
    if (old.holeCount !== undefined || old.areaValue !== undefined) return old;
    // Fallback: scan all ct-specific keys when ct is unknown (not "kg" type)
    for (const ctTry of ["san_luong_kg", "bao", "ho", "sao_hecta"]) {
      const specific: _KhoanExtra = JSON.parse(localStorage.getItem(`pephan_khoan_extra_${jt}_${ctTry}_${wid}_${gid}_${date}`) || "{}");
      if (specific.holeCount !== undefined || specific.areaValue !== undefined) return specific;
    }
    const session: { workerIds?: number[] } = JSON.parse(localStorage.getItem(`pephan_ho_session_${jt}_${date}`) || "{}");
    const workerIds = (session.workerIds && session.workerIds.length > 0) ? session.workerIds : (wid ? [wid] : []);
    if (workerIds.length > 0) {
      const key = [...workerIds].sort((a, b) => a - b).join('-');
      const hoData: _KhoanExtra = JSON.parse(localStorage.getItem(`pephan_ho_count_${jt}_${key}_${date}`) || "{}");
      if (hoData.holeCount !== undefined || hoData.pricePerHole !== undefined) {
        return { ...hoData, workerCount: hoData.workerCount ?? workerIds.length };
      }
    }
    return old;
  } catch { return {}; }
}
function _isHoLike(ct: string | undefined): boolean {
  return ct === "ho" || ct === "bao" || ct === "san_luong_kg";
}
function _calcKhoanIncome(extra: _KhoanExtra, calcType: string | undefined, fallbackPrice: number): number {
  if (_isHoLike(calcType)) {
    const { holeCount = 0, pricePerHole = 0 } = extra;
    const gross = holeCount * pricePerHole * 1000;
    const wc = extra.workerCount || 1;
    return gross / wc;
  }
  if (calcType === "sao_hecta") {
    const { pricePerArea = 0, workerCount = 1 } = extra;
    const p = pricePerArea > 0 ? pricePerArea : fallbackPrice;
    return p > 0 ? Math.round((p * 1000) / workerCount) : 0;
  }
  return 0;
}
function _getRecordDayIncome(r: any, calcType: string | undefined, fallbackPrice: number): number {
  if (_isHoLike(calcType) || calcType === "sao_hecta") {
    const extra = _loadKhoanExtra(r.jobType, r.workerId, r.gardenOwnerId, r.date, calcType);
    return _calcKhoanIncome(extra, calcType, fallbackPrice);
  }
  const p = getRecordPrice(r, fallbackPrice);
  return Math.round(((r.totalKg ?? 0) * p * 1000) / getRecordCoopCount(r));
}
function _getHoLikeUnit(ct: string | null | undefined, t: (k: any) => string): string {
  if (ct === "bao") return t("bao_unit");
  if (ct === "san_luong_kg") return "kg";
  return t("ho_unit");
}

/**
 * Attendance is stored in one legacy collection for a worker/garden pair.
 * A missing jobType is legacy làm công data; it must never be treated as
 * harvest-day data because that would make the "Hái ngày" totals include
 * ordinary làm công days.
 */
function _attendanceBelongsToJob(record: Pick<DayRecord, "jobType">, jobType: string): boolean {
  return jobType === "lam_cong"
    ? !record.jobType || record.jobType === "lam_cong"
    : record.jobType === jobType;
}

function _loadAttendanceForJob(uid: string, wid: number, gid: number, jobType: string): Record<string, any> {
  const legacyKey = workerKeys.lcAttendance(uid, String(wid), String(gid));
  let legacy: Record<string, any> = {};
  try { legacy = JSON.parse(localStorage.getItem(legacyKey) || "{}"); } catch {}

  if (jobType === "lam_cong") return legacy;

  let separate: Record<string, any> = {};
  try {
    separate = JSON.parse(
      localStorage.getItem(workerKeys.haiNgayAttendance(uid, String(wid), String(gid), jobType)) || "{}",
    );
  } catch {}

  // Keep old tagged hái ngày entries visible while never importing untagged
  // legacy làm công entries into a harvest total.
  return {
    ...Object.fromEntries(Object.entries(legacy).filter(([, record]) => record.jobType === jobType)),
    ...separate,
  };
}

function StatsDialog({ onClose, workers, gardenOwners, price, t, jobType, ngayTotalIncome = 0, ngayDays = 0, ngayOvertimeTotal = 0, initialWorkerId, initialGardenOwnerId }: {
  onClose: () => void;
  workers: any[];
  gardenOwners: any[];
  price: number;
  t: (k: any) => string;
  jobType: string | null;
  ngayTotalIncome?: number;
  ngayDays?: number;
  ngayOvertimeTotal?: number;
  initialWorkerId?: number | null;
  initialGardenOwnerId?: number | null;
}) {
  const isCustomJob = jobType !== null && jobType !== "hai_ca_phe" && jobType !== "hai_tieu" && jobType !== "lam_cong";
  const { allRecords } = useLocalData();

  const [statsTab, setStatsTab] = useState<"khoan" | "ngay">(jobType === "lam_cong" ? "ngay" : "khoan");
  const todayStr = format(new Date(), "yyyy-MM-dd");
  const [dateFilter, setDateFilter] = useState<"today" | "all" | "custom">("today");
  const [customDate, setCustomDate] = useState<string>(todayStr);
  const [showCustomDatePicker, setShowCustomDatePicker] = useState(false);
  const activeDate = dateFilter === "today" ? todayStr : dateFilter === "custom" ? customDate : null;
  const [selWorkers, setSelWorkers] = useState<Set<number>>(() => initialWorkerId ? new Set([initialWorkerId]) : new Set());
  const [selOwners, setSelOwners] = useState<Set<number>>(() => initialGardenOwnerId ? new Set([initialGardenOwnerId]) : new Set());
  const [showDeductDialog, setShowDeductDialog] = useState(false);
  const [selectedDeductIds, setSelectedDeductIds] = useState<Set<string>>(new Set());
  const [divideBy, setDivideBy] = useState<number>(1);
  const [showCustomDivide, setShowCustomDivide] = useState(false);
  const [customDivideInput, setCustomDivideInput] = useState("");

  const toggleWorker = (id: number) => setSelWorkers(prev => { const s = new Set(prev); s.has(id) ? s.delete(id) : s.add(id); return s; });
  const toggleOwner  = (id: number) => setSelOwners(prev  => { const s = new Set(prev); s.has(id) ? s.delete(id) : s.add(id); return s; });
  const toggleAllWorkers = () => setSelWorkers(selWorkers.size === workers.length ? new Set() : new Set(workers.map((w: any) => w.id)));
  const toggleAllOwners  = () => setSelOwners(selOwners.size  === gardenOwners.length ? new Set() : new Set(gardenOwners.map((g: any) => g.id)));

  const normalizeJt = (jt?: string | null) => jt || "hai_ca_phe";
  const currentJt = normalizeJt(jobType);

  // Compute ngay (lam cong) stats dynamically for the selected workers,
  // so the display updates when you tap a different worker in the dialog.
  const computedNgayStats = useMemo(() => {
    const uid = (() => { try { return localStorage.getItem("pephan_current_uid") || "guest"; } catch { return "guest"; } })();
    let totalDays = 0;
    let totalIncome = 0;
    let totalOvertime = 0;
    for (const wid of selWorkers) {
      for (const gid of selOwners) {
        const salaryKey = workerKeys.adminSalary(uid, String(wid));
        const otRateKey = workerKeys.overtimeRate(uid, String(wid));
        const salary = parseInt(localStorage.getItem(salaryKey) || "200", 10);
        const otRate = parseInt(localStorage.getItem(otRateKey) || "30", 10);
        const statsJobType = jobType === "lam_cong" ? "lam_cong" : currentJt;
        const att = _loadAttendanceForJob(uid, wid, gid, statsJobType);
        const workedEntries = Object.entries(att).filter(([date, v]: [string, any]) =>
          v.status === "worked" && _attendanceBelongsToJob(v, statsJobType) && (activeDate === null || date === activeDate)
        );
        for (const [date, entry] of workedEntries as [string, any][]) {
          const wc = entry.workerCount ?? 1;
          const daySalary = entry.adminSalarySnapshot ?? salary;
          const dayOtRate = entry.overtimeRateSnapshot ?? otRate;
          const slotsTotal = calcSlotsTotalIncome(date, wc, daySalary, dayOtRate);
          const inc = slotsTotal || calcDayIncome(daySalary, dayOtRate, entry.overtimeHours, entry.customHours) * wc;
          totalDays++;
          totalIncome += inc;
          if (!slotsTotal) {
            totalOvertime += (entry.overtimeHours ?? 0) * dayOtRate * 1000 * wc;
          }
        }
      }
    }
    return { totalDays, totalIncome, totalOvertime };
  }, [selWorkers, selOwners, jobType, currentJt, activeDate]);

  const calcType = isCustomJob && jobType ? _getCalcTypeForJob(jobType) : undefined;

  // Synthesize ho-mode records for co-workers that have no real saved record (same logic as HaiKhoanTotals)
  const synthRecords = useMemo(() => {
    if ((!_isHoLike(calcType)) || !jobType) return [];
    const prefix = `${_hoLikePrefix(calcType)}_session_${jobType}_`;
    const synth: any[] = [];
    for (let i = 0; i < localStorage.length; i++) {
      const key = localStorage.key(i);
      if (!key?.startsWith(prefix)) continue;
      const date = key.slice(prefix.length);
      try {
        const session: { workerIds?: number[]; gardenId?: number } = JSON.parse(localStorage.getItem(key) || "{}");
        if (!Array.isArray(session.workerIds) || !session.gardenId) continue;
        if (!selOwners.has(session.gardenId)) continue;
        for (const wid of selWorkers) {
          if (!session.workerIds.includes(wid)) continue;
          const hasReal = allRecords.some(r => r.workerId === wid && r.gardenOwnerId === session.gardenId && r.date === date && normalizeJt(r.jobType) === currentJt && (!isCustomJob || (r.calcType ?? null) === (calcType ?? null)));
          if (hasReal) continue;
          const groupKey = [...session.workerIds].sort((a, b) => a - b).join('-');
          const countKey = `${_hoLikePrefix(calcType)}_count_${jobType}_${groupKey}_${date}`;
          const hoData: _KhoanExtra = JSON.parse(localStorage.getItem(countKey) || "{}");
          const hc2 = hoData.holeCount ?? 0;
          if (hc2 === 0) continue;
          synth.push({ id: `synth_${wid}_${date}`, workerId: wid, gardenOwnerId: session.gardenId, date, jobType, columns: [[hc2]], totalKg: hc2 });
        }
      } catch { /* ignore */ }
    }
    return synth;
  }, [allRecords, selWorkers, selOwners, calcType, jobType, currentJt]);

  const effectiveRecords = useMemo(() => [...allRecords, ...synthRecords], [allRecords, synthRecords]);

  const totalKg = useMemo(() => {
    if (selWorkers.size === 0 || selOwners.size === 0) return 0;
    return effectiveRecords
      .filter(r => selWorkers.has(r.workerId) && selOwners.has(r.gardenOwnerId) && normalizeJt(r.jobType) === currentJt && (!isCustomJob || (r.calcType ?? null) === (calcType ?? null)) && (activeDate === null || r.date === activeDate))
      .reduce((sum, r) => sum + (r.totalKg ?? 0), 0);
  }, [effectiveRecords, selWorkers, selOwners, currentJt, isCustomJob, calcType, activeDate]);

  const totalBags = useMemo(() => {
    if (selWorkers.size === 0 || selOwners.size === 0 || _isHoLike(calcType) || calcType === "sao_hecta") return 0;
    return effectiveRecords
      .filter(r => selWorkers.has(r.workerId) && selOwners.has(r.gardenOwnerId) && normalizeJt(r.jobType) === currentJt && (!isCustomJob || (r.calcType ?? null) === (calcType ?? null)) && (activeDate === null || r.date === activeDate))
      .reduce((sum, r) => sum + getRecordTotalBags(r), 0);
  }, [effectiveRecords, selWorkers, selOwners, currentJt, isCustomJob, calcType, activeDate]);

  const totalIncome = useMemo(() => {
    if (selWorkers.size === 0 || selOwners.size === 0) return 0;
    return effectiveRecords
      .filter(r => selWorkers.has(r.workerId) && selOwners.has(r.gardenOwnerId) && normalizeJt(r.jobType) === currentJt && (!isCustomJob || (r.calcType ?? null) === (calcType ?? null)) && (activeDate === null || r.date === activeDate))
      .reduce((sum: number, r: any) => sum + _getRecordDayIncome(r, calcType, price), 0);
  }, [effectiveRecords, selWorkers, selOwners, currentJt, price, calcType, isCustomJob, activeDate]);
  const hasSelection = selWorkers.size > 0 && selOwners.size > 0;

  // Deduct logic — only when exactly 1 worker + 1 owner selected
  const singleWorkerId = selWorkers.size === 1 ? Array.from(selWorkers)[0] : null;
  const singleOwnerId  = selOwners.size  === 1 ? Array.from(selOwners)[0]  : null;
  const advanceItems   = (singleWorkerId && singleOwnerId)
    ? loadAdvancesItemsForPair(singleOwnerId, singleWorkerId)
    : [];
  const getAdvanceShare = (item: AdvanceItem) => computeAdvanceShare(item, singleWorkerId).shareAmt;
  const advancesTotal = advanceItems
    .filter(i => selectedDeductIds.has(i.id))
    .reduce((s, i) => s + getAdvanceShare(i), 0);
  const netIncome = advancesTotal > 0 ? Math.max(0, totalIncome - advancesTotal) : totalIncome;
  const baseDisplayedIncome = advancesTotal > 0 ? netIncome : totalIncome;
  const displayedIncome = divideBy > 1 ? Math.round(baseDisplayedIncome / divideBy) : baseDisplayedIncome;
  const toggleDeductItem = (id: string) => setSelectedDeductIds(prev => { const s = new Set(prev); s.has(id) ? s.delete(id) : s.add(id); return s; });
  const toggleAllDeduct  = () => setSelectedDeductIds(selectedDeductIds.size === advanceItems.length ? new Set() : new Set(advanceItems.map(i => i.id)));

  const dateFilterBar = (
    <div className="space-y-2">
      <div
        className="flex gap-1 p-1 rounded-full"
        style={{ backgroundColor: CN.well }}
      >
        <button
          type="button"
          onClick={() => setDateFilter("today")}
          className="flex-1 py-1.5 rounded-full text-xs font-extrabold transition-all"
          style={dateFilter === "today"
            ? { backgroundColor: CN.surface, color: CN.ink, fontFamily: CN.fontRounded, boxShadow: "0 1px 2px rgba(0,0,0,0.06)" }
            : { backgroundColor: "transparent", color: CN.secondary, fontFamily: CN.fontRounded }}
        >
          {t("nav_today")}
        </button>
        <button
          type="button"
          onClick={() => setDateFilter("all")}
          className="flex-1 py-1.5 rounded-full text-xs font-extrabold transition-all"
          style={dateFilter === "all"
            ? { backgroundColor: CN.surface, color: CN.ink, fontFamily: CN.fontRounded, boxShadow: "0 1px 2px rgba(0,0,0,0.06)" }
            : { backgroundColor: "transparent", color: CN.secondary, fontFamily: CN.fontRounded }}
        >
          {t("ranking_filter_all")}
        </button>
        <button
          type="button"
          onClick={() => setDateFilter("custom")}
          className="flex-1 py-1.5 px-2 rounded-full text-xs font-extrabold transition-all flex items-center justify-center gap-1"
          style={dateFilter === "custom"
            ? { backgroundColor: CN.surface, color: CN.ink, fontFamily: CN.fontRounded, boxShadow: "0 1px 2px rgba(0,0,0,0.06)" }
            : { backgroundColor: "transparent", color: CN.secondary, fontFamily: CN.fontRounded }}
        >
          <Calendar className="w-3.5 h-3.5 shrink-0" />
          <span className="truncate">
            {dateFilter === "custom" && customDate
              ? format(parseISO(customDate), "dd/MM/yy")
              : t("ranking_filter_pick_date")}
          </span>
        </button>
      </div>
      {dateFilter === "custom" && (
        <button
          type="button"
          onClick={() => setShowCustomDatePicker(true)}
          className="w-full flex items-center justify-between gap-2 px-4 py-2.5 rounded-[20px] active:scale-[0.985] transition-transform"
          style={{ backgroundColor: CN.canvas }}
        >
          <span
            className="text-xs font-bold flex items-center gap-1.5 shrink-0"
            style={{ color: CN.secondary, fontFamily: CN.fontRounded }}
          >
            <Calendar className="w-3.5 h-3.5" style={{ color: CN.accent }} />
            {t("ranking_filter_view_date")}
          </span>
          <span
            className="text-sm font-extrabold tabular-nums flex items-center gap-1"
            style={{ color: CN.ink, fontFamily: CN.fontRounded }}
          >
            {formatDisplayDate(customDate)}
            <ChevronRight className="w-3.5 h-3.5" style={{ color: CN.tertiary }} />
          </span>
        </button>
      )}
      <CornerNookDatePicker
        open={showCustomDatePicker}
        value={customDate}
        onChange={ymd => setCustomDate(ymd)}
        onClose={() => setShowCustomDatePicker(false)}
      />
    </div>
  );

  return (
    <>
      <motion.div
        initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }}
        onClick={onClose}
        className="fixed inset-0 z-40"
        style={{ backgroundColor: "rgba(21,23,28,0.4)", backdropFilter: "blur(4px)" }}
      />
      <motion.div
        initial={{ y: "100%" }} animate={{ y: 0 }} exit={{ y: "100%" }}
        transition={{ type: "spring", damping: 28, stiffness: 320 }}
        className="fixed bottom-0 left-1/2 -translate-x-1/2 w-full max-w-md rounded-t-[30px] z-50 p-5 pb-9 max-h-[85vh] flex flex-col"
        style={{ backgroundColor: CN.surface, fontFamily: CN.fontBody }}
      >
        <div className="flex justify-center pb-3 shrink-0">
          <div className="w-10 h-1.5 rounded-full" style={{ backgroundColor: CN.well }} />
        </div>
        <div className="flex justify-between items-center gap-3 mb-3.5 shrink-0">
          <div className="flex items-center gap-2.5 min-w-0">
            <span
              className="w-8 h-8 rounded-full flex items-center justify-center shrink-0"
              style={{ backgroundColor: CN.well, color: CN.ink }}
            >
              <IconTinhTong className="w-4 h-4" />
            </span>
            <h3
              className="font-extrabold text-[18.5px] tracking-[-0.015em] leading-tight truncate"
              style={{ color: CN.ink, fontFamily: CN.fontRounded }}
            >
              {t("stats_btn")}
            </h3>
          </div>
          <button
            type="button"
            onClick={onClose}
            className="w-9 h-9 rounded-full flex items-center justify-center shrink-0 transition-transform active:scale-95 cursor-pointer"
            style={{ backgroundColor: CN.well, color: CN.ink }}
          >
            <X className="w-4 h-4" strokeWidth={2.4} />
          </button>
        </div>

        {/* Tabs — hide for custom piece-rate jobs and for làm công (always shows income-only view) */}
        {!isCustomJob && jobType !== "lam_cong" && (
          <div className="flex rounded-full p-1 mb-4 shrink-0" style={{ backgroundColor: CN.canvas }}>
            <button
              type="button"
              onClick={() => setStatsTab("khoan")}
              className="flex-1 py-2 rounded-full text-[13px] font-bold transition-colors cursor-pointer"
              style={{
                backgroundColor: statsTab === "khoan" ? CN.ink : "transparent",
                color: statsTab === "khoan" ? CN.inkInverse : CN.secondary,
                fontFamily: CN.fontRounded,
              }}
            >{t("badge_hai_khoan")}</button>
            <button
              type="button"
              onClick={() => setStatsTab("ngay")}
              className="flex-1 py-2 rounded-full text-[13px] font-bold transition-colors cursor-pointer"
              style={{
                backgroundColor: statsTab === "ngay" ? CN.ink : "transparent",
                color: statsTab === "ngay" ? CN.inkInverse : CN.secondary,
                fontFamily: CN.fontRounded,
              }}
            >{t("badge_hai_ngay")}</button>
          </div>
        )}

        <div className="overflow-y-auto flex-1 space-y-4">
          {statsTab === "ngay" ? (
            <div className="space-y-3.5">
              {/* Worker selector */}
              <div>
                <div className="flex items-center justify-between mb-2">
                  <p className="text-xs font-bold" style={{ color: CN.secondary, fontFamily: CN.fontRounded }}>
                    {t(jobType === "lam_cong" ? "worker_label_lc" : "worker_label")}
                  </p>
                  <button
                    type="button"
                    onClick={toggleAllWorkers}
                    className="text-xs font-bold cursor-pointer transition-opacity active:opacity-70"
                    style={{ color: CN.secondary, fontFamily: CN.fontRounded }}
                  >
                    {selWorkers.size === workers.length ? t("stats_deselect") : t("stats_select_all")}
                  </button>
                </div>
                <div className="flex flex-wrap gap-2">
                  {workers.map((w: any) => {
                    const active = selWorkers.has(w.id);
                    return (
                      <button
                        type="button"
                        key={w.id}
                        onClick={() => toggleWorker(w.id)}
                        className="px-3.5 py-1.5 rounded-full text-[13px] font-bold transition-transform active:scale-95 cursor-pointer"
                        style={{
                          backgroundColor: active ? CN.ink : CN.canvas,
                          color: active ? CN.inkInverse : CN.text,
                          fontFamily: CN.fontRounded,
                        }}
                      >{w.name}</button>
                    );
                  })}
                </div>
              </div>
              {/* Owner selector */}
              <div>
                <div className="flex items-center justify-between mb-2">
                  <p className="text-xs font-bold" style={{ color: CN.secondary, fontFamily: CN.fontRounded }}>
                    {t(jobType === "lam_cong" ? "garden_label_lc" : "garden_label")}
                  </p>
                  <button
                    type="button"
                    onClick={toggleAllOwners}
                    className="text-xs font-bold cursor-pointer transition-opacity active:opacity-70"
                    style={{ color: CN.secondary, fontFamily: CN.fontRounded }}
                  >
                    {selOwners.size === gardenOwners.length ? t("stats_deselect") : t("stats_select_all")}
                  </button>
                </div>
                <div className="flex flex-wrap gap-2">
                  {gardenOwners.map((g: any) => {
                    const active = selOwners.has(g.id);
                    return (
                      <button
                        type="button"
                        key={g.id}
                        onClick={() => toggleOwner(g.id)}
                        className="px-3.5 py-1.5 rounded-full text-[13px] font-bold transition-transform active:scale-95 cursor-pointer"
                        style={{
                          backgroundColor: active ? CN.ink : CN.canvas,
                          color: active ? CN.inkInverse : CN.text,
                          fontFamily: CN.fontRounded,
                        }}
                      >{g.name}</button>
                    );
                  })}
                </div>
              </div>
              {dateFilterBar}
              {/* Results */}
              {!hasSelection ? (
                <div
                  className="py-8 px-4 rounded-[24px] flex flex-col items-center justify-center text-center"
                  style={{ backgroundColor: CN.canvas }}
                >
                  <div
                    className="w-11 h-11 rounded-[15px] border-2 border-dashed flex items-center justify-center mb-2.5"
                    style={{ borderColor: CN.hairline, color: CN.tertiary }}
                  >
                    <IconTinhTong className="w-5 h-5" />
                  </div>
                  <p className="text-[13.5px] font-semibold" style={{ color: CN.secondary, fontFamily: CN.fontRounded }}>
                    {t("stats_no_data")}
                  </p>
                </div>
              ) : computedNgayStats.totalDays === 0 ? (
                <div
                  className="py-8 px-4 rounded-[24px] flex flex-col items-center justify-center text-center"
                  style={{ backgroundColor: CN.canvas }}
                >
                  <div
                    className="w-11 h-11 rounded-[15px] border-2 border-dashed flex items-center justify-center mb-2.5"
                    style={{ borderColor: CN.hairline, color: CN.tertiary }}
                  >
                    <IconTinhTong className="w-5 h-5" />
                  </div>
                  <p className="text-[13.5px] font-semibold" style={{ color: CN.secondary, fontFamily: CN.fontRounded }}>
                    {t("reconcile_no_data")}
                  </p>
                </div>
              ) : (
                <div
                  className="rounded-[24px] p-4 space-y-3"
                  style={{ backgroundColor: CN.cardInkBg }}
                >
                  <div className="flex justify-between items-center">
                    <span className="text-xs font-bold" style={{ color: CN.cardInkMuted, fontFamily: CN.fontRounded }}>
                      {t(jobType === "lam_cong" ? "badge_lam_ngay" : "badge_hai_ngay")}
                    </span>
                    <span className="text-xs font-extrabold tabular-nums" style={{ color: CN.cardInkFg, fontFamily: CN.fontRounded }}>
                      {computedNgayStats.totalDays} {t("days_unit")}
                    </span>
                  </div>
                  <div className="h-px" style={{ backgroundColor: CN.cardInkMuted, opacity: 0.25 }} />
                  <div className="flex justify-between items-center">
                    <span className="text-xs font-semibold" style={{ color: CN.cardInkMuted }}>
                      {t("stats_total_income")}
                    </span>
                    <span className="text-xl font-extrabold tabular-nums" style={{ color: CN.cardInkFg, fontFamily: CN.fontRounded }}>
                      {computedNgayStats.totalIncome.toLocaleString("vi-VN")} đ
                    </span>
                  </div>
                  {computedNgayStats.totalOvertime > 0 && (
                    <div className="flex justify-between items-center text-xs">
                      <span className="font-medium" style={{ color: CN.cardInkMuted }}>
                        {t("overtime_total_label") || "Tổng tăng ca"}
                      </span>
                      <span className="font-bold tabular-nums" style={{ color: CN.accent, fontFamily: CN.fontRounded }}>
                        +{computedNgayStats.totalOvertime.toLocaleString("vi-VN")} đ
                      </span>
                    </div>
                  )}
                  <div className="h-px" style={{ backgroundColor: CN.cardInkMuted, opacity: 0.25 }} />
                  <div className="flex justify-between items-center">
                    <span className="text-sm font-bold" style={{ color: CN.cardInkMuted, fontFamily: CN.fontRounded }}>
                      {t("total_income_label") || "Thu nhập hái ngày"}
                    </span>
                    <span className="text-lg font-extrabold tabular-nums" style={{ color: CN.cardInkFg, fontFamily: CN.fontRounded }}>
                      {computedNgayStats.totalIncome.toLocaleString("vi-VN")} đ
                    </span>
                  </div>
                </div>
              )}
            </div>
          ) : (
          <>
          {/* Worker selector */}
          <div>
            <div className="flex items-center justify-between mb-2">
              <p className="text-xs font-bold" style={{ color: CN.secondary, fontFamily: CN.fontRounded }}>
                {calcType === "sao_hecta" ? t("doi_lam_label") : t(isCustomJob ? "worker_label_khoan" : "worker_label")}
              </p>
              <button
                type="button"
                onClick={toggleAllWorkers}
                className="text-xs font-bold cursor-pointer transition-opacity active:opacity-70"
                style={{ color: CN.secondary, fontFamily: CN.fontRounded }}
              >
                {selWorkers.size === workers.length ? t("stats_deselect") : t("stats_select_all")}
              </button>
            </div>
            <div className="flex flex-wrap gap-2">
              {workers.map((w: any) => {
                const active = selWorkers.has(w.id);
                return (
                  <button
                    type="button"
                    key={w.id}
                    onClick={() => toggleWorker(w.id)}
                    className="px-3.5 py-1.5 rounded-full text-[13px] font-bold transition-transform active:scale-95 cursor-pointer"
                    style={{
                      backgroundColor: active ? CN.ink : CN.canvas,
                      color: active ? CN.inkInverse : CN.text,
                      fontFamily: CN.fontRounded,
                    }}
                  >{w.name}</button>
                );
              })}
            </div>
          </div>

          {/* Owner selector */}
          <div>
            <div className="flex items-center justify-between mb-2">
              <p className="text-xs font-bold" style={{ color: CN.secondary, fontFamily: CN.fontRounded }}>
                {t("garden_label")}
              </p>
              <button
                type="button"
                onClick={toggleAllOwners}
                className="text-xs font-bold cursor-pointer transition-opacity active:opacity-70"
                style={{ color: CN.secondary, fontFamily: CN.fontRounded }}
              >
                {selOwners.size === gardenOwners.length ? t("stats_deselect") : t("stats_select_all")}
              </button>
            </div>
            <div className="flex flex-wrap gap-2">
              {gardenOwners.map((g: any) => {
                const active = selOwners.has(g.id);
                return (
                  <button
                    type="button"
                    key={g.id}
                    onClick={() => toggleOwner(g.id)}
                    className="px-3.5 py-1.5 rounded-full text-[13px] font-bold transition-transform active:scale-95 cursor-pointer"
                    style={{
                      backgroundColor: active ? CN.ink : CN.canvas,
                      color: active ? CN.inkInverse : CN.text,
                      fontFamily: CN.fontRounded,
                    }}
                  >{g.name}</button>
                );
              })}
            </div>
          </div>

          {dateFilterBar}

          {/* Results */}
          <div
            className="rounded-[24px] p-4 transition-colors"
            style={{ backgroundColor: hasSelection ? CN.cardInkBg : CN.canvas }}
          >
            {!hasSelection ? (
              <p className="text-[13.5px] font-semibold text-center py-3" style={{ color: CN.secondary, fontFamily: CN.fontRounded }}>
                {t("stats_no_data")}
              </p>
            ) : (
              <>
                <div className="flex items-stretch gap-3">
                  <div className="flex-1 text-center min-w-0">
                    <p className="text-xs font-bold mb-1" style={{ color: CN.cardInkMuted, fontFamily: CN.fontRounded }}>
                      {t("stats_total_kg")}
                    </p>
                    <p className="text-[22px] font-extrabold leading-tight tabular-nums" style={{ color: CN.cardInkFg, fontFamily: CN.fontRounded }}>
                      <AnimatedCounter value={totalKg} suffix={` ${_isHoLike(calcType) ? _getHoLikeUnit(calcType, t) : calcType === "sao_hecta" ? t("sao_unit") : "kg"}`} />
                    </p>
                    {totalBags > 0 && (
                      <p
                        className="inline-block text-[11px] font-extrabold px-2 py-0.5 rounded-full mt-1.5 tabular-nums"
                        style={{ backgroundColor: CN.accentSoft, color: CN.accent, fontFamily: CN.fontRounded }}
                      >
                        {totalBags.toLocaleString("vi-VN")} {t("bao_unit")}
                      </p>
                    )}
                    <p className="text-[11.5px] font-medium mt-1.5" style={{ color: CN.cardInkMuted }}>
                      {selWorkers.size} {t("stat_worker_unit")} × {selOwners.size} {t("stat_garden_unit")}
                    </p>
                  </div>
                  {(price > 0 || _isHoLike(calcType) || calcType === "sao_hecta") && (
                    <>
                      <div className="w-px self-stretch shrink-0" style={{ backgroundColor: CN.cardInkMuted, opacity: 0.25 }} />
                      <div className="flex-1 text-center min-w-0">
                        <p className="text-xs font-bold mb-1" style={{ color: CN.cardInkMuted, fontFamily: CN.fontRounded }}>
                          {divideBy > 1 ? t("per_person_label") : t("stats_total_income")}
                        </p>
                        <p className="text-[22px] font-extrabold leading-tight tabular-nums" style={{ color: CN.cardInkFg, fontFamily: CN.fontRounded }}>
                          <AnimatedCounter value={displayedIncome} suffix=" đ" />
                        </p>
                        {divideBy > 1 && (
                          <p className="text-[11px] font-semibold mt-0.5 tabular-nums" style={{ color: CN.cardInkMuted }}>
                            {Math.round(baseDisplayedIncome).toLocaleString("vi-VN")} đ ÷ {divideBy}
                          </p>
                        )}
                        {advancesTotal > 0 && (
                          <p className="text-xs font-bold mt-1 tabular-nums" style={{ color: CN.accent, fontFamily: CN.fontRounded }}>
                            -{(advancesTotal / 1000).toLocaleString("vi-VN")}k {t("deducted_label")}
                          </p>
                        )}
                        {!_isHoLike(calcType) && calcType !== "sao_hecta" && (
                          <p className="text-[11.5px] font-medium mt-1.5 tabular-nums" style={{ color: CN.cardInkMuted }}>
                            {price} {t("price_unit")}
                          </p>
                        )}
                        {/* Divide chips: 1, 2, 3, 4, + */}
                        <div className="flex items-center justify-center gap-1 mt-2">
                          {[1, 2, 3, 4].map(n => {
                            const active = divideBy === n && !showCustomDivide;
                            return (
                              <button
                                key={n}
                                type="button"
                                onClick={() => {
                                  setDivideBy(n);
                                  setShowCustomDivide(false);
                                  setCustomDivideInput("");
                                }}
                                aria-label={`÷ ${n}`}
                                className="flex-1 min-w-0 h-7 rounded-full text-[11.5px] font-extrabold tabular-nums transition-transform active:scale-95 cursor-pointer"
                                style={{
                                  backgroundColor: active ? CN.cardInkFg : "rgba(255,255,255,0.12)",
                                  color: active ? CN.cardInkBg : CN.cardInkFg,
                                  fontFamily: CN.fontRounded,
                                }}
                              >
                                {n}
                              </button>
                            );
                          })}
                          {showCustomDivide ? (
                            <input
                              autoFocus
                              type="number"
                              inputMode="numeric"
                              min={1}
                              value={customDivideInput}
                              onChange={e => setCustomDivideInput(e.target.value)}
                              onKeyDown={e => {
                                if (e.key === "Enter") {
                                  const v = parseInt(customDivideInput, 10);
                                  if (v >= 1) { setDivideBy(v); setShowCustomDivide(false); setCustomDivideInput(""); }
                                }
                                if (e.key === "Escape") { setShowCustomDivide(false); setCustomDivideInput(""); }
                              }}
                              onBlur={() => {
                                const v = parseInt(customDivideInput, 10);
                                if (v >= 1) setDivideBy(v);
                                setShowCustomDivide(false);
                                setCustomDivideInput("");
                              }}
                              placeholder="?"
                              className="flex-1 min-w-0 h-7 rounded-full text-[11.5px] font-extrabold text-center outline-none tabular-nums"
                              style={{
                                backgroundColor: CN.cardInkFg,
                                color: CN.cardInkBg,
                                fontFamily: CN.fontRounded,
                              }}
                            />
                          ) : (
                            <button
                              type="button"
                              onClick={() => { setShowCustomDivide(true); setCustomDivideInput(""); }}
                              aria-label="Chia số khác"
                              className="flex-1 min-w-0 h-7 rounded-full text-[11.5px] font-extrabold tabular-nums transition-transform active:scale-95 cursor-pointer"
                              style={{
                                backgroundColor: divideBy > 4 ? CN.cardInkFg : "rgba(255,255,255,0.12)",
                                color: divideBy > 4 ? CN.cardInkBg : CN.cardInkFg,
                                fontFamily: CN.fontRounded,
                              }}
                            >
                              {divideBy > 4 ? divideBy : "+"}
                            </button>
                          )}
                        </div>
                      </div>
                    </>
                  )}
                </div>
                {/* Deduct button — only for single worker+owner pair */}
                {singleWorkerId && singleOwnerId && price > 0 && (
                  <button
                    type="button"
                    onClick={() => setShowDeductDialog(true)}
                    className="mt-3.5 w-full flex items-center justify-between gap-2 px-4 py-3 rounded-[18px] transition-transform active:scale-[0.98] cursor-pointer"
                    style={{ backgroundColor: CN.surface }}
                  >
                    <span className="flex items-center gap-2 text-[13.5px] font-bold" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                      <IcoCart className="w-4 h-4 shrink-0" />
                      {t("deduct_btn")}
                    </span>
                    {advancesTotal > 0
                      ? (
                        <span className="text-xs font-extrabold tabular-nums" style={{ color: CN.accent, fontFamily: CN.fontRounded }}>
                          -{(advancesTotal / 1000).toLocaleString("vi-VN")}k
                        </span>
                      )
                      : advanceItems.length > 0
                        ? (
                          <span
                            className="text-[11px] font-extrabold px-2.5 py-0.5 rounded-full tabular-nums"
                            style={{ backgroundColor: CN.accentSoft, color: CN.accent, fontFamily: CN.fontRounded }}
                          >
                            {advanceItems.length} {t("adv_count_found")}
                          </span>
                        )
                        : (
                          <span className="text-xs font-medium" style={{ color: CN.tertiary }}>
                            {t("no_advances")}
                          </span>
                        )
                    }
                  </button>
                )}
              </>
            )}
          </div>
          </>
          )}
        </div>
      </motion.div>

      {/* Deduct dialog */}
      <DeductAdvanceSheet
        open={showDeductDialog}
        onClose={() => setShowDeductDialog(false)}
        advanceItems={advanceItems}
        selectedDeductIds={selectedDeductIds}
        toggleDeductItem={toggleDeductItem}
        toggleAllDeduct={toggleAllDeduct}
        workerIdForShare={singleWorkerId}
        advancesTotal={advancesTotal}
        t={t}
        backdropZClass="z-[60]"
        sheetZClass="z-[70]"
      />
    </>
  );
}

type AdvanceItem = { id: string; name: string; quantity: number; price: number; date: string; sharedWorkerIds?: number[]; sharedWorkerCounts?: Record<number, number>; paid?: boolean; paidAt?: string; };

function loadAdvancesItemsForPair(ownerId: number | null, workerId: number | null): AdvanceItem[] {
  try {
    const key = `pephan_advances_${ownerId ?? 0}_${workerId ?? 0}`;
    const saved = localStorage.getItem(key);
    const parsed: AdvanceItem[] = saved ? JSON.parse(saved) : [];
    return parsed.filter(i => !i.paid);
  } catch { return []; }
}


function LamCongTotals() {
  const { attendance, adminSalary, overtimeRate, periods } = useLamCong();
  const [selectedPeriodId, setSelectedPeriodId] = useState<string | "current">("current");
  const { gardenOwnerId, workerId, setWorkerId, setGardenOwnerId, jobType } = useAppState();
  const { data: gardenOwners, isFetched: gardensFetched } = useGetGardenOwners();
  const { data: workers, isFetched: workersFetched } = useGetWorkers();
  const t = useT();
  const { preset } = useUITheme();
  const [expandedDate, setExpandedDate] = useState<string | null>(null);
  const [expandedSlotDate, setExpandedSlotDate] = useState<string | null>(null);
  const [showDeductDialog, setShowDeductDialog] = useState(false);
  const [selectedDeductIds, setSelectedDeductIds] = useState<Set<string>>(new Set());
  const [showPrintDialog, setShowPrintDialog] = useState(false);

  const [printWorkerId, setPrintWorkerId] = useState<number | null>(workerId);
  const [printOwnerId, setPrintOwnerId] = useState<number | null>(gardenOwnerId);
  const [showWorkerPicker, setShowWorkerPicker] = useState(false);
  const [showOwnerPicker, setShowOwnerPicker] = useState(false);

  const [validationMsg, setValidationMsg] = useState<string | null>(null);

  // ── New feature states ───────────────────────────────────
  const [showStatsDialog_lc, setShowStatsDialog_lc] = useState(false);
  const [showRankingDialog_lc, setShowRankingDialog_lc] = useState(false);
  const [rankingDateFilter_lc, setRankingDateFilter_lc] = useState<"today" | "all" | "custom">("all");
  const [rankingCustomDate_lc, setRankingCustomDate_lc] = useState<string>(() => format(new Date(), "yyyy-MM-dd"));
  const [showRankingDatePicker_lc, setShowRankingDatePicker_lc] = useState(false);
  const [showDayDeductDialog_lc, setShowDayDeductDialog_lc] = useState(false);
  const [showHistoryDialog_lc, setShowHistoryDialog_lc] = useState(false);
  const [deductedDayKeys_lc, setDeductedDayKeys_lc] = useState<Set<string>>(new Set());
  const [customDayAmounts_lc, setCustomDayAmounts_lc] = useState<Record<string, string>>({});
  const [customAmountDialogKey_lc, setCustomAmountDialogKey_lc] = useState<string | null>(null);
  const [tempCustomAmount_lc, setTempCustomAmount_lc] = useState("");

  // Sync print pair with global state changes and reset deductions
  useEffect(() => { setPrintWorkerId(workerId); }, [workerId]);
  useEffect(() => { setPrintOwnerId(gardenOwnerId); setSelectedDeductIds(new Set()); }, [gardenOwnerId]);

  // ── Persist day-deduct state in localStorage per worker+owner pair ──
  // Reload whenever the selected worker/owner changes (tab switch restores saved values)
  const dayDeductPairKey_lc = `w${workerId ?? 0}_g${gardenOwnerId ?? 0}`;
  const loadedDayDeductPairRef_lc = useRef<string | null>(null);
  useEffect(() => {
    const keysKey = `pephan_day_deduct_keys_${dayDeductPairKey_lc}`;
    const amtsKey = `pephan_day_deduct_amounts_${dayDeductPairKey_lc}`;
    try {
      setDeductedDayKeys_lc(new Set(JSON.parse(localStorage.getItem(keysKey) || "[]")));
      setCustomDayAmounts_lc(JSON.parse(localStorage.getItem(amtsKey) || "{}"));
    } catch {
      setDeductedDayKeys_lc(new Set());
      setCustomDayAmounts_lc({});
    }
    loadedDayDeductPairRef_lc.current = dayDeductPairKey_lc;
  }, [dayDeductPairKey_lc]);

  // Save deducted day keys to localStorage whenever they change
  useEffect(() => {
    if (loadedDayDeductPairRef_lc.current !== dayDeductPairKey_lc) return;
    const keysKey = `pephan_day_deduct_keys_${dayDeductPairKey_lc}`;
    try {
      localStorage.setItem(keysKey, JSON.stringify([...deductedDayKeys_lc]));
      window.dispatchEvent(new CustomEvent("pephan:day-deduct-changed"));
    } catch {}
  }, [deductedDayKeys_lc, dayDeductPairKey_lc]);

  // Save custom deduct amounts to localStorage whenever they change
  useEffect(() => {
    if (loadedDayDeductPairRef_lc.current !== dayDeductPairKey_lc) return;
    const amtsKey = `pephan_day_deduct_amounts_${dayDeductPairKey_lc}`;
    try {
      localStorage.setItem(amtsKey, JSON.stringify(customDayAmounts_lc));
      window.dispatchEvent(new CustomEvent("pephan:day-deduct-changed"));
    } catch {}
  }, [customDayAmounts_lc, dayDeductPairKey_lc]);

  const showValidation = (msg: string) => {
    setValidationMsg(msg);
    setTimeout(() => setValidationMsg(null), 2500);
  };

  const getWorkerName = (id: number | null) =>
    (workers as any[])?.find((w: any) => w.id === id)?.name || (id ? `${t("lc_worker_fallback")} #${id}` : t("not_selected"));
  const getOwnerName = (id: number | null) =>
    (gardenOwners as any[])?.find((g: any) => g.id === id)?.name || (id ? `${t("lc_owner_fallback")} #${id}` : t("not_selected"));

  const advanceItems = loadAdvancesItemsForPair(printOwnerId, printWorkerId);
  const getItemShare = (item: AdvanceItem) => computeAdvanceShare(item, printWorkerId).shareAmt;
  const advancesTotal = advanceItems
    .filter(i => selectedDeductIds.has(i.id))
    .reduce((s, i) => s + getItemShare(i), 0);

  const toggleDeductItem = (id: string) =>
    setSelectedDeductIds(prev => { const s = new Set(prev); s.has(id) ? s.delete(id) : s.add(id); return s; });
  const toggleAllDeduct = () =>
    setSelectedDeductIds(selectedDeductIds.size === advanceItems.length ? new Set() : new Set(advanceItems.map(i => i.id)));

  const entries = useMemo(() => {
    return Object.entries(attendance)
      .sort(([a], [b]) => b.localeCompare(a))
      .map(([date, rec]) => ({ date, ...rec }));
  }, [attendance]);

  // The shared attendance store also contains explicitly tagged hái ngày
  // entries. Keep them out of the làm công page and its period totals.
  const lamCongEntries = useMemo(
    () => entries.filter(e => _attendanceBelongsToJob(e, "lam_cong")),
    [entries],
  );

  // Filter entries to the selected period (or all entries if "current")
  const activeEntries = useMemo(() => {
    if (!periods || periods.length === 0 || selectedPeriodId === "current") {
      // Current = entries after the last closed period (or all if no periods)
      const maxEnd = periods && periods.length > 0 ? periods[periods.length - 1].endDate : null;
      return maxEnd ? lamCongEntries.filter(e => e.date > maxEnd) : lamCongEntries;
    }
    const period = periods.find((p: WorkPeriod) => p.id === selectedPeriodId);
    if (!period) return lamCongEntries;
    return lamCongEntries.filter(e => e.date >= period.startDate && e.date <= period.endDate);
  }, [lamCongEntries, periods, selectedPeriodId]);

  const workedEntries = activeEntries.filter(e => e.status === "worked");
  const absentCount = activeEntries.filter(e => e.status === "absent").length;
  const totalOtHours = workedEntries.reduce((s, e) => s + e.overtimeHours, 0);
  const grossIncome = workedEntries.reduce((s, e) => {
    const wc = e.workerCount ?? 1;
    const daySalary = (e as any).adminSalarySnapshot ?? adminSalary;
    const dayOtRate = (e as any).overtimeRateSnapshot ?? overtimeRate;
    const slotsTotal = calcSlotsTotalIncome(e.date, wc, daySalary, dayOtRate);
    return s + (slotsTotal > 0 ? slotsTotal : calcDayIncome(daySalary, dayOtRate, e.overtimeHours, e.customHours) * wc);
  }, 0);
  // Day deduct total for LamCong
  const dayDeductTotal_lc = useMemo(() => {
    return workedEntries.reduce((sum, e) => {
      const key = e.date;
      if (!deductedDayKeys_lc.has(key)) return sum;
      const wc = e.workerCount ?? 1;
      const daySalary = (e as any).adminSalarySnapshot ?? adminSalary;
      const dayOtRate = (e as any).overtimeRateSnapshot ?? overtimeRate;
      const slotsTotal = calcSlotsTotalIncome(e.date, wc, daySalary, dayOtRate);
      const fullIncome = slotsTotal > 0 ? slotsTotal : calcDayIncome(daySalary, dayOtRate, e.overtimeHours, e.customHours) * wc;
      const customK = customDayAmounts_lc[key];
      const customVnd = customK && customK.trim() !== "" && !isNaN(parseFloat(customK)) && parseFloat(customK) > 0
        ? Math.min(parseFloat(customK) * 1000, fullIncome) : null;
      return sum + (customVnd !== null ? customVnd : fullIncome);
    }, 0);
  }, [deductedDayKeys_lc, workedEntries, adminSalary, overtimeRate, customDayAmounts_lc]);

  const deductedDayItems_lc = useMemo(() => {
    return workedEntries
      .filter(e => deductedDayKeys_lc.has(e.date))
      .map(e => {
        const key = e.date;
        const wc = e.workerCount ?? 1;
        const daySalary = (e as any).adminSalarySnapshot ?? adminSalary;
        const dayOtRate = (e as any).overtimeRateSnapshot ?? overtimeRate;
        const slotsTotal = calcSlotsTotalIncome(e.date, wc, daySalary, dayOtRate);
        const fullIncome = slotsTotal > 0 ? slotsTotal : calcDayIncome(daySalary, dayOtRate, e.overtimeHours, e.customHours) * wc;
        const customK = customDayAmounts_lc[key];
        const customVnd = customK && customK.trim() !== "" && !isNaN(parseFloat(customK)) && parseFloat(customK) > 0
          ? Math.min(parseFloat(customK) * 1000, fullIncome) : null;
        const income = customVnd !== null ? customVnd : fullIncome;
        return { key, label: format(parseISO(key), "dd/MM/yyyy"), income, originalIncome: fullIncome };
      });
  }, [deductedDayKeys_lc, workedEntries, adminSalary, overtimeRate, customDayAmounts_lc]);

  const netIncome = (() => {
    let net = grossIncome;
    if (advancesTotal > 0) net = Math.max(0, net - advancesTotal);
    if (dayDeductTotal_lc > 0) net = Math.max(0, net - dayDeductTotal_lc);
    return net;
  })();

  // Ranking data for LamCong
  const rankingData_lc = useMemo(() => {
    if (!showRankingDialog_lc) return [] as { workerId: number; workerName: string; days: number; income: number }[];
    const uid = (() => { try { return localStorage.getItem("pephan_current_uid") || "guest"; } catch { return "guest"; } })();
    const workerList = (workers as any[]) ?? [];
    const gardenOwnerList = (gardenOwners as any[]) ?? [];
    const todayStr = format(new Date(), "yyyy-MM-dd");
    const activeDate = rankingDateFilter_lc === "today" ? todayStr : rankingDateFilter_lc === "custom" ? rankingCustomDate_lc : null;
    return workerList.map(w => {
      let totalDays = 0;
      let totalIncome = 0;
      const salary = parseInt(localStorage.getItem(`pephan_lc_admin_salary_${uid}_w${w.id}`) || adminSalary.toString(), 10);
      const otRate = parseInt(localStorage.getItem(`pephan_lc_overtime_rate_${uid}_w${w.id}`) || overtimeRate.toString(), 10);
      for (const g of gardenOwnerList) {
        let att: Record<string, any> = {};
        try { att = JSON.parse(localStorage.getItem(`pephan_lc_attendance_${uid}_w${w.id}_g${g.id}`) || "{}"); } catch {}
        const worked = Object.entries(att).filter(([date, v]: [string, any]) =>
          v.status === "worked" && _attendanceBelongsToJob(v, "lam_cong") && (!activeDate || date === activeDate)
        );
        totalDays += worked.length;
        totalIncome += worked.reduce((s, [date, v]: [string, any]) => {
          const wc = v.workerCount ?? 1;
          const ds = v.adminSalarySnapshot ?? salary;
          const dr = v.overtimeRateSnapshot ?? otRate;
          const st = calcSlotsTotalIncome(date, wc, ds, dr);
          return s + (st > 0 ? st : calcDayIncome(ds, dr, v.overtimeHours, v.customHours) * wc);
        }, 0);
      }
      return { workerId: w.id, workerName: w.name, days: totalDays, income: totalIncome };
    }).filter(r => r.days > 0).sort((a, b) => b.income - a.income);
  }, [showRankingDialog_lc, rankingDateFilter_lc, rankingCustomDate_lc, workers, gardenOwners, adminSalary, overtimeRate]);


  const handlePrint = () => {
    if (!workersFetched || !gardensFetched) { showValidation(t("val_loading")); return; }
    if (!printWorkerId || !(workers as any[])?.find((w: any) => w.id === printWorkerId)) { showValidation(t("val_need_worker_lc")); return; }
    if (!printOwnerId || !(gardenOwners as any[])?.find((g: any) => g.id === printOwnerId)) { showValidation(t("val_need_garden_lc")); return; }
    const wName = getWorkerName(printWorkerId);
    const oName = getOwnerName(printOwnerId);
    const printEntries = [...activeEntries].sort((a, b) => a.date.localeCompare(b.date));

    const rows = printEntries.map(entry => {
      const dateObj = parseISO(entry.date);
      const dateStr = format(dateObj, "dd/MM/yyyy");
      const dow = getDayName(dateObj, t);
      const isWorked = entry.status === "worked";
      const wc = entry.workerCount ?? 1;
      const dayIncome = isWorked ? calcDayIncome(adminSalary, overtimeRate, entry.overtimeHours, entry.customHours) * wc : 0;
      const workType = !isWorked
        ? "Nghỉ"
        : entry.customHours === 4
          ? "½ ngày (4h)"
          : entry.customHours !== undefined
            ? `${entry.customHours}h tùy chỉnh`
            : "Đủ ngày";
      return `<tr ${!isWorked ? 'class="absent"' : ''}>
        <td>${dateStr}</td>
        <td style="text-transform:capitalize">${dow}</td>
        <td>${workType}</td>
        <td>${wc > 1 ? wc + " " + t("worker_unit_person") : "-"}</td>
        <td>${isWorked && entry.overtimeHours > 0 ? entry.overtimeHours + "h" : "-"}</td>
        <td>${isWorked ? (adminSalary * 1000).toLocaleString("vi-VN") + " đ" : "-"}</td>
        <td>${isWorked && entry.overtimeHours > 0 ? (overtimeRate * entry.overtimeHours * 1000).toLocaleString("vi-VN") + " đ" : "-"}</td>
        <td>${isWorked ? dayIncome.toLocaleString("vi-VN") + " đ" : "-"}</td>
      </tr>`;
    }).join("");

    const deductRow = advancesTotal > 0
      ? `<tr class="deduct-row"><td colspan="7" style="text-align:right;font-style:italic">Trừ ứng tiền</td><td>-${advancesTotal.toLocaleString("vi-VN")} đ</td></tr>`
      : "";

    const html = `<!DOCTYPE html>
<html lang="vi">
<head>
  <meta charset="utf-8">
  <title>Phiếu làm công – ${wName}</title>
  <style>
    body { font-family: Arial, sans-serif; padding: 28px; font-size: 13px; color: #111; }
    h2 { text-align: center; font-size: 18px; margin-bottom: 4px; letter-spacing: 1px; }
    .subtitle { text-align: center; font-size: 12px; color: #555; margin-bottom: 18px; }
    .info-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 6px 24px; margin-bottom: 18px; }
    .info-row { font-size: 12px; }
    .info-label { color: #666; }
    .info-val { font-weight: bold; }
    table { width: 100%; border-collapse: collapse; margin-top: 4px; }
    th { background: #f0fdf4; border: 1px solid #aaa; padding: 7px 8px; text-align: center; font-size: 12px; }
    td { border: 1px solid #aaa; padding: 6px 8px; text-align: center; font-size: 12px; }
    tr.absent td { color: #999; background: #fafafa; }
    tr:nth-child(even):not(.absent) td { background: #f9fafb; }
    .total-row td { background: #fef3c7; font-weight: bold; font-size: 13px; }
    .deduct-row td { color: #dc2626; }
    .net-row td { background: #065f46; color: white; font-weight: bold; font-size: 14px; }
    .footer { margin-top: 24px; display: flex; justify-content: space-between; font-size: 12px; color: #555; }
    @media print { body { padding: 12px; } }
  </style>
</head>
<body>
  <h2>PHIẾU THANH TOÁN LÀM CÔNG</h2>
  <p class="subtitle">Tổng kết công việc theo ngày</p>
  <div class="info-grid">
    <div class="info-row"><span class="info-label">Người làm: </span><span class="info-val">${wName}</span></div>
    <div class="info-row"><span class="info-label">Chủ làm việc: </span><span class="info-val">${oName}</span></div>
    <div class="info-row"><span class="info-label">Lương HC: </span><span class="info-val">${adminSalary} nghìn/ngày</span></div>
    <div class="info-row"><span class="info-label">Giá tăng ca: </span><span class="info-val">${overtimeRate} nghìn/giờ</span></div>
  </div>
  <table>
    <thead>
      <tr>
        <th>Ngày</th>
        <th>Thứ</th>
        <th>Trạng thái</th>
        <th>Số người</th>
        <th>Tăng ca</th>
        <th>Lương HC</th>
        <th>${t("ot_abbr")}</th>
        <th>Thành tiền</th>
      </tr>
    </thead>
    <tbody>${rows}</tbody>
    <tfoot>
      <tr class="total-row">
        <td colspan="2"><strong>Tổng cộng</strong></td>
        <td>${workedEntries.length} ngày / ${absentCount} nghỉ</td>
        <td>-</td>
        <td>${totalOtHours}h</td>
        <td>${(workedEntries.length * adminSalary * 1000).toLocaleString("vi-VN")} đ</td>
        <td>${(totalOtHours * overtimeRate * 1000).toLocaleString("vi-VN")} đ</td>
        <td>${grossIncome.toLocaleString("vi-VN")} đ</td>
      </tr>
      ${deductRow}
      <tr class="net-row">
        <td colspan="7"><strong>Thực nhận</strong></td>
        <td><strong>${netIncome.toLocaleString("vi-VN")} đ</strong></td>
      </tr>
    </tfoot>
  </table>
  <div class="footer">
    <span>Ngày in: ${format(new Date(), "dd/MM/yyyy")}</span>
    <span>PEPHAN – Quản lý thu nhập</span>
  </div>
</body>
</html>`;

    openPrintPreview(html, "Bảng tính công");
  };

  return (
    <div className="p-4 space-y-4 md:p-6 md:max-w-2xl md:mx-auto">
      <AnimatePresence>
        {validationMsg && (
          <motion.div
            key="val-toast-lc"
            initial={{ opacity: 0, y: 20 }}
            animate={{ opacity: 1, y: 0 }}
            exit={{ opacity: 0, y: 20 }}
            className="fixed left-1/2 -translate-x-1/2 z-[9990] max-w-[92vw] px-5 py-2.5 rounded-full text-sm font-bold flex items-center gap-2 text-center pointer-events-none"
            style={{ bottom: "calc(max(14px, var(--safe-bottom, 0px)) + 142px)", backgroundColor: CN.ink, color: CN.surface, boxShadow: CN.dockShadow, fontFamily: CN.fontRounded }}
          >
            <IcoAlertCircle className="w-4 h-4 shrink-0" style={{ color: CN.accent }} />
            {validationMsg}
          </motion.div>
        )}
      </AnimatePresence>
      <div className="flex items-center justify-between px-1 gap-2">
        <h2 className="text-[28px] font-black tracking-tight leading-tight" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>{t("totals_title")}</h2>
        <JobTypeBadge jobType={jobType} />
      </div>

      {/* Period selector — only shown when there are closed periods */}
      {periods && periods.length > 0 && (
        <div className="flex gap-2 overflow-x-auto pb-1 -mx-1 px-1 hide-scrollbar">
          <button
            onClick={() => setSelectedPeriodId("current")}
            className="shrink-0 px-3.5 py-2 rounded-full text-xs font-extrabold transition-all"
            style={selectedPeriodId === "current"
              ? { backgroundColor: CN.ink, color: CN.surface, fontFamily: CN.fontRounded }
              : { backgroundColor: CN.surface, color: CN.secondary, fontFamily: CN.fontRounded }}
          >
            {t("current_period_label")}
          </button>
          {[...periods].reverse().map((p: WorkPeriod, revIdx: number) => {
            const actualIdx = periods.length - 1 - revIdx;
            const startFmt = p.startDate.slice(5).replace("-", "/");
            const endFmt   = p.endDate.slice(5).replace("-", "/");
            const isActive = selectedPeriodId === p.id;
            return (
              <button
                key={p.id}
                onClick={() => setSelectedPeriodId(p.id)}
                className="shrink-0 px-3.5 py-2 rounded-full text-xs font-extrabold transition-all whitespace-nowrap tabular-nums"
                style={isActive
                  ? { backgroundColor: CN.ink, color: CN.surface, fontFamily: CN.fontRounded }
                  : { backgroundColor: CN.surface, color: CN.secondary, fontFamily: CN.fontRounded }}
              >
                {t("period_label")} {actualIdx + 1}: {startFmt}–{endFmt}
              </button>
            );
          })}
        </div>
      )}

      {/* Inline worker / owner display */}
      <div className="grid grid-cols-2 gap-3">
        <div
          className="flex items-center gap-2.5 rounded-[24px] px-3.5 py-3 text-left"
          style={{ backgroundColor: CN.surface }}
        >
          <WorkerFabIcon active={Boolean(workerId)} workerId={workerId} />
          <div className="min-w-0">
            <p className="text-[11px] font-semibold leading-none mb-1" style={{ color: CN.secondary }}>{t("worker_picker")}</p>
            <p className="text-sm font-extrabold truncate" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>{getWorkerName(workerId)}</p>
          </div>
        </div>
        <div
          className="flex items-center gap-2.5 rounded-[24px] px-3.5 py-3 text-left"
          style={{ backgroundColor: CN.surface }}
        >
          <OwnerFabIcon active={Boolean(gardenOwnerId)} ownerId={gardenOwnerId} />
          <div className="min-w-0">
            <p className="text-[11px] font-semibold leading-none mb-1" style={{ color: CN.secondary }}>{t("owner_picker")}</p>
            <p className="text-sm font-extrabold truncate" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>{getOwnerName(gardenOwnerId)}</p>
          </div>
        </div>
      </div>

      {/* Corner Nook Ink Hero Card — Worked Days */}
      <motion.div
        initial={{ scale: 0.97, opacity: 0 }}
        animate={{ scale: 1, opacity: 1 }}
        className="rounded-[30px] p-6 relative overflow-hidden"
        style={{ backgroundColor: CN.ink, color: CN.surface }}
      >
        <div className="flex items-start justify-between gap-3">
          <div>
            <p className="text-sm font-semibold opacity-70 mb-1" style={{ fontFamily: CN.fontRounded }}>{t("worked_days_label")}</p>
            <div className="text-[48px] font-black tracking-tight leading-none tabular-nums" style={{ fontFamily: CN.fontRounded }}>
              {workedEntries.length} <span className="text-xl font-bold opacity-60">{t("days_unit")}</span>
            </div>
          </div>
          <div className="w-12 h-12 rounded-full flex items-center justify-center shrink-0" style={{ backgroundColor: CN.accent, color: CN.surface }}>
            <IconLich className="w-6 h-6" />
          </div>
        </div>
        <div className="flex flex-wrap gap-2 mt-4">
          <span
            className="text-xs font-bold px-3 py-1.5 rounded-full tabular-nums"
            style={{ backgroundColor: "color-mix(in srgb, var(--cn-surface) 14%, transparent)", color: CN.surface, fontFamily: CN.fontRounded }}
          >
            {absentCount} {t("absent_days")}
          </span>
          <span
            className="text-xs font-bold px-3 py-1.5 rounded-full tabular-nums"
            style={{ backgroundColor: "color-mix(in srgb, var(--cn-surface) 14%, transparent)", color: CN.surface, fontFamily: CN.fontRounded }}
          >
            {totalOtHours}{t("ot_hours_short")}
          </span>
        </div>
      </motion.div>

      <GuestGate feature="Tính thu nhập">
        <motion.div
          initial={{ scale: 0.97, opacity: 0 }}
          animate={{ scale: 1, opacity: 1 }}
          transition={{ delay: 0.06 }}
          className="rounded-[30px] p-5 relative overflow-hidden"
          style={{ backgroundColor: CN.surface, color: CN.ink }}
        >
          <div className="flex items-start justify-between gap-3">
            <div>
              <p className="text-sm font-semibold mb-1" style={{ color: CN.secondary, fontFamily: CN.fontRounded }}>{t("total_income")}</p>
              <p className="text-[32px] font-black leading-tight tabular-nums" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                <AnimatedCounter value={netIncome} suffix=" đ" />
              </p>
              {advancesTotal > 0 && (
                <p className="text-xs font-semibold tabular-nums mt-0.5" style={{ color: CN.tertiary }}>({grossIncome.toLocaleString("vi-VN")} đ)</p>
              )}
            </div>
            <div className="w-11 h-11 rounded-full flex items-center justify-center shrink-0" style={{ backgroundColor: CN.well, color: CN.ink }}>
              <IcoDollar className="w-5 h-5" />
            </div>
          </div>
          <div className="flex flex-wrap gap-2 mt-3.5">
            <span className="text-xs font-bold px-3 py-1 rounded-full tabular-nums" style={{ backgroundColor: CN.well, color: CN.text }}>
              {t("salary_label")} {workedEntries.length} {t("days_unit")} × {adminSalary}k
            </span>
            <span className="text-xs font-bold px-3 py-1 rounded-full tabular-nums" style={{ backgroundColor: CN.well, color: CN.text }}>
              {t("overtime_label")} {totalOtHours}h × {overtimeRate}k
            </span>
          </div>
          {advancesTotal > 0 && (
            <p className="text-xs font-bold mt-2.5 tabular-nums" style={{ color: CN.accent }}>
              {t("deducted_label")} -{advancesTotal.toLocaleString("vi-VN")} đ
            </p>
          )}
          {deductedDayItems_lc.length > 0 && (
            <div className="mt-2.5 space-y-1 pt-2.5" style={{ borderTop: `1px solid ${CN.hairline}` }}>
              <div className="flex items-center gap-1 mb-1">
                <span className="text-[11px] font-bold" style={{ color: CN.secondary }}>{t("deducted_days_header")}</span>
                <span className="text-[11px]" style={{ color: CN.tertiary }}>{t("deducted_and")}</span>
                <span className="text-[11px] font-bold" style={{ color: CN.secondary }}>{t("deducted_amount_header")}</span>
              </div>
              {deductedDayItems_lc.map(item => {
                const hasCustom = item.income < item.originalIncome;
                const remaining = item.originalIncome - item.income;
                return (
                  <p key={item.key} className="text-xs flex items-start gap-1.5 tabular-nums" style={{ color: CN.text }}>
                    <IconLich className="w-3 h-3 shrink-0 mt-0.5" style={{ color: CN.secondary }} />
                    <span>
                      {item.label} ({t("badge_lam_ngay")}): <strong>-{item.income.toLocaleString("vi-VN")} đ</strong>
                      {hasCustom && (
                        <span style={{ color: CN.secondary }}> · {t("deducted_remaining")} {remaining.toLocaleString("vi-VN")} đ <span className="opacity-70">({t("deducted_original")}: {item.originalIncome.toLocaleString("vi-VN")} đ)</span></span>
                      )}
                    </span>
                  </p>
                );
              })}
            </div>
          )}
        </motion.div>
      </GuestGate>

      <div className="flex gap-2">
        <div className="grid grid-cols-2 gap-2 shrink-0">
          <GuestGate feature="In phiếu" inline>
            <button
              onClick={() => setShowPrintDialog(true)}
              className="flex items-center justify-center gap-1.5 px-3.5 py-2.5 rounded-full font-extrabold text-xs transition-transform active:scale-95"
              style={{ backgroundColor: CN.ink, color: CN.surface, fontFamily: CN.fontRounded }}
            >
              <IcoPrint className="w-3.5 h-3.5" />
              {t("print_btn")}
            </button>
          </GuestGate>
          <button
            onClick={() => setShowStatsDialog_lc(true)}
            className="flex items-center justify-center gap-1.5 px-3.5 py-2.5 rounded-full font-extrabold text-xs transition-transform active:scale-95"
            style={{ backgroundColor: CN.surface, color: CN.ink, fontFamily: CN.fontRounded }}
          >
            <IconTinhTong className="w-3.5 h-3.5" />
            {t("stats_btn")}
          </button>
          <button
            onClick={() => setShowRankingDialog_lc(true)}
            className="flex items-center justify-center gap-1.5 px-3.5 py-2.5 rounded-full font-extrabold text-xs transition-transform active:scale-95 col-span-2"
            style={{ backgroundColor: CN.surface, color: CN.ink, fontFamily: CN.fontRounded }}
          >
            <IcoTrophy className="w-3.5 h-3.5" style={{ color: CN.accent }} />
            {t("ranking_btn")}
          </button>
        </div>
        <div className="flex-1 min-w-0 flex flex-col gap-2">
          <button
            onClick={() => setShowDayDeductDialog_lc(true)}
            className="flex items-center gap-2 w-full min-w-0 rounded-[20px] px-3.5 py-2.5 active:scale-[0.98] transition-transform overflow-hidden"
            style={{ backgroundColor: CN.surface }}
          >
            <IconLich className="w-4 h-4 shrink-0" style={{ color: CN.ink }} />
            <span className="text-xs font-bold truncate min-w-0" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>{t("deduct_day_btn")}</span>
            <span className="ml-auto shrink-0 flex items-center gap-1">
              {deductedDayKeys_lc.size > 0
                ? <span className="text-xs font-extrabold whitespace-nowrap tabular-nums" style={{ color: CN.accent }}>-{dayDeductTotal_lc.toLocaleString("vi-VN")} đ</span>
                : <span className="text-xs font-semibold tabular-nums" style={{ color: CN.tertiary }}>{workedEntries.length > 0 ? workedEntries.length : ""}</span>
              }
              <ChevronRight className="w-4 h-4" style={{ color: CN.tertiary }} />
            </span>
          </button>
          <button
            onClick={() => setShowDeductDialog(true)}
            className="flex items-center gap-2 w-full min-w-0 rounded-[20px] px-3.5 py-2.5 active:scale-[0.98] transition-transform overflow-hidden"
            style={{ backgroundColor: CN.surface }}
          >
            <IcoCart className="w-4 h-4 shrink-0" style={{ color: CN.accent }} />
            <span className="text-xs font-bold truncate min-w-0" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>{t("deduct_btn")}</span>
            <span className="ml-auto shrink-0 flex items-center gap-1">
              {selectedDeductIds.size > 0
                ? <span className="text-xs font-extrabold tabular-nums" style={{ color: CN.accent }}>-{advancesTotal.toLocaleString("vi-VN")} đ</span>
                : advanceItems.length > 0
                  ? <span className="text-[11px] font-extrabold px-2 py-0.5 rounded-full whitespace-nowrap" style={{ backgroundColor: CN.accentSoft, color: CN.accent }}>{advanceItems.length} {t("adv_count_found")}</span>
                  : <span className="text-xs" style={{ color: CN.tertiary }}>{t("no_advances")}</span>
              }
              <ChevronRight className="w-4 h-4" style={{ color: CN.tertiary }} />
            </span>
          </button>
        </div>
      </div>

      {/* Deduct Dialog (LamCong) */}
      <DeductAdvanceSheet
        open={showDeductDialog}
        onClose={() => setShowDeductDialog(false)}
        advanceItems={advanceItems}
        selectedDeductIds={selectedDeductIds}
        toggleDeductItem={toggleDeductItem}
        toggleAllDeduct={toggleAllDeduct}
        workerIdForShare={printWorkerId}
        advancesTotal={advancesTotal}
        t={t}
      />

      {/* Stats Dialog (LamCong) */}
      <AnimatePresence>
        {showStatsDialog_lc && (
          <StatsDialog
            onClose={() => setShowStatsDialog_lc(false)}
            workers={(workers as any[]) ?? []}
            gardenOwners={(gardenOwners as any[]) ?? []}
            price={0}
            t={t}
            jobType="lam_cong"
            ngayTotalIncome={grossIncome}
            ngayDays={workedEntries.length}
            ngayOvertimeTotal={workedEntries.reduce((s, e) => s + (e.overtimeHours ?? 0) * ((e as any).overtimeRateSnapshot ?? overtimeRate) * 1000, 0)}
            initialWorkerId={workerId}
            initialGardenOwnerId={gardenOwnerId}
          />
        )}
      </AnimatePresence>

      {/* Ranking Dialog (LamCong) */}
      <AnimatePresence>
        {showRankingDialog_lc && (
          <>
            <motion.div
              initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }}
              onClick={() => setShowRankingDialog_lc(false)}
              className="fixed inset-0 z-40"
              style={{ backgroundColor: "rgba(21,23,28,0.4)", backdropFilter: "blur(4px)" }}
            />
            <motion.div
              initial={{ y: "100%" }} animate={{ y: 0 }} exit={{ y: "100%" }}
              transition={{ type: "spring", damping: 28, stiffness: 320 }}
              className="fixed bottom-0 left-1/2 -translate-x-1/2 w-full max-w-md rounded-t-[30px] z-50 p-5 pb-10 max-h-[85vh] flex flex-col"
              style={{ backgroundColor: CN.surface }}
            >
              <div className="flex justify-center pb-3 shrink-0">
                <div className="w-10 h-1.5 rounded-full" style={{ backgroundColor: CN.well }} />
              </div>
              <div className="flex justify-between items-center mb-3.5 shrink-0">
                <h3
                  className="font-extrabold text-[19px] flex items-center gap-2"
                  style={{ color: CN.ink, fontFamily: CN.fontRounded }}
                >
                  <span
                    className="w-8 h-8 rounded-full flex items-center justify-center shrink-0"
                    style={{ backgroundColor: CN.accentSoft, color: CN.accent }}
                  >
                    <IcoTrophy className="w-4 h-4" />
                  </span>
                  {t("ranking_title")}
                </h3>
                <button
                  type="button"
                  onClick={() => setShowRankingDialog_lc(false)}
                  className="w-9 h-9 rounded-full flex items-center justify-center transition-transform active:scale-95"
                  style={{ backgroundColor: CN.well, color: CN.ink }}
                >
                  <X className="w-4 h-4" />
                </button>
              </div>

              {/* Date Filter Segmented Control */}
              <div className="mb-3.5 shrink-0 space-y-2">
                <div
                  className="flex gap-1 p-1 rounded-full"
                  style={{ backgroundColor: CN.well }}
                >
                  <button
                    type="button"
                    onClick={() => setRankingDateFilter_lc("today")}
                    className="flex-1 py-2 px-2 rounded-full text-xs font-extrabold transition-all"
                    style={rankingDateFilter_lc === "today"
                      ? { backgroundColor: CN.surface, color: CN.ink, fontFamily: CN.fontRounded, boxShadow: "0 1px 2px rgba(0,0,0,0.06)" }
                      : { backgroundColor: "transparent", color: CN.secondary, fontFamily: CN.fontRounded }}
                  >
                    {t("nav_today")}
                  </button>
                  <button
                    type="button"
                    onClick={() => setRankingDateFilter_lc("all")}
                    className="flex-1 py-2 px-2 rounded-full text-xs font-extrabold transition-all"
                    style={rankingDateFilter_lc === "all"
                      ? { backgroundColor: CN.surface, color: CN.ink, fontFamily: CN.fontRounded, boxShadow: "0 1px 2px rgba(0,0,0,0.06)" }
                      : { backgroundColor: "transparent", color: CN.secondary, fontFamily: CN.fontRounded }}
                  >
                    {t("ranking_filter_all")}
                  </button>
                  <button
                    type="button"
                    onClick={() => setRankingDateFilter_lc("custom")}
                    className="flex-1 py-2 px-2 rounded-full text-xs font-extrabold transition-all flex items-center justify-center gap-1 min-w-0"
                    style={rankingDateFilter_lc === "custom"
                      ? { backgroundColor: CN.surface, color: CN.ink, fontFamily: CN.fontRounded, boxShadow: "0 1px 2px rgba(0,0,0,0.06)" }
                      : { backgroundColor: "transparent", color: CN.secondary, fontFamily: CN.fontRounded }}
                  >
                    <Calendar className="w-3.5 h-3.5 shrink-0" />
                    <span className="truncate">
                      {rankingDateFilter_lc === "custom" && rankingCustomDate_lc
                        ? format(parseISO(rankingCustomDate_lc), "dd/MM/yy")
                        : t("ranking_filter_pick_date")}
                    </span>
                  </button>
                </div>

                {rankingDateFilter_lc === "custom" && (
                  <button
                    type="button"
                    onClick={() => setShowRankingDatePicker_lc(true)}
                    className="w-full flex items-center justify-between gap-2 px-4 py-2.5 rounded-[20px] active:scale-[0.985] transition-transform"
                    style={{ backgroundColor: CN.canvas }}
                  >
                    <span
                      className="text-xs font-bold flex items-center gap-1.5 shrink-0"
                      style={{ color: CN.secondary, fontFamily: CN.fontRounded }}
                    >
                      <Calendar className="w-3.5 h-3.5" style={{ color: CN.accent }} />
                      {t("ranking_filter_view_date")}
                    </span>
                    <span
                      className="text-sm font-extrabold tabular-nums flex items-center gap-1"
                      style={{ color: CN.ink, fontFamily: CN.fontRounded }}
                    >
                      {formatDisplayDate(rankingCustomDate_lc)}
                      <ChevronRight className="w-3.5 h-3.5" style={{ color: CN.tertiary }} />
                    </span>
                  </button>
                )}
                <CornerNookDatePicker
                  open={showRankingDatePicker_lc}
                  value={rankingCustomDate_lc}
                  onChange={ymd => setRankingCustomDate_lc(ymd)}
                  onClose={() => setShowRankingDatePicker_lc(false)}
                />
              </div>

              <div className="flex-1 overflow-y-auto space-y-2.5">
                {rankingData_lc.length === 0 ? (
                  <div className="py-10 text-center" style={{ color: CN.tertiary }}>
                    <IcoTrophy className="w-10 h-10 mx-auto mb-2 opacity-35" />
                    <p className="text-sm font-semibold" style={{ fontFamily: CN.fontRounded }}>{t("ranking_no_data")}</p>
                  </div>
                ) : (() => {
                  const maxIncome = Math.max(...rankingData_lc.map(d => d.income), 1);
                  return rankingData_lc.map((item, idx) => {
                    const pct = Math.max(8, Math.round((item.income / maxIncome) * 100));
                    const isLeader = idx === 0;
                    return (
                      <div
                        key={item.workerId}
                        className="px-4 py-3.5 rounded-[24px] space-y-2.5"
                        style={{ backgroundColor: CN.well }}
                      >
                        <div className="flex items-center gap-3">
                          <span
                            className="w-7 h-7 rounded-full flex items-center justify-center text-xs font-black shrink-0 tabular-nums"
                            style={isLeader
                              ? { backgroundColor: CN.accent, color: "#FFFFFF", fontFamily: CN.fontRounded }
                              : { backgroundColor: CN.surface, color: CN.ink, fontFamily: CN.fontRounded }}
                          >
                            {idx + 1}
                          </span>
                          <WorkerFabIcon active size={32} workerId={item.workerId} />
                          <div className="flex-1 min-w-0">
                            <p
                              className="font-extrabold text-[15px] truncate leading-tight"
                              style={{ color: CN.ink, fontFamily: CN.fontRounded }}
                            >
                              {item.workerName}
                            </p>
                            <p
                              className="text-xs font-semibold tabular-nums mt-0.5"
                              style={{ color: CN.secondary }}
                            >
                              {item.days} {t("ranking_days_unit")}
                            </p>
                          </div>
                          <div className="text-right shrink-0">
                            <p
                              className="font-black text-[15px] tabular-nums"
                              style={{ color: isLeader ? CN.accent : CN.ink, fontFamily: CN.fontRounded }}
                            >
                              {item.income.toLocaleString("vi-VN")} đ
                            </p>
                          </div>
                        </div>
                        <div
                          className="h-2.5 w-full rounded-full overflow-hidden"
                          style={{ backgroundColor: CN.surface }}
                        >
                          <div
                            className="h-full rounded-full transition-all duration-500"
                            style={{
                              width: `${pct}%`,
                              backgroundColor: isLeader ? CN.accent : CN.ink,
                            }}
                          />
                        </div>
                      </div>
                    );
                  });
                })()}
              </div>
            </motion.div>
          </>
        )}
      </AnimatePresence>


      {/* Day Deduct Dialog (LamCong) */}
      <AnimatePresence>
        {showDayDeductDialog_lc && (
          <>
            <motion.div
              initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }}
              onClick={() => setShowDayDeductDialog_lc(false)}
              className="fixed inset-0 z-40"
              style={{ backgroundColor: "rgba(21,23,28,0.4)", backdropFilter: "blur(4px)" }}
            />
            <motion.div
              initial={{ y: "100%" }} animate={{ y: 0 }} exit={{ y: "100%" }}
              transition={{ type: "spring", damping: 28, stiffness: 320 }}
              className="fixed bottom-0 left-1/2 -translate-x-1/2 w-full max-w-md rounded-t-[30px] z-50 p-5 pb-9 max-h-[85vh] flex flex-col"
              style={{ backgroundColor: CN.surface, fontFamily: CN.fontBody }}
            >
              <div className="flex justify-center pb-3 shrink-0">
                <div className="w-10 h-1.5 rounded-full" style={{ backgroundColor: CN.well }} />
              </div>
              <div className="flex justify-between items-center gap-3 mb-1 shrink-0">
                <div className="flex items-center gap-2.5 min-w-0">
                  <span
                    className="w-8 h-8 rounded-full flex items-center justify-center shrink-0"
                    style={{ backgroundColor: CN.well, color: CN.ink }}
                  >
                    <IconLich className="w-4 h-4" />
                  </span>
                  <h3
                    className="font-extrabold text-[18.5px] tracking-[-0.015em] leading-tight truncate"
                    style={{ color: CN.ink, fontFamily: CN.fontRounded }}
                  >
                    {t("pick_day_deduct_title")}
                  </h3>
                </div>
                <button
                  type="button"
                  onClick={() => setShowDayDeductDialog_lc(false)}
                  className="w-9 h-9 rounded-full flex items-center justify-center shrink-0 transition-transform active:scale-95 cursor-pointer"
                  style={{ backgroundColor: CN.well, color: CN.ink }}
                >
                  <X className="w-4 h-4" strokeWidth={2.4} />
                </button>
              </div>
              <p className="text-[13px] font-medium mb-4 pl-[42px] shrink-0" style={{ color: CN.secondary }}>
                {t("pick_day_deduct_hint")}
              </p>

              {workedEntries.length === 0 ? (
                <div
                  className="py-9 px-4 rounded-[24px] flex flex-col items-center justify-center text-center"
                  style={{ backgroundColor: CN.canvas }}
                >
                  <div
                    className="w-12 h-12 rounded-[16px] border-2 border-dashed flex items-center justify-center mb-2.5"
                    style={{ borderColor: CN.hairline, color: CN.tertiary }}
                  >
                    <IconLich className="w-6 h-6" />
                  </div>
                  <p className="text-[13.5px] font-semibold" style={{ color: CN.secondary, fontFamily: CN.fontRounded }}>
                    {t("no_day_deduct_items")}
                  </p>
                </div>
              ) : (
                <>
                  {(() => {
                    const allChecked = deductedDayKeys_lc.size === workedEntries.length;
                    return (
                      <button
                        type="button"
                        onClick={() => {
                          if (allChecked) { setDeductedDayKeys_lc(new Set()); setCustomDayAmounts_lc({}); }
                          else { setDeductedDayKeys_lc(new Set(workedEntries.map(e => e.date))); }
                        }}
                        className="w-full flex items-center justify-between gap-2.5 px-4 py-2.5 mb-2.5 rounded-[20px] transition-transform active:scale-[0.98] cursor-pointer shrink-0"
                        style={{ backgroundColor: CN.canvas }}
                      >
                        <span className="flex items-center gap-3 min-w-0">
                          <span
                            className="w-5 h-5 rounded-full flex items-center justify-center shrink-0 transition-colors"
                            style={
                              allChecked
                                ? { backgroundColor: CN.ink, color: CN.inkInverse }
                                : { backgroundColor: CN.surface, boxShadow: `inset 0 0 0 1.5px ${CN.hairline}` }
                            }
                          >
                            {allChecked && <Check className="w-3 h-3" strokeWidth={3} />}
                          </span>
                          <span className="text-[14px] font-bold truncate" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                            {allChecked ? t("deselect_all") : t("select_all")}
                          </span>
                        </span>
                        <span
                          className="text-[11.5px] font-bold px-2 py-0.5 rounded-full tabular-nums shrink-0"
                          style={{ backgroundColor: CN.surface, color: CN.secondary, fontFamily: CN.fontRounded }}
                        >
                          {deductedDayKeys_lc.size}/{workedEntries.length}
                        </span>
                      </button>
                    );
                  })()}
                  <div className="space-y-2 max-h-64 overflow-y-auto pr-0.5">
                    {[...workedEntries].sort((a, b) => b.date.localeCompare(a.date)).map(e => {
                      const key = e.date;
                      const checked = deductedDayKeys_lc.has(key);
                      const wc = e.workerCount ?? 1;
                      const daySalary = (e as any).adminSalarySnapshot ?? adminSalary;
                      const dayOtRate = (e as any).overtimeRateSnapshot ?? overtimeRate;
                      const slotsTotal = calcSlotsTotalIncome(e.date, wc, daySalary, dayOtRate);
                      const fullIncome = slotsTotal > 0 ? slotsTotal : calcDayIncome(daySalary, dayOtRate, e.overtimeHours, e.customHours) * wc;
                      const customK = customDayAmounts_lc[key] ?? "";
                      const customNum = customK.trim() !== "" && !isNaN(parseFloat(customK)) ? parseFloat(customK) : null;
                      const customAmtVnd = customNum !== null && customNum > 0 ? customNum * 1000 : null;
                      const effectiveDeduct = customAmtVnd !== null ? Math.min(customAmtVnd, fullIncome) : fullIncome;
                      const remainingVnd = Math.max(0, fullIncome - effectiveDeduct);
                      const isPartial = checked && customAmtVnd !== null && customAmtVnd < fullIncome;
                      return (
                        <div
                          key={key}
                          className="rounded-[22px] overflow-hidden transition-colors"
                          style={{ backgroundColor: checked ? CN.accentSoft : CN.canvas }}
                        >
                          <button
                            type="button"
                            onClick={() => setDeductedDayKeys_lc(prev => { const s = new Set(prev); s.has(key) ? s.delete(key) : s.add(key); return s; })}
                            className="w-full flex items-center gap-3 px-4 py-3.5 text-left active:scale-[0.98] transition-transform cursor-pointer"
                          >
                            <span
                              className="w-[22px] h-[22px] rounded-full flex items-center justify-center shrink-0 transition-colors"
                              style={
                                checked
                                  ? { backgroundColor: CN.accent, color: "#FFFFFF" }
                                  : { backgroundColor: CN.surface, boxShadow: `inset 0 0 0 1.5px ${CN.hairline}` }
                              }
                            >
                              {checked && <Check className="w-3.5 h-3.5" strokeWidth={3} />}
                            </span>
                            <div className="flex-1 min-w-0">
                              <p className="font-bold text-[14.5px] leading-tight tabular-nums" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                                {format(parseISO(key), "dd/MM/yyyy")}
                              </p>
                              <p className="text-[12px] font-medium capitalize mt-0.5" style={{ color: CN.secondary }}>
                                {getDayName(parseISO(key), t)}
                                {checked && (
                                  <span
                                    className="ml-1.5 font-bold"
                                    style={{ color: isPartial ? CN.accent : CN.ink }}
                                  >
                                    · {isPartial ? `Đã lấy ${(effectiveDeduct / 1000).toLocaleString("vi-VN", { maximumFractionDigits: 1 })}k` : "Đã lấy hết"}
                                  </span>
                                )}
                              </p>
                            </div>
                            <p
                              className="font-extrabold whitespace-nowrap text-[14.5px] shrink-0 tabular-nums"
                              style={{ color: checked ? CN.accent : CN.ink, fontFamily: CN.fontRounded }}
                            >
                              {fullIncome.toLocaleString("vi-VN")} đ
                            </p>
                          </button>
                          {checked && (
                            <div className="px-3.5 pb-3">
                              <button
                                type="button"
                                onClick={() => { setCustomAmountDialogKey_lc(key); setTempCustomAmount_lc(customK); }}
                                className="w-full flex items-center justify-between gap-2 px-3 py-2 rounded-[14px] text-[12px] font-bold transition-transform active:scale-[0.98] cursor-pointer"
                                style={{
                                  backgroundColor: isPartial ? CN.ink : CN.surface,
                                  color: isPartial ? CN.inkInverse : CN.secondary,
                                  fontFamily: CN.fontRounded,
                                }}
                              >
                                <span className="flex items-center gap-1.5 truncate">
                                  <Pencil className="w-3 h-3 shrink-0" />
                                  {isPartial ? `${t("custom_amount_taken_label")}: ${(effectiveDeduct / 1000).toLocaleString("vi-VN", { maximumFractionDigits: 1 })}k` : t("custom_amount_placeholder")}
                                </span>
                                {isPartial && (
                                  <span className="whitespace-nowrap tabular-nums opacity-85">
                                    {t("custom_amount_remaining")} {remainingVnd.toLocaleString("vi-VN")} đ
                                  </span>
                                )}
                              </button>
                            </div>
                          )}
                        </div>
                      );
                    })}
                  </div>
                  <div
                    className="mt-4 rounded-[22px] px-4 py-3.5 flex items-center justify-between gap-2 shrink-0"
                    style={{ backgroundColor: CN.cardInkBg }}
                  >
                    <span className="text-[13px] font-semibold truncate" style={{ color: CN.cardInkMuted, fontFamily: CN.fontRounded }}>
                      {t("total_deduct")} ({deductedDayKeys_lc.size} {t("days_unit")})
                    </span>
                    <span className="font-extrabold text-[18px] tabular-nums whitespace-nowrap" style={{ color: CN.cardInkFg, fontFamily: CN.fontRounded }}>
                      {dayDeductTotal_lc.toLocaleString("vi-VN")} đ
                    </span>
                  </div>
                </>
              )}
              <button
                type="button"
                onClick={() => setShowDayDeductDialog_lc(false)}
                className="w-full mt-3 h-12 rounded-full font-extrabold text-[15px] transition-transform active:scale-[0.97] shrink-0 cursor-pointer"
                style={{ backgroundColor: CN.ink, color: CN.inkInverse, fontFamily: CN.fontRounded }}
              >
                {t("confirm_deduct")}
              </button>
            </motion.div>
          </>
        )}
      </AnimatePresence>

      {/* Custom amount dialog for day deduct (LamCong) */}
      <AnimatePresence>
        {customAmountDialogKey_lc !== null && (() => {
          const e = workedEntries.find(e => e.date === customAmountDialogKey_lc);
          if (!e) return null;
          const wc = e.workerCount ?? 1;
          const daySalary = (e as any).adminSalarySnapshot ?? adminSalary;
          const dayOtRate = (e as any).overtimeRateSnapshot ?? overtimeRate;
          const st = calcSlotsTotalIncome(e.date, wc, daySalary, dayOtRate);
          const maxInc = st > 0 ? st : calcDayIncome(daySalary, dayOtRate, e.overtimeHours, e.customHours) * wc;
          const tempVnd = tempCustomAmount_lc.trim() !== "" && !isNaN(parseFloat(tempCustomAmount_lc)) ? parseFloat(tempCustomAmount_lc) * 1000 : null;
          const tempEff = tempVnd !== null ? Math.min(tempVnd, maxInc) : maxInc;
          const tempRem = maxInc - tempEff;
          return (
            <>
              <motion.div initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }}
                onClick={() => setCustomAmountDialogKey_lc(null)} className="fixed inset-0 bg-black/50 z-[60]" />
              <motion.div
                initial={{ opacity: 0, scale: 0.92 }} animate={{ opacity: 1, scale: 1 }} exit={{ opacity: 0, scale: 0.92 }}
                transition={{ type: "spring", damping: 22, stiffness: 280 }}
                className="fixed inset-x-4 top-1/2 -translate-y-1/2 max-w-sm mx-auto bg-white rounded-3xl z-[70] p-6 shadow-2xl"
              >
                <div className="flex justify-between items-start mb-4">
                  <div>
                    <h4 className="font-bold text-gray-800 text-base">{t("custom_amount_dialog_title")}</h4>
                    <p className="text-xs text-gray-400 mt-0.5">{format(parseISO(customAmountDialogKey_lc), "dd/MM/yyyy")}</p>
                  </div>
                  <button onClick={() => setCustomAmountDialogKey_lc(null)} className="p-1.5 rounded-full hover:bg-gray-100">
                    <X className="w-4 h-4 text-gray-400" />
                  </button>
                </div>
                <div className="bg-[var(--cn-well)] rounded-[22px] p-3 mb-4 flex justify-between items-center">
                  <span className="text-xs text-sky-600 font-medium">{t("full_day_income")}</span>
                  <span className="font-bold text-sky-700">{maxInc.toLocaleString("vi-VN")} đ</span>
                </div>
                <input
                  autoFocus
                  type="number"
                  inputMode="decimal"
                  value={tempCustomAmount_lc}
                  onChange={e => setTempCustomAmount_lc(e.target.value)}
                  placeholder="0"
                  className="w-full h-14 px-4 rounded-2xl border-2 border-sky-300 text-xl font-bold text-center focus:outline-none focus:ring-2 focus:ring-sky-400 bg-white mb-2"
                />
                <p className="text-xs text-center text-gray-400 mb-3">{t("custom_amount_unit_hint")}</p>
                {tempVnd !== null && (
                  <div className="bg-emerald-50 rounded-xl px-4 py-2 mb-3 flex justify-between items-center text-xs">
                    <span className="text-emerald-600 font-medium">{t("custom_amount_remaining")}</span>
                    <span className="font-bold text-emerald-700">{tempRem.toLocaleString("vi-VN")} đ</span>
                  </div>
                )}
                <div className="flex gap-2">
                  <button onClick={() => { setCustomDayAmounts_lc(p => { const n = { ...p }; delete n[customAmountDialogKey_lc!]; return n; }); setCustomAmountDialogKey_lc(null); }}
                    className="flex-1 h-12 bg-gray-100 hover:bg-gray-200 text-gray-700 rounded-2xl font-bold text-sm transition-all"
                  >{t("custom_amount_clear")}</button>
                  <button onClick={() => {
                    const parsed = parseFloat(tempCustomAmount_lc);
                    setCustomDayAmounts_lc(p => {
                      const n = { ...p };
                      if (!tempCustomAmount_lc.trim() || isNaN(parsed) || parsed <= 0 || parsed * 1000 >= maxInc) {
                        delete n[customAmountDialogKey_lc!];
                      } else {
                        n[customAmountDialogKey_lc!] = String(parsed);
                      }
                      return n;
                    });
                    setCustomAmountDialogKey_lc(null);
                  }}
                    className="flex-1 h-12 bg-[var(--cn-ink)] hover:opacity-90 text-[var(--cn-surface)] rounded-full font-bold text-sm transition-all"
                  >{t("action_save")}</button>
                </div>
              </motion.div>
            </>
          );
        })()}
      </AnimatePresence>

      {/* History Dialog — xem ngày đã lấy tiền (LamCong) */}
      <AnimatePresence>
        {showHistoryDialog_lc && (
          <>
            <motion.div
              initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }}
              onClick={() => setShowHistoryDialog_lc(false)}
              className="fixed inset-0 z-40"
              style={{ backgroundColor: "rgba(21,23,28,0.4)", backdropFilter: "blur(4px)" }}
            />
            <motion.div
              initial={{ y: "100%" }} animate={{ y: 0 }} exit={{ y: "100%" }}
              transition={{ type: "spring", damping: 28, stiffness: 320 }}
              className="fixed bottom-0 left-1/2 -translate-x-1/2 w-full max-w-md rounded-t-[30px] z-50 p-5 pb-9 max-h-[85vh] flex flex-col"
              style={{ backgroundColor: CN.surface, fontFamily: CN.fontBody }}
            >
              <div className="flex justify-center pb-3 shrink-0">
                <div className="w-10 h-1.5 rounded-full" style={{ backgroundColor: CN.well }} />
              </div>
              <div className="flex justify-between items-center gap-3 mb-4 shrink-0">
                <div className="flex items-center gap-2.5 min-w-0">
                  <span
                    className="w-8 h-8 rounded-full flex items-center justify-center shrink-0"
                    style={{ backgroundColor: CN.well, color: CN.ink }}
                  >
                    <IconLich className="w-4 h-4" />
                  </span>
                  <h3
                    className="font-extrabold text-[18.5px] tracking-[-0.015em] leading-tight truncate"
                    style={{ color: CN.ink, fontFamily: CN.fontRounded }}
                  >
                    {t("deducted_days_header")}
                  </h3>
                </div>
                <button
                  type="button"
                  onClick={() => setShowHistoryDialog_lc(false)}
                  className="w-9 h-9 rounded-full flex items-center justify-center shrink-0 transition-transform active:scale-95 cursor-pointer"
                  style={{ backgroundColor: CN.well, color: CN.ink }}
                >
                  <X className="w-4 h-4" strokeWidth={2.4} />
                </button>
              </div>
              {deductedDayItems_lc.length === 0 ? (
                <div
                  className="py-10 px-4 rounded-[24px] flex flex-col items-center justify-center text-center"
                  style={{ backgroundColor: CN.canvas }}
                >
                  <div
                    className="w-12 h-12 rounded-[16px] border-2 border-dashed flex items-center justify-center mb-2.5"
                    style={{ borderColor: CN.hairline, color: CN.tertiary }}
                  >
                    <IconLich className="w-6 h-6" />
                  </div>
                  <p className="text-[13.5px] font-semibold" style={{ color: CN.secondary, fontFamily: CN.fontRounded }}>
                    {t("no_day_deduct_items")}
                  </p>
                </div>
              ) : (
                <div className="space-y-2 max-h-[55vh] overflow-y-auto pr-0.5">
                  {deductedDayItems_lc.map(item => {
                    const hasCustom = item.income < item.originalIncome;
                    return (
                      <div
                        key={item.key}
                        className="flex items-center justify-between gap-2.5 rounded-[20px] px-4 py-3.5"
                        style={{ backgroundColor: CN.canvas }}
                      >
                        <div className="flex items-center gap-2.5 min-w-0">
                          <span className="w-2 h-2 rounded-full shrink-0" style={{ backgroundColor: CN.accent }} />
                          <div className="min-w-0">
                            <p className="text-[14.5px] font-bold leading-tight tabular-nums" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                              {item.label}
                            </p>
                            <p className="text-[11.5px] font-medium mt-0.5" style={{ color: CN.secondary }}>
                              {t("badge_lam_ngay")}
                            </p>
                            {hasCustom && (
                              <p className="text-[11px] font-medium tabular-nums mt-0.5" style={{ color: CN.tertiary }}>
                                {t("deducted_original")}: {item.originalIncome.toLocaleString("vi-VN")} đ
                              </p>
                            )}
                          </div>
                        </div>
                        <div className="text-right shrink-0">
                          <p className="text-[14.5px] font-extrabold tabular-nums" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                            -{item.income.toLocaleString("vi-VN")} đ
                          </p>
                          {hasCustom && (
                            <p className="text-[11px] font-semibold tabular-nums mt-0.5" style={{ color: CN.secondary }}>
                              {t("deducted_remaining")}: {(item.originalIncome - item.income).toLocaleString("vi-VN")} đ
                            </p>
                          )}
                        </div>
                      </div>
                    );
                  })}
                  <div
                    className="flex justify-between items-center gap-2 px-4 py-3.5 rounded-[22px] mt-2"
                    style={{ backgroundColor: CN.cardInkBg }}
                  >
                    <span className="text-[13px] font-semibold" style={{ color: CN.cardInkMuted, fontFamily: CN.fontRounded }}>
                      {t("total_deduct")} ({deductedDayItems_lc.length} {t("days_unit")})
                    </span>
                    <span className="text-[16px] font-extrabold tabular-nums" style={{ color: CN.cardInkFg, fontFamily: CN.fontRounded }}>
                      -{dayDeductTotal_lc.toLocaleString("vi-VN")} đ
                    </span>
                  </div>
                </div>
              )}
            </motion.div>
          </>
        )}
      </AnimatePresence>

      {activeEntries.length > 0 && (
        <div className="space-y-2">
          <p className="text-sm font-semibold text-gray-500 ml-2">{t("day_detail")}</p>
          {activeEntries.map(entry => {
            const dateObj = parseISO(entry.date);
            const isWorked = entry.status === "worked";
            const isExpanded = expandedDate === entry.date;
            const wc = entry.workerCount ?? 1;
            const daySalary = (entry as any).adminSalarySnapshot ?? adminSalary;
            const dayOtRate = (entry as any).overtimeRateSnapshot ?? overtimeRate;
            const slotsTotal = isWorked ? calcSlotsTotalIncome(entry.date, wc, daySalary, dayOtRate) : 0;
            const dayIncome = isWorked
              ? (slotsTotal > 0 ? slotsTotal : calcDayIncome(daySalary, dayOtRate, entry.overtimeHours, entry.customHours) * wc)
              : 0;

            return (
              <motion.div key={entry.date} initial={{ opacity: 0, y: 10 }} animate={{ opacity: 1, y: 0 }}
                className="bg-[var(--cn-surface)] rounded-[26px] overflow-hidden"
              >
                <button onClick={() => setExpandedDate(isExpanded ? null : entry.date)}
                  className="w-full p-4 flex justify-between items-center hover:bg-gray-50 transition-colors"
                >
                  <div className="text-left">
                    <p className="font-bold text-gray-800">{format(dateObj, "dd/MM/yyyy")}</p>
                    <p className="text-xs text-gray-400 capitalize">{getDayName(dateObj, t)}</p>
                  </div>
                  <div className="flex items-center gap-2">
                    {isWorked ? (
                      <span className="text-xs bg-[var(--cn-ink)] text-[var(--cn-surface)] font-bold px-2.5 py-0.5 rounded-full">{t("status_worked_short")}</span>
                    ) : (
                      <span className="text-xs bg-red-100 text-red-500 font-semibold px-2 py-0.5 rounded-full">{t("status_absent_short")}</span>
                    )}
                    {isWorked && entry.customHours !== undefined && (
                      <span className={`text-xs font-semibold px-2 py-0.5 rounded-full ${entry.customHours === 4 ? "bg-sky-100 text-sky-700" : "bg-gray-900 text-white"}`}>
                        {entry.customHours === 4 ? "½" : `${entry.customHours}h`}
                      </span>
                    )}
                    {isWorked && entry.overtimeHours > 0 && !slotsTotal && entry.customHours === undefined && (
                      <span className="text-xs bg-purple-100 text-purple-600 font-semibold px-2 py-0.5 rounded-full">
                        {t("ot_abbr")} {entry.overtimeHours}h
                      </span>
                    )}
                    {isWorked && wc > 1 && (
                      <span className="flex items-center gap-0.5 text-xs bg-pink-50 text-pink-600 font-bold px-2 py-0.5 rounded-full border border-pink-200">
                        <IconNguoi className="w-3 h-3" />{wc}
                      </span>
                    )}
                    {isWorked && (
                      <p className="font-bold text-amber-600 text-sm">{dayIncome.toLocaleString("vi-VN")} đ</p>
                    )}
                    <ChevronDown className={cn("w-4 h-4 text-gray-400 transition-transform", isExpanded && "rotate-180")} />
                  </div>
                </button>

                <AnimatePresence>
                  {isExpanded && isWorked && (
                    <motion.div initial={{ height: 0, opacity: 0 }} animate={{ height: "auto", opacity: 1 }} exit={{ height: 0, opacity: 0 }}
                      className="border-t border-gray-100 bg-gray-50 px-4 py-3 space-y-2"
                    >
                      {wc > 1 && (
                        <div className="flex items-center gap-1 text-xs text-pink-600 font-semibold mb-1">
                          <IconNguoi className="w-3.5 h-3.5" />
                          {wc} {t("n_workers_unit")}
                        </div>
                      )}
                      {slotsTotal > 0 ? (
                        <>
                          <div className="flex justify-between items-center text-sm gap-2">
                            <div className="flex items-center gap-1 flex-wrap min-w-0">
                              <span className="text-gray-600 shrink-0">{t("admin_salary_row")} <span className="font-bold text-emerald-600">{daySalary}k</span> × {wc}</span>
                              <button
                                type="button"
                                onClick={() => setExpandedSlotDate(expandedSlotDate === entry.date ? null : entry.date)}
                                className="text-[10px] font-bold bg-amber-100 hover:bg-amber-200 text-amber-700 border border-amber-200 px-1.5 py-0.5 rounded-full shrink-0 transition-all"
                              >
                                {expandedSlotDate === entry.date ? "▲" : "···"}
                              </button>
                            </div>
                            <span className="font-semibold text-gray-800 shrink-0">{slotsTotal.toLocaleString("vi-VN")} đ</span>
                          </div>
                          <AnimatePresence>
                            {expandedSlotDate === entry.date && (
                              <motion.div
                                initial={{ height: 0, opacity: 0 }}
                                animate={{ height: "auto", opacity: 1 }}
                                exit={{ height: 0, opacity: 0 }}
                                transition={{ duration: 0.18 }}
                                className="overflow-hidden"
                              >
                                <div className="space-y-1 pl-2 border-l-2 border-amber-200 mt-1">
                                  {(() => {
                                    const groups = getSlotBreakdown(entry.date, wc, daySalary, dayOtRate);
                                    const isStandard = (g: typeof groups[0]) => g.hours === 8 && g.overtimeHours === 0;
                                    return groups.map((g, gi) => {
                                      const standard = isStandard(g);
                                      const namedSingle = g.count === 1 && g.names[0];
                                      const workerLabel = namedSingle
                                        ? g.names[0]
                                        : standard
                                          ? `${g.count} ${t("n_workers_other")}`
                                          : `${g.count} ${t("n_workers_unit")}`;
                                      return (
                                        <div key={gi} className="flex justify-between items-center text-xs gap-1">
                                          <span className="text-gray-600 flex items-center gap-1 flex-wrap">
                                            <span className={`font-semibold ${namedSingle ? "text-emerald-700" : standard ? "text-gray-500" : "text-pink-600"}`}>{workerLabel}</span>
                                            {g.hours !== 8
                                              ? <>× {g.hours}h × <span className="font-bold text-emerald-600">{parseFloat((daySalary / 8).toFixed(4))}k</span></>
                                              : <>× <span className="font-bold text-emerald-600">{daySalary}k</span></>
                                            }
                                            {g.overtimeHours > 0 && (
                                              <span className="text-purple-600 font-semibold">+ {g.overtimeHours}h {t("overtime_btn")} × {dayOtRate}k</span>
                                            )}
                                          </span>
                                          <span className="font-semibold text-gray-700 shrink-0">{g.total.toLocaleString("vi-VN")} đ</span>
                                        </div>
                                      );
                                    });
                                  })()}
                                </div>
                              </motion.div>
                            )}
                          </AnimatePresence>
                        </>
                      ) : entry.customHours !== undefined ? (
                        <div className="flex justify-between text-sm">
                          <span className="text-gray-600 flex items-center gap-1">
                            <IconLichSu className="w-3.5 h-3.5" />
                            {entry.customHours === 4
                              ? `½ ${t("days_unit")} (4h)`
                              : `${entry.customHours}h`
                            } × {parseFloat((daySalary / 8).toFixed(4))}k{wc > 1 ? ` × ${wc}` : ""}
                          </span>
                          <span className="font-semibold text-gray-800">{dayIncome.toLocaleString("vi-VN")} đ</span>
                        </div>
                      ) : (
                        <>
                          <div className="flex justify-between text-sm">
                            <span className="text-gray-600">{t("admin_salary_row")} <span className="font-bold text-emerald-600">{daySalary}k</span>{wc > 1 ? ` × ${wc}` : ""}</span>
                            <span className="font-semibold text-gray-800">{(daySalary * 1000 * wc).toLocaleString("vi-VN")} đ</span>
                          </div>
                          {entry.overtimeHours > 0 ? (
                            <div className="flex justify-between text-sm">
                              <span className="text-purple-600 flex items-center gap-1">
                                <IconLichSu className="w-3.5 h-3.5" />
                                {t("overtime_btn")} {entry.overtimeHours}h × <span className="font-bold">{dayOtRate}k</span>{wc > 1 ? ` × ${wc}` : ""}
                              </span>
                              <span className="font-semibold text-purple-600">{(dayOtRate * entry.overtimeHours * 1000 * wc).toLocaleString("vi-VN")} đ</span>
                            </div>
                          ) : (
                            <div className="text-sm text-gray-400 italic">{t("no_ot_row")}</div>
                          )}
                        </>
                      )}
                      <div className="flex justify-between text-sm pt-2 border-t border-gray-200">
                        <span className="font-bold text-gray-800">{t("day_total")}</span>
                        <span className="font-bold text-amber-600">{dayIncome.toLocaleString("vi-VN")} đ</span>
                      </div>
                    </motion.div>
                  )}
                </AnimatePresence>
              </motion.div>
            );
          })}
        </div>
      )}

      {/* Print Dialog */}
      <AnimatePresence>
        {showPrintDialog && (
          <>
            <motion.div
              initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }}
              onClick={() => { setShowPrintDialog(false); setShowWorkerPicker(false); setShowOwnerPicker(false); }}
              className="fixed inset-0 z-40"
              style={{ backgroundColor: "rgba(21,23,28,0.4)", backdropFilter: "blur(4px)" }}
            />
            <motion.div
              initial={{ y: "100%" }} animate={{ y: 0 }} exit={{ y: "100%" }}
              transition={{ type: "spring", damping: 28, stiffness: 320 }}
              className="fixed bottom-0 left-1/2 -translate-x-1/2 w-full max-w-md rounded-t-[30px] z-50 p-5 pb-9 max-h-[90vh] flex flex-col"
              style={{ backgroundColor: CN.surface, fontFamily: CN.fontBody }}
            >
              <div className="flex justify-center pb-3 shrink-0">
                <div className="w-10 h-1.5 rounded-full" style={{ backgroundColor: CN.well }} />
              </div>
              <div className="flex justify-between items-center gap-3 mb-3.5 shrink-0">
                <div className="flex items-center gap-2.5 min-w-0">
                  <span
                    className="w-8 h-8 rounded-full flex items-center justify-center shrink-0"
                    style={{ backgroundColor: CN.well, color: CN.ink }}
                  >
                    <IcoPrint className="w-4 h-4" />
                  </span>
                  <h3
                    className="font-extrabold text-[18.5px] tracking-[-0.015em] leading-tight truncate"
                    style={{ color: CN.ink, fontFamily: CN.fontRounded }}
                  >
                    {t("summary_title")}
                  </h3>
                </div>
                <button
                  type="button"
                  onClick={() => { setShowPrintDialog(false); setShowWorkerPicker(false); setShowOwnerPicker(false); }}
                  className="w-9 h-9 rounded-full flex items-center justify-center shrink-0 transition-transform active:scale-95 cursor-pointer"
                  style={{ backgroundColor: CN.well, color: CN.ink }}
                >
                  <X className="w-4 h-4" strokeWidth={2.4} />
                </button>
              </div>

              <div className="overflow-y-auto flex-1 space-y-3 pr-0.5">
                <div className="space-y-2">
                  <button
                    type="button"
                    onClick={() => { setShowWorkerPicker(p => !p); setShowOwnerPicker(false); }}
                    className="w-full flex items-center gap-3 px-3.5 py-2.5 rounded-[22px] transition-transform active:scale-[0.98] cursor-pointer"
                    style={{ backgroundColor: showWorkerPicker ? CN.well : CN.canvas }}
                  >
                    <WorkerAvatarIcon size={34} workerId={printWorkerId} />
                    <div className="flex-1 text-left min-w-0">
                      <p className="text-[11.5px] font-semibold" style={{ color: CN.secondary }}>{t("worker_picker")}</p>
                      <p className="font-extrabold text-[14.5px] truncate leading-tight" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                        {getWorkerName(printWorkerId)}
                      </p>
                    </div>
                    <ChevronRight
                      className={cn("w-4 h-4 transition-transform shrink-0", showWorkerPicker && "rotate-90")}
                      style={{ color: CN.tertiary }}
                    />
                  </button>

                  <AnimatePresence>
                    {showWorkerPicker && (
                      <motion.div initial={{ height: 0, opacity: 0 }} animate={{ height: "auto", opacity: 1 }} exit={{ height: 0, opacity: 0 }} className="overflow-hidden">
                        <div className="space-y-1.5 py-1 max-h-40 overflow-y-auto">
                          <button
                            type="button"
                            onClick={() => { setPrintWorkerId(null); setShowWorkerPicker(false); }}
                            className="w-full flex items-center justify-between gap-2 text-left px-3.5 py-2 rounded-[16px] text-[13.5px] font-bold transition-colors cursor-pointer"
                            style={{
                              backgroundColor: printWorkerId === null ? CN.ink : CN.canvas,
                              color: printWorkerId === null ? CN.inkInverse : CN.secondary,
                              fontFamily: CN.fontRounded,
                            }}
                          >
                            <span>{t("not_selected")}</span>
                            {printWorkerId === null && <Check className="w-4 h-4 shrink-0" strokeWidth={2.8} />}
                          </button>
                          {(workers as any[] | undefined)?.map((w: any) => {
                            const active = printWorkerId === w.id;
                            return (
                              <button
                                type="button"
                                key={w.id}
                                onClick={() => { setPrintWorkerId(w.id); setShowWorkerPicker(false); }}
                                className="w-full flex items-center gap-2.5 text-left px-3 py-2 rounded-[16px] text-[13.5px] font-bold transition-colors cursor-pointer"
                                style={{
                                  backgroundColor: active ? CN.ink : CN.canvas,
                                  color: active ? CN.inkInverse : CN.ink,
                                  fontFamily: CN.fontRounded,
                                }}
                              >
                                <WorkerAvatarIcon size={26} inverted={active} workerId={w.id} />
                                <span className="flex-1 truncate">{w.name}</span>
                                {active && <Check className="w-4 h-4 shrink-0" strokeWidth={2.8} />}
                              </button>
                            );
                          })}
                        </div>
                      </motion.div>
                    )}
                  </AnimatePresence>

                  <button
                    type="button"
                    onClick={() => { setShowOwnerPicker(p => !p); setShowWorkerPicker(false); }}
                    className="w-full flex items-center gap-3 px-3.5 py-2.5 rounded-[22px] transition-transform active:scale-[0.98] cursor-pointer"
                    style={{ backgroundColor: showOwnerPicker ? CN.well : CN.canvas }}
                  >
                    <OwnerAvatarIcon size={34} onWell={showOwnerPicker} ownerId={printOwnerId} />
                    <div className="flex-1 text-left min-w-0">
                      <p className="text-[11.5px] font-semibold" style={{ color: CN.secondary }}>{t("owner_picker")}</p>
                      <p className="font-extrabold text-[14.5px] truncate leading-tight" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                        {getOwnerName(printOwnerId)}
                      </p>
                    </div>
                    <ChevronRight
                      className={cn("w-4 h-4 transition-transform shrink-0", showOwnerPicker && "rotate-90")}
                      style={{ color: CN.tertiary }}
                    />
                  </button>

                  <AnimatePresence>
                    {showOwnerPicker && (
                      <motion.div initial={{ height: 0, opacity: 0 }} animate={{ height: "auto", opacity: 1 }} exit={{ height: 0, opacity: 0 }} className="overflow-hidden">
                        <div className="space-y-1.5 py-1 max-h-40 overflow-y-auto">
                          <button
                            type="button"
                            onClick={() => { setPrintOwnerId(null); setShowOwnerPicker(false); }}
                            className="w-full flex items-center justify-between gap-2 text-left px-3.5 py-2 rounded-[16px] text-[13.5px] font-bold transition-colors cursor-pointer"
                            style={{
                              backgroundColor: printOwnerId === null ? CN.ink : CN.canvas,
                              color: printOwnerId === null ? CN.inkInverse : CN.secondary,
                              fontFamily: CN.fontRounded,
                            }}
                          >
                            <span>{t("not_selected")}</span>
                            {printOwnerId === null && <Check className="w-4 h-4 shrink-0" strokeWidth={2.8} />}
                          </button>
                          {(gardenOwners as any[] | undefined)?.map((g: any) => {
                            const active = printOwnerId === g.id;
                            return (
                              <button
                                type="button"
                                key={g.id}
                                onClick={() => { setPrintOwnerId(g.id); setShowOwnerPicker(false); }}
                                className="w-full flex items-center gap-2.5 text-left px-3 py-2 rounded-[16px] text-[13.5px] font-bold transition-colors cursor-pointer"
                                style={{
                                  backgroundColor: active ? CN.ink : CN.canvas,
                                  color: active ? CN.inkInverse : CN.ink,
                                  fontFamily: CN.fontRounded,
                                }}
                              >
                                <OwnerAvatarIcon size={26} onWell={active} ownerId={g.id} />
                                <span className="flex-1 truncate">{g.name}</span>
                                {active && <Check className="w-4 h-4 shrink-0" strokeWidth={2.8} />}
                              </button>
                            );
                          })}
                        </div>
                      </motion.div>
                    )}
                  </AnimatePresence>
                </div>

                <div className="rounded-[24px] p-4 space-y-2.5 text-[13.5px]" style={{ backgroundColor: CN.canvas }}>
                  <div className="flex justify-between items-center gap-2">
                    <span className="font-medium" style={{ color: CN.secondary }}>{t("print_days_label")}</span>
                    <span className="font-extrabold tabular-nums" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                      {workedEntries.length} {t("days_unit")}
                    </span>
                  </div>
                  <div className="flex justify-between items-center gap-2">
                    <span className="font-medium" style={{ color: CN.secondary }}>{t("print_ot_label")}</span>
                    <span className="font-extrabold tabular-nums" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                      {totalOtHours}h
                    </span>
                  </div>
                  <div className="flex justify-between items-center gap-2">
                    <span className="font-medium" style={{ color: CN.secondary }}>{t("print_salary_label")} ({adminSalary}k/{t("days_unit")})</span>
                    <span className="font-bold tabular-nums" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                      {(workedEntries.length * adminSalary * 1000).toLocaleString("vi-VN")} đ
                    </span>
                  </div>
                  <div className="flex justify-between items-center gap-2">
                    <span className="font-medium" style={{ color: CN.secondary }}>{t("print_ot_pay_label")} ({overtimeRate}k/h)</span>
                    <span className="font-bold tabular-nums" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                      {(totalOtHours * overtimeRate * 1000).toLocaleString("vi-VN")} đ
                    </span>
                  </div>
                  {advancesTotal > 0 && (
                    <div className="flex justify-between items-center gap-2">
                      <span className="font-semibold" style={{ color: CN.accent }}>{t("deduct_row_label")}</span>
                      <span className="font-extrabold tabular-nums" style={{ color: CN.accent, fontFamily: CN.fontRounded }}>
                        -{advancesTotal.toLocaleString("vi-VN")} đ
                      </span>
                    </div>
                  )}
                </div>

                <div
                  className="rounded-[22px] px-4 py-3.5 flex justify-between items-center gap-2"
                  style={{ backgroundColor: CN.cardInkBg }}
                >
                  <span className="text-[13.5px] font-semibold" style={{ color: CN.cardInkMuted, fontFamily: CN.fontRounded }}>
                    {t("print_total_label")}
                  </span>
                  <span className="text-[18.5px] font-extrabold tabular-nums whitespace-nowrap" style={{ color: CN.cardInkFg, fontFamily: CN.fontRounded }}>
                    {netIncome.toLocaleString("vi-VN")} đ
                  </span>
                </div>
              </div>

              <button
                type="button"
                onClick={handlePrint}
                className="w-full mt-3.5 h-12 rounded-full font-extrabold text-[15px] flex items-center justify-center gap-2 transition-transform active:scale-[0.97] shrink-0 cursor-pointer"
                style={{ backgroundColor: CN.ink, color: CN.inkInverse, fontFamily: CN.fontRounded }}
              >
                <IcoPrint className="w-4 h-4" />
                {t("print_slip_btn")}
              </button>
            </motion.div>
          </>
        )}
      </AnimatePresence>
    </div>
  );
}

function getCustomJobListForTotals(): { key: string; label: string }[] {
  try { return JSON.parse(localStorage.getItem("pephan_custom_hai_khoans") || "[]"); }
  catch { return []; }
}
function getJobDisplayLabel(jobType: string | null): string {
  if (jobType === "hai_ca_phe") return "Hái cà phê";
  if (jobType === "hai_tieu")   return "Hái tiêu";
  if (jobType === "lam_cong")   return "Làm công";
  if (!jobType) return "Hái khoán";
  return getCustomJobListForTotals().find(j => j.key === jobType)?.label ?? "Công việc làm khoán";
}

// ─── Combine mode helpers ─────────────────────────────────────────────────────
const COMBINE_KEY_T = "pephan_combine_mode";
function loadCombineModeT(): { enabled: boolean; jobs: string[] } {
  try { return JSON.parse(localStorage.getItem(COMBINE_KEY_T) || '{"enabled":false,"jobs":[]}'); }
  catch { return { enabled: false, jobs: [] }; }
}
function getJobBadgeStyleT(jt: string): string {
  if (jt === "lam_cong") return "bg-[var(--cn-ink)] text-[var(--cn-surface)]";
  if (jt === "hai_ca_phe") return "bg-[var(--cn-well)] text-[var(--cn-ink)]";
  if (jt === "hai_tieu") return "bg-[var(--cn-well)] text-[var(--cn-ink)]";
  return "bg-[var(--cn-accent-soft)] text-[var(--cn-accent)]";
}

function CombineTotals() {
  const { workerId, gardenOwnerId, setWorkerId, setGardenOwnerId, selectedPrice } = useAppState();
  const { allRecords } = useLocalData();
  const { attendance, adminSalary, overtimeRate, periods } = useLamCong();
  const { data: gardenOwners } = useGetGardenOwners();
  const { data: workers } = useGetWorkers();
  const t = useT();
  const { preset } = useUITheme();

  const [combineMode, setCombineMode] = useState(loadCombineModeT);
  useEffect(() => {
    const h = () => setCombineMode(loadCombineModeT());
    window.addEventListener("pephan:combine-changed", h);
    return () => window.removeEventListener("pephan:combine-changed", h);
  }, []);



  const getWorkerName = (id: number | null) =>
    (workers as any[])?.find((w: any) => w.id === id)?.name || (id ? `#${id}` : t("not_selected"));
  const getOwnerName = (id: number | null) =>
    (gardenOwners as any[])?.find((g: any) => g.id === id)?.name || (id ? `#${id}` : t("not_selected"));

  type BreakdownItem = { jobType: string; label: string; income: number; days: number; detail: string };

  const breakdown = useMemo<BreakdownItem[]>(() => {
    const result: BreakdownItem[] = [];
    for (const jt of combineMode.jobs) {
      if (jt === "lam_cong") {
        const attEntries = Object.entries(attendance)
          .filter(([, v]) => v.status === "worked" && _attendanceBelongsToJob(v, "lam_cong"));
        const income = attEntries.reduce((sum, [date, v]) => {
          const wc = (v as any).workerCount ?? 1;
          const sal = (v as any).adminSalarySnapshot ?? adminSalary;
          const ot = (v as any).overtimeRateSnapshot ?? overtimeRate;
          const st = calcSlotsTotalIncome(date, wc, sal, ot);
          return sum + (st > 0 ? st : calcDayIncome(sal, ot, (v as any).overtimeHours ?? 0, (v as any).customHours) * wc);
        }, 0);
        const avgSal = adminSalary > 0 ? `${adminSalary.toLocaleString("vi-VN")} đ/ngày` : "";
        result.push({ jobType: jt, label: t("badge_lam_ngay"), income, days: attEntries.length, detail: avgSal });
      } else {
        const recs = allRecords.filter(r =>
          r.workerId === workerId &&
          r.gardenOwnerId === gardenOwnerId &&
          ((r.jobType ?? "hai_ca_phe") === jt)
        );
        const ct = _getCalcTypeForJob(jt);
        const income = recs.reduce((sum, r) => sum + _getRecordDayIncome(r, ct, selectedPrice ?? 0), 0);
        let detail = "";
        if (ct === "ho") {
          const totalHoles = recs.reduce((s, r) => {
            try {
              const ex = JSON.parse(localStorage.getItem(`pephan_khoan_extra_${jt}_${r.workerId}_${r.gardenOwnerId}_${r.date}`) || "{}");
              return s + (ex.holeCount ?? r.totalKg ?? 0);
            } catch { return s + (r.totalKg ?? 0); }
          }, 0);
          detail = `${totalHoles} hố`;
        } else if (ct === "sao_hecta") {
          const totalArea = recs.reduce((s, r) => {
            try {
              const ex = JSON.parse(localStorage.getItem(`pephan_khoan_extra_${jt}_${r.workerId}_${r.gardenOwnerId}_${r.date}`) || "{}");
              return s + (ex.areaValue ?? r.totalKg ?? 0);
            } catch { return s + (r.totalKg ?? 0); }
          }, 0);
          detail = `${totalArea} sào`;
        } else {
          const totalKg = recs.reduce((s, r) => s + (r.totalKg ?? 0), 0);
          const totalBags = recs.reduce((s, r) => s + getRecordTotalBags(r), 0);
          const fallbackP = selectedPrice ?? 0;
          const uniquePrices = Array.from(new Set(recs.map(r => getRecordPrice(r, fallbackP)).filter(p => p > 0))).sort((a, b) => a - b);
          const priceLabel = uniquePrices.length === 1
            ? `${uniquePrices[0].toLocaleString("vi-VN")} đ/kg`
            : uniquePrices.length > 1
              ? `${uniquePrices[0]}–${uniquePrices[uniquePrices.length - 1]} đ/kg`
              : fallbackP > 0 ? `${fallbackP.toLocaleString("vi-VN")} đ/kg` : "";
          detail = totalKg > 0 || totalBags > 0
            ? `${totalKg} kg${totalBags > 0 ? ` · ${formatBagCount(totalBags)} ${t("bao_unit")}` : ""}${priceLabel ? ` · ${priceLabel}` : ""}`
            : "";
        }
        result.push({ jobType: jt, label: getJobDisplayLabel(jt), income, days: recs.length, detail });
      }
    }
    return result;
  }, [combineMode.jobs, attendance, allRecords, workerId, gardenOwnerId, selectedPrice, adminSalary, overtimeRate]);

  const totalIncome = breakdown.reduce((s, b) => s + b.income, 0);
  const totalDays = breakdown.reduce((s, b) => s + b.days, 0);

  return (
    <div className="p-4 space-y-4 pb-28 md:p-6 md:max-w-2xl md:mx-auto">
      <div className="flex items-center justify-between px-1">
        <h2 className="text-[28px] font-black tracking-tight leading-tight" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>{t("combine_section")}</h2>
      </div>

      {/* Worker / Garden display */}
      <div className="grid grid-cols-2 gap-3">
        <div
          className="flex items-center gap-2.5 rounded-[24px] px-3.5 py-3 text-left"
          style={{ backgroundColor: CN.surface }}
        >
          <WorkerFabIcon active={Boolean(workerId)} workerId={workerId} />
          <div className="min-w-0">
            <p className="text-[11px] font-semibold leading-none mb-1" style={{ color: CN.secondary }}>{t("worker_picker")}</p>
            <p className="text-sm font-extrabold truncate" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>{getWorkerName(workerId)}</p>
          </div>
        </div>
        <div
          className="flex items-center gap-2.5 rounded-[24px] px-3.5 py-3 text-left"
          style={{ backgroundColor: CN.surface }}
        >
          <OwnerFabIcon active={Boolean(gardenOwnerId)} ownerId={gardenOwnerId} />
          <div className="min-w-0">
            <p className="text-[11px] font-semibold leading-none mb-1" style={{ color: CN.secondary }}>{t("owner_picker")}</p>
            <p className="text-sm font-extrabold truncate" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>{getOwnerName(gardenOwnerId)}</p>
          </div>
        </div>
      </div>

      {/* Total income hero — Corner Nook Ink card */}
      <motion.div
        initial={{ scale: 0.97, opacity: 0 }}
        animate={{ scale: 1, opacity: 1 }}
        className="rounded-[30px] p-6 relative overflow-hidden"
        style={{ backgroundColor: CN.ink, color: CN.surface }}
      >
        <div className="flex items-start justify-between gap-3">
          <div>
            <p className="text-sm font-semibold opacity-70 mb-1" style={{ fontFamily: CN.fontRounded }}>{t("combine_section")}</p>
            <div className="text-[48px] font-black tracking-tight leading-none tabular-nums" style={{ fontFamily: CN.fontRounded }}>
              {totalDays} <span className="text-xl font-bold opacity-60">{t("days_unit")}</span>
            </div>
          </div>
          <div className="w-12 h-12 rounded-full flex items-center justify-center shrink-0" style={{ backgroundColor: CN.accent, color: CN.surface }}>
            <IcoDollar className="w-6 h-6" />
          </div>
        </div>
        <div className="mt-4 pt-4" style={{ borderTop: "1px solid color-mix(in srgb, var(--cn-surface) 14%, transparent)" }}>
          <p className="text-xs font-semibold opacity-65 mb-0.5">{t("total_income")}</p>
          <p className="text-[30px] font-black leading-tight tabular-nums" style={{ fontFamily: CN.fontRounded }}>
            {Math.round(totalIncome).toLocaleString("vi-VN")} đ
          </p>
        </div>
      </motion.div>

      {/* Breakdown by job type */}
      <div className="space-y-2.5">
        <p className="text-xs font-bold px-1" style={{ color: CN.secondary, fontFamily: CN.fontRounded }}>{t("day_detail")}</p>
        {breakdown.length === 0 ? (
          <div className="rounded-[28px] p-8 text-center" style={{ backgroundColor: CN.surface }}>
            <p className="text-sm font-semibold" style={{ color: CN.secondary }}>{t("no_data")}</p>
          </div>
        ) : (
          breakdown.map((b, idx) => (
            <motion.div
              key={b.jobType}
              initial={{ opacity: 0, y: 10 }}
              animate={{ opacity: 1, y: 0 }}
              transition={{ delay: idx * 0.05 }}
              className="rounded-[26px] px-5 py-4"
              style={{ backgroundColor: CN.surface }}
            >
              <div className="flex justify-between items-start gap-2">
                <div>
                  <div className="flex items-center gap-2 mb-1.5">
                    <span className={cn("flex items-center gap-1 text-[11px] font-bold px-2.5 py-0.5 rounded-full", getJobBadgeStyleT(b.jobType))}>
                      {b.jobType === "hai_ca_phe" && <IcoCaPheLogo className="w-3.5 h-3.5 shrink-0" />}
                      {b.jobType === "hai_tieu" && <IcoTieuLogo className="w-3.5 h-3.5 shrink-0" />}
                      {b.label}
                    </span>
                  </div>
                  <p className="text-xs font-bold tabular-nums" style={{ color: CN.secondary }}>{b.days} {t("days_unit")}</p>
                  {b.detail && (
                    <p className="text-xs mt-1 font-medium" style={{ color: CN.tertiary }}>{b.detail}</p>
                  )}
                </div>
                <p
                  className="text-lg font-black tabular-nums shrink-0"
                  style={{ color: b.income > 0 ? CN.ink : CN.tertiary, fontFamily: CN.fontRounded }}
                >
                  {b.income > 0 ? `${Math.round(b.income).toLocaleString("vi-VN")} đ` : "—"}
                </p>
              </div>
            </motion.div>
          ))
        )}

        {breakdown.length > 0 && (
          <div className="rounded-[26px] px-5 py-4 flex justify-between items-center" style={{ backgroundColor: CN.well }}>
            <span className="font-extrabold text-sm" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>{t("tong_label")}</span>
            <span className="text-xl font-black tabular-nums" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
              {Math.round(totalIncome).toLocaleString("vi-VN")} đ
            </span>
          </div>
        )}
      </div>
    </div>
  );
}

function HaiKhoanTotals() {
  const { workerId, gardenOwnerId, setWorkerId, setGardenOwnerId, selectedPrice, jobType } = useAppState();
  const { data: gardenOwners, isFetched: gardensFetched } = useGetGardenOwners();
  const { data: workers, isFetched: workersFetched } = useGetWorkers();
  const { attendance, adminSalary, overtimeRate, periods } = useLamCong();
  const t = useT();
  const { preset } = useUITheme();
  const isCustomJob = jobType !== null && jobType !== "hai_ca_phe" && jobType !== "hai_tieu" && jobType !== "lam_cong";
  const isHarvestJob = jobType === "hai_ca_phe" || jobType === "hai_tieu";
  const calcType = isCustomJob && jobType ? _getCalcTypeForJob(jobType) : undefined;
  const [expandedId, setExpandedId] = useState<string | null>(null);
  const [showTotalIncome, setShowTotalIncome] = useState(false);
  const [divideBy, setDivideBy] = useState<number | null>(null);
  const [showCustomDivide, setShowCustomDivide] = useState(false);
  const [customDivideInput, setCustomDivideInput] = useState("");
  const [showDeductDialog, setShowDeductDialog] = useState(false);
  const [selectedDeductIds, setSelectedDeductIds] = useState<Set<string>>(new Set());
  const [showDayDeductDialog, setShowDayDeductDialog] = useState(false);
  const [deductedDayKeys, setDeductedDayKeys] = useState<Set<string>>(new Set());
  const [deductedSecondaryKeys, setDeductedSecondaryKeys] = useState<Set<string>>(new Set());
  const [deductedOvertimeKeys, setDeductedOvertimeKeys] = useState<Set<string>>(new Set());
  const [customDayAmounts, setCustomDayAmounts] = useState<Record<string, string>>({});
  const [customAmountDialogKey, setCustomAmountDialogKey] = useState<string | null>(null);
  const [tempCustomAmount, setTempCustomAmount] = useState<string>("");
  const [showPrintDialog, setShowPrintDialog] = useState(false);
  const [printWorkerId, setPrintWorkerId] = useState<number | null>(workerId);
  const [printOwnerId, setPrintOwnerId] = useState<number | null>(gardenOwnerId);
  const [showWorkerPicker, setShowWorkerPicker] = useState(false);
  const [showOwnerPicker, setShowOwnerPicker] = useState(false);

  const [validationMsg, setValidationMsg] = useState<string | null>(null);
  const [showStatsDialog, setShowStatsDialog] = useState(false);
  const [showHistoryDialog, setShowHistoryDialog] = useState(false);
  const [showRankingDialog, setShowRankingDialog] = useState(false);
  const [rankingJobFilter, setRankingJobFilter] = useState<"hai_ca_phe" | "hai_tieu" | "lam_cong">("hai_ca_phe");
  const [rankingOwnerId, setRankingOwnerId] = useState<number | null>(null);
  const [rankingDateFilter, setRankingDateFilter] = useState<"today" | "all" | "custom">("today");
  const [rankingCustomDate, setRankingCustomDate] = useState<string>(() => format(new Date(), "yyyy-MM-dd"));
  const [showRankingDatePicker, setShowRankingDatePicker] = useState(false);
  const [showReconcileDialog, setShowReconcileDialog] = useState(false);
  const [reconcileOwnerId, setReconcileOwnerId] = useState<number | null>(null);
  const [reconcileWorkerId, setReconcileWorkerId] = useState<number | null>(null);
  const [reconcileMode, setReconcileMode] = useState<"kg" | "columns">("kg");
  const [showReconcileOwnerPicker, setShowReconcileOwnerPicker] = useState(false);
  const [showReconcileWorkerPicker, setShowReconcileWorkerPicker] = useState(false);
  const [showAudioSettings, setShowAudioSettings] = useState(false);
  const [showReconcileQrScan, setShowReconcileQrScan] = useState(false);
  const [showReconcileQrCode, setShowReconcileQrCode] = useState(false);
  const [speechRate, setSpeechRate] = useState<number>(() => loadSpeechRate("reconcile"));
  const [readingRecordId, setReadingRecordId] = useState<number | null>(null);
  const [activeSpeechToken, setActiveSpeechToken] = useState<string | null>(null);
  const stopSeqRef = useRef<(() => void) | null>(null);

  useEffect(() => {
    const onRateChange = (e: Event) => {
      const detail = (e as CustomEvent<{ scope?: string; rate?: number }>).detail;
      if (detail?.scope && detail.scope !== "reconcile") return;
      if (typeof detail?.rate === "number") setSpeechRate(detail.rate);
    };
    window.addEventListener(SPEECH_SETTINGS_EVENT, onRateChange);
    return () => window.removeEventListener(SPEECH_SETTINGS_EVENT, onRateChange);
  }, []);

  const stopReconcileReading = () => {
    if (stopSeqRef.current) {
      stopSeqRef.current();
      stopSeqRef.current = null;
    } else {
      stopSpeaking();
    }
    setReadingRecordId(null);
    setActiveSpeechToken(null);
  };

  useEffect(() => {
    if (!showReconcileDialog) {
      stopReconcileReading();
      setShowAudioSettings(false);
      setShowReconcileQrScan(false);
      setShowReconcileQrCode(false);
    }
  }, [showReconcileDialog]);

  useEffect(() => {
    stopReconcileReading();
  }, [reconcileMode]);

  useEffect(() => {
    return () => {
      stopReconcileReading();
    };
  }, []);

  const handleChangeSpeechRate = (next: number) => {
    const saved = saveSpeechRate(next, "reconcile");
    setSpeechRate(saved);
  };

  const handleTestSpeechRate = () => {
    if (!isSpeechSupported()) {
      setValidationMsg(t("read_unsupported"));
      return;
    }
    stopReconcileReading();
    speakSingle(translations.vi.audio_test_phrase, speechRate);
  };

  const handleToggleReadDay = (r: any, mode: "kg" | "columns") => {
    if (readingRecordId === r.id) {
      stopReconcileReading();
      return;
    }
    if (!isSpeechSupported()) {
      setValidationMsg(t("read_unsupported"));
      return;
    }
    stopReconcileReading();

    const items: SpeechSequenceItem[] = [];
    const recBags = getRecordTotalBags(r);
    const dayKg = r.totalKg ?? r.columns.reduce(
      (sum: number, col: number[]) => sum + col.reduce((s: number, v: number) => s + (v || 0), 0),
      0
    );

    // Always use Vietnamese words for TTS speech even when the UI is in Êđê.
    const viSpeech = translations.vi;

    if (mode === "kg") {
      const colSums = r.columns.map((col: number[]) => col.reduce((s: number, v: number) => s + (v || 0), 0));
      if (colSums.length > 1) {
        colSums.forEach((s: number, i: number) => {
          items.push({
            text: `${viSpeech.read_col_word} ${i + 1}: ${formatNumberForSpeech(s)} kg`,
            key: `${r.id}-kg-c${i}`,
            pauseMs: 220,
          });
        });
      }
      items.push({
        text: `${viSpeech.read_total_word} ${formatNumberForSpeech(dayKg)} kg`,
        key: `${r.id}-kg-total`,
        pauseMs: 220,
      });
      if (recBags > 0) {
        items.push({
          text: `${formatNumberForSpeech(recBags)} ${viSpeech.bao_unit}`,
          key: `${r.id}-bags`,
          pauseMs: 120,
        });
      }
    } else {
      r.columns.forEach((col: number[], colIdx: number) => {
        const cells = col.filter((v: number) => v != null && v !== 0);
        if (cells.length === 0) return;
        const colSum = cells.reduce((s: number, v: number) => s + v, 0);
        items.push({
          text: `${viSpeech.read_col_word} ${colIdx + 1}`,
          key: `${r.id}-c${colIdx}-lbl`,
          pauseMs: 180,
        });
        cells.forEach((v: number, vi: number) => {
          items.push({
            text: formatNumberForSpeech(v),
            key: `${r.id}-c${colIdx}-v${vi}`,
            pauseMs: 160,
          });
        });
        items.push({
          text: `${viSpeech.read_equals_word} ${formatNumberForSpeech(colSum)}`,
          key: `${r.id}-c${colIdx}-sum`,
          pauseMs: 260,
        });
      });
      items.push({
        text: `${viSpeech.read_total_word} ${formatNumberForSpeech(dayKg)} kg`,
        key: `${r.id}-day-total`,
        pauseMs: 220,
      });
      if (recBags > 0) {
        items.push({
          text: `${formatNumberForSpeech(recBags)} ${viSpeech.bao_unit}`,
          key: `${r.id}-bags`,
          pauseMs: 120,
        });
      }
    }

    setReadingRecordId(r.id);
    stopSeqRef.current = speakSequence(items, {
      rate: speechRate,
      onItem: (key) => setActiveSpeechToken(key),
      onDone: () => {
        stopSeqRef.current = null;
        setReadingRecordId(null);
        setActiveSpeechToken(null);
      },
    });
  };

  const { allRecords: allDbRecords } = useLocalData();

  // Sync print pair with global state changes and reset deductions
  useEffect(() => { setPrintWorkerId(workerId); }, [workerId]);
  const loadedDayDeductKeyRef = useRef<string | null>(null);
  useEffect(() => {
    setPrintOwnerId(gardenOwnerId);
    setSelectedDeductIds(new Set());
    const key = gardenOwnerId && workerId
      ? dayDeductKeys.forJob(jobType ?? "hai_ca_phe", gardenOwnerId, workerId)
      : null;
    if (!key) {
      setDeductedDayKeys(new Set()); setDeductedSecondaryKeys(new Set()); setDeductedOvertimeKeys(new Set()); setCustomDayAmounts({});
      loadedDayDeductKeyRef.current = null;
      return;
    }
    try {
      const saved = localStorage.getItem(key);
      if (saved) {
        const { dayKeys = [], secKeys = [], otKeys = [], customAmounts = {} } = JSON.parse(saved);
        setDeductedDayKeys(new Set(dayKeys));
        setDeductedSecondaryKeys(new Set(secKeys));
        setDeductedOvertimeKeys(new Set(otKeys));
        setCustomDayAmounts(customAmounts);
      } else { setDeductedDayKeys(new Set()); setDeductedSecondaryKeys(new Set()); setDeductedOvertimeKeys(new Set()); setCustomDayAmounts({}); }
    } catch { setDeductedDayKeys(new Set()); setDeductedSecondaryKeys(new Set()); setDeductedOvertimeKeys(new Set()); setCustomDayAmounts({}); }
    loadedDayDeductKeyRef.current = key;
  }, [gardenOwnerId, workerId, jobType]);

  useEffect(() => {
    if (!gardenOwnerId || !workerId) return;
    const key = dayDeductKeys.forJob(jobType ?? "hai_ca_phe", gardenOwnerId, workerId);
    if (loadedDayDeductKeyRef.current !== key) return;
    try {
      localStorage.setItem(key, JSON.stringify({
        dayKeys: Array.from(deductedDayKeys),
        secKeys: Array.from(deductedSecondaryKeys),
        otKeys: Array.from(deductedOvertimeKeys),
        customAmounts: customDayAmounts,
      }));
      window.dispatchEvent(new CustomEvent("pephan:day-deduct-changed"));
    } catch {}
  }, [gardenOwnerId, workerId, jobType, deductedDayKeys, deductedSecondaryKeys, deductedOvertimeKeys, customDayAmounts]);

  const showValidation = (msg: string) => {
    setValidationMsg(msg);
    setTimeout(() => setValidationMsg(null), 2500);
  };

  const { data: rawRecords, isLoading } = useGetRecords(
    { workerId: workerId ?? undefined, gardenOwnerId: gardenOwnerId ?? undefined, jobType, calcType: isCustomJob ? (calcType ?? null) : undefined },
    { query: { enabled: !!workerId && !!gardenOwnerId } }
  );

  // Synthesize records for làm chung co-workers who appear in ho sessions but have no saved record.
  // This handles historical data saved before the per-worker upsert fix.
  const allPeriodRecords = useMemo(() => {
    if (!workerId || !gardenOwnerId || !jobType || !_isHoLike(calcType)) return rawRecords;
    const prefix = `${_hoLikePrefix(calcType)}_session_${jobType}_`;
    const synth: any[] = [];
    for (let i = 0; i < localStorage.length; i++) {
      const key = localStorage.key(i);
      if (!key?.startsWith(prefix)) continue;
      const date = key.slice(prefix.length);
      try {
        const session: { workerIds?: number[]; gardenId?: number } = JSON.parse(localStorage.getItem(key) || "{}");
        if (!Array.isArray(session.workerIds) || !session.workerIds.includes(workerId)) continue;
        if (session.gardenId !== gardenOwnerId) continue;
        // Only synthesize if there is no real DB record for this date
        const hasReal = (rawRecords as any[] | undefined)?.some((r: any) => r.date === date);
        if (hasReal) continue;
        const groupKey = [...session.workerIds].sort((a, b) => a - b).join('-');
        const countKey = `${_hoLikePrefix(calcType)}_count_${jobType}_${groupKey}_${date}`;
        const hoData: _KhoanExtra = JSON.parse(localStorage.getItem(countKey) || "{}");
        const hc = hoData.holeCount ?? 0;
        if (hc === 0) continue;
        synth.push({
          id: `synth_${workerId}_${date}`,
          workerId,
          gardenOwnerId,
          date,
          jobType,
          columns: [[hc]],
          totalKg: hc,
          worker: (workers as any[])?.find((w: any) => w.id === workerId) ?? null,
          gardenOwner: (gardenOwners as any[])?.find((g: any) => g.id === gardenOwnerId) ?? null,
          createdAt: date,
          updatedAt: date,
          _isSynth: true,
        });
      } catch { /* ignore */ }
    }
    if (synth.length === 0) return rawRecords;
    return [...(rawRecords as any[] ?? []), ...synth];
  }, [rawRecords, workerId, gardenOwnerId, jobType, calcType, workers, gardenOwners]);

  const [selectedPeriodId, setSelectedPeriodId] = useState<string | "current">("current");
  useEffect(() => {
    setSelectedPeriodId("current");
  }, [workerId, gardenOwnerId, jobType]);
  const records = useMemo(() => {
    if (periods.length === 0) return allPeriodRecords;
    const period = selectedPeriodId === "current"
      ? null
      : periods.find(p => p.id === selectedPeriodId);
    const lastEnd = periods[periods.length - 1]?.endDate;
    return allPeriodRecords.filter(r => {
      if (period) return r.date >= period.startDate && r.date <= period.endDate;
      return !lastEnd || r.date > lastEnd;
    });
  }, [allPeriodRecords, periods, selectedPeriodId]);

  const getWorkerName = (id: number | null) =>
    (workers as any[])?.find((w: any) => w.id === id)?.name || (id ? `${t("worker_label")} #${id}` : t("not_selected"));
  const getOwnerName = (id: number | null) =>
    (gardenOwners as any[])?.find((g: any) => g.id === id)?.name || (id ? `${t("garden_label")} #${id}` : t("not_selected"));

  const advanceItems = loadAdvancesItemsForPair(printOwnerId, printWorkerId);
  const getItemShare = (item: AdvanceItem) => computeAdvanceShare(item, printWorkerId).shareAmt;
  const advancesTotal = advanceItems
    .filter(i => selectedDeductIds.has(i.id))
    .reduce((s, i) => s + getItemShare(i), 0);

  const toggleDeductItem = (id: string) =>
    setSelectedDeductIds(prev => { const s = new Set(prev); s.has(id) ? s.delete(id) : s.add(id); return s; });
  const toggleAllDeduct = () =>
    setSelectedDeductIds(selectedDeductIds.size === advanceItems.length ? new Set() : new Set(advanceItems.map(i => i.id)));

  const price = selectedPrice ?? 0;
  const grandTotal = records?.reduce((sum: number, r: any) => sum + r.totalKg, 0) ?? 0;
  const grandTotalBags = (!_isHoLike(calcType) && calcType !== "sao_hecta")
    ? (records?.reduce((sum: number, r: any) => sum + getRecordTotalBags(r), 0) ?? 0)
    : 0;
  const grossKhoanIncome = useMemo(() => {
    if (!records) return 0;
    return (records as any[]).reduce((sum, r) => sum + _getRecordDayIncome(r, calcType, price), 0);
  }, [records, calcType, price]);

  const khoanBreakdownStats = useMemo(() => {
    if (!records || !calcType) return null;
    if (_isHoLike(calcType)) {
      let totalHoles = 0, totalGross = 0, maxWorkers = 0;
      const priceMap = new Map<number, { days: number; count: number }>();
      for (const r of records as any[]) {
        const ex = _loadKhoanExtra(r.jobType, r.workerId, r.gardenOwnerId, r.date, calcType);
        const hc = ex.holeCount ?? r.totalKg ?? 0;
        const pph = ex.pricePerHole ?? 0;
        const wc = (ex as any).workerIds?.length || ex.workerCount || 1;
        totalHoles += hc;
        totalGross += hc * pph * 1000;
        if (wc > maxWorkers) maxWorkers = wc;
        if (pph > 0) {
          const prev = priceMap.get(pph) ?? { days: 0, count: 0 };
          priceMap.set(pph, { days: prev.days + 1, count: prev.count + hc });
        }
      }
      const workerCount = maxWorkers || 1;
      const priceBreakdown = [...priceMap.entries()]
        .sort((a, b) => a[0] - b[0])
        .map(([price, v]) => ({ price, days: v.days, count: v.count }));
      return { type: "ho" as const, totalHoles, priceBreakdown, totalGross, workerCount };
    }
    if (calcType === "sao_hecta") {
      let totalGross = 0, maxWorkers = 0;
      for (const r of records as any[]) {
        const ex = _loadKhoanExtra(r.jobType, r.workerId, r.gardenOwnerId, r.date, calcType);
        const p = (ex.pricePerArea && ex.pricePerArea > 0) ? ex.pricePerArea : price;
        const wc = ex.workerCount ?? 1;
        totalGross += p > 0 ? p * 1000 : 0;
        if (wc > maxWorkers) maxWorkers = wc;
      }
      return { type: "sao_hecta" as const, totalGross, workerCount: maxWorkers || 1 };
    }
    return null;
  }, [records, calcType, price]);

  const kgPriceBreakdown = useMemo(() => {
    if (!records || _isHoLike(calcType) || calcType === "sao_hecta") return [] as { price: number; days: number; kg: number; income: number; hasCoop: boolean }[];
    const map = new Map<number, { days: number; kg: number; income: number; hasCoop: boolean }>();
    for (const r of records as any[]) {
      const p = getRecordPrice(r, price);
      if (p <= 0) continue;
      const kg = Number(r.totalKg) || 0;
      const coopCount = getRecordCoopCount(r);
      const recIncome = Math.round((kg * p * 1000) / coopCount);
      const prev = map.get(p) ?? { days: 0, kg: 0, income: 0, hasCoop: false };
      map.set(p, { days: prev.days + 1, kg: prev.kg + kg, income: prev.income + recIncome, hasCoop: prev.hasCoop || coopCount > 1 });
    }
    return [...map.entries()]
      .sort((a, b) => a[0] - b[0])
      .map(([p, v]) => ({ price: p, days: v.days, kg: v.kg, income: v.income, hasCoop: v.hasCoop }));
  }, [records, calcType, price]);
  const kgPriceDisplay = useMemo(() => {
    if (kgPriceBreakdown.length === 1) return `${kgPriceBreakdown[0].price}`;
    if (kgPriceBreakdown.length > 1) return `${kgPriceBreakdown[0].price}–${kgPriceBreakdown[kgPriceBreakdown.length - 1].price}`;
    return `${price}`;
  }, [kgPriceBreakdown, price]);
  const secJobByDate = useMemo(() => {
    const map = new Map<string, ReturnType<typeof getSecondaryJob>>();
    if (!workerId || !gardenOwnerId || !records) return map;
    for (const r of records as any[]) {
      const sec = r.jobType ? getSecondaryJob(workerId, gardenOwnerId, r.date, r.jobType) : null;
      if (sec) map.set(r.date, sec);
    }
    return map;
  }, [records, workerId, gardenOwnerId]);
  const secTotalIncome = useMemo(() => {
    let sum = 0;
    secJobByDate.forEach(sec => {
      if (!sec || sec.price === null) return;
      sum += calcSecondaryTotal(sec.columns) * (sec.price ?? 0) * 1000;
    });
    return sum;
  }, [secJobByDate]);

  const secTotalKg = useMemo(() => {
    let kg = 0;
    secJobByDate.forEach(sec => {
      if (!sec || sec.price === null) return;
      kg += calcSecondaryTotal(sec.columns);
    });
    return kg;
  }, [secJobByDate]);

  const secAvgPrice = useMemo(() => {
    if (secTotalKg === 0) return null;
    const prices = new Set<number>();
    secJobByDate.forEach(sec => {
      if (sec && sec.price !== null) prices.add(sec.price ?? 0);
    });
    if (prices.size === 1) return [...prices][0];
    return null;
  }, [secJobByDate, secTotalKg]);

  // ── Ranking data computation ────────────────────────────
  const rankingData = useMemo(() => {
    if (!showRankingDialog) return [];
    const uid = (() => { try { return localStorage.getItem("pephan_current_uid") || "guest"; } catch { return "guest"; } })();
    const todayStr = format(new Date(), "yyyy-MM-dd");
    const activeDate = rankingDateFilter === "today" ? todayStr : rankingDateFilter === "custom" ? rankingCustomDate : null;
    const workerList = (workers as any[]) ?? [];
    if (rankingJobFilter === "lam_cong") {
      return workerList.map(w => {
        const wid = w.id.toString();
        let att: Record<string, any> = {};
        try { att = JSON.parse(localStorage.getItem(`pephan_lc_attendance_${uid}_${wid}`) || "{}"); } catch {}
        const salary = parseInt(localStorage.getItem(`pephan_lc_salary_${uid}_${wid}`) || "200", 10);
        const otRate = parseInt(localStorage.getItem(`pephan_lc_ot_${uid}_${wid}`) || "0", 10);
        const entries = Object.entries(att).filter(([dateKey]) => activeDate === null || dateKey === activeDate).map(([, d]) => d);
        const days = entries.filter((d: any) => d.present || d.status === "worked").length;
        const otDays = entries.filter((d: any) => d.overtime).length;
        const income = days * salary * 1000 + otDays * otRate * 1000;
        return { workerId: w.id, workerName: w.name, totalKg: days, income, hasData: days > 0, price: null as number | null };
      }).filter(r => r.hasData).sort((a, b) => b.income - a.income);
    }
    const isCustom = jobType !== null && jobType !== "hai_ca_phe" && jobType !== "hai_tieu" && jobType !== "lam_cong";
    const jt = isCustom ? (jobType ?? rankingJobFilter) : rankingJobFilter;
    const filtered = allDbRecords.filter(r => {
      const rjt = r.jobType || "hai_ca_phe";
      const matchDate = activeDate === null || r.date === activeDate;
      return rjt === jt && matchDate && (!rankingOwnerId || r.gardenOwnerId === rankingOwnerId) && (!isCustom || (r.calcType ?? null) === (calcType ?? null));
    });
    const byWorker = new Map<number, { totalKg: number; income: number | null; fallbackPrice: number | null }>();
    for (const r of filtered) {
      const prev = byWorker.get(r.workerId);
      if (isCustom && (_isHoLike(calcType) || calcType === "sao_hecta")) {
        const recIncome = _getRecordDayIncome(r, calcType, 0);
        byWorker.set(r.workerId, { totalKg: (prev?.totalKg ?? 0) + r.totalKg, income: (prev?.income ?? 0) + recIncome, fallbackPrice: null });
      } else {
        const fallbackP = prev?.fallbackPrice !== undefined
          ? prev.fallbackPrice
          : (() => {
              try {
                const s = localStorage.getItem(`pephan_price_${uid}_${r.workerId}`);
                return s ? parseFloat(s) : null;
              } catch { return null; }
            })();
        const p = getRecordPrice(r, fallbackP);
        const recInc = p > 0 ? Math.round((r.totalKg * p * 1000) / getRecordCoopCount(r)) : null;
        byWorker.set(r.workerId, {
          totalKg: (prev?.totalKg ?? 0) + r.totalKg,
          income: recInc !== null ? (prev?.income ?? 0) + recInc : (prev?.income ?? null),
          fallbackPrice: fallbackP,
        });
      }
    }
    return Array.from(byWorker.entries()).map(([wId, agg]) => {
      const workerName = workerList.find((w: any) => w.id === wId)?.name || `#${wId}`;
      if (_isHoLike(calcType) || calcType === "sao_hecta") {
        return { workerId: wId, workerName, totalKg: agg.totalKg, income: agg.income, price: null as number | null, hasData: true };
      }
      return { workerId: wId, workerName, totalKg: agg.totalKg, income: agg.income, price: agg.fallbackPrice, hasData: true };
    }).sort((a, b) => (b.income ?? -1) - (a.income ?? -1));
  }, [showRankingDialog, rankingJobFilter, rankingOwnerId, rankingDateFilter, rankingCustomDate, allDbRecords, workers, jobType, calcType]);

  // ── Reconcile data computation ───────────────────────────
  const reconcileData = useMemo(() => {
    if (!showReconcileDialog || !reconcileOwnerId || !reconcileWorkerId) return [] as typeof allDbRecords;
    const jt = jobType || "hai_ca_phe";
    const isCustomRec = jobType !== null && jobType !== "hai_ca_phe" && jobType !== "hai_tieu" && jobType !== "lam_cong";
    return allDbRecords
      .filter(r => r.gardenOwnerId === reconcileOwnerId && r.workerId === reconcileWorkerId && (r.jobType || "hai_ca_phe") === jt && (!isCustomRec || (r.calcType ?? null) === (calcType ?? null)))
      .slice().sort((a, b) => a.date.localeCompare(b.date));
  }, [showReconcileDialog, reconcileOwnerId, reconcileWorkerId, allDbRecords, jobType]);

  const reconcileColTotals = useMemo(() => {
    const totals: number[] = [];
    for (const r of reconcileData) {
      r.columns.forEach((col: number[], gorngIdx: number) => {
        const colSum = col.reduce((s, v) => s + (v || 0), 0);
        totals[gorngIdx] = (totals[gorngIdx] || 0) + colSum;
      });
    }
    return totals;
  }, [reconcileData]);

  // Hái ngày income: attendance entries tagged with this harvest jobType (or matching garden name)
  const activeGardenName = (gardenOwners as any[])?.find((g: any) => g.id === gardenOwnerId)?.name ?? null;
  const khoanDates = useMemo(() => new Set((records as any[] ?? []).map((r: any) => r.date)), [records]);
  const ngayWorkedEntries = useMemo(() => {
    return Object.entries(attendance).filter(([d, v]) => {
      if (khoanDates.has(d) || v.status !== "worked") return false;
      // Only include records explicitly tagged with this harvest jobType
      return v.jobType === jobType;
    });
  }, [attendance, khoanDates, jobType, activeGardenName]);
  const ngayTotalIncome = useMemo(() => {
    return ngayWorkedEntries.reduce((sum, [date, entry]) => {
      const wc = entry.workerCount ?? 1;
      const daySalary = entry.adminSalarySnapshot ?? adminSalary;
      const dayOtRate = entry.overtimeRateSnapshot ?? overtimeRate;
      const inc = calcSlotsTotalIncome(date, wc, daySalary, dayOtRate) ||
        calcDayIncome(daySalary, dayOtRate, entry.overtimeHours, entry.customHours) * wc;
      return sum + inc;
    }, 0);
  }, [ngayWorkedEntries, adminSalary, overtimeRate]);

  const sortedRecords = records ? [...records].sort((a: any, b: any) => new Date(b.date).getTime() - new Date(a.date).getTime()) : [];

  const getCustomEffective = (key: string, computedIncome: number) => {
    const customK = customDayAmounts[key];
    if (customK !== undefined && customK.trim() !== "") {
      const parsed = parseFloat(customK);
      if (!isNaN(parsed) && parsed > 0) return Math.min(parsed * 1000, computedIncome);
    }
    return computedIncome;
  };

  // Day-deduct: income of days user marked as already paid
  const dayDeductTotal = useMemo(() => {
    let total = 0;
    for (const r of sortedRecords as any[]) {
      if (deductedDayKeys.has(r.date)) {
        const dayIncome = _getRecordDayIncome(r, calcType, price);
        const secJob = secJobByDate.get(r.date);
        const secKg = secJob ? calcSecondaryTotal(secJob.columns) : 0;
        const secDayIncome = deductedSecondaryKeys.has(r.date) && secJob && secJob.price !== null
          ? secKg * (secJob.price ?? 0) * 1000 : 0;
        const computedIncome = dayIncome + secDayIncome;
        const customK = customDayAmounts[r.date];
        const effectiveIncome = customK !== undefined && customK.trim() !== "" && !isNaN(parseFloat(customK)) && parseFloat(customK) > 0
          ? Math.min(parseFloat(customK) * 1000, computedIncome) : computedIncome;
        total += effectiveIncome;
      }
    }
    for (const [date, entry] of ngayWorkedEntries) {
      const key = `ngay_${date}`;
      if (deductedDayKeys.has(key)) {
        const wc = entry.workerCount ?? 1;
        const daySalary = (entry as any).adminSalarySnapshot ?? adminSalary;
        const dayOtRate = (entry as any).overtimeRateSnapshot ?? overtimeRate;
        const slotsTotal = calcSlotsTotalIncome(date, wc, daySalary, dayOtRate);
        let computedIncome: number;
        if (slotsTotal > 0) {
          computedIncome = slotsTotal;
        } else {
          const baseIncome = entry.customHours !== undefined
            ? (daySalary / 8) * entry.customHours * 1000 * wc
            : daySalary * 1000 * wc;
          const otIncome = !entry.customHours && deductedOvertimeKeys.has(key)
            ? (dayOtRate * (entry.overtimeHours ?? 0) * 1000 * wc) : 0;
          computedIncome = baseIncome + otIncome;
        }
        const customK = customDayAmounts[key];
        const effectiveIncome = customK !== undefined && customK.trim() !== "" && !isNaN(parseFloat(customK)) && parseFloat(customK) > 0
          ? Math.min(parseFloat(customK) * 1000, computedIncome) : computedIncome;
        total += effectiveIncome;
      }
    }
    return total;
  }, [deductedDayKeys, deductedSecondaryKeys, deductedOvertimeKeys, sortedRecords, price, secJobByDate, ngayWorkedEntries, adminSalary, overtimeRate, customDayAmounts]);

  // Deducted day items for display in amber card
  const deductedDayItems = useMemo(() => {
    const items: { key: string; label: string; income: number; originalIncome: number; isNgay: boolean }[] = [];
    for (const r of sortedRecords as any[]) {
      if (deductedDayKeys.has(r.date)) {
        const dayIncome = _getRecordDayIncome(r, calcType, price);
        const secJob = secJobByDate.get(r.date);
        const secKg = secJob ? calcSecondaryTotal(secJob.columns) : 0;
        const secDayIncome = deductedSecondaryKeys.has(r.date) && secJob && secJob.price !== null
          ? secKg * (secJob.price ?? 0) * 1000 : 0;
        const computedIncome = dayIncome + secDayIncome;
        items.push({ key: r.date, label: format(parseISO(r.date), "dd/MM/yyyy"), income: getCustomEffective(r.date, computedIncome), originalIncome: computedIncome, isNgay: false });
      }
    }
    for (const [date, entry] of ngayWorkedEntries) {
      const key = `ngay_${date}`;
      if (deductedDayKeys.has(key)) {
        const wc = entry.workerCount ?? 1;
        const daySalary = (entry as any).adminSalarySnapshot ?? adminSalary;
        const dayOtRate = (entry as any).overtimeRateSnapshot ?? overtimeRate;
        const slotsTotal = calcSlotsTotalIncome(date, wc, daySalary, dayOtRate);
        let computedIncome: number;
        if (slotsTotal > 0) {
          computedIncome = slotsTotal;
        } else {
          const baseIncome = entry.customHours !== undefined
            ? (daySalary / 8) * entry.customHours * 1000 * wc
            : daySalary * 1000 * wc;
          const otIncome = !entry.customHours && deductedOvertimeKeys.has(key)
            ? (dayOtRate * (entry.overtimeHours ?? 0) * 1000 * wc) : 0;
          computedIncome = baseIncome + otIncome;
        }
        items.push({ key, label: format(parseISO(date), "dd/MM/yyyy"), income: getCustomEffective(key, computedIncome), originalIncome: computedIncome, isNgay: true });
      }
    }
    return items;
  }, [deductedDayKeys, deductedSecondaryKeys, deductedOvertimeKeys, sortedRecords, price, secJobByDate, ngayWorkedEntries, adminSalary, overtimeRate, customDayAmounts]);

  // Total overtime income across all ngay entries (for display in amber card)
  const ngayOvertimeTotal = useMemo(() => {
    return ngayWorkedEntries.reduce((sum, [date, entry]) => {
      const wc = entry.workerCount ?? 1;
      const dayOtRate = (entry as any).overtimeRateSnapshot ?? overtimeRate;
      const slotsTotal = calcSlotsTotalIncome(date, wc, 1, dayOtRate);
      if (slotsTotal > 0) return sum;
      return sum + (entry.overtimeHours ?? 0) * dayOtRate * 1000 * wc;
    }, 0);
  }, [ngayWorkedEntries, overtimeRate]);

  const grossIncome = grossKhoanIncome + secTotalIncome + ngayTotalIncome;
  const totalDeductions = advancesTotal + dayDeductTotal;
  const netIncome = totalDeductions > 0 ? Math.max(0, grossIncome - totalDeductions) : grossIncome;
  const displayIncome = divideBy ? Math.round(netIncome / divideBy) : netIncome;

  const handlePrint = () => {
    if (!workersFetched || !gardensFetched) { showValidation(t("val_loading")); return; }
    if (!printWorkerId || !(workers as any[])?.find((w: any) => w.id === printWorkerId)) { showValidation(t("val_need_worker_hai")); return; }
    if (!printOwnerId || !(gardenOwners as any[])?.find((g: any) => g.id === printOwnerId)) { showValidation(t("val_need_garden")); return; }
    if (!price && !_isHoLike(calcType) && calcType !== "sao_hecta") { showValidation(t("val_need_price")); return; }
    const workerName = getWorkerName(printWorkerId);
    const ownerName = getOwnerName(printOwnerId);
    const jobLabel = getJobDisplayLabel(jobType);
    const esc = (s: string) =>
      String(s ?? "")
        .replace(/&/g, "&amp;")
        .replace(/</g, "&lt;")
        .replace(/>/g, "&gt;")
        .replace(/"/g, "&quot;");
    const safeWorkerName = esc(workerName);
    const safeOwnerName = esc(ownerName);
    const safeJobLabel = esc(jobLabel);
    const unitLabel = _isHoLike(calcType)
      ? (calcType === "bao" ? "bao" : calcType === "san_luong_kg" ? "kg" : "hố")
      : calcType === "sao_hecta"
        ? "sào"
        : "kg";
    const ownerLabel = isCustomJob ? "Chủ làm" : "Chủ vườn";
    const workerLabel = isCustomJob ? "Tốp làm" : "Tốp hái";
    const printDateStr = format(new Date(), "dd/MM/yyyy");

    const buildDayBlock = (r: any, forceWide = false) => {
      const dateStr = format(parseISO(r.date), "dd/MM/yyyy");
      const dayIncome = _getRecordDayIncome(r, calcType, price);
      const dayBags = _isHoLike(calcType) || calcType === "sao_hecta" ? 0 : getRecordTotalBags(r);
      const secJob = secJobByDate.get(r.date);
      const secKg = secJob ? calcSecondaryTotal(secJob.columns) : 0;
      const secIncome = secJob && secJob.price !== null ? secKg * (secJob.price ?? 0) * 1000 : 0;
      const secLine = secIncome > 0
        ? `<div class="sec-note">+ Việc phụ (${esc(secJob?.name || "Việc phụ")}): ${secKg.toLocaleString("vi-VN")} kg × ${secJob?.price} nghìn/kg = <strong>+${secIncome.toLocaleString("vi-VN")} đ</strong></div>`
        : "";

      const _viUnit = calcType === "bao" ? "bao" : calcType === "san_luong_kg" ? "kg" : "hố";
      const quantitySummary = _isHoLike(calcType)
        ? (() => { const ex = _loadKhoanExtra(r.jobType, r.workerId, r.gardenOwnerId, r.date, calcType); return `${(ex.holeCount ?? r.totalKg).toLocaleString("vi-VN")} ${_viUnit}`; })()
        : calcType === "sao_hecta"
          ? (() => { const ex = _loadKhoanExtra(r.jobType, r.workerId, r.gardenOwnerId, r.date, calcType); return `${(ex.areaValue ?? r.totalKg).toLocaleString("vi-VN")} sào`; })()
          : `${r.totalKg.toLocaleString("vi-VN")} kg${dayBags > 0 ? ` (${formatBagCount(dayBags)} bao)` : ""}`;

      const cols: number[][] = Array.isArray(r.columns) ? r.columns : [];
      let runningIdx = 0;
      const stacks = cols
        .map((rawCol, ci) => {
          const col = Array.isArray(rawCol) ? rawCol : [];
          const items: { idx: number; kg: number; bagWeight: number | null }[] = [];
          for (let ri = 0; ri < col.length; ri++) {
            const val = col[ri];
            if (val != null && val !== 0) {
              runningIdx++;
              const rawBag = normalizeBagValue(r.colCellBags?.[ci]?.[ri]);
              items.push({
                idx: runningIdx,
                kg: val,
                bagWeight: rawBag > 0 && rawBag !== 1 ? rawBag : null,
              });
            }
          }
          const sum = items.reduce((s, it) => s + it.kg, 0);
          const colBag = _isHoLike(calcType) || calcType === "sao_hecta" ? 0 : normalizeBagValue(r.colBags?.[ci]);
          return { items, sum, colBag };
        })
        .filter(st => st.items.length > 0);

      const stacksHtml = stacks.length > 0
        ? `<div class="stacks-wrap">${stacks.map(st => `
            <div class="num-stack">
              ${st.items.map(c => `
                <div class="num-row">
                  <span class="num-idx">${c.idx}.</span>
                  <span class="num-val">${c.kg.toLocaleString("vi-VN")}</span>
                  <span class="num-note">${c.bagWeight !== null ? `(${formatBagCount(c.bagWeight)})` : ""}</span>
                </div>`).join("")}
              <div class="num-rule"></div>
              <div class="num-row num-sum-row">
                <span class="num-idx"></span>
                <span class="num-sum">${st.sum.toLocaleString("vi-VN")}</span>
                <span class="num-note">${st.colBag > 0 ? `${formatBagCount(st.colBag)} bao` : ""}</span>
              </div>
            </div>`).join("")}</div>`
        : `<div class="cells-empty">Không có ô số kg chi tiết</div>`;

      const dayUnitPrice = !_isHoLike(calcType) && calcType !== "sao_hecta" ? getRecordPrice(r, price) : 0;
      const dayCoopCount = !_isHoLike(calcType) && calcType !== "sao_hecta" ? getRecordCoopCount(r) : 1;
      const dayPartnerNames = dayCoopCount > 1
        ? getRecordPartnerIds(r).map(id => getWorkerName(id)).filter(Boolean)
        : [];
      const coopPrintNote = dayCoopCount > 1
        ? ` · Hợp tác${dayPartnerNames.length > 0 ? ` (${esc(dayPartnerNames.join(", "))})` : ""} ÷${dayCoopCount}`
        : "";
      const isWide = forceWide || stacks.length >= 4;
      return `
        <div class="day-card${isWide ? " day-card-wide" : ""}">
          <div class="day-head">
            <span class="day-date">Ngày ${dateStr}</span>
            <span class="day-owner">${ownerLabel}: <strong>${safeOwnerName}</strong></span>
          </div>
          ${stacksHtml}
          <div class="day-total">
            <span class="day-total-qty">Tổng ngày: <strong>${quantitySummary}${dayUnitPrice > 0 && kgPriceBreakdown.length > 1 ? ` · ${dayUnitPrice}k/kg` : ""}${coopPrintNote}</strong></span>
            <span class="day-total-money">${dayIncome.toLocaleString("vi-VN")} đ</span>
          </div>
          ${secLine}
        </div>`;
    };

    // Split records into pages of max 6 days each (3 balanced rows of 2)
    const DAYS_PER_PAGE = 6;
    const dayPages: any[][] = [];
    for (let i = 0; i < sortedRecords.length; i += DAYS_PER_PAGE) {
      dayPages.push(sortedRecords.slice(i, i + DAYS_PER_PAGE));
    }
    if (dayPages.length === 0) dayPages.push([]);
    const totalPages = dayPages.length;

    // — Secondary job section —
    const secDays = Array.from(secJobByDate.entries()).filter(([, sec]) => sec && sec.price !== null);
    const secSection = secDays.length > 0
      ? `<div class="extra-section">
          <div class="extra-title" style="color:#6d28d9;border-color:#ddd6fe">Việc phụ (${secDays.length} ngày) — Tổng: ${secTotalIncome.toLocaleString("vi-VN")} đ</div>
          ${secDays.map(([date, sec]) => {
            const dateStr = format(parseISO(date), "dd/MM/yyyy");
            const kg = calcSecondaryTotal(sec!.columns);
            const inc = kg * (sec!.price ?? 0) * 1000;
            return `<div class="extra-row">
              <span>${dateStr} · ${esc(sec!.name || "Việc phụ")} (${kg.toLocaleString("vi-VN")} kg × ${sec!.price}k)</span>
              <strong style="color:#6d28d9">+${inc.toLocaleString("vi-VN")} đ</strong>
            </div>`;
          }).join("")}
        </div>`
      : "";

    // — Hái ngày section —
    let ngaySummaryTotalOtHours = 0, ngaySummaryOtIncome = 0;
    let ngaySummaryHalfCount = 0, ngaySummaryHalfIncome = 0;
    let ngaySummaryCustomCount = 0, ngaySummaryCustomIncome = 0;

    const ngayRowsHtml = ngayWorkedEntries.length > 0
      ? ngayWorkedEntries.map(([date, entry]) => {
          const dateStr = format(parseISO(date), "dd/MM/yyyy");
          const wc = entry.workerCount ?? 1;
          const daySalary = (entry as any).adminSalarySnapshot ?? adminSalary;
          const dayOtRate = (entry as any).overtimeRateSnapshot ?? overtimeRate;
          const customH = (entry as any).customHours as number | undefined;
          const otHours = entry.overtimeHours ?? 0;

          const slotsTotal = calcSlotsTotalIncome(date, wc, daySalary, dayOtRate);
          let dayInc: number;
          const detailLines: string[] = [];

          if (slotsTotal > 0) {
            dayInc = slotsTotal;
            const groups = getSlotBreakdown(date, wc, daySalary, dayOtRate);
            groups.forEach(g => {
              if (g.hours < 8) {
                const label = g.hours === 4 ? "½ ngày (4h)" : `${g.hours}h tùy chỉnh`;
                detailLines.push(`${g.count} ${t("worker_unit_person")} × ${label} × ${daySalary}k`);
                if (g.hours === 4) { ngaySummaryHalfCount += g.count; ngaySummaryHalfIncome += g.total; }
                else { ngaySummaryCustomCount += g.count; ngaySummaryCustomIncome += g.total; }
              } else if (g.overtimeHours > 0) {
                detailLines.push(`${g.count} ${t("worker_unit_person")} × ngày + ${t("ot_abbr")} ${g.overtimeHours}h × ${dayOtRate}k`);
                ngaySummaryTotalOtHours += g.overtimeHours * g.count;
                ngaySummaryOtIncome += g.count * g.overtimeHours * dayOtRate * 1000;
              } else {
                detailLines.push(`${g.count} ${t("worker_unit_person")} × ngày × ${daySalary}k`);
              }
            });
          } else if (customH !== undefined) {
            const inc = ((daySalary / 8) * customH * 1000) * wc;
            dayInc = inc;
            const label = customH === 4 ? "½ ngày (4h)" : `${customH}h tùy chỉnh`;
            detailLines.push(`${wc} ${t("worker_unit_person")} × ${label} × ${daySalary}k`);
            if (customH === 4) { ngaySummaryHalfCount += wc; ngaySummaryHalfIncome += inc; }
            else { ngaySummaryCustomCount += wc; ngaySummaryCustomIncome += inc; }
          } else {
            const baseInc = daySalary * 1000 * wc;
            const otInc = dayOtRate * otHours * 1000 * wc;
            dayInc = baseInc + otInc;
            detailLines.push(`${wc} ${t("worker_unit_person")} × ngày × ${daySalary}k`);
            if (otHours > 0) {
              detailLines.push(`${t("ot_abbr")} ${otHours}h × ${dayOtRate}k`);
              ngaySummaryTotalOtHours += otHours * wc;
              ngaySummaryOtIncome += otInc;
            }
          }

          return `<div class="extra-row">
            <span><strong>${dateStr}</strong> · ${esc(detailLines.join(" | "))}</span>
            <strong>${dayInc.toLocaleString("vi-VN")} đ</strong>
          </div>`;
        }).join("")
      : "";

    const ngaySummaryLine = [
      ngaySummaryOtIncome > 0 ? `Tổng tăng ca (${ngaySummaryTotalOtHours}h): +${ngaySummaryOtIncome.toLocaleString("vi-VN")} đ` : "",
      ngaySummaryHalfIncome > 0 ? `Tổng ½ ngày (${ngaySummaryHalfCount} lượt): ${ngaySummaryHalfIncome.toLocaleString("vi-VN")} đ` : "",
      ngaySummaryCustomIncome > 0 ? `Tổng giờ tùy chỉnh (${ngaySummaryCustomCount} lượt): ${ngaySummaryCustomIncome.toLocaleString("vi-VN")} đ` : "",
    ].filter(Boolean).join(" · ");

    const ngaySection = ngayWorkedEntries.length > 0
      ? `<div class="extra-section">
          <div class="extra-title" style="color:#0369a1;border-color:#bae6fd">Hái ngày (${ngayWorkedEntries.length} ngày)</div>
          ${ngayRowsHtml}
          ${ngaySummaryLine ? `<div class="extra-sub">${ngaySummaryLine}</div>` : ""}
          <div class="extra-total">
            <span>Tổng hái ngày</span>
            <strong>${ngayTotalIncome.toLocaleString("vi-VN")} đ</strong>
          </div>
        </div>`
      : "";

    const deductedDaysSection = deductedDayItems.length > 0
      ? `<div class="extra-section">
          <div class="extra-title" style="color:#0369a1;border-color:#bae6fd">Ngày đã lấy tiền trước (${deductedDayItems.length} ngày)</div>
          ${deductedDayItems.map(item => {
            const hasCustom = item.income < item.originalIncome;
            const typeLabel = item.isNgay ? (isCustomJob ? "Làm ngày" : "Hái ngày") : (isCustomJob ? "Làm khoán" : "Hái khoán");
            return `<div class="extra-row">
              <span>${esc(item.label)} · ${typeLabel}${hasCustom ? ` (còn ${(item.originalIncome - item.income).toLocaleString("vi-VN")} đ)` : ""}</span>
              <strong style="color:#0369a1">-${item.income.toLocaleString("vi-VN")} đ</strong>
            </div>`;
          }).join("")}
          <div class="extra-total">
            <span>Tổng đã lấy</span>
            <strong style="color:#0369a1">-${dayDeductTotal.toLocaleString("vi-VN")} đ</strong>
          </div>
        </div>`
      : "";

    const summaryBlock = `
      <div class="summary-box">
        <div class="summary-line">
          <span>Tổng cộng (${sortedRecords.length} ngày)</span>
          <span><strong>${grandTotal.toLocaleString("vi-VN")} ${unitLabel}${grandTotalBags > 0 ? ` · ${formatBagCount(grandTotalBags)} bao` : ""}</strong></span>
        </div>
        <div class="summary-line">
          <span>Tiền hái khoán</span>
          <strong>${grossKhoanIncome.toLocaleString("vi-VN")} đ</strong>
        </div>
        ${advancesTotal > 0 ? `<div class="summary-line deduct"><span>Trừ ứng tiền</span><strong>-${advancesTotal.toLocaleString("vi-VN")} đ</strong></div>` : ""}
        <div class="summary-net">
          <span>Thực nhận</span>
          <span>${netIncome.toLocaleString("vi-VN")} đ</span>
        </div>
      </div>`;

    const pagesHtml = dayPages.map((pageRecords, pageIdx) => {
      const isLast = pageIdx === totalPages - 1;
      const pageNum = pageIdx + 1;
      return `
        <section class="page${isLast ? " last-page" : ""}">
          <div class="page-head">
            <h2>${isCustomJob ? "PHIẾU THANH TOÁN LÀM KHOÁN" : "PHIẾU THANH TOÁN HÁI KHOÁN"}</h2>
            <p class="subtitle">${safeJobLabel}${totalPages > 1 ? ` · Trang ${pageNum}/${totalPages}` : ""}</p>
            <div class="meta-bar">
              <span>${workerLabel}: <strong>${safeWorkerName}</strong></span>
              <span>${ownerLabel}: <strong>${safeOwnerName}</strong></span>
              ${!_isHoLike(calcType) && calcType !== "sao_hecta" ? `<span>Đơn giá: <strong>${kgPriceDisplay} nghìn/kg</strong></span>` : ""}
              <span>Tổng số ngày: <strong>${sortedRecords.length} ngày</strong></span>
            </div>
          </div>
          <div class="days-list">
            ${pageRecords.length > 0
              ? pageRecords.map(r => buildDayBlock(r, pageRecords.length === 1)).join("")
              : `<div class="cells-empty day-card-wide" style="text-align:center;padding:18px 0">Chưa có ngày hái khoán</div>`}
          </div>
          ${isLast ? `${summaryBlock}${secSection}${ngaySection}${deductedDaysSection}` : ""}
          <div class="footer">
            <span>Ngày in: ${printDateStr}</span>
            <span>${totalPages > 1 ? `Trang ${pageNum}/${totalPages} · ` : ""}PEPHAN – Quản lý thu nhập</span>
          </div>
        </section>`;
    }).join("");

    const html = `<!DOCTYPE html>
<html lang="vi">
<head>
  <meta charset="utf-8">
  <title>Phiếu hái khoán – ${safeWorkerName}</title>
  <style>
    * { box-sizing: border-box; -webkit-print-color-adjust: exact; print-color-adjust: exact; }
    body { font-family: Arial, Helvetica, sans-serif; margin: 0; padding: 0; font-size: 12.5px; color: #111827; background: #f3f4f6; }
    .page {
      width: 100%;
      max-width: 780px;
      margin: 0 auto 16px;
      background: #fff;
      padding: 22px 24px 18px;
      page-break-after: always;
      break-after: page;
    }
    .page.last-page { page-break-after: auto; break-after: auto; }
    .page-head { border-bottom: 2px solid #111827; padding-bottom: 10px; margin-bottom: 14px; }
    h2 { text-align: center; font-size: 17px; margin: 0 0 3px; letter-spacing: 0.6px; color: #111827; }
    .subtitle { text-align: center; font-size: 12px; color: #4b5563; margin: 0 0 10px; }
    .meta-bar { display: flex; flex-wrap: wrap; gap: 4px 18px; justify-content: space-between; font-size: 12px; color: #374151; }
    .days-list {
      display: grid;
      grid-template-columns: repeat(2, minmax(0, 1fr));
      gap: 11px;
      align-items: stretch;
    }
    .day-card {
      border: 1px solid #d1d5db;
      border-radius: 10px;
      padding: 10px 12px;
      background: #ffffff;
      display: flex;
      flex-direction: column;
      page-break-inside: avoid;
      break-inside: avoid;
    }
    .day-card-wide {
      grid-column: 1 / -1;
    }
    .day-head {
      display: flex;
      justify-content: space-between;
      align-items: baseline;
      flex-wrap: wrap;
      gap: 4px 8px;
      padding-bottom: 6px;
      margin-bottom: 7px;
      border-bottom: 1px solid #e5e7eb;
    }
    .day-date { font-size: 13.5px; font-weight: 700; color: #111827; }
    .day-owner { font-size: 12px; color: #374151; }
    .stacks-wrap {
      display: flex;
      flex-wrap: wrap;
      align-items: flex-start;
      gap: 10px 20px;
      margin: 2px 0 8px;
      padding: 0 2px;
    }
    .num-stack {
      display: inline-flex;
      flex-direction: column;
      min-width: 72px;
    }
    .num-row {
      display: flex;
      align-items: baseline;
      line-height: 1.45;
      font-size: 13px;
      font-variant-numeric: tabular-nums;
    }
    .num-idx {
      width: 22px;
      flex-shrink: 0;
      font-size: 11px;
      font-weight: 600;
      color: #6b7280;
    }
    .num-val {
      min-width: 40px;
      text-align: right;
      font-weight: 600;
      color: #111827;
    }
    .num-note {
      margin-left: 6px;
      font-size: 10.5px;
      font-weight: 700;
      color: #c2410c;
      white-space: nowrap;
    }
    .num-rule {
      margin-left: 22px;
      width: 44px;
      border-top: 1.5px solid #111827;
      margin-top: 3px;
      margin-bottom: 3px;
    }
    .num-sum-row .num-note {
      color: #9a3412;
      font-weight: 600;
    }
    .num-sum {
      min-width: 40px;
      text-align: right;
      font-size: 13.5px;
      font-weight: 800;
      color: #0f766e;
    }
    .cells-empty { font-size: 11.5px; color: #9ca3af; font-style: italic; margin-bottom: 6px; }
    .day-total {
      margin-top: auto;
      display: flex;
      justify-content: space-between;
      align-items: baseline;
      flex-wrap: wrap;
      gap: 4px 8px;
      padding-top: 6px;
      border-top: 1px dashed #d1d5db;
      font-size: 12px;
    }
    .day-total-qty { color: #374151; }
    .day-total-money { font-size: 13px; font-weight: 700; color: #065f46; }
    .sec-note { font-size: 11px; color: #6d28d9; margin-top: 5px; }
    .summary-box {
      margin-top: 14px;
      border: 1.5px solid #065f46;
      border-radius: 10px;
      padding: 10px 14px;
      background: #f0fdf4;
      page-break-inside: avoid;
      break-inside: avoid;
    }
    .summary-line { display: flex; justify-content: space-between; padding: 3px 0; font-size: 12.5px; color: #1f2937; }
    .summary-line.deduct { color: #dc2626; font-style: italic; }
    .summary-net {
      display: flex;
      justify-content: space-between;
      margin-top: 6px;
      padding-top: 7px;
      border-top: 1.5px solid #065f46;
      font-size: 15px;
      font-weight: 800;
      color: #065f46;
    }
    .extra-section {
      margin-top: 12px;
      border: 1px solid #e5e7eb;
      border-radius: 10px;
      padding: 9px 13px;
      page-break-inside: avoid;
      break-inside: avoid;
    }
    .extra-title { font-size: 12.5px; font-weight: 700; padding-bottom: 5px; margin-bottom: 5px; border-bottom: 1px solid #e5e7eb; }
    .extra-row { display: flex; justify-content: space-between; gap: 10px; padding: 3px 0; font-size: 11.5px; color: #374151; }
    .extra-sub { font-size: 11px; color: #6b7280; margin-top: 4px; }
    .extra-total { display: flex; justify-content: space-between; padding-top: 5px; margin-top: 4px; border-top: 1px dashed #d1d5db; font-size: 12px; font-weight: 700; }
    .footer {
      margin-top: 16px;
      padding-top: 8px;
      border-top: 1px solid #e5e7eb;
      display: flex;
      justify-content: space-between;
      font-size: 11px;
      color: #6b7280;
    }
    @page { size: A4; margin: 10mm; }
    @media print {
      body { background: #fff; }
      .page { max-width: none; margin: 0; padding: 4px 2px; }
    }
  </style>
</head>
<body>
  ${pagesHtml}
</body>
</html>`;

    openPrintPreview(html, "Bảng tổng kết hái khoán");
  };

  return (
    <div className="p-4 space-y-4 md:p-6 md:max-w-2xl md:mx-auto">
      <AnimatePresence>
        {validationMsg && (
          <motion.div
            key="val-toast-hk"
            initial={{ opacity: 0, y: 20 }}
            animate={{ opacity: 1, y: 0 }}
            exit={{ opacity: 0, y: 20 }}
            className="fixed left-1/2 -translate-x-1/2 z-[9990] max-w-[92vw] px-5 py-2.5 rounded-full text-sm font-bold flex items-center gap-2 text-center pointer-events-none"
            style={{ bottom: "calc(max(14px, var(--safe-bottom, 0px)) + 142px)", backgroundColor: CN.ink, color: CN.surface, boxShadow: CN.dockShadow, fontFamily: CN.fontRounded }}
          >
            <IcoAlertCircle className="w-4 h-4 shrink-0" style={{ color: CN.accent }} />
            {validationMsg}
          </motion.div>
        )}
      </AnimatePresence>
      <div className="flex items-center justify-between px-1 gap-2">
        <h2 className="text-[28px] font-black tracking-tight leading-tight" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>{t("totals_title")}</h2>
        {isCustomJob && jobType ? (
          <span
            className="flex items-center gap-1.5 text-[11px] font-bold px-3 py-1 rounded-full"
            style={{ backgroundColor: CN.surface, color: CN.ink, fontFamily: CN.fontRounded }}
          >
            <IconKhoan className="w-3.5 h-3.5 shrink-0" />
            {getCustomJobListForTotals().find(j => j.key === jobType)?.label ?? jobType}
          </span>
        ) : (
          <JobTypeBadge jobType={jobType} />
        )}
      </div>

      {periods.length > 0 && (
        <div className="flex gap-2 overflow-x-auto pb-1 -mx-1 px-1 hide-scrollbar">
          <button
            onClick={() => setSelectedPeriodId("current")}
            className="shrink-0 px-3.5 py-2 rounded-full text-xs font-extrabold transition-all"
            style={selectedPeriodId === "current"
              ? { backgroundColor: CN.ink, color: CN.surface, fontFamily: CN.fontRounded }
              : { backgroundColor: CN.surface, color: CN.secondary, fontFamily: CN.fontRounded }}
          >
            {t("current_period_label")}
          </button>
          {[...periods].reverse().map((p, index) => {
            const actualIndex = periods.length - 1 - index;
            return (
              <button
                key={p.id}
                onClick={() => setSelectedPeriodId(p.id)}
                className="shrink-0 px-3.5 py-2 rounded-full text-xs font-extrabold whitespace-nowrap transition-all tabular-nums"
                style={selectedPeriodId === p.id
                  ? { backgroundColor: CN.ink, color: CN.surface, fontFamily: CN.fontRounded }
                  : { backgroundColor: CN.surface, color: CN.secondary, fontFamily: CN.fontRounded }}
              >
                {t("period_label")} {actualIndex + 1}: {p.startDate.slice(5).replace("-", "/")}–{p.endDate.slice(5).replace("-", "/")}
              </button>
            );
          })}
        </div>
      )}

      {/* Inline worker / garden display */}
      <div className="grid grid-cols-2 gap-3">
        <div
          className="flex items-center gap-2.5 rounded-[24px] px-3.5 py-3 text-left"
          style={{ backgroundColor: CN.surface }}
        >
          <WorkerFabIcon active={Boolean(workerId)} workerId={workerId} />
          <div className="min-w-0">
            <p className="text-[11px] font-semibold leading-none mb-1" style={{ color: CN.secondary }}>
              {calcType === "san_luong_kg" ? t("worker_label_khoan") : _isHoLike(calcType) ? t("doi_label") : calcType === "sao_hecta" ? t("doi_lam_label") : t(isCustomJob ? "worker_label_khoan" : "worker_label")}
            </p>
            <p className="text-sm font-extrabold truncate" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>{getWorkerName(workerId)}</p>
          </div>
        </div>
        <div
          className="flex items-center gap-2.5 rounded-[24px] px-3.5 py-3 text-left"
          style={{ backgroundColor: CN.surface }}
        >
          <OwnerFabIcon active={Boolean(gardenOwnerId)} ownerId={gardenOwnerId} />
          <div className="min-w-0">
            <p className="text-[11px] font-semibold leading-none mb-1" style={{ color: CN.secondary }}>
              {_isHoLike(calcType) ? t("garden_label_lc") : calcType === "sao_hecta" ? t("lc_owner_fallback") : t("garden_label")}
            </p>
            <p className="text-sm font-extrabold truncate" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>{getOwnerName(gardenOwnerId)}</p>
          </div>
        </div>
      </div>

      {(!workerId || !gardenOwnerId) ? (
        <div className="rounded-[30px] p-10 text-center" style={{ backgroundColor: CN.surface }}>
          <div className="w-16 h-16 rounded-full mx-auto mb-3.5 flex items-center justify-center" style={{ backgroundColor: CN.well }}>
            <IcoCalculator className="w-7 h-7" style={{ color: CN.secondary }} />
          </div>
          <p className="text-sm font-semibold" style={{ color: CN.secondary }}>{t("warn_need_worker_hai")} & {t("warn_need_garden")}</p>
        </div>
      ) : isLoading ? (
        <div className="flex justify-center p-10">
          <div className="w-8 h-8 border-4 rounded-full animate-spin" style={{ borderColor: CN.well, borderTopColor: CN.ink }}></div>
        </div>
      ) : (!records || records.length === 0) && ngayWorkedEntries.length === 0 ? (
        <div className="rounded-[30px] p-8 text-center" style={{ backgroundColor: CN.surface }}>
          <p className="text-sm font-semibold" style={{ color: CN.secondary }}>{t("no_data_totals")}</p>
        </div>
      ) : (<>

      {/* Corner Nook Ink Hero Card — Grand Total */}
      <motion.div
        initial={{ scale: 0.97, opacity: 0 }}
        animate={{ scale: 1, opacity: 1 }}
        className="rounded-[30px] p-6 relative overflow-hidden"
        style={{ backgroundColor: CN.ink, color: CN.surface }}
      >
        <div className="flex items-start justify-between gap-3">
          <div>
            <p className="text-sm font-semibold opacity-70 mb-1" style={{ fontFamily: CN.fontRounded }}>
              {_isHoLike(calcType) ? t("total_ho_short") : calcType === "sao_hecta" ? t("total_sao_short") : t("total_kg_label")}
            </p>
            <div className="text-[48px] font-black tracking-tight leading-none tabular-nums" style={{ fontFamily: CN.fontRounded }}>
              {grandTotal.toLocaleString("vi-VN")}{" "}
              <span className="text-xl font-bold opacity-60">{_isHoLike(calcType) ? _getHoLikeUnit(calcType, t) : calcType === "sao_hecta" ? t("sao_unit") : "kg"}</span>
            </div>
          </div>
          <div className="w-12 h-12 rounded-full flex items-center justify-center shrink-0" style={{ backgroundColor: CN.accent, color: CN.surface }}>
            <IcoScale className="w-6 h-6" />
          </div>
        </div>
        <div className="flex flex-wrap gap-2 mt-4">
          {grandTotalBags > 0 && (
            <span
              className="text-xs font-extrabold px-3 py-1.5 rounded-full tabular-nums inline-flex items-center gap-1.5"
              style={{ backgroundColor: CN.accent, color: CN.surface, fontFamily: CN.fontRounded }}
            >
              {grandTotalBags.toLocaleString("vi-VN")} {t("bao_unit")}
            </span>
          )}
          <span
            className="text-xs font-bold px-3 py-1.5 rounded-full tabular-nums"
            style={{ backgroundColor: "color-mix(in srgb, var(--cn-surface) 14%, transparent)", color: CN.surface, fontFamily: CN.fontRounded }}
          >
            {(records?.length ?? 0)} {t("days_unit")} {isCustomJob ? t("badge_lam_khoan") : t("badge_hai_khoan")}
          </span>
          {ngayWorkedEntries.length > 0 && (
            <span
              className="text-xs font-bold px-3 py-1.5 rounded-full tabular-nums"
              style={{ backgroundColor: "color-mix(in srgb, var(--cn-surface) 14%, transparent)", color: CN.surface, fontFamily: CN.fontRounded }}
            >
              {ngayWorkedEntries.length} {t("days_unit")} {isCustomJob ? t("badge_lam_ngay") : t("badge_hai_ngay")}
            </span>
          )}
          {calcType === "sao_hecta" && khoanBreakdownStats?.type === "sao_hecta" && khoanBreakdownStats.workerCount > 1 && (
            <span
              className="text-xs font-bold px-3 py-1.5 rounded-full tabular-nums"
              style={{ backgroundColor: "color-mix(in srgb, var(--cn-surface) 14%, transparent)", color: CN.surface, fontFamily: CN.fontRounded }}
            >
              {khoanBreakdownStats.workerCount} {t("n_workers_unit")}
            </span>
          )}
          {_isHoLike(calcType) && khoanBreakdownStats?.type === "ho" && khoanBreakdownStats.priceBreakdown.map(pb => (
            <span
              key={pb.price}
              className="text-xs font-bold px-3 py-1.5 rounded-full tabular-nums"
              style={{ backgroundColor: "color-mix(in srgb, var(--cn-surface) 14%, transparent)", color: CN.surface, fontFamily: CN.fontRounded }}
            >
              {pb.days} {t("days_unit")} · {pb.price}k/{_getHoLikeUnit(calcType, t)}
            </span>
          ))}
        </div>
      </motion.div>

      <motion.div initial={{ scale: 0.97, opacity: 0 }} animate={{ scale: 1, opacity: 1 }} transition={{ delay: 0.06 }}>
        <button
          onClick={() => setShowTotalIncome(!showTotalIncome)}
          className="w-full rounded-[30px] p-5 relative overflow-hidden flex justify-between items-start gap-3 text-left active:scale-[0.99] transition-transform"
          style={{ backgroundColor: CN.surface, color: CN.ink }}
        >
          <div className="min-w-0 flex-1">
            <p className="font-semibold text-sm mb-1" style={{ color: CN.secondary, fontFamily: CN.fontRounded }}>{t("total_income_label")}</p>
            <AnimatePresence mode="wait">
              {showTotalIncome ? (
                <motion.div key="shown" initial={{ opacity: 0, y: 5 }} animate={{ opacity: 1, y: 0 }} exit={{ opacity: 0, y: -5 }}>
                  <p className="text-[30px] font-black leading-tight tabular-nums" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                    {displayIncome.toLocaleString("vi-VN")} đ
                  </p>
                  {advancesTotal > 0 && (
                    <p className="text-xs font-semibold tabular-nums mt-0.5" style={{ color: CN.tertiary }}>({(divideBy ? Math.round(grossIncome / divideBy) : grossIncome).toLocaleString("vi-VN")} đ)</p>
                  )}
                  <div className="mt-2.5 space-y-1">
                    {/* Hái khoán line */}
                    <p className="text-xs font-medium tabular-nums" style={{ color: CN.text }}>
                      {isCustomJob ? t("badge_lam_khoan") : t("badge_hai_khoan")}: {grandTotal.toLocaleString("vi-VN")} {_isHoLike(calcType) ? _getHoLikeUnit(calcType, t) : calcType === "sao_hecta" ? t("sao_unit") : "kg"}{grandTotalBags > 0 ? ` (${grandTotalBags.toLocaleString("vi-VN")} ${t("bao_unit")})` : ""} {!_isHoLike(calcType) && calcType !== "sao_hecta" && kgPriceBreakdown.length <= 1 ? `× ${kgPriceDisplay} ${t("price_unit")} ` : ""}= <strong>{grossKhoanIncome.toLocaleString("vi-VN")} đ</strong>{divideBy ? ` ÷ ${divideBy}` : ""}
                    </p>
                    {!_isHoLike(calcType) && calcType !== "sao_hecta" && kgPriceBreakdown.length > 1 && (
                      <>
                        {kgPriceBreakdown.map(pb => (
                          <p key={pb.price} className="text-xs tabular-nums" style={{ color: CN.secondary }}>
                            {pb.days} {t("days_unit")}: {pb.kg.toLocaleString("vi-VN")} kg × {pb.price}k{pb.hasCoop ? ` (${t("coop_badge").toLowerCase()})` : ""} = {pb.income.toLocaleString("vi-VN")} đ
                          </p>
                        ))}
                      </>
                    )}
                    {_isHoLike(calcType) && khoanBreakdownStats?.type === "ho" && khoanBreakdownStats.priceBreakdown.length > 0 && (
                      <>
                        {khoanBreakdownStats.priceBreakdown.map(pb => (
                          <p key={pb.price} className="text-xs tabular-nums" style={{ color: CN.secondary }}>
                            {pb.days} {t("days_unit")}: {pb.count.toLocaleString("vi-VN")} {_getHoLikeUnit(calcType, t)} × {pb.price}k = {(pb.count * pb.price * 1000).toLocaleString("vi-VN")} đ
                          </p>
                        ))}
                        {khoanBreakdownStats.workerCount > 1 && (
                          <p className="text-xs tabular-nums" style={{ color: CN.secondary }}>
                            ÷ {khoanBreakdownStats.workerCount} {t("worker_unit_person")} = {grossKhoanIncome.toLocaleString("vi-VN")} đ
                          </p>
                        )}
                      </>
                    )}
                    {calcType === "sao_hecta" && khoanBreakdownStats?.type === "sao_hecta" && khoanBreakdownStats.totalGross > 0 && (
                      <>
                        <p className="text-xs tabular-nums" style={{ color: CN.secondary }}>
                          {t("tong_label")}: {khoanBreakdownStats.totalGross.toLocaleString("vi-VN")} đ · {khoanBreakdownStats.workerCount} {t("worker_unit_person")}
                        </p>
                        {khoanBreakdownStats.workerCount > 1 && (
                          <p className="text-xs tabular-nums" style={{ color: CN.secondary }}>
                            {t("per_person_label")}: {grossKhoanIncome.toLocaleString("vi-VN")} đ
                          </p>
                        )}
                      </>
                    )}
                    {/* Hái ngày breakdown */}
                    {ngayWorkedEntries.length > 0 && (() => {
                      const sorted = [...ngayWorkedEntries].sort((a, b) => b[0].localeCompare(a[0]));
                      return (
                        <>
                          <p className="text-xs font-medium mt-1 tabular-nums" style={{ color: CN.text }}>
                            {isCustomJob ? t("badge_lam_ngay") : t("badge_hai_ngay")}: {ngayWorkedEntries.length} {t("days_unit")} = +{ngayTotalIncome.toLocaleString("vi-VN")} đ
                          </p>
                          {sorted.map(([date, entry]) => {
                            const wc = (entry as any).workerCount ?? 1;
                            const daySalary = (entry as any).adminSalarySnapshot ?? adminSalary;
                            const dayOtRate = (entry as any).overtimeRateSnapshot ?? overtimeRate;
                            const otHours = (entry as any).overtimeHours ?? 0;
                            const [, m, d] = date.split("-");
                            const slotsTotal = calcSlotsTotalIncome(date, wc, daySalary, dayOtRate);
                            const dayInc = slotsTotal || calcDayIncome(daySalary, dayOtRate, otHours, (entry as any).customHours) * wc;
                            return (
                              <p key={date} className="text-xs pl-2 tabular-nums" style={{ color: CN.secondary }}>
                                {d}/{m}: {t("salary_label")} {daySalary}k{otHours > 0 ? ` + ${t("overtime_label")} ${otHours}h×${dayOtRate}k` : ""}{wc > 1 ? ` ×${wc}` : ""} = {dayInc.toLocaleString("vi-VN")} đ
                              </p>
                            );
                          })}
                        </>
                      );
                    })()}
                    {/* Việc phụ — directly below Hái khoán */}
                    {secTotalIncome > 0 && (
                      <p className="text-xs flex items-center gap-1 tabular-nums" style={{ color: CN.text }}>
                        <Layers className="w-3 h-3 inline shrink-0" style={{ color: CN.accent }} />
                        {t("secondary_job_label")}: {secTotalKg.toLocaleString("vi-VN")} kg{secAvgPrice !== null ? ` × ${secAvgPrice} ${t("price_unit")}` : ""} = +{secTotalIncome.toLocaleString("vi-VN")} đ
                      </p>
                    )}
                    {advancesTotal > 0 && (
                      <p className="text-xs font-bold tabular-nums" style={{ color: CN.accent }}>{t("deducted_label")} -{advancesTotal.toLocaleString("vi-VN")} đ</p>
                    )}
                    {deductedDayItems.length > 0 && (
                      <div className="mt-2 space-y-1 pt-2" style={{ borderTop: `1px solid ${CN.hairline}` }}>
                        <div className="flex items-center gap-1 mb-1">
                          <span className="text-[11px] font-bold" style={{ color: CN.secondary }}>{t("deducted_days_header")}</span>
                          <span className="text-[11px]" style={{ color: CN.tertiary }}>{t("deducted_and")}</span>
                          <span className="text-[11px] font-bold" style={{ color: CN.secondary }}>{t("deducted_amount_header")}</span>
                        </div>
                        {deductedDayItems.map(item => {
                          const hasCustom = item.income < item.originalIncome;
                          const remaining = item.originalIncome - item.income;
                          return (
                            <p key={item.key} className="text-xs flex items-start gap-1.5 tabular-nums" style={{ color: CN.text }}>
                              <IconLich className="w-3 h-3 shrink-0 mt-0.5" style={{ color: CN.secondary }} />
                              <span>
                                {item.label}{item.isNgay ? ` (${isCustomJob ? t("badge_lam_ngay") : t("badge_hai_ngay")})` : ` (${isCustomJob ? t("badge_lam_khoan") : t("badge_hai_khoan")})`}: <strong>-{item.income.toLocaleString("vi-VN")} đ</strong>
                                {hasCustom && (
                                  <span style={{ color: CN.secondary }}> · {t("deducted_remaining")} {remaining.toLocaleString("vi-VN")} đ <span className="opacity-70">({t("deducted_original")}: {item.originalIncome.toLocaleString("vi-VN")} đ)</span></span>
                                )}
                              </span>
                            </p>
                          );
                        })}
                      </div>
                    )}
                  </div>
                </motion.div>
              ) : (
                <motion.p
                  key="hidden"
                  initial={{ opacity: 0 }}
                  animate={{ opacity: 1 }}
                  exit={{ opacity: 0 }}
                  className="text-xl font-black"
                  style={{ color: CN.ink, fontFamily: CN.fontRounded }}
                >
                  {t("tap_to_reveal")}
                </motion.p>
              )}
            </AnimatePresence>
          </div>
          <div className="w-12 h-12 rounded-full flex items-center justify-center shrink-0" style={{ backgroundColor: CN.well, color: CN.ink }}>
            <IcoDollar className="w-5 h-5" />
          </div>
        </button>
        {/* Divide buttons – hidden for "tính hố/bao/sl_kg" (workers set per-entry) */}
      {!_isHoLike(calcType) && (
        <div className="flex gap-2 mt-2.5">
          {[2, 3, 4].map(n => (
            <button
              key={n}
              onClick={() => { setDivideBy(divideBy === n ? null : n); setShowCustomDivide(false); setCustomDivideInput(""); }}
              className="flex-1 py-2.5 rounded-full text-sm font-extrabold transition-all tabular-nums active:scale-95"
              style={divideBy === n
                ? { backgroundColor: CN.ink, color: CN.surface, fontFamily: CN.fontRounded }
                : { backgroundColor: CN.surface, color: CN.text, fontFamily: CN.fontRounded }}
            >÷ {n}</button>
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
              className="flex-1 py-2.5 rounded-full text-sm font-black text-center outline-none tabular-nums"
              style={{ backgroundColor: CN.surface, color: CN.ink, boxShadow: `0 0 0 2px ${CN.ink}`, fontFamily: CN.fontRounded }}
            />
          ) : (
            <button
              onClick={() => { setShowCustomDivide(true); setCustomDivideInput(""); }}
              className="flex-1 py-2.5 rounded-full text-sm font-extrabold transition-all active:scale-95"
              style={divideBy && ![2,3,4].includes(divideBy)
                ? { backgroundColor: CN.ink, color: CN.surface, fontFamily: CN.fontRounded }
                : { backgroundColor: CN.surface, color: CN.text, fontFamily: CN.fontRounded }}
            >
              {divideBy && ![2,3,4].includes(divideBy) ? `÷ ${divideBy}` : "+"}
            </button>
          )}
          {calcType !== "sao_hecta" && (
          <button
            onClick={() => setShowHistoryDialog(true)}
            className={cn(
              "px-3 py-2 rounded-xl text-sm font-bold transition-colors flex items-center gap-0.5 shrink-0",
              deductedDayItems.length > 0
                ? "bg-sky-100 text-sky-700 hover:bg-sky-200"
                : "bg-gray-100 text-gray-400 hover:bg-gray-200"
            )}
          >
            <IcoDollar className="w-3.5 h-3.5" />
            <IconLich className="w-3.5 h-3.5" />
            {deductedDayItems.length > 0 && <span className="text-[11px] font-bold text-sky-600 ml-0.5">{deductedDayItems.length}</span>}
          </button>
          )}
        </div>
      )}
      </motion.div>

      {/* Print + Stats + Ranking + Reconcile + deduct buttons row */}
      <div className="flex gap-2">
        <div className="grid grid-cols-2 gap-2 shrink-0">
          {calcType !== "bao" && (
          <button
            onClick={() => setShowPrintDialog(true)}
            className="flex items-center justify-center gap-1.5 px-3.5 py-2.5 rounded-full font-extrabold text-xs transition-transform active:scale-95"
            style={{ backgroundColor: CN.ink, color: CN.surface, fontFamily: CN.fontRounded }}
          >
            <IcoPrint className="w-3.5 h-3.5" />
            {t("print_btn")}
          </button>
          )}
          <button
            onClick={() => setShowStatsDialog(true)}
            className="flex items-center justify-center gap-1.5 px-3.5 py-2.5 rounded-full font-extrabold text-xs transition-transform active:scale-95"
            style={{ backgroundColor: CN.surface, color: CN.ink, fontFamily: CN.fontRounded }}
          >
            <IconTinhTong className="w-3.5 h-3.5" />
            {t("stats_btn")}
          </button>
          {(!_isHoLike(calcType) && calcType !== "sao_hecta") && (
          <button
            onClick={() => { setRankingDateFilter("today"); setRankingCustomDate(format(new Date(), "yyyy-MM-dd")); setShowRankingDialog(true); }}
            className="flex items-center justify-center gap-1.5 px-3.5 py-2.5 rounded-full font-extrabold text-xs transition-transform active:scale-95"
            style={{ backgroundColor: CN.surface, color: CN.ink, fontFamily: CN.fontRounded }}
          >
            <IcoTrophy className="w-3.5 h-3.5" style={{ color: CN.accent }} />
            {t("ranking_btn")}
          </button>
          )}
          {(!isCustomJob || (!_isHoLike(calcType) && calcType !== "sao_hecta")) && (
          <button
            onClick={() => { setReconcileOwnerId(gardenOwnerId); setReconcileWorkerId(workerId); setShowReconcileDialog(true); }}
            className="flex items-center justify-center gap-1.5 px-3.5 py-2.5 rounded-full font-extrabold text-xs transition-transform active:scale-95"
            style={{ backgroundColor: CN.surface, color: CN.ink, fontFamily: CN.fontRounded }}
          >
            <IcoScale className="w-3.5 h-3.5" />
            {t("reconcile_btn")}
          </button>
          )}
        </div>
        <div className="flex-1 min-w-0 flex flex-col gap-2">
          {/* Trừ ngày làm */}
          {calcType !== "sao_hecta" && (
          <button
            onClick={() => setShowDayDeductDialog(true)}
            className="flex items-center gap-2 w-full min-w-0 rounded-[20px] px-3.5 py-2.5 active:scale-[0.98] transition-transform overflow-hidden"
            style={{ backgroundColor: CN.surface }}
          >
            <IconLich className="w-4 h-4 shrink-0" style={{ color: CN.ink }} />
            <span className="text-xs font-bold truncate min-w-0" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>{t("deduct_day_btn")}</span>
            <span className="ml-auto shrink-0 flex items-center gap-1">
              {deductedDayKeys.size > 0
                ? <span className="text-xs font-extrabold whitespace-nowrap tabular-nums" style={{ color: CN.accent }}>-{dayDeductTotal.toLocaleString("vi-VN")} đ</span>
                : <span className="text-xs font-semibold tabular-nums" style={{ color: CN.tertiary }}>{deductedDayKeys.size === 0 ? `${(sortedRecords as any[]).length + ngayWorkedEntries.length}` : ""}</span>
              }
              <ChevronRight className="w-4 h-4" style={{ color: CN.tertiary }} />
            </span>
          </button>
          )}
          {/* Trừ ứng tiền */}
          {calcType !== "sao_hecta" && (
          <button
            onClick={() => setShowDeductDialog(true)}
            className="flex items-center gap-2 w-full min-w-0 rounded-[20px] px-3.5 py-2.5 active:scale-[0.98] transition-transform overflow-hidden"
            style={{ backgroundColor: CN.surface }}
          >
            <IcoCart className="w-4 h-4 shrink-0" style={{ color: CN.accent }} />
            <span className="text-xs font-bold truncate min-w-0" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>{t("deduct_btn")}</span>
            <span className="ml-auto shrink-0 flex items-center gap-1">
              {selectedDeductIds.size > 0
                ? <span className="text-xs font-extrabold tabular-nums" style={{ color: CN.accent }}>-{advancesTotal.toLocaleString("vi-VN")} đ</span>
                : advanceItems.length > 0
                  ? <span className="text-[11px] font-extrabold px-2 py-0.5 rounded-full whitespace-nowrap" style={{ backgroundColor: CN.accentSoft, color: CN.accent }}>{advanceItems.length} {t("adv_count_found")}</span>
                  : <span className="text-xs" style={{ color: CN.tertiary }}>{t("no_advances")}</span>
              }
              <ChevronRight className="w-4 h-4" style={{ color: CN.tertiary }} />
            </span>
          </button>
          )}
        </div>
      </div>

      {/* History Dialog */}
      <AnimatePresence>
        {showHistoryDialog && (
          <>
            <motion.div
              initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }}
              onClick={() => setShowHistoryDialog(false)}
              className="fixed inset-0 z-40"
              style={{ backgroundColor: "rgba(21,23,28,0.4)", backdropFilter: "blur(4px)" }}
            />
            <motion.div
              initial={{ y: "100%" }} animate={{ y: 0 }} exit={{ y: "100%" }}
              transition={{ type: "spring", damping: 28, stiffness: 320 }}
              className="fixed bottom-0 left-1/2 -translate-x-1/2 w-full max-w-md rounded-t-[30px] z-50 p-5 pb-9 max-h-[85vh] flex flex-col"
              style={{ backgroundColor: CN.surface, fontFamily: CN.fontBody }}
            >
              <div className="flex justify-center pb-3 shrink-0">
                <div className="w-10 h-1.5 rounded-full" style={{ backgroundColor: CN.well }} />
              </div>
              <div className="flex justify-between items-center gap-3 mb-4 shrink-0">
                <div className="flex items-center gap-2.5 min-w-0">
                  <span
                    className="w-8 h-8 rounded-full flex items-center justify-center shrink-0"
                    style={{ backgroundColor: CN.well, color: CN.ink }}
                  >
                    <IconLich className="w-4 h-4" />
                  </span>
                  <h3
                    className="font-extrabold text-[18.5px] tracking-[-0.015em] leading-tight truncate"
                    style={{ color: CN.ink, fontFamily: CN.fontRounded }}
                  >
                    {t("deducted_days_header")}
                  </h3>
                </div>
                <button
                  type="button"
                  onClick={() => setShowHistoryDialog(false)}
                  className="w-9 h-9 rounded-full flex items-center justify-center shrink-0 transition-transform active:scale-95 cursor-pointer"
                  style={{ backgroundColor: CN.well, color: CN.ink }}
                >
                  <X className="w-4 h-4" strokeWidth={2.4} />
                </button>
              </div>
              {deductedDayItems.length === 0 ? (
                <div
                  className="py-10 px-4 rounded-[24px] flex flex-col items-center justify-center text-center"
                  style={{ backgroundColor: CN.canvas }}
                >
                  <div
                    className="w-12 h-12 rounded-[16px] border-2 border-dashed flex items-center justify-center mb-2.5"
                    style={{ borderColor: CN.hairline, color: CN.tertiary }}
                  >
                    <IconLich className="w-6 h-6" />
                  </div>
                  <p className="text-[13.5px] font-semibold" style={{ color: CN.secondary, fontFamily: CN.fontRounded }}>
                    {t("no_day_deduct_items")}
                  </p>
                </div>
              ) : (
                <div className="space-y-2 max-h-[55vh] overflow-y-auto pr-0.5">
                  {deductedDayItems.map(item => {
                    const hasCustom = item.income < item.originalIncome;
                    return (
                      <div
                        key={item.key}
                        className="flex items-center justify-between gap-2.5 rounded-[20px] px-4 py-3.5"
                        style={{ backgroundColor: CN.canvas }}
                      >
                        <div className="flex items-center gap-2.5 min-w-0">
                          <span className="w-2 h-2 rounded-full shrink-0" style={{ backgroundColor: CN.accent }} />
                          <div className="min-w-0">
                            <p className="text-[14.5px] font-bold leading-tight tabular-nums" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                              {item.label}
                            </p>
                            <p className="text-[11.5px] font-medium mt-0.5" style={{ color: CN.secondary }}>
                              {item.isNgay ? (isCustomJob ? t("badge_lam_ngay") : t("badge_hai_ngay")) : (isCustomJob ? t("badge_lam_khoan") : t("badge_hai_khoan"))}
                            </p>
                            {hasCustom && (
                              <p className="text-[11px] font-medium tabular-nums mt-0.5" style={{ color: CN.tertiary }}>
                                {t("deducted_original")}: {item.originalIncome.toLocaleString("vi-VN")} đ
                              </p>
                            )}
                          </div>
                        </div>
                        <div className="text-right shrink-0">
                          <p className="text-[14.5px] font-extrabold tabular-nums" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                            -{item.income.toLocaleString("vi-VN")} đ
                          </p>
                          {hasCustom && (
                            <p className="text-[11px] font-semibold tabular-nums mt-0.5" style={{ color: CN.secondary }}>
                              {t("deducted_remaining")}: {(item.originalIncome - item.income).toLocaleString("vi-VN")} đ
                            </p>
                          )}
                        </div>
                      </div>
                    );
                  })}
                  <div
                    className="flex justify-between items-center gap-2 px-4 py-3.5 rounded-[22px] mt-2"
                    style={{ backgroundColor: CN.cardInkBg }}
                  >
                    <span className="text-[13px] font-semibold" style={{ color: CN.cardInkMuted, fontFamily: CN.fontRounded }}>
                      {t("total_deduct")} ({deductedDayItems.length} {t("days_unit")})
                    </span>
                    <span className="text-[16px] font-extrabold tabular-nums" style={{ color: CN.cardInkFg, fontFamily: CN.fontRounded }}>
                      -{dayDeductTotal.toLocaleString("vi-VN")} đ
                    </span>
                  </div>
                </div>
              )}
            </motion.div>
          </>
        )}
      </AnimatePresence>

      {/* Stats Dialog */}
      <AnimatePresence>
        {showStatsDialog && (
          <StatsDialog
            onClose={() => setShowStatsDialog(false)}
            workers={(workers as any[]) ?? []}
            gardenOwners={(gardenOwners as any[]) ?? []}
            price={price}
            t={t}
            jobType={jobType}
            ngayTotalIncome={ngayTotalIncome}
            ngayDays={ngayWorkedEntries.length}
            ngayOvertimeTotal={ngayOvertimeTotal}
            initialWorkerId={workerId}
            initialGardenOwnerId={gardenOwnerId}
          />
        )}
      </AnimatePresence>

      {/* Ranking Dialog */}
      <AnimatePresence>
        {showRankingDialog && (
          <>
            <motion.div initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }}
              onClick={() => setShowRankingDialog(false)} className="fixed inset-0 bg-black/40 z-40" />
            <motion.div
              initial={{ y: "100%" }} animate={{ y: 0 }} exit={{ y: "100%" }}
              transition={{ type: "spring", damping: 25, stiffness: 200 }}
              className="fixed bottom-0 left-1/2 -translate-x-1/2 w-full max-w-md bg-[var(--cn-surface)] rounded-t-[30px] z-50 p-5 pb-10 max-h-[85vh] flex flex-col"
            >
              <div className="flex justify-between items-center mb-3 shrink-0">
                <h3 className="font-bold text-lg text-gray-800 flex items-center gap-2">
                  <IcoTrophy className="w-5 h-5 text-amber-500" />
                  {t("ranking_title")}
                </h3>
                <button
                  onClick={() => setShowRankingDialog(false)}
                  className="w-9 h-9 rounded-full flex items-center justify-center"
                  style={{ backgroundColor: CN.well, color: CN.text }}
                >
                  <X className="w-4 h-4" />
                </button>
              </div>
              {!isCustomJob && (
                <div className="flex gap-2 mb-3 shrink-0">
                  {(["hai_ca_phe", "hai_tieu"] as const).map(jt => (
                    <button
                      key={jt}
                      onClick={() => setRankingJobFilter(jt)}
                      className="flex-1 px-3 py-2 rounded-full text-xs font-extrabold transition-colors"
                      style={rankingJobFilter === jt
                        ? { backgroundColor: CN.ink, color: CN.surface, fontFamily: CN.fontRounded }
                        : { backgroundColor: CN.well, color: CN.secondary, fontFamily: CN.fontRounded }}
                    >
                      {jt === "hai_ca_phe" ? t("ranking_job_ca_phe") : t("ranking_job_tieu")}
                    </button>
                  ))}
                </div>
              )}
              {rankingJobFilter !== "lam_cong" && (
                <div className="flex gap-2 mb-3 shrink-0 flex-wrap">
                  <button
                    onClick={() => setRankingOwnerId(null)}
                    className="px-3.5 py-1.5 rounded-full text-xs font-extrabold transition-colors"
                    style={rankingOwnerId === null
                      ? { backgroundColor: CN.ink, color: CN.surface, fontFamily: CN.fontRounded }
                      : { backgroundColor: CN.well, color: CN.secondary, fontFamily: CN.fontRounded }}
                  >
                    {t("ranking_all_owners")}
                  </button>
                  {(gardenOwners as any[])?.map((g: any) => (
                    <button
                      key={g.id}
                      onClick={() => setRankingOwnerId(g.id)}
                      className="px-3.5 py-1.5 rounded-full text-xs font-extrabold transition-colors"
                      style={rankingOwnerId === g.id
                        ? { backgroundColor: CN.ink, color: CN.surface, fontFamily: CN.fontRounded }
                        : { backgroundColor: CN.well, color: CN.secondary, fontFamily: CN.fontRounded }}
                    >
                      {g.name}
                    </button>
                  ))}
                </div>
              )}
              <div className="mb-3 shrink-0 space-y-2">
                <div
                  className="flex gap-1 p-1 rounded-full"
                  style={{ backgroundColor: CN.well }}
                >
                  <button
                    type="button"
                    onClick={() => setRankingDateFilter("today")}
                    className="flex-1 py-1.5 rounded-full text-xs font-extrabold transition-all"
                    style={rankingDateFilter === "today"
                      ? { backgroundColor: CN.surface, color: CN.ink, fontFamily: CN.fontRounded, boxShadow: "0 1px 2px rgba(0,0,0,0.06)" }
                      : { backgroundColor: "transparent", color: CN.secondary, fontFamily: CN.fontRounded }}
                  >
                    {t("nav_today")}
                  </button>
                  <button
                    type="button"
                    onClick={() => setRankingDateFilter("all")}
                    className="flex-1 py-1.5 rounded-full text-xs font-extrabold transition-all"
                    style={rankingDateFilter === "all"
                      ? { backgroundColor: CN.surface, color: CN.ink, fontFamily: CN.fontRounded, boxShadow: "0 1px 2px rgba(0,0,0,0.06)" }
                      : { backgroundColor: "transparent", color: CN.secondary, fontFamily: CN.fontRounded }}
                  >
                    {t("ranking_filter_all")}
                  </button>
                  <button
                    type="button"
                    onClick={() => setRankingDateFilter("custom")}
                    className="flex-1 py-1.5 px-2 rounded-full text-xs font-extrabold transition-all flex items-center justify-center gap-1"
                    style={rankingDateFilter === "custom"
                      ? { backgroundColor: CN.surface, color: CN.ink, fontFamily: CN.fontRounded, boxShadow: "0 1px 2px rgba(0,0,0,0.06)" }
                      : { backgroundColor: "transparent", color: CN.secondary, fontFamily: CN.fontRounded }}
                  >
                    <Calendar className="w-3.5 h-3.5 shrink-0" />
                    <span className="truncate">
                      {rankingDateFilter === "custom" && rankingCustomDate
                        ? format(parseISO(rankingCustomDate), "dd/MM/yy")
                        : t("ranking_filter_pick_date")}
                    </span>
                  </button>
                </div>
                {rankingDateFilter === "custom" && (
                  <button
                    type="button"
                    onClick={() => setShowRankingDatePicker(true)}
                    className="w-full flex items-center justify-between gap-2 px-4 py-2.5 rounded-[20px] active:scale-[0.985] transition-transform"
                    style={{ backgroundColor: CN.canvas }}
                  >
                    <span
                      className="text-xs font-bold flex items-center gap-1.5 shrink-0"
                      style={{ color: CN.secondary, fontFamily: CN.fontRounded }}
                    >
                      <Calendar className="w-3.5 h-3.5" style={{ color: CN.accent }} />
                      {t("ranking_filter_view_date")}
                    </span>
                    <span
                      className="text-sm font-extrabold tabular-nums flex items-center gap-1"
                      style={{ color: CN.ink, fontFamily: CN.fontRounded }}
                    >
                      {formatDisplayDate(rankingCustomDate)}
                      <ChevronRight className="w-3.5 h-3.5" style={{ color: CN.tertiary }} />
                    </span>
                  </button>
                )}
                <CornerNookDatePicker
                  open={showRankingDatePicker}
                  value={rankingCustomDate}
                  onChange={ymd => setRankingCustomDate(ymd)}
                  onClose={() => setShowRankingDatePicker(false)}
                />
              </div>
              <div className="flex-1 overflow-y-auto space-y-2.5">
                {rankingData.length === 0 ? (
                  <div className="py-10 text-center" style={{ color: CN.tertiary }}>
                    <IcoTrophy className="w-10 h-10 mx-auto mb-2 opacity-40" />
                    <p className="text-sm font-semibold">{t("ranking_no_data")}</p>
                  </div>
                ) : (() => {
                  const maxKg = Math.max(...rankingData.map(d => d.totalKg), 1);
                  return rankingData.map((item, idx) => {
                    const pct = Math.max(8, Math.round((item.totalKg / maxKg) * 100));
                    const isLeader = idx === 0;
                    return (
                      <div
                        key={item.workerId}
                        className="px-4 py-3.5 rounded-[24px] space-y-2"
                        style={{ backgroundColor: CN.well }}
                      >
                        <div className="flex items-center gap-3">
                          <span
                            className="w-7 h-7 rounded-full flex items-center justify-center text-xs font-black shrink-0 tabular-nums"
                            style={isLeader
                              ? { backgroundColor: CN.accent, color: CN.surface, fontFamily: CN.fontRounded }
                              : { backgroundColor: CN.surface, color: CN.ink, fontFamily: CN.fontRounded }}
                          >
                            {idx + 1}
                          </span>
                          <WorkerFabIcon active size={32} workerId={item.workerId} />
                          <div className="flex-1 min-w-0">
                            <p className="font-extrabold text-sm truncate" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>{item.workerName}</p>
                            <p className="text-xs font-semibold tabular-nums" style={{ color: CN.secondary }}>
                              {item.totalKg} {rankingJobFilter === "lam_cong" ? t("ranking_days_unit") : _isHoLike(calcType) ? _getHoLikeUnit(calcType, t) : calcType === "sao_hecta" ? t("sao_unit") : "kg"}
                            </p>
                          </div>
                          <div className="text-right shrink-0">
                            {item.income !== null && item.income > 0 ? (
                              <p className="font-black text-sm tabular-nums" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>{item.income.toLocaleString("vi-VN")} đ</p>
                            ) : (
                              <p className="text-xs italic" style={{ color: CN.tertiary }}>{t("ranking_no_price")}</p>
                            )}
                          </div>
                        </div>
                        <div className="h-2.5 w-full rounded-full overflow-hidden" style={{ backgroundColor: CN.surface }}>
                          <div
                            className="h-full rounded-full transition-all duration-500"
                            style={{
                              width: `${pct}%`,
                              backgroundColor: isLeader ? CN.accent : CN.ink,
                            }}
                          />
                        </div>
                      </div>
                    );
                  });
                })()}
              </div>
            </motion.div>
          </>
        )}
      </AnimatePresence>

      {/* Reconcile Dialog */}
      <AnimatePresence>
        {showReconcileDialog && (
          <>
            <motion.div
              initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }}
              onClick={() => setShowReconcileDialog(false)}
              className="fixed inset-0 z-40"
              style={{ backgroundColor: "rgba(21,23,28,0.4)", backdropFilter: "blur(4px)" }}
            />
            <motion.div
              initial={{ y: "100%" }} animate={{ y: 0 }} exit={{ y: "100%" }}
              transition={{ type: "spring", damping: 28, stiffness: 320 }}
              className="fixed bottom-0 left-1/2 -translate-x-1/2 w-full max-w-md rounded-t-[30px] z-50 p-5 pb-9 max-h-[85vh] flex flex-col"
              style={{ backgroundColor: CN.surface, fontFamily: CN.fontBody }}
            >
              <div className="flex justify-center pb-3 shrink-0">
                <div className="w-10 h-1.5 rounded-full" style={{ backgroundColor: CN.well }} />
              </div>
              <div className="flex justify-between items-center gap-3 mb-3.5 shrink-0">
                <div className="flex items-center gap-2 min-w-0">
                  <span
                    className="w-8 h-8 rounded-full flex items-center justify-center shrink-0"
                    style={{ backgroundColor: CN.well, color: CN.ink }}
                  >
                    <IcoScale className="w-4 h-4" />
                  </span>
                  <h3
                    className="font-extrabold text-[18.5px] tracking-[-0.015em] leading-tight truncate"
                    style={{ color: CN.ink, fontFamily: CN.fontRounded }}
                  >
                    {t("reconcile_title")}
                  </h3>
                  <button
                    type="button"
                    onClick={() => setShowAudioSettings(p => !p)}
                    aria-pressed={showAudioSettings}
                    aria-label={t("audio_settings_title")}
                    title={t("audio_settings_title")}
                    className="relative w-8 h-8 rounded-full flex items-center justify-center shrink-0 transition-all active:scale-95 cursor-pointer"
                    style={{
                      backgroundColor: showAudioSettings ? CN.ink : CN.well,
                      color: showAudioSettings ? CN.inkInverse : CN.ink,
                    }}
                  >
                    <IcoSliders className="w-4 h-4" />
                    {!showAudioSettings && speechRate !== SPEECH_RATE_DEFAULT && (
                      <span
                        className="absolute top-0.5 right-0.5 w-2 h-2 rounded-full"
                        style={{ backgroundColor: CN.accent, boxShadow: `0 0 0 1.5px ${CN.surface}` }}
                      />
                    )}
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      stopReconcileReading();
                      setShowAudioSettings(false);
                      setShowReconcileQrCode(false);
                      setShowReconcileQrScan(true);
                    }}
                    aria-label={t("reconcile_qr_scan_btn")}
                    title={t("reconcile_qr_scan_btn")}
                    className="w-8 h-8 rounded-full flex items-center justify-center shrink-0 transition-all active:scale-95 cursor-pointer"
                    style={{
                      backgroundColor: CN.accentSoft,
                      color: CN.accent,
                    }}
                  >
                    <ScanLine className="w-4 h-4" strokeWidth={2.3} />
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      stopReconcileReading();
                      setShowAudioSettings(false);
                      setShowReconcileQrScan(false);
                      setShowReconcileQrCode(true);
                    }}
                    aria-label={t("reconcile_qr_code_btn")}
                    title={t("reconcile_qr_code_btn")}
                    className="w-8 h-8 rounded-full flex items-center justify-center shrink-0 transition-all active:scale-95 cursor-pointer"
                    style={{
                      backgroundColor: CN.well,
                      color: CN.ink,
                    }}
                  >
                    <QrCode className="w-4 h-4" strokeWidth={2.2} />
                  </button>
                </div>
                <button
                  type="button"
                  onClick={() => {
                    stopReconcileReading();
                    setShowReconcileDialog(false);
                  }}
                  className="w-9 h-9 rounded-full flex items-center justify-center shrink-0 transition-transform active:scale-95 cursor-pointer"
                  style={{ backgroundColor: CN.well, color: CN.ink }}
                >
                  <X className="w-4 h-4" strokeWidth={2.4} />
                </button>
              </div>

              {/* Audio Settings Panel */}
              <AnimatePresence initial={false}>
                {showAudioSettings && (
                  <motion.div
                    initial={{ height: 0, opacity: 0 }}
                    animate={{ height: "auto", opacity: 1 }}
                    exit={{ height: 0, opacity: 0 }}
                    transition={{ duration: 0.2 }}
                    className="overflow-hidden shrink-0"
                  >
                    <div
                      className="mb-3 rounded-[22px] px-4 py-3.5 space-y-3"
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
                          {formatSpeechRate(speechRate)}
                        </span>
                      </div>

                      <div className="flex items-center gap-1.5">
                        {[
                          { label: t("audio_speed_slow"), val: 0.7 },
                          { label: t("audio_speed_normal"), val: 1.0 },
                          { label: t("audio_speed_fast"), val: 1.3 },
                          { label: t("audio_speed_very_fast"), val: 1.7 },
                        ].map((preset) => {
                          const active = Math.abs(speechRate - preset.val) < 0.05;
                          return (
                            <button
                              key={preset.val}
                              type="button"
                              onClick={() => handleChangeSpeechRate(preset.val)}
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
                          value={speechRate}
                          onChange={(e) => handleChangeSpeechRate(parseFloat(e.target.value))}
                          className="w-full h-2 rounded-full cursor-pointer"
                          style={{ accentColor: CN.accent }}
                          aria-label={t("audio_speed_label")}
                        />
                      </div>

                      <div className="flex justify-end">
                        <button
                          type="button"
                          onClick={handleTestSpeechRate}
                          className="h-8 px-3.5 rounded-full inline-flex items-center gap-1.5 text-[11.5px] font-extrabold transition-transform active:scale-95 cursor-pointer"
                          style={{ backgroundColor: CN.accent, color: "#FFFFFF", fontFamily: CN.fontRounded }}
                        >
                          <IcoVolumeOn className="w-3.5 h-3.5" />
                          {t("audio_test_btn")}
                        </button>
                      </div>
                    </div>
                  </motion.div>
                )}
              </AnimatePresence>

              <div className="space-y-2 mb-3 shrink-0">
                {/* Owner picker */}
                <button
                  type="button"
                  onClick={() => { setShowReconcileOwnerPicker(p => !p); setShowReconcileWorkerPicker(false); }}
                  className="w-full flex items-center gap-3 px-3.5 py-2.5 rounded-[22px] transition-transform active:scale-[0.98] cursor-pointer"
                  style={{ backgroundColor: showReconcileOwnerPicker ? CN.well : CN.canvas }}
                >
                  <OwnerAvatarIcon size={34} onWell={showReconcileOwnerPicker} ownerId={reconcileOwnerId} />
                  <div className="flex-1 text-left min-w-0">
                    <p className="text-[11.5px] font-semibold" style={{ color: CN.secondary, fontFamily: CN.fontBody }}>
                      {t("garden_label")}
                    </p>
                    <p className="font-extrabold text-[14.5px] truncate leading-tight" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                      {reconcileOwnerId ? (gardenOwners as any[])?.find((g: any) => g.id === reconcileOwnerId)?.name ?? t("reconcile_pick_owner") : t("reconcile_pick_owner")}
                    </p>
                  </div>
                  <ChevronRight
                    className={cn("w-4 h-4 transition-transform shrink-0", showReconcileOwnerPicker && "rotate-90")}
                    style={{ color: CN.tertiary }}
                  />
                </button>
                <AnimatePresence>
                  {showReconcileOwnerPicker && (
                    <motion.div initial={{ height: 0, opacity: 0 }} animate={{ height: "auto", opacity: 1 }} exit={{ height: 0, opacity: 0 }} className="overflow-hidden">
                      <div className="space-y-1.5 py-1 max-h-40 overflow-y-auto">
                        {(gardenOwners as any[])?.map((g: any) => {
                          const active = reconcileOwnerId === g.id;
                          return (
                            <button
                              type="button"
                              key={g.id}
                              onClick={() => { setReconcileOwnerId(g.id); setShowReconcileOwnerPicker(false); }}
                              className="w-full flex items-center gap-2.5 text-left px-3 py-2 rounded-[16px] text-[13.5px] font-bold transition-colors cursor-pointer"
                              style={{
                                backgroundColor: active ? CN.ink : CN.canvas,
                                color: active ? CN.inkInverse : CN.ink,
                                fontFamily: CN.fontRounded,
                              }}
                            >
                              <OwnerAvatarIcon size={26} onWell={active} ownerId={g.id} />
                              <span className="flex-1 truncate">{g.name}</span>
                              {active && <Check className="w-4 h-4 shrink-0" strokeWidth={2.8} />}
                            </button>
                          );
                        })}
                      </div>
                    </motion.div>
                  )}
                </AnimatePresence>

                {/* Worker picker */}
                <button
                  type="button"
                  onClick={() => { setShowReconcileWorkerPicker(p => !p); setShowReconcileOwnerPicker(false); }}
                  className="w-full flex items-center gap-3 px-3.5 py-2.5 rounded-[22px] transition-transform active:scale-[0.98] cursor-pointer"
                  style={{ backgroundColor: showReconcileWorkerPicker ? CN.well : CN.canvas }}
                >
                  <WorkerAvatarIcon size={34} workerId={reconcileWorkerId} />
                  <div className="flex-1 text-left min-w-0">
                    <p className="text-[11.5px] font-semibold" style={{ color: CN.secondary, fontFamily: CN.fontBody }}>
                      {t("worker_picker")}
                    </p>
                    <p className="font-extrabold text-[14.5px] truncate leading-tight" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                      {reconcileWorkerId ? (workers as any[])?.find((w: any) => w.id === reconcileWorkerId)?.name ?? t("reconcile_pick_worker") : t("reconcile_pick_worker")}
                    </p>
                  </div>
                  <ChevronRight
                    className={cn("w-4 h-4 transition-transform shrink-0", showReconcileWorkerPicker && "rotate-90")}
                    style={{ color: CN.tertiary }}
                  />
                </button>
                <AnimatePresence>
                  {showReconcileWorkerPicker && (
                    <motion.div initial={{ height: 0, opacity: 0 }} animate={{ height: "auto", opacity: 1 }} exit={{ height: 0, opacity: 0 }} className="overflow-hidden">
                      <div className="space-y-1.5 py-1 max-h-40 overflow-y-auto">
                        {(workers as any[])?.map((w: any) => {
                          const active = reconcileWorkerId === w.id;
                          return (
                            <button
                              type="button"
                              key={w.id}
                              onClick={() => { setReconcileWorkerId(w.id); setShowReconcileWorkerPicker(false); }}
                              className="w-full flex items-center gap-2.5 text-left px-3 py-2 rounded-[16px] text-[13.5px] font-bold transition-colors cursor-pointer"
                              style={{
                                backgroundColor: active ? CN.ink : CN.canvas,
                                color: active ? CN.inkInverse : CN.ink,
                                fontFamily: CN.fontRounded,
                              }}
                            >
                              <WorkerAvatarIcon size={26} inverted={active} workerId={w.id} />
                              <span className="flex-1 truncate">{w.name}</span>
                              {active && <Check className="w-4 h-4 shrink-0" strokeWidth={2.8} />}
                            </button>
                          );
                        })}
                      </div>
                    </motion.div>
                  )}
                </AnimatePresence>
              </div>

              {/* Segmented mode pill */}
              <div className="flex rounded-full p-1 mb-3 shrink-0" style={{ backgroundColor: CN.canvas }}>
                <button
                  type="button"
                  onClick={() => setReconcileMode("columns")}
                  className="flex-1 py-2 rounded-full text-[12.5px] font-bold transition-colors cursor-pointer"
                  style={{
                    backgroundColor: reconcileMode === "columns" ? CN.ink : "transparent",
                    color: reconcileMode === "columns" ? CN.inkInverse : CN.secondary,
                    fontFamily: CN.fontRounded,
                  }}
                >
                  {t("reconcile_mode_cols")}
                </button>
                <button
                  type="button"
                  onClick={() => setReconcileMode("kg")}
                  className="flex-1 py-2 rounded-full text-[12.5px] font-bold transition-colors cursor-pointer"
                  style={{
                    backgroundColor: reconcileMode === "kg" ? CN.ink : "transparent",
                    color: reconcileMode === "kg" ? CN.inkInverse : CN.secondary,
                    fontFamily: CN.fontRounded,
                  }}
                >
                  {t("reconcile_mode_kg")}
                </button>
              </div>

              <div className="flex-1 overflow-y-auto px-1 py-1">
                {(!reconcileOwnerId || !reconcileWorkerId) ? (
                  <div
                    className="py-9 px-4 rounded-[24px] flex flex-col items-center justify-center text-center"
                    style={{ backgroundColor: CN.canvas }}
                  >
                    <div
                      className="w-12 h-12 rounded-[16px] border-2 border-dashed flex items-center justify-center mb-2.5"
                      style={{ borderColor: CN.hairline, color: CN.tertiary }}
                    >
                      <IcoScale className="w-6 h-6" />
                    </div>
                    <p className="text-[13.5px] font-semibold" style={{ color: CN.secondary, fontFamily: CN.fontRounded }}>
                      {t("reconcile_pick_hint")}
                    </p>
                  </div>
                ) : reconcileData.length === 0 ? (
                  <div
                    className="py-9 px-4 rounded-[24px] flex flex-col items-center justify-center text-center"
                    style={{ backgroundColor: CN.canvas }}
                  >
                    <div
                      className="w-12 h-12 rounded-[16px] border-2 border-dashed flex items-center justify-center mb-2.5"
                      style={{ borderColor: CN.hairline, color: CN.tertiary }}
                    >
                      <IcoScale className="w-6 h-6" />
                    </div>
                    <p className="text-[13.5px] font-semibold" style={{ color: CN.secondary, fontFamily: CN.fontRounded }}>
                      {t("reconcile_no_data")}
                    </p>
                  </div>
                ) : reconcileMode === "kg" ? (
                  <div className="space-y-2">
                    {reconcileData.map(r => {
                      const colSums = r.columns.map((col: number[]) => col.reduce((s: number, v: number) => s + (v || 0), 0));
                      const recBags = getRecordTotalBags(r);
                      const hasMultipleCols = colSums.length > 1;
                      const isReadingThis = readingRecordId === r.id;
                      return (
                        <div
                          key={r.id}
                          className="flex items-center justify-between gap-2 px-3.5 py-3 rounded-[20px] border-2 transition-all"
                          style={{
                            backgroundColor: CN.canvas,
                            borderColor: isReadingThis ? "var(--cn-reading)" : "transparent",
                            boxShadow: isReadingThis
                              ? "0 0 0 3px var(--cn-reading-glow), 0 6px 16px -6px var(--cn-reading-glow)"
                              : "none",
                          }}
                        >
                          <span className="text-[13.5px] font-bold tabular-nums shrink-0" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                            {format(parseISO(r.date), "dd/MM/yyyy")}
                          </span>
                          <div className="flex items-center gap-1.5 min-w-0 justify-end flex-wrap">
                            <span
                              className="font-extrabold text-[13.5px] text-right tabular-nums px-1.5 py-0.5 rounded-[8px] transition-colors"
                              style={{
                                color: activeSpeechToken === `${r.id}-kg-total` ? CN.accent : CN.ink,
                                backgroundColor: activeSpeechToken === `${r.id}-kg-total` ? CN.accentSoft : "transparent",
                                fontFamily: CN.fontRounded,
                              }}
                            >
                              {hasMultipleCols
                                ? colSums.map((s: number, i: number) => {
                                    const tokActive = activeSpeechToken === `${r.id}-kg-c${i}`;
                                    return (
                                      <span key={i}>
                                        {i > 0 && <span className="font-normal mx-1" style={{ color: CN.tertiary }}>|</span>}
                                        <span
                                          className={tokActive ? "px-1 py-0.5 rounded-[6px]" : undefined}
                                          style={tokActive ? { backgroundColor: CN.accentSoft, color: CN.accent } : undefined}
                                        >
                                          {s} kg
                                        </span>
                                      </span>
                                    );
                                  })
                                : <>{r.totalKg} kg</>}
                            </span>
                            {recBags > 0 && (
                              <span
                                className="text-[10.5px] font-extrabold px-2 py-0.5 rounded-full tabular-nums shrink-0"
                                style={{
                                  backgroundColor: activeSpeechToken === `${r.id}-bags` ? CN.accent : CN.accentSoft,
                                  color: activeSpeechToken === `${r.id}-bags` ? "#FFFFFF" : CN.accent,
                                  fontFamily: CN.fontRounded,
                                }}
                              >
                                {formatBagCount(recBags)} {t("bao_unit")}
                              </span>
                            )}
                            <button
                              type="button"
                              onClick={() => handleToggleReadDay(r, "kg")}
                              aria-label={isReadingThis ? t("read_stop_btn") : t("read_day_btn")}
                              title={isReadingThis ? t("read_stop_btn") : t("read_day_btn")}
                              className="h-7 w-7 rounded-full inline-flex items-center justify-center shrink-0 active:scale-95 transition-all cursor-pointer"
                              style={{
                                backgroundColor: isReadingThis ? CN.accent : CN.surface,
                                color: isReadingThis ? "#FFFFFF" : CN.ink,
                              }}
                            >
                              {isReadingThis ? (
                                <IcoStopSquare className="w-3 h-3" />
                              ) : (
                                <IcoVolumeOn className="w-3.5 h-3.5" />
                              )}
                            </button>
                          </div>
                        </div>
                      );
                    })}
                    <div
                      className="flex items-center justify-between gap-2 px-4 py-3.5 rounded-[22px] mt-1"
                      style={{ backgroundColor: CN.cardInkBg }}
                    >
                      <span className="text-[13.5px] font-semibold" style={{ color: CN.cardInkMuted, fontFamily: CN.fontRounded }}>
                        {t("reconcile_total")}
                      </span>
                      <span className="font-extrabold text-[16.5px] tabular-nums" style={{ color: CN.cardInkFg, fontFamily: CN.fontRounded }}>
                        {reconcileData.reduce((s, r) => s + r.totalKg, 0)} kg
                        {(() => {
                          const tb = reconcileData.reduce((s, r) => s + getRecordTotalBags(r), 0);
                          return tb > 0 ? <span className="ml-1.5" style={{ color: CN.accent }}>· {formatBagCount(tb)} {t("bao_unit")}</span> : null;
                        })()}
                      </span>
                    </div>
                  </div>
                ) : (
                  <div className="space-y-2.5">
                    {reconcileData.map(r => {
                      const dayKg = r.totalKg ?? r.columns.reduce(
                        (sum: number, col: number[]) =>
                          sum + col.reduce((s: number, v: number) => s + (v || 0), 0),
                        0
                      );
                      const recBags = getRecordTotalBags(r);
                      const isReadingThis = readingRecordId === r.id;
                      return (
                        <div
                          key={r.id}
                          className="rounded-[22px] overflow-hidden border-2 transition-all"
                          style={{
                            backgroundColor: CN.canvas,
                            borderColor: isReadingThis ? "var(--cn-reading)" : "transparent",
                            boxShadow: isReadingThis
                              ? "0 0 0 3px var(--cn-reading-glow), 0 6px 16px -6px var(--cn-reading-glow)"
                              : "none",
                          }}
                        >
                          <div className="px-4 py-2.5 flex items-center justify-between gap-2" style={{ borderBottom: `1px solid ${CN.hairline}` }}>
                            <span className="text-[13.5px] font-extrabold tabular-nums" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                              {format(parseISO(r.date), "dd/MM/yyyy")}
                            </span>
                            <div className="flex items-center gap-1.5 shrink-0">
                              <button
                                type="button"
                                onClick={() => handleToggleReadDay(r, "columns")}
                                aria-label={isReadingThis ? t("read_stop_btn") : t("read_day_btn")}
                                title={isReadingThis ? t("read_stop_btn") : t("read_day_btn")}
                                className="h-6 px-2.5 rounded-full inline-flex items-center justify-center gap-1 text-[10.5px] font-extrabold whitespace-nowrap active:scale-95 transition-all cursor-pointer"
                                style={{
                                  backgroundColor: isReadingThis ? CN.accent : CN.surface,
                                  color: isReadingThis ? "#FFFFFF" : CN.ink,
                                  fontFamily: CN.fontRounded,
                                }}
                              >
                                {isReadingThis ? (
                                  <IcoStopSquare className="w-2.5 h-2.5 shrink-0" />
                                ) : (
                                  <IcoVolumeOn className="w-3 h-3 shrink-0" />
                                )}
                                <span>{isReadingThis ? t("read_stop_btn") : t("read_day_btn")}</span>
                              </button>
                              {recBags > 0 && (
                                <span
                                  className="text-[11px] font-extrabold px-2 py-0.5 rounded-full tabular-nums transition-colors"
                                  style={{
                                    backgroundColor: activeSpeechToken === `${r.id}-bags` ? CN.accent : CN.accentSoft,
                                    color: activeSpeechToken === `${r.id}-bags` ? "#FFFFFF" : CN.accent,
                                    fontFamily: CN.fontRounded,
                                  }}
                                >
                                  {formatBagCount(recBags)} {t("bao_unit")}
                                </span>
                              )}
                            </div>
                          </div>
                          <div className="px-4 py-2.5 space-y-1.5">
                            {r.columns.map((col: number[], colIdx: number) => {
                              const cells = col.filter((v: number) => v != null && v !== 0);
                              const colSum = cells.reduce((s: number, v: number) => s + v, 0);
                              const colBag = normalizeBagValue((r as any).colBags?.[colIdx]);
                              const lblActive = activeSpeechToken === `${r.id}-c${colIdx}-lbl`;
                              const sumActive = activeSpeechToken === `${r.id}-c${colIdx}-sum`;
                              return (
                                <div key={colIdx} className="flex items-start gap-2">
                                  <span
                                    className="text-[12px] font-semibold w-14 shrink-0 pt-0.5 transition-colors"
                                    style={{ color: lblActive ? CN.accent : CN.secondary }}
                                  >
                                    {t("col_label")} {colIdx + 1}:
                                  </span>
                                  <span className="text-[13.5px] font-bold flex flex-wrap gap-x-1 gap-y-0.5 items-center tabular-nums" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                                    {cells.length > 0
                                      ? <>
                                          {cells.map((v: number, vi: number) => {
                                            const vActive = activeSpeechToken === `${r.id}-c${colIdx}-v${vi}`;
                                            return (
                                              <span key={vi} className="inline-flex items-center">
                                                {vi > 0 && <span className="font-normal mr-1" style={{ color: CN.tertiary }}>|</span>}
                                                <span
                                                  className="rounded-[6px] transition-colors"
                                                  style={vActive ? { backgroundColor: CN.accent, color: "#FFFFFF", padding: "0 4px" } : undefined}
                                                >
                                                  {v}
                                                </span>
                                              </span>
                                            );
                                          })}
                                          <span className="font-normal mx-0.5" style={{ color: CN.tertiary }}>=</span>
                                          <span
                                            className="font-extrabold rounded-[6px] transition-colors"
                                            style={sumActive
                                              ? { backgroundColor: CN.accent, color: "#FFFFFF", padding: "0 5px" }
                                              : { color: CN.accent }}
                                          >
                                            {colSum}
                                          </span>
                                        </>
                                      : <span className="font-normal" style={{ color: CN.tertiary }}>—</span>}
                                    {colBag > 0 && (
                                      <span
                                        className="ml-1 text-[10px] font-extrabold px-1.5 py-0.5 rounded-full tabular-nums"
                                        style={{ backgroundColor: CN.accentSoft, color: CN.accent, fontFamily: CN.fontRounded }}
                                      >
                                        {formatBagCount(colBag)} {t("bao_unit")}
                                      </span>
                                    )}
                                  </span>
                                </div>
                              );
                            })}
                          </div>
                          <div
                            className="px-4 py-2 flex items-center justify-end gap-1.5 transition-colors"
                            style={{ backgroundColor: activeSpeechToken === `${r.id}-day-total` ? CN.accentSoft : CN.well }}
                          >
                            <span className="text-[11.5px] font-semibold" style={{ color: activeSpeechToken === `${r.id}-day-total` ? CN.accent : CN.secondary }}>{t("reconcile_total")}:</span>
                            <span className="text-[13.5px] font-extrabold tabular-nums" style={{ color: activeSpeechToken === `${r.id}-day-total` ? CN.accent : CN.ink, fontFamily: CN.fontRounded }}>{dayKg} kg</span>
                          </div>
                        </div>
                      );
                    })}
                    {reconcileData.length > 0 && (
                      <div
                        className="flex items-center justify-between gap-2 px-4 py-3.5 rounded-[22px] mt-1"
                        style={{ backgroundColor: CN.cardInkBg }}
                      >
                        <span className="text-[13.5px] font-semibold" style={{ color: CN.cardInkMuted, fontFamily: CN.fontRounded }}>
                          {t("reconcile_total")}
                        </span>
                        <span className="font-extrabold text-[16.5px] tabular-nums" style={{ color: CN.cardInkFg, fontFamily: CN.fontRounded }}>
                          {reconcileData.reduce((s, r) => s + r.totalKg, 0)} kg
                          {(() => {
                            const tb = reconcileData.reduce((s, r) => s + getRecordTotalBags(r), 0);
                            return tb > 0 ? <span className="ml-1.5" style={{ color: CN.accent }}>· {formatBagCount(tb)} {t("bao_unit")}</span> : null;
                          })()}
                        </span>
                      </div>
                    )}
                  </div>
                )}
              </div>
            </motion.div>
          </>
        )}
      </AnimatePresence>

      {/* Reconcile QR Code & Scanner Modals */}
      <ReconcileQrCodeModal
        open={showReconcileDialog && showReconcileQrCode}
        onClose={() => setShowReconcileQrCode(false)}
        records={allDbRecords}
        workers={(workers as any[]) || []}
        gardenOwners={(gardenOwners as any[]) || []}
        jobType={jobType || "hai_ca_phe"}
        calcType={calcType ?? null}
        defaultOwnerId={reconcileOwnerId}
      />
      <ReconcileQrScannerModal
        open={showReconcileDialog && showReconcileQrScan}
        onClose={() => setShowReconcileQrScan(false)}
        records={allDbRecords}
        workers={(workers as any[]) || []}
        gardenOwners={(gardenOwners as any[]) || []}
        jobType={jobType || "hai_ca_phe"}
        calcType={calcType ?? null}
        defaultOwnerId={reconcileOwnerId}
      />

      {/* Deduct Dialog (HaiKhoan) */}
      <DeductAdvanceSheet
        open={showDeductDialog}
        onClose={() => setShowDeductDialog(false)}
        advanceItems={advanceItems}
        selectedDeductIds={selectedDeductIds}
        toggleDeductItem={toggleDeductItem}
        toggleAllDeduct={toggleAllDeduct}
        workerIdForShare={printWorkerId}
        advancesTotal={advancesTotal}
        t={t}
      />

      {/* Day Deduct Dialog */}
      <AnimatePresence>
        {showDayDeductDialog && (() => {
          type DayDialogItem = {
            key: string; label: string; dayName: string; isNgay: boolean;
            baseIncome: number; secIncome: number; overtimeIncome: number;
            hasSlots: boolean; secJobName?: string; overtimeHours: number; otRate: number;
          };
          const allDayItems: DayDialogItem[] = [
            ...(sortedRecords as any[]).map((r: any) => {
              const baseIncome = _getRecordDayIncome(r, calcType, price);
              const secJob = secJobByDate.get(r.date);
              const secKg = secJob ? calcSecondaryTotal(secJob.columns) : 0;
              const secIncome = secJob && secJob.price !== null ? secKg * (secJob.price ?? 0) * 1000 : 0;
              return { key: r.date, label: format(parseISO(r.date), "dd/MM/yyyy"), dayName: getDayName(parseISO(r.date), t), isNgay: false, baseIncome, secIncome, overtimeIncome: 0, hasSlots: false, secJobName: secJob?.name ?? undefined, overtimeHours: 0, otRate: 0 };
            }),
            ...ngayWorkedEntries.map(([date, entry]) => {
              const wc = entry.workerCount ?? 1;
              const daySalary = (entry as any).adminSalarySnapshot ?? adminSalary;
              const dayOtRate = (entry as any).overtimeRateSnapshot ?? overtimeRate;
              const slotsTotal = calcSlotsTotalIncome(date, wc, daySalary, dayOtRate);
              const hasSlots = slotsTotal > 0;
              const baseIncome = hasSlots ? slotsTotal : (entry.customHours !== undefined ? (daySalary / 8) * entry.customHours * 1000 * wc : daySalary * 1000 * wc);
              const overtimeIncome = !hasSlots && !entry.customHours ? (dayOtRate * (entry.overtimeHours ?? 0) * 1000 * wc) : 0;
              return { key: `ngay_${date}`, label: format(parseISO(date), "dd/MM/yyyy"), dayName: getDayName(parseISO(date), t), isNgay: true, baseIncome, secIncome: 0, overtimeIncome, hasSlots, overtimeHours: entry.overtimeHours ?? 0, otRate: dayOtRate };
            }),
          ].sort((a, b) => b.label.localeCompare(a.label));
          const toggleDayItem = (key: string) => {
            setDeductedDayKeys(prev => {
              const s = new Set(prev);
              if (s.has(key)) {
                s.delete(key);
                setDeductedSecondaryKeys(p => { const s2 = new Set(p); s2.delete(key); return s2; });
                setDeductedOvertimeKeys(p => { const s2 = new Set(p); s2.delete(key); return s2; });
              } else { s.add(key); }
              return s;
            });
          };
          const toggleSecondary = (e: React.MouseEvent, key: string) => { e.stopPropagation(); setDeductedSecondaryKeys(prev => { const s = new Set(prev); s.has(key) ? s.delete(key) : s.add(key); return s; }); };
          const toggleOt = (e: React.MouseEvent, key: string) => { e.stopPropagation(); setDeductedOvertimeKeys(prev => { const s = new Set(prev); s.has(key) ? s.delete(key) : s.add(key); return s; }); };
          const toggleAllDays = () => {
            if (deductedDayKeys.size === allDayItems.length) { setDeductedDayKeys(new Set()); setDeductedSecondaryKeys(new Set()); setDeductedOvertimeKeys(new Set()); setCustomDayAmounts({}); }
            else { setDeductedDayKeys(new Set(allDayItems.map(i => i.key))); }
          };
          const selectedDayTotal = allDayItems.reduce((sum, item) => {
            if (!deductedDayKeys.has(item.key)) return sum;
            const computedIncome = item.baseIncome + (deductedSecondaryKeys.has(item.key) ? item.secIncome : 0) + (deductedOvertimeKeys.has(item.key) ? item.overtimeIncome : 0);
            const customK = customDayAmounts[item.key];
            const effectiveIncome = customK !== undefined && customK.trim() !== "" && !isNaN(parseFloat(customK)) && parseFloat(customK) > 0
              ? Math.min(parseFloat(customK) * 1000, computedIncome) : computedIncome;
            return sum + effectiveIncome;
          }, 0);
          return (
            <>
              <motion.div
                initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }}
                onClick={() => setShowDayDeductDialog(false)}
                className="fixed inset-0 z-40"
                style={{ backgroundColor: "rgba(21,23,28,0.4)", backdropFilter: "blur(4px)" }}
              />
              <motion.div
                initial={{ y: "100%" }} animate={{ y: 0 }} exit={{ y: "100%" }}
                transition={{ type: "spring", damping: 28, stiffness: 320 }}
                className="fixed bottom-0 left-1/2 -translate-x-1/2 w-full max-w-md rounded-t-[30px] z-50 p-5 pb-9 max-h-[85vh] flex flex-col"
                style={{ backgroundColor: CN.surface, fontFamily: CN.fontBody }}
              >
                <div className="flex justify-center pb-3 shrink-0">
                  <div className="w-10 h-1.5 rounded-full" style={{ backgroundColor: CN.well }} />
                </div>
                <div className="flex justify-between items-center gap-3 mb-1 shrink-0">
                  <div className="flex items-center gap-2.5 min-w-0">
                    <span
                      className="w-8 h-8 rounded-full flex items-center justify-center shrink-0"
                      style={{ backgroundColor: CN.well, color: CN.ink }}
                    >
                      <IconLich className="w-4 h-4" />
                    </span>
                    <h3
                      className="font-extrabold text-[18.5px] tracking-[-0.015em] leading-tight truncate"
                      style={{ color: CN.ink, fontFamily: CN.fontRounded }}
                    >
                      {t("pick_day_deduct_title")}
                    </h3>
                  </div>
                  <button
                    type="button"
                    onClick={() => setShowDayDeductDialog(false)}
                    className="w-9 h-9 rounded-full flex items-center justify-center shrink-0 transition-transform active:scale-95 cursor-pointer"
                    style={{ backgroundColor: CN.well, color: CN.ink }}
                  >
                    <X className="w-4 h-4" strokeWidth={2.4} />
                  </button>
                </div>
                <p className="text-[13px] font-medium mb-4 pl-[42px] shrink-0" style={{ color: CN.secondary }}>
                  {t("pick_day_deduct_hint")}
                </p>

                {allDayItems.length === 0 ? (
                  <div
                    className="py-9 px-4 rounded-[24px] flex flex-col items-center justify-center text-center"
                    style={{ backgroundColor: CN.canvas }}
                  >
                    <div
                      className="w-12 h-12 rounded-[16px] border-2 border-dashed flex items-center justify-center mb-2.5"
                      style={{ borderColor: CN.hairline, color: CN.tertiary }}
                    >
                      <IconLich className="w-6 h-6" />
                    </div>
                    <p className="text-[13.5px] font-semibold" style={{ color: CN.secondary, fontFamily: CN.fontRounded }}>
                      {t("no_day_deduct_items")}
                    </p>
                  </div>
                ) : (
                  <>
                    {(() => {
                      const allChecked = deductedDayKeys.size === allDayItems.length;
                      return (
                        <button
                          type="button"
                          onClick={toggleAllDays}
                          className="w-full flex items-center justify-between gap-2.5 px-4 py-2.5 mb-2.5 rounded-[20px] transition-transform active:scale-[0.98] cursor-pointer shrink-0"
                          style={{ backgroundColor: CN.canvas }}
                        >
                          <span className="flex items-center gap-3 min-w-0">
                            <span
                              className="w-5 h-5 rounded-full flex items-center justify-center shrink-0 transition-colors"
                              style={
                                allChecked
                                  ? { backgroundColor: CN.ink, color: CN.inkInverse }
                                  : { backgroundColor: CN.surface, boxShadow: `inset 0 0 0 1.5px ${CN.hairline}` }
                              }
                            >
                              {allChecked && <Check className="w-3 h-3" strokeWidth={3} />}
                            </span>
                            <span className="text-[14px] font-bold truncate" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                              {allChecked ? t("deselect_all") : t("select_all")}
                            </span>
                          </span>
                          <span
                            className="text-[11.5px] font-bold px-2 py-0.5 rounded-full tabular-nums shrink-0"
                            style={{ backgroundColor: CN.surface, color: CN.secondary, fontFamily: CN.fontRounded }}
                          >
                            {deductedDayKeys.size}/{allDayItems.length}
                          </span>
                        </button>
                      );
                    })()}
                    <div className="space-y-2 max-h-64 overflow-y-auto pr-0.5">
                      {allDayItems.map(item => {
                        const checked = deductedDayKeys.has(item.key);
                        const secChecked = deductedSecondaryKeys.has(item.key);
                        const otChecked = deductedOvertimeKeys.has(item.key);
                        const displayInc = item.baseIncome + (secChecked ? item.secIncome : 0) + (otChecked ? item.overtimeIncome : 0);
                        const customK = customDayAmounts[item.key] ?? "";
                        const customAmtVnd = customK.trim() !== "" && !isNaN(parseFloat(customK)) ? parseFloat(customK) * 1000 : null;
                        const effectiveDeduct = customAmtVnd !== null ? Math.min(customAmtVnd, displayInc) : displayInc;
                        const remainingVnd = displayInc - effectiveDeduct;
                        return (
                          <div
                            key={item.key}
                            className="rounded-[22px] overflow-hidden transition-colors"
                            style={{ backgroundColor: checked ? CN.accentSoft : CN.canvas }}
                          >
                            <button
                              type="button"
                              onClick={() => toggleDayItem(item.key)}
                              className="w-full flex items-center gap-3 px-4 py-3.5 text-left active:scale-[0.98] transition-transform cursor-pointer"
                            >
                              <span
                                className="w-[22px] h-[22px] rounded-full flex items-center justify-center shrink-0 transition-colors"
                                style={
                                  checked
                                    ? { backgroundColor: CN.accent, color: "#FFFFFF" }
                                    : { backgroundColor: CN.surface, boxShadow: `inset 0 0 0 1.5px ${CN.hairline}` }
                                }
                              >
                                {checked && <Check className="w-3.5 h-3.5" strokeWidth={3} />}
                              </span>
                              <div className="flex-1 min-w-0">
                                <div className="flex items-center gap-1.5 flex-wrap">
                                  <p className="font-bold text-[14.5px] leading-tight tabular-nums" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                                    {item.label}
                                  </p>
                                  <span
                                    className="inline-flex items-center gap-1 text-[10.5px] font-bold px-2 py-0.5 rounded-full shrink-0"
                                    style={{
                                      backgroundColor: checked ? CN.surface : CN.well,
                                      color: checked ? CN.accent : CN.secondary,
                                      fontFamily: CN.fontRounded,
                                    }}
                                  >
                                    {item.isNgay ? <IconLich className="w-2.5 h-2.5 shrink-0" /> : <IconKhoan className="w-2.5 h-2.5 shrink-0" />}
                                    {item.isNgay ? (isCustomJob ? t("badge_lam_ngay") : t("badge_hai_ngay")) : (isCustomJob ? t("badge_lam_khoan") : t("badge_hai_khoan"))}
                                  </span>
                                </div>
                                <p className="text-[12px] font-medium capitalize mt-0.5" style={{ color: CN.secondary }}>
                                  {item.dayName}
                                </p>
                              </div>
                              <p
                                className="font-extrabold whitespace-nowrap text-[14.5px] shrink-0 tabular-nums"
                                style={{ color: checked ? CN.accent : CN.ink, fontFamily: CN.fontRounded }}
                              >
                                {displayInc.toLocaleString("vi-VN")} đ
                              </p>
                            </button>
                            {checked && (
                              <div className="px-3.5 pb-3 space-y-1.5">
                                {item.secIncome > 0 && (
                                  <button
                                    type="button"
                                    onClick={(e) => toggleSecondary(e, item.key)}
                                    className="w-full flex items-center gap-2 px-3 py-2 rounded-[14px] text-[12px] font-bold transition-transform active:scale-[0.98] cursor-pointer"
                                    style={{
                                      backgroundColor: secChecked ? CN.ink : CN.surface,
                                      color: secChecked ? CN.inkInverse : CN.secondary,
                                      fontFamily: CN.fontRounded,
                                    }}
                                  >
                                    <span
                                      className="w-4 h-4 rounded-full flex items-center justify-center shrink-0"
                                      style={
                                        secChecked
                                          ? { backgroundColor: CN.surface, color: CN.ink }
                                          : { backgroundColor: CN.well }
                                      }
                                    >
                                      {secChecked && <Check className="w-2.5 h-2.5" strokeWidth={3} />}
                                    </span>
                                    <span className="flex-1 text-left truncate">{t("secondary_job_label")}</span>
                                    <span className="tabular-nums">+{item.secIncome.toLocaleString("vi-VN")} đ</span>
                                  </button>
                                )}
                                {item.overtimeIncome > 0 && (
                                  <button
                                    type="button"
                                    onClick={(e) => toggleOt(e, item.key)}
                                    className="w-full flex items-center gap-2 px-3 py-2 rounded-[14px] text-[12px] font-bold transition-transform active:scale-[0.98] cursor-pointer"
                                    style={{
                                      backgroundColor: otChecked ? CN.ink : CN.surface,
                                      color: otChecked ? CN.inkInverse : CN.secondary,
                                      fontFamily: CN.fontRounded,
                                    }}
                                  >
                                    <span
                                      className="w-4 h-4 rounded-full flex items-center justify-center shrink-0"
                                      style={
                                        otChecked
                                          ? { backgroundColor: CN.surface, color: CN.ink }
                                          : { backgroundColor: CN.well }
                                      }
                                    >
                                      {otChecked && <Check className="w-2.5 h-2.5" strokeWidth={3} />}
                                    </span>
                                    <span className="flex-1 text-left truncate">{t("overtime_btn")} ({item.overtimeHours}h × {item.otRate}k)</span>
                                    <span className="tabular-nums">+{item.overtimeIncome.toLocaleString("vi-VN")} đ</span>
                                  </button>
                                )}
                                <button
                                  type="button"
                                  onClick={(e) => { e.stopPropagation(); setCustomAmountDialogKey(item.key); setTempCustomAmount(customK); }}
                                  className="w-full flex items-center justify-between gap-2 px-3 py-2 rounded-[14px] text-[12px] font-bold transition-transform active:scale-[0.98] cursor-pointer"
                                  style={{
                                    backgroundColor: customAmtVnd !== null ? CN.ink : CN.surface,
                                    color: customAmtVnd !== null ? CN.inkInverse : CN.secondary,
                                    fontFamily: CN.fontRounded,
                                  }}
                                >
                                  <span className="flex items-center gap-1.5 truncate">
                                    <Pencil className="w-3 h-3 shrink-0" />
                                    {customAmtVnd !== null ? `${t("custom_amount_taken_label")}: ${customK}k` : t("custom_amount_placeholder")}
                                  </span>
                                  {customAmtVnd !== null && (
                                    <span className="whitespace-nowrap tabular-nums opacity-85">
                                      {t("custom_amount_remaining")} {remainingVnd.toLocaleString("vi-VN")} đ
                                    </span>
                                  )}
                                </button>
                              </div>
                            )}
                          </div>
                        );
                      })}
                    </div>
                    <div
                      className="mt-4 rounded-[22px] px-4 py-3.5 flex items-center justify-between gap-2 shrink-0"
                      style={{ backgroundColor: CN.cardInkBg }}
                    >
                      <span className="text-[13px] font-semibold truncate" style={{ color: CN.cardInkMuted, fontFamily: CN.fontRounded }}>
                        {t("total_deduct")} ({deductedDayKeys.size} {t("days_unit")})
                      </span>
                      <span className="font-extrabold text-[18px] tabular-nums whitespace-nowrap" style={{ color: CN.cardInkFg, fontFamily: CN.fontRounded }}>
                        {selectedDayTotal.toLocaleString("vi-VN")} đ
                      </span>
                    </div>
                  </>
                )}
                <button
                  type="button"
                  onClick={() => setShowDayDeductDialog(false)}
                  className="w-full mt-3 h-12 rounded-full font-extrabold text-[15px] transition-transform active:scale-[0.97] shrink-0 cursor-pointer"
                  style={{ backgroundColor: CN.ink, color: CN.inkInverse, fontFamily: CN.fontRounded }}
                >
                  {t("confirm_deduct")}
                </button>
              </motion.div>

              {/* Custom amount popup */}
              <AnimatePresence>
                {customAmountDialogKey !== null && (() => {
                  const dialogItem = allDayItems.find(i => i.key === customAmountDialogKey);
                  if (!dialogItem) return null;
                  const secCheckedDialog = deductedSecondaryKeys.has(customAmountDialogKey);
                  const otCheckedDialog = deductedOvertimeKeys.has(customAmountDialogKey);
                  const maxInc = dialogItem.baseIncome + (secCheckedDialog ? dialogItem.secIncome : 0) + (otCheckedDialog ? dialogItem.overtimeIncome : 0);
                  const tempVnd = tempCustomAmount.trim() !== "" && !isNaN(parseFloat(tempCustomAmount)) ? parseFloat(tempCustomAmount) * 1000 : null;
                  const tempEffective = tempVnd !== null ? Math.min(tempVnd, maxInc) : maxInc;
                  const tempRemaining = maxInc - tempEffective;
                  return (
                    <>
                      <motion.div initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }}
                        onClick={() => setCustomAmountDialogKey(null)}
                        className="fixed inset-0 bg-black/50 z-[60]" />
                      <motion.div
                        initial={{ opacity: 0, scale: 0.92 }} animate={{ opacity: 1, scale: 1 }} exit={{ opacity: 0, scale: 0.92 }}
                        transition={{ type: "spring", damping: 22, stiffness: 280 }}
                        className="fixed inset-x-4 top-1/2 -translate-y-1/2 max-w-sm mx-auto bg-white rounded-3xl z-[70] p-6 shadow-2xl"
                      >
                        <div className="flex justify-between items-start mb-4">
                          <div>
                            <h4 className="font-bold text-gray-800 text-base">{t("custom_amount_dialog_title")}</h4>
                            <p className="text-xs text-gray-400 mt-0.5">{dialogItem.label} · {dialogItem.dayName}</p>
                          </div>
                          <button onClick={() => setCustomAmountDialogKey(null)} className="p-1.5 rounded-full hover:bg-gray-100">
                            <X className="w-4 h-4 text-gray-400" />
                          </button>
                        </div>

                        <div className="bg-[var(--cn-well)] rounded-[22px] p-3 mb-4 flex justify-between items-center">
                          <span className="text-xs text-sky-600 font-medium">{t("custom_amount_day_total")}</span>
                          <span className="font-bold text-sky-700">{maxInc.toLocaleString("vi-VN")} đ</span>
                        </div>

                        <div className="flex items-center gap-3 bg-gray-50 border border-gray-200 rounded-2xl px-4 py-3 mb-3 focus-within:border-sky-400 transition-colors">
                          <span className="text-sm text-gray-500 shrink-0">{t("custom_amount_taken_label")}</span>
                          <input
                            type="number"
                            inputMode="decimal"
                            autoFocus
                            placeholder={(maxInc / 1000).toFixed(1)}
                            value={tempCustomAmount}
                            onChange={e => setTempCustomAmount(e.target.value)}
                            className="flex-1 min-w-0 text-xl font-bold text-sky-700 bg-transparent outline-none text-center"
                          />
                          <span className="text-sm font-semibold text-gray-500 shrink-0">k</span>
                        </div>

                        {tempVnd !== null && (
                          <div className="flex justify-between items-center bg-emerald-50 rounded-2xl px-4 py-2.5 mb-4">
                            <span className="text-xs text-emerald-600 font-medium">{t("custom_amount_remaining_label")}</span>
                            <span className="font-bold text-emerald-700">{tempRemaining.toLocaleString("vi-VN")} đ</span>
                          </div>
                        )}

                        <div className="flex gap-3">
                          {customDayAmounts[customAmountDialogKey] && (
                            <button
                              onClick={() => { setCustomDayAmounts(prev => { const n = { ...prev }; delete n[customAmountDialogKey!]; return n; }); setCustomAmountDialogKey(null); }}
                              className="flex-1 h-11 rounded-2xl border border-gray-200 text-sm font-semibold text-gray-500 hover:bg-gray-50 transition-colors"
                            >{t("delete_btn")}</button>
                          )}
                          <button
                            onClick={() => setCustomAmountDialogKey(null)}
                            className="flex-1 h-11 rounded-2xl border border-gray-200 text-sm font-semibold text-gray-500 hover:bg-gray-50 transition-colors"
                          >{t("cancel_btn")}</button>
                          <button
                            onClick={() => { setCustomDayAmounts(prev => ({ ...prev, [customAmountDialogKey!]: tempCustomAmount })); setCustomAmountDialogKey(null); }}
                            className="flex-[2] h-11 bg-[var(--cn-ink)] hover:opacity-90 text-[var(--cn-surface)] rounded-full text-sm font-bold transition-colors"
                          >{t("confirm_btn")}</button>
                        </div>
                      </motion.div>
                    </>
                  );
                })()}
              </AnimatePresence>
            </>
          );
        })()}
      </AnimatePresence>

      {/* Per-day records */}
      <div className="space-y-2.5">
        <p className="text-[13px] font-bold px-1" style={{ color: CN.secondary, fontFamily: CN.fontRounded }}>
          {t("day_detail")}
        </p>
        {sortedRecords.map((record: any) => {
          const dateObj = parseISO(record.date);
          const dateStr = record.date;
          const isExpanded = expandedId === dateStr;
          const ct = isCustomJob && record.jobType ? _getCalcTypeForJob(record.jobType) : undefined;
          const khoanExtra = (ct === "sao_hecta" || _isHoLike(ct)) && record.jobType && record.workerId && record.gardenOwnerId
            ? _loadKhoanExtra(record.jobType, record.workerId, record.gardenOwnerId, record.date, ct) : {} as _KhoanExtra;
          const dayPrice = getRecordPrice(record, price);
          const coopPartnerIds = getRecordPartnerIds(record);
          const coopCount = getRecordCoopCount(record);
          const coopPartnerNames = coopPartnerIds
            .map(id => (workers as any[])?.find((w: any) => w.id === id)?.name)
            .filter(Boolean) as string[];
          const grossKgDayIncome = (ct === "sao_hecta" || _isHoLike(ct)) ? 0 : record.totalKg * dayPrice * 1000;
          const dayIncome = (ct === "sao_hecta" || _isHoLike(ct))
            ? _calcKhoanIncome(khoanExtra, ct, price)
            : Math.round(grossKgDayIncome / coopCount);
          const hoWC = _isHoLike(ct) ? ((khoanExtra as any).workerIds?.length || khoanExtra.workerCount || 1) : 1;
          const saoWC = ct === "sao_hecta" ? (khoanExtra.workerCount || 1) : 1;
          const secJob = secJobByDate.get(dateStr);
          const secKg = secJob ? calcSecondaryTotal(secJob.columns) : 0;
          const secDayIncome = secJob && secJob.price !== null ? secKg * (secJob.price ?? 0) * 1000 : 0;
          const totalDayIncome = dayIncome + secDayIncome;
          const hasSecSummary = Boolean(secJob && secKg > 0);

          return (
            <motion.div
              initial={{ opacity: 0, y: 10 }} animate={{ opacity: 1, y: 0 }}
              key={record.id}
              className="rounded-[26px] overflow-hidden"
              style={{ backgroundColor: CN.surface, fontFamily: CN.fontBody }}
            >
              <button
                type="button"
                onClick={() => setExpandedId(isExpanded ? null : dateStr)}
                className="w-full px-4 py-3.5 flex justify-between items-center gap-3 text-left transition-transform active:scale-[0.99] cursor-pointer"
              >
                <div className="min-w-0 flex-1">
                  <div className="flex items-center gap-2 flex-wrap">
                    <p
                      className="font-extrabold text-[17.5px] leading-tight tabular-nums"
                      style={{ color: CN.ink, fontFamily: CN.fontRounded }}
                    >
                      {format(dateObj, "dd/MM/yyyy")}
                    </p>
                    <span
                      className="inline-flex items-center gap-1 text-[10.5px] font-bold px-2.5 py-0.5 rounded-full shrink-0"
                      style={{ backgroundColor: CN.well, color: CN.ink, fontFamily: CN.fontRounded }}
                    >
                      <IconKhoan className="w-2.5 h-2.5 shrink-0" />
                      {isCustomJob ? t("badge_lam_khoan") : t("badge_hai_khoan")}
                    </span>
                  </div>
                  <p className="text-[12.5px] font-medium capitalize mt-0.5" style={{ color: CN.secondary }}>
                    {getDayName(dateObj, t)}
                  </p>
                  {((isCustomJob && record.jobType) || (isCustomJob && ct) || secDayIncome > 0 || (isCustomJob && ct === "ho" && hoWC > 1) || coopCount > 1) && (
                    <div className="flex items-center gap-1.5 flex-wrap mt-1.5">
                      {coopCount > 1 && (
                        <span
                          className="text-[10.5px] font-extrabold px-2 py-0.5 rounded-full inline-flex items-center gap-1"
                          style={{ backgroundColor: CN.accentSoft, color: CN.accent, fontFamily: CN.fontRounded }}
                        >
                          <IcoHopTac className="w-3 h-3 shrink-0" />
                          <span>{t("coop_badge")}{coopPartnerNames.length > 0 ? `: ${coopPartnerNames.join(", ")}` : ""} (÷{coopCount})</span>
                        </span>
                      )}
                      {isCustomJob && record.jobType && (
                        <span
                          className="text-[10.5px] font-bold px-2 py-0.5 rounded-full"
                          style={{ backgroundColor: CN.canvas, color: CN.text, fontFamily: CN.fontRounded }}
                        >
                          {getJobDisplayLabel(record.jobType)}
                        </span>
                      )}
                      {isCustomJob && ct && (() => {
                        const labelKey = ct === "ho" ? "calc_type_label_ho"
                          : ct === "sao_hecta" ? "calc_type_label_sao"
                          : ct === "bao" ? "calc_type_label_bao"
                          : ct === "san_luong_kg" ? "calc_type_label_sl_kg"
                          : "calc_type_label_kg";
                        return (
                          <span
                            className="text-[10.5px] font-bold px-2 py-0.5 rounded-full"
                            style={{ backgroundColor: CN.canvas, color: CN.secondary, fontFamily: CN.fontRounded }}
                          >
                            {t(labelKey)}
                          </span>
                        );
                      })()}
                      {(() => {
                        if (!isCustomJob || !record.jobType || ct !== "ho" || hoWC <= 1) return null;
                        const session = _loadHoSession(record.jobType, record.date, ct);
                        const allIds = session.workerIds ?? [];
                        const groupNames = allIds
                          .map(id => (workers as any[])?.find((w: any) => w.id === id)?.name)
                          .filter(Boolean) as string[];
                        if (groupNames.length === 0) return null;
                        return (<>
                          {groupNames.map(name => (
                            <span
                              key={name}
                              className="text-[10.5px] font-bold px-2 py-0.5 rounded-full flex items-center gap-0.5"
                              style={{ backgroundColor: CN.canvas, color: CN.secondary, fontFamily: CN.fontRounded }}
                            >
                              <IconNguoi className="w-2.5 h-2.5 shrink-0" />
                              {name}
                            </span>
                          ))}
                        </>);
                      })()}
                      {secDayIncome > 0 && (
                        <span
                          className="text-[10.5px] font-bold px-2 py-0.5 rounded-full flex items-center gap-1 tabular-nums"
                          style={{ backgroundColor: CN.well, color: CN.ink, fontFamily: CN.fontRounded }}
                        >
                          <Layers className="w-2.5 h-2.5" />
                          {secKg} kg · +{secDayIncome.toLocaleString("vi-VN")} đ
                        </span>
                      )}
                    </div>
                  )}
                </div>
                <div className="flex items-center gap-2.5 shrink-0">
                  <div className="text-right">
                    {ct === "sao_hecta" ? (<>
                      <p className="text-[22px] font-extrabold leading-none tabular-nums" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                        {khoanExtra.areaValue ?? record.totalKg}
                      </p>
                      <p className="text-[11.5px] font-medium mt-0.5" style={{ color: CN.secondary }}>{t("sao_unit")}</p>
                      {dayIncome > 0 && (
                        <p className="text-[13.5px] font-extrabold whitespace-nowrap tabular-nums mt-0.5" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                          {Math.round(dayIncome).toLocaleString("vi-VN")} đ
                        </p>
                      )}
                      {saoWC > 1 && dayIncome > 0 && (
                        <p className="text-[10.5px] font-medium whitespace-nowrap tabular-nums" style={{ color: CN.tertiary }}>
                          {t("tong_label")}: {Math.round(dayIncome * saoWC).toLocaleString("vi-VN")} đ
                        </p>
                      )}
                    </>) : (ct === "ho" || ct === "bao" || ct === "san_luong_kg") ? (<>
                      <p className="text-[22px] font-extrabold leading-none tabular-nums" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                        {khoanExtra.holeCount ?? record.totalKg}
                      </p>
                      <p className="text-[11.5px] font-medium mt-0.5" style={{ color: CN.secondary }}>{_getHoLikeUnit(ct, t)}</p>
                      {hoWC > 1 && (
                        <p className="text-[10.5px] font-bold whitespace-nowrap" style={{ color: CN.secondary, fontFamily: CN.fontRounded }}>
                          {hoWC} {t("n_workers_unit")}
                        </p>
                      )}
                      {dayIncome > 0 && (
                        <p className="text-[13.5px] font-extrabold whitespace-nowrap tabular-nums mt-0.5" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                          {Math.round(dayIncome).toLocaleString("vi-VN")} đ
                        </p>
                      )}
                      {hoWC > 1 && dayIncome > 0 && (
                        <p className="text-[10.5px] font-medium whitespace-nowrap tabular-nums" style={{ color: CN.tertiary }}>
                          {t("tong_label")}: {Math.round(dayIncome * hoWC).toLocaleString("vi-VN")} đ
                        </p>
                      )}
                    </>) : (<>
                      <div className="flex items-baseline justify-end gap-1">
                        <p className="text-[22px] font-extrabold leading-none tabular-nums" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                          {record.totalKg}
                        </p>
                        <p className="text-[11.5px] font-semibold" style={{ color: CN.secondary }}>kg</p>
                      </div>
                      {getRecordTotalBags(record) > 0 && (
                        <span
                          className="inline-block text-[10.5px] font-extrabold px-2 py-0.5 rounded-full tabular-nums mt-1"
                          style={{ backgroundColor: CN.accentSoft, color: CN.accent, fontFamily: CN.fontRounded }}
                        >
                          {formatBagCount(getRecordTotalBags(record))} {t("bao_unit")}
                        </span>
                      )}
                      {dayIncome > 0 && (
                        <p className="text-[13.5px] font-extrabold whitespace-nowrap tabular-nums mt-1" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                          {Math.round(dayIncome).toLocaleString("vi-VN")} đ
                        </p>
                      )}
                      {coopCount > 1 && grossKgDayIncome > 0 && (
                        <p className="text-[10.5px] font-medium whitespace-nowrap tabular-nums" style={{ color: CN.tertiary }}>
                          {t("coop_gross_label")}: {Math.round(grossKgDayIncome).toLocaleString("vi-VN")} đ
                        </p>
                      )}
                    </>)}
                    {secDayIncome > 0 && (
                      <p className="text-[10.5px] font-bold whitespace-nowrap tabular-nums" style={{ color: CN.secondary, fontFamily: CN.fontRounded }}>
                        +{secDayIncome.toLocaleString("vi-VN")} đ
                      </p>
                    )}
                  </div>
                  <ChevronDown
                    className={cn("w-4 h-4 transition-transform shrink-0", isExpanded && "rotate-180")}
                    style={{ color: CN.tertiary }}
                  />
                </div>
              </button>

              <AnimatePresence>
                {isExpanded && (
                  <motion.div
                    initial={{ height: 0, opacity: 0 }} animate={{ height: "auto", opacity: 1 }} exit={{ height: 0, opacity: 0 }}
                    className="overflow-hidden"
                  >
                    <div className="px-3.5 pb-3.5 pt-1">
                      {ct === "sao_hecta" ? (
                        <div className="space-y-1.5">
                          <div className="flex justify-between items-center rounded-[16px] px-3.5 py-2.5" style={{ backgroundColor: CN.canvas }}>
                            <span className="font-medium text-[13.5px]" style={{ color: CN.secondary }}>{t("sao_area_label")}</span>
                            <span className="font-extrabold text-[14px] tabular-nums" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                              {khoanExtra.areaValue ?? 0} {t("sao_unit")}
                            </span>
                          </div>
                          <div className="flex justify-between items-center rounded-[16px] px-3.5 py-2.5" style={{ backgroundColor: CN.canvas }}>
                            <span className="font-medium text-[13.5px]" style={{ color: CN.secondary }}>{t("don_gia_label")}</span>
                            <span className="font-extrabold text-[14px] tabular-nums" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                              {khoanExtra.pricePerArea ?? price}k/{t("sao_unit")}
                            </span>
                          </div>
                          <div className="flex justify-between items-center rounded-[16px] px-3.5 py-2.5" style={{ backgroundColor: CN.canvas }}>
                            <span className="font-medium text-[13.5px]" style={{ color: CN.secondary }}>{t("so_nguoi_label")}</span>
                            <span className="font-extrabold text-[14px] tabular-nums" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                              {khoanExtra.workerCount ?? 1} {t("worker_unit_person")}
                            </span>
                          </div>
                          <div className="flex justify-between items-center rounded-[16px] px-3.5 py-2.5" style={{ backgroundColor: CN.canvas }}>
                            <span className="font-medium text-[13.5px]" style={{ color: CN.secondary }}>{t("tong_label")}</span>
                            <span className="font-extrabold text-[14px] tabular-nums" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                              {((khoanExtra.pricePerArea ?? price) * 1000).toLocaleString("vi-VN")} đ
                            </span>
                          </div>
                          <div className="flex justify-between items-center rounded-[18px] px-4 py-3 mt-1" style={{ backgroundColor: CN.cardInkBg }}>
                            <span className="font-semibold text-[13px]" style={{ color: CN.cardInkMuted, fontFamily: CN.fontRounded }}>{t("per_person_label")}</span>
                            <span className="font-extrabold text-[15.5px] tabular-nums" style={{ color: CN.cardInkFg, fontFamily: CN.fontRounded }}>
                              {dayIncome.toLocaleString("vi-VN")} đ
                            </span>
                          </div>
                        </div>
                      ) : (ct === "ho" || ct === "bao" || ct === "san_luong_kg") ? (
                        (() => {
                          const hoWC = (khoanExtra as any).workerIds?.length || khoanExtra.workerCount || 1;
                          const grossDay = hoWC > 1 ? dayIncome * hoWC : null;
                          const hoUnit = _getHoLikeUnit(ct, t);
                          const countLabel = ct === "bao" ? t("bao_count_label") : ct === "san_luong_kg" ? t("sl_kg_count_label") : t("ho_count_label");
                          const priceLabel = ct === "bao" ? t("bao_price_label") : ct === "san_luong_kg" ? t("sl_kg_price_label") : t("gia_ho_label");
                          return (
                            <div className="space-y-1.5">
                              <div className="flex justify-between items-center rounded-[16px] px-3.5 py-2.5" style={{ backgroundColor: CN.canvas }}>
                                <span className="font-medium text-[13.5px]" style={{ color: CN.secondary }}>{countLabel}</span>
                                <span className="font-extrabold text-[14px] tabular-nums" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                                  {khoanExtra.holeCount ?? 0} {hoUnit}
                                </span>
                              </div>
                              <div className="flex justify-between items-center rounded-[16px] px-3.5 py-2.5" style={{ backgroundColor: CN.canvas }}>
                                <span className="font-medium text-[13.5px]" style={{ color: CN.secondary }}>{priceLabel}</span>
                                <span className="font-extrabold text-[14px] tabular-nums" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                                  {khoanExtra.pricePerHole ?? 0}k/{hoUnit}
                                </span>
                              </div>
                              {hoWC > 1 && (
                                <div className="flex justify-between items-center rounded-[16px] px-3.5 py-2.5" style={{ backgroundColor: CN.canvas }}>
                                  <span className="font-medium text-[13.5px]" style={{ color: CN.secondary }}>{t("so_nguoi_label")}</span>
                                  <span className="font-extrabold text-[14px] tabular-nums" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                                    {hoWC} {t("worker_unit_person")}
                                  </span>
                                </div>
                              )}
                              {grossDay !== null && (
                                <div className="flex justify-between items-center rounded-[16px] px-3.5 py-2.5" style={{ backgroundColor: CN.canvas }}>
                                  <span className="font-medium text-[13.5px]" style={{ color: CN.secondary }}>{t("tong_label")}</span>
                                  <span className="font-extrabold text-[14px] tabular-nums" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                                    {Math.round(grossDay).toLocaleString("vi-VN")} đ
                                  </span>
                                </div>
                              )}
                              <div className="flex justify-between items-center rounded-[18px] px-4 py-3 mt-1" style={{ backgroundColor: CN.cardInkBg }}>
                                <span className="font-semibold text-[13px]" style={{ color: CN.cardInkMuted, fontFamily: CN.fontRounded }}>
                                  {hoWC > 1 ? t("per_person_label") : t("day_income_label")}
                                </span>
                                <span className="font-extrabold text-[15.5px] tabular-nums" style={{ color: CN.cardInkFg, fontFamily: CN.fontRounded }}>
                                  {Math.round(dayIncome).toLocaleString("vi-VN")} đ
                                </span>
                              </div>
                            </div>
                          );
                        })()
                      ) : (
                        <div className="space-y-1.5">
                          <p className="text-[12.5px] font-bold px-1 mb-2" style={{ color: CN.secondary, fontFamily: CN.fontRounded }}>
                            {t("col_detail")}
                          </p>
                          {record.columns.map((col: number[], idx: number) => {
                            const colTotal = col.reduce((sum, val) => sum + (val || 0), 0);
                            const colBag = normalizeBagValue((record as any).colBags?.[idx]);
                            return (
                              <div
                                key={idx}
                                className="flex justify-between items-center rounded-[16px] px-3.5 py-2.5"
                                style={{ backgroundColor: CN.canvas }}
                              >
                                <span className="font-medium text-[13.5px]" style={{ color: CN.secondary }}>
                                  {t("col_label")} {idx + 1}
                                </span>
                                <div className="flex items-center gap-2">
                                  {colBag > 0 && (
                                    <span
                                      className="text-[11px] font-extrabold px-2 py-0.5 rounded-full tabular-nums"
                                      style={{ backgroundColor: CN.accentSoft, color: CN.accent, fontFamily: CN.fontRounded }}
                                    >
                                      {formatBagCount(colBag)} {t("bao_unit")}
                                    </span>
                                  )}
                                  <span
                                    className="font-extrabold text-[14px] tabular-nums"
                                    style={{ color: CN.ink, fontFamily: CN.fontRounded }}
                                  >
                                    {colTotal} kg
                                  </span>
                                </div>
                              </div>
                            );
                          })}
                          {dayPrice > 0 && (
                            <div
                              className="flex justify-between items-center rounded-[16px] px-3.5 py-2.5"
                              style={{ backgroundColor: CN.canvas }}
                            >
                              <span className="font-medium text-[13.5px]" style={{ color: CN.secondary }}>
                                {t("don_gia_label")}
                              </span>
                              <span
                                className="font-extrabold text-[14px] tabular-nums"
                                style={{ color: CN.ink, fontFamily: CN.fontRounded }}
                              >
                                {record.totalKg} kg × {dayPrice}k/kg
                              </span>
                            </div>
                          )}
                          {coopCount > 1 && (
                            <div
                              className="flex justify-between items-center gap-2 rounded-[16px] px-3.5 py-2.5"
                              style={{ backgroundColor: CN.accentSoft }}
                            >
                              <span
                                className="font-bold text-[12.5px] flex items-center gap-1.5 min-w-0"
                                style={{ color: CN.accent, fontFamily: CN.fontRounded }}
                              >
                                <IcoHopTac className="w-3.5 h-3.5 shrink-0" />
                                <span className="truncate">{t("coop_with_label")} {coopPartnerNames.join(", ")}</span>
                              </span>
                              <span
                                className="font-extrabold text-[12.5px] tabular-nums shrink-0"
                                style={{ color: CN.accent, fontFamily: CN.fontRounded }}
                              >
                                {Math.round(grossKgDayIncome).toLocaleString("vi-VN")} đ ÷ {coopCount}
                              </span>
                            </div>
                          )}
                          <div
                            className="flex justify-between items-center rounded-[18px] px-4 py-3 mt-1"
                            style={{ backgroundColor: hasSecSummary ? CN.well : CN.cardInkBg }}
                          >
                            <span
                              className="font-semibold text-[13px]"
                              style={{ color: hasSecSummary ? CN.secondary : CN.cardInkMuted, fontFamily: CN.fontRounded }}
                            >
                              {coopCount > 1 ? t("per_person_label") : t("day_income_label")}
                            </span>
                            <span
                              className="font-extrabold text-[15.5px] tabular-nums"
                              style={{ color: hasSecSummary ? CN.ink : CN.cardInkFg, fontFamily: CN.fontRounded }}
                            >
                              {dayIncome.toLocaleString("vi-VN")} đ
                            </span>
                          </div>
                          {secJob && secKg > 0 && (
                            <>
                              <div
                                className="flex justify-between items-center rounded-[16px] px-3.5 py-2.5"
                                style={{ backgroundColor: CN.canvas }}
                              >
                                <span className="font-medium text-[13.5px] flex items-center gap-1.5" style={{ color: CN.secondary }}>
                                  <Layers className="w-3.5 h-3.5 shrink-0" />
                                  {secJob.name || t("secondary_job_label")}
                                </span>
                                <span
                                  className="text-[13.5px] font-extrabold tabular-nums"
                                  style={{ color: CN.ink, fontFamily: CN.fontRounded }}
                                >
                                  {secKg} kg{secJob.price !== null ? ` × ${secJob.price}k` : ""}
                                </span>
                              </div>
                              {secDayIncome > 0 && (
                                <div
                                  className="flex justify-between items-center rounded-[16px] px-3.5 py-2.5"
                                  style={{ backgroundColor: CN.canvas }}
                                >
                                  <span className="font-medium text-[13.5px]" style={{ color: CN.secondary }}>
                                    {t("secondary_job_income_label")}
                                  </span>
                                  <span
                                    className="font-extrabold text-[14px] tabular-nums"
                                    style={{ color: CN.ink, fontFamily: CN.fontRounded }}
                                  >
                                    +{secDayIncome.toLocaleString("vi-VN")} đ
                                  </span>
                                </div>
                              )}
                              <div
                                className="flex justify-between items-center rounded-[18px] px-4 py-3 mt-1"
                                style={{ backgroundColor: CN.cardInkBg }}
                              >
                                <span className="font-semibold text-[13px]" style={{ color: CN.cardInkMuted, fontFamily: CN.fontRounded }}>
                                  {t("day_income_label")} (+ {t("secondary_job_label")})
                                </span>
                                <span className="font-extrabold text-[15.5px] tabular-nums" style={{ color: CN.cardInkFg, fontFamily: CN.fontRounded }}>
                                  {totalDayIncome.toLocaleString("vi-VN")} đ
                                </span>
                              </div>
                            </>
                          )}
                        </div>
                      )}
                    </div>
                  </motion.div>
                )}
              </AnimatePresence>
            </motion.div>
          );
        })}

        {ngayWorkedEntries.map(([date, entry]) => {
          const dateObj = parseISO(date);
          const isExpanded = expandedId === `ngay_${date}`;
          const wc = entry.workerCount ?? 1;
          const daySalary = entry.adminSalarySnapshot ?? adminSalary;
          const dayOtRate = entry.overtimeRateSnapshot ?? overtimeRate;
          const slotsTotal = calcSlotsTotalIncome(date, wc, daySalary, dayOtRate);
          const dayIncome = slotsTotal > 0
            ? slotsTotal
            : calcDayIncome(daySalary, dayOtRate, entry.overtimeHours, entry.customHours) * wc;

          return (
            <motion.div
              initial={{ opacity: 0, y: 10 }} animate={{ opacity: 1, y: 0 }}
              key={`ngay_${date}`}
              className="rounded-[26px] overflow-hidden"
              style={{ backgroundColor: CN.surface, fontFamily: CN.fontBody }}
            >
              <button
                type="button"
                onClick={() => setExpandedId(isExpanded ? null : `ngay_${date}`)}
                className="w-full px-4 py-3.5 flex justify-between items-center gap-3 text-left transition-transform active:scale-[0.99] cursor-pointer"
              >
                <div className="min-w-0 flex-1">
                  <div className="flex items-center gap-2 flex-wrap">
                    <p
                      className="font-extrabold text-[17.5px] leading-tight tabular-nums"
                      style={{ color: CN.ink, fontFamily: CN.fontRounded }}
                    >
                      {format(dateObj, "dd/MM/yyyy")}
                    </p>
                    <span
                      className="inline-flex items-center gap-1 text-[10.5px] font-bold px-2.5 py-0.5 rounded-full shrink-0"
                      style={{ backgroundColor: CN.well, color: CN.ink, fontFamily: CN.fontRounded }}
                    >
                      <IconLich className="w-2.5 h-2.5 shrink-0" />
                      {isCustomJob ? t("badge_lam_ngay") : t("badge_hai_ngay")}
                    </span>
                  </div>
                  <p className="text-[12.5px] font-medium capitalize mt-0.5" style={{ color: CN.secondary }}>
                    {getDayName(dateObj, t)}
                  </p>
                </div>
                <div className="flex items-center gap-2.5 shrink-0">
                  <p
                    className="font-extrabold text-[14.5px] tabular-nums whitespace-nowrap"
                    style={{ color: CN.ink, fontFamily: CN.fontRounded }}
                  >
                    {dayIncome.toLocaleString("vi-VN")} đ
                  </p>
                  <ChevronDown
                    className={cn("w-4 h-4 transition-transform shrink-0", isExpanded && "rotate-180")}
                    style={{ color: CN.tertiary }}
                  />
                </div>
              </button>

              <AnimatePresence>
                {isExpanded && (
                  <motion.div
                    initial={{ height: 0, opacity: 0 }} animate={{ height: "auto", opacity: 1 }} exit={{ height: 0, opacity: 0 }}
                    className="overflow-hidden"
                  >
                    <div className="px-3.5 pb-3.5 pt-1 space-y-1.5">
                      {wc > 1 && (
                        <div
                          className="flex items-center gap-1.5 text-[12px] font-bold px-3 py-1.5 rounded-[14px] w-fit"
                          style={{ backgroundColor: CN.well, color: CN.ink, fontFamily: CN.fontRounded }}
                        >
                          <IconNguoi className="w-3.5 h-3.5" />
                          {wc} {t("n_workers_unit")}
                        </div>
                      )}
                      <div className="flex justify-between items-center rounded-[16px] px-3.5 py-2.5" style={{ backgroundColor: CN.canvas }}>
                        <span className="text-[13.5px] font-medium" style={{ color: CN.secondary }}>
                          {t("admin_salary_row")} <span className="font-bold" style={{ color: CN.ink }}>{daySalary}k</span>{wc > 1 ? ` × ${wc}` : ""}
                        </span>
                        <span className="font-extrabold text-[14px] tabular-nums" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                          {(daySalary * 1000 * wc).toLocaleString("vi-VN")} đ
                        </span>
                      </div>
                      {entry.overtimeHours > 0 && (
                        <div className="flex justify-between items-center rounded-[16px] px-3.5 py-2.5" style={{ backgroundColor: CN.canvas }}>
                          <span className="text-[13.5px] font-medium" style={{ color: CN.secondary }}>
                            {t("overtime_btn")} {entry.overtimeHours}h × <span className="font-bold" style={{ color: CN.ink }}>{dayOtRate}k</span>{wc > 1 ? ` × ${wc}` : ""}
                          </span>
                          <span className="font-extrabold text-[14px] tabular-nums" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                            {(dayOtRate * entry.overtimeHours * 1000 * wc).toLocaleString("vi-VN")} đ
                          </span>
                        </div>
                      )}
                      <div className="flex justify-between items-center rounded-[18px] px-4 py-3 mt-1" style={{ backgroundColor: CN.cardInkBg }}>
                        <span className="font-semibold text-[13px]" style={{ color: CN.cardInkMuted, fontFamily: CN.fontRounded }}>
                          {t("day_income_label")}
                        </span>
                        <span className="font-extrabold text-[15.5px] tabular-nums" style={{ color: CN.cardInkFg, fontFamily: CN.fontRounded }}>
                          {dayIncome.toLocaleString("vi-VN")} đ
                        </span>
                      </div>
                    </div>
                  </motion.div>
                )}
              </AnimatePresence>
            </motion.div>
          );
        })}
      </div>

      {/* Print Dialog */}
      <AnimatePresence>
        {showPrintDialog && (
          <>
            <motion.div
              initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }}
              onClick={() => { setShowPrintDialog(false); setShowWorkerPicker(false); setShowOwnerPicker(false); }}
              className="fixed inset-0 z-40"
              style={{ backgroundColor: "rgba(21,23,28,0.4)", backdropFilter: "blur(4px)" }}
            />
            <motion.div
              initial={{ y: "100%" }} animate={{ y: 0 }} exit={{ y: "100%" }}
              transition={{ type: "spring", damping: 28, stiffness: 320 }}
              className="fixed bottom-0 left-1/2 -translate-x-1/2 w-full max-w-md rounded-t-[30px] z-50 p-5 pb-9 max-h-[90vh] flex flex-col"
              style={{ backgroundColor: CN.surface, fontFamily: CN.fontBody }}
            >
              <div className="flex justify-center pb-3 shrink-0">
                <div className="w-10 h-1.5 rounded-full" style={{ backgroundColor: CN.well }} />
              </div>
              <div className="flex justify-between items-center gap-3 mb-3.5 shrink-0">
                <div className="flex items-center gap-2.5 min-w-0">
                  <span
                    className="w-8 h-8 rounded-full flex items-center justify-center shrink-0"
                    style={{ backgroundColor: CN.well, color: CN.ink }}
                  >
                    <IcoPrint className="w-4 h-4" />
                  </span>
                  <h3
                    className="font-extrabold text-[18.5px] tracking-[-0.015em] leading-tight truncate"
                    style={{ color: CN.ink, fontFamily: CN.fontRounded }}
                  >
                    {t("summary_title")}
                  </h3>
                </div>
                <button
                  type="button"
                  onClick={() => { setShowPrintDialog(false); setShowWorkerPicker(false); setShowOwnerPicker(false); }}
                  className="w-9 h-9 rounded-full flex items-center justify-center shrink-0 transition-transform active:scale-95 cursor-pointer"
                  style={{ backgroundColor: CN.well, color: CN.ink }}
                >
                  <X className="w-4 h-4" strokeWidth={2.4} />
                </button>
              </div>

              <div className="overflow-y-auto flex-1 space-y-3 pr-0.5">
                <div className="space-y-2">
                  <button
                    type="button"
                    onClick={() => { setShowWorkerPicker(p => !p); setShowOwnerPicker(false); }}
                    className="w-full flex items-center gap-3 px-3.5 py-2.5 rounded-[22px] transition-transform active:scale-[0.98] cursor-pointer"
                    style={{ backgroundColor: showWorkerPicker ? CN.well : CN.canvas }}
                  >
                    <WorkerAvatarIcon size={34} workerId={printWorkerId} />
                    <div className="flex-1 text-left min-w-0">
                      <p className="text-[11.5px] font-semibold" style={{ color: CN.secondary }}>
                        {_isHoLike(calcType) ? t("doi_label") : calcType === "sao_hecta" ? t("doi_lam_label") : t(isCustomJob ? "worker_label_khoan" : "worker_label")}
                      </p>
                      <p className="font-extrabold text-[14.5px] truncate leading-tight" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                        {getWorkerName(printWorkerId)}
                      </p>
                    </div>
                    <ChevronRight
                      className={cn("w-4 h-4 transition-transform shrink-0", showWorkerPicker && "rotate-90")}
                      style={{ color: CN.tertiary }}
                    />
                  </button>

                  <AnimatePresence>
                    {showWorkerPicker && (
                      <motion.div initial={{ height: 0, opacity: 0 }} animate={{ height: "auto", opacity: 1 }} exit={{ height: 0, opacity: 0 }} className="overflow-hidden">
                        <div className="space-y-1.5 py-1 max-h-40 overflow-y-auto">
                          {(workers as any[] | undefined)?.map((w: any) => {
                            const active = printWorkerId === w.id;
                            return (
                              <button
                                type="button"
                                key={w.id}
                                onClick={() => { setPrintWorkerId(w.id); setShowWorkerPicker(false); }}
                                className="w-full flex items-center gap-2.5 text-left px-3 py-2 rounded-[16px] text-[13.5px] font-bold transition-colors cursor-pointer"
                                style={{
                                  backgroundColor: active ? CN.ink : CN.canvas,
                                  color: active ? CN.inkInverse : CN.ink,
                                  fontFamily: CN.fontRounded,
                                }}
                              >
                                <WorkerAvatarIcon size={26} inverted={active} workerId={w.id} />
                                <span className="flex-1 truncate">{w.name}</span>
                                {active && <Check className="w-4 h-4 shrink-0" strokeWidth={2.8} />}
                              </button>
                            );
                          })}
                        </div>
                      </motion.div>
                    )}
                  </AnimatePresence>

                  <button
                    type="button"
                    onClick={() => { setShowOwnerPicker(p => !p); setShowWorkerPicker(false); }}
                    className="w-full flex items-center gap-3 px-3.5 py-2.5 rounded-[22px] transition-transform active:scale-[0.98] cursor-pointer"
                    style={{ backgroundColor: showOwnerPicker ? CN.well : CN.canvas }}
                  >
                    <OwnerAvatarIcon size={34} onWell={showOwnerPicker} ownerId={printOwnerId} />
                    <div className="flex-1 text-left min-w-0">
                      <p className="text-[11.5px] font-semibold" style={{ color: CN.secondary }}>
                        {_isHoLike(calcType) ? t("garden_label_lc") : calcType === "sao_hecta" ? t("lc_owner_fallback") : t("garden_label")}
                      </p>
                      <p className="font-extrabold text-[14.5px] truncate leading-tight" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                        {getOwnerName(printOwnerId)}
                      </p>
                    </div>
                    <ChevronRight
                      className={cn("w-4 h-4 transition-transform shrink-0", showOwnerPicker && "rotate-90")}
                      style={{ color: CN.tertiary }}
                    />
                  </button>

                  <AnimatePresence>
                    {showOwnerPicker && (
                      <motion.div initial={{ height: 0, opacity: 0 }} animate={{ height: "auto", opacity: 1 }} exit={{ height: 0, opacity: 0 }} className="overflow-hidden">
                        <div className="space-y-1.5 py-1 max-h-40 overflow-y-auto">
                          {(gardenOwners as any[] | undefined)?.map((g: any) => {
                            const active = printOwnerId === g.id;
                            return (
                              <button
                                type="button"
                                key={g.id}
                                onClick={() => { setPrintOwnerId(g.id); setShowOwnerPicker(false); }}
                                className="w-full flex items-center gap-2.5 text-left px-3 py-2 rounded-[16px] text-[13.5px] font-bold transition-colors cursor-pointer"
                                style={{
                                  backgroundColor: active ? CN.ink : CN.canvas,
                                  color: active ? CN.inkInverse : CN.ink,
                                  fontFamily: CN.fontRounded,
                                }}
                              >
                                <OwnerAvatarIcon size={26} onWell={active} ownerId={g.id} />
                                <span className="flex-1 truncate">{g.name}</span>
                                {active && <Check className="w-4 h-4 shrink-0" strokeWidth={2.8} />}
                              </button>
                            );
                          })}
                        </div>
                      </motion.div>
                    )}
                  </AnimatePresence>
                </div>

                {/* Preview summary */}
                <div className="rounded-[24px] p-4 space-y-2.5 text-[13.5px]" style={{ backgroundColor: CN.canvas }}>
                  <div className="flex justify-between items-center gap-2">
                    <span className="font-medium" style={{ color: CN.secondary }}>{isCustomJob ? t("print_days_label") : t("badge_hai_khoan")}</span>
                    <span className="font-extrabold tabular-nums" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                      {sortedRecords.length} {t("days_unit")}
                    </span>
                  </div>
                  <div className="flex justify-between items-center gap-2">
                    <span className="font-medium" style={{ color: CN.secondary }}>{_isHoLike(calcType) ? t("total_ho_short") : calcType === "sao_hecta" ? t("total_sao_short") : t("total_kg_label")}</span>
                    <span className="font-extrabold tabular-nums" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                      {grandTotal.toLocaleString("vi-VN")} {_isHoLike(calcType) ? _getHoLikeUnit(calcType, t) : calcType === "sao_hecta" ? t("sao_unit") : "kg"}
                    </span>
                  </div>
                  {grandTotalBags > 0 && (
                    <div className="flex justify-between items-center gap-2">
                      <span className="font-medium capitalize" style={{ color: CN.secondary }}>{t("bao_unit")}</span>
                      <span
                        className="text-[11.5px] font-extrabold px-2 py-0.5 rounded-full tabular-nums"
                        style={{ backgroundColor: CN.accentSoft, color: CN.accent, fontFamily: CN.fontRounded }}
                      >
                        {grandTotalBags.toLocaleString("vi-VN")} {t("bao_unit")}
                      </span>
                    </div>
                  )}
                  {!_isHoLike(calcType) && calcType !== "sao_hecta" && (
                    <div className="flex justify-between items-center gap-2">
                      <span className="font-medium" style={{ color: CN.secondary }}>{t("price_unit")}</span>
                      <span className="font-bold tabular-nums" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                        {kgPriceDisplay} {t("price_unit")}
                      </span>
                    </div>
                  )}
                  <div className="flex justify-between items-center gap-2">
                    <span className="font-medium" style={{ color: CN.secondary }}>{isCustomJob ? t("badge_lam_khoan") : t("total_hai_khoan")}</span>
                    <span className="font-bold tabular-nums" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                      {grossKhoanIncome.toLocaleString("vi-VN")} đ
                    </span>
                  </div>
                  {ngayWorkedEntries.length > 0 && (
                    <>
                      <div className="flex justify-between items-center gap-2 pt-1">
                        <span className="font-medium flex items-center gap-1.5" style={{ color: CN.secondary }}>
                          <span
                            className="text-[10.5px] font-bold px-2 py-0.5 rounded-full"
                            style={{ backgroundColor: CN.well, color: CN.ink, fontFamily: CN.fontRounded }}
                          >
                            {isCustomJob ? t("badge_lam_ngay") : t("badge_hai_ngay")}
                          </span>
                          <span className="tabular-nums">({ngayWorkedEntries.length} {t("days_unit")})</span>
                        </span>
                        <span className="font-extrabold tabular-nums" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                          {ngayTotalIncome.toLocaleString("vi-VN")} đ
                        </span>
                      </div>
                      <div className="rounded-[16px] px-3 py-2.5 space-y-2" style={{ backgroundColor: CN.surface }}>
                        {ngayWorkedEntries.map(([date, entry]) => {
                          const wc = entry.workerCount ?? 1;
                          const daySalary = (entry as any).adminSalarySnapshot ?? adminSalary;
                          const dayOtRate = (entry as any).overtimeRateSnapshot ?? overtimeRate;
                          const customH = (entry as any).customHours as number | undefined;
                          const otHours = entry.overtimeHours ?? 0;
                          const hasCustomSalary = (entry as any).adminSalarySnapshot !== undefined && (entry as any).adminSalarySnapshot !== adminSalary;
                          const hasCustomOtRate = (entry as any).overtimeRateSnapshot !== undefined && (entry as any).overtimeRateSnapshot !== overtimeRate;
                          const slotsTotal = calcSlotsTotalIncome(date, wc, daySalary, dayOtRate);
                          const dayInc = slotsTotal > 0
                            ? slotsTotal
                            : calcDayIncome(daySalary, dayOtRate, otHours, customH) * wc;

                          const chips: React.ReactNode[] = [];
                          if (slotsTotal > 0) {
                            const groups = getSlotBreakdown(date, wc, daySalary, dayOtRate);
                            groups.forEach((g, i) => {
                              const lbl = g.hours < 8 ? (g.hours === 4 ? "½ngày" : `${g.hours}h`) : (g.overtimeHours > 0 ? `+${t("ot_abbr")} ${g.overtimeHours}h` : "ngày");
                              chips.push(
                                <span
                                  key={i}
                                  className="px-2 py-0.5 rounded-full text-[10px] font-bold tabular-nums"
                                  style={{ backgroundColor: CN.well, color: CN.secondary, fontFamily: CN.fontRounded }}
                                >
                                  {g.count}{t("stat_worker_unit")}·{lbl}
                                </span>
                              );
                            });
                          } else {
                            if (customH !== undefined) {
                              const lbl = customH === 4 ? "½ ngày" : `${customH}h tùy chỉnh`;
                              chips.push(
                                <span
                                  key="ch"
                                  className="px-2 py-0.5 rounded-full text-[10px] font-bold"
                                  style={{ backgroundColor: CN.well, color: CN.secondary, fontFamily: CN.fontRounded }}
                                >
                                  {lbl}
                                </span>
                              );
                            }
                            if (otHours > 0) {
                              chips.push(
                                <span
                                  key="ot"
                                  className="px-2 py-0.5 rounded-full text-[10px] font-bold tabular-nums"
                                  style={{ backgroundColor: CN.well, color: CN.ink, fontFamily: CN.fontRounded }}
                                >
                                  {t("ot_abbr")} {otHours}h×{dayOtRate}k
                                </span>
                              );
                            }
                          }
                          if (hasCustomSalary) {
                            chips.push(
                              <span
                                key="cs"
                                className="px-2 py-0.5 rounded-full text-[10px] font-bold tabular-nums"
                                style={{ backgroundColor: CN.well, color: CN.secondary, fontFamily: CN.fontRounded }}
                              >
                                ★{daySalary}k
                              </span>
                            );
                          }
                          if (hasCustomOtRate) {
                            chips.push(
                              <span
                                key="cr"
                                className="px-2 py-0.5 rounded-full text-[10px] font-bold tabular-nums"
                                style={{ backgroundColor: CN.well, color: CN.secondary, fontFamily: CN.fontRounded }}
                              >
                                {t("ot_abbr")} {dayOtRate}k/h
                              </span>
                            );
                          }

                          return (
                            <div key={date} className="space-y-1">
                              <div className="flex justify-between items-center text-[12px] gap-2">
                                <span className="font-bold tabular-nums" style={{ color: CN.secondary, fontFamily: CN.fontRounded }}>
                                  {format(parseISO(date), "dd/MM")} · {wc} {t("worker_unit_person")} · {daySalary}k
                                </span>
                                <span className="font-extrabold tabular-nums" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                                  {dayInc.toLocaleString("vi-VN")} đ
                                </span>
                              </div>
                              {chips.length > 0 && <div className="flex flex-wrap gap-1">{chips}</div>}
                            </div>
                          );
                        })}
                      </div>
                    </>
                  )}
                  {advancesTotal > 0 && (
                    <div className="flex justify-between items-center gap-2">
                      <span className="font-semibold" style={{ color: CN.accent }}>{t("deduct_row_label")}</span>
                      <span className="font-extrabold tabular-nums" style={{ color: CN.accent, fontFamily: CN.fontRounded }}>
                        -{advancesTotal.toLocaleString("vi-VN")} đ
                      </span>
                    </div>
                  )}
                </div>

                <div
                  className="rounded-[22px] px-4 py-3.5 flex justify-between items-center gap-2"
                  style={{ backgroundColor: CN.cardInkBg }}
                >
                  <span className="text-[13.5px] font-semibold" style={{ color: CN.cardInkMuted, fontFamily: CN.fontRounded }}>
                    {t("print_total_label")}
                  </span>
                  <span className="text-[18.5px] font-extrabold tabular-nums whitespace-nowrap" style={{ color: CN.cardInkFg, fontFamily: CN.fontRounded }}>
                    {netIncome.toLocaleString("vi-VN")} đ
                  </span>
                </div>
              </div>

              <button
                type="button"
                onClick={handlePrint}
                className="w-full mt-3.5 h-12 rounded-full font-extrabold text-[15px] flex items-center justify-center gap-2 transition-transform active:scale-[0.97] shrink-0 cursor-pointer"
                style={{ backgroundColor: CN.ink, color: CN.inkInverse, fontFamily: CN.fontRounded }}
              >
                <IcoPrint className="w-4 h-4" />
                {t("print_slip_btn")}
              </button>
            </motion.div>
          </>
        )}
      </AnimatePresence>
      </>)}
    </div>
  );
}

export default function TotalsPage() {
  const { jobType } = useAppState();
  const combineMode = loadCombineModeT();
  const { data: records } = useGetRecords();
  const { attendance } = useLamCong();

  return (
    <div className="pb-32">
      {combineMode.enabled && combineMode.jobs.length > 0 ? <CombineTotals /> : jobType === "lam_cong" ? <LamCongTotals /> : <HaiKhoanTotals />}
      <SwitchFAB />
      <GardenSwitchFAB />
    </div>
  );
}
