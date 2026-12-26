import { useState, useRef } from "react";
import { createPortal } from "react-dom";
import { useLocation } from "wouter";
import {
  useGetWorkers, useCreateWorker, useUpdateWorker, useDeleteWorker,
  useGetGardenOwners, useCreateGardenOwner, useUpdateGardenOwner, useDeleteGardenOwner,
} from "@/lib/local-api-hooks";
import { getAllRecords } from "@/lib/local-db";
import { IcoThemNguoi, IcoThemChu, IcoCongViec, IcoKetHop, IcoCayNong, IcoCuoc, IcoTinhHo, IcoTinhKg, IcoTinhHecta, IcoTinhBao, IcoScale, IcoXoa, IcoSua, IcoCheck, IcoClose, IcoCaPheLogo, IcoTieuLogo, IcoPlus } from "@/components/icons/AppIcons";
import { useUITheme } from "@/hooks/use-ui-theme";
import PinDialog from "@/components/PinDialog";
import { hasPin } from "@/lib/pin";
import { AnimatePresence, motion } from "framer-motion";
import { useAppState } from "@/hooks/use-app-state";
import { useT } from "@/hooks/use-language";
import { useLamCong } from "@/hooks/use-lam-cong";
import { WorkerAvatarIcon, OwnerAvatarIcon } from "@/components/SwitchFAB";
import {
  compressImageToAvatar,
  setWorkerAvatar,
  removeWorkerAvatar,
  setOwnerAvatar,
  removeOwnerAvatar,
  useWorkerAvatar,
  useOwnerAvatar,
} from "@/lib/avatars";

const CUSTOM_JOBS_KEY = "pephan_custom_hai_khoans";
type CalcType = "ho" | "sao_hecta" | "kg" | "bao" | "san_luong_kg";
type CustomJob = { key: string; label: string; calcType?: CalcType | null };

// ── Combine mode helpers ──────────────────────────────────────────────────
const COMBINE_KEY = "pephan_combine_mode";
type CombineMode = { enabled: boolean; jobs: string[] };
function loadCombineMode(): CombineMode {
  try { return JSON.parse(localStorage.getItem(COMBINE_KEY) || '{"enabled":false,"jobs":[]}'); }
  catch { return { enabled: false, jobs: [] }; }
}
function saveCombineMode(m: CombineMode) {
  localStorage.setItem(COMBINE_KEY, JSON.stringify(m));
  window.dispatchEvent(new Event("pephan:combine-changed"));
}

function loadCustomJobs(): CustomJob[] {
  try { return JSON.parse(localStorage.getItem(CUSTOM_JOBS_KEY) || "[]"); }
  catch { return []; }
}
function saveCustomJobs(jobs: CustomJob[]) {
  localStorage.setItem(CUSTOM_JOBS_KEY, JSON.stringify(jobs));
}

type DeleteEntityStats = {
  recordCount: number;
  dayCount: number;
  totalKg: number;
  relatedCount: number;
  relatedLabel: string;
};

function formatDeleteKg(kg: number): string {
  const rounded = Math.round(kg * 10) / 10;
  return `${rounded.toLocaleString("vi-VN", { maximumFractionDigits: 1 })} kg`;
}

function DeleteEntityConfirmModal({
  title,
  itemName,
  roleLabel,
  message,
  cancelLabel,
  confirmLabel,
  isActiveSelection,
  requiresPin,
  stats,
  avatar,
  t,
  onDismiss,
  onConfirm,
}: {
  title: string;
  itemName: string;
  roleLabel: string;
  message: string;
  cancelLabel: string;
  confirmLabel: string;
  isActiveSelection: boolean;
  requiresPin: boolean;
  stats: DeleteEntityStats;
  avatar: React.ReactNode;
  t: (k: any) => string;
  onDismiss: () => void;
  onConfirm: () => void;
}) {
  const hasRecords = stats.recordCount > 0;
  const [acknowledged, setAcknowledged] = useState(false);
  const canConfirm = !hasRecords || acknowledged;

  return (
    <motion.div
      initial={{ opacity: 0 }}
      animate={{ opacity: 1 }}
      exit={{ opacity: 0 }}
      transition={{ duration: 0.16 }}
      onClick={onDismiss}
      role="dialog"
      aria-modal="true"
      className="fixed inset-0 z-[120] flex items-center justify-center p-5 no-print"
      style={{ backgroundColor: "rgba(21, 23, 28, 0.44)", backdropFilter: "blur(5px)", WebkitBackdropFilter: "blur(5px)" }}
    >
      <motion.div
        initial={{ opacity: 0, scale: 0.93, y: 14 }}
        animate={{ opacity: 1, scale: 1, y: 0 }}
        exit={{ opacity: 0, scale: 0.93, y: 14 }}
        transition={{ type: "spring", damping: 28, stiffness: 320 }}
        onClick={(e) => e.stopPropagation()}
        className="rounded-[30px] overflow-hidden w-full max-w-[396px]"
        style={{ backgroundColor: "var(--cn-surface)", boxShadow: "var(--cn-dock-shadow)" }}
      >
        <div className="h-1 w-full" style={{ backgroundColor: "var(--cn-accent)" }} />
        <div className="p-5 space-y-3.5">
          {/* Header */}
          <div className="relative flex flex-col items-center text-center px-9 gap-1.5">
            <button
              type="button"
              onClick={onDismiss}
              aria-label={cancelLabel}
              className="absolute right-0 top-0 w-[34px] h-[34px] rounded-full flex items-center justify-center active:scale-95 transition-transform cursor-pointer"
              style={{ backgroundColor: "var(--cn-canvas)", color: "var(--cn-secondary)" }}
            >
              <IcoClose className="w-[15px] h-[15px]" />
            </button>
            <span
              className="inline-flex items-center px-2.5 py-1 rounded-full text-[11px] font-extrabold"
              style={{ backgroundColor: "var(--cn-accent-soft)", color: "var(--cn-accent)", fontFamily: "var(--font-display)" }}
            >
              {t("del_irreversible_badge")}
            </span>
            <h3
              className="font-extrabold text-[19px] leading-tight tracking-[-0.02em]"
              style={{ color: "var(--cn-ink)", fontFamily: "var(--font-display)" }}
            >
              {title}
            </h3>
          </div>

          {/* Identity Card */}
          <div
            className="flex items-center gap-3 p-3 rounded-[22px]"
            style={{ backgroundColor: "var(--cn-canvas)" }}
          >
            <div className="relative w-[52px] h-[52px] shrink-0 flex items-center justify-center">
              <div className="w-12 h-12 rounded-full overflow-hidden flex items-center justify-center" style={{ backgroundColor: "var(--cn-surface)" }}>
                {avatar}
              </div>
              <span
                className="absolute bottom-0 right-0 w-[22px] h-[22px] rounded-full flex items-center justify-center"
                style={{
                  backgroundColor: "var(--cn-accent)",
                  color: "#FFFFFF",
                  boxShadow: "0 0 0 2px var(--cn-surface)",
                }}
              >
                <IcoXoa className="w-[11px] h-[11px]" />
              </span>
            </div>
            <div className="flex-1 min-w-0">
              <div className="flex items-center gap-1.5 mb-0.5">
                <span className="text-[11.5px] font-bold truncate" style={{ color: "var(--cn-secondary)", fontFamily: "var(--font-display)" }}>
                  {roleLabel}
                </span>
                {isActiveSelection && (
                  <span
                    className="px-1.5 py-0.5 rounded-full text-[10px] font-extrabold shrink-0"
                    style={{ backgroundColor: "var(--cn-ink)", color: "var(--cn-ink-inverse)", fontFamily: "var(--font-display)" }}
                  >
                    {t("del_active_badge")}
                  </span>
                )}
              </div>
              <p className="text-[17px] font-extrabold truncate leading-tight" style={{ color: "var(--cn-ink)", fontFamily: "var(--font-display)" }}>
                {itemName}
              </p>
            </div>
          </div>

          {/* Real Impact Stats */}
          {hasRecords ? (
            <div className="space-y-2">
              <div className="grid grid-cols-2 gap-2">
                <div className="rounded-[18px] px-3 py-2.5" style={{ backgroundColor: "var(--cn-canvas)" }}>
                  <p className="text-[11px] font-bold truncate" style={{ color: "var(--cn-secondary)", fontFamily: "var(--font-display)" }}>
                    {t("del_stat_days")}
                  </p>
                  <p className="text-[18px] font-extrabold tabular-nums leading-tight mt-0.5" style={{ color: "var(--cn-ink)", fontFamily: "var(--font-display)" }}>
                    {stats.dayCount}
                  </p>
                </div>
                <div className="rounded-[18px] px-3 py-2.5" style={{ backgroundColor: "var(--cn-canvas)" }}>
                  <p className="text-[11px] font-bold truncate" style={{ color: "var(--cn-secondary)", fontFamily: "var(--font-display)" }}>
                    {t("del_stat_kg")}
                  </p>
                  <p className="text-[17px] font-extrabold tabular-nums truncate leading-tight mt-0.5" style={{ color: "var(--cn-accent)", fontFamily: "var(--font-display)" }}>
                    {formatDeleteKg(stats.totalKg)}
                  </p>
                </div>
              </div>
              <p className="text-[12px] font-semibold text-center" style={{ color: "var(--cn-secondary)", fontFamily: "var(--font-display)" }}>
                {stats.recordCount} {t("del_stat_records")}
                {stats.relatedCount > 0 ? ` · ${stats.relatedCount} ${stats.relatedLabel}` : ""}
              </p>
            </div>
          ) : (
            <div
              className="rounded-[16px] px-3 py-2.5 text-center text-[12.5px] font-semibold"
              style={{ backgroundColor: "var(--cn-canvas)", color: "var(--cn-secondary)" }}
            >
              {t("del_no_data_safe")}
            </div>
          )}

          {/* Warning Callout */}
          <div className="rounded-[18px] px-3.5 py-2.5 text-center space-y-1" style={{ backgroundColor: "var(--cn-accent-soft)" }}>
            <p className="text-[12.5px] leading-snug font-semibold" style={{ color: "var(--cn-accent)" }}>
              {message}
            </p>
            {requiresPin && (
              <p className="text-[11px] font-semibold" style={{ color: "var(--cn-secondary)", fontFamily: "var(--font-display)" }}>
                {t("del_pin_required_hint")}
              </p>
            )}
          </div>

          {/* Safety Acknowledge Checkbox */}
          {hasRecords && (
            <button
              type="button"
              onClick={() => setAcknowledged((v) => !v)}
              className="w-full flex items-center gap-2.5 rounded-[18px] px-3 py-2.5 text-left transition-colors cursor-pointer"
              style={{ backgroundColor: acknowledged ? "var(--cn-canvas)" : "var(--cn-well)" }}
            >
              <span
                className="w-[22px] h-[22px] rounded-[7px] shrink-0 flex items-center justify-center border-[1.5px]"
                style={{
                  backgroundColor: acknowledged ? "var(--cn-accent)" : "var(--cn-surface)",
                  borderColor: acknowledged ? "var(--cn-accent)" : "var(--cn-hairline)",
                  color: "#FFFFFF",
                }}
              >
                {acknowledged && <IcoCheck className="w-[13px] h-[13px]" />}
              </span>
              <span
                className="text-[12.5px] font-bold leading-snug flex-1"
                style={{ color: acknowledged ? "var(--cn-ink)" : "var(--cn-secondary)", fontFamily: "var(--font-display)" }}
              >
                {t("del_ack_checkbox")}
              </span>
            </button>
          )}

          {/* Actions */}
          <div className="flex gap-2.5 pt-0.5">
            <button
              type="button"
              onClick={onDismiss}
              className="flex-1 py-3.5 rounded-full font-bold text-[14.5px] active:scale-95 transition-transform cursor-pointer"
              style={{ backgroundColor: "var(--cn-well)", color: "var(--cn-ink)", fontFamily: "var(--font-display)" }}
            >
              {cancelLabel}
            </button>
            <button
              type="button"
              disabled={!canConfirm}
              onClick={onConfirm}
              className="flex-1 py-3.5 rounded-full font-extrabold text-[14.5px] text-white inline-flex items-center justify-center gap-1.5 active:scale-95 transition-all cursor-pointer disabled:opacity-40 disabled:cursor-not-allowed disabled:active:scale-100"
              style={{ backgroundColor: "var(--cn-accent)", fontFamily: "var(--font-display)" }}
            >
              <IcoXoa className="w-4 h-4" />
              {confirmLabel}
            </button>
          </div>
        </div>
      </motion.div>
    </motion.div>
  );
}

function WorkerAvatarPickerButton({
  workerId,
  name,
  onPick,
}: {
  workerId: number;
  name: string;
  onPick: () => void;
}) {
  const avatarSrc = useWorkerAvatar(workerId);
  return (
    <div className="relative shrink-0">
      <button
        type="button"
        onClick={onPick}
        aria-label={`Chọn ảnh đại diện cho ${name}`}
        title="Bấm để chọn ảnh từ thư viện"
        className="block rounded-full cursor-pointer active:scale-90 transition-transform"
      >
        <WorkerAvatarIcon size={36} workerId={workerId} src={avatarSrc} />
      </button>
      {avatarSrc && (
        <button
          type="button"
          onClick={(e) => {
            e.stopPropagation();
            removeWorkerAvatar(workerId);
          }}
          aria-label="Xóa ảnh đại diện"
          title="Xóa ảnh đại diện"
          className="absolute -top-1 -right-1 w-4 h-4 rounded-full flex items-center justify-center cursor-pointer active:scale-90 transition-transform"
          style={{
            backgroundColor: "var(--cn-ink)",
            color: "var(--cn-ink-inverse)",
            boxShadow: "0 0 0 1.5px var(--cn-canvas)",
          }}
        >
          <IcoClose className="w-2.5 h-2.5" />
        </button>
      )}
    </div>
  );
}

function OwnerAvatarPickerButton({
  ownerId,
  name,
  onPick,
}: {
  ownerId: number;
  name: string;
  onPick: () => void;
}) {
  const avatarSrc = useOwnerAvatar(ownerId);
  return (
    <div className="relative shrink-0">
      <button
        type="button"
        onClick={onPick}
        aria-label={`Chọn ảnh đại diện cho ${name}`}
        title="Bấm để chọn ảnh từ thư viện"
        className="block rounded-full cursor-pointer active:scale-90 transition-transform"
      >
        <OwnerAvatarIcon size={36} ownerId={ownerId} src={avatarSrc} />
      </button>
      {avatarSrc && (
        <button
          type="button"
          onClick={(e) => {
            e.stopPropagation();
            removeOwnerAvatar(ownerId);
          }}
          aria-label="Xóa ảnh đại diện"
          title="Xóa ảnh đại diện"
          className="absolute -top-1 -right-1 w-4 h-4 rounded-full flex items-center justify-center cursor-pointer active:scale-90 transition-transform"
          style={{
            backgroundColor: "var(--cn-ink)",
            color: "var(--cn-ink-inverse)",
            boxShadow: "0 0 0 1.5px var(--cn-canvas)",
          }}
        >
          <IcoClose className="w-2.5 h-2.5" />
        </button>
      )}
    </div>
  );
}


export default function SettingsPage() {
  const [, navigate] = useLocation();
  const { workerId, setWorkerId, gardenOwnerId, setGardenOwnerId, jobType, setJobType } = useAppState();
  const { preset } = useUITheme();
  const t = useT();
  const isLamCong = jobType === "lam_cong";
  const { resetAll } = useLamCong();
  const [pendingDeleteWorker, setPendingDeleteWorker] = useState<{ id: number; name: string } | null>(null);
  const [pendingDeleteGarden, setPendingDeleteGarden] = useState<{ id: number; name: string } | null>(null);
  const [showPinVerify, setShowPinVerify] = useState(false);
  const pendingPinAction = useRef<(() => void) | null>(null);

  const { data: workers } = useGetWorkers();
  const { data: gardenOwners } = useGetGardenOwners();

  const createWorkerMut = useCreateWorker();
  const updateWorkerMut = useUpdateWorker();
  const deleteWorkerMut = useDeleteWorker();
  const createGardenMut = useCreateGardenOwner();
  const updateGardenMut = useUpdateGardenOwner();
  const deleteGardenMut = useDeleteGardenOwner();

  const [newWorkerName, setNewWorkerName] = useState("");
  const [newGardenName, setNewGardenName] = useState("");

  const [editingWorkerId, setEditingWorkerId] = useState<number | null>(null);
  const [editWorkerName, setEditWorkerName] = useState("");
  const [editingGardenId, setEditingGardenId] = useState<number | null>(null);
  const [editGardenName, setEditGardenName] = useState("");
  const workerAvatarInputRef = useRef<HTMLInputElement>(null);
  const ownerAvatarInputRef = useRef<HTMLInputElement>(null);
  const avatarTargetWorkerIdRef = useRef<number | null>(null);
  const avatarTargetOwnerIdRef = useRef<number | null>(null);

  const handlePickWorkerAvatar = (id: number) => {
    avatarTargetWorkerIdRef.current = id;
    if (workerAvatarInputRef.current) {
      workerAvatarInputRef.current.value = "";
      workerAvatarInputRef.current.click();
    }
  };

  const handlePickOwnerAvatar = (id: number) => {
    avatarTargetOwnerIdRef.current = id;
    if (ownerAvatarInputRef.current) {
      ownerAvatarInputRef.current.value = "";
      ownerAvatarInputRef.current.click();
    }
  };

  const handleWorkerAvatarFileChange = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    const targetId = avatarTargetWorkerIdRef.current;
    e.target.value = "";
    if (!file || !targetId) return;
    try {
      const dataUrl = await compressImageToAvatar(file, 256);
      setWorkerAvatar(targetId, dataUrl);
    } catch {}
  };

  const handleOwnerAvatarFileChange = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    const targetId = avatarTargetOwnerIdRef.current;
    e.target.value = "";
    if (!file || !targetId) return;
    try {
      const dataUrl = await compressImageToAvatar(file, 256);
      setOwnerAvatar(targetId, dataUrl);
    } catch {}
  };

  const handleStartEditWorker = (w: { id: number; name: string }) => {
    setEditingWorkerId(w.id);
    setEditWorkerName(w.name);
  };
  const handleSaveWorker = (id: number) => {
    const name = editWorkerName.trim();
    if (name) updateWorkerMut.mutate({ id, name });
    setEditingWorkerId(null);
  };

  const handleStartEditGarden = (g: { id: number; name: string }) => {
    setEditingGardenId(g.id);
    setEditGardenName(g.name);
  };
  const handleSaveGarden = (id: number) => {
    const name = editGardenName.trim();
    if (name) updateGardenMut.mutate({ id, name });
    setEditingGardenId(null);
  };

  // ── Custom hái khoán jobs ──────────────────────────────────
  const [customJobs, setCustomJobs] = useState<CustomJob[]>(loadCustomJobs);
  const [showAddJob, setShowAddJob] = useState(false);
  const [newJobName, setNewJobName] = useState("");
  const newJobInputRef = useRef<HTMLInputElement>(null);
  const [pendingDeleteJob, setPendingDeleteJob] = useState<{ key: string; label: string } | null>(null);
  const [pendingCalcJobKey, setPendingCalcJobKey] = useState<string | null>(null);
  const [combineMode, setCombineModeState] = useState<CombineMode>(loadCombineMode);
  const [editingJobKey, setEditingJobKey] = useState<string | null>(null);
  const [editJobName, setEditJobName] = useState("");
  const editJobInputRef = useRef<HTMLInputElement>(null);

  const handleStartEditJob = (job: CustomJob) => {
    const doEdit = () => {
      setEditingJobKey(job.key);
      setEditJobName(job.label);
      setTimeout(() => editJobInputRef.current?.focus(), 50);
    };
    if (hasPin()) {
      pendingPinAction.current = doEdit;
      setShowPinVerify(true);
    } else {
      doEdit();
    }
  };

  const handleSaveJobName = (key: string) => {
    const label = editJobName.trim();
    if (!label) { setEditingJobKey(null); return; }
    const updated = customJobs.map(j => j.key === key ? { ...j, label } : j);
    setCustomJobs(updated);
    saveCustomJobs(updated);
    setEditingJobKey(null);
  };

  const handleAddCustomJob = () => {
    const label = newJobName.trim();
    if (!label) return;
    const key = `custom_${Date.now()}`;
    const updated = [...customJobs, { key, label, calcType: null }];
    setCustomJobs(updated);
    saveCustomJobs(updated);
    setNewJobName("");
    setShowAddJob(false);
    setJobType(key);
    setPendingCalcJobKey(key);
  };

  const handleSelectCalcType = (calcType: CalcType) => {
    if (!pendingCalcJobKey) return;
    const updated = customJobs.map(j => j.key === pendingCalcJobKey ? { ...j, calcType } : j);
    setCustomJobs(updated);
    saveCustomJobs(updated);
    setPendingCalcJobKey(null);
    navigate("/");
  };

  const handleDeleteCustomJob = (key: string) => {
    const job = customJobs.find(j => j.key === key);
    if (job) setPendingDeleteJob(job);
  };

  const confirmDeleteCustomJob = () => {
    if (!pendingDeleteJob) return;
    const updated = customJobs.filter(j => j.key !== pendingDeleteJob.key);
    setCustomJobs(updated);
    saveCustomJobs(updated);
    if (jobType === pendingDeleteJob.key) setJobType(null);
    setPendingDeleteJob(null);
  };
  // ──────────────────────────────────────────────────────────

  const handleAddWorker = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!newWorkerName.trim()) return;
    await createWorkerMut.mutateAsync({ data: { name: newWorkerName } });
    setNewWorkerName("");
  };

  const handleAddGarden = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!newGardenName.trim()) return;
    await createGardenMut.mutateAsync({ data: { name: newGardenName } });
    setNewGardenName("");
  };

  const handleDeleteWorker = (id: number) => {
    const w = (workers as any[])?.find((x: any) => x.id === id);
    if (w) setPendingDeleteWorker({ id, name: w.name });
  };

  const confirmDeleteWorker = async () => {
    if (!pendingDeleteWorker) return;
    await deleteWorkerMut.mutateAsync({ id: pendingDeleteWorker.id });
    removeWorkerAvatar(pendingDeleteWorker.id);
    if (workerId === pendingDeleteWorker.id) {
      setWorkerId(null);
      resetAll();
    }
    setPendingDeleteWorker(null);
  };

  const handleDeleteGarden = (id: number) => {
    const g = (gardenOwners as any[])?.find((x: any) => x.id === id);
    if (g) setPendingDeleteGarden({ id, name: g.name });
  };

  const confirmDeleteGarden = async () => {
    if (!pendingDeleteGarden) return;
    await deleteGardenMut.mutateAsync({ id: pendingDeleteGarden.id });
    removeOwnerAvatar(pendingDeleteGarden.id);
    if (gardenOwnerId === pendingDeleteGarden.id) {
      setGardenOwnerId(null);
      resetAll();
    }
    setPendingDeleteGarden(null);
  };

  const requirePin = (action: () => void) => {
    if (hasPin()) {
      pendingPinAction.current = action;
      setShowPinVerify(true);
    } else {
      action();
    }
  };

  const HAI_KHOAN_OPTIONS = [
    { key: "hai_ca_phe", label: t("job_hai_ca_phe"), desc: t("ca_phe_price") },
    { key: "hai_tieu",   label: t("job_hai_tieu"),   desc: t("tieu_price") },
  ];

  return (
    <>
    <div className="px-4 pt-2 pb-32 space-y-4 md:p-6 md:max-w-2xl md:mx-auto" style={{ fontFamily: "var(--font-sans)" }}>
      <h2
        className="text-[32px] font-extrabold leading-[1.05] tracking-[-0.025em] px-1"
        style={{ color: "var(--cn-ink)", fontFamily: "var(--font-display)" }}
      >
        {t("settings_title")}
      </h2>

      {/* ── Job Type ──────────────────────────────────────────── */}
      <section className="rounded-[28px] overflow-hidden p-4 space-y-3" style={{ backgroundColor: "var(--cn-surface)" }}>
        <div className="flex items-center gap-3 px-1">
          <div className="w-11 h-11 rounded-full flex items-center justify-center shrink-0" style={{ backgroundColor: "var(--cn-well)", color: "var(--cn-ink)" }}>
            <IcoCongViec className="w-6 h-6" />
          </div>
          <div className="min-w-0">
            <p className="font-extrabold text-[16px] leading-tight" style={{ color: "var(--cn-ink)", fontFamily: "var(--font-display)" }}>{t("job_type_section")}</p>
            <p className="text-[12.5px] font-medium mt-0.5" style={{ color: "var(--cn-secondary)" }}>{t("change_job")}</p>
          </div>
        </div>

        <div className="space-y-2">
          {/* ── Hái khoán cố định ─────────────────── */}
          {HAI_KHOAN_OPTIONS.map(job => {
            const active = jobType === job.key;
            return (
              <button
                key={job.key}
                type="button"
                onClick={() => { setJobType(job.key); navigate("/"); }}
                className="w-full text-left p-3.5 rounded-[20px] flex items-center gap-3 transition-transform active:scale-[0.98] cursor-pointer"
                style={{
                  backgroundColor: active ? "var(--cn-ink)" : "var(--cn-canvas)",
                  color: active ? "var(--cn-ink-inverse)" : "var(--cn-ink)",
                }}
              >
                <div className="w-10 h-10 rounded-full shrink-0 flex items-center justify-center" style={{ backgroundColor: active ? "rgba(255,255,255,0.14)" : "var(--cn-surface)" }}>
                  {job.key === "hai_ca_phe" ? <IcoCaPheLogo className="w-6 h-6" /> : <IcoTieuLogo className="w-6 h-6" />}
                </div>
                <div className="flex-1 min-w-0">
                  <p className="font-extrabold text-[15px] leading-tight truncate" style={{ fontFamily: "var(--font-display)" }}>
                    {job.label}
                  </p>
                  <p className="text-[12px] font-medium mt-0.5 truncate" style={{ color: active ? "var(--cn-card-ink-muted)" : "var(--cn-secondary)" }}>
                    {job.desc}
                  </p>
                </div>
                {active && (
                  <span className="text-[11px] font-extrabold px-2.5 py-1 rounded-full shrink-0" style={{ backgroundColor: "var(--cn-accent)", color: "#FFFFFF", fontFamily: "var(--font-display)" }}>
                    {t("in_use_badge")}
                  </span>
                )}
              </button>
            );
          })}

          {/* ── Công việc làm khoán ──── */}
          <div className="pt-2">
            <p className="text-[11px] font-extrabold uppercase tracking-wider px-1 mb-2" style={{ color: "var(--cn-secondary)", fontFamily: "var(--font-display)" }}>
              {t("custom_job_section")}
            </p>
            <div className="space-y-2">
              {customJobs.map(job => {
                const active = jobType === job.key;
                return (
                  <div key={job.key} className="rounded-[20px]" style={{ backgroundColor: active ? "var(--cn-ink)" : "var(--cn-canvas)" }}>
                    {editingJobKey === job.key ? (
                      <div className="flex gap-2 p-2">
                        <input
                          ref={editJobInputRef}
                          type="text"
                          value={editJobName}
                          onChange={e => setEditJobName(e.target.value)}
                          onKeyDown={e => { if (e.key === "Enter") handleSaveJobName(job.key); if (e.key === "Escape") setEditingJobKey(null); }}
                          className="flex-1 rounded-full px-3.5 py-2 text-[14px] font-medium outline-none"
                          style={{ backgroundColor: "var(--cn-surface)", color: "var(--cn-ink)" }}
                        />
                        <button
                          type="button"
                          onClick={() => handleSaveJobName(job.key)}
                          disabled={!editJobName.trim()}
                          className="w-9 h-9 rounded-full flex items-center justify-center shrink-0 disabled:opacity-40 cursor-pointer"
                          style={{ backgroundColor: "var(--cn-ink)", color: "var(--cn-ink-inverse)" }}
                        >
                          <IcoCheck className="w-4 h-4" />
                        </button>
                        <button
                          type="button"
                          onClick={() => setEditingJobKey(null)}
                          className="w-9 h-9 rounded-full flex items-center justify-center shrink-0 cursor-pointer"
                          style={{ backgroundColor: "var(--cn-well)", color: "var(--cn-secondary)" }}
                        >
                          <IcoClose className="w-4 h-4" />
                        </button>
                      </div>
                    ) : (
                      <div className="flex items-center gap-1 pr-2">
                        <button
                          type="button"
                          onClick={() => { setJobType(job.key); navigate("/"); }}
                          className="flex-1 text-left p-3 flex items-center gap-3 active:scale-[0.98] transition-transform cursor-pointer min-w-0"
                          style={{ color: active ? "var(--cn-ink-inverse)" : "var(--cn-ink)" }}
                        >
                          <div className="w-10 h-10 rounded-full flex items-center justify-center shrink-0" style={{ backgroundColor: active ? "rgba(255,255,255,0.14)" : "var(--cn-surface)" }}>
                            <IcoCayNong className="w-5 h-5" />
                          </div>
                          <div className="flex-1 min-w-0">
                            <p className="font-extrabold text-[14.5px] truncate" style={{ fontFamily: "var(--font-display)" }}>{job.label}</p>
                            {job.calcType && (
                              <p className="text-[11px] font-bold" style={{ color: active ? "var(--cn-card-ink-muted)" : "var(--cn-secondary)", fontFamily: "var(--font-display)" }}>
                                {job.calcType === "ho" ? t("calc_type_label_ho") : job.calcType === "sao_hecta" ? t("calc_type_label_sao") : job.calcType === "bao" ? t("calc_type_label_bao") : job.calcType === "san_luong_kg" ? t("calc_type_label_sl_kg") : t("calc_type_label_kg")}
                              </p>
                            )}
                          </div>
                          {active && (
                            <span className="text-[10.5px] font-extrabold px-2 py-0.5 rounded-full shrink-0" style={{ backgroundColor: "var(--cn-accent)", color: "#FFFFFF", fontFamily: "var(--font-display)" }}>
                              {t("in_use_badge")}
                            </span>
                          )}
                        </button>
                        <button
                          type="button"
                          onClick={() => handleStartEditJob(job)}
                          className="w-8 h-8 rounded-full flex items-center justify-center shrink-0 cursor-pointer"
                          style={{ backgroundColor: active ? "rgba(255,255,255,0.14)" : "var(--cn-surface)", color: active ? "var(--cn-ink-inverse)" : "var(--cn-secondary)" }}
                          title="Sửa tên"
                        >
                          <IcoSua className="w-4 h-4" />
                        </button>
                        <button
                          type="button"
                          onClick={() => handleDeleteCustomJob(job.key)}
                          className="w-8 h-8 rounded-full flex items-center justify-center shrink-0 cursor-pointer"
                          style={{ backgroundColor: "var(--cn-accent-soft)", color: "var(--cn-accent)" }}
                          title="Xóa"
                        >
                          <IcoXoa className="w-4 h-4" />
                        </button>
                      </div>
                    )}
                  </div>
                );
              })}

              {!showAddJob ? (
                <button
                  type="button"
                  onClick={() => { setShowAddJob(true); setTimeout(() => newJobInputRef.current?.focus(), 50); }}
                  className="w-full flex items-center justify-center gap-2 p-3 rounded-full text-[13.5px] font-extrabold cursor-pointer active:scale-[0.98] transition-transform"
                  style={{ backgroundColor: "var(--cn-canvas)", border: "1.5px dashed var(--cn-tertiary)", color: "var(--cn-ink)", fontFamily: "var(--font-display)" }}
                >
                  <IcoPlus className="w-4 h-4" />
                  {t("add_custom_job_btn")}
                </button>
              ) : (
                <div className="flex items-center gap-2 rounded-[22px] p-1.5" style={{ backgroundColor: "var(--cn-canvas)" }}>
                  <input
                    ref={newJobInputRef}
                    type="text"
                    value={newJobName}
                    onChange={e => setNewJobName(e.target.value)}
                    onKeyDown={e => { if (e.key === "Enter") handleAddCustomJob(); if (e.key === "Escape") { setShowAddJob(false); setNewJobName(""); } }}
                    placeholder={t("custom_job_name_ph")}
                    className="flex-1 min-w-0 rounded-full px-4 py-2.5 text-[14px] font-semibold outline-none border-0"
                    style={{ backgroundColor: "var(--cn-surface)", color: "var(--cn-ink)" }}
                  />
                  <button
                    type="button"
                    onClick={handleAddCustomJob}
                    disabled={!newJobName.trim()}
                    className="w-10 h-10 rounded-full flex items-center justify-center shrink-0 transition-transform active:scale-95 cursor-pointer disabled:cursor-not-allowed"
                    style={{
                      backgroundColor: newJobName.trim() ? "var(--cn-ink)" : "var(--cn-well)",
                      color: newJobName.trim() ? "var(--cn-ink-inverse)" : "var(--cn-tertiary)",
                    }}
                  >
                    <IcoCheck className="w-[18px] h-[18px]" />
                  </button>
                  <button
                    type="button"
                    onClick={() => { setShowAddJob(false); setNewJobName(""); }}
                    className="w-10 h-10 rounded-full flex items-center justify-center shrink-0 transition-transform active:scale-95 cursor-pointer"
                    style={{ backgroundColor: "var(--cn-surface)", color: "var(--cn-secondary)" }}
                  >
                    <IcoClose className="w-[18px] h-[18px]" />
                  </button>
                </div>
              )}
            </div>
          </div>

          <div className="h-px my-1" style={{ backgroundColor: "var(--cn-canvas)" }} />

          {/* ── Làm công ──────────────────────────── */}
          {(() => {
            const active = jobType === "lam_cong";
            return (
              <button
                type="button"
                onClick={() => { setJobType("lam_cong"); navigate("/"); }}
                className="w-full text-left p-3.5 rounded-[20px] flex items-center gap-3 active:scale-[0.98] transition-transform cursor-pointer"
                style={{
                  backgroundColor: active ? "var(--cn-ink)" : "var(--cn-canvas)",
                  color: active ? "var(--cn-ink-inverse)" : "var(--cn-ink)",
                }}
              >
                <div className="w-10 h-10 rounded-full shrink-0 flex items-center justify-center" style={{ backgroundColor: active ? "rgba(255,255,255,0.14)" : "var(--cn-surface)" }}>
                  <IcoCuoc className="w-5 h-5" />
                </div>
                <div className="flex-1 min-w-0">
                  <p className="font-extrabold text-[15px] leading-tight" style={{ fontFamily: "var(--font-display)" }}>{t("job_lam_cong")}</p>
                  <p className="text-[12px] font-medium mt-0.5" style={{ color: active ? "var(--cn-card-ink-muted)" : "var(--cn-secondary)" }}>{t("lam_cong_sub")}</p>
                </div>
                {active && (
                  <span className="text-[11px] font-extrabold px-2.5 py-1 rounded-full shrink-0" style={{ backgroundColor: "var(--cn-accent)", color: "#FFFFFF", fontFamily: "var(--font-display)" }}>
                    {t("in_use_badge")}
                  </span>
                )}
              </button>
            );
          })()}
        </div>
      </section>

      {/* ── Kết hợp công việc ─────────────────────────────────── */}
      <section className="rounded-[28px] overflow-hidden p-4 space-y-3" style={{ backgroundColor: "var(--cn-surface)" }}>
        <div className="flex items-center gap-3 px-1">
          <div className="w-11 h-11 rounded-full flex items-center justify-center shrink-0" style={{ backgroundColor: "var(--cn-well)", color: "var(--cn-ink)" }}>
            <IcoKetHop className="w-6 h-6" />
          </div>
          <div className="flex-1 min-w-0">
            <p className="font-extrabold text-[16px] leading-tight" style={{ color: "var(--cn-ink)", fontFamily: "var(--font-display)" }}>{t("combine_section")}</p>
            <p className="text-[12.5px] font-medium mt-0.5" style={{ color: "var(--cn-secondary)" }}>{t("combine_section_desc")}</p>
          </div>
          <button
            type="button"
            onClick={() => requirePin(() => {
              const next: CombineMode = { ...combineMode, enabled: !combineMode.enabled };
              setCombineModeState(next);
              saveCombineMode(next);
            })}
            className="relative inline-flex items-center shrink-0 w-[54px] h-[32px] p-[3px] rounded-full transition-colors duration-200 cursor-pointer"
            style={{ backgroundColor: combineMode.enabled ? "var(--cn-accent)" : "var(--cn-well)" }}
            aria-label={combineMode.enabled ? t("combine_enabled") : t("combine_disabled")}
          >
            <span
              className="block w-[26px] h-[26px] rounded-full transition-transform duration-200"
              style={{
                backgroundColor: "#FFFFFF",
                boxShadow: "0 2px 6px rgba(21, 23, 28, 0.14)",
                transform: combineMode.enabled ? "translateX(22px)" : "translateX(0px)",
              }}
            />
          </button>
        </div>

        {hasPin() && (
          <p className="text-[11.5px] font-medium px-1" style={{ color: "var(--cn-tertiary)" }}>{t("combine_pin_hint")}</p>
        )}

        {combineMode.enabled && (() => {
          const ALL_COMBINE_JOBS = [
            { key: "hai_ca_phe", label: t("job_hai_ca_phe") },
            { key: "hai_tieu",   label: t("job_hai_tieu") },
            ...customJobs.map(j => ({ key: j.key, label: j.label })),
            { key: "lam_cong",   label: t("job_lam_cong") },
          ];
          return (
            <div className="space-y-1.5 pt-2" style={{ borderTop: "1px solid var(--cn-canvas)" }}>
              <p className="text-[11px] font-extrabold uppercase tracking-wider px-1 mb-1" style={{ color: "var(--cn-secondary)", fontFamily: "var(--font-display)" }}>
                {t("combine_jobs_label")}
              </p>
              {ALL_COMBINE_JOBS.map(job => {
                const checked = combineMode.jobs.includes(job.key);
                return (
                  <button
                    key={job.key}
                    type="button"
                    onClick={() => {
                      const newJobs = checked
                        ? combineMode.jobs.filter(j => j !== job.key)
                        : [...combineMode.jobs, job.key];
                      const next: CombineMode = { ...combineMode, jobs: newJobs };
                      setCombineModeState(next);
                      saveCombineMode(next);
                    }}
                    className="w-full flex items-center gap-3 p-3 rounded-[18px] text-left active:scale-[0.98] transition-transform cursor-pointer"
                    style={{ backgroundColor: checked ? "var(--cn-ink)" : "var(--cn-canvas)", color: checked ? "var(--cn-ink-inverse)" : "var(--cn-ink)" }}
                  >
                    <div
                      className="w-5 h-5 rounded-full flex items-center justify-center shrink-0"
                      style={{ backgroundColor: checked ? "var(--cn-accent)" : "var(--cn-well)" }}
                    >
                      {checked && <IcoCheck className="w-3 h-3 text-white" />}
                    </div>
                    <span className="text-[14px] font-bold" style={{ fontFamily: "var(--font-display)" }}>{job.label}</span>
                  </button>
                );
              })}
            </div>
          );
        })()}
      </section>

      {/* ── Workers ───────────────────────────────────────────── */}
      <section className="rounded-[28px] overflow-hidden p-4 space-y-3" style={{ backgroundColor: "var(--cn-surface)" }}>
        <div className="flex items-center gap-3 px-1">
          <div className="w-11 h-11 rounded-full flex items-center justify-center shrink-0" style={{ backgroundColor: "var(--cn-well)", color: "var(--cn-ink)" }}>
            <IcoThemNguoi className="w-6 h-6" />
          </div>
          <div className="min-w-0">
            <p className="font-extrabold text-[16px] leading-tight" style={{ color: "var(--cn-ink)", fontFamily: "var(--font-display)" }}>
              {isLamCong ? t("manage_workers_lc") : t("manage_workers")}
            </p>
            <p className="text-[12.5px] font-medium mt-0.5" style={{ color: "var(--cn-secondary)" }}>{t("worker_placeholder")}</p>
          </div>
        </div>

        <form onSubmit={handleAddWorker} className="flex gap-2">
          <input
            type="text"
            value={newWorkerName}
            onChange={e => setNewWorkerName(e.target.value)}
            placeholder={isLamCong ? t("worker_placeholder_lc") : t("worker_placeholder")}
            className="flex-1 rounded-full px-4 py-2.5 text-[14px] font-medium outline-none"
            style={{ backgroundColor: "var(--cn-well)", color: "var(--cn-ink)" }}
          />
          <button
            type="submit"
            disabled={createWorkerMut.isPending}
            className="w-11 h-11 rounded-full flex items-center justify-center shrink-0 active:scale-95 transition-transform cursor-pointer"
            style={{ backgroundColor: "var(--cn-ink)", color: "var(--cn-ink-inverse)" }}
          >
            <IcoPlus className="w-5 h-5" />
          </button>
        </form>

        <div className="space-y-1.5 max-h-64 overflow-y-auto">
          {(workers as any[])?.map((w: any) => (
            <div key={w.id} className="rounded-[20px]" style={{ backgroundColor: "var(--cn-canvas)" }}>
              {editingWorkerId === w.id ? (
                <div className="flex gap-2 p-2">
                  <input
                    autoFocus
                    type="text"
                    value={editWorkerName}
                    onChange={e => setEditWorkerName(e.target.value)}
                    onKeyDown={e => { if (e.key === "Enter") handleSaveWorker(w.id); if (e.key === "Escape") setEditingWorkerId(null); }}
                    className="flex-1 rounded-full px-3.5 py-2 text-[14px] font-medium outline-none"
                    style={{ backgroundColor: "var(--cn-surface)", color: "var(--cn-ink)" }}
                  />
                  <button
                    type="button"
                    onClick={() => handleSaveWorker(w.id)}
                    disabled={!editWorkerName.trim()}
                    className="w-9 h-9 rounded-full flex items-center justify-center shrink-0 cursor-pointer"
                    style={{ backgroundColor: "var(--cn-ink)", color: "var(--cn-ink-inverse)" }}
                  >
                    <IcoCheck className="w-4 h-4" />
                  </button>
                  <button
                    type="button"
                    onClick={() => setEditingWorkerId(null)}
                    className="w-9 h-9 rounded-full flex items-center justify-center shrink-0 cursor-pointer"
                    style={{ backgroundColor: "var(--cn-well)", color: "var(--cn-secondary)" }}
                  >
                    <IcoClose className="w-4 h-4" />
                  </button>
                </div>
              ) : (
                <div className="flex items-center px-3 py-2.5 gap-2.5">
                  <WorkerAvatarPickerButton
                    workerId={w.id}
                    name={w.name}
                    onPick={() => handlePickWorkerAvatar(w.id)}
                  />
                  <span className="font-bold text-[14.5px] flex-1 min-w-0 truncate" style={{ color: "var(--cn-ink)", fontFamily: "var(--font-display)" }}>{w.name}</span>
                  <button
                    type="button"
                    onClick={() => handleStartEditWorker(w)}
                    className="w-8 h-8 rounded-full flex items-center justify-center shrink-0 cursor-pointer active:scale-95 transition-transform"
                    style={{ backgroundColor: "var(--cn-surface)", color: "var(--cn-secondary)" }}
                  >
                    <IcoSua className="w-4 h-4" />
                  </button>
                  <button
                    type="button"
                    onClick={() => handleDeleteWorker(w.id)}
                    className="w-8 h-8 rounded-full flex items-center justify-center shrink-0 cursor-pointer active:scale-95 transition-transform"
                    style={{ backgroundColor: "var(--cn-accent-soft)", color: "var(--cn-accent)" }}
                  >
                    <IcoXoa className="w-4 h-4" />
                  </button>
                </div>
              )}
            </div>
          ))}
          {!(workers as any[])?.length && (
            <p className="text-[13px] font-medium text-center py-3" style={{ color: "var(--cn-tertiary)" }}>{t("no_workers_yet")}</p>
          )}
        </div>
      </section>

      {/* ── Garden Owners ─────────────────────────────────────── */}
      <section className="rounded-[28px] overflow-hidden p-4 space-y-3" style={{ backgroundColor: "var(--cn-surface)" }}>
        <div className="flex items-center gap-3 px-1">
          <div className="w-11 h-11 rounded-full flex items-center justify-center shrink-0" style={{ backgroundColor: "var(--cn-well)", color: "var(--cn-ink)" }}>
            <IcoThemChu className="w-6 h-6" />
          </div>
          <div className="min-w-0">
            <p className="font-extrabold text-[16px] leading-tight" style={{ color: "var(--cn-ink)", fontFamily: "var(--font-display)" }}>
              {isLamCong ? t("manage_gardens_lc") : t("manage_gardens")}
            </p>
            <p className="text-[12.5px] font-medium mt-0.5" style={{ color: "var(--cn-secondary)" }}>{t("garden_placeholder")}</p>
          </div>
        </div>

        <form onSubmit={handleAddGarden} className="flex gap-2">
          <input
            type="text"
            value={newGardenName}
            onChange={e => setNewGardenName(e.target.value)}
            placeholder={isLamCong ? t("garden_placeholder_lc") : t("garden_placeholder")}
            className="flex-1 rounded-full px-4 py-2.5 text-[14px] font-medium outline-none"
            style={{ backgroundColor: "var(--cn-well)", color: "var(--cn-ink)" }}
          />
          <button
            type="submit"
            disabled={createGardenMut.isPending}
            className="w-11 h-11 rounded-full flex items-center justify-center shrink-0 active:scale-95 transition-transform cursor-pointer"
            style={{ backgroundColor: "var(--cn-ink)", color: "var(--cn-ink-inverse)" }}
          >
            <IcoPlus className="w-5 h-5" />
          </button>
        </form>

        <div className="space-y-1.5 max-h-64 overflow-y-auto">
          {(gardenOwners as any[])?.map((g: any) => (
            <div key={g.id} className="rounded-[20px]" style={{ backgroundColor: "var(--cn-canvas)" }}>
              {editingGardenId === g.id ? (
                <div className="flex gap-2 p-2">
                  <input
                    autoFocus
                    type="text"
                    value={editGardenName}
                    onChange={e => setEditGardenName(e.target.value)}
                    onKeyDown={e => { if (e.key === "Enter") handleSaveGarden(g.id); if (e.key === "Escape") setEditingGardenId(null); }}
                    className="flex-1 rounded-full px-3.5 py-2 text-[14px] font-medium outline-none"
                    style={{ backgroundColor: "var(--cn-surface)", color: "var(--cn-ink)" }}
                  />
                  <button
                    type="button"
                    onClick={() => handleSaveGarden(g.id)}
                    disabled={!editGardenName.trim()}
                    className="w-9 h-9 rounded-full flex items-center justify-center shrink-0 cursor-pointer"
                    style={{ backgroundColor: "var(--cn-ink)", color: "var(--cn-ink-inverse)" }}
                  >
                    <IcoCheck className="w-4 h-4" />
                  </button>
                  <button
                    type="button"
                    onClick={() => setEditingGardenId(null)}
                    className="w-9 h-9 rounded-full flex items-center justify-center shrink-0 cursor-pointer"
                    style={{ backgroundColor: "var(--cn-well)", color: "var(--cn-secondary)" }}
                  >
                    <IcoClose className="w-4 h-4" />
                  </button>
                </div>
              ) : (
                <div className="flex items-center px-3 py-2.5 gap-2.5">
                  <OwnerAvatarPickerButton
                    ownerId={g.id}
                    name={g.name}
                    onPick={() => handlePickOwnerAvatar(g.id)}
                  />
                  <span className="font-bold text-[14.5px] flex-1 min-w-0 truncate" style={{ color: "var(--cn-ink)", fontFamily: "var(--font-display)" }}>{g.name}</span>
                  <button
                    type="button"
                    onClick={() => handleStartEditGarden(g)}
                    className="w-8 h-8 rounded-full flex items-center justify-center shrink-0 cursor-pointer active:scale-95 transition-transform"
                    style={{ backgroundColor: "var(--cn-surface)", color: "var(--cn-secondary)" }}
                  >
                    <IcoSua className="w-4 h-4" />
                  </button>
                  <button
                    type="button"
                    onClick={() => handleDeleteGarden(g.id)}
                    className="w-8 h-8 rounded-full flex items-center justify-center shrink-0 cursor-pointer active:scale-95 transition-transform"
                    style={{ backgroundColor: "var(--cn-accent-soft)", color: "var(--cn-accent)" }}
                  >
                    <IcoXoa className="w-4 h-4" />
                  </button>
                </div>
              )}
            </div>
          ))}
          {!(gardenOwners as any[])?.length && (
            <p className="text-[13px] font-medium text-center py-3" style={{ color: "var(--cn-tertiary)" }}>{t("no_gardens_yet")}</p>
          )}
        </div>
      </section>

      <input
        ref={workerAvatarInputRef}
        type="file"
        accept="image/*"
        className="hidden"
        onChange={handleWorkerAvatarFileChange}
      />
      <input
        ref={ownerAvatarInputRef}
        type="file"
        accept="image/*"
        className="hidden"
        onChange={handleOwnerAvatarFileChange}
      />
    </div>

    {/* ── Xác nhận xoá người làm ───────────────────────── */}
    {createPortal(
      <AnimatePresence>
        {pendingDeleteWorker && (() => {
          const recs = getAllRecords().filter((r) => r.workerId === pendingDeleteWorker.id);
          const stats: DeleteEntityStats = {
            recordCount: recs.length,
            dayCount: new Set(recs.map((r) => r.date)).size,
            totalKg: recs.reduce((s, r) => s + (Number(r.totalKg) || 0), 0),
            relatedCount: new Set(recs.map((r) => r.gardenOwnerId)).size,
            relatedLabel: t("del_stat_gardens"),
          };
          return (
            <DeleteEntityConfirmModal
              key={`del-worker-${pendingDeleteWorker.id}`}
              title={t("del_worker_title")}
              itemName={pendingDeleteWorker.name}
              roleLabel={isLamCong ? t("worker_label_lc") : t("worker_label")}
              message={t("confirm_del_worker")}
              cancelLabel={t("del_job_cancel")}
              confirmLabel={t("del_job_confirm")}
              isActiveSelection={workerId === pendingDeleteWorker.id}
              requiresPin={hasPin()}
              stats={stats}
              avatar={<WorkerAvatarIcon size={48} workerId={pendingDeleteWorker.id} />}
              t={t}
              onDismiss={() => setPendingDeleteWorker(null)}
              onConfirm={() => requirePin(confirmDeleteWorker)}
            />
          );
        })()}
      </AnimatePresence>,
      document.body
    )}

    {/* ── Xác nhận xoá chủ vườn ────────────────────────── */}
    {createPortal(
      <AnimatePresence>
        {pendingDeleteGarden && (() => {
          const recs = getAllRecords().filter((r) => r.gardenOwnerId === pendingDeleteGarden.id);
          const stats: DeleteEntityStats = {
            recordCount: recs.length,
            dayCount: new Set(recs.map((r) => r.date)).size,
            totalKg: recs.reduce((s, r) => s + (Number(r.totalKg) || 0), 0),
            relatedCount: new Set(recs.map((r) => r.workerId)).size,
            relatedLabel: t("del_stat_workers"),
          };
          return (
            <DeleteEntityConfirmModal
              key={`del-garden-${pendingDeleteGarden.id}`}
              title={t("del_garden_title")}
              itemName={pendingDeleteGarden.name}
              roleLabel={isLamCong ? t("garden_label_lc") : t("garden_label")}
              message={t("confirm_del_garden")}
              cancelLabel={t("del_job_cancel")}
              confirmLabel={t("del_job_confirm")}
              isActiveSelection={gardenOwnerId === pendingDeleteGarden.id}
              requiresPin={hasPin()}
              stats={stats}
              avatar={<OwnerAvatarIcon size={48} ownerId={pendingDeleteGarden.id} />}
              t={t}
              onDismiss={() => setPendingDeleteGarden(null)}
              onConfirm={() => requirePin(confirmDeleteGarden)}
            />
          );
        })()}
      </AnimatePresence>,
      document.body
    )}

    {/* ── Chọn kiểu tính khoán ──────────────────────────── */}
    {createPortal(
      <AnimatePresence>
        {pendingCalcJobKey && (
          <motion.div
            key="calc-type-modal"
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            transition={{ duration: 0.16 }}
            onClick={() => { setPendingCalcJobKey(null); navigate("/"); }}
            className="fixed inset-0 z-[120] flex items-end justify-center no-print"
            style={{ backgroundColor: "rgba(21, 23, 28, 0.38)", backdropFilter: "blur(4px)", WebkitBackdropFilter: "blur(4px)" }}
          >
            <motion.div
              initial={{ y: "100%" }}
              animate={{ y: 0 }}
              exit={{ y: "100%" }}
              transition={{ type: "spring", damping: 28, stiffness: 320 }}
              onClick={e => e.stopPropagation()}
              className="rounded-t-[30px] w-full max-w-md p-5 space-y-3"
              style={{
                backgroundColor: "var(--cn-surface)",
                boxShadow: "0 -10px 32px rgba(21, 23, 28, 0.12)",
                paddingBottom: "calc(1.5rem + env(safe-area-inset-bottom, 0px))",
              }}
            >
              <div className="w-10 h-1.5 rounded-full mx-auto mb-1" style={{ backgroundColor: "var(--cn-well)" }} />
              <div className="flex justify-between items-center pb-1">
                <h3 className="font-extrabold text-[19px] tracking-[-0.02em]" style={{ color: "var(--cn-ink)", fontFamily: "var(--font-display)" }}>{t("calc_type_dialog_title")}</h3>
                <button
                  type="button"
                  onClick={() => { setPendingCalcJobKey(null); navigate("/"); }}
                  className="w-9 h-9 rounded-full flex items-center justify-center cursor-pointer active:scale-95 transition-transform"
                  style={{ backgroundColor: "var(--cn-well)", color: "var(--cn-secondary)" }}
                >
                  <IcoClose className="w-4 h-4" />
                </button>
              </div>
              <div className="space-y-2">
                {[
                  { key: "ho" as CalcType,           icon: <IcoTinhHo className="w-6 h-6" />,    title: t("calc_type_ho"),    desc: t("calc_type_ho_desc") },
                  { key: "sao_hecta" as CalcType,    icon: <IcoTinhHecta className="w-6 h-6" />, title: t("calc_type_sao"),   desc: t("calc_type_sao_desc") },
                  { key: "kg" as CalcType,           icon: <IcoTinhKg className="w-6 h-6" />,    title: t("calc_type_kg"),    desc: t("calc_type_kg_desc") },
                  { key: "bao" as CalcType,          icon: <IcoTinhBao className="w-6 h-6" />,   title: t("calc_type_bao"),   desc: t("calc_type_bao_desc") },
                  { key: "san_luong_kg" as CalcType, icon: <IcoScale className="w-6 h-6" />,     title: t("calc_type_sl_kg"), desc: t("calc_type_sl_kg_desc") },
                ].map(opt => (
                  <button
                    key={opt.key}
                    type="button"
                    onClick={() => handleSelectCalcType(opt.key)}
                    className="w-full flex items-center gap-3.5 p-3.5 rounded-[22px] text-left active:scale-[0.98] transition-transform cursor-pointer"
                    style={{ backgroundColor: "var(--cn-canvas)" }}
                  >
                    <div className="w-11 h-11 rounded-full flex items-center justify-center shrink-0" style={{ backgroundColor: "var(--cn-surface)", color: "var(--cn-ink)" }}>
                      {opt.icon}
                    </div>
                    <div className="min-w-0">
                      <p className="font-extrabold text-[15px]" style={{ color: "var(--cn-ink)", fontFamily: "var(--font-display)" }}>{opt.title}</p>
                      <p className="text-[12px] font-medium mt-0.5" style={{ color: "var(--cn-secondary)" }}>{opt.desc}</p>
                    </div>
                  </button>
                ))}
              </div>
            </motion.div>
          </motion.div>
        )}
      </AnimatePresence>,
      document.body
    )}

    {/* ── Xác nhận xoá công việc ────────────────────────── */}
    {createPortal(
      <AnimatePresence>
        {pendingDeleteJob && (
          <motion.div
            key="del-job-modal"
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            transition={{ duration: 0.16 }}
            onClick={() => setPendingDeleteJob(null)}
            className="fixed inset-0 z-[120] flex items-center justify-center p-6 no-print"
            style={{ backgroundColor: "rgba(21, 23, 28, 0.38)", backdropFilter: "blur(4px)", WebkitBackdropFilter: "blur(4px)" }}
          >
            <motion.div
              initial={{ opacity: 0, scale: 0.92, y: 14 }}
              animate={{ opacity: 1, scale: 1, y: 0 }}
              exit={{ opacity: 0, scale: 0.92, y: 14 }}
              transition={{ type: "spring", damping: 28, stiffness: 320 }}
              onClick={e => e.stopPropagation()}
              className="rounded-[30px] p-6 w-full max-w-sm"
              style={{ backgroundColor: "var(--cn-surface)", boxShadow: "var(--cn-dock-shadow)" }}
            >
              <div className="flex flex-col items-center text-center gap-3 mb-6">
                <div className="w-16 h-16 rounded-full flex items-center justify-center" style={{ backgroundColor: "var(--cn-accent-soft)", color: "var(--cn-accent)" }}>
                  <IcoXoa className="w-8 h-8" />
                </div>
                <h3 className="font-extrabold text-[20px] leading-tight tracking-[-0.02em]" style={{ color: "var(--cn-ink)", fontFamily: "var(--font-display)" }}>{t("del_job_title")}</h3>
                <span className="inline-flex items-center px-3.5 py-1 rounded-full text-[13.5px] font-extrabold max-w-full truncate" style={{ backgroundColor: "var(--cn-canvas)", color: "var(--cn-ink)", fontFamily: "var(--font-display)" }}>
                  {pendingDeleteJob.label}
                </span>
                <p className="text-[13.5px] leading-relaxed" style={{ color: "var(--cn-secondary)" }}>
                  {t("del_job_msg")}
                </p>
              </div>
              <div className="flex gap-2.5">
                <button
                  type="button"
                  onClick={() => setPendingDeleteJob(null)}
                  className="flex-1 py-3.5 rounded-full font-bold text-[14.5px] active:scale-95 transition-transform cursor-pointer"
                  style={{ backgroundColor: "var(--cn-well)", color: "var(--cn-ink)", fontFamily: "var(--font-display)" }}
                >
                  {t("del_job_cancel")}
                </button>
                <button
                  type="button"
                  onClick={() => requirePin(confirmDeleteCustomJob)}
                  className="flex-1 py-3.5 rounded-full font-extrabold text-[14.5px] text-white active:scale-95 transition-transform cursor-pointer"
                  style={{ backgroundColor: "var(--cn-accent)", fontFamily: "var(--font-display)" }}
                >
                  {t("del_job_confirm")}
                </button>
              </div>
            </motion.div>
          </motion.div>
        )}
      </AnimatePresence>,
      document.body
    )}

    {/* ── PIN Verify Dialog ────────────────────────────── */}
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
    </>
  );
}
