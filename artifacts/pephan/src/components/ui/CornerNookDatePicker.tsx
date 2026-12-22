import { useEffect, useMemo, useState } from "react";
import { createPortal } from "react-dom";
import { AnimatePresence, motion } from "framer-motion";
import { ChevronDown, ChevronLeft, ChevronRight, X } from "lucide-react";
import { CN } from "@/theme/cornerNook";
import { useT } from "@/hooks/use-language";

export function getLocalTodayYmd(): string {
  const now = new Date();
  const y = now.getFullYear();
  const m = String(now.getMonth() + 1).padStart(2, "0");
  const d = String(now.getDate()).padStart(2, "0");
  return `${y}-${m}-${d}`;
}

function formatYmd(year: number, month0: number, day: number): string {
  return `${year}-${String(month0 + 1).padStart(2, "0")}-${String(day).padStart(2, "0")}`;
}

function parseYmdParts(value?: string | null): { year: number; month0: number; day: number } {
  const match = value?.match(/^(\d{4})-(\d{1,2})-(\d{1,2})$/);
  if (match) {
    const year = parseInt(match[1], 10);
    const month0 = parseInt(match[2], 10) - 1;
    const day = parseInt(match[3], 10);
    if (year >= 1900 && year <= 2100 && month0 >= 0 && month0 <= 11 && day >= 1 && day <= 31) {
      return { year, month0, day };
    }
  }
  const now = new Date();
  return { year: now.getFullYear(), month0: now.getMonth(), day: now.getDate() };
}

export function formatDisplayDate(ymd?: string | null): string {
  const { year, month0, day } = parseYmdParts(ymd);
  return `${String(day).padStart(2, "0")}/${String(month0 + 1).padStart(2, "0")}/${year}`;
}

export interface CornerNookDatePickerProps {
  open: boolean;
  value: string;
  onChange: (ymd: string) => void;
  onClose: () => void;
  title?: string;
}

export function CornerNookDatePicker({
  open,
  value,
  onChange,
  onClose,
  title,
}: CornerNookDatePickerProps) {
  const t = useT();
  const todayStr = useMemo(() => getLocalTodayYmd(), [open]);
  const initialParts = useMemo(() => parseYmdParts(value), [value]);

  const [viewYear, setViewYear] = useState(initialParts.year);
  const [viewMonth, setViewMonth] = useState(initialParts.month0);
  const [mode, setMode] = useState<"days" | "months">("days");
  const [direction, setDirection] = useState(0);

  useEffect(() => {
    if (open) {
      const p = parseYmdParts(value);
      setViewYear(p.year);
      setViewMonth(p.month0);
      setMode("days");
      setDirection(0);
    }
  }, [open, value]);

  useEffect(() => {
    if (!open) return;
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === "Escape") onClose();
    };
    window.addEventListener("keydown", onKeyDown);
    return () => window.removeEventListener("keydown", onKeyDown);
  }, [open, onClose]);

  const weekLabels = useMemo(
    () => [
      t("day_mon_s"),
      t("day_tue_s"),
      t("day_wed_s"),
      t("day_thu_s"),
      t("day_fri_s"),
      t("day_sat_s"),
      t("day_sun_s"),
    ],
    [t]
  );

  // Monday-first leading empty cells (0 = Mon, 6 = Sun)
  const firstDayOffset = useMemo(() => {
    const jsDay = new Date(viewYear, viewMonth, 1).getDay();
    return (jsDay + 6) % 7;
  }, [viewYear, viewMonth]);

  const daysInMonth = useMemo(
    () => new Date(viewYear, viewMonth + 1, 0).getDate(),
    [viewYear, viewMonth]
  );

  const goPrevMonth = () => {
    setDirection(-1);
    if (viewMonth === 0) {
      setViewMonth(11);
      setViewYear(y => y - 1);
    } else {
      setViewMonth(m => m - 1);
    }
  };

  const goNextMonth = () => {
    setDirection(1);
    if (viewMonth === 11) {
      setViewMonth(0);
      setViewYear(y => y + 1);
    } else {
      setViewMonth(m => m + 1);
    }
  };

  const handleSelectDay = (day: number) => {
    const ymd = formatYmd(viewYear, viewMonth, day);
    onChange(ymd);
    onClose();
  };

  const handleJumpToday = () => {
    const today = getLocalTodayYmd();
    onChange(today);
    onClose();
  };

  const handleSelectMonth = (monthIdx: number) => {
    setViewMonth(monthIdx);
    setDirection(0);
    setMode("days");
  };

  const normalizedValue = value && /^\d{4}-\d{2}-\d{2}$/.test(value)
    ? value
    : formatYmd(initialParts.year, initialParts.month0, initialParts.day);

  const content = (
    <AnimatePresence>
      {open && (
        <>
          <motion.div
            key="cn-dp-backdrop"
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            transition={{ duration: 0.18 }}
            onClick={onClose}
            className="fixed inset-0 z-[110]"
            style={{ backgroundColor: "rgba(21,23,28,0.42)", backdropFilter: "blur(4px)" }}
          />
          <motion.div
            key="cn-dp-sheet"
            initial={{ y: "100%" }}
            animate={{ y: 0 }}
            exit={{ y: "100%" }}
            transition={{ type: "spring", damping: 30, stiffness: 340 }}
            role="dialog"
            aria-modal="true"
            aria-label={title || t("month_word")}
            className="fixed bottom-0 left-1/2 -translate-x-1/2 w-full max-w-[440px] rounded-t-[30px] z-[120] px-5 pt-3 pb-7 select-none"
            style={{ backgroundColor: CN.surface, fontFamily: CN.fontBody }}
          >
            {/* Grab handle */}
            <div className="flex justify-center mb-3">
              <div className="w-10 h-1.5 rounded-full" style={{ backgroundColor: CN.well }} />
            </div>

            {/* Optional title bar */}
            {title && (
              <div className="flex items-center justify-between mb-3 px-0.5">
                <span
                  className="text-[13px] font-bold"
                  style={{ color: CN.secondary, fontFamily: CN.fontRounded }}
                >
                  {title}
                </span>
                <button
                  type="button"
                  onClick={onClose}
                  aria-label={t("cancel_btn")}
                  className="w-7 h-7 rounded-full flex items-center justify-center active:scale-95 transition-transform"
                  style={{ backgroundColor: CN.well, color: CN.secondary }}
                >
                  <X className="w-3.5 h-3.5" strokeWidth={2.5} />
                </button>
              </div>
            )}

            {/* Header: Month / Year switcher + Prev/Next */}
            <div className="flex items-center justify-between mb-4">
              {mode === "days" ? (
                <button
                  type="button"
                  onClick={goPrevMonth}
                  aria-label="Prev month"
                  className="w-9 h-9 rounded-full flex items-center justify-center active:scale-95 transition-transform shrink-0"
                  style={{ backgroundColor: CN.well, color: CN.ink }}
                >
                  <ChevronLeft className="w-4 h-4" strokeWidth={2.4} />
                </button>
              ) : (
                <button
                  type="button"
                  onClick={() => {
                    setViewYear(y => y - 1);
                  }}
                  aria-label="Prev year"
                  className="w-9 h-9 rounded-full flex items-center justify-center active:scale-95 transition-transform shrink-0"
                  style={{ backgroundColor: CN.well, color: CN.ink }}
                >
                  <ChevronLeft className="w-4 h-4" strokeWidth={2.4} />
                </button>
              )}

              <button
                type="button"
                onClick={() => {
                  setMode(m => (m === "days" ? "months" : "days"));
                }}
                className="flex items-center gap-1.5 px-3.5 py-1.5 rounded-full active:scale-95 transition-all"
                style={{
                  backgroundColor: mode === "months" ? CN.well : "transparent",
                  color: CN.ink,
                  fontFamily: CN.fontRounded,
                }}
              >
                <span className="font-extrabold text-[18px] tracking-[-0.015em] tabular-nums">
                  {mode === "days"
                    ? `${t("month_word")} ${viewMonth + 1} · ${viewYear}`
                    : `${viewYear}`}
                </span>
                <ChevronDown
                  className="w-4 h-4 transition-transform duration-200"
                  strokeWidth={2.5}
                  style={{
                    color: CN.accent,
                    transform: mode === "months" ? "rotate(180deg)" : "rotate(0deg)",
                  }}
                />
              </button>

              {mode === "days" ? (
                <button
                  type="button"
                  onClick={goNextMonth}
                  aria-label="Next month"
                  className="w-9 h-9 rounded-full flex items-center justify-center active:scale-95 transition-transform shrink-0"
                  style={{ backgroundColor: CN.well, color: CN.ink }}
                >
                  <ChevronRight className="w-4 h-4" strokeWidth={2.4} />
                </button>
              ) : (
                <button
                  type="button"
                  onClick={() => {
                    setViewYear(y => y + 1);
                  }}
                  aria-label="Next year"
                  className="w-9 h-9 rounded-full flex items-center justify-center active:scale-95 transition-transform shrink-0"
                  style={{ backgroundColor: CN.well, color: CN.ink }}
                >
                  <ChevronRight className="w-4 h-4" strokeWidth={2.4} />
                </button>
              )}
            </div>

            {/* Body: Day Calendar or Quick Month Grid */}
            <AnimatePresence mode="wait" initial={false}>
              {mode === "days" ? (
                <motion.div
                  key="days-view"
                  initial={{ opacity: 0, scale: 0.98 }}
                  animate={{ opacity: 1, scale: 1 }}
                  exit={{ opacity: 0, scale: 0.98 }}
                  transition={{ duration: 0.14 }}
                >
                  {/* Weekday header */}
                  <div className="grid grid-cols-7 mb-1.5">
                    {weekLabels.map((label, idx) => (
                      <div
                        key={idx}
                        className="text-center text-[11px] font-bold py-1 uppercase"
                        style={{ color: idx === 6 ? CN.accent : CN.tertiary, fontFamily: CN.fontRounded }}
                      >
                        {label}
                      </div>
                    ))}
                  </div>

                  {/* Animated month grid */}
                  <div className="overflow-hidden min-h-[276px]">
                    <AnimatePresence mode="wait" initial={false}>
                      <motion.div
                        key={`${viewYear}-${viewMonth}`}
                        initial={{ opacity: 0, x: direction > 0 ? 28 : direction < 0 ? -28 : 0 }}
                        animate={{ opacity: 1, x: 0 }}
                        exit={{ opacity: 0, x: direction > 0 ? -28 : direction < 0 ? 28 : 0 }}
                        transition={{ duration: 0.16, ease: "easeOut" }}
                        className="grid grid-cols-7 gap-1.5"
                      >
                        {Array.from({ length: firstDayOffset }).map((_, i) => (
                          <div key={`pad-${i}`} className="aspect-square" />
                        ))}
                        {Array.from({ length: daysInMonth }, (_, i) => {
                          const day = i + 1;
                          const dateStr = formatYmd(viewYear, viewMonth, day);
                          const isSelected = dateStr === normalizedValue;
                          const isToday = dateStr === todayStr;

                          const tileStyle: React.CSSProperties = isSelected
                            ? {
                                backgroundColor: CN.ink,
                                color: CN.inkInverse,
                                fontFamily: CN.fontRounded,
                              }
                            : isToday
                            ? {
                                backgroundColor: CN.accentSoft,
                                color: CN.accent,
                                boxShadow: `inset 0 0 0 1.5px ${CN.accent}`,
                                fontFamily: CN.fontRounded,
                              }
                            : {
                                backgroundColor: CN.canvas,
                                color: CN.text,
                                fontFamily: CN.fontRounded,
                              };

                          return (
                            <button
                              key={dateStr}
                              type="button"
                              onClick={() => handleSelectDay(day)}
                              aria-pressed={isSelected}
                              className="relative aspect-square rounded-[14px] flex items-center justify-center text-[15px] font-extrabold tabular-nums transition-transform active:scale-90"
                              style={tileStyle}
                            >
                              {day}
                              {isSelected && isToday && (
                                <span
                                  className="absolute bottom-1.5 left-1/2 -translate-x-1/2 w-1.5 h-1.5 rounded-full"
                                  style={{ backgroundColor: CN.accent }}
                                />
                              )}
                            </button>
                          );
                        })}
                      </motion.div>
                    </AnimatePresence>
                  </div>
                </motion.div>
              ) : (
                <motion.div
                  key="months-view"
                  initial={{ opacity: 0, scale: 0.98 }}
                  animate={{ opacity: 1, scale: 1 }}
                  exit={{ opacity: 0, scale: 0.98 }}
                  transition={{ duration: 0.14 }}
                  className="min-h-[304px] flex flex-col justify-center"
                >
                  <div className="grid grid-cols-3 gap-2.5">
                    {Array.from({ length: 12 }, (_, mIdx) => {
                      const isCurrentView = mIdx === viewMonth;
                      const isThisMonth =
                        viewYear === parseYmdParts(todayStr).year &&
                        mIdx === parseYmdParts(todayStr).month0;

                      return (
                        <button
                          key={mIdx}
                          type="button"
                          onClick={() => handleSelectMonth(mIdx)}
                          className="py-4 px-2 rounded-[20px] text-[14px] font-extrabold tabular-nums active:scale-95 transition-all"
                          style={
                            isCurrentView
                              ? {
                                  backgroundColor: CN.ink,
                                  color: CN.inkInverse,
                                  fontFamily: CN.fontRounded,
                                }
                              : isThisMonth
                              ? {
                                  backgroundColor: CN.accentSoft,
                                  color: CN.accent,
                                  boxShadow: `inset 0 0 0 1.5px ${CN.accent}`,
                                  fontFamily: CN.fontRounded,
                                }
                              : {
                                  backgroundColor: CN.canvas,
                                  color: CN.text,
                                  fontFamily: CN.fontRounded,
                                }
                          }
                        >
                          {t("month_word")} {mIdx + 1}
                        </button>
                      );
                    })}
                  </div>
                </motion.div>
              )}
            </AnimatePresence>

            {/* Footer actions */}
            <div className="flex items-center justify-between gap-2.5 mt-5 pt-3" style={{ borderTop: `1px solid ${CN.hairline}` }}>
              <button
                type="button"
                onClick={handleJumpToday}
                className="flex-1 py-3 rounded-full text-[14px] font-extrabold active:scale-95 transition-transform"
                style={{
                  backgroundColor: CN.well,
                  color: CN.ink,
                  fontFamily: CN.fontRounded,
                }}
              >
                {t("nav_today")}
              </button>
              <button
                type="button"
                onClick={onClose}
                className="flex-1 py-3 rounded-full text-[14px] font-extrabold active:scale-95 transition-transform"
                style={{
                  backgroundColor: CN.ink,
                  color: CN.inkInverse,
                  fontFamily: CN.fontRounded,
                }}
              >
                {t("cancel_btn")}
              </button>
            </div>
          </motion.div>
        </>
      )}
    </AnimatePresence>
  );

  if (typeof document === "undefined") return null;
  return createPortal(content, document.body);
}
