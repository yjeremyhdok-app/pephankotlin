import { useState, useRef, createContext, useContext, useEffect } from "react";
import { format } from "date-fns";
import { useUITheme, OS_THEMES } from "@/hooks/use-ui-theme";
import { useTheme } from "@/hooks/use-theme";
import { useLanguage, useT } from "@/hooks/use-language";
import { ChevronRight, Check, X } from "lucide-react";
import { IcoMauSac, IcoMatTroi, IcoMatTrang, IcoKhoa, IcoBaoMat, IcoBaomatOff, IcoGlobe, IcoXuatDuLieu, IcoNhapDuLieu } from "@/components/icons/AppIcons";
import { useLocalData } from "@/hooks/use-local-data";
import { useLamCong } from "@/hooks/use-lam-cong";
import { useAppState as useGlobalAppState } from "@/hooks/use-app-state";
import { useLocation } from "wouter";
import { cn } from "@/lib/utils";
import { AnimatePresence, motion } from "framer-motion";
import PinDialog from "@/components/PinDialog";
import { BackupWorkerDialog, type BackupDialogMode, type BackupImportOptions } from "@/components/BackupWorkerDialog";
import {
  getCurrentWorkerSummaries,
  exportSelectedBackup,
  parseBackupFile,
  applySelectiveImport,
  type BackupWorkerSummary,
  type ParsedBackup,
  type AppliedImportSummary,
} from "@/lib/backup-selective";
import { hasPin, clearPin } from "@/lib/pin";

const SHOW_THEME_SWITCHER = false;

type AppState = {
  workerId: number | null;
  setWorkerId: (id: number | null) => void;
  gardenOwnerId: number | null;
  setGardenOwnerId: (id: number | null) => void;
  selectedDate: string;
  setSelectedDate: (date: string) => void;
  jobType: string | null;
  setJobType: (type: string | null) => void;
  selectedPrice: number | null;
  setSelectedPrice: (price: number) => void;
  historyHighlight: string | null;
  setHistoryHighlight: (date: string | null) => void;
  workerCount: number;
  setWorkerCount: (count: number) => void;
};

export const AppContext = createContext<AppState | null>(null);

function getUid(): string {
  try { return localStorage.getItem("pephan_current_uid") || "guest"; }
  catch { return "guest"; }
}

const workerKey       = (uid: string) => `pephan_workerId_${uid}`;
const gardenKey       = (uid: string) => `pephan_gardenOwnerId_${uid}`;
const jobKey          = (uid: string) => `pephan_jobType_${uid}`;
const priceKey        = (uid: string, wId: number) => `pephan_price_${uid}_${wId}`;
const workerCountKey  = (uid: string) => `pephan_workerCount_${uid}`;

function loadPriceForWorker(uid: string, id: number | null): number | null {
  if (!id) return null;
  const saved = localStorage.getItem(priceKey(uid, id));
  return saved ? parseFloat(saved) : null;
}

export function AppProvider({ children }: { children: React.ReactNode }) {
  const uid = getUid();

  const [workerId, setWorkerIdState] = useState<number | null>(() => {
    const saved = localStorage.getItem(workerKey(uid));
    return saved ? parseInt(saved, 10) : null;
  });

  const [gardenOwnerId, setGardenOwnerIdState] = useState<number | null>(() => {
    const saved = localStorage.getItem(gardenKey(uid));
    return saved ? parseInt(saved, 10) : null;
  });

  const [selectedDate, setSelectedDate] = useState<string>(() =>
    format(new Date(), "yyyy-MM-dd")
  );

  const [jobType, setJobTypeState] = useState<string | null>(() =>
    localStorage.getItem(jobKey(uid)) || null
  );

  const [selectedPrice, setSelectedPriceState] = useState<number | null>(() => {
    const savedWorker = localStorage.getItem(workerKey(uid));
    const wId = savedWorker ? parseInt(savedWorker, 10) : null;
    return loadPriceForWorker(uid, wId);
  });

  const [historyHighlight, setHistoryHighlight] = useState<string | null>(null);

  const [workerCount, setWorkerCountState] = useState<number>(() => {
    const saved = localStorage.getItem(workerCountKey(uid));
    return saved ? parseInt(saved, 10) : 1;
  });

  const setWorkerId = (id: number | null) => {
    const u = getUid();
    setWorkerIdState(id);
    if (id) localStorage.setItem(workerKey(u), id.toString());
    else localStorage.removeItem(workerKey(u));
    setSelectedPriceState(loadPriceForWorker(u, id));
    window.dispatchEvent(new Event("pephan:worker-changed"));
  };

  const setGardenOwnerId = (id: number | null) => {
    const u = getUid();
    setGardenOwnerIdState(id);
    if (id) localStorage.setItem(gardenKey(u), id.toString());
    else localStorage.removeItem(gardenKey(u));
    window.dispatchEvent(new Event("pephan:garden-changed"));
  };

  const setJobType = (type: string | null) => {
    const u = getUid();
    setJobTypeState(type);
    if (type) localStorage.setItem(jobKey(u), type);
    else localStorage.removeItem(jobKey(u));
  };

  const setSelectedPrice = (price: number) => {
    const u = getUid();
    setSelectedPriceState(price);
    if (workerId) localStorage.setItem(priceKey(u, workerId), price.toString());
  };

  const setWorkerCount = (count: number) => {
    const u = getUid();
    const clamped = Math.min(15, Math.max(1, count));
    setWorkerCountState(clamped);
    localStorage.setItem(workerCountKey(u), clamped.toString());
  };

  useEffect(() => {
    const handleUidChanged = () => {
      const newUid = getUid();
      const savedWorkerRaw = localStorage.getItem(workerKey(newUid));
      const wId = savedWorkerRaw ? parseInt(savedWorkerRaw, 10) : null;
      setWorkerIdState(wId);
      const savedGarden = localStorage.getItem(gardenKey(newUid));
      setGardenOwnerIdState(savedGarden ? parseInt(savedGarden, 10) : null);
      const savedJobType = localStorage.getItem(jobKey(newUid));
      setJobTypeState(savedJobType || null);
      setSelectedPriceState(loadPriceForWorker(newUid, wId));
      setSelectedDate(format(new Date(), "yyyy-MM-dd"));
      const savedCount = localStorage.getItem(workerCountKey(newUid));
      setWorkerCountState(savedCount ? parseInt(savedCount, 10) : 1);
    };
    window.addEventListener("pephan:uid-changed", handleUidChanged);
    return () => window.removeEventListener("pephan:uid-changed", handleUidChanged);
  }, []);

  return (
    <AppContext.Provider
      value={{
        workerId, setWorkerId,
        gardenOwnerId, setGardenOwnerId,
        selectedDate, setSelectedDate,
        jobType, setJobType,
        selectedPrice, setSelectedPrice,
        historyHighlight, setHistoryHighlight,
        workerCount, setWorkerCount,
      }}
    >
      {children}
    </AppContext.Provider>
  );
}

export function useAppState() {
  const context = useContext(AppContext);
  if (!context) throw new Error("useAppState must be used within AppProvider");
  return context;
}

function ThemeColorStrip({ colors }: { colors: string[] }) {
  return (
    <div className="flex gap-1 mt-2">
      {colors.map((c, i) => (
        <div key={i} className="w-5 h-5 rounded-full shadow-sm border border-white/30" style={{ backgroundColor: c }} />
      ))}
    </div>
  );
}



const OS_PALETTE: Record<string, string[]> = {
  ios:       ["#007AFF", "#34C759", "#FF9500", "#AF52DE", "#8E8E93"],
  coloros:   ["#1BA462", "#FF6B35", "#4285F4", "#9C27B0", "#607D8B"],
  harmonyos: ["#1677FF", "#52C41A", "#FA8C16", "#722ED1", "#13C2C2"],
  oneui:     ["#1428A0", "#00BCD4", "#FF5722", "#9C27B0", "#607D8B"],
  hyperos:   ["#FF6900", "#007AFF", "#34C759", "#AF52DE", "#636366"],
  funtouch:  ["#2563EB", "#10B981", "#F59E0B", "#8B5CF6", "#6B7280"],
};

export default function AppSettingsPage() {
  const { preset, osThemeKey, setOSThemeKey } = useUITheme();
  const { theme, setTheme } = useTheme();
  const { language, setLanguage } = useLanguage();
  const t = useT();
  const [, navigate] = useLocation();
  const [pinHasPin, setPinHasPin] = useState(() => hasPin());
  const [showPinCreate, setShowPinCreate] = useState(false);
  const [showPinChange, setShowPinChange] = useState(false);
  const [pinSuccessMsg, setPinSuccessMsg] = useState<string | null>(null);
  const [importStatus, setImportStatus] = useState<{ ok: boolean; msg: string } | null>(null);
  const [showPinVerify, setShowPinVerify] = useState(false);
  const pendingPinAction = useRef<(() => void) | null>(null);

  const { reloadAll, workers: allWorkers, gardenOwners: allGardens, allRecords } = useLocalData();
  const { attendance, adminSalary, overtimeRate } = useLamCong();
  const { setWorkerId, setGardenOwnerId } = useGlobalAppState();

  const [backupDialogOpen, setBackupDialogOpen] = useState(false);
  const [backupDialogMode, setBackupDialogMode] = useState<BackupDialogMode>("export");
  const [dialogWorkers, setDialogWorkers] = useState<BackupWorkerSummary[]>([]);
  const [pendingImport, setPendingImport] = useState<ParsedBackup | null>(null);
  const [importSummary, setImportSummary] = useState<AppliedImportSummary | null>(null);

  const [customAccent, setCustomAccent] = useState(() => localStorage.getItem("pephan_accent_color") || "");


  useEffect(() => {
    if (customAccent) {
      document.documentElement.style.setProperty("--color-primary", customAccent);
    }
  }, [customAccent]);

  const requirePin = (action: () => void) => {
    if (hasPin()) {
      pendingPinAction.current = action;
      setShowPinVerify(true);
    } else {
      action();
    }
  };

  const handleExport = () => {
    const summaries = getCurrentWorkerSummaries(allWorkers, allGardens, allRecords);
    setDialogWorkers(summaries);
    setPendingImport(null);
    setImportSummary(null);
    setBackupDialogMode("export");
    setBackupDialogOpen(true);
  };

  const handleConfirmExport = (selectedIds: number[], selectAll: boolean) => {
    const result = exportSelectedBackup({
      allWorkers,
      allGardens,
      allRecords,
      selectedWorkerIds: selectedIds,
      selectAll,
      attendance,
      adminSalary,
      overtimeRate,
    });
    setBackupDialogOpen(false);
    setImportStatus({
      ok: true,
      msg: language === "ede"
        ? `Êpôr leh: ${result.fileName}`
        : selectAll
          ? "Đã xuất toàn bộ dữ liệu!"
          : `Đã xuất dữ liệu (${result.exportedWorkers} người làm)!`,
    });
    setTimeout(() => setImportStatus(null), 4000);
  };

  const handleImportFile = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    e.target.value = "";
    const parsedResult = await parseBackupFile(file);
    if (!parsedResult.ok) {
      setImportStatus({ ok: false, msg: parsedResult.error });
      setTimeout(() => setImportStatus(null), 4000);
      return;
    }
    setPendingImport(parsedResult.data);
    setDialogWorkers(parsedResult.data.workerSummaries);
    setImportSummary(null);
    setBackupDialogMode("import");
    setBackupDialogOpen(true);
  };

  const handleConfirmImport = (selectedIds: number[], selectAll: boolean, options: BackupImportOptions) => {
    if (!pendingImport) return;
    const summary = applySelectiveImport({
      parsed: pendingImport,
      selectedWorkerIds: selectedIds,
      selectAll,
      includePin: options.includePin,
      includeAdvances: options.includeAdvances,
    });
    reloadAll();
    setPinHasPin(hasPin());
    if (summary.primaryWorkerId != null) setWorkerId(summary.primaryWorkerId);
    if (summary.primaryGardenOwnerId != null) setGardenOwnerId(summary.primaryGardenOwnerId);
    window.dispatchEvent(new Event("pephan:uid-changed"));
    window.dispatchEvent(new Event("pephan:records-changed"));
    window.dispatchEvent(new Event("pephan:worker-changed"));
    window.dispatchEvent(new Event("pephan:garden-changed"));

    setImportSummary(summary);
    setBackupDialogMode("import-summary");
    setImportStatus({ ok: true, msg: t("import_success") });
    setTimeout(() => setImportStatus(null), 4000);
  };

  const themeLabel: Record<string, string> = {
    ios: "iOS 18 Style",
    coloros: "ColorOS 15 Style",
    harmonyos: "HarmonyOS 4 Style",
    oneui: "One UI 7 Style",
    hyperos: "HyperOS 2 Style",
    funtouch: "Funtouch OS 15 Style",
  };

  const fontLabel: Record<string, string> = {
    ios: "SF Pro Display",
    coloros: "Poppins / OPPO Sans",
    harmonyos: "Noto Sans / HarmonyOS Sans",
    oneui: "Roboto / Samsung One",
    hyperos: "Roboto / MiSans",
    funtouch: "Inter",
  };

  const radiusLabel: Record<string, string> = {
    ios: "16pt (iOS Standard)",
    coloros: "20px (ColorOS Rounded)",
    harmonyos: "16px (HarmonyOS)",
    oneui: "28px (One UI Extra Round)",
    hyperos: "14px (HyperOS Sharp)",
    funtouch: "20px (Funtouch Smooth)",
  };

  const shadowLabel: Record<string, string> = {
    ios: "Bóng nhẹ (Soft Shadow)",
    coloros: "Glassmorphism + Soft Shadow",
    harmonyos: "Background Blur + Soft Shadow",
    oneui: "Rất nhẹ / Minimal Shadow",
    hyperos: "Sắc nét + Subtle Shadow",
    funtouch: "Floating Shadow",
  };

  const navLabel: Record<string, string> = {
    ios: "Frosted Glass (Kính mờ)",
    coloros: "Floating Notch Bar",
    harmonyos: "Frosted Glass + Blur",
    oneui: "Clean Flat Bar",
    hyperos: "Flat Clean Bar",
    funtouch: "Floating Notch Bar",
  };

  const palette = OS_PALETTE[osThemeKey] ?? OS_PALETTE["funtouch"];

  return (
    <>
    <div className="px-4 pt-2 pb-32 space-y-4 md:p-6 md:max-w-2xl md:mx-auto" style={{ fontFamily: "var(--font-sans)" }}>
      <h2
        className="text-[32px] font-extrabold leading-[1.05] tracking-[-0.025em] px-1"
        style={{ color: "var(--cn-ink)", fontFamily: "var(--font-display)" }}
      >
        {t("menu_app_settings")}
      </h2>

      {/* ── QUICK THEME SWITCH ────────────────────────────────────── */}
      {SHOW_THEME_SWITCHER && (
        <section className="rounded-[28px] overflow-hidden p-4 space-y-3" style={{ backgroundColor: "var(--cn-surface)" }}>
          <p className="font-extrabold text-[16px] px-1" style={{ color: "var(--cn-ink)", fontFamily: "var(--font-display)" }}>
            {t("theme_switch_title")}
          </p>

          <div className="grid grid-cols-3 gap-2">
            {OS_THEMES.map((item) => {
              const isSelected = osThemeKey === item.key;
              return (
                <button
                  key={item.key}
                  type="button"
                  onClick={() => setOSThemeKey(item.key)}
                  className="flex flex-col items-center gap-2 p-3 rounded-[22px] transition-transform active:scale-95 cursor-pointer"
                  style={{
                    backgroundColor: isSelected ? "var(--cn-ink)" : "var(--cn-canvas)",
                    color: isSelected ? "var(--cn-ink-inverse)" : "var(--cn-ink)",
                  }}
                >
                  <div
                    className="w-10 h-10 rounded-full flex items-center justify-center"
                    style={{
                      backgroundColor: isSelected ? "var(--cn-accent)" : "var(--cn-well)",
                      color: isSelected ? "#FFFFFF" : "var(--cn-ink)",
                      fontFamily: "var(--font-display)",
                    }}
                  >
                    {isSelected
                      ? <Check className="w-5 h-5" strokeWidth={3} />
                      : <span className="font-black text-sm">{item.brandLetter}</span>
                    }
                  </div>
                  <span className="text-[11px] font-extrabold text-center leading-tight" style={{ fontFamily: "var(--font-display)" }}>
                    {t(`theme_color_${item.key}` as Parameters<typeof t>[0])}
                  </span>
                </button>
              );
            })}
          </div>
        </section>
      )}

      {/* ── LIGHT / DARK MODE ─────────────────────────────────────── */}
      <section className="rounded-[28px] p-4 space-y-3" style={{ backgroundColor: "var(--cn-surface)" }}>
        <p className="font-extrabold text-[16px] px-1" style={{ color: "var(--cn-ink)", fontFamily: "var(--font-display)" }}>
          {t("display_mode_title")}
        </p>
        <div className="flex gap-2.5">
          {[
            { value: "light" as const, icon: <IcoMatTroi className="w-6 h-6" />, label: t("light_mode"), desc: t("light_mode_desc") },
            { value: "dark"  as const, icon: <IcoMatTrang className="w-6 h-6" />, label: t("dark_mode"),  desc: t("dark_mode_desc") },
          ].map((opt) => {
            const active = theme === opt.value;
            return (
              <button
                key={opt.value}
                type="button"
                onClick={() => setTheme(opt.value)}
                className="flex-1 flex flex-col items-center gap-1.5 py-4 px-3 rounded-[22px] text-[14px] font-extrabold transition-transform active:scale-95 cursor-pointer"
                style={{
                  backgroundColor: active ? "var(--cn-ink)" : "var(--cn-canvas)",
                  color: active ? "var(--cn-ink-inverse)" : "var(--cn-ink)",
                  fontFamily: "var(--font-display)",
                }}
              >
                {opt.icon}
                <span>{opt.label}</span>
                <span
                  className="text-[11px] font-medium"
                  style={{ color: active ? "var(--cn-card-ink-muted)" : "var(--cn-secondary)" }}
                >
                  {opt.desc}
                </span>
              </button>
            );
          })}
        </div>
      </section>

      {/* ── LANGUAGE SELECTION ────────────────────────────────────── */}
      <section className="rounded-[28px] p-4 space-y-3" style={{ backgroundColor: "var(--cn-surface)" }}>
        <div className="px-1">
          <p className="font-extrabold text-[16px]" style={{ color: "var(--cn-ink)", fontFamily: "var(--font-display)" }}>
            {t("lang_section_title")}
          </p>
          <p className="text-[12.5px] font-medium mt-0.5" style={{ color: "var(--cn-secondary)" }}>
            {t("lang_section_sub")}
          </p>
        </div>
        <div className="flex gap-2.5">
          {[
            { value: "vi" as const,  label: t("lang_vi_label"),  sub: t("lang_vi_sub"),  code: "VI" },
            { value: "ede" as const, label: t("lang_ede_label"), sub: t("lang_ede_sub"), code: "RAD" },
          ].map((lang) => {
            const isActive = language === lang.value;
            return (
              <button
                key={lang.value}
                type="button"
                onClick={() => setLanguage(lang.value)}
                className="flex-1 flex flex-col items-center gap-1.5 py-4 px-3 rounded-[22px] transition-transform active:scale-95 cursor-pointer"
                style={{
                  backgroundColor: isActive ? "var(--cn-ink)" : "var(--cn-canvas)",
                  color: isActive ? "var(--cn-ink-inverse)" : "var(--cn-ink)",
                }}
              >
                <div
                  className="w-11 h-11 rounded-full flex items-center justify-center font-extrabold text-[13px]"
                  style={{
                    backgroundColor: isActive ? "rgba(255,255,255,0.14)" : "var(--cn-well)",
                    color: isActive ? "var(--cn-ink-inverse)" : "var(--cn-ink)",
                    fontFamily: "var(--font-display)",
                  }}
                >
                  {lang.code}
                </div>
                <span className="font-extrabold text-[14.5px]" style={{ fontFamily: "var(--font-display)" }}>{lang.label}</span>
                <span
                  className="text-[11px] font-medium"
                  style={{ color: isActive ? "var(--cn-card-ink-muted)" : "var(--cn-secondary)" }}
                >
                  {lang.sub}
                </span>
              </button>
            );
          })}
        </div>
      </section>

      {/* ── Xuất / Nhập dữ liệu ───────────────────────────────── */}
      <section className="rounded-[28px] overflow-hidden p-4 space-y-3" style={{ backgroundColor: "var(--cn-surface)" }}>
        <div className="px-1">
          <p className="font-extrabold text-[16px]" style={{ color: "var(--cn-ink)", fontFamily: "var(--font-display)" }}>
            {t("backup_section_title")}
          </p>
          <p className="text-[12.5px] font-medium mt-0.5" style={{ color: "var(--cn-secondary)" }}>
            {t("backup_section_sub")}
          </p>
        </div>

        <div className="space-y-2">
          {importStatus && (
            <div
              className="flex items-center gap-2 px-4 py-3 rounded-[20px] text-[13px] font-bold"
              style={{
                backgroundColor: importStatus.ok ? "var(--cn-well)" : "var(--cn-accent-soft)",
                color: importStatus.ok ? "var(--cn-ink)" : "var(--cn-accent)",
                fontFamily: "var(--font-display)",
              }}
            >
              {importStatus.ok ? <Check className="w-4 h-4 shrink-0" /> : <X className="w-4 h-4 shrink-0" />}
              <span className="flex-1 min-w-0">{importStatus.msg}</span>
            </div>
          )}

          <button
            type="button"
            onClick={() => requirePin(handleExport)}
            className="w-full flex items-center gap-3.5 p-3.5 rounded-[22px] transition-transform active:scale-[0.98] cursor-pointer"
            style={{ backgroundColor: "var(--cn-canvas)" }}
          >
            <div className="w-11 h-11 rounded-full flex items-center justify-center shrink-0" style={{ backgroundColor: "var(--cn-surface)", color: "var(--cn-ink)" }}>
              <IcoXuatDuLieu className="w-[22px] h-[22px]" />
            </div>
            <div className="text-left flex-1 min-w-0">
              <p className="font-extrabold text-[15px]" style={{ color: "var(--cn-ink)", fontFamily: "var(--font-display)" }}>{t("export_btn_title")}</p>
              <p className="text-[12px] font-medium mt-0.5" style={{ color: "var(--cn-secondary)" }}>{t("export_btn_sub")}</p>
            </div>
            <ChevronRight className="w-4 h-4 shrink-0" style={{ color: "var(--cn-tertiary)" }} />
          </button>

          <label
            className="w-full flex items-center gap-3.5 p-3.5 rounded-[22px] cursor-pointer transition-transform active:scale-[0.98]"
            style={{ backgroundColor: "var(--cn-canvas)" }}
          >
            <div className="w-11 h-11 rounded-full flex items-center justify-center shrink-0" style={{ backgroundColor: "var(--cn-surface)", color: "var(--cn-ink)" }}>
              <IcoNhapDuLieu className="w-[22px] h-[22px]" />
            </div>
            <div className="text-left flex-1 min-w-0">
              <p className="font-extrabold text-[15px]" style={{ color: "var(--cn-ink)", fontFamily: "var(--font-display)" }}>{t("import_btn_title")}</p>
              <p className="text-[12px] font-medium mt-0.5" style={{ color: "var(--cn-secondary)" }}>{t("import_btn_sub")}</p>
            </div>
            <ChevronRight className="w-4 h-4 shrink-0" style={{ color: "var(--cn-tertiary)" }} />
            <input type="file" accept=".json" onChange={handleImportFile} className="hidden" />
          </label>
        </div>
      </section>

      {/* ── PASSCODE ──────────────────────────────────────────────── */}
      <section className="rounded-[28px] p-4 space-y-3" style={{ backgroundColor: "var(--cn-surface)" }}>
        <div className="px-1">
          <p className="font-extrabold text-[16px]" style={{ color: "var(--cn-ink)", fontFamily: "var(--font-display)" }}>
            {t("pin_section")}
          </p>
          <p className="text-[12.5px] font-medium mt-0.5" style={{ color: "var(--cn-secondary)" }}>
            {t("pin_section_desc")}
          </p>
        </div>

        <div
          className="flex items-center gap-3.5 p-3.5 rounded-[22px]"
          style={{ backgroundColor: "var(--cn-canvas)" }}
        >
          <div
            className="w-10 h-10 rounded-full flex items-center justify-center shrink-0"
            style={{ backgroundColor: "var(--cn-surface)", color: pinHasPin ? "var(--cn-ink)" : "var(--cn-secondary)" }}
          >
            {pinHasPin
              ? <IcoBaoMat className="w-5 h-5" />
              : <IcoBaomatOff className="w-5 h-5" />}
          </div>
          <span
            className="text-[14px] font-bold flex-1"
            style={{ color: pinHasPin ? "var(--cn-ink)" : "var(--cn-secondary)", fontFamily: "var(--font-display)" }}
          >
            {pinHasPin ? t("pin_set_ok") : t("pin_not_set")}
          </span>
          {pinHasPin && (
            <span className="w-2.5 h-2.5 rounded-full shrink-0" style={{ backgroundColor: "var(--cn-accent)" }} />
          )}
        </div>

        {pinSuccessMsg && (
          <p className="text-[12.5px] font-bold text-center" style={{ color: "var(--cn-accent)", fontFamily: "var(--font-display)" }}>
            {pinSuccessMsg}
          </p>
        )}

        {!pinHasPin ? (
          <button
            type="button"
            onClick={() => setShowPinCreate(true)}
            className="w-full flex items-center justify-center gap-2 py-3.5 rounded-full font-extrabold text-[14.5px] transition-transform active:scale-[0.98] cursor-pointer"
            style={{ backgroundColor: "var(--cn-ink)", color: "var(--cn-ink-inverse)", fontFamily: "var(--font-display)" }}
          >
            <IcoKhoa className="w-4.5 h-4.5" />
            {t("pin_setup_btn")}
          </button>
        ) : (
          <div className="flex gap-2.5">
            <button
              type="button"
              onClick={() => setShowPinChange(true)}
              className="flex-1 flex items-center justify-center gap-1.5 py-3 rounded-full text-[13.5px] font-extrabold transition-transform active:scale-[0.98] cursor-pointer"
              style={{ backgroundColor: "var(--cn-ink)", color: "var(--cn-ink-inverse)", fontFamily: "var(--font-display)" }}
            >
              <IcoKhoa className="w-4 h-4" />
              {t("pin_change_btn")}
            </button>
            <button
              type="button"
              onClick={() => {
                clearPin();
                setPinHasPin(false);
                setPinSuccessMsg(t("pin_removed_ok"));
                setTimeout(() => setPinSuccessMsg(null), 3000);
              }}
              className="flex-1 flex items-center justify-center gap-1.5 py-3 rounded-full text-[13.5px] font-extrabold transition-transform active:scale-[0.98] cursor-pointer"
              style={{ backgroundColor: "var(--cn-accent-soft)", color: "var(--cn-accent)", fontFamily: "var(--font-display)" }}
            >
              <IcoBaomatOff className="w-4 h-4" />
              {t("pin_remove_btn")}
            </button>
          </div>
        )}
      </section>
    </div>

    {/* ── PIN Create Dialog ─────────────────────────────────────── */}
    <AnimatePresence>
      {showPinCreate && (
        <PinDialog
          flow="create"
          onSuccess={() => {
            setShowPinCreate(false);
            setPinHasPin(true);
            setPinSuccessMsg(t("pin_set_ok"));
            setTimeout(() => setPinSuccessMsg(null), 3000);
          }}
          onCancel={() => setShowPinCreate(false)}
        />
      )}
    </AnimatePresence>

    {/* ── PIN Change Dialog ─────────────────────────────────────── */}
    <AnimatePresence>
      {showPinChange && (
        <PinDialog
          flow="change"
          onSuccess={() => {
            setShowPinChange(false);
            setPinSuccessMsg(t("pin_changed_ok"));
            setTimeout(() => setPinSuccessMsg(null), 3000);
          }}
          onCancel={() => setShowPinChange(false)}
        />
      )}
    </AnimatePresence>

    {/* ── PIN Verify Dialog ─────────────────────────────────────── */}
    <AnimatePresence>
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
    </AnimatePresence>

    {/* ── Export / Import Worker Selection Dialog ─────────────────── */}
    <BackupWorkerDialog
      open={backupDialogOpen}
      mode={backupDialogMode}
      fileName={pendingImport?.fileName}
      exportedAt={pendingImport?.exportedAt}
      workers={dialogWorkers}
      hasDeletePin={pendingImport?.hasDeletePin}
      hasAdvances={pendingImport?.hasAdvances}
      importSummary={importSummary}
      onClose={() => setBackupDialogOpen(false)}
      onConfirmExport={handleConfirmExport}
      onConfirmImport={handleConfirmImport}
      onViewWorkerDetails={(wId, gId) => {
        if (wId != null) setWorkerId(wId);
        if (gId != null) setGardenOwnerId(gId);
        setBackupDialogOpen(false);
        navigate("/history");
      }}
    />
    </>
  );
}
