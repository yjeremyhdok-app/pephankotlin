import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import { motion, AnimatePresence } from "framer-motion";
import QRCode from "qrcode";
import jsQR from "jsqr";
import { format, parseISO } from "date-fns";
import { useQueryClient } from "@tanstack/react-query";
import {
  X,
  Check,
  CheckCircle2,
  AlertCircle,
  Copy,
  Download,
  ImageUp,
  ClipboardPaste,
  Camera,
  CameraOff,
  ChevronLeft,
  Calendar,
  Plus,
  Trash2,
  Loader2,
  RefreshCw,
} from "lucide-react";
import { toast } from "sonner";
import { CN } from "@/theme/cornerNook";
import { copyTextNative, saveImageNative } from "@/lib/native-utils";
import { useT } from "@/hooks/use-language";
import { useTheme } from "@/hooks/use-theme";
import { useLocalData } from "@/hooks/use-local-data";
import { sound } from "@/lib/sound";
import { WorkerAvatarIcon, OwnerAvatarIcon } from "@/components/SwitchFAB";
import { IcoQrScan, IcoQrGenerate, IcoDocScan } from "@/components/icons/AppIcons";
import { CornerNookDatePicker } from "@/components/ui/CornerNookDatePicker";
import {
  createGardenOwner,
  createWorker,
  getGardenOwners,
  getWorkers,
  upsertRecord,
} from "@/lib/local-db";
import { findBestLocalOwnerMatch, findBestLocalWorkerMatch, roundKg } from "@/lib/reconcile-qr";
import {
  SYNC_QR_MAX_HARD_BYTES,
  SYNC_QR_MAX_RECOMMENDED_BYTES,
  buildSyncQrPayload,
  computeColumnsTotalKg,
  decodeSyncPayload,
  encodeSyncPayload,
  getKhoanRecordsForPair,
  importSyncPayloadIntoLocalDb,
  isHaiKhoanJob,
  type SyncImportSummary,
  type SyncQrPayload,
} from "@/lib/sync-qr";
import {
  DOC_ROWS_PER_COL,
  parseDocumentOcrText,
  runLocalDocumentOcr,
  stringColumnsToNumeric,
} from "@/lib/doc-ocr";

type SyncTab = "scan" | "generate" | "doc";

export interface QrDataSyncModalProps {
  open: boolean;
  onClose: () => void;
  jobType: string | null;
  calcType?: string | null;
  defaultWorkerId: number | null;
  defaultOwnerId: number | null;
}

function formatDateVi(isoDate: string): string {
  try {
    return format(parseISO(isoDate), "dd/MM/yyyy");
  } catch {
    return isoDate;
  }
}

function useStatusColors() {
  const { theme } = useTheme();
  const isDark = theme === "dark";
  return {
    okBg: isDark ? "rgba(34, 197, 94, 0.16)" : "#E7F7EE",
    okFg: isDark ? "#4ADE80" : "#15803D",
    warnBg: isDark ? "rgba(255, 106, 74, 0.16)" : "#FFE2DA",
    warnFg: isDark ? "#FF8A70" : "#D13F20",
  };
}

export function QrDataSyncModal({
  open,
  onClose,
  jobType,
  calcType = null,
  defaultWorkerId,
  defaultOwnerId,
}: QrDataSyncModalProps) {
  const t = useT();
  const statusColors = useStatusColors();
  const queryClient = useQueryClient();
  const { workers, gardenOwners, allRecords, reloadAll } = useLocalData();

  const safeJobType = useMemo(
    () => (jobType && isHaiKhoanJob(jobType, calcType) ? jobType : "hai_ca_phe"),
    [jobType, calcType]
  );

  const [activeTab, setActiveTab] = useState<SyncTab>("scan");

  // Refresh app queries + local state after any DB mutation
  const syncAppData = useCallback(() => {
    reloadAll();
    queryClient.invalidateQueries();
    window.dispatchEvent(new Event("pephan:records-changed"));
  }, [reloadAll, queryClient]);

  // ── Shared QR/Doc reset on open ────────────────────────────────────────────
  useEffect(() => {
    if (!open) return;
    setActiveTab("scan");
    setScanError(null);
    setImportSummary(null);
    setLastScannedPayload(null);
    setPasteMode(false);
    setPasteText("");

    setGenOwnerId(defaultOwnerId ?? gardenOwners[0]?.id ?? null);
    setGenWorkerId(defaultWorkerId ?? workers[0]?.id ?? null);
    setGenAllDates(true);
    setGenSelectedDate(null);
    setGeneratedPayload(null);
    setQrDataUrl("");
    setCopied(false);

    setDocStage("capture");
    setDocError(null);
    setDocProgress(0);
    setDocPreviewUrl((prev) => {
      if (prev) URL.revokeObjectURL(prev);
      return null;
    });
    setDocDate(format(new Date(), "yyyy-MM-dd"));
    setDocWorkerId(defaultWorkerId);
    setDocWorkerName(
      defaultWorkerId ? workers.find((w) => w.id === defaultWorkerId)?.name ?? "" : ""
    );
    setDocOwnerId(defaultOwnerId ?? gardenOwners[0]?.id ?? null);
    setDocColumns([Array(DOC_ROWS_PER_COL).fill("")]);
    setDocRawText("");
  }, [open, defaultOwnerId, defaultWorkerId]); // eslint-disable-line react-hooks/exhaustive-deps

  // ═══════════════════════════════════════════════════════════════════════════
  // TAB 1: SCAN QR -> IMMEDIATE IMPORT
  // ═══════════════════════════════════════════════════════════════════════════
  const scanVideoRef = useRef<HTMLVideoElement | null>(null);
  const scanCanvasRef = useRef<HTMLCanvasElement | null>(null);
  const scanStreamRef = useRef<MediaStream | null>(null);
  const scanRafRef = useRef<number | null>(null);
  const scanLockedRef = useRef(false);
  const qrImageInputRef = useRef<HTMLInputElement | null>(null);

  const [scanCamState, setScanCamState] = useState<"idle" | "opening" | "active" | "denied" | "unavailable">("idle");
  const [scanError, setScanError] = useState<string | null>(null);
  const [pasteMode, setPasteMode] = useState(false);
  const [pasteText, setPasteText] = useState("");
  const [lastScannedPayload, setLastScannedPayload] = useState<SyncQrPayload | null>(null);
  const [importSummary, setImportSummary] = useState<SyncImportSummary | null>(null);

  const stopScanCamera = useCallback(() => {
    if (scanRafRef.current !== null) {
      cancelAnimationFrame(scanRafRef.current);
      scanRafRef.current = null;
    }
    if (scanStreamRef.current) {
      scanStreamRef.current.getTracks().forEach((tr) => tr.stop());
      scanStreamRef.current = null;
    }
    if (scanVideoRef.current) {
      scanVideoRef.current.srcObject = null;
    }
  }, []);

  const handleDecodedQrString = useCallback(
    (raw: string) => {
      const result = decodeSyncPayload(raw);
      if (!result.ok) {
        if (result.reason === "is_reconcile_qr") {
          setScanError(t("sync_qr_err_reconcile_code"));
        } else if (result.reason === "not_khoan") {
          setScanError(t("sync_qr_err_not_khoan"));
        } else {
          setScanError(t("sync_qr_err_invalid"));
        }
        return false;
      }

      setScanError(null);
      stopScanCamera();
      sound.success();

      // Immediately import missing hái khoán records
      const summary = importSyncPayloadIntoLocalDb(result.payload, {
        overwriteConflicts: false,
      });
      setLastScannedPayload(result.payload);
      setImportSummary(summary);
      syncAppData();

      if (summary.addedDays > 0) {
        toast.success(`${t("sync_qr_imported_toast")} ${summary.addedDays} ${t("reconcile_qr_days_unit")}`);
      } else if (summary.conflictDays.length > 0) {
        toast.info(t("sync_qr_has_conflicts"));
      } else {
        toast.success(t("sync_qr_already_up_to_date"));
      }
      return true;
    },
    [stopScanCamera, syncAppData, t]
  );

  const handleOverwriteConflicts = useCallback(() => {
    if (!lastScannedPayload) return;
    sound.success();
    const summary = importSyncPayloadIntoLocalDb(lastScannedPayload, {
      overwriteConflicts: true,
    });
    setImportSummary(summary);
    syncAppData();
    toast.success(`${t("sync_qr_updated_toast")} ${summary.updatedDays} ${t("reconcile_qr_days_unit")}`);
  }, [lastScannedPayload, syncAppData, t]);

  useEffect(() => {
    const shouldRun = open && activeTab === "scan" && !importSummary && !pasteMode;
    if (!shouldRun) {
      stopScanCamera();
      return;
    }

    let cancelled = false;
    scanLockedRef.current = false;

    const startCamera = async () => {
      if (typeof navigator === "undefined" || !navigator.mediaDevices?.getUserMedia) {
        setScanCamState("unavailable");
        return;
      }
      setScanCamState("opening");
      try {
        const stream = await navigator.mediaDevices.getUserMedia({
          video: { facingMode: { ideal: "environment" } },
          audio: false,
        });
        if (cancelled) {
          stream.getTracks().forEach((tr) => tr.stop());
          return;
        }
        scanStreamRef.current = stream;
        const video = scanVideoRef.current;
        if (video) {
          video.srcObject = stream;
          await video.play().catch(() => {});
        }
        setScanCamState("active");

        const tick = () => {
          if (cancelled || scanLockedRef.current) return;
          const v = scanVideoRef.current;
          const c = scanCanvasRef.current;
          if (v && c && v.readyState >= 2 && v.videoWidth > 0) {
            const w = Math.min(720, v.videoWidth);
            const h = Math.round((v.videoHeight / v.videoWidth) * w);
            c.width = w;
            c.height = h;
            const ctx = c.getContext("2d", { willReadFrequently: true });
            if (ctx) {
              ctx.drawImage(v, 0, 0, w, h);
              const imgData = ctx.getImageData(0, 0, w, h);
              const code = jsQR(imgData.data, w, h, { inversionAttempts: "attemptBoth" });
              if (code?.data) {
                scanLockedRef.current = true;
                const ok = handleDecodedQrString(code.data);
                if (!ok) {
                  setTimeout(() => {
                    scanLockedRef.current = false;
                  }, 1400);
                }
                return;
              }
            }
          }
          scanRafRef.current = requestAnimationFrame(tick);
        };
        scanRafRef.current = requestAnimationFrame(tick);
      } catch {
        if (!cancelled) setScanCamState("denied");
      }
    };

    startCamera();
    return () => {
      cancelled = true;
      stopScanCamera();
    };
  }, [open, activeTab, importSummary, pasteMode, stopScanCamera, handleDecodedQrString]);

  const handleQrImagePick = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    e.target.value = "";
    if (!file) return;
    setScanError(null);
    const url = URL.createObjectURL(file);
    const img = new Image();
    img.onload = () => {
      URL.revokeObjectURL(url);
      const scale = Math.min(1, 1400 / Math.max(img.width, img.height));
      const w = Math.max(1, Math.round(img.width * scale));
      const h = Math.max(1, Math.round(img.height * scale));
      const canvas = document.createElement("canvas");
      canvas.width = w;
      canvas.height = h;
      const ctx = canvas.getContext("2d", { willReadFrequently: true });
      if (!ctx) return;
      ctx.drawImage(img, 0, 0, w, h);
      const imgData = ctx.getImageData(0, 0, w, h);
      const code = jsQR(imgData.data, w, h, { inversionAttempts: "attemptBoth" });
      if (code?.data) {
        handleDecodedQrString(code.data);
      } else {
        setScanError(t("reconcile_qr_not_found_img"));
      }
    };
    img.onerror = () => {
      URL.revokeObjectURL(url);
      setScanError(t("reconcile_qr_not_found_img"));
    };
    img.src = url;
  };

  // ═══════════════════════════════════════════════════════════════════════════
  // TAB 2: GENERATE QR (owner + worker + specific date or all dates)
  // ═══════════════════════════════════════════════════════════════════════════
  const [genOwnerId, setGenOwnerId] = useState<number | null>(defaultOwnerId);
  const [genWorkerId, setGenWorkerId] = useState<number | null>(defaultWorkerId);
  const [genAllDates, setGenAllDates] = useState(true);
  const [genSelectedDate, setGenSelectedDate] = useState<string | null>(null);
  const [generatedPayload, setGeneratedPayload] = useState<SyncQrPayload | null>(null);
  const [qrDataUrl, setQrDataUrl] = useState("");
  const [copied, setCopied] = useState(false);

  const pairRecords = useMemo(
    () =>
      getKhoanRecordsForPair({
        records: allRecords,
        workerId: genWorkerId,
        ownerId: genOwnerId,
        jobType: safeJobType,
        calcType,
      }),
    [allRecords, genWorkerId, genOwnerId, safeJobType, calcType]
  );

  const availableDates = useMemo(() => {
    const set = new Set<string>();
    for (const r of pairRecords) {
      if (r.totalKg > 0 || (r.columns && r.columns.some((c) => c.some((v) => v > 0)))) {
        set.add(r.date);
      }
    }
    return Array.from(set).sort((a, b) => b.localeCompare(a));
  }, [pairRecords]);

  useEffect(() => {
    if (!genAllDates) {
      if (!genSelectedDate || !availableDates.includes(genSelectedDate)) {
        setGenSelectedDate(availableDates[0] ?? null);
      }
    }
  }, [genAllDates, genSelectedDate, availableDates]);

  const encodedSyncStr = useMemo(() => {
    if (!generatedPayload || generatedPayload.r.length === 0) return "";
    return encodeSyncPayload(generatedPayload);
  }, [generatedPayload]);

  const isHardTooLarge = encodedSyncStr.length > SYNC_QR_MAX_HARD_BYTES;
  const isSoftLarge = encodedSyncStr.length > SYNC_QR_MAX_RECOMMENDED_BYTES && !isHardTooLarge;

  useEffect(() => {
    let cancelled = false;
    if (!generatedPayload || !encodedSyncStr || isHardTooLarge) {
      setQrDataUrl("");
      return;
    }
    QRCode.toDataURL(encodedSyncStr, {
      errorCorrectionLevel: encodedSyncStr.length > 1000 ? "L" : "M",
      margin: 2,
      width: 640,
      color: { dark: "#15171C", light: "#FFFFFF" },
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
  }, [generatedPayload, encodedSyncStr, isHardTooLarge]);

  const handleGenerateQr = () => {
    const owner = gardenOwners.find((g) => g.id === genOwnerId);
    const worker = workers.find((w) => w.id === genWorkerId);
    if (!owner || !worker) {
      toast.error(t("sync_qr_pick_both_err"));
      return;
    }
    const payload = buildSyncQrPayload({
      records: allRecords,
      worker,
      owner,
      jobType: safeJobType,
      calcType,
      selectedDate: genAllDates ? null : genSelectedDate,
      allDates: genAllDates,
    });
    if (payload.r.length === 0) {
      toast.error(t("sync_qr_no_data_for_selection"));
      return;
    }
    setGeneratedPayload(payload);
  };

  const handleCopySyncCode = async () => {
    if (!encodedSyncStr) return;
    const ok = await copyTextNative(encodedSyncStr, "Mã đồng bộ PEPHAN");
    if (ok) {
      setCopied(true);
      toast.success(t("reconcile_qr_copied"));
      setTimeout(() => setCopied(false), 1800);
    } else {
      toast.error(t("reconcile_qr_copy_fail"));
    }
  };

  const handleSaveSyncQr = async () => {
    if (!qrDataUrl || !generatedPayload) return;
    const datePart = genAllDates ? "tat-ca-ngay" : genSelectedDate || "ngay";
    const fileName = `pephan-sync-${generatedPayload.n.replace(/\s+/g, "-")}-${datePart}.png`;
    const res = await saveImageNative(fileName, qrDataUrl);
    if (res.saved) {
      toast.success("Đã lưu ảnh QR vào thư viện");
    } else if (!res.canceled) {
      toast.error("Không lưu được ảnh QR");
    }
  };

  // ═══════════════════════════════════════════════════════════════════════════
  // TAB 3: DOCUMENT SCAN (CAMERA + OCR -> COLUMNS x 5 ROWS -> CONFIRM IMPORT)
  // ═══════════════════════════════════════════════════════════════════════════
  const docVideoRef = useRef<HTMLVideoElement | null>(null);
  const docStreamRef = useRef<MediaStream | null>(null);
  const docFileInputRef = useRef<HTMLInputElement | null>(null);

  const [docStage, setDocStage] = useState<"capture" | "processing" | "review">("capture");
  const [docCamState, setDocCamState] = useState<"idle" | "opening" | "active" | "denied" | "unavailable">("idle");
  const [docProgress, setDocProgress] = useState(0);
  const [docError, setDocError] = useState<string | null>(null);
  const [docPreviewUrl, setDocPreviewUrl] = useState<string | null>(null);
  const [docDate, setDocDate] = useState(() => format(new Date(), "yyyy-MM-dd"));
  const [showDocDatePicker, setShowDocDatePicker] = useState(false);
  const [docWorkerId, setDocWorkerId] = useState<number | null>(defaultWorkerId);
  const [docWorkerName, setDocWorkerName] = useState("");
  const [docOwnerId, setDocOwnerId] = useState<number | null>(defaultOwnerId);
  const [docColumns, setDocColumns] = useState<string[][]>([Array(DOC_ROWS_PER_COL).fill("")]);
  const [docRawText, setDocRawText] = useState("");

  const stopDocCamera = useCallback(() => {
    if (docStreamRef.current) {
      docStreamRef.current.getTracks().forEach((tr) => tr.stop());
      docStreamRef.current = null;
    }
    if (docVideoRef.current) {
      docVideoRef.current.srcObject = null;
    }
  }, []);

  useEffect(() => {
    const shouldRun = open && activeTab === "doc" && docStage === "capture";
    if (!shouldRun) {
      stopDocCamera();
      return;
    }
    let cancelled = false;
    const start = async () => {
      if (typeof navigator === "undefined" || !navigator.mediaDevices?.getUserMedia) {
        setDocCamState("unavailable");
        return;
      }
      setDocCamState("opening");
      try {
        const stream = await navigator.mediaDevices.getUserMedia({
          video: { facingMode: { ideal: "environment" }, width: { ideal: 1920 }, height: { ideal: 1080 } },
          audio: false,
        });
        if (cancelled) {
          stream.getTracks().forEach((tr) => tr.stop());
          return;
        }
        docStreamRef.current = stream;
        const v = docVideoRef.current;
        if (v) {
          v.srcObject = stream;
          await v.play().catch(() => {});
        }
        setDocCamState("active");
      } catch {
        if (!cancelled) setDocCamState("denied");
      }
    };
    start();
    return () => {
      cancelled = true;
      stopDocCamera();
    };
  }, [open, activeTab, docStage, stopDocCamera]);

  const processDocSource = useCallback(
    async (source: File | HTMLCanvasElement) => {
      stopDocCamera();
      setDocError(null);
      setDocProgress(5);
      setDocStage("processing");

      if (source instanceof File) {
        const url = URL.createObjectURL(source);
        setDocPreviewUrl((prev) => {
          if (prev) URL.revokeObjectURL(prev);
          return url;
        });
      } else {
        setDocPreviewUrl((prev) => {
          if (prev) URL.revokeObjectURL(prev);
          return source.toDataURL("image/jpeg", 0.8);
        });
      }

      try {
        const text = await runLocalDocumentOcr({
          source,
          onProgress: (pct) => setDocProgress(pct),
        });
        setDocRawText(text);

        const parsed = parseDocumentOcrText({
          text,
          workers,
          gardenOwners,
          fallbackWorkerId: defaultWorkerId,
          fallbackOwnerId: defaultOwnerId,
          fallbackDate: format(new Date(), "yyyy-MM-dd"),
        });

        setDocDate(parsed.date ?? format(new Date(), "yyyy-MM-dd"));
        setDocWorkerId(parsed.matchedWorkerId);
        setDocWorkerName(parsed.workerName);
        setDocOwnerId(parsed.matchedOwnerId ?? defaultOwnerId ?? gardenOwners[0]?.id ?? null);
        setDocColumns(parsed.columns);
        setDocStage("review");
      } catch {
        setDocError(t("sync_qr_doc_ocr_failed"));
        setDocStage("capture");
      }
    },
    [stopDocCamera, workers, gardenOwners, defaultWorkerId, defaultOwnerId, t]
  );

  const handleCaptureDocFrame = () => {
    const v = docVideoRef.current;
    if (!v || v.videoWidth <= 0) return;
    const canvas = document.createElement("canvas");
    canvas.width = v.videoWidth;
    canvas.height = v.videoHeight;
    const ctx = canvas.getContext("2d");
    if (!ctx) return;
    ctx.drawImage(v, 0, 0, canvas.width, canvas.height);
    processDocSource(canvas);
  };

  const handleDocFilePick = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    e.target.value = "";
    if (!file) return;
    processDocSource(file);
  };

  const handleDocCellChange = (colIdx: number, rowIdx: number, value: string) => {
    const sanitized = value.replace(/[^0-9.,]/g, "");
    setDocColumns((prev) =>
      prev.map((col, ci) =>
        ci === colIdx ? col.map((cell, ri) => (ri === rowIdx ? sanitized : cell)) : col
      )
    );
  };

  const handleDocAddColumn = () => {
    setDocColumns((prev) => [...prev, Array(DOC_ROWS_PER_COL).fill("")]);
  };

  const handleDocRemoveColumn = (colIdx: number) => {
    setDocColumns((prev) => (prev.length <= 1 ? prev : prev.filter((_, i) => i !== colIdx)));
  };

  const docColSums = useMemo(
    () =>
      docColumns.map((col) =>
        roundKg(
          col.reduce((sum, cell) => {
            const n = parseFloat(String(cell).replace(",", "."));
            return Number.isFinite(n) && n > 0 ? sum + n : sum;
          }, 0)
        )
      ),
    [docColumns]
  );

  const docGrandTotal = useMemo(
    () => roundKg(docColSums.reduce((a, b) => a + b, 0)),
    [docColSums]
  );

  const handleConfirmDocImport = () => {
    const numericCols = stringColumnsToNumeric(docColumns);
    if (numericCols.length === 0) {
      toast.error(t("sync_qr_doc_no_nums"));
      return;
    }

    let finalWorkerId = docWorkerId;
    const trimmedWorker = docWorkerName.trim();
    if (!finalWorkerId) {
      if (!trimmedWorker) {
        toast.error(t("sync_qr_doc_pick_worker"));
        return;
      }
      const existing = findBestLocalWorkerMatch(trimmedWorker, getWorkers());
      finalWorkerId = existing ? existing.id : createWorker(trimmedWorker).id;
    }

    let finalOwnerId = docOwnerId;
    if (!finalOwnerId) {
      const ownersNow = getGardenOwners();
      if (ownersNow.length > 0) {
        finalOwnerId = ownersNow[0].id;
      } else {
        const defaultOwner = findBestLocalOwnerMatch(t("garden_label"), ownersNow);
        finalOwnerId = defaultOwner ? defaultOwner.id : createGardenOwner(t("garden_label")).id;
      }
    }

    upsertRecord({
      workerId: finalWorkerId,
      gardenOwnerId: finalOwnerId,
      date: docDate || format(new Date(), "yyyy-MM-dd"),
      columns: numericCols,
      jobType: safeJobType,
      calcType: safeJobType === "hai_ca_phe" || safeJobType === "hai_tieu" ? null : calcType,
    });

    sound.success();
    syncAppData();
    toast.success(`${t("sync_qr_doc_saved")} · ${computeColumnsTotalKg(numericCols)} kg`);
    onClose();
  };

  // Stop all cameras whenever closing
  useEffect(() => {
    if (!open) {
      stopScanCamera();
      stopDocCamera();
    }
  }, [open, stopScanCamera, stopDocCamera]);

  useEffect(() => {
    return () => {
      stopScanCamera();
      stopDocCamera();
    };
  }, [stopScanCamera, stopDocCamera]);

  const generatedTotalKg = useMemo(
    () => (generatedPayload ? roundKg(generatedPayload.r.reduce((s, d) => s + d.t, 0)) : 0),
    [generatedPayload]
  );

  const selectedOwnerName =
    gardenOwners.find((g) => g.id === docOwnerId)?.name || t("reconcile_pick_owner");

  return (
    <AnimatePresence>
      {open && (
        <>
          <motion.div
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            onClick={() => {
              stopScanCamera();
              stopDocCamera();
              onClose();
            }}
            className="fixed inset-0 z-[105]"
            style={{ backgroundColor: "rgba(21,23,28,0.44)", backdropFilter: "blur(4px)" }}
          />
          <motion.div
            initial={{ y: "100%" }}
            animate={{ y: 0 }}
            exit={{ y: "100%" }}
            transition={{ type: "spring", damping: 28, stiffness: 320 }}
            className="fixed bottom-0 inset-x-0 mx-auto w-full max-w-md rounded-t-[30px] z-[110] px-5 pt-3 flex flex-col max-h-[92dvh]"
            style={{
              backgroundColor: CN.surface,
              fontFamily: CN.fontBody,
              paddingBottom: "calc(1.25rem + var(--safe-bottom, 0px))",
            }}
          >
            {/* Drag handle */}
            <div className="flex justify-center pb-2.5 shrink-0">
              <div className="w-10 h-1.5 rounded-full" style={{ backgroundColor: CN.well }} />
            </div>

            {/* Header */}
            <div className="flex items-center justify-between gap-2 mb-3 shrink-0">
              <div className="flex items-center gap-2.5 min-w-0">
                <div
                  className="w-9 h-9 rounded-full flex items-center justify-center shrink-0"
                  style={{ backgroundColor: CN.accentSoft, color: CN.accent }}
                >
                  {activeTab === "generate" ? (
                    <IcoQrGenerate className="w-5 h-5" />
                  ) : activeTab === "doc" ? (
                    <IcoDocScan className="w-5 h-5" />
                  ) : (
                    <IcoQrScan className="w-5 h-5" />
                  )}
                </div>
                <div className="min-w-0">
                  <h3
                    className="font-extrabold text-[18px] leading-tight truncate tracking-[-0.015em]"
                    style={{ color: CN.ink, fontFamily: CN.fontRounded }}
                  >
                    {t("sync_qr_title")}
                  </h3>
                  <p className="text-[11px] font-semibold truncate" style={{ color: CN.secondary }}>
                    {t("sync_qr_khoan_only_hint")}
                  </p>
                </div>
              </div>
              <button
                type="button"
                onClick={() => {
                  stopScanCamera();
                  stopDocCamera();
                  onClose();
                }}
                aria-label="Đóng"
                className="w-9 h-9 rounded-full flex items-center justify-center shrink-0 active:scale-95 transition-transform cursor-pointer"
                style={{ backgroundColor: CN.well, color: CN.ink }}
              >
                <X className="w-4 h-4" strokeWidth={2.4} />
              </button>
            </div>

            {/* 3-Tab Segmented Capsule */}
            <div
              className="grid grid-cols-3 gap-1 rounded-full p-1 mb-3.5 shrink-0"
              style={{ backgroundColor: CN.canvas }}
            >
              {(
                [
                  { id: "scan" as const, label: t("sync_qr_tab_scan"), Icon: IcoQrScan },
                  { id: "generate" as const, label: t("sync_qr_tab_generate"), Icon: IcoQrGenerate },
                  { id: "doc" as const, label: t("sync_qr_tab_doc"), Icon: IcoDocScan },
                ] as const
              ).map(({ id, label, Icon }) => {
                const active = activeTab === id;
                return (
                  <button
                    key={id}
                    type="button"
                    onClick={() => {
                      setActiveTab(id);
                      setScanError(null);
                      setDocError(null);
                    }}
                    className="h-9 rounded-full flex items-center justify-center gap-1.5 text-[11.5px] font-extrabold whitespace-nowrap px-1.5 transition-all active:scale-95 cursor-pointer"
                    style={{
                      backgroundColor: active ? CN.ink : "transparent",
                      color: active ? CN.inkInverse : CN.secondary,
                      fontFamily: CN.fontRounded,
                    }}
                  >
                    <Icon className="w-3.5 h-3.5 shrink-0" />
                    <span className="truncate">{label}</span>
                  </button>
                );
              })}
            </div>

            {/* Body */}
            <div className="flex-1 min-h-0 overflow-y-auto hide-scrollbar space-y-3 pb-1">
              {/* ── TAB 1: SCAN QR ─────────────────────────────────────── */}
              {activeTab === "scan" && (
                <div className="space-y-3">
                  <input
                    ref={qrImageInputRef}
                    type="file"
                    accept="image/*"
                    className="hidden"
                    onChange={handleQrImagePick}
                  />

                  {importSummary ? (
                    <div className="rounded-[26px] p-4 space-y-3.5" style={{ backgroundColor: CN.canvas }}>
                      <div className="flex items-start gap-3">
                        <div
                          className="w-11 h-11 rounded-full flex items-center justify-center shrink-0"
                          style={{
                            backgroundColor:
                              importSummary.addedDays > 0 || importSummary.updatedDays > 0
                                ? statusColors.okBg
                                : CN.well,
                            color:
                              importSummary.addedDays > 0 || importSummary.updatedDays > 0
                                ? statusColors.okFg
                                : CN.ink,
                          }}
                        >
                          <CheckCircle2 className="w-5 h-5" strokeWidth={2.4} />
                        </div>
                        <div className="min-w-0 flex-1">
                          <p
                            className="font-extrabold text-[15.5px] leading-tight"
                            style={{ color: CN.ink, fontFamily: CN.fontRounded }}
                          >
                            {importSummary.addedDays > 0
                              ? `${t("sync_qr_imported_toast")} ${importSummary.addedDays} ${t("reconcile_qr_days_unit")}`
                              : importSummary.updatedDays > 0
                                ? `${t("sync_qr_updated_toast")} ${importSummary.updatedDays} ${t("reconcile_qr_days_unit")}`
                                : importSummary.conflictDays.length > 0
                                  ? t("sync_qr_has_conflicts")
                                  : t("sync_qr_already_up_to_date")}
                          </p>
                          <p className="text-[12.5px] font-semibold mt-1" style={{ color: CN.secondary }}>
                            {importSummary.workerName} · {importSummary.ownerName}
                          </p>
                        </div>
                      </div>

                      <div className="grid grid-cols-3 gap-2">
                        <div className="rounded-[18px] px-3 py-2.5 text-center" style={{ backgroundColor: CN.surface }}>
                          <p className="text-[18px] font-black tabular-nums leading-none" style={{ color: statusColors.okFg, fontFamily: CN.fontRounded }}>
                            {importSummary.addedDays}
                          </p>
                          <p className="text-[10.5px] font-bold mt-1" style={{ color: CN.secondary }}>
                            {t("sync_qr_stat_added")}
                          </p>
                        </div>
                        <div className="rounded-[18px] px-3 py-2.5 text-center" style={{ backgroundColor: CN.surface }}>
                          <p className="text-[18px] font-black tabular-nums leading-none" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                            {importSummary.unchangedDays + importSummary.updatedDays}
                          </p>
                          <p className="text-[10.5px] font-bold mt-1" style={{ color: CN.secondary }}>
                            {t("sync_qr_stat_synced")}
                          </p>
                        </div>
                        <div className="rounded-[18px] px-3 py-2.5 text-center" style={{ backgroundColor: CN.surface }}>
                          <p className="text-[18px] font-black tabular-nums leading-none" style={{ color: importSummary.conflictDays.length > 0 ? CN.accent : CN.secondary, fontFamily: CN.fontRounded }}>
                            {importSummary.conflictDays.length}
                          </p>
                          <p className="text-[10.5px] font-bold mt-1" style={{ color: CN.secondary }}>
                            {t("sync_qr_stat_diff")}
                          </p>
                        </div>
                      </div>

                      {importSummary.conflictDays.length > 0 && (
                        <div className="space-y-2">
                          <div
                            className="rounded-[18px] px-3.5 py-2.5 text-[12px] font-semibold"
                            style={{ backgroundColor: statusColors.warnBg, color: statusColors.warnFg }}
                          >
                            {t("sync_qr_conflict_note")}:{" "}
                            {importSummary.conflictDays.map((d) => formatDateVi(d.d)).join(", ")}
                          </div>
                          <button
                            type="button"
                            onClick={handleOverwriteConflicts}
                            className="w-full h-11 rounded-full font-extrabold text-[13.5px] text-white active:scale-[0.98] transition-transform cursor-pointer"
                            style={{ backgroundColor: CN.accent, fontFamily: CN.fontRounded }}
                          >
                            {t("sync_qr_overwrite_btn")} ({importSummary.conflictDays.length})
                          </button>
                        </div>
                      )}

                      <div className="flex gap-2">
                        <button
                          type="button"
                          onClick={() => {
                            setImportSummary(null);
                            setLastScannedPayload(null);
                            setScanError(null);
                          }}
                          className="flex-1 h-11 rounded-full font-extrabold text-[13px] active:scale-[0.98] transition-transform cursor-pointer"
                          style={{ backgroundColor: CN.well, color: CN.ink, fontFamily: CN.fontRounded }}
                        >
                          {t("sync_qr_scan_another")}
                        </button>
                        <button
                          type="button"
                          onClick={onClose}
                          className="flex-1 h-11 rounded-full font-extrabold text-[13px] active:scale-[0.98] transition-transform cursor-pointer"
                          style={{ backgroundColor: CN.ink, color: CN.inkInverse, fontFamily: CN.fontRounded }}
                        >
                          {t("sync_qr_done_btn")}
                        </button>
                      </div>
                    </div>
                  ) : pasteMode ? (
                    <div className="rounded-[26px] p-4 space-y-3" style={{ backgroundColor: CN.canvas }}>
                      <textarea
                        value={pasteText}
                        onChange={(e) => setPasteText(e.target.value)}
                        placeholder="PEPHAN-SYNC1:..."
                        rows={4}
                        className="w-full rounded-[18px] p-3 text-[13px] font-medium resize-none"
                        style={{ backgroundColor: CN.surface, color: CN.ink }}
                      />
                      {scanError && (
                        <p className="text-[12px] font-bold flex items-center gap-1.5" style={{ color: CN.accent }}>
                          <AlertCircle className="w-4 h-4 shrink-0" />
                          {scanError}
                        </p>
                      )}
                      <div className="flex gap-2">
                        <button
                          type="button"
                          onClick={() => {
                            setPasteMode(false);
                            setScanError(null);
                          }}
                          className="h-11 px-4 rounded-full font-extrabold text-[13px] active:scale-95 cursor-pointer"
                          style={{ backgroundColor: CN.well, color: CN.ink, fontFamily: CN.fontRounded }}
                        >
                          <ChevronLeft className="w-4 h-4" />
                        </button>
                        <button
                          type="button"
                          onClick={() => handleDecodedQrString(pasteText)}
                          className="flex-1 h-11 rounded-full font-extrabold text-[13.5px] text-white active:scale-[0.98] cursor-pointer"
                          style={{ backgroundColor: CN.accent, fontFamily: CN.fontRounded }}
                        >
                          {t("sync_qr_import_now_btn")}
                        </button>
                      </div>
                    </div>
                  ) : (
                    <>
                      <div
                        className="relative w-full aspect-square max-h-[300px] mx-auto rounded-[26px] overflow-hidden flex items-center justify-center"
                        style={{ backgroundColor: "#15171C" }}
                      >
                        <video
                          ref={scanVideoRef}
                          playsInline
                          muted
                          className="w-full h-full object-cover"
                        />
                        <canvas ref={scanCanvasRef} className="hidden" />
                        {scanCamState === "active" && (
                          <div className="pointer-events-none absolute inset-0 flex items-center justify-center">
                            <div
                              className="w-[64%] aspect-square rounded-[24px]"
                              style={{
                                border: "3px solid rgba(255,255,255,0.85)",
                                boxShadow: "0 0 0 999px rgba(21,23,28,0.38)",
                              }}
                            />
                          </div>
                        )}
                        {(scanCamState === "denied" || scanCamState === "unavailable") && (
                          <div className="absolute inset-0 flex flex-col items-center justify-center gap-2 px-6 text-center text-white">
                            <CameraOff className="w-8 h-8 opacity-80" />
                            <p className="font-extrabold text-[14px]" style={{ fontFamily: CN.fontRounded }}>
                              {scanCamState === "denied"
                                ? t("reconcile_qr_camera_denied")
                                : t("reconcile_qr_camera_unavailable")}
                            </p>
                            <p className="text-[12px] opacity-75">{t("sync_qr_cam_fallback_hint")}</p>
                          </div>
                        )}
                        {scanCamState === "opening" && (
                          <div className="absolute inset-0 flex flex-col items-center justify-center gap-2 text-white">
                            <Loader2 className="w-6 h-6 animate-spin opacity-80" />
                            <p className="text-[12.5px] font-bold opacity-85">{t("reconcile_qr_opening_cam")}</p>
                          </div>
                        )}
                      </div>

                      <p
                        className="text-[12.5px] font-bold text-center px-2"
                        style={{ color: CN.secondary, fontFamily: CN.fontRounded }}
                      >
                        {t("sync_qr_scan_desc")}
                      </p>

                      {scanError && (
                        <div
                          className="rounded-[18px] px-3.5 py-2.5 text-[12.5px] font-bold flex items-center gap-2"
                          style={{ backgroundColor: statusColors.warnBg, color: statusColors.warnFg }}
                        >
                          <AlertCircle className="w-4 h-4 shrink-0" />
                          <span>{scanError}</span>
                        </div>
                      )}

                      <div className="grid grid-cols-2 gap-2">
                        <button
                          type="button"
                          onClick={() => qrImageInputRef.current?.click()}
                          className="h-11 rounded-full inline-flex items-center justify-center gap-1.5 text-[12.5px] font-extrabold active:scale-95 transition-transform cursor-pointer"
                          style={{ backgroundColor: CN.well, color: CN.ink, fontFamily: CN.fontRounded }}
                        >
                          <ImageUp className="w-4 h-4" />
                          {t("reconcile_qr_pick_image")}
                        </button>
                        <button
                          type="button"
                          onClick={() => {
                            setPasteMode(true);
                            setScanError(null);
                          }}
                          className="h-11 rounded-full inline-flex items-center justify-center gap-1.5 text-[12.5px] font-extrabold active:scale-95 transition-transform cursor-pointer"
                          style={{ backgroundColor: CN.well, color: CN.ink, fontFamily: CN.fontRounded }}
                        >
                          <ClipboardPaste className="w-4 h-4" />
                          {t("reconcile_qr_paste_btn")}
                        </button>
                      </div>
                    </>
                  )}
                </div>
              )}

              {/* ── TAB 2: GENERATE QR ─────────────────────────────────── */}
              {activeTab === "generate" && (
                <div className="space-y-3">
                  {generatedPayload ? (
                    <div className="rounded-[26px] p-4 flex flex-col items-center space-y-3" style={{ backgroundColor: CN.canvas }}>
                      <div className="w-full flex items-center justify-between">
                        <button
                          type="button"
                          onClick={() => {
                            setGeneratedPayload(null);
                            setQrDataUrl("");
                          }}
                          className="h-8 px-3 rounded-full inline-flex items-center gap-1 text-[12px] font-extrabold active:scale-95 cursor-pointer"
                          style={{ backgroundColor: CN.surface, color: CN.ink, fontFamily: CN.fontRounded }}
                        >
                          <ChevronLeft className="w-3.5 h-3.5" />
                          {t("reconcile_qr_back")}
                        </button>
                        <span
                          className="text-[11.5px] font-extrabold tabular-nums px-2.5 py-1 rounded-full"
                          style={{ backgroundColor: CN.accentSoft, color: CN.accent, fontFamily: CN.fontRounded }}
                        >
                          {generatedTotalKg} kg · {generatedPayload.r.length} {t("reconcile_qr_days_unit")}
                        </span>
                      </div>

                      <div className="text-center">
                        <p className="font-extrabold text-[15px]" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                          {generatedPayload.n}
                        </p>
                        <p className="text-[12px] font-semibold" style={{ color: CN.secondary }}>
                          {generatedPayload.g} ·{" "}
                          {genAllDates
                            ? t("sync_qr_all_dates")
                            : generatedPayload.r[0]
                              ? formatDateVi(generatedPayload.r[0].d)
                              : ""}
                        </p>
                      </div>

                      {isHardTooLarge ? (
                        <div className="w-full rounded-[20px] p-4 text-center space-y-2" style={{ backgroundColor: statusColors.warnBg }}>
                          <AlertCircle className="w-6 h-6 mx-auto" style={{ color: statusColors.warnFg }} />
                          <p className="font-extrabold text-[13.5px]" style={{ color: statusColors.warnFg, fontFamily: CN.fontRounded }}>
                            {t("reconcile_qr_too_large_title")}
                          </p>
                          <p className="text-[12px]" style={{ color: statusColors.warnFg }}>
                            {t("sync_qr_pick_fewer_dates")}
                          </p>
                        </div>
                      ) : (
                        <div className="w-full max-w-[260px] aspect-square rounded-[22px] p-3 flex items-center justify-center bg-white">
                          {qrDataUrl ? (
                            <img
                              src={qrDataUrl}
                              alt={t("sync_qr_tab_generate")}
                              className="w-full h-full object-contain pointer-events-none select-none"
                              draggable={false}
                            />
                          ) : (
                            <div className="w-full h-full rounded-[16px] animate-pulse" style={{ backgroundColor: "#ECEEF2" }} />
                          )}
                        </div>
                      )}

                      {isSoftLarge && (
                        <p className="text-[11.5px] font-semibold text-center px-2" style={{ color: CN.accent }}>
                          {t("sync_qr_dense_hint")}
                        </p>
                      )}

                      <p className="text-[12px] font-semibold text-center" style={{ color: CN.secondary }}>
                        {t("sync_qr_show_hint")}
                      </p>

                      <div className="w-full flex gap-2">
                        <button
                          type="button"
                          onClick={handleCopySyncCode}
                          className="flex-1 h-10 rounded-full inline-flex items-center justify-center gap-1.5 text-[12.5px] font-extrabold active:scale-95 cursor-pointer"
                          style={{
                            backgroundColor: copied ? statusColors.okBg : CN.surface,
                            color: copied ? statusColors.okFg : CN.ink,
                            fontFamily: CN.fontRounded,
                          }}
                        >
                          {copied ? <Check className="w-4 h-4" strokeWidth={2.5} /> : <Copy className="w-4 h-4" />}
                          {copied ? t("reconcile_qr_copied") : t("reconcile_qr_copy_btn")}
                        </button>
                        <button
                          type="button"
                          onClick={handleSaveSyncQr}
                          disabled={!qrDataUrl}
                          className="flex-1 h-10 rounded-full inline-flex items-center justify-center gap-1.5 text-[12.5px] font-extrabold active:scale-95 disabled:opacity-40 cursor-pointer"
                          style={{ backgroundColor: CN.ink, color: CN.inkInverse, fontFamily: CN.fontRounded }}
                        >
                          <Download className="w-4 h-4" />
                          {t("reconcile_qr_save_btn")}
                        </button>
                      </div>
                    </div>
                  ) : (
                    <>
                      {/* Garden owners list */}
                      <div className="rounded-[22px] p-3.5 space-y-2" style={{ backgroundColor: CN.canvas }}>
                        <p className="text-[12px] font-extrabold px-1" style={{ color: CN.secondary, fontFamily: CN.fontRounded }}>
                          {t("garden_label")}
                        </p>
                        {gardenOwners.length === 0 ? (
                          <p className="text-[12.5px] px-1" style={{ color: CN.tertiary }}>{t("add_in_settings")}</p>
                        ) : (
                          <div className="flex flex-wrap gap-1.5 max-h-[112px] overflow-y-auto hide-scrollbar">
                            {gardenOwners.map((g) => {
                              const active = genOwnerId === g.id;
                              return (
                                <button
                                  key={g.id}
                                  type="button"
                                  onClick={() => {
                                    setGenOwnerId(g.id);
                                  }}
                                  className="h-9 pl-1.5 pr-3 rounded-full inline-flex items-center gap-2 text-[12.5px] font-extrabold active:scale-95 transition-all cursor-pointer"
                                  style={{
                                    backgroundColor: active ? CN.ink : CN.surface,
                                    color: active ? CN.inkInverse : CN.ink,
                                    fontFamily: CN.fontRounded,
                                  }}
                                >
                                  <OwnerAvatarIcon size={24} onWell={!active} ownerId={g.id} />
                                  <span className="truncate max-w-[140px]">{g.name}</span>
                                </button>
                              );
                            })}
                          </div>
                        )}
                      </div>

                      {/* Workers list */}
                      <div className="rounded-[22px] p-3.5 space-y-2" style={{ backgroundColor: CN.canvas }}>
                        <p className="text-[12px] font-extrabold px-1" style={{ color: CN.secondary, fontFamily: CN.fontRounded }}>
                          {t("worker_label")}
                        </p>
                        {workers.length === 0 ? (
                          <p className="text-[12.5px] px-1" style={{ color: CN.tertiary }}>{t("add_in_settings")}</p>
                        ) : (
                          <div className="flex flex-wrap gap-1.5 max-h-[124px] overflow-y-auto hide-scrollbar">
                            {workers.map((w) => {
                              const active = genWorkerId === w.id;
                              return (
                                <button
                                  key={w.id}
                                  type="button"
                                  onClick={() => {
                                    setGenWorkerId(w.id);
                                  }}
                                  className="h-9 pl-1.5 pr-3 rounded-full inline-flex items-center gap-2 text-[12.5px] font-extrabold active:scale-95 transition-all cursor-pointer"
                                  style={{
                                    backgroundColor: active ? CN.ink : CN.surface,
                                    color: active ? CN.inkInverse : CN.ink,
                                    fontFamily: CN.fontRounded,
                                  }}
                                >
                                  <WorkerAvatarIcon size={24} inverted={active} workerId={w.id} />
                                  <span className="truncate max-w-[140px]">{w.name}</span>
                                </button>
                              );
                            })}
                          </div>
                        )}
                      </div>

                      {/* Date picker: specific date OR all dates */}
                      <div className="rounded-[22px] p-3.5 space-y-2.5" style={{ backgroundColor: CN.canvas }}>
                        <div className="flex items-center justify-between gap-2 px-1">
                          <span className="text-[12px] font-extrabold inline-flex items-center gap-1.5" style={{ color: CN.secondary, fontFamily: CN.fontRounded }}>
                            <Calendar className="w-3.5 h-3.5" />
                            {t("sync_qr_date_section")}
                          </span>
                          <span className="text-[11px] font-bold tabular-nums" style={{ color: CN.secondary }}>
                            {availableDates.length} {t("reconcile_qr_days_unit")}
                          </span>
                        </div>

                        <div className="flex flex-wrap gap-1.5 max-h-[112px] overflow-y-auto hide-scrollbar">
                          <button
                            type="button"
                            onClick={() => {
                              setGenAllDates(true);
                            }}
                            className="h-8 px-3 rounded-full text-[12px] font-extrabold active:scale-95 transition-all cursor-pointer"
                            style={{
                              backgroundColor: genAllDates ? CN.accent : CN.surface,
                              color: genAllDates ? "#FFFFFF" : CN.ink,
                              fontFamily: CN.fontRounded,
                            }}
                          >
                            {t("sync_qr_all_dates")}
                          </button>

                          {availableDates.map((d) => {
                            const active = !genAllDates && genSelectedDate === d;
                            return (
                              <button
                                key={d}
                                type="button"
                                onClick={() => {
                                  setGenAllDates(false);
                                  setGenSelectedDate(d);
                                }}
                                className="h-8 px-3 rounded-full text-[12px] font-extrabold tabular-nums active:scale-95 transition-all cursor-pointer"
                                style={{
                                  backgroundColor: active ? CN.ink : CN.surface,
                                  color: active ? CN.inkInverse : CN.ink,
                                  fontFamily: CN.fontRounded,
                                }}
                              >
                                {formatDateVi(d)}
                              </button>
                            );
                          })}
                        </div>
                        {availableDates.length === 0 && (
                          <p className="text-[11.5px] font-medium px-1" style={{ color: CN.tertiary }}>
                            {t("sync_qr_no_data_for_selection")}
                          </p>
                        )}
                      </div>

                      <button
                        type="button"
                        onClick={handleGenerateQr}
                        disabled={!genOwnerId || !genWorkerId || availableDates.length === 0}
                        className="w-full h-12 rounded-full inline-flex items-center justify-center gap-2 font-extrabold text-[14.5px] active:scale-[0.98] transition-transform disabled:opacity-40 cursor-pointer"
                        style={{ backgroundColor: CN.ink, color: CN.inkInverse, fontFamily: CN.fontRounded }}
                      >
                        <IcoQrGenerate className="w-4.5 h-4.5" />
                        {t("sync_qr_generate_btn")}
                      </button>
                    </>
                  )}
                </div>
              )}

              {/* ── TAB 3: DOCUMENT SCAN (CAMERA -> 5-ROW COLUMNS) ─────── */}
              {activeTab === "doc" && (
                <div className="space-y-3">
                  <input
                    ref={docFileInputRef}
                    type="file"
                    accept="image/*"
                    className="hidden"
                    onChange={handleDocFilePick}
                  />

                  {docStage === "capture" && (
                    <>
                      <div
                        className="relative w-full aspect-[4/3] rounded-[26px] overflow-hidden flex items-center justify-center"
                        style={{ backgroundColor: "#15171C" }}
                      >
                        <video
                          ref={docVideoRef}
                          playsInline
                          muted
                          className="w-full h-full object-cover"
                        />
                        {docCamState === "active" && (
                          <div className="pointer-events-none absolute inset-4 rounded-[20px]" style={{ border: "2px dashed rgba(255,255,255,0.65)" }} />
                        )}
                        {(docCamState === "denied" || docCamState === "unavailable") && (
                          <div className="absolute inset-0 flex flex-col items-center justify-center gap-2 px-6 text-center text-white">
                            <CameraOff className="w-8 h-8 opacity-80" />
                            <p className="font-extrabold text-[14px]" style={{ fontFamily: CN.fontRounded }}>
                              {docCamState === "denied"
                                ? t("reconcile_qr_camera_denied")
                                : t("reconcile_qr_camera_unavailable")}
                            </p>
                            <p className="text-[12px] opacity-75">{t("sync_qr_doc_upload_hint")}</p>
                          </div>
                        )}
                        {docCamState === "opening" && (
                          <div className="absolute inset-0 flex flex-col items-center justify-center gap-2 text-white">
                            <Loader2 className="w-6 h-6 animate-spin opacity-80" />
                            <p className="text-[12.5px] font-bold opacity-85">{t("reconcile_qr_opening_cam")}</p>
                          </div>
                        )}
                      </div>

                      <p className="text-[12px] font-semibold text-center px-2" style={{ color: CN.secondary }}>
                        {t("sync_qr_doc_desc")}
                      </p>

                      {docError && (
                        <div
                          className="rounded-[18px] px-3.5 py-2.5 text-[12.5px] font-bold flex items-center gap-2"
                          style={{ backgroundColor: statusColors.warnBg, color: statusColors.warnFg }}
                        >
                          <AlertCircle className="w-4 h-4 shrink-0" />
                          <span>{docError}</span>
                        </div>
                      )}

                      <div className="flex gap-2">
                        {docCamState === "active" && (
                          <button
                            type="button"
                            onClick={handleCaptureDocFrame}
                            className="flex-1 h-12 rounded-full inline-flex items-center justify-center gap-2 text-[14px] font-extrabold text-white active:scale-[0.98] transition-transform cursor-pointer"
                            style={{ backgroundColor: CN.accent, fontFamily: CN.fontRounded }}
                          >
                            <Camera className="w-4.5 h-4.5" />
                            {t("sync_qr_doc_capture_btn")}
                          </button>
                        )}
                        <button
                          type="button"
                          onClick={() => docFileInputRef.current?.click()}
                          className={`${docCamState === "active" ? "px-4" : "flex-1"} h-12 rounded-full inline-flex items-center justify-center gap-1.5 text-[13px] font-extrabold active:scale-[0.98] transition-transform cursor-pointer`}
                          style={{ backgroundColor: CN.well, color: CN.ink, fontFamily: CN.fontRounded }}
                        >
                          <ImageUp className="w-4 h-4" />
                          {t("sync_qr_doc_pick_photo")}
                        </button>
                      </div>
                    </>
                  )}

                  {docStage === "processing" && (
                    <div className="rounded-[26px] p-6 flex flex-col items-center gap-3.5 text-center" style={{ backgroundColor: CN.canvas }}>
                      {docPreviewUrl && (
                        <img
                          src={docPreviewUrl}
                          alt=""
                          className="w-32 h-24 rounded-[16px] object-cover opacity-85 pointer-events-none select-none"
                          draggable={false}
                        />
                      )}
                      <Loader2 className="w-7 h-7 animate-spin" style={{ color: CN.accent }} />
                      <div className="w-full space-y-1.5">
                        <p className="font-extrabold text-[14.5px]" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                          {t("sync_qr_doc_scanning")} {docProgress}%
                        </p>
                        <div className="w-full h-2 rounded-full overflow-hidden" style={{ backgroundColor: CN.well }}>
                          <div
                            className="h-full rounded-full transition-all duration-200"
                            style={{ width: `${docProgress}%`, backgroundColor: CN.accent }}
                          />
                        </div>
                      </div>
                    </div>
                  )}

                  {docStage === "review" && (
                    <div className="space-y-3">
                      <div className="flex items-center justify-between gap-2">
                        <button
                          type="button"
                          onClick={() => setDocStage("capture")}
                          className="h-8 px-3 rounded-full inline-flex items-center gap-1 text-[12px] font-extrabold active:scale-95 cursor-pointer"
                          style={{ backgroundColor: CN.well, color: CN.ink, fontFamily: CN.fontRounded }}
                        >
                          <RefreshCw className="w-3.5 h-3.5" />
                          {t("sync_qr_doc_rescan")}
                        </button>
                        <span
                          className="px-3 py-1 rounded-full text-[12px] font-extrabold tabular-nums"
                          style={{ backgroundColor: CN.accentSoft, color: CN.accent, fontFamily: CN.fontRounded }}
                        >
                          {t("totals_title")}: {docGrandTotal} kg
                        </span>
                      </div>

                      {/* Detected Worker + Date + Owner */}
                      <div className="rounded-[22px] p-3.5 space-y-2.5" style={{ backgroundColor: CN.canvas }}>
                        <div className="space-y-1">
                          <label className="text-[11.5px] font-extrabold px-1" style={{ color: CN.secondary, fontFamily: CN.fontRounded }}>
                            {t("worker_label")}
                          </label>
                          <input
                            type="text"
                            value={docWorkerName}
                            onChange={(e) => {
                              const v = e.target.value;
                              setDocWorkerName(v);
                              const m = findBestLocalWorkerMatch(v, workers);
                              setDocWorkerId(m?.id ?? null);
                            }}
                            placeholder={t("sync_qr_doc_worker_ph")}
                            className="w-full h-10 rounded-full px-3.5 text-[15px] font-bold"
                            style={{ backgroundColor: CN.surface, color: CN.ink, fontFamily: CN.fontRounded }}
                          />
                          {workers.length > 0 && (
                            <div className="flex flex-wrap gap-1 pt-0.5">
                              {workers.slice(0, 8).map((w) => {
                                const active = docWorkerId === w.id;
                                return (
                                  <button
                                    key={w.id}
                                    type="button"
                                    onClick={() => {
                                      setDocWorkerId(w.id);
                                      setDocWorkerName(w.name);
                                    }}
                                    className="h-7 px-2.5 rounded-full text-[11px] font-extrabold active:scale-95 cursor-pointer"
                                    style={{
                                      backgroundColor: active ? CN.ink : CN.surface,
                                      color: active ? CN.inkInverse : CN.secondary,
                                      fontFamily: CN.fontRounded,
                                    }}
                                  >
                                    {w.name}
                                  </button>
                                );
                              })}
                            </div>
                          )}
                        </div>

                        <div className="grid grid-cols-2 gap-2">
                          <div className="space-y-1">
                            <span className="text-[11.5px] font-extrabold px-1 block" style={{ color: CN.secondary, fontFamily: CN.fontRounded }}>
                              {t("sync_qr_doc_date_label")}
                            </span>
                            <button
                              type="button"
                              onClick={() => setShowDocDatePicker(true)}
                              className="w-full h-10 rounded-full px-3 inline-flex items-center gap-1.5 text-[13px] font-extrabold tabular-nums cursor-pointer"
                              style={{ backgroundColor: CN.surface, color: CN.ink, fontFamily: CN.fontRounded }}
                            >
                              <Calendar className="w-3.5 h-3.5 shrink-0" style={{ color: CN.accent }} />
                              <span className="truncate">{formatDateVi(docDate)}</span>
                            </button>
                          </div>

                          <div className="space-y-1">
                            <span className="text-[11.5px] font-extrabold px-1 block" style={{ color: CN.secondary, fontFamily: CN.fontRounded }}>
                              {t("garden_label")}
                            </span>
                            <select
                              value={docOwnerId ?? ""}
                              onChange={(e) => setDocOwnerId(e.target.value ? Number(e.target.value) : null)}
                              aria-label={selectedOwnerName}
                              className="w-full h-10 rounded-full px-3 text-[13px] font-extrabold truncate"
                              style={{ backgroundColor: CN.surface, color: CN.ink, fontFamily: CN.fontRounded }}
                            >
                              {gardenOwners.map((g) => (
                                <option key={g.id} value={g.id}>
                                  {g.name}
                                </option>
                              ))}
                            </select>
                          </div>
                        </div>
                      </div>

                      {/* Scanned grid — 5 rows per column */}
                      <div className="rounded-[22px] p-3.5 space-y-2.5" style={{ backgroundColor: CN.canvas }}>
                        <div className="flex items-center justify-between px-1">
                          <span className="text-[12px] font-extrabold" style={{ color: CN.secondary, fontFamily: CN.fontRounded }}>
                            {t("sync_qr_doc_grid_title")}
                          </span>
                          <button
                            type="button"
                            onClick={handleDocAddColumn}
                            className="h-7 px-2.5 rounded-full inline-flex items-center gap-1 text-[11px] font-extrabold active:scale-95 cursor-pointer"
                            style={{ backgroundColor: CN.surface, color: CN.ink, fontFamily: CN.fontRounded }}
                          >
                            <Plus className="w-3 h-3" />
                            {t("sync_qr_doc_add_col")}
                          </button>
                        </div>

                        <div className="flex gap-2 overflow-x-auto pb-1 hide-scrollbar">
                          {docColumns.map((col, ci) => (
                            <div
                              key={ci}
                              className="shrink-0 w-[86px] rounded-[20px] p-2 space-y-1.5 flex flex-col"
                              style={{ backgroundColor: CN.well }}
                            >
                              <div className="flex items-center justify-between px-1">
                                <span className="text-[10.5px] font-extrabold" style={{ color: CN.secondary, fontFamily: CN.fontRounded }}>
                                  C{ci + 1}
                                </span>
                                {docColumns.length > 1 && (
                                  <button
                                    type="button"
                                    onClick={() => handleDocRemoveColumn(ci)}
                                    className="w-4.5 h-4.5 rounded-full flex items-center justify-center opacity-70 active:opacity-100 cursor-pointer"
                                    style={{ color: CN.secondary }}
                                  >
                                    <Trash2 className="w-3 h-3" />
                                  </button>
                                )}
                              </div>
                              {Array.from({ length: DOC_ROWS_PER_COL }, (_, ri) => (
                                <input
                                  key={ri}
                                  type="text"
                                  inputMode="decimal"
                                  value={col[ri] ?? ""}
                                  onChange={(e) => handleDocCellChange(ci, ri, e.target.value)}
                                  placeholder="—"
                                  className="w-full h-9 rounded-[12px] text-center text-[15px] font-extrabold tabular-nums"
                                  style={{
                                    backgroundColor: CN.surface,
                                    color: CN.ink,
                                    fontFamily: CN.fontRounded,
                                  }}
                                />
                              ))}
                              <div className="text-center text-[11.5px] font-black tabular-nums pt-0.5" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                                {docColSums[ci]} <span className="font-semibold text-[10px]" style={{ color: CN.secondary }}>kg</span>
                              </div>
                            </div>
                          ))}
                        </div>

                        {docRawText.trim().length > 0 && (
                          <details className="px-1">
                            <summary className="text-[11px] font-bold cursor-pointer" style={{ color: CN.secondary }}>
                              {t("sync_qr_doc_raw_text")}
                            </summary>
                            <pre
                              className="mt-1.5 text-[10.5px] whitespace-pre-wrap rounded-[12px] p-2 max-h-24 overflow-y-auto"
                              style={{ backgroundColor: CN.surface, color: CN.secondary }}
                            >
                              {docRawText}
                            </pre>
                          </details>
                        )}
                      </div>

                      <button
                        type="button"
                        onClick={handleConfirmDocImport}
                        className="w-full h-12 rounded-full inline-flex items-center justify-center gap-2 font-extrabold text-[14.5px] text-white active:scale-[0.98] transition-transform cursor-pointer"
                        style={{ backgroundColor: CN.accent, fontFamily: CN.fontRounded }}
                      >
                        <Check className="w-4.5 h-4.5" strokeWidth={2.8} />
                        {t("sync_qr_doc_confirm_btn")}
                      </button>

                      <CornerNookDatePicker
                        open={showDocDatePicker}
                        value={docDate}
                        onClose={() => setShowDocDatePicker(false)}
                        onChange={(nextDate) => {
                          setDocDate(nextDate);
                          setShowDocDatePicker(false);
                        }}
                      />
                    </div>
                  )}
                </div>
              )}
            </div>
          </motion.div>
        </>
      )}
    </AnimatePresence>
  );
}
