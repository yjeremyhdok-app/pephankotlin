import { useEffect, useMemo, useRef, useState, useCallback } from "react";
import { motion, AnimatePresence } from "framer-motion";
import QRCode from "qrcode";
import jsQR from "jsqr";
import { format, parseISO } from "date-fns";
import {
  X,
  QrCode,
  ScanLine,
  ChevronLeft,
  ChevronRight,
  Check,
  CheckCircle2,
  AlertCircle,
  Copy,
  Download,
  ImageUp,
  ClipboardPaste,
  Camera,
  CameraOff,
} from "lucide-react";
import { CN } from "@/theme/cornerNook";
import { copyTextNative, saveImageNative } from "@/lib/native-utils";
import { useT } from "@/hooks/use-language";
import { useTheme } from "@/hooks/use-theme";
import { cn } from "@/lib/utils";
import { toast } from "sonner";
import type { LocalGardenOwner, LocalRecord, LocalWorker } from "@/lib/local-db";
import { WorkerAvatarIcon, OwnerAvatarIcon } from "@/components/SwitchFAB";
import {
  QR_MAX_HARD_BYTES,
  QR_MAX_RECOMMENDED_BYTES,
  buildReconcileQrPayload,
  compareWorkerRecords,
  decodeReconcilePayload,
  encodeReconcilePayload,
  findBestLocalOwnerMatch,
  findBestLocalWorkerMatch,
  formatSignedKg,
  type ReconcileQrMode,
  type ReconcileQrPayload,
  type ReconcileQrWorker,
} from "@/lib/reconcile-qr";

function useMatchColors() {
  const { theme } = useTheme();
  const isDark = theme === "dark";
  return {
    bg: isDark ? "rgba(34, 197, 94, 0.16)" : "#E7F7EE",
    fg: isDark ? "#4ADE80" : "#15803D",
    ring: isDark ? "rgba(74, 222, 128, 0.32)" : "rgba(21, 128, 61, 0.18)",
  };
}

function filterLocalRecordsForCompare(params: {
  records: LocalRecord[];
  jobType: string;
  calcType: string | null;
  ownerId: number | null;
  workerId: number | null;
}): LocalRecord[] {
  const { records, jobType, calcType, ownerId, workerId } = params;
  if (workerId === null) return [];
  const isCustomJob =
    jobType !== "hai_ca_phe" && jobType !== "hai_tieu" && jobType !== "lam_cong";
  return records.filter((r) => {
    const rJob = r.jobType || "hai_ca_phe";
    if (rJob !== jobType) return false;
    if (isCustomJob && (r.calcType ?? null) !== (calcType ?? null)) return false;
    if (ownerId !== null && r.gardenOwnerId !== ownerId) return false;
    return r.workerId === workerId;
  });
}

// ═══════════════════════════════════════════════════════════════════════════
// 1) QR CODE GENERATOR MODAL ("Mã đối chiếu")
// ═══════════════════════════════════════════════════════════════════════════

export interface ReconcileQrCodeModalProps {
  open: boolean;
  onClose: () => void;
  records: LocalRecord[];
  workers: LocalWorker[];
  gardenOwners: LocalGardenOwner[];
  jobType: string;
  calcType?: string | null;
  defaultOwnerId: number | null;
}

export function ReconcileQrCodeModal({
  open,
  onClose,
  records,
  workers,
  gardenOwners,
  jobType,
  calcType = null,
  defaultOwnerId,
}: ReconcileQrCodeModalProps) {
  const t = useT();
  const matchColors = useMatchColors();
  const [selectedOwnerId, setSelectedOwnerId] = useState<number | null>(defaultOwnerId);
  const [selectedWorkerId, setSelectedWorkerId] = useState<number | null>(null);
  const [qrMode, setQrMode] = useState<ReconcileQrMode>("full");
  const [showOwnerPicker, setShowOwnerPicker] = useState(false);
  const [showWorkerPicker, setShowWorkerPicker] = useState(false);
  const [qrDataUrl, setQrDataUrl] = useState<string>("");
  const [copied, setCopied] = useState(false);

  useEffect(() => {
    if (open) {
      setSelectedOwnerId(defaultOwnerId);
      setSelectedWorkerId(null);
      setShowOwnerPicker(false);
      setShowWorkerPicker(false);
      setCopied(false);
    }
  }, [open, defaultOwnerId]);

  const payload = useMemo(() => {
    if (!open) return null;
    return buildReconcileQrPayload({
      records,
      workers,
      gardenOwners,
      jobType,
      calcType,
      ownerId: selectedOwnerId,
      workerId: selectedWorkerId,
      mode: qrMode,
    });
  }, [open, records, workers, gardenOwners, jobType, calcType, selectedOwnerId, selectedWorkerId, qrMode]);

  const encoded = useMemo(() => {
    if (!payload || payload.w.length === 0) return "";
    return encodeReconcilePayload(payload);
  }, [payload]);

  const totalDays = useMemo(() => {
    if (!payload) return 0;
    return payload.w.reduce((sum, w) => sum + w.r.length, 0);
  }, [payload]);

  const isHardTooLarge = encoded.length > QR_MAX_HARD_BYTES;
  const isSoftLarge = encoded.length > QR_MAX_RECOMMENDED_BYTES && !isHardTooLarge;

  useEffect(() => {
    let cancelled = false;
    if (!open || !encoded || isHardTooLarge) {
      setQrDataUrl("");
      return;
    }
    QRCode.toDataURL(encoded, {
      errorCorrectionLevel: encoded.length > 1000 ? "L" : "M",
      margin: 2,
      width: 640,
      color: {
        dark: "#15171C",
        light: "#FFFFFF",
      },
    })
      .then((url) => {
        if (!cancelled) setQrDataUrl(url);
      })
      .catch(() => {
        if (!cancelled) setQrDataUrl("");
      });
    return () => {
      cancelled = true;
    };
  }, [open, encoded, isHardTooLarge]);

  const handleCopyCode = async () => {
    if (!encoded) return;
    const ok = await copyTextNative(encoded, "Mã đối chiếu PEPHAN");
    if (ok) {
      setCopied(true);
      toast.success(t("reconcile_qr_copied"));
      setTimeout(() => setCopied(false), 1800);
    } else {
      toast.error(t("reconcile_qr_copy_fail"));
    }
  };

  const handleDownloadQr = async () => {
    if (!qrDataUrl) return;
    const ownerLabel = selectedOwnerId
      ? gardenOwners.find((g) => g.id === selectedOwnerId)?.name || "all"
      : "all";
    const fileName = `pephan-doi-chieu-${ownerLabel.replace(/\s+/g, "-")}.png`;
    const res = await saveImageNative(fileName, qrDataUrl);
    if (res.saved) {
      toast.success("Đã lưu ảnh QR vào thư viện");
    } else if (!res.canceled) {
      toast.error("Không lưu được ảnh QR");
    }
  };

  const selectedOwnerName =
    selectedOwnerId !== null
      ? gardenOwners.find((g) => g.id === selectedOwnerId)?.name ?? t("reconcile_qr_all_owners")
      : t("reconcile_qr_all_owners");

  const selectedWorkerName =
    selectedWorkerId !== null
      ? workers.find((w) => w.id === selectedWorkerId)?.name ?? t("reconcile_qr_all_workers")
      : t("reconcile_qr_all_workers");

  return (
    <AnimatePresence>
      {open && (
        <>
          <motion.div
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            onClick={onClose}
            className="fixed inset-0 z-[55]"
            style={{ backgroundColor: "rgba(21,23,28,0.48)", backdropFilter: "blur(5px)" }}
          />
          <motion.div
            initial={{ y: "100%" }}
            animate={{ y: 0 }}
            exit={{ y: "100%" }}
            transition={{ type: "spring", damping: 28, stiffness: 320 }}
            className="fixed bottom-0 left-1/2 -translate-x-1/2 w-full max-w-md rounded-t-[30px] z-[60] p-5 pb-9 max-h-[88vh] flex flex-col"
            style={{ backgroundColor: CN.surface, fontFamily: CN.fontBody }}
          >
            <div className="flex justify-center pb-3 shrink-0">
              <div className="w-10 h-1.5 rounded-full" style={{ backgroundColor: CN.well }} />
            </div>

            {/* Header */}
            <div className="flex items-center justify-between gap-2 mb-3.5 shrink-0">
              <div className="flex items-center gap-2 min-w-0">
                <span
                  className="w-8 h-8 rounded-full flex items-center justify-center shrink-0"
                  style={{ backgroundColor: CN.ink, color: CN.inkInverse }}
                >
                  <QrCode className="w-4 h-4" strokeWidth={2.2} />
                </span>
                <h3
                  className="font-extrabold text-[18px] tracking-[-0.015em] leading-tight truncate"
                  style={{ color: CN.ink, fontFamily: CN.fontRounded }}
                >
                  {t("reconcile_qr_code_title")}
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

            <div className="flex-1 overflow-y-auto pr-0.5 space-y-3">
              {/* Scope pickers */}
              <div className="space-y-2">
                <button
                  type="button"
                  onClick={() => {
                    setShowOwnerPicker((p) => !p);
                    setShowWorkerPicker(false);
                  }}
                  className="w-full flex items-center gap-3 px-3.5 py-2.5 rounded-[20px] transition-transform active:scale-[0.98] cursor-pointer"
                  style={{ backgroundColor: showOwnerPicker ? CN.well : CN.canvas }}
                >
                  <OwnerAvatarIcon size={30} onWell={showOwnerPicker} ownerId={selectedOwnerId} />
                  <div className="flex-1 text-left min-w-0">
                    <p className="text-[11px] font-semibold" style={{ color: CN.secondary }}>
                      {t("garden_label")}
                    </p>
                    <p
                      className="font-extrabold text-[14px] truncate leading-tight"
                      style={{ color: CN.ink, fontFamily: CN.fontRounded }}
                    >
                      {selectedOwnerName}
                    </p>
                  </div>
                  <ChevronRight
                    className={cn("w-4 h-4 shrink-0 transition-transform", showOwnerPicker && "rotate-90")}
                    style={{ color: CN.tertiary }}
                  />
                </button>
                <AnimatePresence initial={false}>
                  {showOwnerPicker && (
                    <motion.div
                      initial={{ height: 0, opacity: 0 }}
                      animate={{ height: "auto", opacity: 1 }}
                      exit={{ height: 0, opacity: 0 }}
                      className="overflow-hidden"
                    >
                      <div className="space-y-1.5 py-1 max-h-36 overflow-y-auto">
                        <button
                          type="button"
                          onClick={() => {
                            setSelectedOwnerId(null);
                            setShowOwnerPicker(false);
                          }}
                          className="w-full flex items-center gap-2.5 text-left px-3 py-2 rounded-[14px] text-[13px] font-bold cursor-pointer"
                          style={{
                            backgroundColor: selectedOwnerId === null ? CN.ink : CN.canvas,
                            color: selectedOwnerId === null ? CN.inkInverse : CN.ink,
                            fontFamily: CN.fontRounded,
                          }}
                        >
                          <span className="flex-1 truncate">{t("reconcile_qr_all_owners")}</span>
                          {selectedOwnerId === null && <Check className="w-4 h-4 shrink-0" strokeWidth={2.8} />}
                        </button>
                        {gardenOwners.map((g) => {
                          const active = selectedOwnerId === g.id;
                          return (
                            <button
                              type="button"
                              key={g.id}
                              onClick={() => {
                                setSelectedOwnerId(g.id);
                                setShowOwnerPicker(false);
                              }}
                              className="w-full flex items-center gap-2.5 text-left px-3 py-2 rounded-[14px] text-[13px] font-bold cursor-pointer"
                              style={{
                                backgroundColor: active ? CN.ink : CN.canvas,
                                color: active ? CN.inkInverse : CN.ink,
                                fontFamily: CN.fontRounded,
                              }}
                            >
                              <OwnerAvatarIcon size={24} onWell={active} ownerId={g.id} />
                              <span className="flex-1 truncate">{g.name}</span>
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
                  onClick={() => {
                    setShowWorkerPicker((p) => !p);
                    setShowOwnerPicker(false);
                  }}
                  className="w-full flex items-center gap-3 px-3.5 py-2.5 rounded-[20px] transition-transform active:scale-[0.98] cursor-pointer"
                  style={{ backgroundColor: showWorkerPicker ? CN.well : CN.canvas }}
                >
                  <WorkerAvatarIcon size={30} workerId={selectedWorkerId} />
                  <div className="flex-1 text-left min-w-0">
                    <p className="text-[11px] font-semibold" style={{ color: CN.secondary }}>
                      {t("worker_picker")}
                    </p>
                    <p
                      className="font-extrabold text-[14px] truncate leading-tight"
                      style={{ color: CN.ink, fontFamily: CN.fontRounded }}
                    >
                      {selectedWorkerName}
                    </p>
                  </div>
                  <ChevronRight
                    className={cn("w-4 h-4 shrink-0 transition-transform", showWorkerPicker && "rotate-90")}
                    style={{ color: CN.tertiary }}
                  />
                </button>
                <AnimatePresence initial={false}>
                  {showWorkerPicker && (
                    <motion.div
                      initial={{ height: 0, opacity: 0 }}
                      animate={{ height: "auto", opacity: 1 }}
                      exit={{ height: 0, opacity: 0 }}
                      className="overflow-hidden"
                    >
                      <div className="space-y-1.5 py-1 max-h-36 overflow-y-auto">
                        <button
                          type="button"
                          onClick={() => {
                            setSelectedWorkerId(null);
                            setShowWorkerPicker(false);
                          }}
                          className="w-full flex items-center gap-2.5 text-left px-3 py-2 rounded-[14px] text-[13px] font-bold cursor-pointer"
                          style={{
                            backgroundColor: selectedWorkerId === null ? CN.ink : CN.canvas,
                            color: selectedWorkerId === null ? CN.inkInverse : CN.ink,
                            fontFamily: CN.fontRounded,
                          }}
                        >
                          <span className="flex-1 truncate">{t("reconcile_qr_all_workers")}</span>
                          {selectedWorkerId === null && <Check className="w-4 h-4 shrink-0" strokeWidth={2.8} />}
                        </button>
                        {workers.map((w) => {
                          const active = selectedWorkerId === w.id;
                          return (
                            <button
                              type="button"
                              key={w.id}
                              onClick={() => {
                                setSelectedWorkerId(w.id);
                                setShowWorkerPicker(false);
                              }}
                              className="w-full flex items-center gap-2.5 text-left px-3 py-2 rounded-[14px] text-[13px] font-bold cursor-pointer"
                              style={{
                                backgroundColor: active ? CN.ink : CN.canvas,
                                color: active ? CN.inkInverse : CN.ink,
                                fontFamily: CN.fontRounded,
                              }}
                            >
                              <WorkerAvatarIcon size={24} inverted={active} workerId={w.id} />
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

              {/* Mode toggle: Full columns vs Column totals only */}
              <div className="flex rounded-full p-1" style={{ backgroundColor: CN.canvas }}>
                <button
                  type="button"
                  onClick={() => setQrMode("full")}
                  className="flex-1 py-2 rounded-full text-[12px] font-bold transition-colors cursor-pointer"
                  style={{
                    backgroundColor: qrMode === "full" ? CN.ink : "transparent",
                    color: qrMode === "full" ? CN.inkInverse : CN.secondary,
                    fontFamily: CN.fontRounded,
                  }}
                >
                  {t("reconcile_mode_cols")}
                </button>
                <button
                  type="button"
                  onClick={() => setQrMode("kg")}
                  className="flex-1 py-2 rounded-full text-[12px] font-bold transition-colors cursor-pointer"
                  style={{
                    backgroundColor: qrMode === "kg" ? CN.ink : "transparent",
                    color: qrMode === "kg" ? CN.inkInverse : CN.secondary,
                    fontFamily: CN.fontRounded,
                  }}
                >
                  {t("reconcile_mode_kg")}
                </button>
              </div>

              {/* QR Display Card */}
              {!payload || payload.w.length === 0 ? (
                <div
                  className="py-10 px-4 rounded-[24px] flex flex-col items-center justify-center text-center"
                  style={{ backgroundColor: CN.canvas }}
                >
                  <div
                    className="w-12 h-12 rounded-[16px] border-2 border-dashed flex items-center justify-center mb-2.5"
                    style={{ borderColor: CN.hairline, color: CN.tertiary }}
                  >
                    <QrCode className="w-6 h-6" />
                  </div>
                  <p
                    className="text-[13.5px] font-semibold"
                    style={{ color: CN.secondary, fontFamily: CN.fontRounded }}
                  >
                    {t("reconcile_no_data")}
                  </p>
                </div>
              ) : isHardTooLarge ? (
                <div
                  className="p-5 rounded-[24px] flex flex-col items-center text-center gap-2.5"
                  style={{ backgroundColor: CN.accentSoft }}
                >
                  <AlertCircle className="w-8 h-8" style={{ color: CN.accent }} />
                  <p
                    className="text-[14px] font-extrabold"
                    style={{ color: CN.accent, fontFamily: CN.fontRounded }}
                  >
                    {t("reconcile_qr_too_large_title")}
                  </p>
                  <p className="text-[12.5px] leading-relaxed" style={{ color: CN.text }}>
                    {t("reconcile_qr_too_large_desc")}
                  </p>
                  <div className="flex flex-wrap items-center justify-center gap-2 pt-1">
                    {qrMode === "full" && (
                      <button
                        type="button"
                        onClick={() => setQrMode("kg")}
                        className="h-9 px-4 rounded-full text-[12.5px] font-extrabold cursor-pointer active:scale-95 transition-transform"
                        style={{
                          backgroundColor: CN.ink,
                          color: CN.inkInverse,
                          fontFamily: CN.fontRounded,
                        }}
                      >
                        {t("reconcile_qr_switch_compact")}
                      </button>
                    )}
                    <button
                      type="button"
                      onClick={handleCopyCode}
                      className="h-9 px-4 rounded-full inline-flex items-center gap-1.5 text-[12.5px] font-extrabold cursor-pointer active:scale-95 transition-transform"
                      style={{
                        backgroundColor: CN.surface,
                        color: CN.ink,
                        fontFamily: CN.fontRounded,
                      }}
                    >
                      <Copy className="w-3.5 h-3.5" />
                      {t("reconcile_qr_copy_btn")}
                    </button>
                  </div>
                </div>
              ) : (
                <div
                  className="p-4 rounded-[26px] flex flex-col items-center"
                  style={{ backgroundColor: CN.canvas }}
                >
                  {/* Always white padded card behind QR for reliable scanning in dark mode */}
                  <div
                    className="w-full max-w-[268px] aspect-square rounded-[22px] p-3 flex items-center justify-center"
                    style={{ backgroundColor: "#FFFFFF" }}
                  >
                    {qrDataUrl ? (
                      <img
                        src={qrDataUrl}
                        alt={t("reconcile_qr_code_title")}
                        className="w-full h-full object-contain select-none"
                        draggable={false}
                      />
                    ) : (
                      <div
                        className="w-full h-full rounded-[16px] animate-pulse"
                        style={{ backgroundColor: "#ECEEF2" }}
                      />
                    )}
                  </div>

                  <p
                    className="mt-3 text-[12.5px] font-bold text-center leading-snug"
                    style={{ color: CN.ink, fontFamily: CN.fontRounded }}
                  >
                    {t("reconcile_qr_scan_hint")}
                  </p>
                  <div className="mt-1.5 flex items-center gap-2 flex-wrap justify-center">
                    <span
                      className="px-2.5 py-0.5 rounded-full text-[11px] font-extrabold tabular-nums"
                      style={{
                        backgroundColor: CN.surface,
                        color: CN.secondary,
                        fontFamily: CN.fontRounded,
                      }}
                    >
                      {payload.w.length} {t("reconcile_qr_workers_unit")}
                    </span>
                    <span
                      className="px-2.5 py-0.5 rounded-full text-[11px] font-extrabold tabular-nums"
                      style={{
                        backgroundColor: CN.surface,
                        color: CN.secondary,
                        fontFamily: CN.fontRounded,
                      }}
                    >
                      {totalDays} {t("reconcile_qr_days_unit")}
                    </span>
                    {!isSoftLarge && (
                      <span
                        className="px-2.5 py-0.5 rounded-full text-[11px] font-extrabold"
                        style={{
                          backgroundColor: matchColors.bg,
                          color: matchColors.fg,
                          fontFamily: CN.fontRounded,
                        }}
                      >
                        {qrMode === "full" ? t("reconcile_mode_cols") : t("reconcile_mode_kg")}
                      </span>
                    )}
                  </div>

                  {isSoftLarge && (
                    <p
                      className="mt-2 text-[11.5px] font-semibold text-center px-2"
                      style={{ color: CN.accent }}
                    >
                      {t("reconcile_qr_dense_hint")}
                    </p>
                  )}

                  {/* Actions */}
                  <div className="mt-3.5 w-full flex items-center gap-2">
                    <button
                      type="button"
                      onClick={handleCopyCode}
                      className="flex-1 h-10 rounded-full inline-flex items-center justify-center gap-1.5 text-[12.5px] font-extrabold active:scale-95 transition-transform cursor-pointer"
                      style={{
                        backgroundColor: copied ? matchColors.bg : CN.surface,
                        color: copied ? matchColors.fg : CN.ink,
                        fontFamily: CN.fontRounded,
                      }}
                    >
                      {copied ? <Check className="w-4 h-4" strokeWidth={2.6} /> : <Copy className="w-4 h-4" />}
                      {copied ? t("reconcile_qr_copied") : t("reconcile_qr_copy_btn")}
                    </button>
                    <button
                      type="button"
                      onClick={handleDownloadQr}
                      disabled={!qrDataUrl}
                      className="flex-1 h-10 rounded-full inline-flex items-center justify-center gap-1.5 text-[12.5px] font-extrabold active:scale-95 transition-transform cursor-pointer disabled:opacity-45"
                      style={{
                        backgroundColor: CN.ink,
                        color: CN.inkInverse,
                        fontFamily: CN.fontRounded,
                      }}
                    >
                      <Download className="w-4 h-4" />
                      {t("reconcile_qr_save_btn")}
                    </button>
                  </div>
                </div>
              )}
            </div>
          </motion.div>
        </>
      )}
    </AnimatePresence>
  );
}

// ═══════════════════════════════════════════════════════════════════════════
// 2) QR SCANNER + WORKER LIST + LIVE COMPARISON MODAL ("Quét mã")
// ═══════════════════════════════════════════════════════════════════════════

export interface ReconcileQrScannerModalProps {
  open: boolean;
  onClose: () => void;
  records: LocalRecord[];
  workers: LocalWorker[];
  gardenOwners: LocalGardenOwner[];
  jobType: string;
  calcType?: string | null;
  defaultOwnerId: number | null;
}

type ScanStep = "scan" | "workers" | "compare";

export function ReconcileQrScannerModal({
  open,
  onClose,
  records,
  workers,
  gardenOwners,
  jobType,
  calcType = null,
  defaultOwnerId,
}: ReconcileQrScannerModalProps) {
  const t = useT();
  const matchColors = useMatchColors();

  const [step, setStep] = useState<ScanStep>("scan");
  const [scannedPayload, setScannedPayload] = useState<ReconcileQrPayload | null>(null);
  const [selectedRemoteWorker, setSelectedRemoteWorker] = useState<ReconcileQrWorker | null>(null);
  const [compareOwnerId, setCompareOwnerId] = useState<number | null>(defaultOwnerId);
  const [compareLocalWorkerId, setCompareLocalWorkerId] = useState<number | null>(null);
  const [showLocalOwnerPicker, setShowLocalOwnerPicker] = useState(false);
  const [showLocalWorkerPicker, setShowLocalWorkerPicker] = useState(false);
  const [resultFilter, setResultFilter] = useState<"all" | "diff">("all");

  // Scanner state
  const [cameraError, setCameraError] = useState<string | null>(null);
  const [cameraActive, setCameraActive] = useState(false);
  const [showPasteBox, setShowPasteBox] = useState(false);
  const [pasteText, setPasteText] = useState("");
  const [decodeError, setDecodeError] = useState<string | null>(null);

  const videoRef = useRef<HTMLVideoElement | null>(null);
  const canvasRef = useRef<HTMLCanvasElement | null>(null);
  const fileInputRef = useRef<HTMLInputElement | null>(null);
  const streamRef = useRef<MediaStream | null>(null);
  const rafRef = useRef<number | null>(null);

  const stopCamera = useCallback(() => {
    if (rafRef.current !== null) {
      cancelAnimationFrame(rafRef.current);
      rafRef.current = null;
    }
    if (streamRef.current) {
      for (const track of streamRef.current.getTracks()) {
        track.stop();
      }
      streamRef.current = null;
    }
    if (videoRef.current) {
      videoRef.current.srcObject = null;
    }
    setCameraActive(false);
  }, []);

  const handleDecodedRaw = useCallback(
    (raw: string): boolean => {
      const parsed = decodeReconcilePayload(raw);
      if (!parsed || parsed.w.length === 0) {
        setDecodeError(t("reconcile_qr_invalid"));
        return false;
      }
      stopCamera();
      setDecodeError(null);
      setScannedPayload(parsed);

      // Auto-match local owner by name (fallback to currently selected reconcile owner)
      const matchedOwner = findBestLocalOwnerMatch(parsed.g, gardenOwners);
      setCompareOwnerId(matchedOwner ? matchedOwner.id : defaultOwnerId);
      setSelectedRemoteWorker(null);
      setCompareLocalWorkerId(null);
      setShowLocalOwnerPicker(false);
      setShowLocalWorkerPicker(false);
      setResultFilter("all");
      setStep("workers");
      return true;
    },
    [t, stopCamera, gardenOwners, defaultOwnerId]
  );

  // Reset state whenever modal opens/closes
  useEffect(() => {
    if (open) {
      setStep("scan");
      setScannedPayload(null);
      setSelectedRemoteWorker(null);
      setCompareOwnerId(defaultOwnerId);
      setCompareLocalWorkerId(null);
      setShowLocalOwnerPicker(false);
      setShowLocalWorkerPicker(false);
      setShowPasteBox(false);
      setPasteText("");
      setDecodeError(null);
      setCameraError(null);
      setResultFilter("all");
    } else {
      stopCamera();
    }
  }, [open, defaultOwnerId, stopCamera]);

  // Start / stop live camera when in "scan" step
  useEffect(() => {
    if (!open || step !== "scan") {
      stopCamera();
      return;
    }

    let cancelled = false;

    async function startCamera() {
      setCameraError(null);
      if (!navigator.mediaDevices || !navigator.mediaDevices.getUserMedia) {
        setCameraError(t("reconcile_qr_camera_unavailable"));
        return;
      }
      try {
        const stream = await navigator.mediaDevices.getUserMedia({
          video: {
            facingMode: { ideal: "environment" },
            width: { ideal: 1280 },
            height: { ideal: 720 },
          },
          audio: false,
        });
        if (cancelled) {
          stream.getTracks().forEach((tr) => tr.stop());
          return;
        }
        streamRef.current = stream;
        const video = videoRef.current;
        if (!video) return;
        video.srcObject = stream;
        await video.play();
        setCameraActive(true);

        const scanLoop = () => {
          if (cancelled || !videoRef.current || !canvasRef.current) return;
          const v = videoRef.current;
          const c = canvasRef.current;
          if (v.readyState >= 2 && v.videoWidth > 0 && v.videoHeight > 0) {
            const targetW = Math.min(v.videoWidth, 640);
            const scale = targetW / v.videoWidth;
            const targetH = Math.round(v.videoHeight * scale);
            if (c.width !== targetW || c.height !== targetH) {
              c.width = targetW;
              c.height = targetH;
            }
            const ctx = c.getContext("2d", { willReadFrequently: true });
            if (ctx) {
              ctx.drawImage(v, 0, 0, targetW, targetH);
              const imgData = ctx.getImageData(0, 0, targetW, targetH);
              const result = jsQR(imgData.data, targetW, targetH, {
                inversionAttempts: "dontInvert",
              });
              if (result && result.data) {
                const ok = handleDecodedRaw(result.data);
                if (ok) return;
              }
            }
          }
          rafRef.current = requestAnimationFrame(scanLoop);
        };
        rafRef.current = requestAnimationFrame(scanLoop);
      } catch {
        if (!cancelled) {
          setCameraError(t("reconcile_qr_camera_denied"));
        }
      }
    }

    startCamera();

    return () => {
      cancelled = true;
      stopCamera();
    };
  }, [open, step, stopCamera, handleDecodedRaw, t]);

  const handleImageFile = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    e.target.value = "";
    if (!file) return;
    setDecodeError(null);
    const url = URL.createObjectURL(file);
    try {
      const img = await new Promise<HTMLImageElement>((resolve, reject) => {
        const el = new Image();
        el.onload = () => resolve(el);
        el.onerror = () => reject(new Error("Image load failed"));
        el.src = url;
      });
      const maxDim = 1200;
      const scale = Math.min(1, maxDim / Math.max(img.width, img.height));
      const w = Math.max(1, Math.round(img.width * scale));
      const h = Math.max(1, Math.round(img.height * scale));
      const canvas = document.createElement("canvas");
      canvas.width = w;
      canvas.height = h;
      const ctx = canvas.getContext("2d");
      if (!ctx) throw new Error("No canvas context");
      ctx.drawImage(img, 0, 0, w, h);
      const imageData = ctx.getImageData(0, 0, w, h);
      const result = jsQR(imageData.data, w, h, { inversionAttempts: "attemptBoth" });
      if (!result || !result.data) {
        setDecodeError(t("reconcile_qr_not_found_img"));
        return;
      }
      handleDecodedRaw(result.data);
    } catch {
      setDecodeError(t("reconcile_qr_not_found_img"));
    } finally {
      URL.revokeObjectURL(url);
    }
  };

  const handleSelectRemoteWorker = (rw: ReconcileQrWorker) => {
    setSelectedRemoteWorker(rw);
    const autoLocal = findBestLocalWorkerMatch(rw.n, workers);
    setCompareLocalWorkerId(autoLocal ? autoLocal.id : null);
    setShowLocalWorkerPicker(false);
    setShowLocalOwnerPicker(false);
    setResultFilter("all");
    setStep("compare");
  };

  const compareJobType = scannedPayload?.j || jobType;
  const compareCalcType = scannedPayload?.j ? scannedPayload.ct : calcType;

  const comparison = useMemo(() => {
    if (!scannedPayload || !selectedRemoteWorker) return null;
    const localRecs = filterLocalRecordsForCompare({
      records,
      jobType: compareJobType,
      calcType: compareCalcType,
      ownerId: compareOwnerId,
      workerId: compareLocalWorkerId,
    });
    return compareWorkerRecords({
      remoteWorker: selectedRemoteWorker,
      remoteMode: scannedPayload.m,
      localRecords: localRecs,
    });
  }, [scannedPayload, selectedRemoteWorker, records, compareJobType, compareCalcType, compareOwnerId, compareLocalWorkerId]);

  const workerQuickStatuses = useMemo(() => {
    if (!scannedPayload) return new Map<string, { matchedWorker: LocalWorker | null; isMatch: boolean | null; diffDays: number }>();
    const map = new Map<string, { matchedWorker: LocalWorker | null; isMatch: boolean | null; diffDays: number }>();
    for (const rw of scannedPayload.w) {
      const localW = findBestLocalWorkerMatch(rw.n, workers);
      if (!localW) {
        map.set(rw.n, { matchedWorker: null, isMatch: null, diffDays: 0 });
        continue;
      }
      const localRecs = filterLocalRecordsForCompare({
        records,
        jobType: compareJobType,
        calcType: compareCalcType,
        ownerId: compareOwnerId,
        workerId: localW.id,
      });
      const cmp = compareWorkerRecords({
        remoteWorker: rw,
        remoteMode: scannedPayload.m,
        localRecords: localRecs,
      });
      const diffDays = cmp.mismatchedDays + cmp.onlyLocalDays + cmp.onlyRemoteDays;
      map.set(rw.n, { matchedWorker: localW, isMatch: cmp.isAllMatch, diffDays });
    }
    return map;
  }, [scannedPayload, workers, records, compareJobType, compareCalcType, compareOwnerId]);

  const compareOwnerName =
    compareOwnerId !== null
      ? gardenOwners.find((g) => g.id === compareOwnerId)?.name ?? t("reconcile_qr_all_owners")
      : t("reconcile_qr_all_owners");

  const compareLocalWorkerName =
    compareLocalWorkerId !== null
      ? workers.find((w) => w.id === compareLocalWorkerId)?.name ?? t("reconcile_pick_worker")
      : t("reconcile_qr_not_paired");

  const diffDayCount = comparison
    ? comparison.mismatchedDays + comparison.onlyLocalDays + comparison.onlyRemoteDays
    : 0;

  const visibleDays = useMemo(() => {
    if (!comparison) return [];
    if (resultFilter === "diff") {
      return comparison.days.filter((d) => d.status !== "match");
    }
    return comparison.days;
  }, [comparison, resultFilter]);

  return (
    <AnimatePresence>
      {open && (
        <>
          <motion.div
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            onClick={onClose}
            className="fixed inset-0 z-[55]"
            style={{ backgroundColor: "rgba(21,23,28,0.48)", backdropFilter: "blur(5px)" }}
          />
          <motion.div
            initial={{ y: "100%" }}
            animate={{ y: 0 }}
            exit={{ y: "100%" }}
            transition={{ type: "spring", damping: 28, stiffness: 320 }}
            className="fixed bottom-0 left-1/2 -translate-x-1/2 w-full max-w-md rounded-t-[30px] z-[60] p-5 pb-9 max-h-[88vh] flex flex-col"
            style={{ backgroundColor: CN.surface, fontFamily: CN.fontBody }}
          >
            <div className="flex justify-center pb-3 shrink-0">
              <div className="w-10 h-1.5 rounded-full" style={{ backgroundColor: CN.well }} />
            </div>

            {/* Header */}
            <div className="flex items-center justify-between gap-2 mb-3.5 shrink-0">
              <div className="flex items-center gap-2 min-w-0">
                {step !== "scan" ? (
                  <button
                    type="button"
                    onClick={() => {
                      setShowLocalOwnerPicker(false);
                      setShowLocalWorkerPicker(false);
                      setStep(step === "compare" ? "workers" : "scan");
                    }}
                    className="w-8 h-8 rounded-full flex items-center justify-center shrink-0 active:scale-95 transition-transform cursor-pointer"
                    style={{ backgroundColor: CN.well, color: CN.ink }}
                    aria-label={t("reconcile_qr_back")}
                  >
                    <ChevronLeft className="w-4 h-4" strokeWidth={2.6} />
                  </button>
                ) : (
                  <span
                    className="w-8 h-8 rounded-full flex items-center justify-center shrink-0"
                    style={{ backgroundColor: CN.accent, color: "#FFFFFF" }}
                  >
                    <ScanLine className="w-4 h-4" strokeWidth={2.3} />
                  </span>
                )}
                <h3
                  className="font-extrabold text-[18px] tracking-[-0.015em] leading-tight truncate"
                  style={{ color: CN.ink, fontFamily: CN.fontRounded }}
                >
                  {step === "scan"
                    ? t("reconcile_qr_scan_title")
                    : step === "workers"
                      ? t("reconcile_qr_workers_title")
                      : selectedRemoteWorker?.n ?? t("reconcile_title")}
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

            {/* ── STEP 1: SCAN CAMERA / IMAGE / PASTE ── */}
            {step === "scan" && (
              <div className="flex-1 overflow-y-auto space-y-3">
                <div
                  className="relative w-full aspect-square max-h-[300px] rounded-[26px] overflow-hidden flex items-center justify-center"
                  style={{ backgroundColor: "#15171C" }}
                >
                  <video
                    ref={videoRef}
                    playsInline
                    muted
                    className={cn(
                      "w-full h-full object-cover",
                      !cameraActive && "opacity-0"
                    )}
                  />
                  <canvas ref={canvasRef} className="hidden" />

                  {/* Corner reticle overlay */}
                  {cameraActive && (
                    <div className="absolute inset-0 pointer-events-none flex items-center justify-center">
                      <div className="relative w-[66%] aspect-square">
                        <span className="absolute top-0 left-0 w-7 h-7 border-t-[4px] border-l-[4px] rounded-tl-[14px]" style={{ borderColor: CN.accent }} />
                        <span className="absolute top-0 right-0 w-7 h-7 border-t-[4px] border-r-[4px] rounded-tr-[14px]" style={{ borderColor: CN.accent }} />
                        <span className="absolute bottom-0 left-0 w-7 h-7 border-b-[4px] border-l-[4px] rounded-bl-[14px]" style={{ borderColor: CN.accent }} />
                        <span className="absolute bottom-0 right-0 w-7 h-7 border-b-[4px] border-r-[4px] rounded-br-[14px]" style={{ borderColor: CN.accent }} />
                      </div>
                    </div>
                  )}

                  {!cameraActive && (
                    <div className="absolute inset-0 flex flex-col items-center justify-center text-center px-6 gap-2">
                      {cameraError ? (
                        <>
                          <CameraOff className="w-9 h-9" style={{ color: "rgba(255,255,255,0.65)" }} />
                          <p
                            className="text-[13px] font-bold"
                            style={{ color: "#FFFFFF", fontFamily: CN.fontRounded }}
                          >
                            {cameraError}
                          </p>
                          <p className="text-[11.5px]" style={{ color: "rgba(255,255,255,0.62)" }}>
                            {t("reconcile_qr_fallback_hint")}
                          </p>
                        </>
                      ) : (
                        <>
                          <Camera className="w-8 h-8 animate-pulse" style={{ color: "rgba(255,255,255,0.6)" }} />
                          <p className="text-[12.5px] font-semibold" style={{ color: "rgba(255,255,255,0.72)" }}>
                            {t("reconcile_qr_opening_cam")}
                          </p>
                        </>
                      )}
                    </div>
                  )}
                </div>

                <p
                  className="text-[12.5px] font-semibold text-center px-2"
                  style={{ color: CN.secondary }}
                >
                  {t("reconcile_qr_point_hint")}
                </p>

                {decodeError && (
                  <div
                    className="px-3.5 py-2.5 rounded-[16px] flex items-center gap-2 text-[12.5px] font-bold"
                    style={{ backgroundColor: CN.accentSoft, color: CN.accent, fontFamily: CN.fontRounded }}
                  >
                    <AlertCircle className="w-4 h-4 shrink-0" />
                    <span className="flex-1">{decodeError}</span>
                  </div>
                )}

                <input
                  ref={fileInputRef}
                  type="file"
                  accept="image/*"
                  className="hidden"
                  onChange={handleImageFile}
                />

                <div className="flex items-center gap-2">
                  <button
                    type="button"
                    onClick={() => fileInputRef.current?.click()}
                    className="flex-1 h-11 rounded-full inline-flex items-center justify-center gap-2 text-[13px] font-extrabold active:scale-95 transition-transform cursor-pointer"
                    style={{
                      backgroundColor: CN.canvas,
                      color: CN.ink,
                      fontFamily: CN.fontRounded,
                    }}
                  >
                    <ImageUp className="w-4 h-4" />
                    {t("reconcile_qr_pick_image")}
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      setShowPasteBox((p) => !p);
                      setDecodeError(null);
                    }}
                    className="flex-1 h-11 rounded-full inline-flex items-center justify-center gap-2 text-[13px] font-extrabold active:scale-95 transition-transform cursor-pointer"
                    style={{
                      backgroundColor: showPasteBox ? CN.ink : CN.canvas,
                      color: showPasteBox ? CN.inkInverse : CN.ink,
                      fontFamily: CN.fontRounded,
                    }}
                  >
                    <ClipboardPaste className="w-4 h-4" />
                    {t("reconcile_qr_paste_btn")}
                  </button>
                </div>

                <AnimatePresence initial={false}>
                  {showPasteBox && (
                    <motion.div
                      initial={{ height: 0, opacity: 0 }}
                      animate={{ height: "auto", opacity: 1 }}
                      exit={{ height: 0, opacity: 0 }}
                      className="overflow-hidden"
                    >
                      <div className="pt-1 space-y-2">
                        <textarea
                          rows={3}
                          value={pasteText}
                          onChange={(e) => setPasteText(e.target.value)}
                          placeholder={t("reconcile_qr_paste_placeholder")}
                          className="w-full rounded-[18px] p-3 text-[12.5px] outline-none resize-none"
                          style={{
                            backgroundColor: CN.canvas,
                            color: CN.ink,
                            fontFamily: "monospace",
                          }}
                        />
                        <button
                          type="button"
                          onClick={() => handleDecodedRaw(pasteText)}
                          disabled={!pasteText.trim()}
                          className="w-full h-10 rounded-full text-[13px] font-extrabold active:scale-[0.98] transition-transform cursor-pointer disabled:opacity-45"
                          style={{
                            backgroundColor: CN.accent,
                            color: "#FFFFFF",
                            fontFamily: CN.fontRounded,
                          }}
                        >
                          {t("reconcile_qr_decode_btn")}
                        </button>
                      </div>
                    </motion.div>
                  )}
                </AnimatePresence>
              </div>
            )}

            {/* ── STEP 2: SCANNED WORKER LIST ── */}
            {step === "workers" && scannedPayload && (
              <div className="flex-1 overflow-y-auto pr-0.5 space-y-3">
                {/* Summary / owner match pill */}
                <div className="space-y-2">
                  <button
                    type="button"
                    onClick={() => setShowLocalOwnerPicker((p) => !p)}
                    className="w-full flex items-center gap-3 px-3.5 py-2.5 rounded-[20px] transition-transform active:scale-[0.98] cursor-pointer"
                    style={{ backgroundColor: showLocalOwnerPicker ? CN.well : CN.canvas }}
                  >
                    <OwnerAvatarIcon size={30} onWell={showLocalOwnerPicker} ownerId={compareOwnerId} />
                    <div className="flex-1 text-left min-w-0">
                      <p className="text-[11px] font-semibold" style={{ color: CN.secondary }}>
                        {t("reconcile_qr_compare_owner")}
                        {scannedPayload.g ? ` · ${scannedPayload.g}` : ""}
                      </p>
                      <p
                        className="font-extrabold text-[14px] truncate leading-tight"
                        style={{ color: CN.ink, fontFamily: CN.fontRounded }}
                      >
                        {compareOwnerName}
                      </p>
                    </div>
                    <ChevronRight
                      className={cn("w-4 h-4 shrink-0 transition-transform", showLocalOwnerPicker && "rotate-90")}
                      style={{ color: CN.tertiary }}
                    />
                  </button>
                  <AnimatePresence initial={false}>
                    {showLocalOwnerPicker && (
                      <motion.div
                        initial={{ height: 0, opacity: 0 }}
                        animate={{ height: "auto", opacity: 1 }}
                        exit={{ height: 0, opacity: 0 }}
                        className="overflow-hidden"
                      >
                        <div className="space-y-1.5 py-1 max-h-36 overflow-y-auto">
                          <button
                            type="button"
                            onClick={() => {
                              setCompareOwnerId(null);
                              setShowLocalOwnerPicker(false);
                            }}
                            className="w-full flex items-center gap-2.5 text-left px-3 py-2 rounded-[14px] text-[13px] font-bold cursor-pointer"
                            style={{
                              backgroundColor: compareOwnerId === null ? CN.ink : CN.canvas,
                              color: compareOwnerId === null ? CN.inkInverse : CN.ink,
                              fontFamily: CN.fontRounded,
                            }}
                          >
                            <span className="flex-1 truncate">{t("reconcile_qr_all_owners")}</span>
                            {compareOwnerId === null && <Check className="w-4 h-4 shrink-0" strokeWidth={2.8} />}
                          </button>
                          {gardenOwners.map((g) => {
                            const active = compareOwnerId === g.id;
                            return (
                              <button
                                type="button"
                                key={g.id}
                                onClick={() => {
                                  setCompareOwnerId(g.id);
                                  setShowLocalOwnerPicker(false);
                                }}
                                className="w-full flex items-center gap-2.5 text-left px-3 py-2 rounded-[14px] text-[13px] font-bold cursor-pointer"
                                style={{
                                  backgroundColor: active ? CN.ink : CN.canvas,
                                  color: active ? CN.inkInverse : CN.ink,
                                  fontFamily: CN.fontRounded,
                                }}
                              >
                                <OwnerAvatarIcon size={24} onWell={active} ownerId={g.id} />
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

                <div className="flex items-center justify-between px-1">
                  <p className="text-[12px] font-bold" style={{ color: CN.secondary, fontFamily: CN.fontRounded }}>
                    {t("reconcile_qr_tap_worker_hint")}
                  </p>
                  <span
                    className="text-[10.5px] font-extrabold px-2 py-0.5 rounded-full shrink-0"
                    style={{ backgroundColor: CN.well, color: CN.secondary, fontFamily: CN.fontRounded }}
                  >
                    {scannedPayload.m === "full" ? t("reconcile_mode_cols") : t("reconcile_mode_kg")}
                  </span>
                </div>

                <div className="space-y-2">
                  {scannedPayload.w.map((rw) => {
                    const quick = workerQuickStatuses.get(rw.n);
                    return (
                      <button
                        key={rw.n}
                        type="button"
                        onClick={() => handleSelectRemoteWorker(rw)}
                        className="w-full flex items-center gap-3 px-3.5 py-3 rounded-[22px] transition-transform active:scale-[0.98] cursor-pointer text-left"
                        style={{ backgroundColor: CN.canvas }}
                      >
                        <WorkerAvatarIcon size={36} workerId={quick?.matchedWorker?.id ?? null} />
                        <div className="flex-1 min-w-0">
                          <p
                            className="font-extrabold text-[15px] truncate leading-tight"
                            style={{ color: CN.ink, fontFamily: CN.fontRounded }}
                          >
                            {rw.n}
                          </p>
                          <p className="text-[12px] font-semibold tabular-nums mt-0.5" style={{ color: CN.secondary }}>
                            {rw.r.length} {t("reconcile_qr_days_unit")} · {rw.totalKg} kg
                          </p>
                        </div>

                        {quick?.matchedWorker === null ? (
                          <span
                            className="px-2.5 py-1 rounded-full text-[11px] font-extrabold shrink-0"
                            style={{
                              backgroundColor: CN.well,
                              color: CN.secondary,
                              fontFamily: CN.fontRounded,
                            }}
                          >
                            {t("reconcile_qr_unpaired_badge")}
                          </span>
                        ) : quick?.isMatch ? (
                          <span
                            className="px-2.5 py-1 rounded-full text-[11px] font-extrabold inline-flex items-center gap-1 shrink-0"
                            style={{
                              backgroundColor: matchColors.bg,
                              color: matchColors.fg,
                              fontFamily: CN.fontRounded,
                            }}
                          >
                            <CheckCircle2 className="w-3.5 h-3.5" />
                            {t("reconcile_qr_match")}
                          </span>
                        ) : (
                          <span
                            className="px-2.5 py-1 rounded-full text-[11px] font-extrabold inline-flex items-center gap-1 shrink-0"
                            style={{
                              backgroundColor: CN.accentSoft,
                              color: CN.accent,
                              fontFamily: CN.fontRounded,
                            }}
                          >
                            <AlertCircle className="w-3.5 h-3.5" />
                            {t("reconcile_qr_mismatch")}
                          </span>
                        )}
                      </button>
                    );
                  })}
                </div>
              </div>
            )}

            {/* ── STEP 3: INSTANT COMPARISON RESULT ── */}
            {step === "compare" && scannedPayload && selectedRemoteWorker && comparison && (
              <div className="flex-1 overflow-y-auto pr-0.5 space-y-3">
                {/* Overall Verdict Banner */}
                <div
                  className="p-4 rounded-[24px] flex items-center gap-3.5"
                  style={{
                    backgroundColor: comparison.isAllMatch ? matchColors.bg : CN.accentSoft,
                  }}
                >
                  <div
                    className="w-11 h-11 rounded-full flex items-center justify-center shrink-0"
                    style={{
                      backgroundColor: comparison.isAllMatch ? matchColors.fg : CN.accent,
                      color: "#FFFFFF",
                    }}
                  >
                    {comparison.isAllMatch ? (
                      <CheckCircle2 className="w-6 h-6" strokeWidth={2.4} />
                    ) : (
                      <AlertCircle className="w-6 h-6" strokeWidth={2.4} />
                    )}
                  </div>
                  <div className="flex-1 min-w-0">
                    <p
                      className="font-black text-[18px] leading-tight"
                      style={{
                        color: comparison.isAllMatch ? matchColors.fg : CN.accent,
                        fontFamily: CN.fontRounded,
                      }}
                    >
                      {comparison.isAllMatch
                        ? t("reconcile_qr_verdict_match")
                        : t("reconcile_qr_verdict_mismatch")}
                    </p>
                    <p
                      className="text-[12.5px] font-bold mt-0.5 tabular-nums"
                      style={{ color: CN.text }}
                    >
                      {comparison.isAllMatch
                        ? `${comparison.matchedDays}/${comparison.days.length} ${t("reconcile_qr_days_unit")} · ${comparison.localTotalKg} kg`
                        : `${comparison.matchedDays} ${t("reconcile_qr_match_short")} · ${diffDayCount} ${t("reconcile_qr_mismatch_short")}${comparison.diffKg !== 0 ? ` · ${formatSignedKg(comparison.diffKg)}` : ""}`}
                    </p>
                  </div>
                </div>

                {/* Pairing selector so user can swap local worker / owner if names differ across devices */}
                <div className="space-y-1.5">
                  <button
                    type="button"
                    onClick={() => {
                      setShowLocalWorkerPicker((p) => !p);
                      setShowLocalOwnerPicker(false);
                    }}
                    className="w-full flex items-center gap-2.5 px-3.5 py-2.5 rounded-[18px] cursor-pointer active:scale-[0.99] transition-transform"
                    style={{ backgroundColor: showLocalWorkerPicker ? CN.well : CN.canvas }}
                  >
                    <WorkerAvatarIcon size={28} workerId={compareLocalWorkerId} />
                    <div className="flex-1 text-left min-w-0">
                      <p className="text-[10.5px] font-semibold" style={{ color: CN.secondary }}>
                        {t("reconcile_qr_local_worker_label")}
                      </p>
                      <p
                        className="text-[13.5px] font-extrabold truncate leading-tight"
                        style={{ color: CN.ink, fontFamily: CN.fontRounded }}
                      >
                        {compareLocalWorkerName}
                      </p>
                    </div>
                    <ChevronRight
                      className={cn("w-4 h-4 shrink-0 transition-transform", showLocalWorkerPicker && "rotate-90")}
                      style={{ color: CN.tertiary }}
                    />
                  </button>
                  <AnimatePresence initial={false}>
                    {showLocalWorkerPicker && (
                      <motion.div
                        initial={{ height: 0, opacity: 0 }}
                        animate={{ height: "auto", opacity: 1 }}
                        exit={{ height: 0, opacity: 0 }}
                        className="overflow-hidden"
                      >
                        <div className="space-y-1.5 py-1 max-h-36 overflow-y-auto">
                          {workers.map((w) => {
                            const active = compareLocalWorkerId === w.id;
                            return (
                              <button
                                key={w.id}
                                type="button"
                                onClick={() => {
                                  setCompareLocalWorkerId(w.id);
                                  setShowLocalWorkerPicker(false);
                                }}
                                className="w-full flex items-center gap-2.5 text-left px-3 py-2 rounded-[14px] text-[13px] font-bold cursor-pointer"
                                style={{
                                  backgroundColor: active ? CN.ink : CN.canvas,
                                  color: active ? CN.inkInverse : CN.ink,
                                  fontFamily: CN.fontRounded,
                                }}
                              >
                                <WorkerAvatarIcon size={24} inverted={active} workerId={w.id} />
                                <span className="flex-1 truncate">{w.name}</span>
                                {active && <Check className="w-4 h-4 shrink-0" strokeWidth={2.8} />}
                              </button>
                            );
                          })}
                        </div>
                      </motion.div>
                    )}
                  </AnimatePresence>

                  {compareLocalWorkerId === null && (
                    <p
                      className="text-[11.5px] font-semibold px-2"
                      style={{ color: CN.accent }}
                    >
                      {t("reconcile_qr_pick_local_hint")}
                    </p>
                  )}

                  {scannedPayload.m === "kg" && (
                    <p
                      className="text-[11px] font-semibold px-2"
                      style={{ color: CN.secondary }}
                    >
                      {t("reconcile_qr_compact_note")}
                    </p>
                  )}
                </div>

                {/* Filter pill when there are both matched and mismatched days */}
                {comparison.matchedDays > 0 && diffDayCount > 0 && (
                  <div className="flex rounded-full p-1" style={{ backgroundColor: CN.canvas }}>
                    <button
                      type="button"
                      onClick={() => setResultFilter("all")}
                      className="flex-1 py-1.5 rounded-full text-[12px] font-bold cursor-pointer"
                      style={{
                        backgroundColor: resultFilter === "all" ? CN.ink : "transparent",
                        color: resultFilter === "all" ? CN.inkInverse : CN.secondary,
                        fontFamily: CN.fontRounded,
                      }}
                    >
                      {t("reconcile_qr_filter_all")} ({comparison.days.length})
                    </button>
                    <button
                      type="button"
                      onClick={() => setResultFilter("diff")}
                      className="flex-1 py-1.5 rounded-full text-[12px] font-bold cursor-pointer"
                      style={{
                        backgroundColor: resultFilter === "diff" ? CN.accent : "transparent",
                        color: resultFilter === "diff" ? "#FFFFFF" : CN.secondary,
                        fontFamily: CN.fontRounded,
                      }}
                    >
                      {t("reconcile_qr_mismatch")} ({diffDayCount})
                    </button>
                  </div>
                )}

                {/* Date-by-date comparison cards */}
                <div className="space-y-2.5">
                  {visibleDays.map((day) => {
                    const isMatch = day.status === "match";
                    const badgeLabel =
                      day.status === "match"
                        ? t("reconcile_qr_match")
                        : day.status === "only_local"
                          ? t("reconcile_qr_only_local")
                          : day.status === "only_remote"
                            ? t("reconcile_qr_only_remote")
                            : t("reconcile_qr_mismatch");

                    return (
                      <div
                        key={day.date}
                        className="rounded-[22px] overflow-hidden"
                        style={{
                          backgroundColor: CN.canvas,
                          boxShadow: isMatch ? `inset 0 0 0 1px ${matchColors.ring}` : `inset 0 0 0 1.5px ${CN.accent}`,
                        }}
                      >
                        {/* Day header */}
                        <div
                          className="px-4 py-2.5 flex items-center justify-between gap-2"
                          style={{ borderBottom: `1px solid ${CN.hairline}` }}
                        >
                          <span
                            className="text-[13.5px] font-extrabold tabular-nums"
                            style={{ color: CN.ink, fontFamily: CN.fontRounded }}
                          >
                            {format(parseISO(day.date), "dd/MM/yyyy")}
                          </span>
                          <span
                            className="text-[10.5px] font-extrabold px-2.5 py-0.5 rounded-full inline-flex items-center gap-1 shrink-0"
                            style={{
                              backgroundColor: isMatch ? matchColors.bg : CN.accentSoft,
                              color: isMatch ? matchColors.fg : CN.accent,
                              fontFamily: CN.fontRounded,
                            }}
                          >
                            {isMatch ? (
                              <CheckCircle2 className="w-3 h-3" />
                            ) : (
                              <AlertCircle className="w-3 h-3" />
                            )}
                            {badgeLabel}
                          </span>
                        </div>

                        {/* Columns */}
                        <div className="px-4 py-2.5 space-y-2">
                          {day.columns.map((col) => {
                            const colMatch = col.status === "match" && day.status !== "only_local" && day.status !== "only_remote";
                            return (
                              <div key={col.colIndex} className="space-y-1">
                                <div className="flex items-center justify-between gap-2">
                                  <span
                                    className="text-[12px] font-bold"
                                    style={{
                                      color: colMatch ? CN.secondary : CN.accent,
                                      fontFamily: CN.fontRounded,
                                    }}
                                  >
                                    {t("col_label")} {col.colIndex + 1}
                                  </span>
                                  {colMatch ? (
                                    <span
                                      className="text-[11px] font-extrabold inline-flex items-center gap-1 tabular-nums"
                                      style={{ color: matchColors.fg, fontFamily: CN.fontRounded }}
                                    >
                                      <Check className="w-3 h-3" strokeWidth={2.8} />
                                      {col.localSum} kg
                                    </span>
                                  ) : (
                                    <span
                                      className="text-[10.5px] font-extrabold px-2 py-0.5 rounded-full tabular-nums"
                                      style={{
                                        backgroundColor: CN.accentSoft,
                                        color: CN.accent,
                                        fontFamily: CN.fontRounded,
                                      }}
                                    >
                                      {col.sumMismatch
                                        ? `${t("reconcile_qr_mismatch")} (${formatSignedKg(col.sumDiff)})`
                                        : t("reconcile_qr_mismatch_cells")}
                                    </span>
                                  )}
                                </div>

                                {colMatch ? (
                                  scannedPayload.m === "full" && col.localValues.length > 0 && (
                                    <p
                                      className="text-[12.5px] font-bold tabular-nums pl-1"
                                      style={{ color: CN.ink, fontFamily: CN.fontRounded }}
                                    >
                                      {col.localValues.join(" | ")}
                                      <span className="font-normal mx-1.5" style={{ color: CN.tertiary }}>=</span>
                                      <span style={{ color: matchColors.fg }}>{col.localSum} kg</span>
                                    </p>
                                  )
                                ) : (
                                  <div
                                    className="rounded-[14px] p-2.5 space-y-1.5"
                                    style={{ backgroundColor: CN.surface }}
                                  >
                                    {/* Local row */}
                                    <div className="flex items-start gap-2 text-[12px]">
                                      <span
                                        className="font-bold w-[68px] shrink-0 pt-0.5"
                                        style={{ color: CN.secondary }}
                                      >
                                        {t("reconcile_qr_this_device")}
                                      </span>
                                      <div
                                        className="flex-1 flex flex-wrap items-center gap-1 tabular-nums font-bold"
                                        style={{ color: CN.ink, fontFamily: CN.fontRounded }}
                                      >
                                        {scannedPayload.m === "full" ? (
                                          col.localValues.length > 0 ? (
                                            col.localValues.map((v, vi) => (
                                              <span
                                                key={vi}
                                                className="px-1.5 py-0.5 rounded-[6px]"
                                                style={
                                                  col.cellMismatches[vi]
                                                    ? { backgroundColor: CN.accentSoft, color: CN.accent }
                                                    : undefined
                                                }
                                              >
                                                {v}
                                              </span>
                                            ))
                                          ) : (
                                            <span style={{ color: CN.tertiary }}>—</span>
                                          )
                                        ) : null}
                                        <span
                                          className="ml-auto font-extrabold"
                                          style={{ color: col.sumMismatch ? CN.accent : CN.ink }}
                                        >
                                          = {col.localSum} kg
                                        </span>
                                      </div>
                                    </div>

                                    {/* Remote row */}
                                    <div
                                      className="flex items-start gap-2 text-[12px] pt-1.5"
                                      style={{ borderTop: `1px solid ${CN.hairline}` }}
                                    >
                                      <span
                                        className="font-bold w-[68px] shrink-0 pt-0.5"
                                        style={{ color: CN.secondary }}
                                      >
                                        {t("reconcile_qr_other_device")}
                                      </span>
                                      <div
                                        className="flex-1 flex flex-wrap items-center gap-1 tabular-nums font-bold"
                                        style={{ color: CN.ink, fontFamily: CN.fontRounded }}
                                      >
                                        {scannedPayload.m === "full" ? (
                                          col.remoteValues.length > 0 ? (
                                            col.remoteValues.map((v, vi) => (
                                              <span
                                                key={vi}
                                                className="px-1.5 py-0.5 rounded-[6px]"
                                                style={
                                                  col.cellMismatches[vi]
                                                    ? { backgroundColor: CN.accentSoft, color: CN.accent }
                                                    : undefined
                                                }
                                              >
                                                {v}
                                              </span>
                                            ))
                                          ) : (
                                            <span style={{ color: CN.tertiary }}>—</span>
                                          )
                                        ) : null}
                                        <span
                                          className="ml-auto font-extrabold"
                                          style={{ color: col.sumMismatch ? CN.accent : CN.ink }}
                                        >
                                          = {col.remoteSum} kg
                                        </span>
                                      </div>
                                    </div>
                                  </div>
                                )}
                              </div>
                            );
                          })}
                        </div>

                        {/* Day Total footer */}
                        <div
                          className="px-4 py-2 flex items-center justify-between gap-2 text-[12px] tabular-nums"
                          style={{ backgroundColor: CN.well, fontFamily: CN.fontRounded }}
                        >
                          <span className="font-semibold" style={{ color: CN.secondary }}>
                            {t("reconcile_total")}
                          </span>
                          <span className="font-extrabold" style={{ color: isMatch ? matchColors.fg : CN.accent }}>
                            {isMatch
                              ? `${day.localTotalKg} kg`
                              : `${day.localTotalKg} kg ↔ ${day.remoteTotalKg} kg (${formatSignedKg(day.totalDiff)})`}
                          </span>
                        </div>
                      </div>
                    );
                  })}
                </div>

                {/* Overall totals Hero Card */}
                <div
                  className="p-4 rounded-[22px] space-y-2"
                  style={{ backgroundColor: CN.cardInkBg }}
                >
                  <div className="flex items-center justify-between gap-2 text-[13px] tabular-nums">
                    <span className="font-semibold" style={{ color: CN.cardInkMuted, fontFamily: CN.fontRounded }}>
                      {t("reconcile_qr_this_device")}
                    </span>
                    <span className="font-extrabold" style={{ color: CN.cardInkFg, fontFamily: CN.fontRounded }}>
                      {comparison.localTotalKg} kg
                    </span>
                  </div>
                  <div className="flex items-center justify-between gap-2 text-[13px] tabular-nums">
                    <span className="font-semibold" style={{ color: CN.cardInkMuted, fontFamily: CN.fontRounded }}>
                      {t("reconcile_qr_other_device")}
                    </span>
                    <span className="font-extrabold" style={{ color: CN.cardInkFg, fontFamily: CN.fontRounded }}>
                      {comparison.remoteTotalKg} kg
                    </span>
                  </div>
                  <div
                    className="pt-2 flex items-center justify-between gap-2 text-[14px] tabular-nums"
                    style={{ borderTop: "1px solid rgba(255,255,255,0.14)" }}
                  >
                    <span className="font-bold" style={{ color: CN.cardInkMuted, fontFamily: CN.fontRounded }}>
                      {t("reconcile_qr_result_label")}
                    </span>
                    <span
                      className="font-black"
                      style={{
                        color: comparison.isAllMatch ? "#4ADE80" : "#FF6A4A",
                        fontFamily: CN.fontRounded,
                      }}
                    >
                      {comparison.isAllMatch
                        ? t("reconcile_qr_match")
                        : `${t("reconcile_qr_mismatch")} (${formatSignedKg(comparison.diffKg)})`}
                    </span>
                  </div>
                </div>
              </div>
            )}
          </motion.div>
        </>
      )}
    </AnimatePresence>
  );
}
