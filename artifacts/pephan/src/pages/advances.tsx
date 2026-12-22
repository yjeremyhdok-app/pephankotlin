import { useState, useEffect, useRef, useCallback, useId } from "react";
import PinDialog from "@/components/PinDialog";
import { hasPin } from "@/lib/pin";
import { Plus, Trash2, X, Pencil } from "lucide-react";
import { IcoNguoi, IcoPrint, IcoWallet, IcoCart, IcoAlertCircle, IcoPlus, IcoCheck, IcoPaidBadge } from "@/components/icons/AppIcons";
import { IconKhoan, IconThemChu } from "@/components/icons";
import { motion, AnimatePresence } from "framer-motion";
import { cn } from "@/lib/utils";
import { useAppState } from "@/hooks/use-app-state";
import { useT } from "@/hooks/use-language";
import { useUITheme } from "@/hooks/use-ui-theme";
import { CN } from "@/theme/cornerNook";
import { useWorkerAvatar, useOwnerAvatar } from "@/lib/avatars";
import { openPrintPreview } from "@/lib/print-helper";

function WorkerFabIcon({ size = 20, onDark = false, workerId }: { size?: number; onDark?: boolean; workerId?: number | null }) {
  const src = useWorkerAvatar(workerId);
  const iconSize = Math.max(10, Math.round(size * 0.58));
  if (src) {
    return (
      <span
        className="rounded-full overflow-hidden inline-flex items-center justify-center shrink-0"
        style={{
          width: size,
          height: size,
          backgroundColor: onDark ? CN.surface : CN.ink,
          boxShadow: onDark ? `0 0 0 1px ${CN.surface}` : `0 0 0 1px ${CN.hairline}`,
        }}
      >
        <img src={src} alt="" className="w-full h-full object-cover" draggable={false} />
      </span>
    );
  }
  return (
    <span
      className="rounded-full inline-flex items-center justify-center shrink-0"
      style={{
        width: size,
        height: size,
        backgroundColor: onDark ? CN.surface : CN.ink,
        color: onDark ? CN.ink : CN.inkInverse,
      }}
    >
      <svg width={iconSize} height={iconSize} viewBox="0 0 24 24" fill="none">
        <circle cx="12" cy="8" r="4.5" fill="currentColor" />
        <path d="M4.5 20.5C4.5 16.63 7.86 13.5 12 13.5C16.14 13.5 19.5 16.63 19.5 20.5" fill="currentColor" />
      </svg>
    </span>
  );
}

function OwnerFabIcon({ size = 20, onDark = false, ownerId }: { size?: number; onDark?: boolean; ownerId?: number | null }) {
  const src = useOwnerAvatar(ownerId);
  const iconSize = Math.max(10, Math.round(size * 0.58));
  if (src) {
    return (
      <span
        className="rounded-full overflow-hidden inline-flex items-center justify-center shrink-0"
        style={{
          width: size,
          height: size,
          backgroundColor: onDark ? CN.surface : CN.well,
          boxShadow: `0 0 0 1px ${onDark ? CN.surface : CN.accentSoft}`,
        }}
      >
        <img src={src} alt="" className="w-full h-full object-cover" draggable={false} />
      </span>
    );
  }
  return (
    <span
      className="rounded-full inline-flex items-center justify-center shrink-0"
      style={{
        width: size,
        height: size,
        backgroundColor: onDark ? CN.surface : CN.well,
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

function SharedFabIcon({ size = 40, variant = "solid" }: { size?: number; variant?: "solid" | "soft" }) {
  const uid = useId().replace(/:/g, "");
  const maskId = `shared-fab-mask-${uid}`;
  const iconSize = Math.max(15, Math.round(size * 0.58));
  const isSolid = variant === "solid";
  return (
    <span
      className="rounded-full inline-flex items-center justify-center shrink-0"
      style={{
        width: size,
        height: size,
        backgroundColor: isSolid ? CN.accent : CN.accentSoft,
        color: isSolid ? "#FFFFFF" : CN.accent,
      }}
    >
      <svg width={iconSize} height={iconSize} viewBox="0 0 24 24" fill="none">
        <defs>
          <mask id={maskId}>
            <rect x="0" y="0" width="24" height="24" fill="white" />
            <circle cx="9.2" cy="8.6" r="4.5" fill="black" />
            <path d="M1.4 20.8C1.4 16.05 4.89 12.2 9.2 12.2C13.51 12.2 17 16.05 17 20.8Z" fill="black" />
          </mask>
        </defs>
        <g mask={`url(#${maskId})`} fill="currentColor" fillOpacity={isSolid ? 0.65 : 0.52}>
          <circle cx="16" cy="9.4" r="3.4" />
          <path d="M10.8 19.8C10.8 16.76 13.13 14.3 16 14.3C18.87 14.3 21.2 16.76 21.2 19.8Z" />
        </g>
        <g fill="currentColor">
          <circle cx="9.2" cy="8.6" r="3.6" />
          <path d="M2.6 19.8C2.6 16.15 5.56 13.2 9.2 13.2C12.84 13.2 15.8 16.15 15.8 19.8Z" />
        </g>
      </svg>
    </span>
  );
}
// @ts-ignore
import { useGetWorkers, useGetGardenOwners } from "@/lib/local-api-hooks";
import {
  DEFAULT_WORKER_HEADCOUNT,
  computeAdvanceShare,
  getWorkerHeadcount,
  loadWorkerHeadcounts,
  saveWorkerHeadcounts,
} from "@/lib/advance-share";

const CUSTOM_JOBS_KEY = "pephan_custom_hai_khoans";
function getCustomJobList(): { key: string; label: string }[] {
  try { return JSON.parse(localStorage.getItem(CUSTOM_JOBS_KEY) || "[]"); }
  catch { return []; }
}
function getCustomJobLabel(key: string): string {
  return getCustomJobList().find(j => j.key === key)?.label ?? key;
}

function shortMoney(amount: number): string {
  const k = Math.round((amount / 1000) * 10) / 10;
  return k.toLocaleString("vi-VN", { maximumFractionDigits: 1 }) + "k";
}

function fullMoney(amount: number): string {
  return amount.toLocaleString("vi-VN") + "k";
}

type AdvanceItem = {
  id: string;
  name: string;
  quantity: string | number;
  price: number;
  date: string;
  sharedWorkerIds?: number[];
  sharedWorkerCounts?: Record<number, number>;
  paid?: boolean;
  paidAt?: string;
};

type AdvanceEntry = {
  item: AdvanceItem;
  ownerId: number;
  workerId: number;
  isShared: boolean;
  participantIds: number[];
};

function buildKey(ownerId: number | null, workerId: number | null) {
  return `pephan_advances_${ownerId ?? 0}_${workerId ?? 0}`;
}

function loadItems(key: string): AdvanceItem[] {
  try {
    const saved = localStorage.getItem(key);
    return saved ? JSON.parse(saved) : [];
  } catch { return []; }
}

function saveItems(key: string, items: AdvanceItem[]) {
  localStorage.setItem(key, JSON.stringify(items));
}

function loadAllAdvanceEntries(): AdvanceEntry[] {
  const individualEntries: AdvanceEntry[] = [];
  const sharedMap = new Map<string, AdvanceEntry>();
  const prefix = "pephan_advances_";
  const regex = /^pephan_advances_(\d+)_(\d+)$/;

  for (let idx = 0; idx < localStorage.length; idx++) {
    const key = localStorage.key(idx);
    if (!key || !key.startsWith(prefix)) continue;
    const match = key.match(regex);
    if (!match) continue;
    const ownerId = Number(match[1]);
    const wId = Number(match[2]);
    if (!Number.isFinite(ownerId) || !Number.isFinite(wId) || ownerId === 0 || wId === 0) continue;

    const list = loadItems(key);
    for (const item of list) {
      const sharedIds = Array.isArray(item.sharedWorkerIds)
        ? Array.from(new Set(item.sharedWorkerIds.map(Number).filter(n => Number.isFinite(n) && n > 0)))
        : [];
      if (sharedIds.length > 1) {
        const dedupeKey = `${ownerId}:${item.id}`;
        if (!sharedMap.has(dedupeKey)) {
          sharedMap.set(dedupeKey, {
            item: { ...item, sharedWorkerIds: sharedIds },
            ownerId,
            workerId: sharedIds[0],
            isShared: true,
            participantIds: sharedIds,
          });
        } else {
          const existing = sharedMap.get(dedupeKey)!;
          const merged = Array.from(new Set([...existing.participantIds, ...sharedIds, wId]));
          existing.participantIds = merged;
          existing.item.sharedWorkerIds = merged;
        }
      } else {
        individualEntries.push({
          item,
          ownerId,
          workerId: wId,
          isShared: false,
          participantIds: [wId],
        });
      }
    }
  }

  const sortNewest = (a: AdvanceEntry, b: AdvanceEntry) => {
    const na = Number(a.item.id);
    const nb = Number(b.item.id);
    if (Number.isFinite(na) && Number.isFinite(nb) && na !== nb) return nb - na;
    return String(b.item.id).localeCompare(String(a.item.id));
  };

  individualEntries.sort(sortNewest);
  const sharedEntries = Array.from(sharedMap.values()).sort(sortNewest);
  return [...individualEntries, ...sharedEntries];
}

export default function AdvancesPage() {
  const { gardenOwnerId, setGardenOwnerId, workerId, setWorkerId, jobType } = useAppState();
  const { data: workers, isFetched: workersFetched } = useGetWorkers();
  const { data: gardenOwners, isFetched: gardensFetched } = useGetGardenOwners();
  const t = useT();
  const { preset } = useUITheme();

  const [allEntries, setAllEntries] = useState<AdvanceEntry[]>(() => loadAllAdvanceEntries());
  const [editingEntry, setEditingEntry] = useState<AdvanceEntry | null>(null);
  const [editOwnerId, setEditOwnerId] = useState<number | null>(null);
  const [editName, setEditName] = useState("");
  const [editQuantity, setEditQuantity] = useState("");
  const [editPrice, setEditPrice] = useState("");
  const [editError, setEditError] = useState("");
  const [isWorkerSheetOpen, setIsWorkerSheetOpen] = useState(false);
  const [isGardenSheetOpen, setIsGardenSheetOpen] = useState(false);
  const [validationMsg, setValidationMsg] = useState<string | null>(null);
  const [showAddDialog, setShowAddDialog] = useState(false);
  const [addName, setAddName] = useState("");
  const [addQuantity, setAddQuantity] = useState("");
  const [addPrice, setAddPrice] = useState("");
  const [addError, setAddError] = useState("");
  const [addOwnerId, setAddOwnerId] = useState<number | null>(gardenOwnerId);
  const [addSharedWorkerIds, setAddSharedWorkerIds] = useState<number[]>([]);
  const [editSharedWorkerIds, setEditSharedWorkerIds] = useState<number[]>([]);
  const [workerHeadcounts, setWorkerHeadcounts] = useState<Record<number, number>>(() => loadWorkerHeadcounts());
  const [addSharedCounts, setAddSharedCounts] = useState<Record<number, number>>({});
  const [editSharedCounts, setEditSharedCounts] = useState<Record<number, number>>({});
  const [headcountSheet, setHeadcountSheet] = useState<{ mode: "add" | "edit"; workerId: number; workerName: string } | null>(null);
  const [confirmPaidEntry, setConfirmPaidEntry] = useState<AdvanceEntry | null>(null);
  const longPressTimerRef = useRef<ReturnType<typeof setTimeout> | null>(null);
  const longPressFiredRef = useRef(false);

  const clearLongPress = useCallback(() => {
    if (longPressTimerRef.current) {
      clearTimeout(longPressTimerRef.current);
      longPressTimerRef.current = null;
    }
  }, []);

  const startLongPress = useCallback((mode: "add" | "edit", w: { id: number; name: string }) => {
    clearLongPress();
    longPressFiredRef.current = false;
    longPressTimerRef.current = setTimeout(() => {
      longPressFiredRef.current = true;
      setHeadcountSheet({ mode, workerId: w.id, workerName: w.name });
    }, 450);
  }, [clearLongPress]);

  useEffect(() => () => clearLongPress(), [clearLongPress]);

  const getDialogWorkerCount = (mode: "add" | "edit", wid: number) => {
    const localMap = mode === "add" ? addSharedCounts : editSharedCounts;
    if (localMap[wid] !== undefined) return getWorkerHeadcount(localMap, wid);
    return getWorkerHeadcount(workerHeadcounts, wid);
  };

  const selectHeadcount = (n: number) => {
    if (!headcountSheet) return;
    const { mode, workerId: targetWid } = headcountSheet;
    const nextGlobal = { ...workerHeadcounts, [targetWid]: n };
    setWorkerHeadcounts(nextGlobal);
    saveWorkerHeadcounts(nextGlobal);
    if (mode === "add") {
      setAddSharedCounts(prev => ({ ...prev, [targetWid]: n }));
    } else {
      setEditSharedCounts(prev => ({ ...prev, [targetWid]: n }));
    }
    setHeadcountSheet(null);
  };

  const showValidation = (msg: string) => {
    setValidationMsg(msg);
    setTimeout(() => setValidationMsg(null), 2500);
  };

  const activeWorker = (workers as any[])?.find((w: any) => w.id === workerId);
  const activeGarden = (gardenOwners as any[])?.find((g: any) => g.id === gardenOwnerId);

  const getWorkerName = useCallback((id: number) => {
    return (workers as any[])?.find((w: any) => w.id === id)?.name || `#${id}`;
  }, [workers]);

  const getOwnerName = useCallback((id: number) => {
    return (gardenOwners as any[])?.find((g: any) => g.id === id)?.name || `#${id}`;
  }, [gardenOwners]);

  const refreshEntries = useCallback(() => {
    setAllEntries(loadAllAdvanceEntries());
  }, []);

  useEffect(() => {
    refreshEntries();
  }, [refreshEntries, workersFetched, gardensFetched]);

  const handleAdd = () => {
    if (!workersFetched || !gardensFetched) { showValidation(t("val_loading")); return; }
    const targetOwnerId = addOwnerId ?? gardenOwnerId;
    const targetOwner = (gardenOwners as any[])?.find((g: any) => g.id === targetOwnerId);
    if (!targetOwnerId || !targetOwner) { setAddError(t("val_need_garden")); return; }
    const saveTargets = addSharedWorkerIds.length > 0 ? addSharedWorkerIds : (workerId ? [workerId] : []);
    if (saveTargets.length === 0) { setAddError(t("val_need_worker_lc")); return; }
    if (!addName.trim()) { setAddError(t("adv_err_name")); return; }
    if (!addPrice || isNaN(+addPrice) || +addPrice <= 0) { setAddError(t("adv_err_price")); return; }
    setAddError("");

    const uniqueTargets = Array.from(new Set(saveTargets));
    const shareWorkers = uniqueTargets.length > 1 ? uniqueTargets : undefined;
    const shareCounts = shareWorkers
      ? Object.fromEntries(shareWorkers.map(id => [id, getDialogWorkerCount("add", id)]))
      : undefined;
    const newItem: AdvanceItem = {
      id: Date.now().toString(),
      name: addName.trim(),
      quantity: addQuantity.trim() || "",
      price: Math.round(+addPrice * 1000),
      date: new Date().toLocaleDateString("vi-VN"),
      sharedWorkerIds: shareWorkers,
      sharedWorkerCounts: shareCounts,
    };

    for (const wid of uniqueTargets) {
      const key = buildKey(targetOwnerId, wid);
      const existing = loadItems(key);
      saveItems(key, [newItem, ...existing]);
    }
    const nextViewWorkerId = workerId && uniqueTargets.includes(workerId) ? workerId : uniqueTargets[0];
    if (targetOwnerId !== gardenOwnerId) setGardenOwnerId(targetOwnerId);
    if (nextViewWorkerId !== workerId) setWorkerId(nextViewWorkerId);
    refreshEntries();
    setAddName("");
    setAddQuantity("");
    setAddPrice("");
    setShowAddDialog(false);
  };

  const [showPinVerify, setShowPinVerify] = useState(false);
  const pendingPinAction = useRef<(() => void) | null>(null);
  const requirePin = useCallback((action: () => void) => {
    if (hasPin()) { pendingPinAction.current = action; setShowPinVerify(true); }
    else { action(); }
  }, []);

  const doDelete = (entry: AdvanceEntry) => {
    const targetIds = Array.from(new Set([...entry.participantIds, entry.workerId]));
    for (const wid of targetIds) {
      const key = buildKey(entry.ownerId, wid);
      const existing = loadItems(key);
      const updated = existing.filter(i => i.id !== entry.item.id);
      saveItems(key, updated);
    }
    refreshEntries();
  };

  const handleDelete = (entry: AdvanceEntry) => requirePin(() => doDelete(entry));

  const applyTogglePaid = (entry: AdvanceEntry) => {
    const nextPaid = !entry.item.paid;
    const paidAt = nextPaid ? new Date().toLocaleDateString("vi-VN") : undefined;
    const targetIds = Array.from(new Set([...entry.participantIds, entry.workerId]));
    for (const wid of targetIds) {
      const key = buildKey(entry.ownerId, wid);
      const existing = loadItems(key);
      const updated = existing.map(i =>
        i.id === entry.item.id ? { ...i, paid: nextPaid, paidAt } : i
      );
      saveItems(key, updated);
    }
    window.dispatchEvent(new CustomEvent("pephan:advances-changed"));
    refreshEntries();
    setConfirmPaidEntry(null);
  };

  const openEdit = (entry: AdvanceEntry) => {
    setEditingEntry(entry);
    setEditOwnerId(entry.ownerId);
    setEditName(entry.item.name);
    setEditQuantity(entry.item.quantity ? String(entry.item.quantity) : "");
    setEditPrice((entry.item.price / 1000).toString());
    setEditError("");
    setEditSharedWorkerIds(entry.participantIds.length > 0 ? [...entry.participantIds] : [entry.workerId]);
    setEditSharedCounts(entry.item.sharedWorkerCounts ? { ...entry.item.sharedWorkerCounts } : {});
  };

  const handleEditSave = () => {
    if (!editName.trim()) { setEditError(t("adv_err_edit_name")); return; }
    if (!editPrice || isNaN(+editPrice) || +editPrice <= 0) { setEditError(t("adv_err_edit_price")); return; }
    if (!editingEntry) return;

    const targetOwnerId = editOwnerId ?? editingEntry.ownerId;
    const uniqueNewTargets = Array.from(
      new Set(editSharedWorkerIds.length > 0 ? editSharedWorkerIds : [editingEntry.workerId])
    );
    const newShared = uniqueNewTargets.length > 1 ? uniqueNewTargets : undefined;
    const newCounts = newShared
      ? Object.fromEntries(newShared.map(id => [id, getDialogWorkerCount("edit", id)]))
      : undefined;
    const updatedItem: AdvanceItem = {
      ...editingEntry.item,
      name: editName.trim(),
      quantity: editQuantity.trim() || "",
      price: Math.round(+editPrice * 1000),
      sharedWorkerIds: newShared,
      sharedWorkerCounts: newCounts,
    };

    const oldTargets = Array.from(new Set([...editingEntry.participantIds, editingEntry.workerId]));
    // Remove from old owner/workers that are no longer part of this entry
    for (const wid of oldTargets) {
      if (targetOwnerId !== editingEntry.ownerId || !uniqueNewTargets.includes(wid)) {
        const oldKey = buildKey(editingEntry.ownerId, wid);
        const existing = loadItems(oldKey);
        saveItems(oldKey, existing.filter(x => x.id !== updatedItem.id));
      }
    }
    // Upsert into new owner/workers
    for (const wid of uniqueNewTargets) {
      const key = buildKey(targetOwnerId, wid);
      const existing = loadItems(key);
      const has = existing.find(x => x.id === updatedItem.id);
      const nextList = has
        ? existing.map(x => x.id === updatedItem.id ? updatedItem : x)
        : [updatedItem, ...existing];
      saveItems(key, nextList);
    }

    refreshEntries();
    setEditingEntry(null);
  };

  const individualEntries = allEntries.filter(e => !e.isShared);
  const sharedEntries = allEntries.filter(e => e.isShared);
  const distinctOwnerIds = Array.from(new Set(allEntries.map(e => e.ownerId)));
  const showOwnerTag = distinctOwnerIds.length > 1;

  // Build worker list preserving configured order + any orphaned IDs from storage
  const allWorkerIds: number[] = Array.from(new Set([
    ...((workers as any[])?.map((w: any) => Number(w.id)) ?? []),
    ...individualEntries.map(e => e.workerId),
    ...sharedEntries.flatMap(e => e.participantIds),
  ]));

  const workerSummaries = allWorkerIds.map(wid => {
    const entries = individualEntries.filter(e => e.workerId === wid);
    const unpaidEntries = entries.filter(e => !e.item.paid);
    const paidCount = entries.length - unpaidEntries.length;
    const individualTotal = unpaidEntries.reduce((sum, e) => sum + e.item.price, 0);
    const sharedCount = sharedEntries.filter(e => !e.item.paid && e.participantIds.includes(wid)).length;
    const sharedShareTotal = sharedEntries.reduce((sum, e) => {
      if (e.item.paid || !e.participantIds.includes(wid)) return sum;
      return sum + computeAdvanceShare(e.item, wid).shareAmt;
    }, 0);
    return {
      id: wid,
      name: getWorkerName(wid),
      entries,
      individualCount: entries.length,
      unpaidCount: unpaidEntries.length,
      paidCount,
      individualTotal,
      sharedCount,
      sharedShareTotal,
    };
  });

  const workerGroupsWithItems = workerSummaries.filter(g => g.individualCount > 0);
  const sharedCount = sharedEntries.length;
  const sharedPaidCount = sharedEntries.filter(e => e.item.paid).length;
  const sharedUnpaidCount = sharedCount - sharedPaidCount;
  const sharedTotal = sharedEntries.filter(e => !e.item.paid).reduce((sum, e) => sum + e.item.price, 0);
  const grandTotalAll = allEntries.filter(e => !e.item.paid).reduce((sum, e) => sum + e.item.price, 0);
  const totalPaidCount = allEntries.filter(e => e.item.paid).length;
  const totalItemCount = allEntries.length;

  const getSharedMeta = (item: AdvanceItem, participantIds: number[]) => {
    const firstShare = computeAdvanceShare(item, participantIds[0] ?? null);
    const totalPeople = firstShare.totalParts;
    const parts = participantIds.map(id => {
      const share = computeAdvanceShare(item, id);
      return {
        id,
        name: getWorkerName(id),
        count: share.workerParts,
        hasWeights: share.hasWeights,
        shareAmt: share.shareAmt,
      };
    });
    return { totalPeople, hasWeights: firstShare.hasWeights, parts };
  };

  const handlePrint = () => {
    if (totalItemCount === 0) return;
    const now = new Date();
    const dateStr = now.toLocaleDateString("vi-VN", { weekday: "long", year: "numeric", month: "long", day: "numeric" });
    const timeStr = now.toLocaleTimeString("vi-VN", { hour: "2-digit", minute: "2-digit" });

    const renderSection = (title: string, subtitle: string, entries: AdvanceEntry[], isSharedSection: boolean) => {
      const sectionTotal = entries.filter(e => !e.item.paid).reduce((s, e) => s + e.item.price, 0);
      const rows = entries.map((entry, idx) => {
        const isPaid = Boolean(entry.item.paid);
        const metaHtml = isSharedSection
          ? (() => {
              const meta = getSharedMeta(entry.item, entry.participantIds);
              const detail = meta.parts
                .map(p => `${p.name}${meta.hasWeights ? ` (${p.count})` : ""}: ${shortMoney(p.shareAmt)}`)
                .join(" · ");
              return `<div style="font-size:10.5px;color:#7c3aed;font-weight:600;margin-top:2px">Ứng chung · ${meta.totalPeople} người — ${detail}</div>`;
            })()
          : "";
        const paidTag = isPaid ? ` <span style="font-size:10px;color:#15803d;font-weight:700">[Đã trả${entry.item.paidAt ? ` ${entry.item.paidAt}` : ""}]</span>` : "";
        return `
      <tr style="${isPaid ? "opacity:0.55;" : ""}">
        <td style="text-align:center;padding:7px 6px;border-bottom:1px solid #f0f0f0;vertical-align:top;">${idx + 1}</td>
        <td style="padding:7px 6px;border-bottom:1px solid #f0f0f0;font-weight:600;">${entry.item.name}${showOwnerTag ? ` <span style="font-size:10px;color:#6b7280;font-weight:500">(${getOwnerName(entry.ownerId)})</span>` : ""}${paidTag}${metaHtml}</td>
        <td style="text-align:center;padding:7px 6px;border-bottom:1px solid #f0f0f0;vertical-align:top;">${entry.item.quantity}</td>
        <td style="text-align:right;padding:7px 6px;border-bottom:1px solid #f0f0f0;color:${isPaid ? "#6b7280" : "#e11d48"};font-weight:700;vertical-align:top;${isPaid ? "text-decoration:line-through;" : ""}">${fullMoney(entry.item.price)}</td>
        <td style="text-align:center;padding:7px 6px;border-bottom:1px solid #f0f0f0;color:#9ca3af;font-size:11px;vertical-align:top;">${entry.item.date}</td>
      </tr>
    `;
      }).join("");

      return `
        <div style="margin-top:14px;">
          <div style="display:flex;justify-content:space-between;align-items:baseline;margin-bottom:6px;padding:0 2px;">
            <strong style="font-size:14px;color:${isSharedSection ? "#c2410c" : "#111"};">${title}</strong>
            <span style="font-size:12px;color:#6b7280;font-weight:600;">${subtitle} · ${fullMoney(sectionTotal)}</span>
          </div>
          <table>
            <thead>
              <tr>
                <th style="width:28px">#</th>
                <th>Tên hàng / Khoản chi</th>
                <th style="width:36px">SL</th>
                <th style="width:82px;text-align:right">Tiền</th>
                <th style="width:72px;text-align:center">Ngày</th>
              </tr>
            </thead>
            <tbody>${rows}</tbody>
          </table>
        </div>
      `;
    };

    const sectionsHtml = [
      ...workerGroupsWithItems.map(g => renderSection(g.name, `${g.individualCount} khoản`, g.entries, false)),
      ...(sharedCount > 0 ? [renderSection("Ứng chung", `${sharedCount} khoản`, sharedEntries, true)] : []),
    ].join("");

    const summaryRowsHtml = [
      ...workerSummaries.map(g => `
        <div class="info-row">
          <span class="info-label">${g.name} (${g.individualCount} khoản riêng)</span>
          <span class="info-val">${fullMoney(g.individualTotal)}${g.sharedShareTotal > 0 ? ` <span style="color:#7c3aed;font-size:11px">(+${shortMoney(g.sharedShareTotal)} chung)</span>` : ""}</span>
        </div>
      `),
      `<div class="info-row">
        <span class="info-label">Ứng chung (${sharedCount} khoản)</span>
        <span class="info-val" style="color:#c2410c">${fullMoney(sharedTotal)}</span>
      </div>`,
    ].join("");

    const html = `<!DOCTYPE html>
<html lang="vi">
<head>
  <meta charset="UTF-8"/>
  <meta name="viewport" content="width=device-width,initial-scale=1"/>
  <title>Phiếu ứng tiền</title>
  <style>
    * { box-sizing: border-box; margin: 0; padding: 0; }
    body { font-family: 'Segoe UI', Arial, sans-serif; background: #fff; color: #111; }
    .page { max-width: 420px; margin: 0 auto; padding: 24px 20px 32px; }
    .logo { font-size: 22px; font-weight: 900; letter-spacing: 2px; color: #15171C; text-align: center; }
    .logo-dot { display: inline-block; width: 6px; height: 6px; border-radius: 999px; background: #FF5533; margin-left: 2px; vertical-align: baseline; }
    .title { text-align: center; font-size: 18px; font-weight: 800; letter-spacing: 1px; margin: 6px 0 2px; color: #111; }
    .subtitle { text-align: center; font-size: 11px; color: #6b7280; margin-bottom: 14px; }
    .divider { border: none; border-top: 2px dashed #d1d5db; margin: 12px 0; }
    .info-row { display: flex; justify-content: space-between; font-size: 13px; padding: 3px 0; }
    .info-label { color: #6b7280; font-weight: 500; }
    .info-val { font-weight: 700; color: #111; max-width: 60%; text-align: right; }
    table { width: 100%; border-collapse: collapse; margin-top: 10px; font-size: 13px; }
    thead tr { background: #f9fafb; }
    thead th { padding: 8px 6px; text-align: left; font-size: 11px; color: #6b7280; font-weight: 700; letter-spacing: 0.5px; border-bottom: 2px solid #e5e7eb; }
    thead th:nth-child(1), thead th:nth-child(3) { text-align: center; }
    thead th:nth-child(4) { text-align: right; }
    .total-row { background: #fff7ed; }
    .total-row td { padding: 10px 6px; font-size: 15px; font-weight: 800; }
    .total-label { color: #111; }
    .total-val { text-align: right; color: #e11d48; font-size: 18px; }
    .footer { text-align: center; font-size: 10px; color: #d1d5db; margin-top: 24px; }
    @media print {
      body { -webkit-print-color-adjust: exact; print-color-adjust: exact; }
      .page { padding: 12px 14px 20px; }
    }
  </style>
</head>
<body>
  <div class="page">
    <div class="logo">PEPHAN<span class="logo-dot"></span></div>
    <div class="title">PHIẾU ỨNG TIỀN / MUA SẮM</div>
    <div class="subtitle">In lúc ${timeStr} — ${dateStr}</div>
    <hr class="divider"/>
    ${summaryRowsHtml}
    <div class="info-row" style="margin-top:4px;padding-top:6px;border-top:1px solid #e5e7eb;">
      <span class="info-label" style="color:#111;font-weight:700;">Tổng cộng (${totalItemCount} khoản)</span>
      <span class="info-val" style="color:#e11d48;font-size:15px;">${fullMoney(grandTotalAll)}</span>
    </div>
    <hr class="divider"/>
    ${sectionsHtml}
    <div class="footer">Tạo bởi PEPHAN · pephan.app</div>
  </div>
</body>
</html>`;

    openPrintPreview(html, "Phiếu ứng tiền");
  };

  return (
    <div className="px-5 pt-2 pb-28 space-y-[18px] md:max-w-2xl md:mx-auto">
      <AnimatePresence>
        {validationMsg && (
          <motion.div
            key="val-toast"
            initial={{ opacity: 0, y: 20 }}
            animate={{ opacity: 1, y: 0 }}
            exit={{ opacity: 0, y: 20 }}
            className="fixed left-1/2 -translate-x-1/2 z-[9990] max-w-[92vw] px-5 py-2.5 rounded-full text-[13.5px] font-bold flex items-center gap-2 text-center pointer-events-none text-white"
            style={{ bottom: "calc(max(14px, var(--safe-bottom, 0px)) + 142px)", backgroundColor: CN.accent, boxShadow: CN.dockShadow, fontFamily: CN.fontRounded }}
          >
            <IcoAlertCircle className="w-4 h-4 shrink-0" />
            {validationMsg}
          </motion.div>
        )}
      </AnimatePresence>

      {/* Corner Nook Title Block */}
      <div className="flex items-end justify-between gap-3 pt-1">
        <div className="min-w-0">
          <p
            className="text-[13.5px] font-bold leading-tight mb-0.5 truncate"
            style={{ color: CN.secondary, fontFamily: CN.fontRounded }}
          >
            {jobType && jobType !== "hai_ca_phe" && jobType !== "hai_tieu" && jobType !== "lam_cong"
              ? `${t("badge_lam_khoan")} · ${getCustomJobLabel(jobType)}`
              : t("adv_total_label")}
          </p>
          <h2
            className="text-[32px] font-extrabold leading-[1.05] tracking-[-0.025em] truncate"
            style={{ color: CN.ink, fontFamily: CN.fontRounded }}
          >
            {t("adv_page_title")}
          </h2>
        </div>
        {totalItemCount > 0 && (
          <button
            onClick={handlePrint}
            className="h-11 px-4 rounded-full flex items-center gap-1.5 font-bold text-[13.5px] transition-transform active:scale-[0.96] shrink-0"
            style={{ backgroundColor: CN.surface, color: CN.ink, fontFamily: CN.fontRounded }}
          >
            <IcoPrint className="w-4 h-4" />
            {t("adv_print_btn")}
          </button>
        )}
      </div>

      {/* Summary Cards: per worker + shared advances */}
      {(workerSummaries.length > 0 || sharedCount > 0) && (
        <div className="grid grid-cols-2 gap-2.5">
          {workerSummaries.map(g => (
            <div
              key={g.id}
              className="rounded-[24px] p-3.5 flex flex-col justify-between gap-2 min-w-0"
              style={{ backgroundColor: CN.surface }}
            >
              <div className="flex items-center gap-2 min-w-0">
                <WorkerFabIcon size={28} workerId={g.id} />
                <span
                  className="text-[14px] font-extrabold truncate"
                  style={{ color: CN.ink, fontFamily: CN.fontRounded }}
                >
                  {g.name}
                </span>
              </div>
              <div>
                <p
                  className="text-[22px] font-extrabold leading-none tabular-nums"
                  style={{ color: CN.ink, fontFamily: CN.fontRounded }}
                >
                  {shortMoney(g.individualTotal)}
                </p>
                <p className="text-[12px] font-semibold mt-1" style={{ color: CN.secondary }}>
                  {g.unpaidCount} {t("adv_items_count")}
                  {g.paidCount > 0 ? ` · ${g.paidCount} ${t("adv_paid_count_label")}` : ""}
                </p>
                {g.sharedCount > 0 && (
                  <p className="text-[11px] font-bold mt-0.5 tabular-nums" style={{ color: CN.accent }}>
                    {t("adv_shared_badge")}: {g.sharedCount} {t("advances_count")}
                  </p>
                )}
              </div>
            </div>
          ))}

          <div
            className="col-span-2 rounded-[26px] p-4 flex items-center justify-between gap-3"
            style={{ backgroundColor: CN.cardInkBg, color: CN.cardInkFg }}
          >
            <div className="flex items-center gap-3 min-w-0">
              <SharedFabIcon size={44} variant="solid" />
              <div className="min-w-0">
                <p
                  className="text-[15px] font-extrabold leading-tight truncate"
                  style={{ fontFamily: CN.fontRounded }}
                >
                  {t("adv_shared_title")}
                </p>
                <p className="text-[12.5px] font-medium mt-0.5" style={{ color: CN.cardInkMuted }}>
                  {sharedUnpaidCount} {t("adv_items_count")}
                  {sharedPaidCount > 0 ? ` · ${sharedPaidCount} ${t("adv_paid_count_label")}` : ""}
                  {totalItemCount > 0 ? ` · ${t("tong_label")}: ${shortMoney(grandTotalAll)}` : ""}
                  {totalPaidCount > 0 && sharedPaidCount === 0 ? ` (${totalPaidCount} ${t("adv_paid_count_label")})` : ""}
                </p>
              </div>
            </div>
            <p
              className="text-[26px] font-extrabold leading-none tabular-nums shrink-0"
              style={{ fontFamily: CN.fontRounded }}
            >
              {shortMoney(sharedTotal)}
            </p>
          </div>
        </div>
      )}

      {/* Add prompt row (Corner Nook Prompt Card style) */}
      <div
        className="rounded-[28px] p-3 flex items-center gap-3"
        style={{ backgroundColor: CN.surface }}
      >
        <div
          className="w-[50px] h-[50px] rounded-[18px] flex items-center justify-center shrink-0"
          style={{ backgroundColor: CN.well, color: CN.ink }}
        >
          <IcoPlus className="w-5 h-5" />
        </div>
        <div className="flex-1 min-w-0">
          <p className="text-[15px] font-bold truncate" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
            {t("adv_add_title")}
          </p>
          <p className="text-[12.5px] truncate" style={{ color: CN.secondary }}>
            {totalItemCount} {t("adv_items_count")}
          </p>
        </div>
        <button
          onClick={() => {
            if (!workersFetched || !gardensFetched) { showValidation(t("val_loading")); return; }
            setAddName(""); setAddQuantity(""); setAddPrice(""); setAddError("");
            setAddOwnerId(gardenOwnerId ?? (gardenOwners as any[])?.[0]?.id ?? null);
            setAddSharedWorkerIds(workerId ? [workerId] : []);
            setAddSharedCounts({});
            setShowAddDialog(true);
          }}
          className="h-[42px] px-5 rounded-full text-[14px] font-bold text-white shrink-0 transition-transform active:scale-[0.96]"
          style={{ backgroundColor: CN.accent, fontFamily: CN.fontRounded }}
          data-testid="button-add-advance"
        >
          {t("adv_add_btn")}
        </button>
      </div>

      {/* Individual Worker Advance Lists */}
      {workerGroupsWithItems.map(group => (
        <div key={group.id} className="space-y-2.5">
          <div className="flex items-center justify-between gap-2 px-1">
            <div className="flex items-center gap-2 min-w-0">
              <WorkerFabIcon size={26} workerId={group.id} />
              <p
                className="text-[17px] font-extrabold truncate"
                style={{ color: CN.ink, fontFamily: CN.fontRounded }}
              >
                {group.name}
              </p>
            </div>
            <p className="text-[12.5px] font-bold shrink-0 tabular-nums" style={{ color: CN.secondary }}>
              {group.individualCount} {t("advances_count")} · <span style={{ color: CN.ink }}>{shortMoney(group.individualTotal)}</span>
            </p>
          </div>
          <AnimatePresence>
            {group.entries.map((entry, i) => {
              const isPaid = Boolean(entry.item.paid);
              return (
              <motion.div
                key={`${entry.ownerId}-${entry.workerId}-${entry.item.id}`}
                initial={{ opacity: 0, y: 12 }}
                animate={{ opacity: isPaid ? 0.72 : 1, y: 0 }}
                exit={{ opacity: 0, x: -16 }}
                transition={{ delay: i * 0.02 }}
                className="rounded-[26px] p-4 flex flex-col gap-3"
                style={{ backgroundColor: CN.surface }}
              >
                <div className="flex items-center justify-between gap-3">
                  <WorkerFabIcon size={40} workerId={entry.workerId} />
                  <div className="flex-1 min-w-0">
                    <div className="flex items-center gap-1.5 min-w-0">
                      <p
                        className={cn("font-bold truncate text-[15px] leading-snug", isPaid && "line-through")}
                        style={{ color: isPaid ? CN.secondary : CN.ink, fontFamily: CN.fontRounded }}
                      >
                        {entry.item.name}
                      </p>
                      {isPaid && (
                        <span
                          className="inline-flex items-center gap-0.5 px-2 py-0.5 rounded-full text-[10.5px] font-extrabold shrink-0"
                          style={{ backgroundColor: CN.well, color: CN.ink, fontFamily: CN.fontRounded }}
                        >
                          <IcoCheck className="w-2.5 h-2.5" />
                          <span>{t("adv_paid_badge")}</span>
                        </span>
                      )}
                    </div>
                    <p className="text-[12.5px] font-medium mt-0.5 truncate" style={{ color: CN.secondary }}>
                      {entry.item.date}
                      {entry.item.quantity !== "" && entry.item.quantity !== 0 && entry.item.quantity !== "0" ? ` · ${entry.item.quantity}` : ""}
                      {showOwnerTag ? ` · ${getOwnerName(entry.ownerId)}` : ""}
                      {isPaid && entry.item.paidAt ? ` · ${t("adv_paid_badge")} ${entry.item.paidAt}` : ""}
                    </p>
                  </div>
                  <div className="flex items-center gap-2 shrink-0">
                    <p
                      className={cn("font-extrabold text-[16px] whitespace-nowrap tabular-nums", isPaid && "line-through")}
                      style={{ color: isPaid ? CN.tertiary : CN.ink, fontFamily: CN.fontRounded }}
                    >
                      {shortMoney(entry.item.price)}
                    </p>
                    <div className="flex flex-col gap-1">
                      <button
                        onClick={() => openEdit(entry)}
                        className="w-8 h-8 rounded-full flex items-center justify-center transition-transform active:scale-95"
                        style={{ backgroundColor: CN.canvas, color: CN.ink }}
                        aria-label={t("adv_edit_title")}
                      >
                        <Pencil className="w-3.5 h-3.5" />
                      </button>
                      <button
                        onClick={() => handleDelete(entry)}
                        className="w-8 h-8 rounded-full flex items-center justify-center transition-transform active:scale-95"
                        style={{ backgroundColor: CN.accentSoft, color: CN.accent }}
                        aria-label="Xóa"
                      >
                        <Trash2 className="w-3.5 h-3.5" />
                      </button>
                    </div>
                  </div>
                </div>
                <div className="flex justify-end pt-2" style={{ borderTop: `1px solid ${CN.hairline}` }}>
                  <button
                    type="button"
                    onClick={() => setConfirmPaidEntry(entry)}
                    className="h-8 px-3.5 rounded-full inline-flex items-center gap-1.5 text-[12px] font-extrabold transition-transform active:scale-95 cursor-pointer"
                    style={
                      isPaid
                        ? { backgroundColor: CN.well, color: CN.secondary, fontFamily: CN.fontRounded }
                        : { backgroundColor: CN.ink, color: CN.inkInverse, fontFamily: CN.fontRounded }
                    }
                  >
                    <IcoCheck className="w-3 h-3" />
                    <span>{isPaid ? t("adv_undo_paid_btn") : t("adv_mark_paid_btn")}</span>
                  </button>
                </div>
              </motion.div>
              );
            })}
          </AnimatePresence>
        </div>
      ))}

      {/* Shared Advances List */}
      {sharedCount > 0 && (
        <div className="space-y-2.5">
          <div className="flex items-center justify-between gap-2 px-1">
            <div className="flex items-center gap-2 min-w-0">
              <SharedFabIcon size={26} variant="solid" />
              <p
                className="text-[17px] font-extrabold truncate"
                style={{ color: CN.ink, fontFamily: CN.fontRounded }}
              >
                {t("adv_shared_title")}
              </p>
            </div>
            <p className="text-[12.5px] font-bold shrink-0 tabular-nums" style={{ color: CN.secondary }}>
              {sharedCount} {t("advances_count")} · <span style={{ color: CN.accent }}>{shortMoney(sharedTotal)}</span>
            </p>
          </div>
          <AnimatePresence>
            {sharedEntries.map((entry, i) => {
              const meta = getSharedMeta(entry.item, entry.participantIds);
              const isPaid = Boolean(entry.item.paid);
              return (
                <motion.div
                  key={`shared-${entry.ownerId}-${entry.item.id}`}
                  initial={{ opacity: 0, y: 12 }}
                  animate={{ opacity: isPaid ? 0.72 : 1, y: 0 }}
                  exit={{ opacity: 0, x: -16 }}
                  transition={{ delay: i * 0.02 }}
                  className="rounded-[26px] p-4 space-y-2.5"
                  style={{ backgroundColor: CN.surface }}
                >
                  <div className="flex items-center justify-between gap-3">
                    <SharedFabIcon size={40} variant="soft" />
                    <div className="flex-1 min-w-0">
                      <div className="flex items-center gap-1.5 min-w-0">
                        <p
                          className={cn("font-bold truncate text-[15px] leading-snug", isPaid && "line-through")}
                          style={{ color: isPaid ? CN.secondary : CN.ink, fontFamily: CN.fontRounded }}
                        >
                          {entry.item.name}
                        </p>
                        {isPaid && (
                          <span
                            className="inline-flex items-center gap-0.5 px-2 py-0.5 rounded-full text-[10.5px] font-extrabold shrink-0"
                            style={{ backgroundColor: CN.well, color: CN.ink, fontFamily: CN.fontRounded }}
                          >
                            <IcoCheck className="w-2.5 h-2.5" />
                            <span>{t("adv_paid_badge")}</span>
                          </span>
                        )}
                      </div>
                      <p className="text-[12.5px] font-medium mt-0.5 truncate" style={{ color: CN.secondary }}>
                        {entry.item.date}
                        {entry.item.quantity !== "" && entry.item.quantity !== 0 && entry.item.quantity !== "0" ? ` · ${entry.item.quantity}` : ""}
                        {showOwnerTag ? ` · ${getOwnerName(entry.ownerId)}` : ""}
                        {isPaid && entry.item.paidAt ? ` · ${t("adv_paid_badge")} ${entry.item.paidAt}` : ""}
                      </p>
                    </div>
                    <div className="flex items-center gap-2 shrink-0">
                      <p
                        className={cn("font-extrabold text-[16px] whitespace-nowrap tabular-nums", isPaid && "line-through")}
                        style={{ color: isPaid ? CN.tertiary : CN.ink, fontFamily: CN.fontRounded }}
                      >
                        {shortMoney(entry.item.price)}
                      </p>
                      <div className="flex flex-col gap-1">
                        <button
                          onClick={() => openEdit(entry)}
                          className="w-8 h-8 rounded-full flex items-center justify-center transition-transform active:scale-95"
                          style={{ backgroundColor: CN.canvas, color: CN.ink }}
                          aria-label={t("adv_edit_title")}
                        >
                          <Pencil className="w-3.5 h-3.5" />
                        </button>
                        <button
                          onClick={() => handleDelete(entry)}
                          className="w-8 h-8 rounded-full flex items-center justify-center transition-transform active:scale-95"
                          style={{ backgroundColor: CN.accentSoft, color: CN.accent }}
                          aria-label="Xóa"
                        >
                          <Trash2 className="w-3.5 h-3.5" />
                        </button>
                      </div>
                    </div>
                  </div>

                  {/* Shared participants & headcount breakdown */}
                  <div
                    className="rounded-[16px] px-3 py-2 space-y-1.5"
                    style={{ backgroundColor: CN.canvas }}
                  >
                    <p
                      className="text-[11.5px] font-extrabold tabular-nums"
                      style={{ color: CN.accent, fontFamily: CN.fontRounded }}
                    >
                      {t("adv_shared_title")} · {meta.totalPeople} {t("worker_unit_person")}
                    </p>
                    <div className="flex flex-wrap gap-1.5">
                      {meta.parts.map(p => (
                        <span
                          key={p.id}
                          className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full text-[11.5px] font-bold tabular-nums"
                          style={{ backgroundColor: CN.surface, color: CN.ink, fontFamily: CN.fontRounded }}
                        >
                          <WorkerFabIcon size={18} workerId={p.id} />
                          <span>{p.name}{meta.hasWeights ? ` (${p.count})` : ""}:</span>
                          <span style={{ color: isPaid ? CN.tertiary : CN.accent }}>{shortMoney(p.shareAmt)}</span>
                        </span>
                      ))}
                    </div>
                  </div>

                  <div className="flex justify-end pt-2" style={{ borderTop: `1px solid ${CN.hairline}` }}>
                    <button
                      type="button"
                      onClick={() => setConfirmPaidEntry(entry)}
                      className="h-8 px-3.5 rounded-full inline-flex items-center gap-1.5 text-[12px] font-extrabold transition-transform active:scale-95 cursor-pointer"
                      style={
                        isPaid
                          ? { backgroundColor: CN.well, color: CN.secondary, fontFamily: CN.fontRounded }
                          : { backgroundColor: CN.ink, color: CN.inkInverse, fontFamily: CN.fontRounded }
                      }
                    >
                      <IcoCheck className="w-3 h-3" />
                      <span>{isPaid ? t("adv_undo_paid_btn") : t("adv_mark_paid_btn")}</span>
                    </button>
                  </div>
                </motion.div>
              );
            })}
          </AnimatePresence>
        </div>
      )}

      {totalItemCount === 0 && (
        <div
          className="rounded-[30px] p-8 text-center flex flex-col items-center gap-2"
          style={{ backgroundColor: CN.surface }}
        >
          <div
            className="w-16 h-16 rounded-full flex items-center justify-center mb-1.5"
            style={{ backgroundColor: CN.well, color: CN.secondary }}
          >
            <IcoCart className="w-7 h-7" />
          </div>
          <p className="font-bold text-[16px]" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
            {t("adv_empty_title")}
          </p>
          <p className="text-[13.5px]" style={{ color: CN.secondary }}>{t("adv_empty_sub")}</p>
        </div>
      )}

      {/* Add Advance Dialog */}
      <AnimatePresence>
        {showAddDialog && (
          <>
            <motion.div
              initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }}
              onClick={() => setShowAddDialog(false)}
              className="fixed inset-0 z-40"
              style={{ backgroundColor: "rgba(21,23,28,0.4)", backdropFilter: "blur(4px)" }}
            />
            <motion.div
              initial={{ y: "100%" }} animate={{ y: 0 }} exit={{ y: "100%" }}
              transition={{ type: "spring", damping: 28, stiffness: 320 }}
              className="fixed bottom-0 left-1/2 -translate-x-1/2 w-full max-w-md rounded-t-[30px] z-50 p-5 pb-10 max-h-[85vh] overflow-y-auto"
              style={{ backgroundColor: CN.surface }}
            >
              <div className="flex justify-center pb-3">
                <div className="w-10 h-1.5 rounded-full" style={{ backgroundColor: CN.well }} />
              </div>
              <div className="flex justify-between items-center mb-4">
                <h3 className="font-extrabold text-[19px]" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                  {t("adv_add_title")}
                </h3>
                <button
                  onClick={() => setShowAddDialog(false)}
                  className="w-9 h-9 rounded-full flex items-center justify-center"
                  style={{ backgroundColor: CN.well, color: CN.ink }}
                >
                  <X className="w-4 h-4" />
                </button>
              </div>

              <div className="space-y-3">
                <input
                  type="text"
                  value={addName}
                  onChange={e => setAddName(e.target.value)}
                  placeholder={t("adv_name_placeholder")}
                  className="w-full rounded-[20px] px-4 py-3.5 text-[15px] font-medium outline-none"
                  style={{ backgroundColor: CN.canvas, color: CN.ink }}
                  autoFocus
                />
                <div className="flex gap-2.5">
                  <input
                    type="text"
                    value={addQuantity}
                    onChange={e => setAddQuantity(e.target.value)}
                    placeholder={t("adv_qty_placeholder")}
                    className="w-1/3 rounded-[20px] px-3 py-3.5 text-[15px] font-medium text-center outline-none"
                    style={{ backgroundColor: CN.canvas, color: CN.ink }}
                  />
                  <input
                    type="number"
                    value={addPrice}
                    onChange={e => setAddPrice(e.target.value)}
                    placeholder={t("adv_price_placeholder")}
                    className="flex-1 rounded-[20px] px-4 py-3.5 text-[15px] font-bold tabular-nums outline-none"
                    style={{ backgroundColor: CN.canvas, color: CN.ink }}
                  />
                </div>

                {(gardenOwners as any[])?.length > 0 && (
                  <div className="rounded-[22px] p-3.5 space-y-2" style={{ backgroundColor: CN.canvas }}>
                    <p className="text-[12.5px] font-bold" style={{ color: CN.secondary, fontFamily: CN.fontRounded }}>
                      {t("adv_owner_label")}
                    </p>
                    <div className="flex flex-wrap gap-2">
                      {(gardenOwners as any[]).map((g: any) => {
                        const selected = addOwnerId === g.id;
                        return (
                          <button
                            key={g.id}
                            type="button"
                            onClick={() => setAddOwnerId(g.id)}
                            className="pl-2.5 pr-3.5 py-1.5 rounded-full text-[13.5px] font-bold flex items-center gap-1.5 transition-transform active:scale-[0.96]"
                            style={{
                              backgroundColor: selected ? CN.ink : CN.surface,
                              color: selected ? CN.inkInverse : CN.ink,
                              fontFamily: CN.fontRounded,
                            }}
                          >
                            <OwnerFabIcon size={20} onDark={selected} ownerId={g.id} />
                            <span>{g.name}</span>
                          </button>
                        );
                      })}
                    </div>
                  </div>
                )}

                {(workers as any[])?.length > 1 && (
                  <div className="rounded-[22px] p-3.5 space-y-2" style={{ backgroundColor: CN.canvas }}>
                    <div>
                      <p className="text-[12.5px] font-bold" style={{ color: CN.secondary, fontFamily: CN.fontRounded }}>
                        {t("adv_shared_who")}
                      </p>
                      <p className="text-[11px] font-medium mt-0.5" style={{ color: CN.tertiary }}>
                        Nhấn giữ tên để chỉnh số người (mặc định {DEFAULT_WORKER_HEADCOUNT})
                      </p>
                    </div>
                    <div className="flex flex-wrap gap-2">
                      {(workers as any[])?.map((w: any) => {
                        const selected = addSharedWorkerIds.includes(w.id);
                        const memberCount = getDialogWorkerCount("add", w.id);
                        return (
                          <button
                            key={w.id}
                            type="button"
                            onPointerDown={() => startLongPress("add", w)}
                            onPointerUp={clearLongPress}
                            onPointerLeave={clearLongPress}
                            onPointerCancel={clearLongPress}
                            onContextMenu={e => e.preventDefault()}
                            onClick={() => {
                              if (longPressFiredRef.current) {
                                longPressFiredRef.current = false;
                                return;
                              }
                              setAddSharedWorkerIds(prev =>
                                selected ? prev.filter(id => id !== w.id) : [...prev, w.id]
                              );
                            }}
                            className="pl-2.5 pr-2 py-1.5 rounded-full text-[13.5px] font-bold flex items-center gap-1.5 transition-transform active:scale-[0.96] select-none touch-manipulation"
                            style={{
                              backgroundColor: selected ? CN.ink : CN.surface,
                              color: selected ? CN.inkInverse : CN.ink,
                              fontFamily: CN.fontRounded,
                            }}
                          >
                            <WorkerFabIcon size={20} onDark={selected} workerId={w.id} />
                            <span>{w.name}</span>
                            <span
                              className="min-w-[20px] h-5 px-1.5 rounded-full text-[11px] font-extrabold inline-flex items-center justify-center tabular-nums"
                              style={{
                                backgroundColor: selected ? "rgba(255,255,255,0.2)" : CN.well,
                                color: selected ? "#FFFFFF" : CN.secondary,
                              }}
                            >
                              {memberCount}
                            </span>
                          </button>
                        );
                      })}
                    </div>
                    {addSharedWorkerIds.length > 1 && addPrice && +addPrice > 0 && (() => {
                      const totalPeople = addSharedWorkerIds.reduce((s, id) => s + getDialogWorkerCount("add", id), 0);
                      const priceK = +addPrice;
                      return (
                        <div className="pt-1 space-y-1">
                          <p className="text-[12px] font-bold tabular-nums" style={{ color: CN.accent }}>
                            Tổng {totalPeople} người · {(priceK / totalPeople).toLocaleString("vi-VN", { maximumFractionDigits: 1 })}k/người
                          </p>
                          <div className="flex flex-wrap gap-x-3 gap-y-0.5 text-[11.5px] font-semibold tabular-nums" style={{ color: CN.secondary }}>
                            {addSharedWorkerIds.map(id => {
                              const wObj = (workers as any[])?.find((x: any) => x.id === id);
                              const cnt = getDialogWorkerCount("add", id);
                              const shareK = (priceK * cnt) / totalPeople;
                              return (
                                <span key={id}>
                                  {wObj?.name || `#${id}`} ({cnt}): <strong style={{ color: CN.ink }}>{shareK.toLocaleString("vi-VN", { maximumFractionDigits: 1 })}k</strong>
                                </span>
                              );
                            })}
                          </div>
                        </div>
                      );
                    })()}
                  </div>
                )}

                {addError && <p className="text-[13px] font-semibold px-1" style={{ color: CN.accent }}>{addError}</p>}
                <button
                  onClick={handleAdd}
                  className="w-full h-12 rounded-full font-bold text-[15px] text-white flex items-center justify-center gap-2 transition-transform active:scale-[0.98]"
                  style={{ backgroundColor: CN.accent, fontFamily: CN.fontRounded }}
                >
                  <Plus className="w-5 h-5" />
                  {t("adv_add_btn")}
                </button>
              </div>
            </motion.div>
          </>
        )}
      </AnimatePresence>

      {/* Edit Dialog */}
      <AnimatePresence>
        {editingEntry && (
          <>
            <motion.div
              initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }}
              onClick={() => setEditingEntry(null)}
              className="fixed inset-0 z-40"
              style={{ backgroundColor: "rgba(21,23,28,0.4)", backdropFilter: "blur(4px)" }}
            />
            <motion.div
              initial={{ y: "100%" }} animate={{ y: 0 }} exit={{ y: "100%" }}
              transition={{ type: "spring", damping: 28, stiffness: 320 }}
              className="fixed bottom-0 left-1/2 -translate-x-1/2 w-full max-w-md rounded-t-[30px] z-50 p-5 pb-10 max-h-[85vh] overflow-y-auto"
              style={{ backgroundColor: CN.surface }}
            >
              <div className="flex justify-center pb-3">
                <div className="w-10 h-1.5 rounded-full" style={{ backgroundColor: CN.well }} />
              </div>
              <div className="flex justify-between items-center mb-4">
                <h3 className="font-extrabold text-[19px]" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                  {t("adv_edit_title")}
                </h3>
                <button
                  onClick={() => setEditingEntry(null)}
                  className="w-9 h-9 rounded-full flex items-center justify-center"
                  style={{ backgroundColor: CN.well, color: CN.ink }}
                >
                  <X className="w-4 h-4" />
                </button>
              </div>

              <div className="space-y-3">
                <input
                  type="text"
                  value={editName}
                  onChange={e => setEditName(e.target.value)}
                  placeholder={t("adv_edit_name_ph")}
                  className="w-full rounded-[20px] px-4 py-3.5 text-[15px] font-medium outline-none"
                  style={{ backgroundColor: CN.canvas, color: CN.ink }}
                />
                <div className="flex gap-2.5">
                  <input
                    type="text"
                    value={editQuantity}
                    onChange={e => setEditQuantity(e.target.value)}
                    placeholder={t("adv_qty_placeholder")}
                    className="w-1/3 rounded-[20px] px-3 py-3.5 text-[15px] font-medium text-center outline-none"
                    style={{ backgroundColor: CN.canvas, color: CN.ink }}
                  />
                  <input
                    type="number"
                    value={editPrice}
                    onChange={e => setEditPrice(e.target.value)}
                    placeholder={t("adv_price_placeholder")}
                    className="flex-1 rounded-[20px] px-4 py-3.5 text-[15px] font-bold tabular-nums outline-none"
                    style={{ backgroundColor: CN.canvas, color: CN.ink }}
                  />
                </div>

                {(gardenOwners as any[])?.length > 0 && (
                  <div className="rounded-[22px] p-3.5 space-y-2" style={{ backgroundColor: CN.canvas }}>
                    <p className="text-[12.5px] font-bold" style={{ color: CN.secondary, fontFamily: CN.fontRounded }}>
                      {t("adv_owner_label")}
                    </p>
                    <div className="flex flex-wrap gap-2">
                      {(gardenOwners as any[]).map((g: any) => {
                        const selected = editOwnerId === g.id;
                        return (
                          <button
                            key={g.id}
                            type="button"
                            onClick={() => setEditOwnerId(g.id)}
                            className="pl-2.5 pr-3.5 py-1.5 rounded-full text-[13.5px] font-bold flex items-center gap-1.5 transition-transform active:scale-[0.96]"
                            style={{
                              backgroundColor: selected ? CN.ink : CN.surface,
                              color: selected ? CN.inkInverse : CN.ink,
                              fontFamily: CN.fontRounded,
                            }}
                          >
                            <OwnerFabIcon size={20} onDark={selected} ownerId={g.id} />
                            <span>{g.name}</span>
                          </button>
                        );
                      })}
                    </div>
                  </div>
                )}

                {(workers as any[])?.length > 1 && (
                  <div className="rounded-[22px] p-3.5 space-y-2" style={{ backgroundColor: CN.canvas }}>
                    <div>
                      <p className="text-[12.5px] font-bold" style={{ color: CN.secondary, fontFamily: CN.fontRounded }}>
                        {t("adv_shared_who")}
                      </p>
                      <p className="text-[11px] font-medium mt-0.5" style={{ color: CN.tertiary }}>
                        Nhấn giữ tên để chỉnh số người (mặc định {DEFAULT_WORKER_HEADCOUNT})
                      </p>
                    </div>
                    <div className="flex flex-wrap gap-2">
                      {(workers as any[])?.map((w: any) => {
                        const selected = editSharedWorkerIds.includes(w.id);
                        const memberCount = getDialogWorkerCount("edit", w.id);
                        return (
                          <button
                            key={w.id}
                            type="button"
                            onPointerDown={() => startLongPress("edit", w)}
                            onPointerUp={clearLongPress}
                            onPointerLeave={clearLongPress}
                            onPointerCancel={clearLongPress}
                            onContextMenu={e => e.preventDefault()}
                            onClick={() => {
                              if (longPressFiredRef.current) {
                                longPressFiredRef.current = false;
                                return;
                              }
                              setEditSharedWorkerIds(prev =>
                                selected ? prev.filter(id => id !== w.id) : [...prev, w.id]
                              );
                            }}
                            className="pl-2.5 pr-2 py-1.5 rounded-full text-[13.5px] font-bold flex items-center gap-1.5 transition-transform active:scale-[0.96] select-none touch-manipulation"
                            style={{
                              backgroundColor: selected ? CN.ink : CN.surface,
                              color: selected ? CN.inkInverse : CN.ink,
                              fontFamily: CN.fontRounded,
                            }}
                          >
                            <WorkerFabIcon size={20} onDark={selected} workerId={w.id} />
                            <span>{w.name}</span>
                            <span
                              className="min-w-[20px] h-5 px-1.5 rounded-full text-[11px] font-extrabold inline-flex items-center justify-center tabular-nums"
                              style={{
                                backgroundColor: selected ? "rgba(255,255,255,0.2)" : CN.well,
                                color: selected ? "#FFFFFF" : CN.secondary,
                              }}
                            >
                              {memberCount}
                            </span>
                          </button>
                        );
                      })}
                    </div>
                    {editSharedWorkerIds.length > 1 && editPrice && +editPrice > 0 && (() => {
                      const totalPeople = editSharedWorkerIds.reduce((s, id) => s + getDialogWorkerCount("edit", id), 0);
                      const priceK = +editPrice;
                      return (
                        <div className="pt-1 space-y-1">
                          <p className="text-[12px] font-bold tabular-nums" style={{ color: CN.accent }}>
                            Tổng {totalPeople} người · {(priceK / totalPeople).toLocaleString("vi-VN", { maximumFractionDigits: 1 })}k/người
                          </p>
                          <div className="flex flex-wrap gap-x-3 gap-y-0.5 text-[11.5px] font-semibold tabular-nums" style={{ color: CN.secondary }}>
                            {editSharedWorkerIds.map(id => {
                              const wObj = (workers as any[])?.find((x: any) => x.id === id);
                              const cnt = getDialogWorkerCount("edit", id);
                              const shareK = (priceK * cnt) / totalPeople;
                              return (
                                <span key={id}>
                                  {wObj?.name || `#${id}`} ({cnt}): <strong style={{ color: CN.ink }}>{shareK.toLocaleString("vi-VN", { maximumFractionDigits: 1 })}k</strong>
                                </span>
                              );
                            })}
                          </div>
                        </div>
                      );
                    })()}
                  </div>
                )}

                {editError && <p className="text-[13px] font-semibold px-1" style={{ color: CN.accent }}>{editError}</p>}
                <button
                  onClick={handleEditSave}
                  className="w-full h-12 rounded-full font-bold text-[15px] text-white flex items-center justify-center gap-2 transition-transform active:scale-[0.98]"
                  style={{ backgroundColor: CN.accent, fontFamily: CN.fontRounded }}
                >
                  {t("adv_save_btn")}
                </button>
              </div>
            </motion.div>
          </>
        )}
      </AnimatePresence>

      {/* Worker / Garden Owner Sheet */}
      <AnimatePresence>
        {(isWorkerSheetOpen || isGardenSheetOpen) && (
          <>
            <motion.div
              initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }}
              onClick={() => { setIsWorkerSheetOpen(false); setIsGardenSheetOpen(false); }}
              className="fixed inset-0 z-40"
              style={{ backgroundColor: "rgba(21,23,28,0.4)", backdropFilter: "blur(4px)" }}
            />
            <motion.div
              initial={{ y: "100%" }} animate={{ y: 0 }} exit={{ y: "100%" }}
              transition={{ type: "spring", damping: 28, stiffness: 320 }}
              className="fixed bottom-0 left-1/2 -translate-x-1/2 w-full max-w-md rounded-t-[30px] z-50 flex flex-col max-h-[65vh]"
              style={{ backgroundColor: CN.surface }}
            >
              <div className="p-4 pb-3 text-center">
                <div className="w-10 h-1.5 rounded-full mx-auto mb-3" style={{ backgroundColor: CN.well }} />
                <h2 className="font-extrabold text-[18px]" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                  {isWorkerSheetOpen ? t("adv_pick_worker") : t("adv_pick_owner")}
                </h2>
              </div>
              <div className="overflow-y-auto px-5 pb-8 flex-1">
                <div className="space-y-2">
                  {isWorkerSheetOpen && (
                    (workers as any[])?.length
                      ? (workers as any[]).map((w: any) => (
                        <button
                          key={w.id}
                          onClick={() => { setWorkerId(w.id); setIsWorkerSheetOpen(false); }}
                          className="w-full flex items-center gap-3 p-3 rounded-[22px] text-left font-bold transition-transform active:scale-[0.98]"
                          style={{
                            backgroundColor: workerId === w.id ? CN.ink : CN.canvas,
                            color: workerId === w.id ? CN.inkInverse : CN.ink,
                            fontFamily: CN.fontRounded,
                          }}
                        >
                          <WorkerFabIcon size={38} onDark={workerId === w.id} workerId={w.id} />
                          <span className="truncate">{w.name}</span>
                        </button>
                      ))
                      : <div className="text-center py-6 text-[13.5px]" style={{ color: CN.secondary }}>{t("no_workers_lc")}</div>
                  )}
                  {isGardenSheetOpen && (
                    (gardenOwners as any[])?.length
                      ? (gardenOwners as any[]).map((g: any) => (
                        <button
                          key={g.id}
                          onClick={() => { setGardenOwnerId(g.id); setIsGardenSheetOpen(false); }}
                          className="w-full flex items-center gap-3 p-3 rounded-[22px] text-left font-bold transition-transform active:scale-[0.98]"
                          style={{
                            backgroundColor: gardenOwnerId === g.id ? CN.ink : CN.canvas,
                            color: gardenOwnerId === g.id ? CN.inkInverse : CN.ink,
                            fontFamily: CN.fontRounded,
                          }}
                        >
                          <OwnerFabIcon size={38} onDark={gardenOwnerId === g.id} ownerId={g.id} />
                          <span className="truncate">{g.name}</span>
                        </button>
                      ))
                      : <div className="text-center py-6 text-[13.5px]" style={{ color: CN.secondary }}>{t("no_gardens_lc")}</div>
                  )}
                </div>
              </div>
            </motion.div>
          </>
        )}
      </AnimatePresence>

      {/* Worker Headcount Slide-Up Picker (1-10, default 2) */}
      <AnimatePresence>
        {headcountSheet && (
          <>
            <motion.div
              initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }}
              onClick={() => setHeadcountSheet(null)}
              className="fixed inset-0 z-[60]"
              style={{ backgroundColor: "rgba(21,23,28,0.45)", backdropFilter: "blur(4px)" }}
            />
            <motion.div
              initial={{ y: "100%" }} animate={{ y: 0 }} exit={{ y: "100%" }}
              transition={{ type: "spring", damping: 28, stiffness: 320 }}
              className="fixed bottom-0 left-1/2 -translate-x-1/2 w-full max-w-md rounded-t-[30px] z-[70] p-5 pb-10"
              style={{ backgroundColor: CN.surface }}
            >
              <div className="flex justify-center pb-3">
                <div className="w-10 h-1.5 rounded-full" style={{ backgroundColor: CN.well }} />
              </div>
              <div className="flex items-center justify-between gap-3 mb-4">
                <div className="flex items-center gap-2.5 min-w-0">
                  <WorkerFabIcon size={36} workerId={workerId} />
                  <div className="min-w-0">
                    <h3 className="font-extrabold text-[17px] truncate leading-tight" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                      Số người · {headcountSheet.workerName}
                    </h3>
                    <p className="text-[12px] font-medium mt-0.5" style={{ color: CN.secondary }}>
                      Mặc định {DEFAULT_WORKER_HEADCOUNT} người / tốp hái
                    </p>
                  </div>
                </div>
                <button
                  type="button"
                  onClick={() => setHeadcountSheet(null)}
                  className="w-9 h-9 rounded-full flex items-center justify-center shrink-0"
                  style={{ backgroundColor: CN.well, color: CN.ink }}
                >
                  <X className="w-4 h-4" />
                </button>
              </div>
              <div className="grid grid-cols-5 gap-2.5">
                {Array.from({ length: 10 }, (_, idx) => idx + 1).map(n => {
                  const currentVal = getDialogWorkerCount(headcountSheet.mode, headcountSheet.workerId);
                  const active = currentVal === n;
                  return (
                    <button
                      key={n}
                      type="button"
                      onClick={() => selectHeadcount(n)}
                      className="h-12 rounded-[18px] text-[17px] font-extrabold tabular-nums transition-transform active:scale-95 flex flex-col items-center justify-center relative"
                      style={{
                        backgroundColor: active ? CN.ink : CN.canvas,
                        color: active ? CN.inkInverse : CN.ink,
                        fontFamily: CN.fontRounded,
                      }}
                    >
                      <span>{n}</span>
                    </button>
                  );
                })}
              </div>
            </motion.div>
          </>
        )}
      </AnimatePresence>
      {/* Confirm Mark Paid / Unpaid Bottom Sheet */}
      <AnimatePresence>
        {confirmPaidEntry && (() => {
          const isCurrentlyPaid = Boolean(confirmPaidEntry.item.paid);
          return (
            <>
              <motion.div
                initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }}
                onClick={() => setConfirmPaidEntry(null)}
                className="fixed inset-0 z-[60]"
                style={{ backgroundColor: "rgba(21,23,28,0.45)", backdropFilter: "blur(4px)" }}
              />
              <motion.div
                initial={{ y: "100%" }} animate={{ y: 0 }} exit={{ y: "100%" }}
                transition={{ type: "spring", damping: 30, stiffness: 360 }}
                className="fixed bottom-0 inset-x-0 mx-auto w-full max-w-md rounded-t-[30px] z-[70] px-5 pt-3 space-y-5"
                style={{
                  backgroundColor: CN.surface,
                  paddingBottom: "calc(2rem + var(--safe-bottom, 0px))",
                  fontFamily: CN.fontBody,
                }}
              >
                <div className="flex justify-center">
                  <div className="w-10 h-1.5 rounded-full" style={{ backgroundColor: CN.well }} />
                </div>

                {/* Centered Corner Nook notched mark + typography */}
                <div className="flex flex-col items-center text-center pt-1">
                  <IcoPaidBadge
                    variant={isCurrentlyPaid ? "undo" : "confirm"}
                    size={62}
                  />
                  <h3
                    className="mt-3.5 font-extrabold text-[22px] tracking-[-0.02em] leading-tight"
                    style={{ color: CN.ink, fontFamily: CN.fontRounded }}
                  >
                    {isCurrentlyPaid ? t("adv_unpaid_confirm_title") : t("adv_paid_confirm_title")}
                  </h3>
                  <p
                    className="mt-1.5 text-[13.5px] font-medium leading-relaxed max-w-[310px]"
                    style={{ color: CN.secondary }}
                  >
                    {isCurrentlyPaid ? t("adv_unpaid_confirm_body") : t("adv_paid_confirm_body")}
                  </p>
                </div>

                {/* Borderless Corner Nook summary card */}
                <div
                  className="rounded-[24px] p-3.5 flex items-center gap-3"
                  style={{ backgroundColor: CN.canvas }}
                >
                  {confirmPaidEntry.isShared ? (
                    <SharedFabIcon size={42} variant="soft" />
                  ) : (
                    <WorkerFabIcon size={42} workerId={confirmPaidEntry.workerId} />
                  )}
                  <div className="min-w-0 flex-1">
                    <p
                      className="text-[15.5px] font-extrabold truncate leading-snug"
                      style={{ color: CN.ink, fontFamily: CN.fontRounded }}
                    >
                      {confirmPaidEntry.item.name}
                    </p>
                    <p className="text-[12.5px] font-medium mt-0.5 truncate" style={{ color: CN.secondary }}>
                      {confirmPaidEntry.item.date}
                      {confirmPaidEntry.isShared
                        ? ` · ${t("adv_shared_badge")} (${confirmPaidEntry.participantIds.map(id => getWorkerName(id)).join(", ")})`
                        : ` · ${getWorkerName(confirmPaidEntry.workerId)}`}
                    </p>
                  </div>
                  <span
                    className="px-3 py-1.5 rounded-full text-[15px] font-extrabold tabular-nums shrink-0"
                    style={{
                      backgroundColor: CN.surface,
                      color: CN.ink,
                      fontFamily: CN.fontRounded,
                    }}
                  >
                    {shortMoney(confirmPaidEntry.item.price)}
                  </span>
                </div>

                {/* Pill action buttons */}
                <div className="flex items-center gap-2.5 pt-0.5">
                  <button
                    type="button"
                    onClick={() => setConfirmPaidEntry(null)}
                    className="flex-1 h-[50px] rounded-full text-[15px] font-bold transition-transform active:scale-[0.97] cursor-pointer"
                    style={{ backgroundColor: CN.well, color: CN.ink, fontFamily: CN.fontRounded }}
                  >
                    {t("cancel_btn")}
                  </button>
                  <button
                    type="button"
                    onClick={() => applyTogglePaid(confirmPaidEntry)}
                    className="flex-1 h-[50px] rounded-full text-[15px] font-bold transition-transform active:scale-[0.97] cursor-pointer"
                    style={{
                      backgroundColor: isCurrentlyPaid ? CN.ink : CN.accent,
                      color: isCurrentlyPaid ? CN.inkInverse : "#FFFFFF",
                      fontFamily: CN.fontRounded,
                    }}
                  >
                    {isCurrentlyPaid ? t("adv_unpaid_confirm_ok") : t("adv_paid_confirm_ok")}
                  </button>
                </div>
              </motion.div>
            </>
          );
        })()}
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
    </div>
  );
}
