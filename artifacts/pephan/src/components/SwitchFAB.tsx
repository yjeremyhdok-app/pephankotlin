import { useState, useEffect, useRef, useMemo } from "react";
import { Check, X } from "lucide-react";
import { motion, AnimatePresence } from "framer-motion";
import { format, parseISO } from "date-fns";
import { useLocation } from "wouter";
import { useT } from "@/hooks/use-language";
import { useAppState } from "@/hooks/use-app-state";
import { useLocalData } from "@/hooks/use-local-data";
import { useGetWorkers, useGetGardenOwners } from "@/lib/local-api-hooks";
import { getRecordPartnerIds } from "@/lib/local-db";
import { IcoHopTac, IcoBack, IcoCheck } from "@/components/icons/AppIcons";
import { sound } from "@/lib/sound";
import { CN } from "@/theme/cornerNook";
import { useWorkerAvatar, useOwnerAvatar } from "@/lib/avatars";

export function WorkerAvatarIcon({
  size = 28,
  inverted = false,
  bgColor,
  iconColor,
  workerId,
  src,
}: {
  size?: number;
  inverted?: boolean;
  bgColor?: string;
  iconColor?: string;
  workerId?: number | null;
  src?: string | null;
}) {
  const storedSrc = useWorkerAvatar(src !== undefined ? null : workerId);
  const avatarSrc = src !== undefined ? src : storedSrc;
  const iconSize = Math.round(size * 0.54);
  if (avatarSrc) {
    return (
      <span
        className="rounded-full overflow-hidden flex items-center justify-center shrink-0"
        style={{
          width: size,
          height: size,
          backgroundColor: bgColor ?? (inverted ? CN.surface : CN.ink),
          boxShadow: inverted ? `0 0 0 1.5px ${CN.surface}` : `0 0 0 1px ${CN.hairline}`,
        }}
      >
        <img
          src={avatarSrc}
          alt=""
          className="w-full h-full object-cover"
          draggable={false}
        />
      </span>
    );
  }
  return (
    <span
      className="rounded-full flex items-center justify-center shrink-0"
      style={{
        width: size,
        height: size,
        backgroundColor: bgColor ?? (inverted ? CN.surface : CN.ink),
        color: iconColor ?? (inverted ? CN.ink : CN.inkInverse),
      }}
    >
      <svg width={iconSize} height={iconSize} viewBox="0 0 24 24" fill="none">
        <circle cx="12" cy="8" r="4.5" fill="currentColor" />
        <path d="M4.5 20.5C4.5 16.63 7.86 13.5 12 13.5C16.14 13.5 19.5 16.63 19.5 20.5" fill="currentColor" />
      </svg>
    </span>
  );
}

export function OwnerAvatarIcon({
  size = 28,
  onWell = false,
  ownerId,
  src,
}: {
  size?: number;
  onWell?: boolean;
  ownerId?: number | null;
  src?: string | null;
}) {
  const storedSrc = useOwnerAvatar(src !== undefined ? null : ownerId);
  const avatarSrc = src !== undefined ? src : storedSrc;
  const iconSize = Math.round(size * 0.54);
  if (avatarSrc) {
    return (
      <span
        className="rounded-full overflow-hidden flex items-center justify-center shrink-0"
        style={{
          width: size,
          height: size,
          backgroundColor: onWell ? CN.surface : CN.well,
          boxShadow: `0 0 0 1.5px ${onWell ? CN.surface : CN.accentSoft}`,
        }}
      >
        <img
          src={avatarSrc}
          alt=""
          className="w-full h-full object-cover"
          draggable={false}
        />
      </span>
    );
  }
  return (
    <span
      className="rounded-full flex items-center justify-center shrink-0"
      style={{
        width: size,
        height: size,
        backgroundColor: onWell ? CN.surface : CN.well,
        color: CN.ink,
      }}
    >
      <svg width={iconSize} height={iconSize} viewBox="0 0 24 24" fill="none">
        <circle cx="11" cy="9.5" r="4" fill="currentColor" />
        <path d="M4 20.5C4 17 7.13 14 11 14C14.87 14 18 17 18 20.5" fill="currentColor" />
        <path d="M15 7.5L16 5L17.8 6.8L19.6 4.5L21 7V10H15V7.5Z" fill={CN.accent} />
      </svg>
    </span>
  );
}

function WorkerFabButtonGraphic({ workerId }: { workerId?: number | null }) {
  const src = useWorkerAvatar(workerId);
  if (src) {
    return (
      <img
        src={src}
        alt=""
        className="w-full h-full rounded-full object-cover"
        draggable={false}
      />
    );
  }
  return (
    <svg width={22} height={22} viewBox="0 0 24 24" fill="none">
      <circle cx="12" cy="8" r="4.5" fill="currentColor" />
      <path d="M4.5 20.5C4.5 16.63 7.86 13.5 12 13.5C16.14 13.5 19.5 16.63 19.5 20.5" fill="currentColor" />
    </svg>
  );
}

function OwnerFabButtonGraphic({ ownerId }: { ownerId?: number | null }) {
  const src = useOwnerAvatar(ownerId);
  if (src) {
    return (
      <img
        src={src}
        alt=""
        className="w-full h-full rounded-full object-cover"
        draggable={false}
      />
    );
  }
  return (
    <svg width={21} height={21} viewBox="0 0 24 24" fill="none">
      <circle cx="11" cy="9.5" r="4" fill="currentColor" />
      <path d="M4 20.5C4 17 7.13 14 11 14C14.87 14 18 17 18 20.5" fill="currentColor" />
      <path d="M15 7.5L16 5L17.8 6.8L19.6 4.5L21 7V10H15V7.5Z" fill={CN.accent} />
    </svg>
  );
}

function loadCombineMode(): { enabled: boolean; jobs: string[] } {
  try { return JSON.parse(localStorage.getItem("pephan_combine_mode") || '{"enabled":false,"jobs":[]}'); }
  catch { return { enabled: false, jobs: [] }; }
}
function getCustomJobLabelFAB(key: string): string {
  try {
    const list: { key: string; label: string }[] = JSON.parse(localStorage.getItem("pephan_custom_hai_khoans") || "[]");
    return list.find(j => j.key === key)?.label ?? key;
  } catch { return key; }
}
function getCustomJobCalcTypeFAB(key: string | null): string | null {
  if (!key || key === "lam_cong" || key === "hai_ca_phe" || key === "hai_tieu") return null;
  try {
    const list: { key: string; calcType?: string }[] = JSON.parse(localStorage.getItem("pephan_custom_hai_khoans") || "[]");
    return list.find(j => j.key === key)?.calcType ?? null;
  } catch { return null; }
}

export function SwitchFAB() {
  const [open, setOpen] = useState(false);
  const [coopMode, setCoopMode] = useState(false);
  const [selectedPartnerIds, setSelectedPartnerIds] = useState<number[]>([]);
  const ref = useRef<HTMLDivElement>(null);
  const t = useT();
  const { workerId, setWorkerId, gardenOwnerId, selectedDate, jobType, selectedPrice } = useAppState();
  const { allRecords, setDayCoopWorkers } = useLocalData();
  const { data: workers } = useGetWorkers();
  const [location] = useLocation();
  const isOnTodayTab = location === "/";
  const isLamCong = jobType === "lam_cong";
  const isHai = jobType === "hai_ca_phe" || jobType === "hai_tieu";
  const isKhoan = jobType !== null && !isLamCong && !isHai;
  const calcType = getCustomJobCalcTypeFAB(jobType);
  const isKgCoopSupported = isOnTodayTab && !isLamCong && (isHai || !calcType || calcType === "kg");
  const normalizedJob = jobType || "hai_ca_phe";

  const workerList = (workers as any[]) ?? [];
  const otherWorkers = useMemo(
    () => workerList.filter((w: any) => w.id !== workerId),
    [workerList, workerId]
  );
  const workerLabel = isLamCong ? t("worker_label_lc") : isKhoan ? t("worker_label_khoan") : t("worker_label");

  const anchorRecord = useMemo(() => {
    if (!workerId || !gardenOwnerId || !isKgCoopSupported) return null;
    return (
      allRecords.find(
        (r) =>
          r.workerId === workerId &&
          r.gardenOwnerId === gardenOwnerId &&
          r.date === selectedDate &&
          (r.jobType || "hai_ca_phe") === normalizedJob &&
          (r.calcType ?? null) === calcType
      ) ?? null
    );
  }, [allRecords, workerId, gardenOwnerId, selectedDate, normalizedJob, calcType, isKgCoopSupported]);

  const currentPartnerIds = useMemo(
    () => (anchorRecord ? getRecordPartnerIds(anchorRecord) : []),
    [anchorRecord]
  );
  const hasCoop = currentPartnerIds.length > 0;

  const formattedDateShort = useMemo(() => {
    try { return format(parseISO(selectedDate), "dd/MM/yyyy"); }
    catch { return selectedDate; }
  }, [selectedDate]);

  useEffect(() => {
    if (!open || !isOnTodayTab) setCoopMode(false);
  }, [open, isOnTodayTab]);

  useEffect(() => {
    const onClickOutside = (e: MouseEvent) => {
      if (ref.current && !ref.current.contains(e.target as Node)) {
        setOpen(false);
        setCoopMode(false);
      }
    };
    document.addEventListener("mousedown", onClickOutside);
    return () => document.removeEventListener("mousedown", onClickOutside);
  }, []);

  const handleOpenCoop = () => {
    sound.tap();
    setSelectedPartnerIds(currentPartnerIds);
    setCoopMode(true);
  };

  const handleTogglePartner = (pid: number) => {
    sound.tap();
    setSelectedPartnerIds((prev) =>
      prev.includes(pid) ? prev.filter((id) => id !== pid) : [...prev, pid]
    );
  };

  const handleSaveCoop = () => {
    if (!workerId || !gardenOwnerId || !anchorRecord) return;
    setDayCoopWorkers({
      workerId,
      gardenOwnerId,
      date: selectedDate,
      jobType: normalizedJob,
      calcType,
      partnerIds: selectedPartnerIds,
      fallbackPricePerKg: selectedPrice,
    });
    window.dispatchEvent(new Event("pephan:records-changed"));
    sound.select();
    setCoopMode(false);
    setOpen(false);
  };

  const handleClearCoop = () => {
    if (!workerId || !gardenOwnerId || !anchorRecord) return;
    setDayCoopWorkers({
      workerId,
      gardenOwnerId,
      date: selectedDate,
      jobType: normalizedJob,
      calcType,
      partnerIds: [],
      fallbackPricePerKg: selectedPrice,
    });
    window.dispatchEvent(new Event("pephan:records-changed"));
    sound.tap();
    setSelectedPartnerIds([]);
    setCoopMode(false);
    setOpen(false);
  };

  return (
    <>
      {open && (
        <div className="fixed inset-0 z-[28] bg-black/25" onClick={() => { setOpen(false); setCoopMode(false); }} />
      )}
      <div
        ref={ref}
        className="pephan-fab fixed z-30 flex flex-col items-end gap-2.5"
        style={{
          right: "max(1.25rem, var(--safe-right, 0px))",
          bottom: "calc(max(14px, var(--safe-bottom, 0px)) + 78px)",
        }}
      >
        <AnimatePresence>
          {open && (
            <motion.div
              initial={{ opacity: 0, y: 10, scale: 0.94 }}
              animate={{ opacity: 1, y: 0, scale: 1 }}
              exit={{ opacity: 0, y: 10, scale: 0.94 }}
              transition={{ duration: 0.16 }}
              className={`rounded-[26px] overflow-hidden p-3 ${coopMode ? "w-64" : "w-60"}`}
              style={{
                backgroundColor: CN.surface,
                boxShadow: CN.dockShadow,
              }}
            >
              {!coopMode ? (
                <>
                  <div className="flex items-center justify-between gap-2 px-1.5 pb-2">
                    <p
                      className="text-[11px] font-bold uppercase tracking-wider truncate"
                      style={{ color: CN.secondary, fontFamily: CN.fontRounded }}
                    >
                      {workerLabel}
                    </p>
                    {isKgCoopSupported && workerId && (
                      <button
                        type="button"
                        onClick={handleOpenCoop}
                        className="inline-flex items-center gap-1 px-2 py-1 rounded-full text-[10.5px] font-extrabold transition-all active:scale-95 shrink-0 cursor-pointer"
                        style={{
                          backgroundColor: hasCoop ? CN.accentSoft : CN.well,
                          color: hasCoop ? CN.accent : CN.ink,
                          fontFamily: CN.fontRounded,
                        }}
                        aria-label={t("coop_harvest_label")}
                      >
                        <IcoHopTac className="w-3.5 h-3.5 shrink-0" />
                        <span>{t("coop_harvest_label")}</span>
                      </button>
                    )}
                  </div>
                  <div className="space-y-1 max-h-60 overflow-y-auto">
                    {workerList.map((w: any) => {
                      const active = workerId === w.id;
                      return (
                        <button
                          key={w.id}
                          type="button"
                          onClick={() => { setWorkerId(w.id); setOpen(false); sound.select(); }}
                          className="w-full flex items-center gap-2.5 px-2 py-2 rounded-[18px] text-[13.5px] font-bold transition-colors cursor-pointer"
                          style={{
                            backgroundColor: active ? CN.well : "transparent",
                            color: CN.ink,
                            fontFamily: CN.fontRounded,
                          }}
                        >
                          <WorkerAvatarIcon size={28} workerId={w.id} />
                          <span className="flex-1 text-left truncate">{w.name}</span>
                          {active && (
                            <span
                              className="w-5 h-5 rounded-full flex items-center justify-center shrink-0"
                              style={{ backgroundColor: CN.ink, color: CN.inkInverse }}
                            >
                              <Check className="w-3 h-3" strokeWidth={3} />
                            </span>
                          )}
                        </button>
                      );
                    })}
                  </div>
                </>
              ) : (
                <>
                  <div className="flex items-center gap-2 px-1 pb-2.5">
                    <button
                      type="button"
                      onClick={() => { sound.tap(); setCoopMode(false); }}
                      className="w-7 h-7 rounded-full flex items-center justify-center shrink-0 active:scale-95 transition-transform cursor-pointer"
                      style={{ backgroundColor: CN.well, color: CN.ink }}
                      aria-label={t("go_back")}
                    >
                      <IcoBack className="w-3.5 h-3.5" />
                    </button>
                    <div className="min-w-0 flex-1">
                      <p
                        className="text-[12.5px] font-extrabold leading-tight truncate flex items-center gap-1"
                        style={{ color: CN.ink, fontFamily: CN.fontRounded }}
                      >
                        <IcoHopTac className="w-3.5 h-3.5 shrink-0" style={{ color: CN.accent }} />
                        <span>{t("coop_harvest_label")}</span>
                      </p>
                      <p
                        className="text-[10.5px] font-semibold tabular-nums leading-tight mt-0.5"
                        style={{ color: CN.secondary, fontFamily: CN.fontBody }}
                      >
                        {formattedDateShort}
                      </p>
                    </div>
                  </div>

                  {!anchorRecord ? (
                    <div
                      className="rounded-[18px] px-3 py-4 text-center"
                      style={{ backgroundColor: CN.canvas }}
                    >
                      <p
                        className="text-[12px] font-semibold leading-snug"
                        style={{ color: CN.secondary, fontFamily: CN.fontBody }}
                      >
                        {t("coop_need_record")}
                      </p>
                    </div>
                  ) : otherWorkers.length === 0 ? (
                    <div
                      className="rounded-[18px] px-3 py-4 text-center"
                      style={{ backgroundColor: CN.canvas }}
                    >
                      <p
                        className="text-[12px] font-semibold leading-snug"
                        style={{ color: CN.secondary, fontFamily: CN.fontBody }}
                      >
                        {t("coop_need_workers")}
                      </p>
                    </div>
                  ) : (
                    <>
                      <div className="space-y-1 max-h-52 overflow-y-auto">
                        {otherWorkers.map((w: any) => {
                          const selected = selectedPartnerIds.includes(w.id);
                          return (
                            <button
                              key={w.id}
                              type="button"
                              onClick={() => handleTogglePartner(w.id)}
                              className="w-full flex items-center gap-2.5 px-2 py-2 rounded-[18px] text-[13.5px] font-bold transition-colors cursor-pointer"
                              style={{
                                backgroundColor: selected ? CN.accentSoft : "transparent",
                                color: CN.ink,
                                fontFamily: CN.fontRounded,
                              }}
                            >
                              <WorkerAvatarIcon
                                size={28}
                                workerId={w.id}
                                bgColor={selected ? CN.accent : undefined}
                                iconColor={selected ? "#FFFFFF" : undefined}
                              />
                              <span className="flex-1 text-left truncate">{w.name}</span>
                              <span
                                className="w-5 h-5 rounded-full flex items-center justify-center shrink-0 transition-colors"
                                style={{
                                  backgroundColor: selected ? CN.accent : CN.well,
                                  color: selected ? "#FFFFFF" : "transparent",
                                }}
                              >
                                <IcoCheck className="w-3 h-3" />
                              </span>
                            </button>
                          );
                        })}
                      </div>

                      <div className="flex items-center gap-2 pt-2.5 mt-2" style={{ borderTop: `1px solid ${CN.hairline}` }}>
                        {hasCoop && (
                          <button
                            type="button"
                            onClick={handleClearCoop}
                            className="flex-1 h-9 rounded-full text-[12px] font-extrabold active:scale-95 transition-transform cursor-pointer"
                            style={{ backgroundColor: CN.well, color: CN.secondary, fontFamily: CN.fontRounded }}
                          >
                            {t("coop_clear_btn")}
                          </button>
                        )}
                        <button
                          type="button"
                          onClick={handleSaveCoop}
                          className="flex-1 h-9 rounded-full text-[12px] font-extrabold active:scale-95 transition-transform cursor-pointer"
                          style={{ backgroundColor: CN.accent, color: "#FFFFFF", fontFamily: CN.fontRounded }}
                        >
                          {t("coop_save_btn")}{selectedPartnerIds.length > 0 ? ` (÷${selectedPartnerIds.length + 1})` : ""}
                        </button>
                      </div>
                    </>
                  )}
                </>
              )}
            </motion.div>
          )}
        </AnimatePresence>

        <motion.button
          type="button"
          whileTap={{ scale: 0.93 }}
          onClick={() => { setOpen(p => !p); sound.tap(); }}
          className="w-12 h-12 rounded-full flex items-center justify-center cursor-pointer relative"
          style={{
            backgroundColor: CN.ink,
            color: CN.inkInverse,
            boxShadow: "0 10px 24px rgba(15, 18, 26, 0.24), 0 3px 8px rgba(15, 18, 26, 0.14)",
            border: `1px solid ${CN.hairline}`,
          }}
          aria-label={workerLabel}
        >
          {open ? (
            <X className="w-5 h-5" strokeWidth={2.5} />
          ) : (
            <WorkerFabButtonGraphic workerId={workerId} />
          )}
          {!open && hasCoop && (
            <span
              className="absolute -top-0.5 -right-0.5 w-3.5 h-3.5 rounded-full"
              style={{ backgroundColor: CN.accent, boxShadow: `0 0 0 2px ${CN.canvas}` }}
            />
          )}
        </motion.button>
      </div>
    </>
  );
}

export function GardenSwitchFAB() {
  const [open, setOpen] = useState(false);
  const ref = useRef<HTMLDivElement>(null);
  const t = useT();
  const { gardenOwnerId, setGardenOwnerId, jobType } = useAppState();
  const { data: gardenOwners } = useGetGardenOwners();
  const isLamCong = jobType === "lam_cong";
  const isHai = jobType === "hai_ca_phe" || jobType === "hai_tieu";
  const isCustomJob = jobType !== null && !isLamCong && !isHai;
  const isKhoanSaoOrHo = (() => {
    if (!isCustomJob || !jobType) return false;
    try {
      const list: { key: string; calcType?: string }[] = JSON.parse(localStorage.getItem("pephan_custom_hai_khoans") || "[]");
      const ct = list.find(j => j.key === jobType)?.calcType;
      return ct === "sao_hecta" || ct === "ho" || ct === "bao" || ct === "san_luong_kg";
    } catch { return false; }
  })();

  const gardenList = (gardenOwners as any[]) ?? [];
  const gardenLabel = isKhoanSaoOrHo ? t("lc_owner_fallback") : isLamCong ? t("garden_label_lc") : t("garden_label");

  useEffect(() => {
    const onClickOutside = (e: MouseEvent) => {
      if (ref.current && !ref.current.contains(e.target as Node)) setOpen(false);
    };
    document.addEventListener("mousedown", onClickOutside);
    return () => document.removeEventListener("mousedown", onClickOutside);
  }, []);

  return (
    <>
      {open && (
        <div className="fixed inset-0 z-[28] bg-black/25" onClick={() => setOpen(false)} />
      )}
      <div
        ref={ref}
        className="pephan-fab-garden fixed z-30 flex flex-col items-end gap-2.5"
        style={{
          right: "calc(max(1.25rem, var(--safe-right, 0px)) + 3.625rem)",
          bottom: "calc(max(14px, var(--safe-bottom, 0px)) + 78px)",
        }}
      >
        <AnimatePresence>
          {open && (
            <motion.div
              initial={{ opacity: 0, y: 10, scale: 0.94 }}
              animate={{ opacity: 1, y: 0, scale: 1 }}
              exit={{ opacity: 0, y: 10, scale: 0.94 }}
              transition={{ duration: 0.16 }}
              className="rounded-[26px] w-56 overflow-hidden p-3"
              style={{
                backgroundColor: CN.surface,
                boxShadow: CN.dockShadow,
              }}
            >
              <p
                className="text-[11px] font-bold uppercase tracking-wider px-2 pb-2"
                style={{ color: CN.secondary, fontFamily: CN.fontRounded }}
              >
                {gardenLabel}
              </p>
              <div className="space-y-1 max-h-60 overflow-y-auto">
                {gardenList.map((g: any) => {
                  const active = gardenOwnerId === g.id;
                  return (
                    <button
                      key={g.id}
                      type="button"
                      onClick={() => { setGardenOwnerId(g.id); setOpen(false); sound.select(); }}
                      className="w-full flex items-center gap-2.5 px-2 py-2 rounded-[18px] text-[13.5px] font-bold transition-colors cursor-pointer"
                      style={{
                        backgroundColor: active ? CN.well : "transparent",
                        color: CN.ink,
                        fontFamily: CN.fontRounded,
                      }}
                    >
                      <OwnerAvatarIcon size={28} onWell={active} ownerId={g.id} />
                      <span className="flex-1 text-left truncate">{g.name}</span>
                      {active && (
                        <span
                          className="w-5 h-5 rounded-full flex items-center justify-center shrink-0"
                          style={{ backgroundColor: CN.ink, color: CN.inkInverse }}
                        >
                          <Check className="w-3 h-3" strokeWidth={3} />
                        </span>
                      )}
                    </button>
                  );
                })}
              </div>
            </motion.div>
          )}
        </AnimatePresence>

        <motion.button
          type="button"
          whileTap={{ scale: 0.93 }}
          onClick={() => { setOpen(p => !p); sound.tap(); }}
          className="w-12 h-12 rounded-full flex items-center justify-center cursor-pointer"
          style={{
            backgroundColor: CN.surface,
            color: CN.ink,
            boxShadow: "0 10px 24px rgba(15, 18, 26, 0.24), 0 3px 8px rgba(15, 18, 26, 0.14)",
            border: `1px solid ${CN.hairline}`,
          }}
          aria-label={gardenLabel}
        >
          {open ? (
            <X className="w-5 h-5" strokeWidth={2.5} />
          ) : (
            <OwnerFabButtonGraphic ownerId={gardenOwnerId} />
          )}
        </motion.button>
      </div>
    </>
  );
}

export function CombineModeFAB() {
  const [open, setOpen] = useState(false);
  const [combineMode, setCombineMode] = useState(loadCombineMode);
  const ref = useRef<HTMLDivElement>(null);
  const t = useT();
  const { jobType, setJobType } = useAppState();

  useEffect(() => {
    const h = () => setCombineMode(loadCombineMode());
    window.addEventListener("pephan:combine-changed", h);
    return () => window.removeEventListener("pephan:combine-changed", h);
  }, []);

  useEffect(() => {
    const onClickOutside = (e: MouseEvent) => {
      if (ref.current && !ref.current.contains(e.target as Node)) setOpen(false);
    };
    document.addEventListener("mousedown", onClickOutside);
    return () => document.removeEventListener("mousedown", onClickOutside);
  }, []);

  if (!combineMode.enabled || combineMode.jobs.length === 0) return null;

  const getLabel = (jk: string) =>
    jk === "lam_cong" ? t("badge_lam_ngay")
    : jk === "hai_ca_phe" ? t("job_hai_ca_phe")
    : jk === "hai_tieu" ? t("job_hai_tieu")
    : getCustomJobLabelFAB(jk);

  return (
    <>
      {open && (
        <div className="fixed inset-0 z-[28] bg-black/25" onClick={() => setOpen(false)} />
      )}
      <div
        ref={ref}
        className="pephan-fab-left fixed z-30 flex flex-col items-start gap-2.5"
        style={{
          left: "max(1.25rem, var(--safe-left, 0px))",
          bottom: "calc(max(14px, var(--safe-bottom, 0px)) + 78px)",
        }}
      >
        <AnimatePresence>
          {open && (
            <motion.div
              initial={{ opacity: 0, y: 10, scale: 0.94 }}
              animate={{ opacity: 1, y: 0, scale: 1 }}
              exit={{ opacity: 0, y: 10, scale: 0.94 }}
              transition={{ duration: 0.16 }}
              className="rounded-[26px] w-56 overflow-hidden p-3"
              style={{
                backgroundColor: CN.surface,
                boxShadow: CN.dockShadow,
              }}
            >
              <p
                className="text-[11px] font-bold uppercase tracking-wider px-2 pb-2"
                style={{ color: CN.secondary, fontFamily: CN.fontRounded }}
              >
                {t("combine_today_title")}
              </p>
              <div className="space-y-1">
                {combineMode.jobs.map((jk) => {
                  const active = jobType === jk;
                  return (
                    <button
                      key={jk}
                      type="button"
                      onClick={() => { setJobType(jk); setOpen(false); sound.select(); }}
                      className="w-full flex items-center gap-2.5 px-3 py-2.5 rounded-[18px] text-[13.5px] font-bold transition-colors cursor-pointer"
                      style={{
                        backgroundColor: active ? CN.well : "transparent",
                        color: CN.ink,
                        fontFamily: CN.fontRounded,
                      }}
                    >
                      <span className="flex-1 text-left truncate">{getLabel(jk)}</span>
                      {active && (
                        <span
                          className="w-5 h-5 rounded-full flex items-center justify-center shrink-0"
                          style={{ backgroundColor: CN.accent, color: "#FFFFFF" }}
                        >
                          <Check className="w-3 h-3" strokeWidth={3} />
                        </span>
                      )}
                    </button>
                  );
                })}
              </div>
            </motion.div>
          )}
        </AnimatePresence>

        <motion.button
          type="button"
          whileTap={{ scale: 0.93 }}
          onClick={() => { setOpen(p => !p); sound.tap(); }}
          className="w-12 h-12 rounded-full flex items-center justify-center cursor-pointer"
          style={{
            backgroundColor: CN.accent,
            color: "#FFFFFF",
            boxShadow: "0 10px 24px rgba(15, 18, 26, 0.24), 0 3px 8px rgba(15, 18, 26, 0.14)",
            border: "1px solid rgba(255,255,255,0.35)",
          }}
          aria-label={t("combine_today_title")}
        >
          {open ? (
            <X className="w-5 h-5" strokeWidth={2.5} />
          ) : (
            <svg width={21} height={21} viewBox="0 0 24 24" fill="none">
              <rect x="4" y="4" width="7" height="7" rx="2.5" fill="currentColor" />
              <rect x="13" y="4" width="7" height="7" rx="2.5" fill="currentColor" fillOpacity="0.65" />
              <rect x="4" y="13" width="7" height="7" rx="2.5" fill="currentColor" fillOpacity="0.65" />
              <rect x="13" y="13" width="7" height="7" rx="2.5" fill="currentColor" fillOpacity="0.65" />
            </svg>
          )}
        </motion.button>
      </div>
    </>
  );
}
