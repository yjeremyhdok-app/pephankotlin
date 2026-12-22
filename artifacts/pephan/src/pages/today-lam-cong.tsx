import { useRef, useState, useEffect, useCallback } from "react";
import PinDialog from "@/components/PinDialog";
import { hasPin } from "@/lib/pin";
import { useLamCong, calcDayIncome } from "@/hooks/use-lam-cong";
import { PERIOD_RAINBOW, PERIOD_RAINBOW_GRADIENT, PERIOD_RAINBOW_BORDER, getPeriodIndexForDate } from "@/lib/period-colors";
import { calcSlotsTotalIncome } from "@/lib/slots-utils";
import { useAppState } from "@/hooks/use-app-state";
// @ts-ignore
import { useGetWorkers, useGetGardenOwners, useGetRecords } from "@/lib/local-api-hooks";
import { dayDeductKeys } from "@/lib/storage-keys";
import { format, getDaysInMonth, parseISO } from "date-fns";
import { vi } from "date-fns/locale";
import { ChevronLeft, ChevronRight, ChevronDown, Check, CheckCircle, X, Divide, Plus, Edit2 } from "lucide-react";
import { Switch } from "@/components/ui/switch";
import { IcoDollar, IcoNguoi, IcoCongViec, IcoAlertCircle, IcoGear, IcoBox, IcoLich, IcoCoffee, IcoSprout, IcoEraser, IcoNhom, IcoXoa, IcoCaPheLogo, IcoTieuLogo } from "@/components/icons/AppIcons";
import { toast } from "sonner";
import { motion, AnimatePresence } from "framer-motion";
import { cn } from "@/lib/utils";
import { useT } from "@/hooks/use-language";
import { useUITheme } from "@/hooks/use-ui-theme";
import { useTheme } from "@/hooks/use-theme";
import { CN } from "@/theme/cornerNook";
import { WorkerAvatarIcon } from "@/components/SwitchFAB";

type WorkerSlot = { name: string; hours: number; overtimeHours: number };
const DEFAULT_SLOT: WorkerSlot = { name: "", hours: 8, overtimeHours: 0 };

function getSlotsKey(dateStr: string) {
  try {
    const uid = localStorage.getItem("pephan_current_uid") || "guest";
    const wid = localStorage.getItem(`pephan_workerId_${uid}`) || "none";
    return `pephan_wslots_${uid}_w${wid}_${dateStr}`;
  } catch { return `pephan_wslots_guest_none_${dateStr}`; }
}
function loadSlots(dateStr: string): WorkerSlot[] {
  try { const s = localStorage.getItem(getSlotsKey(dateStr)); return s ? JSON.parse(s) : []; } catch { return []; }
}
function saveSlots(dateStr: string, slots: WorkerSlot[]) {
  try { localStorage.setItem(getSlotsKey(dateStr), JSON.stringify(slots)); } catch {}
}

function WorkerSlotDialog({ slotIdx, slot, onSave, onClose, t }: {
  slotIdx: number;
  slot: WorkerSlot;
  onSave: (slot: WorkerSlot) => void;
  onClose: () => void;
  t: (k: any) => string;
}) {
  const [name, setName] = useState(slot.name);
  const [hours, setHours] = useState(slot.hours || 8);
  const [overtimeHours, setOvertimeHours] = useState(slot.overtimeHours || 0);

  const BASE_HOUR_OPTIONS = [1, 2, 3, 4, 6, 7, 8, 9, 10];
  const BASE_OT_OPTIONS = [0, 1, 2, 3, 4];

  const [extraHours, setExtraHours] = useState<number[]>(() => {
    try { return JSON.parse(localStorage.getItem("pephan_slot_extra_hours") || "[]"); } catch { return []; }
  });
  const [extraOt, setExtraOt] = useState<number[]>(() => {
    try { return JSON.parse(localStorage.getItem("pephan_slot_extra_ot") || "[]"); } catch { return []; }
  });

  const [showHourInput, setShowHourInput] = useState(false);
  const [showOtInput, setShowOtInput] = useState(false);
  const [hourInputVal, setHourInputVal] = useState("");
  const [otInputVal, setOtInputVal] = useState("");
  const hourInputRef = useRef<HTMLInputElement>(null);
  const otInputRef = useRef<HTMLInputElement>(null);

  useEffect(() => { if (showHourInput) setTimeout(() => hourInputRef.current?.focus(), 60); }, [showHourInput]);
  useEffect(() => { if (showOtInput) setTimeout(() => otInputRef.current?.focus(), 60); }, [showOtInput]);

  const confirmHour = () => {
    const val = parseFloat(hourInputVal);
    if (!isNaN(val) && val > 0) {
      if (!BASE_HOUR_OPTIONS.includes(val) && !extraHours.includes(val)) {
        const updated = [...extraHours, val].sort((a, b) => a - b);
        setExtraHours(updated);
        localStorage.setItem("pephan_slot_extra_hours", JSON.stringify(updated));
      }
      setHours(val);
    }
    setHourInputVal("");
    setShowHourInput(false);
  };

  const confirmOt = () => {
    const val = parseFloat(otInputVal);
    if (!isNaN(val) && val >= 0) {
      if (!BASE_OT_OPTIONS.includes(val) && !extraOt.includes(val)) {
        const updated = [...extraOt, val].sort((a, b) => a - b);
        setExtraOt(updated);
        localStorage.setItem("pephan_slot_extra_ot", JSON.stringify(updated));
      }
      setOvertimeHours(val);
    }
    setOtInputVal("");
    setShowOtInput(false);
  };

  const allHourOptions = [...BASE_HOUR_OPTIONS, ...extraHours.filter(h => !BASE_HOUR_OPTIONS.includes(h))].sort((a, b) => a - b);
  const allOtOptions = [...BASE_OT_OPTIONS, ...extraOt.filter(h => !BASE_OT_OPTIONS.includes(h))].sort((a, b) => a - b);

  const handleSaveAndClose = () => { onSave({ name, hours, overtimeHours }); onClose(); };

  return (
    <>
      <motion.div
        initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }}
        onClick={handleSaveAndClose}
        className="fixed inset-0 z-50"
        style={{ backgroundColor: "rgba(21,23,28,0.42)", backdropFilter: "blur(4px)" }}
      />
      <motion.div
        initial={{ y: "100%" }} animate={{ y: 0 }} exit={{ y: "100%" }}
        transition={{ type: "spring", damping: 30, stiffness: 320 }}
        className="fixed bottom-0 left-1/2 -translate-x-1/2 w-full max-w-md rounded-t-[30px] z-50 p-5 pb-8"
        style={{ backgroundColor: CN.surface, fontFamily: CN.fontBody }}
      >
        <div className="w-10 h-1.5 rounded-full mx-auto mb-4" style={{ backgroundColor: CN.well }} />
        <div className="flex justify-between items-center mb-4">
          <div className="flex items-center gap-2.5">
            <WorkerAvatarIcon size={36} />
            <span className="font-extrabold text-[18px] tabular-nums" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
              {slotIdx + 1}
            </span>
          </div>
          <button
            type="button"
            onClick={handleSaveAndClose}
            aria-label={t("cancel_btn")}
            className="w-8 h-8 rounded-full flex items-center justify-center active:scale-95 transition-transform"
            style={{ backgroundColor: CN.well, color: CN.secondary }}
          >
            <X className="w-4 h-4" strokeWidth={2.4} />
          </button>
        </div>

        <input
          type="text"
          value={name}
          onChange={e => setName(e.target.value)}
          placeholder={t("worker_name_ph")}
          className="w-full h-11 px-4 mb-5 rounded-[20px] text-[14px] font-semibold outline-none placeholder:font-medium"
          style={{ backgroundColor: CN.canvas, color: CN.ink, fontFamily: CN.fontRounded }}
        />

        {/* Chọn giờ */}
        <p className="text-[11px] font-extrabold uppercase tracking-wider mb-2.5 px-0.5" style={{ color: CN.secondary, fontFamily: CN.fontRounded }}>
          {t("select_hours_label")}
        </p>
        <div className="flex flex-wrap gap-2 mb-1">
          {allHourOptions.map(h => {
            const active = hours === h;
            return (
              <button
                key={h}
                type="button"
                onClick={() => setHours(h)}
                className="px-3.5 py-2 rounded-full text-[13px] font-extrabold tabular-nums transition-transform active:scale-95"
                style={{
                  backgroundColor: active ? CN.ink : CN.canvas,
                  color: active ? CN.inkInverse : CN.text,
                  fontFamily: CN.fontRounded,
                }}
              >
                {h}h
              </button>
            );
          })}
          <button
            type="button"
            onClick={() => setShowHourInput(p => !p)}
            className="w-9 h-9 rounded-full text-sm font-bold transition-transform active:scale-95 flex items-center justify-center"
            style={{
              backgroundColor: showHourInput ? CN.ink : CN.well,
              color: showHourInput ? CN.inkInverse : CN.secondary,
            }}
          >
            <Plus className="w-4 h-4" strokeWidth={2.4} />
          </button>
        </div>
        <AnimatePresence>
          {showHourInput && (
            <motion.div initial={{ opacity: 0, height: 0 }} animate={{ opacity: 1, height: "auto" }} exit={{ opacity: 0, height: 0 }} className="overflow-hidden mb-2">
              <div className="flex gap-2 pt-2.5">
                <input
                  ref={hourInputRef}
                  type="number"
                  value={hourInputVal}
                  onChange={e => setHourInputVal(e.target.value)}
                  placeholder="Nhập giờ..."
                  step="0.5"
                  min="0.5"
                  onKeyDown={e => { if (e.key === "Enter") confirmHour(); }}
                  className="flex-1 h-10 px-4 rounded-full text-[14px] font-bold text-center outline-none tabular-nums"
                  style={{ backgroundColor: CN.canvas, color: CN.ink, fontFamily: CN.fontRounded }}
                />
                <button
                  type="button"
                  onClick={confirmHour}
                  className="h-10 px-5 rounded-full font-extrabold text-[13px] active:scale-95 transition-transform"
                  style={{ backgroundColor: CN.ink, color: CN.inkInverse, fontFamily: CN.fontRounded }}
                >
                  OK
                </button>
              </div>
            </motion.div>
          )}
        </AnimatePresence>

        {/* Tăng ca */}
        <p className="text-[11px] font-extrabold uppercase tracking-wider mb-2.5 mt-5 px-0.5" style={{ color: CN.secondary, fontFamily: CN.fontRounded }}>
          {t("overtime_btn")}
        </p>
        <div className="flex flex-wrap gap-2 mb-1">
          {allOtOptions.map(h => {
            const active = overtimeHours === h;
            return (
              <button
                key={h}
                type="button"
                onClick={() => setOvertimeHours(h)}
                className="px-3.5 py-2 rounded-full text-[13px] font-extrabold tabular-nums transition-transform active:scale-95"
                style={{
                  backgroundColor: active ? CN.accent : CN.canvas,
                  color: active ? "#FFFFFF" : CN.text,
                  fontFamily: CN.fontRounded,
                }}
              >
                {h === 0 ? "—" : `${h}h`}
              </button>
            );
          })}
          <button
            type="button"
            onClick={() => setShowOtInput(p => !p)}
            className="w-9 h-9 rounded-full text-sm font-bold transition-transform active:scale-95 flex items-center justify-center"
            style={{
              backgroundColor: showOtInput ? CN.accentSoft : CN.well,
              color: showOtInput ? CN.accent : CN.secondary,
            }}
          >
            <Plus className="w-4 h-4" strokeWidth={2.4} />
          </button>
        </div>
        <AnimatePresence>
          {showOtInput && (
            <motion.div initial={{ opacity: 0, height: 0 }} animate={{ opacity: 1, height: "auto" }} exit={{ opacity: 0, height: 0 }} className="overflow-hidden mb-2">
              <div className="flex gap-2 pt-2.5">
                <input
                  ref={otInputRef}
                  type="number"
                  value={otInputVal}
                  onChange={e => setOtInputVal(e.target.value)}
                  placeholder="Nhập giờ tăng ca..."
                  step="0.5"
                  min="0"
                  onKeyDown={e => { if (e.key === "Enter") confirmOt(); }}
                  className="flex-1 h-10 px-4 rounded-full text-[14px] font-bold text-center outline-none tabular-nums"
                  style={{ backgroundColor: CN.canvas, color: CN.ink, fontFamily: CN.fontRounded }}
                />
                <button
                  type="button"
                  onClick={confirmOt}
                  className="h-10 px-5 rounded-full font-extrabold text-[13px] active:scale-95 transition-transform"
                  style={{ backgroundColor: CN.accent, color: "#FFFFFF", fontFamily: CN.fontRounded }}
                >
                  OK
                </button>
              </div>
            </motion.div>
          )}
        </AnimatePresence>

        <button
          type="button"
          onClick={handleSaveAndClose}
          className="w-full h-12 rounded-full font-extrabold text-[14.5px] transition-transform mt-6 active:scale-[0.98]"
          style={{ backgroundColor: CN.ink, color: CN.inkInverse, fontFamily: CN.fontRounded }}
        >
          {t("save_data")}
        </button>
      </motion.div>
    </>
  );
}

function WorkerSlotsPopup({ count, slots, onClose, onEditSlot, t, adminSalary, overtimeRate }: {
  count: number;
  slots: WorkerSlot[];
  onClose: () => void;
  onEditSlot: (idx: number) => void;
  t: (k: any) => string;
  adminSalary: number;
  overtimeRate: number;
}) {
  const calcSlotIncome = (slot: WorkerSlot): number => {
    const h = slot.hours || 8;
    const ot = slot.overtimeHours || 0;
    if (h !== 8) return ((adminSalary / 8) * h) * 1000;
    return (adminSalary + overtimeRate * ot) * 1000;
  };

  const total = Array.from({ length: count }, (_, i) => slots[i] || DEFAULT_SLOT)
    .reduce((s, slot) => s + calcSlotIncome(slot), 0);

  return (
    <>
      <motion.div
        initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }}
        onClick={onClose}
        className="fixed inset-0 z-50"
        style={{ backgroundColor: "rgba(21,23,28,0.42)", backdropFilter: "blur(4px)" }}
      />
      <motion.div
        initial={{ y: "100%" }} animate={{ y: 0 }} exit={{ y: "100%" }}
        transition={{ type: "spring", damping: 30, stiffness: 320 }}
        className="fixed bottom-0 left-1/2 -translate-x-1/2 w-full max-w-md rounded-t-[30px] z-50 p-5 pb-8"
        style={{ backgroundColor: CN.surface, maxHeight: "80vh", display: "flex", flexDirection: "column", fontFamily: CN.fontBody }}
      >
        <div className="w-10 h-1.5 rounded-full mx-auto mb-4 shrink-0" style={{ backgroundColor: CN.well }} />
        <div className="flex justify-between items-center mb-4 shrink-0">
          <h3 className="font-extrabold text-[17px] flex items-center gap-2.5" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
            <WorkerAvatarIcon size={34} />
            {t("worker_slots_popup_title")}
          </h3>
          <button
            type="button"
            onClick={onClose}
            aria-label={t("cancel_btn")}
            className="w-8 h-8 rounded-full flex items-center justify-center active:scale-95 transition-transform"
            style={{ backgroundColor: CN.well, color: CN.secondary }}
          >
            <X className="w-4 h-4" strokeWidth={2.4} />
          </button>
        </div>
        <div className="space-y-2 overflow-y-auto flex-1 pr-0.5">
          {Array.from({ length: count }, (_, i) => {
            const slot = slots[i] || DEFAULT_SLOT;
            const income = calcSlotIncome(slot);
            const h = slot.hours || 8;
            const ot = slot.overtimeHours || 0;
            return (
              <div
                key={i}
                className="flex items-center gap-3 rounded-[22px] px-3.5 py-3"
                style={{ backgroundColor: CN.canvas }}
              >
                <div
                  className="w-7 h-7 rounded-full flex items-center justify-center shrink-0 tabular-nums"
                  style={{ backgroundColor: CN.ink, color: CN.inkInverse, fontFamily: CN.fontRounded }}
                >
                  <span className="text-[12px] font-extrabold">{i + 1}</span>
                </div>
                <div className="flex-1 min-w-0">
                  <p className="font-extrabold text-[14px] truncate" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                    {slot.name || `${t("worker_name_ph")} ${i + 1}`}
                  </p>
                  <p className="text-[12px] font-medium tabular-nums" style={{ color: CN.secondary }}>
                    {h}h{ot > 0 ? ` · ${t("overtime_btn")} ${ot}h` : ""}
                  </p>
                </div>
                <div className="shrink-0 flex items-center gap-2">
                  <p className="text-[14px] font-extrabold tabular-nums" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                    {(income / 1000).toLocaleString("vi-VN")}k
                  </p>
                  <button
                    type="button"
                    onClick={() => onEditSlot(i)}
                    className="w-8 h-8 rounded-full flex items-center justify-center active:scale-95 transition-transform"
                    style={{ backgroundColor: CN.surface, color: CN.ink }}
                  >
                    <Edit2 className="w-3.5 h-3.5" strokeWidth={2.2} />
                  </button>
                </div>
              </div>
            );
          })}
        </div>
        {count > 1 && (
          <div
            className="mt-4 px-4 py-3.5 rounded-[22px] flex justify-between items-center shrink-0"
            style={{ backgroundColor: CN.cardInkBg, color: CN.cardInkFg }}
          >
            <span className="text-[13px] font-bold" style={{ color: CN.cardInkMuted, fontFamily: CN.fontRounded }}>
              {t("slots_total")}
            </span>
            <span className="text-[17px] font-extrabold tabular-nums" style={{ fontFamily: CN.fontRounded }}>
              {(total / 1000).toLocaleString("vi-VN")}k
            </span>
          </div>
        )}
      </motion.div>
    </>
  );
}

function WorkerCountIcons({ count, onChange, slots, onLongPress, onOpenSlots, t }: {
  count: number;
  onChange: (n: number) => void;
  slots: WorkerSlot[];
  onLongPress: (idx: number) => void;
  onOpenSlots?: () => void;
  t: (k: any) => string;
}) {
  const MAX = 15;
  const [displayCount, setDisplayCount] = useState(() => Math.max(count, 7));
  const [deleteRevealIdx, setDeleteRevealIdx] = useState<number | null>(null);
  useEffect(() => {
    setDisplayCount(prev => Math.max(prev, count));
  }, [count]);

  const timers = useRef<(ReturnType<typeof setTimeout> | null)[]>(Array(MAX).fill(null));
  const deleteTimers = useRef<(ReturnType<typeof setTimeout> | null)[]>(Array(MAX).fill(null));
  const fired = useRef<boolean[]>(Array(MAX).fill(false));
  const touchHandled = useRef<boolean[]>(Array(MAX).fill(false));

  const startPress = (idx: number) => {
    fired.current[idx] = false;
    if (idx < 7) {
      // slots 0-6: long press opens settings dialog
      timers.current[idx] = setTimeout(() => {
        fired.current[idx] = true;
        onLongPress(idx);
      }, 450);
    } else {
      // slots 7+: hold to reveal delete button
      deleteTimers.current[idx] = setTimeout(() => {
        fired.current[idx] = true;
        setDeleteRevealIdx(idx);
      }, 400);
    }
  };
  const endPress = (idx: number) => {
    if (timers.current[idx]) { clearTimeout(timers.current[idx]!); timers.current[idx] = null; }
    if (deleteTimers.current[idx]) { clearTimeout(deleteTimers.current[idx]!); deleteTimers.current[idx] = null; }
    // if delete was revealed and user releases → delete
    if (deleteRevealIdx === idx) {
      setDeleteRevealIdx(null);
      fired.current[idx] = true;
      handleRemoveSlot(idx);
    }
  };
  const cancelPress = (idx: number) => {
    if (timers.current[idx]) { clearTimeout(timers.current[idx]!); timers.current[idx] = null; }
    if (deleteTimers.current[idx]) { clearTimeout(deleteTimers.current[idx]!); deleteTimers.current[idx] = null; }
    if (deleteRevealIdx === idx) setDeleteRevealIdx(null);
  };

  const handleTap = (idx: number) => {
    if (fired.current[idx]) { fired.current[idx] = false; return; }
    const n = idx + 1;
    if (n > count) {
      onChange(n);
    } else if (n === count && count > 1) {
      onChange(count - 1);
    }
  };

  // Remove icon slot (only for index >= 7)
  const handleRemoveSlot = (idx: number) => {
    if (count > idx) onChange(idx);
    setDisplayCount(d => Math.max(7, d - 1));
  };

  const label = count === 2
    ? t("worker_count_pair")
    : count >= 6
      ? t("worker_count_group")
      : count >= 3
        ? `${t("worker_count_family")} ${count} ${t("worker_unit_person")}`
        : null;

  return (
    <div className="pt-1 pb-1 space-y-2.5">
      <div className="flex flex-wrap items-center justify-center gap-2">
        {Array.from({ length: displayCount }, (_, i) => {
          const isActive = i < count;
          const slot = slots[i];
          const showDelete = deleteRevealIdx === i;
          return (
            <div key={i} className="relative flex flex-col items-center gap-1">
              <button
                type="button"
                onMouseDown={() => startPress(i)}
                onMouseUp={() => endPress(i)}
                onMouseLeave={() => cancelPress(i)}
                onTouchStart={(e) => { e.preventDefault(); startPress(i); }}
                onTouchEnd={(e) => {
                  e.preventDefault();
                  endPress(i);
                  if (!fired.current[i]) {
                    touchHandled.current[i] = true;
                    handleTap(i);
                  }
                }}
                onClick={() => {
                  if (touchHandled.current[i]) { touchHandled.current[i] = false; return; }
                  handleTap(i);
                }}
                className="flex items-center justify-center rounded-full transition-transform select-none touch-manipulation active:scale-90"
                style={{
                  width: 34,
                  height: 34,
                  backgroundColor: showDelete
                    ? CN.accentSoft
                    : isActive
                    ? CN.ink
                    : CN.well,
                  color: showDelete
                    ? CN.accent
                    : isActive
                    ? CN.inkInverse
                    : CN.tertiary,
                  transform: showDelete ? "scale(1.06)" : undefined,
                }}
              >
                {showDelete ? (
                  <X className="w-4 h-4" strokeWidth={2.5} />
                ) : (
                  <svg width={18} height={18} viewBox="0 0 24 24" fill="none">
                    <circle cx="12" cy="8" r="4.5" fill="currentColor" />
                    <path d="M4.5 20.5C4.5 16.63 7.86 13.5 12 13.5C16.14 13.5 19.5 16.63 19.5 20.5" fill="currentColor" />
                  </svg>
                )}
              </button>
              {isActive && slot?.name && !showDelete ? (
                <button
                  type="button"
                  onClick={(e) => { e.stopPropagation(); onOpenSlots?.(); }}
                  onTouchEnd={(e) => { e.stopPropagation(); e.preventDefault(); onOpenSlots?.(); }}
                  className="text-[9.5px] leading-none font-bold max-w-[40px] truncate"
                  style={{ color: CN.ink, fontFamily: CN.fontRounded }}
                >
                  {slot.name}
                </button>
              ) : null}
            </div>
          );
        })}
        {/* + always visible — adds a new gray icon slot */}
        {displayCount < MAX && (
          <button
            type="button"
            onClick={() => setDisplayCount(d => d + 1)}
            onTouchEnd={(e) => { e.preventDefault(); setDisplayCount(d => d + 1); }}
            className="flex items-center justify-center rounded-full transition-transform select-none touch-manipulation active:scale-90"
            style={{
              width: 34,
              height: 34,
              backgroundColor: CN.canvas,
              color: CN.secondary,
            }}
          >
            <Plus className="w-4 h-4" strokeWidth={2.4} />
          </button>
        )}
      </div>
      {label && (
        <div className="flex justify-center">
          <button
            type="button"
            onClick={() => onOpenSlots?.()}
            className="text-[12px] font-extrabold px-3.5 py-1 rounded-full whitespace-nowrap active:scale-95 transition-transform"
            style={{
              backgroundColor: CN.accentSoft,
              color: CN.accent,
              fontFamily: CN.fontRounded,
            }}
          >
            {label}
          </button>
        </div>
      )}
    </div>
  );
}

const ADMIN_SALARIES = [200, 220, 230, 250, 270, 290, 300, 320, 340, 350, 400];
const OVERTIME_RATES = [30, 35, 40, 45, 50];
const OT_HOURS = [1, 2, 3, 4];

function pad(n: number): number { return (n + 6) % 7; }

function makeSalaryKey(workerId: number | null, gardenOwnerId: number | null) {
  if (!workerId || !gardenOwnerId) return null;
  return `pephan_lc_salary_${workerId}_${gardenOwnerId}`;
}

export default function TodayLamCongPage({ onToggleMode, haiMode }: { onToggleMode?: () => void; haiMode?: "khoan" | "ngay" } = {}) {
  const today = new Date();
  const todayStr = format(today, "yyyy-MM-dd");
  const t = useT();
  const { preset } = useUITheme();
  const { theme } = useTheme();
  const { attendance, adminSalary, overtimeRate, periods,
    markDay, unmarkDay, resetAll, setAdminSalary, setOvertimeRate, updateDayWorkerCount, endPeriod } = useLamCong();
  const { jobType, setJobType, workerId, gardenOwnerId, workerCount, setWorkerCount } = useAppState();

  const isHaiNgayMode = !!onToggleMode;
  const filteredAttendance = isHaiNgayMode
    ? Object.fromEntries(Object.entries(attendance).filter(([, rec]) => rec.jobType === jobType))
    : Object.fromEntries(Object.entries(attendance).filter(([, rec]) => !rec.jobType || rec.jobType === "lam_cong"));
  const weekLabels = (["day_mon_s","day_tue_s","day_wed_s","day_thu_s","day_fri_s","day_sat_s","day_sun_s"] as const).map(k => t(k));

  const { data: workers, isFetched: workersFetched } = useGetWorkers();
  const { data: gardenOwners, isFetched: gardensFetched } = useGetGardenOwners();
  const { data: allWorkerRecords } = useGetRecords(
    { workerId: workerId ?? undefined },
    { query: { enabled: !!workerId } }
  );
  const activeWorker = (workers as any[])?.find((w: any) => w.id === workerId);
  const activeGarden = (gardenOwners as any[])?.find((g: any) => g.id === gardenOwnerId);

  const CUSTOM_JOBS_KEY = "pephan_custom_hai_khoans";
  const customJobsLC: { key: string; label: string }[] = (() => {
    try { return JSON.parse(localStorage.getItem(CUSTOM_JOBS_KEY) || "[]"); }
    catch { return []; }
  })();

  const ALL_JOB_TYPES = [
    { key: "hai_ca_phe", label: t("job_hai_ca_phe") },
    { key: "hai_tieu",   label: t("job_hai_tieu") },
    ...customJobsLC,
    { key: "lam_cong",   label: t("job_lam_cong") },
  ];

  const [viewYear, setViewYear] = useState(today.getFullYear());
  const [viewMonth, setViewMonth] = useState(today.getMonth());

  const [showAdminDialog, setShowAdminDialog] = useState(false);
  const [showJobDialog, setShowJobDialog] = useState(false);
  const [showResetConfirm, setShowResetConfirm] = useState(false);
  const [showPinVerify, setShowPinVerify] = useState(false);
  const pendingPinAction = useRef<(() => void) | null>(null);
  const requirePin = useCallback((action: () => void) => {
    if (hasPin()) { pendingPinAction.current = action; setShowPinVerify(true); }
    else { action(); }
  }, []);
  const [showOtMenu, setShowOtMenu] = useState(false);
  const [showEndPeriodConfirm, setShowEndPeriodConfirm] = useState(false);
  const [autoWorkerSaveStatus, setAutoWorkerSaveStatus] = useState<"idle" | "saving" | "saved">("idle");
  const workerSaveTimer = useRef<ReturnType<typeof setTimeout> | null>(null);
  const [showIncome, setShowIncome] = useState(false);
  const [divideBy, setDivideBy] = useState<number | null>(null);
  const [showCustomDivide, setShowCustomDivide] = useState(false);
  const [customDivideInput, setCustomDivideInput] = useState("");
  const [selectedDay, setSelectedDay] = useState<string | null>(null);

  // Use snapshot from selected day if available, otherwise use global setting
  const effectiveAdminSalary = filteredAttendance[selectedDay || todayStr]?.adminSalarySnapshot ?? adminSalary;
  const effectiveOvertimeRate = filteredAttendance[selectedDay || todayStr]?.overtimeRateSnapshot ?? overtimeRate;

  // Load paid/deducted days from localStorage (synced with Tính tổng → Chọn ngày đã lấy tiền)
  const loadPaidDayState = useCallback((): { keys: Set<string>; amounts: Record<string, string>; otKeys: Set<string> } => {
    try {
      if (isHaiNgayMode) {
        if (!gardenOwnerId || !workerId) return { keys: new Set(), amounts: {}, otKeys: new Set() };
        const raw = localStorage.getItem(dayDeductKeys.forJob(jobType ?? "hai_ca_phe", gardenOwnerId, workerId));
        if (!raw) return { keys: new Set(), amounts: {}, otKeys: new Set() };
        const parsed = JSON.parse(raw);
        return {
          keys: new Set(Array.isArray(parsed.dayKeys) ? parsed.dayKeys : []),
          amounts: parsed.customAmounts && typeof parsed.customAmounts === "object" ? parsed.customAmounts : {},
          otKeys: new Set(Array.isArray(parsed.otKeys) ? parsed.otKeys : []),
        };
      }
      const pairKey = `w${workerId ?? 0}_g${gardenOwnerId ?? 0}`;
      const rawKeys = localStorage.getItem(`pephan_day_deduct_keys_${pairKey}`);
      const rawAmts = localStorage.getItem(`pephan_day_deduct_amounts_${pairKey}`);
      return {
        keys: new Set(rawKeys ? JSON.parse(rawKeys) : []),
        amounts: rawAmts ? JSON.parse(rawAmts) : {},
        otKeys: new Set(),
      };
    } catch {
      return { keys: new Set(), amounts: {}, otKeys: new Set() };
    }
  }, [isHaiNgayMode, gardenOwnerId, workerId, jobType]);

  const [paidDayState, setPaidDayState] = useState<{ keys: Set<string>; amounts: Record<string, string>; otKeys: Set<string> }>(() => loadPaidDayState());

  useEffect(() => {
    setPaidDayState(loadPaidDayState());
    const onSync = () => setPaidDayState(loadPaidDayState());
    window.addEventListener("pephan:day-deduct-changed", onSync);
    window.addEventListener("storage", onSync);
    return () => {
      window.removeEventListener("pephan:day-deduct-changed", onSync);
      window.removeEventListener("storage", onSync);
    };
  }, [loadPaidDayState]);

  const [workerRowOpen, setWorkerRowOpen] = useState(false);
  const [dupWarn, setDupWarn] = useState<{ dateStr: string; jobLabel: string; pendingFn: () => void } | null>(null);

  const tryMarkWorked = (dateStr: string, doMark: () => void) => {
    const conflict = (allWorkerRecords as any[])?.find((r: any) => r.date === dateStr);
    if (conflict) {
      const conflictJobType = conflict.jobType || "hai_ca_phe";
      const baseLabel = ALL_JOB_TYPES.find(j => j.key === conflictJobType)?.label || conflictJobType;
      // Records in allWorkerRecords for harvest types are always "hái khoán"
      // (hái ngày records live in lc_attendance, not in the records array)
      const jobLabel = (conflictJobType === "hai_ca_phe" || conflictJobType === "hai_tieu")
        ? `${baseLabel} – hái khoán`
        : baseLabel;
      setDupWarn({ dateStr, jobLabel, pendingFn: doMark });
      return;
    }
    doMark();
  };

  const [showOtPanel, setShowOtPanel] = useState(false);
  const [panelHours, setPanelHours] = useState<number>(1);
  const [showRateDialog, setShowRateDialog] = useState(false);
  const [validationMsg, setValidationMsg] = useState<string | null>(null);

  // Worker slot state
  const activeDate = selectedDay || todayStr;
  const [slots, setSlots] = useState<WorkerSlot[]>(() => loadSlots(todayStr));
  const [editingSlotIdx, setEditingSlotIdx] = useState<number | null>(null);
  const [showWorkerSlotsPopup, setShowWorkerSlotsPopup] = useState(false);
  useEffect(() => {
    setSlots(loadSlots(activeDate));
  }, [activeDate]);

  useEffect(() => {
    const onWorkerChanged = () => setSlots(loadSlots(activeDate));
    window.addEventListener("pephan:worker-changed", onWorkerChanged);
    return () => window.removeEventListener("pephan:worker-changed", onWorkerChanged);
  }, [activeDate]);

  const updateSlot = (idx: number, slot: WorkerSlot) => {
    const next = [...slots];
    while (next.length <= idx) next.push({ ...DEFAULT_SLOT });
    next[idx] = slot;
    setSlots(next);
    saveSlots(activeDate, next);
  };

  // Custom salary input state
  const [showCustomSalaryInput, setShowCustomSalaryInput] = useState(false);
  const [customSalaryVal, setCustomSalaryVal] = useState("");
  const customSalaryRef = useRef<HTMLInputElement>(null);
  const [customSalaries, setCustomSalaries] = useState<number[]>(() => {
    try { return JSON.parse(localStorage.getItem("pephan_custom_salaries") || "[]"); }
    catch { return []; }
  });

  // Custom rate input state
  const [showCustomRateInput, setShowCustomRateInput] = useState(false);
  const [customRateVal, setCustomRateVal] = useState("");
  const customRateRef = useRef<HTMLInputElement>(null);
  const [customRates, setCustomRates] = useState<number[]>(() => {
    try { return JSON.parse(localStorage.getItem("pephan_custom_rates") || "[]"); }
    catch { return []; }
  });

  // Custom OT hours input state
  const [showCustomOtHours, setShowCustomOtHours] = useState(false);
  const [customOtHoursVal, setCustomOtHoursVal] = useState("");
  const customOtHoursRef = useRef<HTMLInputElement>(null);
  const [customOtHoursList, setCustomOtHoursList] = useState<number[]>(() => {
    try { return JSON.parse(localStorage.getItem("pephan_custom_ot_hours") || "[]"); }
    catch { return []; }
  });

  const tapInfo = useRef<{ [dateStr: string]: { count: number; timer: ReturnType<typeof setTimeout> | null } }>({});
  const pressTimer = useRef<ReturnType<typeof setTimeout> | null>(null);
  const pressDialogTimer = useRef<ReturnType<typeof setTimeout> | null>(null);
  const longPressJustFired = useRef(false);
  const longPressFired = useRef(false);
  const dialogShown = useRef(false);
  const pressedDateStr = useRef<string | null>(null);

  const [showCustomHoursDialog, setShowCustomHoursDialog] = useState(false);
  const [customHoursDay, setCustomHoursDay] = useState<string | null>(null);
  const [customHoursInput, setCustomHoursInput] = useState(6);

  // Load per-pair admin salary when worker/garden changes
  useEffect(() => {
    const key = makeSalaryKey(workerId, gardenOwnerId);
    if (key) {
      const saved = localStorage.getItem(key);
      if (saved) setAdminSalary(parseInt(saved, 10));
    }
  }, [workerId, gardenOwnerId]);

  // Sync workerCount when selected day changes
  useEffect(() => {
    const targetDay = selectedDay || todayStr;
    const saved = filteredAttendance[targetDay]?.workerCount;
    if (saved && saved >= 1) setWorkerCount(saved);
    else setWorkerCount(1);
  }, [selectedDay]);

  // Auto-save worker count when user changes it
  const handleWorkerCountChange = (newCount: number) => {
    setWorkerCount(newCount);
    if (workerSaveTimer.current) clearTimeout(workerSaveTimer.current);
    setAutoWorkerSaveStatus("saving");
    workerSaveTimer.current = setTimeout(() => {
      const targetDay = selectedDay || todayStr;
      updateDayWorkerCount(targetDay, newCount);
      setAutoWorkerSaveStatus("saved");
      setTimeout(() => setAutoWorkerSaveStatus("idle"), 2000);
    }, 600);
  };

  // Focus custom inputs when shown
  useEffect(() => {
    if (showCustomSalaryInput) setTimeout(() => customSalaryRef.current?.focus(), 80);
  }, [showCustomSalaryInput]);
  useEffect(() => {
    if (showCustomRateInput) setTimeout(() => customRateRef.current?.focus(), 80);
  }, [showCustomRateInput]);
  useEffect(() => {
    if (showCustomOtHours) setTimeout(() => customOtHoursRef.current?.focus(), 80);
  }, [showCustomOtHours]);

  const daysInMonth = getDaysInMonth(new Date(viewYear, viewMonth));
  const firstDayOfWeek = pad(new Date(viewYear, viewMonth, 1).getDay());

  const prevMonth = () => {
    if (viewMonth === 0) { setViewYear(y => y - 1); setViewMonth(11); }
    else setViewMonth(m => m - 1);
  };
  const nextMonth = () => {
    if (viewMonth === 11) { setViewYear(y => y + 1); setViewMonth(0); }
    else setViewMonth(m => m + 1);
  };

  const makeDateStr = (day: number) =>
    `${viewYear}-${String(viewMonth + 1).padStart(2, "0")}-${String(day).padStart(2, "0")}`;

  const showValidation = (msg: string) => {
    setValidationMsg(msg);
    setTimeout(() => setValidationMsg(null), 2500);
  };

  const validateBeforeAttendance = (): boolean => {
    if (!workersFetched || !gardensFetched) { showValidation(t("val_loading")); return false; }
    if (!workerId || !activeWorker)           { showValidation(t("val_need_worker_lc")); return false; }
    if (!gardenOwnerId || !activeGarden)      { showValidation(t("val_need_garden_lc")); return false; }
    return true;
  };

  const handleDayTap = (day: number) => {
    if (longPressJustFired.current) { longPressJustFired.current = false; return; }
    const dateStr = makeDateStr(day);
    if (!tapInfo.current[dateStr]) tapInfo.current[dateStr] = { count: 0, timer: null };
    const info = tapInfo.current[dateStr];
    if (info.timer) { clearTimeout(info.timer); info.timer = null; }
    info.count += 1;

    info.timer = setTimeout(() => {
      const count = info.count;
      info.count = 0;
      info.timer = null;

      if (count === 1) {
        setSelectedDay(prev => prev === dateStr ? null : dateStr);
      } else if (count === 2) {
        if (!validateBeforeAttendance()) return;
        const current = filteredAttendance[dateStr];
        const isFullDay = current?.status === "worked" && current.customHours === undefined;
        if (isFullDay) { unmarkDay(dateStr); }
        else { tryMarkWorked(dateStr, () => markDay(dateStr, "worked", 0, workerCount, undefined, activeWorker?.name, activeGarden?.name, effectiveAdminSalary, effectiveOvertimeRate, isHaiNgayMode ? (jobType ?? undefined) : "lam_cong")); }
        setAutoWorkerSaveStatus("saved");
        setTimeout(() => setAutoWorkerSaveStatus("idle"), 2000);
        setSelectedDay(null);
      } else if (count === 3) {
        if (!validateBeforeAttendance()) return;
        tryMarkWorked(dateStr, () => markDay(dateStr, "worked", 0, workerCount, 4, activeWorker?.name, activeGarden?.name, effectiveAdminSalary, effectiveOvertimeRate, isHaiNgayMode ? (jobType ?? undefined) : "lam_cong"));
        setAutoWorkerSaveStatus("saved");
        setTimeout(() => setAutoWorkerSaveStatus("idle"), 2000);
        setSelectedDay(null);
      } else {
        if (!validateBeforeAttendance()) return;
        setCustomHoursDay(dateStr);
        setCustomHoursInput(6);
        setShowCustomHoursDialog(true);
        setSelectedDay(null);
      }
    }, 380);
  };

  const handlePressStart = (day: number) => {
    const dateStr = makeDateStr(day);
    pressedDateStr.current = dateStr;
    longPressFired.current = false;
    dialogShown.current = false;
    pressTimer.current = setTimeout(() => {
      if (!validateBeforeAttendance()) return;
      const current = filteredAttendance[dateStr];
      longPressJustFired.current = true;
      longPressFired.current = true;
      if (current?.status === "absent") {
        // Already absent → toggle off immediately
        unmarkDay(dateStr);
        longPressFired.current = false;
      } else {
        // Wait 150ms more — if user still holding, show dialog
        pressDialogTimer.current = setTimeout(() => {
          dialogShown.current = true;
          setCustomHoursDay(dateStr);
          setCustomHoursInput(6);
          setShowCustomHoursDialog(true);
        }, 150);
      }
    }, 600);
  };
  const handlePressEnd = () => {
    if (pressTimer.current) clearTimeout(pressTimer.current);
    pressTimer.current = null;
    if (longPressFired.current && !dialogShown.current) {
      // Long-press fired but dialog didn't appear → mark as absent
      if (pressDialogTimer.current) clearTimeout(pressDialogTimer.current);
      pressDialogTimer.current = null;
      const dateStr = pressedDateStr.current;
      if (dateStr) {
        markDay(dateStr, "absent", 0, undefined, undefined, undefined, undefined, undefined, undefined, isHaiNgayMode ? (jobType ?? undefined) : "lam_cong");
      }
    } else {
      if (pressDialogTimer.current) clearTimeout(pressDialogTimer.current);
      pressDialogTimer.current = null;
    }
    longPressFired.current = false;
    dialogShown.current = false;
    pressedDateStr.current = null;
  };

  const handleOvertimeBtn = () => {
    setShowOtPanel(p => !p);
  };

  const confirmOvertime = () => {
    if (!validateBeforeAttendance()) return;
    const targetDate = selectedDay || todayStr;
    const targetRec = filteredAttendance[targetDate];
    if (targetRec?.customHours !== undefined) {
      showValidation(t("ot_blocked_custom"));
      return;
    }
    tryMarkWorked(targetDate, () => markDay(targetDate, "worked", panelHours, workerCount, undefined, activeWorker?.name, activeGarden?.name, adminSalary, overtimeRate, isHaiNgayMode ? (jobType ?? undefined) : "lam_cong"));
    setSelectedDay(null);
    setShowOtPanel(false);
  };

  const saveSalaryPreset = () => {
    const key = makeSalaryKey(workerId, gardenOwnerId);
    if (key) {
      localStorage.setItem(key, adminSalary.toString());
      showValidation(t("admin_salary_saved"));
    } else {
      showValidation(t("admin_salary_need_sel"));
    }
    setShowAdminDialog(false);
  };

  const targetForOt = selectedDay || todayStr;
  const targetForOtRec = filteredAttendance[targetForOt];
  const targetOtActive = targetForOtRec?.status === "worked" && (targetForOtRec?.overtimeHours ?? 0) > 0;
  const targetIsCustomHours = targetForOtRec?.customHours !== undefined;
  const panelDayTotal = (adminSalary + overtimeRate * panelHours) * workerCount;

  const monthPrefix = `${viewYear}-${String(viewMonth + 1).padStart(2, "0")}`;
  const monthEntries = Object.entries(filteredAttendance).filter(([k]) => k.startsWith(monthPrefix));
  const workedCount = monthEntries.filter(([, v]) => v.status === "worked").length;
  const workedDays = monthEntries.reduce((sum, [, v]) => {
    if (v.status !== "worked") return sum;
    if (v.customHours === undefined) return sum + 1;
    if (v.customHours === 4) return sum + 0.5;
    return sum + v.customHours / 8;
  }, 0);
  const workedDaysDisplay = parseFloat(workedDays.toFixed(2));
  const hasPartialDays = workedDaysDisplay !== workedCount;
  const absentDays = monthEntries.filter(([, v]) => v.status === "absent").length;
  const totalOtHours = monthEntries.reduce((s, [, v]) => s + (v.status === "worked" && !v.customHours ? v.overtimeHours : 0), 0);
  const totalIncome = monthEntries.reduce((s, [date, v]) => {
    if (v.status !== "worked") return s;
    const wc = v.workerCount ?? 1;
    const daySalary = v.adminSalarySnapshot ?? adminSalary;
    const dayOtRate = v.overtimeRateSnapshot ?? overtimeRate;
    const slotsTotal = calcSlotsTotalIncome(date, wc, daySalary, dayOtRate);
    return s + (slotsTotal > 0 ? slotsTotal : calcDayIncome(daySalary, dayOtRate, v.overtimeHours, v.customHours) * wc);
  }, 0);

  // Breakdown: base (regular work) vs overtime — uses per-day snapshots
  const baseIncome = monthEntries.reduce((s, [date, v]) => {
    if (v.status !== "worked") return s;
    const wc = v.workerCount ?? 1;
    const daySalary = v.adminSalarySnapshot ?? adminSalary;
    const dayOtRate = v.overtimeRateSnapshot ?? overtimeRate;
    const slotsTotal = calcSlotsTotalIncome(date, wc, daySalary, dayOtRate);
    if (slotsTotal > 0) return s + slotsTotal;
    if (v.customHours !== undefined) {
      return s + (daySalary / 8) * v.customHours * 1000 * wc;
    }
    return s + daySalary * 1000 * wc;
  }, 0);
  const otIncome = totalIncome - baseIncome;

  // Grouped breakdown by salary rate (for multi-rate months)
  const baseByRate = new Map<number, { days: number; income: number }>();
  monthEntries.forEach(([date, v]) => {
    if (v.status !== "worked") return;
    const wc = v.workerCount ?? 1;
    const daySalary = v.adminSalarySnapshot ?? adminSalary;
    const dayOtRate = v.overtimeRateSnapshot ?? overtimeRate;
    const slotsTotal = calcSlotsTotalIncome(date, wc, daySalary, dayOtRate);
    if (!baseByRate.has(daySalary)) baseByRate.set(daySalary, { days: 0, income: 0 });
    const g = baseByRate.get(daySalary)!;
    if (slotsTotal > 0) {
      g.days += 1;
      g.income += slotsTotal;
    } else if (v.customHours !== undefined) {
      g.days += v.customHours / 8;
      g.income += (daySalary / 8) * v.customHours * 1000 * wc;
    } else {
      g.days += 1;
      g.income += daySalary * 1000 * wc;
    }
  });

  // Grouped OT breakdown by OT rate
  const otByRate = new Map<number, { hours: number; income: number }>();
  monthEntries.forEach(([, v]) => {
    if (v.status !== "worked" || !v.overtimeHours || v.customHours !== undefined) return;
    const wc = v.workerCount ?? 1;
    const dayOtRate = v.overtimeRateSnapshot ?? overtimeRate;
    if (!otByRate.has(dayOtRate)) otByRate.set(dayOtRate, { hours: 0, income: 0 });
    const g = otByRate.get(dayOtRate)!;
    g.hours += v.overtimeHours;
    g.income += dayOtRate * v.overtimeHours * 1000 * wc;
  });

  const multiBaseRates = baseByRate.size > 1;
  const multiOtRates = otByRate.size > 1;

  const isCurrentMonth = viewYear === today.getFullYear() && viewMonth === today.getMonth();
  const todayWorked = filteredAttendance[todayStr]?.status === "worked";
  const rawIncomeLc = totalIncome;
  const displayIncome = divideBy ? Math.round(rawIncomeLc / divideBy) : rawIncomeLc;

  // Effective panel hours (custom or preset)
  const effectivePanelHours = showCustomOtHours
    ? (parseFloat(customOtHoursVal) || 0)
    : panelHours;

  return (
    <div className="px-5 pt-2 pb-6 space-y-3.5 md:max-w-2xl md:mx-auto">

      {/* Validation Toast */}
      <AnimatePresence>
        {validationMsg && (
          <motion.div
            initial={{ opacity: 0, y: 20 }}
            animate={{ opacity: 1, y: 0 }}
            exit={{ opacity: 0, y: 20 }}
            className="fixed left-1/2 -translate-x-1/2 z-[9990] max-w-[92vw] px-5 py-2.5 rounded-full text-[13px] font-bold flex items-center gap-2 text-center pointer-events-none"
            style={{ bottom: "calc(max(14px, var(--safe-bottom, 0px)) + 142px)", background: CN.cardInkBg, color: CN.cardInkFg, boxShadow: CN.dockShadow, fontFamily: CN.fontRounded }}
          >
            <IcoAlertCircle className="w-4 h-4 shrink-0" style={{ color: CN.accent }} />
            {validationMsg}
          </motion.div>
        )}
      </AnimatePresence>

      {/* Top control row */}
      <div className="flex items-end gap-2 flex-wrap">
        {isHaiNgayMode ? (
          <div className="flex flex-col items-start gap-1 shrink-0">
            <span className="text-[10px] font-medium pl-1 leading-none" style={{ color: CN.secondary, fontFamily: CN.fontBody }}>{t("hint_switch_job")}</span>
            <button
              onClick={() => setShowJobDialog(true)}
              className="flex items-center gap-1.5 px-3 py-2 rounded-full text-[12px] font-bold transition-transform active:scale-95"
              style={{ background: CN.surface, color: CN.ink, fontFamily: CN.fontRounded }}
            >
              {jobType === "hai_ca_phe" ? <IcoCaPheLogo className="w-4 h-4" /> : jobType === "hai_tieu" ? <IcoTieuLogo className="w-4 h-4" /> : <IcoCongViec className="w-3.5 h-3.5" />}
              <ChevronRight className="w-3.5 h-3.5" style={{ color: CN.tertiary }} />
            </button>
          </div>
        ) : (
          <div className="flex flex-col items-start gap-1 shrink-0">
            <span className="text-[10px] font-medium pl-1 leading-none" style={{ color: CN.secondary, fontFamily: CN.fontBody }}>{t("hint_switch_job")}</span>
            <button
              onClick={() => setShowJobDialog(true)}
              className="flex items-center gap-1.5 px-3.5 py-2 rounded-full text-[12px] font-bold transition-transform active:scale-95"
              style={{ background: CN.surface, color: CN.ink, fontFamily: CN.fontRounded }}
            >
              {jobType === "hai_ca_phe" ? <IcoCoffee className="w-3.5 h-3.5" /> : jobType === "hai_tieu" ? <IcoSprout className="w-3.5 h-3.5" /> : <IcoCongViec className="w-3.5 h-3.5" />}
              {t("lc_label")}
              <ChevronRight className="w-3.5 h-3.5" style={{ color: CN.tertiary }} />
            </button>
          </div>
        )}
        {onToggleMode && (
          <div className="flex flex-col items-center gap-1 shrink-0">
            <span className="text-[10px] font-medium leading-none" style={{ color: CN.secondary, fontFamily: CN.fontBody }}>{t("hint_switch_mode")}</span>
            <div className="flex rounded-full p-1" style={{ background: CN.well }}>
              <button
                onClick={() => haiMode === "ngay" && onToggleMode()}
                className="p-1.5 rounded-full transition-all"
                style={haiMode !== "ngay" ? { background: CN.ink, color: CN.surface } : { color: CN.tertiary }}
              >
                <IcoBox className="w-3.5 h-3.5" />
              </button>
              <button
                onClick={() => haiMode !== "ngay" && onToggleMode()}
                className="p-1.5 rounded-full transition-all"
                style={haiMode === "ngay" ? { background: CN.ink, color: CN.surface } : { color: CN.tertiary }}
              >
                <IcoLich className="w-3.5 h-3.5" />
              </button>
            </div>
          </div>
        )}
        <div className="ml-auto flex items-end gap-1.5 shrink-0">
          <button
            onClick={() => { setShowAdminDialog(true); setShowCustomSalaryInput(false); setCustomSalaryVal(""); }}
            className="flex items-center gap-1 px-3 py-2 rounded-full text-[12px] font-bold tabular-nums transition-transform active:scale-95"
            style={{ background: CN.surface, color: CN.ink, fontFamily: CN.fontRounded }}
          >
            <IcoDollar className="w-3.5 h-3.5" />
            {effectiveAdminSalary}k
          </button>
          <button
            onClick={() => { setShowRateDialog(true); setShowCustomRateInput(false); setCustomRateVal(""); }}
            className="flex items-center gap-1 px-3 py-2 rounded-full text-[12px] font-bold tabular-nums transition-transform active:scale-95"
            style={{ background: CN.surface, color: CN.ink, fontFamily: CN.fontRounded }}
          >
            +{effectiveOvertimeRate}k
          </button>
          <div className="relative flex flex-col items-center">
            <button
              onClick={() => setShowOtMenu(p => !p)}
              className="w-9 h-9 rounded-full flex items-center justify-center transition-transform active:scale-95"
              style={{ background: CN.well, color: CN.ink }}
              title={t("hint_reset")}
            >
              <IcoGear className="w-4 h-4" />
            </button>
            <AnimatePresence>
              {showOtMenu && (
                <>
                  <motion.div
                    initial={{ opacity: 0 }}
                    animate={{ opacity: 1 }}
                    exit={{ opacity: 0 }}
                    onClick={() => setShowOtMenu(false)}
                    className="fixed inset-0 z-40"
                  />
                  <motion.div
                    initial={{ opacity: 0, scale: 0.92, transformOrigin: "top right" }}
                    animate={{ opacity: 1, scale: 1 }}
                    exit={{ opacity: 0, scale: 0.92 }}
                    className="absolute top-11 right-0 rounded-[22px] py-2 w-56 z-50"
                    style={{ background: CN.surface, boxShadow: CN.dockShadow }}
                  >
                    <button
                      onClick={() => { setShowOtMenu(false); setShowEndPeriodConfirm(true); }}
                      className="w-full text-left px-3.5 py-2.5 text-[13px] font-bold transition-colors flex items-center gap-2.5"
                      style={{ color: CN.ink, fontFamily: CN.fontRounded }}
                    >
                      <span
                        className="w-7 h-7 rounded-full flex items-center justify-center shrink-0"
                        style={{ backgroundColor: CN.well, color: CN.ink }}
                      >
                        <IcoLich className="w-4 h-4" />
                      </span>
                      <span className="leading-snug">{t("end_period_menu")}</span>
                    </button>
                    <div className="h-px mx-3 my-1" style={{ background: CN.hairline }} />
                    <button
                      onClick={() => { setShowOtMenu(false); setShowResetConfirm(true); }}
                      className="w-full text-left px-3.5 py-2.5 text-[13px] font-bold transition-colors flex items-center gap-2.5"
                      style={{ color: CN.accent, fontFamily: CN.fontRounded }}
                    >
                      <span
                        className="w-7 h-7 rounded-full flex items-center justify-center shrink-0"
                        style={{ backgroundColor: CN.accentSoft, color: CN.accent }}
                      >
                        <IcoEraser className="w-4 h-4" />
                      </span>
                      <span className="leading-snug">{t("reset_month")}</span>
                    </button>
                  </motion.div>
                </>
              )}
            </AnimatePresence>
          </div>
        </div>
      </div>

      {/* Missing worker/garden warning */}
      {(!workerId || !gardenOwnerId) && (
        <div className="rounded-[22px] p-3.5 flex items-center gap-2.5" style={{ background: CN.accentSoft }}>
          <IcoAlertCircle className="w-4 h-4 shrink-0" style={{ color: CN.accent }} />
          <p className="text-[12px] font-semibold" style={{ color: CN.accent, fontFamily: CN.fontBody }}>
            {!workerId ? t("warn_need_worker_lc") : t("warn_need_garden_lc")}
          </p>
        </div>
      )}

      {/* Corner Nook Month Wall Calendar */}
      <div className="rounded-[30px] p-5 max-w-[550px] mx-auto w-full" style={{ background: CN.surface }}>
        <div className="flex items-center justify-between mb-4">
          <button onClick={prevMonth} className="w-9 h-9 rounded-full flex items-center justify-center active:scale-95 transition-transform" style={{ background: CN.well, color: CN.ink }}>
            <ChevronLeft className="w-4 h-4" strokeWidth={2.2} />
          </button>
          <h3 className="font-extrabold text-[18px] tracking-[-0.015em] capitalize" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
            {t("month_word")} {viewMonth + 1} · {viewYear}
          </h3>
          <button onClick={nextMonth} className="w-9 h-9 rounded-full flex items-center justify-center active:scale-95 transition-transform" style={{ background: CN.well, color: CN.ink }}>
            <ChevronRight className="w-4 h-4" strokeWidth={2.2} />
          </button>
        </div>

        <div className="grid grid-cols-7 mb-1.5">
          {weekLabels.map(d => (
            <div key={d} className="text-center text-[11px] font-bold py-1" style={{ color: CN.tertiary, fontFamily: CN.fontRounded }}>{d}</div>
          ))}
        </div>

        <div className="grid grid-cols-7 gap-1.5">
          {Array.from({ length: firstDayOfWeek }).map((_, i) => (
            <div key={`pad-${i}`} />
          ))}
          {(() => {
            const lastEndedDate = periods.length > 0
              ? periods.reduce((max, p) => (p.endDate > max ? p.endDate : max), periods[0].endDate)
              : null;
            const nextPeriodDates = !isHaiNgayMode
              ? Object.keys(filteredAttendance)
                  .filter(d => !lastEndedDate || d > lastEndedDate)
                  .sort()
              : [];
            const activePeriodStartDate = nextPeriodDates.length > 0 ? nextPeriodDates[0] : null;
            return Array.from({ length: daysInMonth }, (_, i) => {
              const day = i + 1;
              const dateStr = makeDateStr(day);
              const record = filteredAttendance[dateStr];
              const isToday = dateStr === todayStr;
              const isWorked = record?.status === "worked";
              const isAbsent = record?.status === "absent";
              const isHalf = isWorked && record.customHours === 4;
              const isCustom = isWorked && record.customHours !== undefined && record.customHours !== 4;
              const hasOt = isWorked && !record.customHours && record.overtimeHours > 0;
              const isSelected = selectedDay === dateStr;

              const periodIdx = !isHaiNgayMode ? getPeriodIndexForDate(periods, dateStr) : -1;
              const periodColor = periodIdx >= 0 ? true : null;

              const isPeriodEnd = !isHaiNgayMode && periods.some(p => p.endDate === dateStr);
              const isPeriodStart = !isHaiNgayMode && (periods.some(p => p.startDate === dateStr) || dateStr === activePeriodStartDate);

            const tileStyle: React.CSSProperties =
              isWorked && !isHalf && !isCustom && periodColor
                ? { background: CN.ink, color: CN.surface, opacity: 0.86 }
                : isWorked && !isHalf && !isCustom
                ? { background: CN.ink, color: CN.surface }
                : isHalf
                ? { background: CN.well, color: CN.ink }
                : isCustom
                ? { background: CN.text, color: CN.surface }
                : isAbsent
                ? { background: CN.accentSoft, color: CN.accent }
                : isToday
                ? { background: CN.accent, color: "#FFFFFF" }
                : { background: CN.canvas, color: CN.secondary };

            if (isSelected) {
              tileStyle.boxShadow = `0 0 0 2.5px ${CN.accent}`;
            } else if (isToday && record) {
              tileStyle.boxShadow = `0 0 0 2px ${CN.accent}`;
            }

            const deductKey = isHaiNgayMode ? `ngay_${dateStr}` : dateStr;
            const isMarkedPaid = isWorked && paidDayState.keys.has(deductKey);
            let isPaidFull = false;
            let isPaidPartial = false;
            let partialLabel = "";
            if (isMarkedPaid && record) {
              const wc = record.workerCount ?? 1;
              const daySalary = record.adminSalarySnapshot ?? adminSalary;
              const dayOtRate = record.overtimeRateSnapshot ?? overtimeRate;
              const slotsTotal = calcSlotsTotalIncome(dateStr, wc, daySalary, dayOtRate);
              const fullWage = isHaiNgayMode
                ? (slotsTotal > 0
                    ? slotsTotal
                    : (record.customHours !== undefined
                        ? (daySalary / 8) * record.customHours * 1000 * wc
                        : daySalary * 1000 * wc) +
                      (!record.customHours && paidDayState.otKeys.has(deductKey)
                        ? dayOtRate * (record.overtimeHours ?? 0) * 1000 * wc
                        : 0))
                : (slotsTotal > 0 ? slotsTotal : calcDayIncome(daySalary, dayOtRate, record.overtimeHours, record.customHours) * wc);
              const customStr = paidDayState.amounts[deductKey] ?? "";
              const customNum = customStr.trim() !== "" && !isNaN(parseFloat(customStr)) ? parseFloat(customStr) : null;
              const customVnd = customNum !== null && customNum > 0 ? customNum * 1000 : null;
              if (fullWage > 0 && customVnd !== null && customVnd < fullWage) {
                isPaidPartial = true;
                const kVal = Math.round((customVnd / 1000) * 10) / 10;
                partialLabel = `${kVal.toLocaleString("vi-VN", { maximumFractionDigits: 1 })}k`;
              } else {
                isPaidFull = true;
              }
            }

            const slashColor = isToday && !isWorked ? "#FFFFFF" : CN.accent;

            return (
              <button
                key={day}
                onMouseDown={() => handlePressStart(day)}
                onMouseUp={handlePressEnd}
                onMouseLeave={handlePressEnd}
                onTouchStart={() => handlePressStart(day)}
                onTouchEnd={() => { handlePressEnd(); handleDayTap(day); }}
                onClick={() => !('ontouchstart' in window) && handleDayTap(day)}
                className="aspect-square flex flex-col items-center justify-center rounded-[11px] font-bold tabular-nums transition-transform active:scale-95 relative select-none overflow-hidden"
                style={{ ...tileStyle, fontFamily: CN.fontRounded }}
              >
                <span className={cn("text-[13px] leading-none", isPaidFull && "opacity-70")}>{day}</span>
                {isPaidPartial ? (
                  <span
                    className="text-[8.5px] leading-none font-extrabold mt-0.5 truncate max-w-[92%]"
                    style={{ color: CN.accent }}
                  >
                    {partialLabel}
                  </span>
                ) : (
                  <>
                    {isHalf && <span className={cn("text-[8px] leading-none font-extrabold mt-0.5", isPaidFull ? "opacity-55" : "opacity-80")}>½</span>}
                    {isCustom && <span className={cn("text-[8px] leading-none font-bold mt-0.5", isPaidFull ? "opacity-55" : "opacity-80")}>{record.customHours}h</span>}
                    {hasOt && <span className={cn("text-[8px] leading-none font-bold mt-0.5", isPaidFull && "opacity-65")} style={{ color: CN.accent }}>+{record.overtimeHours}h</span>}
                  </>
                )}
                {isPaidFull && (
                  <svg
                    viewBox="0 0 100 100"
                    preserveAspectRatio="none"
                    className="absolute inset-0 w-full h-full pointer-events-none"
                    aria-hidden="true"
                  >
                    <line
                      x1="14"
                      y1="86"
                      x2="86"
                      y2="14"
                      stroke={slashColor}
                      strokeWidth="9"
                      strokeLinecap="round"
                    />
                  </svg>
                )}
                {isPeriodStart && (
                  <ChevronLeft
                    className="absolute left-0.5 top-1/2 -translate-y-1/2 w-3 h-3 pointer-events-none"
                    strokeWidth={3}
                    style={{ color: isToday && !record ? "#FFFFFF" : CN.accent }}
                  />
                )}
                {isPeriodEnd && (
                  <ChevronRight
                    className="absolute right-0.5 top-1/2 -translate-y-1/2 w-3 h-3 pointer-events-none"
                    strokeWidth={3}
                    style={{ color: isToday && !record ? "#FFFFFF" : CN.accent }}
                  />
                )}
              </button>
            );
          });
          })()}
        </div>

        <div className="flex flex-wrap gap-x-3.5 gap-y-1.5 mt-4 justify-center text-[11px] font-medium" style={{ color: CN.secondary, fontFamily: CN.fontBody }}>
          <span className="flex items-center gap-1.5"><span className="w-3 h-3 rounded-[4px] inline-block" style={{ background: CN.ink }}></span>{t("legend_worked")}</span>
          <span className="flex items-center gap-1.5"><span className="w-3 h-3 rounded-[4px] inline-block" style={{ background: CN.well }}></span>{t("legend_half")}</span>
          <span className="flex items-center gap-1.5"><span className="w-3 h-3 rounded-[4px] inline-block" style={{ background: CN.text }}></span>{t("legend_custom_h")}</span>
          <span className="flex items-center gap-1.5"><span className="w-3 h-3 rounded-[4px] inline-block" style={{ background: CN.accentSoft }}></span>{t("legend_absent")}</span>
          <span className="flex items-center gap-1.5"><span className="w-3 h-3 rounded-[4px] inline-block" style={{ background: CN.accent }}></span>{t("legend_today")}</span>
          <span className="flex items-center gap-1.5">
            <span className="w-3 h-3 rounded-[4px] inline-flex items-center justify-center relative overflow-hidden" style={{ background: CN.ink }}>
              <svg viewBox="0 0 100 100" preserveAspectRatio="none" className="w-full h-full">
                <line x1="15" y1="85" x2="85" y2="15" stroke={CN.accent} strokeWidth="18" strokeLinecap="round" />
              </svg>
            </span>
            {t("legend_paid_full")}
          </span>
          <span className="flex items-center gap-1.5">
            <span className="px-1 rounded-[4px] text-[9px] font-extrabold leading-tight" style={{ background: CN.ink, color: CN.accent }}>xxk</span>
            {t("legend_paid_partial")}
          </span>
        </div>
        <p className="text-center text-[11px] mt-1.5" style={{ color: CN.tertiary, fontFamily: CN.fontBody }}>{t("legend_hint")}</p>
      </div>

      {/* Check-in STATUS + Overtime buttons */}
      <div className="flex gap-2.5">
        {isCurrentMonth && (
          <div
            className="flex-1 h-14 rounded-full font-bold text-[14px] flex items-center justify-center gap-2"
            style={todayWorked
              ? { background: CN.ink, color: CN.surface, fontFamily: CN.fontRounded }
              : { background: CN.surface, color: CN.secondary, fontFamily: CN.fontRounded }}
          >
            {todayWorked ? (
              <>
                <Check className="w-5 h-5" style={{ color: CN.accent }} strokeWidth={2.5} />
                {t("already_marked")}
              </>
            ) : (
              <>
                <IcoAlertCircle className="w-5 h-5" style={{ color: CN.tertiary }} />
                {t("not_marked")}
              </>
            )}
          </div>
        )}
        <button
          onClick={targetIsCustomHours ? () => showValidation(t("ot_blocked_custom")) : handleOvertimeBtn}
          className={cn(
            "h-14 px-5 rounded-full font-bold text-[13px] flex flex-col items-center justify-center active:scale-[0.98] transition-all",
            !isCurrentMonth && "flex-1",
            targetIsCustomHours && "opacity-50"
          )}
          style={showOtPanel
            ? { background: CN.accent, color: "#FFFFFF", fontFamily: CN.fontRounded }
            : targetOtActive
              ? { background: CN.accentSoft, color: CN.accent, fontFamily: CN.fontRounded }
              : { background: CN.surface, color: CN.ink, fontFamily: CN.fontRounded }}
        >
          <span className="leading-none">{t("overtime_btn")}</span>
          {selectedDay && (
            <span className="text-[10px] leading-none mt-1 opacity-75 tabular-nums">
              {t("day_num")} {parseInt(selectedDay.split("-")[2])}
            </span>
          )}
        </button>
      </div>

      {/* Overtime inline panel */}
      <AnimatePresence>
        {showOtPanel && (
          <motion.div
            initial={{ opacity: 0, y: -8 }}
            animate={{ opacity: 1, y: 0 }}
            exit={{ opacity: 0, y: -8 }}
            transition={{ duration: 0.18 }}
            className="rounded-[26px] p-4 space-y-3"
            style={{ background: CN.surface }}
          >
            <div>
              <p className="text-[12px] font-semibold mb-2" style={{ color: CN.secondary, fontFamily: CN.fontBody }}>{t("ot_hours_label")}</p>
              <div className="flex gap-2 flex-wrap">
                {OT_HOURS.map(h => (
                  <button key={h} onClick={() => { setPanelHours(h); setShowCustomOtHours(false); setCustomOtHoursVal(""); }}
                    className="flex-1 py-2.5 rounded-full text-[13px] font-bold tabular-nums transition-all min-w-[48px] active:scale-95"
                    style={panelHours === h && !showCustomOtHours
                      ? { background: CN.ink, color: CN.surface, fontFamily: CN.fontRounded }
                      : { background: CN.well, color: CN.ink, fontFamily: CN.fontRounded }}
                  >
                    {h}h
                  </button>
                ))}
                {customOtHoursList.map(h => (
                  <button key={`coh-${h}`} onClick={() => { setPanelHours(h); setShowCustomOtHours(false); setCustomOtHoursVal(""); }}
                    className="flex-1 py-2.5 rounded-full text-[13px] font-bold tabular-nums transition-all min-w-[48px] active:scale-95"
                    style={panelHours === h && !showCustomOtHours
                      ? { background: CN.accent, color: "#FFFFFF", fontFamily: CN.fontRounded }
                      : { background: CN.accentSoft, color: CN.accent, fontFamily: CN.fontRounded }}
                  >
                    {h}h
                  </button>
                ))}
                <button
                  onClick={() => setShowCustomOtHours(p => !p)}
                  className="flex items-center gap-1 px-3.5 py-2.5 rounded-full text-[12px] font-bold transition-all active:scale-95"
                  style={showCustomOtHours
                    ? { background: CN.ink, color: CN.surface, fontFamily: CN.fontRounded }
                    : { background: CN.well, color: CN.secondary, fontFamily: CN.fontRounded }}
                >
                  <Plus className="w-3.5 h-3.5" />
                  {t("custom_hours_btn")}
                </button>
              </div>
              <AnimatePresence>
                {showCustomOtHours && (
                  <motion.div
                    initial={{ opacity: 0, height: 0 }}
                    animate={{ opacity: 1, height: "auto" }}
                    exit={{ opacity: 0, height: 0 }}
                    className="overflow-hidden"
                  >
                    <div className="mt-2.5 flex items-center gap-2">
                      <input
                        ref={customOtHoursRef}
                        type="number"
                        value={customOtHoursVal}
                        onChange={e => setCustomOtHoursVal(e.target.value)}
                        placeholder={t("custom_hours_placeholder")}
                        className="flex-1 h-10 px-4 rounded-full text-[13px] font-bold tabular-nums text-center focus:outline-none"
                        style={{ background: CN.well, color: CN.ink, fontFamily: CN.fontRounded }}
                        min={0}
                        step={0.5}
                        onKeyDown={e => {
                          if (e.key === "Enter") {
                            const val = parseFloat(customOtHoursVal);
                            if (!isNaN(val) && val > 0) {
                              if (!OT_HOURS.includes(val) && !customOtHoursList.includes(val)) {
                                const updated = [...customOtHoursList, val].sort((a, b) => a - b);
                                setCustomOtHoursList(updated);
                                localStorage.setItem("pephan_custom_ot_hours", JSON.stringify(updated));
                              }
                              setPanelHours(val);
                              setShowCustomOtHours(false);
                            }
                          }
                        }}
                      />
                      <span className="text-[12px] font-semibold" style={{ color: CN.secondary }}>{t("hour_label")}</span>
                      <button
                        onClick={() => {
                          const val = parseFloat(customOtHoursVal);
                          if (!isNaN(val) && val > 0) {
                            if (!OT_HOURS.includes(val) && !customOtHoursList.includes(val)) {
                              const updated = [...customOtHoursList, val].sort((a, b) => a - b);
                              setCustomOtHoursList(updated);
                              localStorage.setItem("pephan_custom_ot_hours", JSON.stringify(updated));
                            }
                            setPanelHours(val);
                            setShowCustomOtHours(false);
                          }
                        }}
                        className="h-10 px-4 rounded-full font-bold text-[12px] shrink-0 active:scale-95 transition-transform"
                        style={{ background: CN.ink, color: CN.surface, fontFamily: CN.fontRounded }}
                      >
                        {t("action_add")}
                      </button>
                    </div>
                  </motion.div>
                )}
              </AnimatePresence>
            </div>

            <div className="rounded-[20px] px-4 py-3 flex items-center justify-between" style={{ background: CN.canvas }}>
              <span className="text-[12px] font-medium tabular-nums" style={{ color: CN.secondary, fontFamily: CN.fontBody }}>
                {t("salary_label").replace(":", "")} {effectiveAdminSalary * workerCount}k + {t("overtime_label").replace(":", "")} {effectiveOvertimeRate}k × {effectivePanelHours}{t("ot_hour_unit")}
              </span>
              <span className="text-[18px] font-extrabold tabular-nums" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>{(effectiveAdminSalary + effectiveOvertimeRate * effectivePanelHours) * workerCount}k</span>
            </div>

            <button
              onClick={() => {
                if (!validateBeforeAttendance()) return;
                const targetDate = selectedDay || todayStr;
                const targetRec = filteredAttendance[targetDate];
                if (targetRec?.customHours !== undefined) {
                  showValidation(t("ot_blocked_custom"));
                  return;
                }
                const hours = showCustomOtHours ? (parseFloat(customOtHoursVal) || 0) : panelHours;
                tryMarkWorked(targetDate, () => markDay(targetDate, "worked", hours, workerCount, undefined, activeWorker?.name, activeGarden?.name, effectiveAdminSalary, effectiveOvertimeRate, isHaiNgayMode ? (jobType ?? undefined) : "lam_cong"));
                setSelectedDay(null);
                setShowOtPanel(false);
                setShowCustomOtHours(false);
                setCustomOtHoursVal("");
              }}
              className="w-full h-12 rounded-full font-bold text-[14px] transition-all active:scale-[0.98]"
              style={{ background: CN.accent, color: "#FFFFFF", fontFamily: CN.fontRounded }}
            >
              {selectedDay
                ? `${t("confirm_day")} ${parseInt(selectedDay.split("-")[2])}`
                : t("confirm_today")}
            </button>
          </motion.div>
        )}
      </AnimatePresence>

      {/* Stats */}
      <div className="grid grid-cols-3 gap-2.5">
        <div className="rounded-[24px] p-3.5 text-center" style={{ background: CN.surface }}>
          <p className="text-[28px] font-extrabold tabular-nums leading-none" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>{workedCount}</p>
          {hasPartialDays && (
            <p className="text-[10px] font-semibold tabular-nums leading-none mt-1" style={{ color: CN.secondary }}>({workedDaysDisplay})</p>
          )}
          <p className="text-[11px] font-medium mt-1.5" style={{ color: CN.secondary, fontFamily: CN.fontBody }}>{t("worked_stat")}</p>
        </div>
        <div className="rounded-[24px] p-3.5 text-center" style={{ background: CN.surface }}>
          <p className="text-[28px] font-extrabold tabular-nums leading-none" style={{ color: absentDays > 0 ? CN.accent : CN.ink, fontFamily: CN.fontRounded }}>{absentDays}</p>
          <p className="text-[11px] font-medium mt-1.5" style={{ color: CN.secondary, fontFamily: CN.fontBody }}>{t("absent_stat")}</p>
        </div>
        <div className="rounded-[24px] p-3.5 text-center" style={{ background: CN.surface }}>
          <p className="text-[28px] font-extrabold tabular-nums leading-none" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>{totalOtHours}</p>
          <p className="text-[11px] font-medium mt-1.5" style={{ color: CN.secondary, fontFamily: CN.fontBody }}>{t("ot_stat")}</p>
        </div>
      </div>

      {/* Worker count selector + auto-save status */}
      <div className="rounded-[26px] overflow-hidden" style={{ background: CN.surface }}>
        <div className="flex items-center justify-between px-4 py-3.5 gap-3">
          <div className="flex items-center gap-2.5 min-w-0">
            <span
              className="w-8 h-8 rounded-full flex items-center justify-center shrink-0"
              style={{ backgroundColor: CN.ink, color: CN.inkInverse }}
            >
              <IcoNhom className="w-[18px] h-[18px]" />
            </span>
            <span className="text-[14px] font-bold leading-tight" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
              {t("group_work_toggle")}
            </span>
          </div>
          <Switch
            checked={workerRowOpen}
            onCheckedChange={setWorkerRowOpen}
            className="shrink-0"
          />
        </div>
        <AnimatePresence initial={false}>
          {workerRowOpen && (
            <motion.div
              key="worker-row"
              initial={{ height: 0, opacity: 0 }}
              animate={{ height: "auto", opacity: 1 }}
              exit={{ height: 0, opacity: 0 }}
              transition={{ duration: 0.2 }}
              style={{ overflow: "hidden" }}
            >
              <div className="px-3 pb-3.5">
                <WorkerCountIcons count={workerCount} onChange={handleWorkerCountChange} slots={slots} onLongPress={idx => setEditingSlotIdx(idx)} onOpenSlots={() => setShowWorkerSlotsPopup(true)} t={t} />
                {(autoWorkerSaveStatus === "saving" || autoWorkerSaveStatus === "saved") && (
                  <div className="flex items-center justify-center mt-2">
                    {autoWorkerSaveStatus === "saving" && (
                      <span className="flex items-center gap-1.5 text-[12px] font-medium" style={{ color: CN.secondary }}>
                        <div className="w-3.5 h-3.5 border-2 rounded-full animate-spin" style={{ borderColor: CN.well, borderTopColor: CN.ink }} />
                        {t("auto_saving")}
                      </span>
                    )}
                    {autoWorkerSaveStatus === "saved" && (
                      <span className="flex items-center gap-1.5 text-[12px] font-bold" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                        <CheckCircle className="w-3.5 h-3.5" />
                        {t("auto_saved")}
                      </span>
                    )}
                  </div>
                )}
              </div>
            </motion.div>
          )}
        </AnimatePresence>
      </div>

      {/* Income section */}
      <div className="rounded-[26px] overflow-hidden" style={{ background: CN.surface }}>
        <button
          onClick={() => {
            if (workedCount === 0 && absentDays === 0) return;
            if (!validateBeforeAttendance()) return;
            setShowIncome(!showIncome);
          }}
          disabled={workedCount === 0 && absentDays === 0}
          className={cn(
            "w-full p-4 flex items-center justify-between transition-opacity",
            workedCount === 0 && absentDays === 0 ? "opacity-40 cursor-not-allowed" : "active:opacity-75"
          )}
        >
          <div className="flex items-center gap-2.5 font-bold text-[15px]" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
            <span className="w-8 h-8 rounded-full flex items-center justify-center" style={{ background: CN.accentSoft, color: CN.accent }}>
              <IcoDollar className="w-4 h-4" />
            </span>
            {t("calc_month_income")}
          </div>
          <ChevronRight className={cn("w-4 h-4 transition-transform", showIncome && "rotate-90")} style={{ color: CN.tertiary }} />
        </button>

        <AnimatePresence>
          {showIncome && (
            <motion.div
              initial={{ height: 0, opacity: 0 }}
              animate={{ height: "auto", opacity: 1 }}
              exit={{ height: 0, opacity: 0 }}
              className="overflow-hidden"
            >
              <div className="px-4 pb-4 space-y-3">
                <div className="rounded-[24px] p-5 space-y-2.5 select-none" style={{ background: CN.cardInkBg, color: CN.cardInkFg }}>
                  {multiBaseRates
                    ? Array.from(baseByRate.entries())
                        .sort(([a], [b]) => b - a)
                        .map(([rate, { days, income }]) => (
                          <div key={rate} className="flex items-center justify-between text-[12px]">
                            <span style={{ color: CN.cardInkMuted }}>
                              {parseFloat(days.toFixed(4))} {t("days_unit")} × {rate}k
                            </span>
                            <span className="font-bold tabular-nums">
                              {income.toLocaleString("vi-VN")} đ
                            </span>
                          </div>
                        ))
                    : (
                      <div className="flex items-center justify-between text-[12px]">
                        <span style={{ color: CN.cardInkMuted }}>
                          {workedDaysDisplay} {t("days_unit")} × {effectiveAdminSalary}k
                        </span>
                        <span className="font-bold tabular-nums">
                          {baseIncome.toLocaleString("vi-VN")} đ
                        </span>
                      </div>
                    )
                  }
                  {otIncome > 0 && (
                    multiOtRates
                      ? Array.from(otByRate.entries())
                          .sort(([a], [b]) => b - a)
                          .map(([rate, { hours, income }]) => (
                            <div key={rate} className="flex items-center justify-between text-[12px]">
                              <span style={{ color: CN.cardInkMuted }}>
                                {hours}h {t("ot_hours_short")} × {rate}k
                              </span>
                              <span className="font-bold tabular-nums">
                                +{income.toLocaleString("vi-VN")} đ
                              </span>
                            </div>
                          ))
                      : (
                        <div className="flex items-center justify-between text-[12px]">
                          <span style={{ color: CN.cardInkMuted }}>
                            {totalOtHours}h {t("ot_hours_short")} × {effectiveOvertimeRate}k
                          </span>
                          <span className="font-bold tabular-nums">
                            +{otIncome.toLocaleString("vi-VN")} đ
                          </span>
                        </div>
                      )
                  )}
                  <div className="pt-3" style={{ borderTop: "1px solid rgba(255,255,255,0.12)" }}>
                    <p className="text-[12px] font-semibold mb-1" style={{ color: CN.cardInkMuted }}>{t("month_income")}</p>
                    <p className="text-[32px] font-extrabold tabular-nums leading-none tracking-[-0.02em]" style={{ color: CN.accent, fontFamily: CN.fontRounded }}>
                      {displayIncome.toLocaleString("vi-VN")} đ
                    </p>
                  </div>
                </div>
                <div className="flex items-center gap-2">
                  <Divide className="w-4 h-4 shrink-0" style={{ color: CN.secondary }} />
                  <span className="text-[13px] font-semibold" style={{ color: CN.secondary, fontFamily: CN.fontBody }}>{t("divide_label")}</span>
                  {[2, 3, 4].map(n => (
                    <button key={n} onClick={() => { setDivideBy(divideBy === n ? null : n); setShowCustomDivide(false); setCustomDivideInput(""); }}
                      className="px-4 py-2 rounded-full text-[13px] font-bold tabular-nums transition-all active:scale-95"
                      style={divideBy === n
                        ? { background: CN.ink, color: CN.surface, fontFamily: CN.fontRounded }
                        : { background: CN.well, color: CN.ink, fontFamily: CN.fontRounded }}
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
                      style={{ background: CN.well, color: CN.ink, boxShadow: `0 0 0 2px ${CN.ink}`, fontFamily: CN.fontRounded }}
                    />
                  ) : (
                    <button onClick={() => { setShowCustomDivide(true); setCustomDivideInput(""); }}
                      className="px-3.5 py-2 rounded-full text-[13px] font-bold transition-all active:scale-95"
                      style={divideBy && ![2,3,4].includes(divideBy)
                        ? { background: CN.ink, color: CN.surface, fontFamily: CN.fontRounded }
                        : { background: CN.well, color: CN.ink, fontFamily: CN.fontRounded }}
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
              </div>
            </motion.div>
          )}
        </AnimatePresence>
      </div>

      {/* ===== Dialogs ===== */}

      {/* Worker Slot Dialog */}
      <AnimatePresence>
        {editingSlotIdx !== null && (
          <WorkerSlotDialog
            key={editingSlotIdx}
            slotIdx={editingSlotIdx}
            slot={slots[editingSlotIdx] || DEFAULT_SLOT}
            onSave={slot => updateSlot(editingSlotIdx, slot)}
            onClose={() => setEditingSlotIdx(null)}
            t={t}
          />
        )}
      </AnimatePresence>

      {/* Worker Slots Popup */}
      <AnimatePresence>
        {showWorkerSlotsPopup && (
          <WorkerSlotsPopup
            count={workerCount}
            slots={slots}
            onClose={() => setShowWorkerSlotsPopup(false)}
            onEditSlot={idx => { setShowWorkerSlotsPopup(false); setEditingSlotIdx(idx); }}
            t={t}
            adminSalary={effectiveAdminSalary}
            overtimeRate={effectiveOvertimeRate}
          />
        )}
      </AnimatePresence>

      {/* End Period Confirmation Dialog */}
      <AnimatePresence>
        {showEndPeriodConfirm && (
          <>
            <motion.div initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }}
              onClick={() => setShowEndPeriodConfirm(false)} className="fixed inset-0 bg-black/40 backdrop-blur-[2px] z-40" />
            <motion.div
              initial={{ opacity: 0, scale: 0.92, y: 20 }}
              animate={{ opacity: 1, scale: 1, y: 0 }}
              exit={{ opacity: 0, scale: 0.92, y: 20 }}
              transition={{ type: "spring", damping: 26, stiffness: 280 }}
              className="fixed inset-0 z-50 flex items-center justify-center px-6"
            >
              <div className="rounded-[30px] p-6 w-full max-w-sm" style={{ background: CN.surface, boxShadow: CN.dockShadow }}>
                <div className="flex flex-col items-center text-center gap-3 mb-5">
                  <div className="w-16 h-16 rounded-full flex items-center justify-center" style={{ background: CN.well, color: CN.ink }}>
                    <IcoLich className="w-8 h-8" />
                  </div>
                  <div>
                    <h3 className="font-extrabold text-[19px]" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>{t("end_period_confirm_title")}</h3>
                    <p className="text-[13px] mt-1" style={{ color: CN.secondary, fontFamily: CN.fontBody }}>{t("end_period_confirm_body")}</p>
                  </div>
                </div>
                <div className="flex gap-2.5">
                  <button
                    onClick={() => setShowEndPeriodConfirm(false)}
                    className="flex-1 py-3 rounded-full font-bold text-[14px] transition-all active:scale-95"
                    style={{ background: CN.well, color: CN.ink, fontFamily: CN.fontRounded }}
                  >
                    {t("cancel_btn")}
                  </button>
                  <button
                    onClick={() => {
                      requirePin(() => {
                        const ok = endPeriod(selectedDay || todayStr);
                        setShowEndPeriodConfirm(false);
                        if (!ok) toast.error(t("end_period_no_data"));
                      });
                    }}
                    className="flex-1 py-3 rounded-full font-bold text-[14px] transition-all active:scale-95"
                    style={{ background: CN.ink, color: CN.surface, fontFamily: CN.fontRounded }}
                  >
                    {t("end_period_btn")}
                  </button>
                </div>
              </div>
            </motion.div>
          </>
        )}
      </AnimatePresence>

      {/* Reset Confirmation Dialog */}
      <AnimatePresence>
        {showResetConfirm && (
          <>
            <motion.div initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }}
              onClick={() => setShowResetConfirm(false)} className="fixed inset-0 bg-black/40 backdrop-blur-[2px] z-40" />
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
                    <h3 className="font-extrabold text-[19px]" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>{t("reset_confirm_title")}</h3>
                    <p className="text-[13px] mt-1" style={{ color: CN.secondary, fontFamily: CN.fontBody }}>{t("reset_confirm_body")}</p>
                  </div>
                </div>
                <div className="flex gap-2.5">
                  <button
                    onClick={() => setShowResetConfirm(false)}
                    className="flex-1 py-3 rounded-full font-bold text-[14px] transition-all active:scale-95"
                    style={{ background: CN.well, color: CN.ink, fontFamily: CN.fontRounded }}
                  >
                    {t("cancel_btn")}
                  </button>
                  <button
                    onClick={() => requirePin(() => { resetAll(); setShowResetConfirm(false); })}
                    className="flex-1 py-3 rounded-full font-bold text-[14px] transition-all active:scale-95"
                    style={{ background: CN.accent, color: "#FFFFFF", fontFamily: CN.fontRounded }}
                  >
                    {t("reset_btn")}
                  </button>
                </div>
              </div>
            </motion.div>
          </>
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
                <h3 className="font-extrabold text-[19px]" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>{t("job_dialog_title")}</h3>
                <button onClick={() => setShowJobDialog(false)} className="w-9 h-9 rounded-full flex items-center justify-center" style={{ background: CN.well, color: CN.ink }}><X className="w-4 h-4" strokeWidth={2.2} /></button>
              </div>
              <div className="space-y-2">
                {ALL_JOB_TYPES.map(j => {
                  const isSel = jobType === j.key;
                  return (
                    <button key={j.key} onClick={() => { setJobType(j.key); setShowJobDialog(false); }}
                      className="w-full text-left p-4 rounded-[22px] font-bold transition-all flex items-center gap-3 active:scale-[0.98]"
                      style={{
                        background: isSel ? CN.ink : CN.well,
                        color: isSel ? CN.surface : CN.ink,
                        fontFamily: CN.fontRounded,
                      }}
                    >
                      {j.key === "hai_ca_phe" && <IcoCaPheLogo className="w-6 h-6 shrink-0" />}
                      {j.key === "hai_tieu" && <IcoTieuLogo className="w-6 h-6 shrink-0" />}
                      <span className="flex-1">{j.label}</span>
                      {isSel && <span className="w-6 h-6 rounded-full flex items-center justify-center text-[12px]" style={{ background: CN.accent, color: "#FFFFFF" }}>✓</span>}
                    </button>
                  );
                })}
              </div>
            </motion.div>
          </>
        )}
      </AnimatePresence>

      {/* Admin Salary Dialog */}
      <AnimatePresence>
        {showAdminDialog && (
          <>
            <motion.div initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }}
              onClick={() => setShowAdminDialog(false)} className="fixed inset-0 bg-black/35 backdrop-blur-[2px] z-40" />
            <motion.div
              initial={{ y: "100%" }} animate={{ y: 0 }} exit={{ y: "100%" }}
              transition={{ type: "spring", damping: 28, stiffness: 260 }}
              className="fixed bottom-0 left-1/2 -translate-x-1/2 w-full max-w-md rounded-t-[30px] z-50 p-5 pb-8"
              style={{ background: CN.surface, boxShadow: CN.dockShadow }}
            >
              <div className="w-10 h-1 rounded-full mx-auto mb-3" style={{ background: CN.well }} />
              <div className="flex justify-between items-center mb-2">
                <h3 className="font-extrabold text-[19px]" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>{t("admin_salary_label")}</h3>
                <button onClick={() => setShowAdminDialog(false)} className="w-9 h-9 rounded-full flex items-center justify-center" style={{ background: CN.well, color: CN.ink }}><X className="w-4 h-4" strokeWidth={2.2} /></button>
              </div>
              <div className="flex items-center gap-2 mb-4">
                <span className="text-[12px]" style={{ color: CN.secondary }}>{t("salary_label")} (k)</span>
                <span className="ml-auto text-[12px] font-bold tabular-nums px-3 py-1 rounded-full" style={{ background: CN.well, color: CN.ink, fontFamily: CN.fontRounded }}>
                  {effectiveAdminSalary}k · 1h = {Number((effectiveAdminSalary / 8).toFixed(2))}k
                </span>
              </div>
              <div className="grid grid-cols-4 gap-2 mb-3">
                {ADMIN_SALARIES.map(v => {
                  const isSel = effectiveAdminSalary === v && !customSalaries.includes(v) && !showCustomSalaryInput;
                  return (
                    <button key={v}
                      onClick={() => { setAdminSalary(v); setShowAdminDialog(false); }}
                      className="py-3 rounded-[16px] text-[14px] font-bold tabular-nums transition-all active:scale-95"
                      style={{ background: isSel ? CN.ink : CN.well, color: isSel ? CN.surface : CN.ink, fontFamily: CN.fontRounded }}
                    >
                      {v}k
                    </button>
                  );
                })}
                {customSalaries.map(v => {
                  const isSel = effectiveAdminSalary === v && !showCustomSalaryInput;
                  return (
                    <button key={`cs-${v}`}
                      onClick={() => { setAdminSalary(v); setShowAdminDialog(false); }}
                      className="py-3 rounded-[16px] text-[14px] font-bold tabular-nums transition-all active:scale-95"
                      style={{ background: isSel ? CN.accent : CN.accentSoft, color: isSel ? "#FFFFFF" : CN.accent, fontFamily: CN.fontRounded }}
                    >
                      {v}k
                    </button>
                  );
                })}
                <button
                  onClick={() => setShowCustomSalaryInput(p => !p)}
                  className="py-3 rounded-[16px] text-xl font-bold transition-all flex items-center justify-center active:scale-95"
                  style={{ background: showCustomSalaryInput ? CN.ink : CN.well, color: showCustomSalaryInput ? CN.surface : CN.secondary }}
                >
                  <Plus className="w-5 h-5" />
                </button>
              </div>
              <AnimatePresence>
                {showCustomSalaryInput && (
                  <motion.div
                    initial={{ opacity: 0, height: 0 }}
                    animate={{ opacity: 1, height: "auto" }}
                    exit={{ opacity: 0, height: 0 }}
                    className="overflow-hidden mb-3"
                  >
                    <div className="flex items-center gap-2 pt-1">
                      <input
                        ref={customSalaryRef}
                        type="number"
                        value={customSalaryVal}
                        onChange={e => setCustomSalaryVal(e.target.value)}
                        placeholder={t("custom_salary_placeholder")}
                        className="flex-1 h-11 px-4 rounded-full text-[14px] font-bold tabular-nums text-center focus:outline-none"
                        style={{ background: CN.well, color: CN.ink, fontFamily: CN.fontRounded }}
                        onKeyDown={e => {
                          if (e.key === "Enter") {
                            const val = parseInt(customSalaryVal);
                            if (!isNaN(val) && val > 0) {
                              if (!ADMIN_SALARIES.includes(val) && !customSalaries.includes(val)) {
                                const updated = [...customSalaries, val].sort((a, b) => a - b);
                                setCustomSalaries(updated);
                                localStorage.setItem("pephan_custom_salaries", JSON.stringify(updated));
                              }
                              setAdminSalary(val);
                              setCustomSalaryVal("");
                              setShowCustomSalaryInput(false);
                            }
                          }
                        }}
                      />
                      <span className="text-[13px] font-bold shrink-0" style={{ color: CN.secondary }}>k</span>
                      <button
                        onClick={() => {
                          const val = parseInt(customSalaryVal);
                          if (!isNaN(val) && val > 0) {
                            if (!ADMIN_SALARIES.includes(val) && !customSalaries.includes(val)) {
                              const updated = [...customSalaries, val].sort((a, b) => a - b);
                              setCustomSalaries(updated);
                              localStorage.setItem("pephan_custom_salaries", JSON.stringify(updated));
                            }
                            setAdminSalary(val);
                            setCustomSalaryVal("");
                            setShowCustomSalaryInput(false);
                          }
                        }}
                        className="h-11 px-5 rounded-full font-bold text-[13px] shrink-0 active:scale-95 transition-transform"
                        style={{ background: CN.accent, color: "#FFFFFF", fontFamily: CN.fontRounded }}
                      >
                        {t("action_add")}
                      </button>
                    </div>
                  </motion.div>
                )}
              </AnimatePresence>
              <button
                onClick={saveSalaryPreset}
                className="w-full py-3.5 rounded-full font-bold text-[14px] transition-all flex items-center justify-center gap-2 active:scale-[0.98]"
                style={{ background: CN.ink, color: CN.surface, fontFamily: CN.fontRounded }}
              >
                <Check className="w-4 h-4" />
                {t("save_salary_btn")}
              </button>
            </motion.div>
          </>
        )}
      </AnimatePresence>

      {/* Custom Hours Dialog */}
      <AnimatePresence>
        {showCustomHoursDialog && customHoursDay && (
          <>
            <motion.div initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }}
              onClick={() => setShowCustomHoursDialog(false)} className="fixed inset-0 bg-black/35 backdrop-blur-[2px] z-40" />
            <motion.div
              initial={{ y: "100%" }} animate={{ y: 0 }} exit={{ y: "100%" }}
              transition={{ type: "spring", damping: 28, stiffness: 260 }}
              className="fixed bottom-0 left-1/2 -translate-x-1/2 w-full max-w-md rounded-t-[30px] z-50 p-5 pb-10"
              style={{ background: CN.surface, boxShadow: CN.dockShadow }}
            >
              <div className="w-10 h-1 rounded-full mx-auto mb-3" style={{ background: CN.well }} />
              <div className="flex justify-between items-center mb-1">
                <h3 className="font-extrabold text-[19px]" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>{t("custom_hours_title")}</h3>
                <button onClick={() => setShowCustomHoursDialog(false)} className="w-9 h-9 rounded-full flex items-center justify-center" style={{ background: CN.well, color: CN.ink }}>
                  <X className="w-4 h-4" strokeWidth={2.2} />
                </button>
              </div>
              <p className="text-[12px] mb-5 tabular-nums" style={{ color: CN.secondary, fontFamily: CN.fontBody }}>
                {t("day_num")} {parseInt(customHoursDay.split("-")[2])} — 1{t("ot_hour_unit")} = {Number((effectiveAdminSalary / 8).toFixed(2))}k
              </p>

              <div className="grid grid-cols-7 gap-1.5 mb-5">
                {[1, 2, 3, 4, 5, 6, 7].map(h => (
                  <button
                    key={h}
                    onClick={() => setCustomHoursInput(h)}
                    className="py-3 rounded-[14px] text-[14px] font-bold tabular-nums transition-all active:scale-95"
                    style={customHoursInput === h
                      ? { background: CN.ink, color: CN.surface, fontFamily: CN.fontRounded }
                      : { background: CN.well, color: CN.ink, fontFamily: CN.fontRounded }}
                  >
                    {h}h
                  </button>
                ))}
              </div>

              <div className="rounded-[22px] px-4 py-3.5 mb-4 flex items-center justify-between" style={{ background: CN.canvas }}>
                <span className="text-[13px] tabular-nums" style={{ color: CN.secondary }}>
                  {customHoursInput}{t("ot_hour_unit")} × {Number((effectiveAdminSalary / 8).toFixed(2))}k
                  {workerCount > 1 && <span className="ml-1 font-bold" style={{ color: CN.ink }}>× {workerCount}</span>}
                </span>
                <span className="text-[20px] font-extrabold tabular-nums" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                  {Number(((effectiveAdminSalary / 8) * customHoursInput * workerCount).toFixed(2)).toLocaleString("vi-VN")}k
                </span>
              </div>

              <div className="flex gap-2.5">
                <button
                  onClick={() => setShowCustomHoursDialog(false)}
                  className="flex-1 py-3 rounded-full font-bold text-[14px]"
                  style={{ background: CN.well, color: CN.ink, fontFamily: CN.fontRounded }}
                >
                  {t("cancel_btn")}
                </button>
                <button
                  onClick={() => {
                    if (!validateBeforeAttendance()) return;
                    const _d = customHoursDay!;
                    tryMarkWorked(_d, () => markDay(_d, "worked", 0, workerCount, customHoursInput, activeWorker?.name, activeGarden?.name, effectiveAdminSalary, effectiveOvertimeRate, isHaiNgayMode ? (jobType ?? undefined) : "lam_cong"));
                    setShowCustomHoursDialog(false);
                    setCustomHoursDay(null);
                  }}
                  className="flex-1 py-3 rounded-full font-bold text-[14px] active:scale-95 transition-all"
                  style={{ background: CN.accent, color: "#FFFFFF", fontFamily: CN.fontRounded }}
                >
                  {t("confirm_today")}
                </button>
              </div>
            </motion.div>
          </>
        )}
      </AnimatePresence>

      {/* Overtime Rate Dialog */}
      <AnimatePresence>
        {showRateDialog && (
          <>
            <motion.div initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }}
              onClick={() => setShowRateDialog(false)} className="fixed inset-0 bg-black/35 backdrop-blur-[2px] z-40" />
            <motion.div
              initial={{ y: "100%" }} animate={{ y: 0 }} exit={{ y: "100%" }}
              transition={{ type: "spring", damping: 28, stiffness: 260 }}
              className="fixed bottom-0 left-1/2 -translate-x-1/2 w-full max-w-md rounded-t-[30px] z-50 p-5 pb-8"
              style={{ background: CN.surface, boxShadow: CN.dockShadow }}
            >
              <div className="w-10 h-1 rounded-full mx-auto mb-3" style={{ background: CN.well }} />
              <div className="flex justify-between items-center mb-2">
                <h3 className="font-extrabold text-[19px]" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>{t("ot_rate_label")}</h3>
                <button onClick={() => setShowRateDialog(false)} className="w-9 h-9 rounded-full flex items-center justify-center" style={{ background: CN.well, color: CN.ink }}>
                  <X className="w-4 h-4" strokeWidth={2.2} />
                </button>
              </div>
              <div className="flex items-center justify-end mb-3">
                <span className="text-[12px] font-bold tabular-nums px-3 py-1 rounded-full" style={{ background: CN.well, color: CN.ink, fontFamily: CN.fontRounded }}>
                  1h = {effectiveOvertimeRate}k
                </span>
              </div>
              <div className="grid grid-cols-4 gap-2 mb-3">
                {OVERTIME_RATES.map(v => {
                  const isSel = effectiveOvertimeRate === v && !customRates.includes(v) && !showCustomRateInput;
                  return (
                    <button key={v}
                      onClick={() => { setOvertimeRate(v); setShowRateDialog(false); }}
                      className="py-3 rounded-[16px] text-[14px] font-bold tabular-nums transition-all active:scale-95"
                      style={{ background: isSel ? CN.ink : CN.well, color: isSel ? CN.surface : CN.ink, fontFamily: CN.fontRounded }}
                    >
                      {v}k
                    </button>
                  );
                })}
                {customRates.map(v => {
                  const isSel = effectiveOvertimeRate === v && !showCustomRateInput;
                  return (
                    <button key={`cr-${v}`}
                      onClick={() => { setOvertimeRate(v); setShowRateDialog(false); }}
                      className="py-3 rounded-[16px] text-[14px] font-bold tabular-nums transition-all active:scale-95"
                      style={{ background: isSel ? CN.accent : CN.accentSoft, color: isSel ? "#FFFFFF" : CN.accent, fontFamily: CN.fontRounded }}
                    >
                      {v}k
                    </button>
                  );
                })}
                <button
                  onClick={() => setShowCustomRateInput(p => !p)}
                  className="py-3 rounded-[16px] text-xl font-bold transition-all flex items-center justify-center active:scale-95"
                  style={{ background: showCustomRateInput ? CN.ink : CN.well, color: showCustomRateInput ? CN.surface : CN.secondary }}
                >
                  <Plus className="w-5 h-5" />
                </button>
              </div>
              <AnimatePresence>
                {showCustomRateInput && (
                  <motion.div
                    initial={{ opacity: 0, height: 0 }}
                    animate={{ opacity: 1, height: "auto" }}
                    exit={{ opacity: 0, height: 0 }}
                    className="overflow-hidden"
                  >
                    <div className="flex items-center gap-2 pt-1">
                      <input
                        ref={customRateRef}
                        type="number"
                        value={customRateVal}
                        onChange={e => setCustomRateVal(e.target.value)}
                        placeholder={t("custom_rate_placeholder")}
                        className="flex-1 h-11 px-4 rounded-full text-[14px] font-bold tabular-nums text-center focus:outline-none"
                        style={{ background: CN.well, color: CN.ink, fontFamily: CN.fontRounded }}
                        onKeyDown={e => {
                          if (e.key === "Enter") {
                            const val = parseInt(customRateVal);
                            if (!isNaN(val) && val > 0) {
                              if (!OVERTIME_RATES.includes(val) && !customRates.includes(val)) {
                                const updated = [...customRates, val].sort((a, b) => a - b);
                                setCustomRates(updated);
                                localStorage.setItem("pephan_custom_rates", JSON.stringify(updated));
                              }
                              setOvertimeRate(val);
                              setCustomRateVal("");
                              setShowCustomRateInput(false);
                            }
                          }
                        }}
                      />
                      <span className="text-[13px] font-bold shrink-0" style={{ color: CN.secondary }}>k</span>
                      <button
                        onClick={() => {
                          const val = parseInt(customRateVal);
                          if (!isNaN(val) && val > 0) {
                            if (!OVERTIME_RATES.includes(val) && !customRates.includes(val)) {
                              const updated = [...customRates, val].sort((a, b) => a - b);
                              setCustomRates(updated);
                              localStorage.setItem("pephan_custom_rates", JSON.stringify(updated));
                            }
                            setOvertimeRate(val);
                            setCustomRateVal("");
                            setShowCustomRateInput(false);
                          }
                        }}
                        className="h-11 px-5 rounded-full font-bold text-[13px] shrink-0 active:scale-95 transition-transform"
                        style={{ background: CN.accent, color: "#FFFFFF", fontFamily: CN.fontRounded }}
                      >
                        {t("action_add")}
                      </button>
                    </div>
                  </motion.div>
                )}
              </AnimatePresence>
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
    </div>
  );
}
