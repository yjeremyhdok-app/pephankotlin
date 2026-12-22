import { useState, useEffect, useMemo } from "react";
import { motion, AnimatePresence } from "framer-motion";
import { Check, ChevronRight, KeyRound } from "lucide-react";
import { CN } from "@/theme/cornerNook";
import { NookCircleButton } from "@/components/corner-nook/CornerNookPrimitives";
import { WorkerAvatarIcon } from "@/components/SwitchFAB";
import { IcoClose, IcoXuatDuLieu, IcoNhapDuLieu, IcoLich, IcoDollar } from "@/components/icons/AppIcons";
import { useLanguage } from "@/hooks/use-language";
import type { BackupWorkerSummary, AppliedImportSummary } from "@/lib/backup-selective";

export type BackupDialogMode = "export" | "import" | "import-summary";

export type BackupImportOptions = {
  includePin: boolean;
  includeAdvances: boolean;
};

type BackupWorkerDialogProps = {
  open: boolean;
  mode: BackupDialogMode;
  fileName?: string;
  exportedAt?: string;
  workers: BackupWorkerSummary[];
  hasDeletePin?: boolean;
  hasAdvances?: boolean;
  importSummary?: AppliedImportSummary | null;
  onClose: () => void;
  onConfirmExport?: (selectedIds: number[], selectAll: boolean) => void;
  onConfirmImport?: (selectedIds: number[], selectAll: boolean, options: BackupImportOptions) => void;
  onViewWorkerDetails?: (workerId: number | null, gardenOwnerId: number | null) => void;
};

function formatKg(val: number): string {
  return val.toLocaleString("vi-VN", { maximumFractionDigits: 1 });
}

function formatMoney(val: number): string {
  return val.toLocaleString("vi-VN");
}

function formatShortDate(iso: string): string {
  const m = iso.match(/^(\d{4})-(\d{2})-(\d{2})/);
  if (!m) return iso;
  return `${m[3]}/${m[2]}/${m[1]}`;
}

export function BackupWorkerDialog({
  open,
  mode,
  fileName,
  exportedAt,
  workers,
  hasDeletePin = false,
  hasAdvances = false,
  importSummary,
  onClose,
  onConfirmExport,
  onConfirmImport,
  onViewWorkerDetails,
}: BackupWorkerDialogProps) {
  const { language } = useLanguage();
  const isEde = language === "ede";

  const [selectedIds, setSelectedIds] = useState<number[]>([]);
  const [includePin, setIncludePin] = useState(false);
  const [includeAdvances, setIncludeAdvances] = useState(false);
  const [activeSummaryIdx, setActiveSummaryIdx] = useState(0);

  // Reset selections cleanly each time the dialog opens or switches worker list
  useEffect(() => {
    if (!open) return;
    if (mode === "export" || mode === "import") {
      setSelectedIds(workers.map(w => w.id));
    }
    if (mode === "import") {
      // Never pre-select delete PIN or advances — user must explicitly opt in
      setIncludePin(false);
      setIncludeAdvances(false);
    }
    if (mode === "import-summary") {
      setActiveSummaryIdx(0);
    }
  }, [open, mode, workers]);

  const allSelected = useMemo(
    () => workers.length > 0 && selectedIds.length === workers.length,
    [workers.length, selectedIds.length],
  );

  const toggleAll = () => {
    if (allSelected) setSelectedIds([]);
    else setSelectedIds(workers.map(w => w.id));
  };

  const toggleWorker = (id: number) => {
    setSelectedIds(prev => (prev.includes(id) ? prev.filter(x => x !== id) : [...prev, id]));
  };

  const activeWorkerSummary = importSummary?.importedWorkers[activeSummaryIdx] ?? null;

  const selectedAdvanceStats = useMemo(() => {
    let count = 0;
    let total = 0;
    for (const w of workers) {
      if (!selectedIds.includes(w.id)) continue;
      count += w.advanceCount;
      total += w.advanceTotal;
    }
    return { count, total };
  }, [workers, selectedIds]);

  const showAdvancesOption =
    mode === "import" && (selectedAdvanceStats.count > 0 || (workers.length === 0 && hasAdvances));
  const showPinOption = mode === "import" && hasDeletePin;
  const showExtrasSection = showAdvancesOption || showPinOption;

  const canConfirm = workers.length === 0 ? true : selectedIds.length > 0;

  const txt = isEde
    ? {
        exportTitle: "Êpôr kbrang",
        exportSub: "Ruah phung pĕ čiăng êpôr kbrang",
        importTitle: "Ĭmpôr kbrang",
        importPrompt: "Ruah phung pĕ čiăng ĭmpôr kbrang",
        selectAll: "Ruah jih jang",
        selectedCount: (a: number, b: number) => `${a}/${b} phung pĕ`,
        noWorkersExport: "Ka mâo phung pĕ ôh — srăng êpôr jih kbrang app",
        noWorkersImport: "Ka mâo phung pĕ hlăm fĭl anei ôh",
        records: (n: number) => `${n} hruê`,
        advances: (n: number) => `${n} ư̆ng prăk`,
        attendance: (n: number) => `${n} hruê bruă`,
        noData: "Ka mâo kbrang ôh",
        cancel: "Bhŭi",
        exportBtn: "Êpôr kbrang",
        importBtn: "Mđing ĭmpôr",
        summaryTitle: "Ĭmpôr dưi leh!",
        summarySub: "Dơ̆ng kbrang jăk phung pĕ",
        statRecords: "Hruê mkrat",
        statKg: "Hŏng kg",
        statAdvances: "Ư̆ng prăk",
        statDays: "Hruê bruă",
        gardensLabel: "Pô đang",
        recentRecords: "Kbrang mkrat hruê",
        recentAdvances: "Kbrang ư̆ng prăk",
        viewFull: "Dlăng jih kbrang",
        close: "Kđăl",
        extrasTitle: "Ĭmpôr mơn (ruah pô)",
        pinOptionTitle: "Mã code (mật mã xoá)",
        pinOptionSub: "Mă mơng fĭl anei (ka ĭmpôr ôh tơdah amâo ruah)",
        advOptionTitle: "Khoản ứng tiền",
        advOptionSub: (n: number, total: number) =>
          n > 0 ? `${n} khoản · ${formatMoney(total)}đ` : "Mă kbrang ư̆ng prăk hlăm fĭl",
        pinImportedBadge: "Ĭmpôr leh mã code",
      }
    : {
        exportTitle: "Xuất dữ liệu",
        exportSub: "Chọn người làm cần xuất dữ liệu",
        importTitle: "Nhập dữ liệu",
        importPrompt: "Hãy chọn người làm cần nhập dữ liệu",
        selectAll: "Chọn tất cả",
        selectedCount: (a: number, b: number) => `${a}/${b} người làm`,
        noWorkersExport: "Chưa có người làm nào — sẽ xuất toàn bộ dữ liệu app",
        noWorkersImport: "Không tìm thấy người làm trong file này",
        records: (n: number) => `${n} bản ghi`,
        advances: (n: number) => `${n} ứng tiền`,
        attendance: (n: number) => `${n} ngày công`,
        noData: "Chưa có dữ liệu",
        cancel: "Hủy",
        exportBtn: "Xuất dữ liệu",
        importBtn: "Xác nhận nhập",
        summaryTitle: "Nhập dữ liệu thành công!",
        summarySub: "Dữ liệu đầy đủ đã sẵn sàng",
        statRecords: "Bản ghi",
        statKg: "Tổng kg",
        statAdvances: "Ứng tiền",
        statDays: "Ngày công",
        gardensLabel: "Chủ vườn",
        recentRecords: "Ghi chép gần đây",
        recentAdvances: "Khoản ứng tiền",
        viewFull: "Xem đầy đủ dữ liệu",
        close: "Đóng",
        extrasTitle: "Chọn nhập kèm (không tự động)",
        pinOptionTitle: "Mã code (mật mã xoá)",
        pinOptionSub: "Chỉ nhập khi bạn tích chọn",
        advOptionTitle: "Khoản ứng tiền",
        advOptionSub: (n: number, total: number) =>
          n > 0 ? `${n} khoản · ${formatMoney(total)}đ` : "Nhập kèm dữ liệu ứng tiền trong file",
        pinImportedBadge: "Đã nhập kèm mã code",
      };

  const renderMetaLine = (w: BackupWorkerSummary) => {
    const parts: string[] = [];
    if (w.recordCount > 0) parts.push(txt.records(w.recordCount));
    if (w.totalKg > 0) parts.push(`${formatKg(w.totalKg)} kg`);
    if (w.attendanceDays > 0) parts.push(txt.attendance(w.attendanceDays));
    if (w.advanceCount > 0) parts.push(txt.advances(w.advanceCount));
    return parts.length > 0 ? parts.join(" · ") : txt.noData;
  };

  return (
    <AnimatePresence>
      {open && (
        <>
          <motion.div
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            transition={{ duration: 0.16 }}
            onClick={onClose}
            className="fixed inset-0 z-[120]"
            style={{ backgroundColor: "rgba(21, 23, 28, 0.42)", backdropFilter: "blur(4px)" }}
          />
          <motion.div
            initial={{ y: "100%", opacity: 0.85 }}
            animate={{ y: 0, opacity: 1 }}
            exit={{ y: "100%", opacity: 0.85 }}
            transition={{ type: "spring", damping: 29, stiffness: 330 }}
            className="fixed bottom-0 left-1/2 -translate-x-1/2 w-full max-w-md sm:max-w-lg md:max-w-xl z-[130] flex flex-col max-h-[86dvh] landscape:max-h-[92dvh]"
            style={{
              backgroundColor: CN.surface,
              borderRadius: "30px 30px 0 0",
              boxShadow: "0 -10px 36px rgba(21, 23, 28, 0.16)",
              paddingBottom: "calc(1.25rem + var(--safe-bottom, 0px))",
              fontFamily: CN.fontBody,
            }}
          >
            {/* Drag handle */}
            <div className="flex justify-center pt-3 pb-1 shrink-0">
              <div className="w-10 h-1.5 rounded-full" style={{ backgroundColor: CN.well }} />
            </div>

            {/* Header */}
            <div className="px-5 pt-2 pb-3 flex items-center justify-between gap-3 shrink-0">
              <div className="flex items-center gap-3 min-w-0">
                <div
                  className="w-11 h-11 rounded-full flex items-center justify-center shrink-0"
                  style={{
                    backgroundColor: mode === "import-summary" ? CN.ink : CN.well,
                    color: mode === "import-summary" ? CN.inkInverse : CN.ink,
                  }}
                >
                  {mode === "export" && <IcoXuatDuLieu className="w-[22px] h-[22px]" />}
                  {mode === "import" && <IcoNhapDuLieu className="w-[22px] h-[22px]" />}
                  {mode === "import-summary" && <Check className="w-5 h-5" strokeWidth={3} />}
                </div>
                <div className="min-w-0">
                  <p
                    className="font-extrabold text-[19px] leading-tight truncate tracking-[-0.02em]"
                    style={{ color: CN.ink, fontFamily: CN.fontRounded }}
                  >
                    {mode === "export"
                      ? txt.exportTitle
                      : mode === "import"
                        ? txt.importTitle
                        : txt.summaryTitle}
                  </p>
                  <p className="text-[12.5px] font-medium truncate mt-0.5" style={{ color: CN.secondary }}>
                    {mode === "export"
                      ? txt.exportSub
                      : mode === "import"
                        ? txt.importPrompt
                        : txt.summarySub}
                  </p>
                </div>
              </div>
              <NookCircleButton size={38} tone="well" onClick={onClose} aria-label={txt.close}>
                <IcoClose className="w-4 h-4" />
              </NookCircleButton>
            </div>

            {/* Body: Export or Import worker picker */}
            {(mode === "export" || mode === "import") && (
              <>
                <div className="px-5 space-y-2.5 flex-1 overflow-y-auto min-h-0 pb-3">
                  {/* File info strip on import */}
                  {mode === "import" && fileName && (
                    <div
                      className="rounded-[20px] px-3.5 py-2.5 flex items-center justify-between gap-2"
                      style={{ backgroundColor: CN.canvas }}
                    >
                      <span
                        className="text-[12.5px] font-bold truncate"
                        style={{ color: CN.ink, fontFamily: CN.fontRounded }}
                      >
                        {fileName}
                      </span>
                      {exportedAt && (
                        <span
                          className="text-[11.5px] font-medium shrink-0 tabular-nums"
                          style={{ color: CN.secondary }}
                        >
                          {formatShortDate(exportedAt)}
                        </span>
                      )}
                    </div>
                  )}

                  {/* Select All Row */}
                  {workers.length > 0 && (
                    <button
                      type="button"
                      onClick={toggleAll}
                      className="w-full flex items-center gap-3 px-4 py-3 rounded-[22px] transition-transform active:scale-[0.98] cursor-pointer"
                      style={{
                        backgroundColor: allSelected ? CN.ink : CN.canvas,
                        color: allSelected ? CN.inkInverse : CN.ink,
                      }}
                    >
                      <span
                        className="w-6 h-6 rounded-full flex items-center justify-center shrink-0 transition-colors"
                        style={{
                          backgroundColor: allSelected ? CN.accent : CN.surface,
                          color: "#FFFFFF",
                          boxShadow: allSelected ? "none" : `inset 0 0 0 2px ${CN.tertiary}`,
                        }}
                      >
                        {allSelected && <Check className="w-3.5 h-3.5" strokeWidth={3.2} />}
                      </span>
                      <span
                        className="flex-1 text-left font-extrabold text-[15px]"
                        style={{ fontFamily: CN.fontRounded }}
                      >
                        {txt.selectAll}
                      </span>
                      <span
                        className="text-[12px] font-bold tabular-nums px-2.5 py-1 rounded-full"
                        style={{
                          backgroundColor: allSelected ? "rgba(255,255,255,0.14)" : CN.well,
                          color: allSelected ? CN.cardInkMuted : CN.secondary,
                          fontFamily: CN.fontRounded,
                        }}
                      >
                        {txt.selectedCount(selectedIds.length, workers.length)}
                      </span>
                    </button>
                  )}

                  {/* Worker list */}
                  {workers.length === 0 ? (
                    <div
                      className="rounded-[24px] py-8 px-4 text-center"
                      style={{ backgroundColor: CN.canvas }}
                    >
                      <p className="text-[14px] font-bold" style={{ color: CN.secondary, fontFamily: CN.fontRounded }}>
                        {mode === "export" ? txt.noWorkersExport : txt.noWorkersImport}
                      </p>
                    </div>
                  ) : (
                    <div className="space-y-2">
                      {workers.map(w => {
                        const checked = selectedIds.includes(w.id);
                        return (
                          <button
                            key={w.id}
                            type="button"
                            onClick={() => toggleWorker(w.id)}
                            className="w-full flex items-center gap-3 px-3.5 py-3 rounded-[22px] text-left transition-transform active:scale-[0.98] cursor-pointer"
                            style={{ backgroundColor: CN.canvas }}
                          >
                            <WorkerAvatarIcon size={40} />
                            <div className="flex-1 min-w-0">
                              <p
                                className="font-extrabold text-[15px] truncate leading-tight"
                                style={{ color: CN.ink, fontFamily: CN.fontRounded }}
                              >
                                {w.name}
                              </p>
                              <p
                                className="text-[12px] font-medium truncate mt-0.5 tabular-nums"
                                style={{ color: CN.secondary }}
                              >
                                {renderMetaLine(w)}
                              </p>
                            </div>
                            <span
                              className="w-6 h-6 rounded-full flex items-center justify-center shrink-0 transition-colors"
                              style={{
                                backgroundColor: checked ? CN.ink : CN.surface,
                                color: CN.inkInverse,
                                boxShadow: checked ? "none" : `inset 0 0 0 2px ${CN.tertiary}`,
                              }}
                            >
                              {checked && <Check className="w-3.5 h-3.5" strokeWidth={3.2} />}
                            </span>
                          </button>
                        );
                      })}
                    </div>
                  )}

                  {/* Optional extras (never auto-imported) */}
                  {showExtrasSection && (
                    <div className="pt-2 space-y-2">
                      <p
                        className="px-1 text-[12px] font-bold"
                        style={{ color: CN.secondary, fontFamily: CN.fontRounded }}
                      >
                        {txt.extrasTitle}
                      </p>

                      {showAdvancesOption && (
                        <button
                          type="button"
                          onClick={() => setIncludeAdvances(v => !v)}
                          className="w-full flex items-center gap-3 px-3.5 py-3 rounded-[22px] text-left transition-transform active:scale-[0.98] cursor-pointer"
                          style={{
                            backgroundColor: includeAdvances ? CN.accentSoft : CN.canvas,
                          }}
                        >
                          <div
                            className="w-10 h-10 rounded-full flex items-center justify-center shrink-0"
                            style={{
                              backgroundColor: includeAdvances ? CN.accent : CN.surface,
                              color: includeAdvances ? "#FFFFFF" : CN.ink,
                            }}
                          >
                            <IcoDollar className="w-[18px] h-[18px]" />
                          </div>
                          <div className="flex-1 min-w-0">
                            <p
                              className="font-extrabold text-[14.5px] truncate leading-tight"
                              style={{ color: CN.ink, fontFamily: CN.fontRounded }}
                            >
                              {txt.advOptionTitle}
                            </p>
                            <p
                              className="text-[12px] font-medium truncate mt-0.5 tabular-nums"
                              style={{ color: includeAdvances ? CN.accent : CN.secondary }}
                            >
                              {txt.advOptionSub(selectedAdvanceStats.count, selectedAdvanceStats.total)}
                            </p>
                          </div>
                          <span
                            className="w-6 h-6 rounded-full flex items-center justify-center shrink-0 transition-colors"
                            style={{
                              backgroundColor: includeAdvances ? CN.accent : CN.surface,
                              color: "#FFFFFF",
                              boxShadow: includeAdvances ? "none" : `inset 0 0 0 2px ${CN.tertiary}`,
                            }}
                          >
                            {includeAdvances && <Check className="w-3.5 h-3.5" strokeWidth={3.2} />}
                          </span>
                        </button>
                      )}

                      {showPinOption && (
                        <button
                          type="button"
                          onClick={() => setIncludePin(v => !v)}
                          className="w-full flex items-center gap-3 px-3.5 py-3 rounded-[22px] text-left transition-transform active:scale-[0.98] cursor-pointer"
                          style={{
                            backgroundColor: includePin ? CN.accentSoft : CN.canvas,
                          }}
                        >
                          <div
                            className="w-10 h-10 rounded-full flex items-center justify-center shrink-0"
                            style={{
                              backgroundColor: includePin ? CN.accent : CN.surface,
                              color: includePin ? "#FFFFFF" : CN.ink,
                            }}
                          >
                            <KeyRound className="w-[18px] h-[18px]" strokeWidth={2.3} />
                          </div>
                          <div className="flex-1 min-w-0">
                            <p
                              className="font-extrabold text-[14.5px] truncate leading-tight"
                              style={{ color: CN.ink, fontFamily: CN.fontRounded }}
                            >
                              {txt.pinOptionTitle}
                            </p>
                            <p
                              className="text-[12px] font-medium truncate mt-0.5"
                              style={{ color: includePin ? CN.accent : CN.secondary }}
                            >
                              {txt.pinOptionSub}
                            </p>
                          </div>
                          <span
                            className="w-6 h-6 rounded-full flex items-center justify-center shrink-0 transition-colors"
                            style={{
                              backgroundColor: includePin ? CN.accent : CN.surface,
                              color: "#FFFFFF",
                              boxShadow: includePin ? "none" : `inset 0 0 0 2px ${CN.tertiary}`,
                            }}
                          >
                            {includePin && <Check className="w-3.5 h-3.5" strokeWidth={3.2} />}
                          </span>
                        </button>
                      )}
                    </div>
                  )}
                </div>

                {/* Footer actions */}
                <div className="px-5 pt-3 flex gap-2.5 shrink-0">
                  <button
                    type="button"
                    onClick={onClose}
                    className="flex-1 py-3.5 rounded-full font-extrabold text-[14.5px] transition-transform active:scale-[0.98] cursor-pointer"
                    style={{
                      backgroundColor: CN.well,
                      color: CN.ink,
                      fontFamily: CN.fontRounded,
                    }}
                  >
                    {txt.cancel}
                  </button>
                  <button
                    type="button"
                    disabled={!canConfirm}
                    onClick={() => {
                      if (!canConfirm) return;
                      if (mode === "export") {
                        onConfirmExport?.(selectedIds, workers.length === 0 || allSelected);
                      } else {
                        onConfirmImport?.(selectedIds, allSelected, {
                          includePin: showPinOption && includePin,
                          includeAdvances: showAdvancesOption && includeAdvances,
                        });
                      }
                    }}
                    className="flex-[1.5] py-3.5 rounded-full font-extrabold text-[14.5px] transition-transform active:scale-[0.98] cursor-pointer disabled:cursor-not-allowed tabular-nums"
                    style={{
                      backgroundColor: canConfirm ? CN.ink : CN.well,
                      color: canConfirm ? CN.inkInverse : CN.tertiary,
                      fontFamily: CN.fontRounded,
                    }}
                  >
                    {mode === "export"
                      ? workers.length > 0 && !allSelected && selectedIds.length > 0
                        ? `${txt.exportBtn} (${selectedIds.length})`
                        : txt.exportBtn
                      : workers.length > 0 && !allSelected && selectedIds.length > 0
                        ? `${txt.importBtn} (${selectedIds.length})`
                        : txt.importBtn}
                  </button>
                </div>
              </>
            )}

            {/* Body: Post-import Full Worker Data Summary */}
            {mode === "import-summary" && importSummary && (
              <>
                <div className="px-5 space-y-3 flex-1 overflow-y-auto min-h-0 pb-3">
                  {/* Switcher pills if multiple workers imported */}
                  {importSummary.importedWorkers.length > 1 && (
                    <div className="flex gap-2 overflow-x-auto pb-1 no-scrollbar">
                      {importSummary.importedWorkers.map((w, idx) => {
                        const active = idx === activeSummaryIdx;
                        return (
                          <button
                            key={w.id}
                            type="button"
                            onClick={() => setActiveSummaryIdx(idx)}
                            className="flex items-center gap-2 pl-1.5 pr-3.5 py-1.5 rounded-full shrink-0 transition-transform active:scale-95 cursor-pointer"
                            style={{
                              backgroundColor: active ? CN.ink : CN.canvas,
                              color: active ? CN.inkInverse : CN.ink,
                              fontFamily: CN.fontRounded,
                            }}
                          >
                            <WorkerAvatarIcon
                              size={26}
                              bgColor={active ? CN.cardInkFg : CN.ink}
                              iconColor={active ? CN.cardInkBg : CN.inkInverse}
                            />
                            <span className="text-[13px] font-bold">{w.name}</span>
                          </button>
                        );
                      })}
                    </div>
                  )}

                  {activeWorkerSummary && (
                    <div className="space-y-3">
                      {/* Worker identity card */}
                      <div
                        className="rounded-[26px] p-4 flex items-center gap-3.5"
                        style={{ backgroundColor: CN.cardInkBg, color: CN.cardInkFg }}
                      >
                        <WorkerAvatarIcon
                          size={50}
                          bgColor={CN.cardInkFg}
                          iconColor={CN.cardInkBg}
                        />
                        <div className="flex-1 min-w-0">
                          <p
                            className="font-extrabold text-[19px] truncate leading-tight"
                            style={{ fontFamily: CN.fontRounded, color: CN.cardInkFg }}
                          >
                            {activeWorkerSummary.name}
                          </p>
                          {activeWorkerSummary.gardenOwnerNames.length > 0 && (
                            <p
                              className="text-[12.5px] font-medium truncate mt-0.5"
                              style={{ color: CN.cardInkMuted }}
                            >
                              {txt.gardensLabel}: {activeWorkerSummary.gardenOwnerNames.join(", ")}
                            </p>
                          )}
                        </div>
                      </div>

                      {importSummary.importedPin && (
                        <div
                          className="rounded-[18px] px-3.5 py-2.5 flex items-center gap-2"
                          style={{ backgroundColor: CN.accentSoft, color: CN.accent }}
                        >
                          <KeyRound className="w-4 h-4 shrink-0" strokeWidth={2.3} />
                          <span className="text-[12.5px] font-bold" style={{ fontFamily: CN.fontRounded }}>
                            {txt.pinImportedBadge}
                          </span>
                        </div>
                      )}

                      {/* Stat tiles */}
                      <div className="grid grid-cols-3 gap-2">
                        <div className="rounded-[22px] p-3 text-center" style={{ backgroundColor: CN.canvas }}>
                          <p className="font-extrabold text-[22px] leading-none tabular-nums" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                            {activeWorkerSummary.recordCount}
                          </p>
                          <p className="text-[11px] font-bold mt-1.5" style={{ color: CN.secondary, fontFamily: CN.fontRounded }}>
                            {txt.statRecords}
                          </p>
                        </div>
                        <div className="rounded-[22px] p-3 text-center" style={{ backgroundColor: CN.canvas }}>
                          <p className="font-extrabold text-[22px] leading-none tabular-nums" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                            {formatKg(activeWorkerSummary.totalKg)}
                          </p>
                          <p className="text-[11px] font-bold mt-1.5" style={{ color: CN.secondary, fontFamily: CN.fontRounded }}>
                            {txt.statKg}
                          </p>
                        </div>
                        <div className="rounded-[22px] p-3 text-center" style={{ backgroundColor: CN.canvas }}>
                          <p className="font-extrabold text-[22px] leading-none tabular-nums" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                            {activeWorkerSummary.attendanceDays > 0 && activeWorkerSummary.advanceCount === 0
                              ? activeWorkerSummary.attendanceDays
                              : activeWorkerSummary.advanceCount}
                          </p>
                          <p className="text-[11px] font-bold mt-1.5" style={{ color: CN.secondary, fontFamily: CN.fontRounded }}>
                            {activeWorkerSummary.attendanceDays > 0 && activeWorkerSummary.advanceCount === 0
                              ? txt.statDays
                              : txt.statAdvances}
                          </p>
                        </div>
                      </div>

                      {/* Recent records preview */}
                      {activeWorkerSummary.recentRecords.length > 0 && (
                        <div className="rounded-[24px] p-3.5 space-y-2" style={{ backgroundColor: CN.canvas }}>
                          <div className="flex items-center gap-2 px-1">
                            <IcoLich className="w-4 h-4" style={{ color: CN.secondary }} />
                            <p className="text-[12.5px] font-bold" style={{ color: CN.secondary, fontFamily: CN.fontRounded }}>
                              {txt.recentRecords}
                            </p>
                          </div>
                          {activeWorkerSummary.recentRecords.map((rec, i) => (
                            <div
                              key={`${rec.date}-${i}`}
                              className="flex items-center justify-between gap-2 px-3 py-2.5 rounded-[16px]"
                              style={{ backgroundColor: CN.surface }}
                            >
                              <div className="min-w-0">
                                <p className="text-[13.5px] font-extrabold tabular-nums" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                                  {formatShortDate(rec.date)}
                                </p>
                                <p className="text-[11.5px] font-medium truncate" style={{ color: CN.secondary }}>
                                  {rec.gardenName}
                                </p>
                              </div>
                              <span
                                className="text-[13.5px] font-extrabold tabular-nums shrink-0"
                                style={{ color: CN.ink, fontFamily: CN.fontRounded }}
                              >
                                {formatKg(rec.totalKg)} kg
                              </span>
                            </div>
                          ))}
                        </div>
                      )}

                      {/* Recent advances preview */}
                      {activeWorkerSummary.recentAdvances.length > 0 && (
                        <div className="rounded-[24px] p-3.5 space-y-2" style={{ backgroundColor: CN.canvas }}>
                          <div className="flex items-center justify-between gap-2 px-1">
                            <div className="flex items-center gap-2">
                              <IcoDollar className="w-4 h-4" style={{ color: CN.secondary }} />
                              <p className="text-[12.5px] font-bold" style={{ color: CN.secondary, fontFamily: CN.fontRounded }}>
                                {txt.recentAdvances}
                              </p>
                            </div>
                            <span className="text-[12.5px] font-extrabold tabular-nums" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                              {formatMoney(activeWorkerSummary.advanceTotal)}đ
                            </span>
                          </div>
                          {activeWorkerSummary.recentAdvances.map((adv, i) => (
                            <div
                              key={`${adv.date}-${i}`}
                              className="flex items-center justify-between gap-2 px-3 py-2.5 rounded-[16px]"
                              style={{ backgroundColor: CN.surface }}
                            >
                              <div className="min-w-0">
                                <p className="text-[13.5px] font-extrabold tabular-nums" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                                  {formatShortDate(adv.date)}
                                </p>
                                {(adv.note || adv.gardenName) && (
                                  <p className="text-[11.5px] font-medium truncate" style={{ color: CN.secondary }}>
                                    {[adv.gardenName, adv.note].filter(Boolean).join(" · ")}
                                  </p>
                                )}
                              </div>
                              <span
                                className="text-[13.5px] font-extrabold tabular-nums shrink-0"
                                style={{ color: CN.ink, fontFamily: CN.fontRounded }}
                              >
                                {formatMoney(adv.amount)}đ
                              </span>
                            </div>
                          ))}
                        </div>
                      )}
                    </div>
                  )}
                </div>

                {/* Footer actions */}
                <div className="px-5 pt-3 flex gap-2.5 shrink-0">
                  <button
                    type="button"
                    onClick={onClose}
                    className="flex-1 py-3.5 rounded-full font-extrabold text-[14.5px] transition-transform active:scale-[0.98] cursor-pointer"
                    style={{ backgroundColor: CN.well, color: CN.ink, fontFamily: CN.fontRounded }}
                  >
                    {txt.close}
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      onViewWorkerDetails?.(
                        activeWorkerSummary?.id ?? importSummary.primaryWorkerId,
                        activeWorkerSummary?.gardenOwnerIds[0] ?? importSummary.primaryGardenOwnerId,
                      );
                    }}
                    className="flex-[1.6] py-3.5 rounded-full font-extrabold text-[14.5px] flex items-center justify-center gap-1.5 transition-transform active:scale-[0.98] cursor-pointer"
                    style={{ backgroundColor: CN.ink, color: CN.inkInverse, fontFamily: CN.fontRounded }}
                  >
                    {txt.viewFull}
                    <ChevronRight className="w-4 h-4" strokeWidth={2.8} />
                  </button>
                </div>
              </>
            )}
          </motion.div>
        </>
      )}
    </AnimatePresence>
  );
}
