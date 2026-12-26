import { Link, useLocation } from "wouter";
import {
  ChevronDown,
  ArrowLeft,
  CheckCircle,
  Bell,
  ChevronRight,
  X,
  LayoutGrid,
} from "lucide-react";
import SearchPage from "@/pages/search";
import { useAppState } from "@/hooks/use-app-state";
import { useGetWorkers, useGetGardenOwners } from "@/lib/local-api-hooks";
import { useTheme } from "@/hooks/use-theme";
import { useT } from "@/hooks/use-language";
import { useState, useEffect, useRef, useMemo, useCallback, lazy, Suspense } from "react";
import { cn } from "@/lib/utils";
import { motion, AnimatePresence } from "framer-motion";
import { useDynamicIsland } from "@/components/ui/DynamicIsland";
import { useNotification, getSmartReminders } from "@/components/ui/NotificationCenter";
import { sound } from "@/lib/sound";
import { BottomSheet } from "@/components/ui/BottomSheet";
import { CN } from "@/theme/cornerNook";
import { NookCircleButton } from "@/components/corner-nook/CornerNookPrimitives";
import { WorkerAvatarIcon, OwnerAvatarIcon } from "@/components/SwitchFAB";
import { PephanLogoMark } from "@/components/corner-nook/PephanLogoMark";
import { useProfileAvatar, setProfileAvatar, compressImageToAvatar } from "@/lib/avatars";
import { toast } from "sonner";
import {
  IcoDockSun,
  IcoDockClock,
  IcoDockBars,
  IcoDockWallet,
  IcoBack,
  IcoSearch,
  IcoMatTrang,
  IcoCaiDat,
  IcoSliders,
  IcoThongTin,
  IcoClose,
  IcoQrScan,
} from "@/components/icons/AppIcons";
const QrDataSyncModal = lazy(() =>
  import("@/components/QrDataSyncModal").then((m) => ({ default: m.QrDataSyncModal }))
);

const EDGE_PX = 28;
const SWIPE_MIN_PX = 72;
const SWIPE_MIN_VX = 0.25;
const SHOW_NOTIFICATIONS_BELL = false;

function useSwipeBack() {
  const startX = useRef<number | null>(null);
  const startY = useRef<number | null>(null);
  const startT = useRef(0);
  const active = useRef(false);
  const [progress, setProgress] = useState(0);
  const [side, setSide] = useState<"left" | "right" | null>(null);

  const reset = useCallback(() => {
    active.current = false;
    startX.current = null;
    setProgress(0);
    setSide(null);
  }, []);

  useEffect(() => {
    const onStart = (e: TouchEvent) => {
      const t = e.touches[0];
      const w = window.innerWidth;
      const fromLeft = t.clientX <= EDGE_PX;
      const fromRight = t.clientX >= w - EDGE_PX;
      if (fromLeft || fromRight) {
        active.current = true;
        startX.current = t.clientX;
        startY.current = t.clientY;
        startT.current = Date.now();
        setSide(fromLeft ? "left" : "right");
        setProgress(0);
      } else {
        active.current = false;
      }
    };

    const onMove = (e: TouchEvent) => {
      if (!active.current || startX.current === null || startY.current === null) return;
      const t = e.touches[0];
      const dx = t.clientX - startX.current;
      const dy = Math.abs(t.clientY - startY.current);
      if (dy > Math.abs(dx) + 10) { reset(); return; }
      const p = Math.min(Math.abs(dx) / SWIPE_MIN_PX, 1);
      setProgress(p);
    };

    const onEnd = (e: TouchEvent) => {
      if (!active.current || startX.current === null) return;
      const t = e.changedTouches[0];
      const dx = t.clientX - startX.current;
      const dy = Math.abs(t.clientY - (startY.current ?? 0));
      const dt = Math.max(Date.now() - startT.current, 1);
      const vx = Math.abs(dx) / dt;
      if (dy < Math.abs(dx) && (Math.abs(dx) >= SWIPE_MIN_PX || vx >= SWIPE_MIN_VX)) {
        window.history.back();
      }
      reset();
    };

    document.addEventListener("touchstart", onStart, { passive: true });
    document.addEventListener("touchmove", onMove, { passive: true });
    document.addEventListener("touchend", onEnd, { passive: true });
    return () => {
      document.removeEventListener("touchstart", onStart);
      document.removeEventListener("touchmove", onMove);
      document.removeEventListener("touchend", onEnd);
    };
  }, [reset]);

  return { progress, side };
}

export function MobileLayout({ children }: { children: React.ReactNode }) {
  const [location, navigate] = useLocation();
  const [showSearchOverlay, setShowSearchOverlay] = useState(false);
  const [showQrSyncModal, setShowQrSyncModal] = useState(false);
  const { workerId, setWorkerId, gardenOwnerId, setGardenOwnerId, jobType, workerCount } = useAppState();
  const isLamCong = jobType === "lam_cong";
  const isHai = jobType === "hai_ca_phe" || jobType === "hai_tieu";
  const isCustomJob = jobType !== null && !isLamCong && !isHai;
  const [calcTypeVersion, setCalcTypeVersion] = useState(0);

  useEffect(() => {
    const handler = () => setCalcTypeVersion(v => v + 1);
    window.addEventListener("pephan:calctype-changed", handler);
    return () => window.removeEventListener("pephan:calctype-changed", handler);
  }, []);

  const { isKhoanSaoOrHo, khoanCalcType } = useMemo(() => {
    if (!isCustomJob || !jobType) return { isKhoanSaoOrHo: false, khoanCalcType: undefined };
    try {
      const list: { key: string; calcType?: string }[] = JSON.parse(localStorage.getItem("pephan_custom_hai_khoans") || "[]");
      const ct = list.find(j => j.key === jobType)?.calcType;
      return { isKhoanSaoOrHo: ct === "sao_hecta" || ct === "ho", khoanCalcType: ct };
    } catch { return { isKhoanSaoOrHo: false, khoanCalcType: undefined }; }
  }, [isCustomJob, jobType, calcTypeVersion]);

  const isHaiNgayMode = useMemo(() => {
    if (!isHai || !jobType) return false;
    try {
      const uid = localStorage.getItem("pephan_current_uid") || "guest";
      return localStorage.getItem(`pephan_hai_mode_${jobType}_${uid}`) === "ngay";
    } catch { return false; }
  }, [isHai, jobType]);

  const isEffectiveLamCong = isLamCong || isHaiNgayMode;
  const canShowQrSync = !isEffectiveLamCong && (!khoanCalcType || khoanCalcType === "kg");
  const t = useT();
  const wcLabel = isLamCong && workerCount === 2
    ? t("worker_count_pair")
    : isLamCong && workerCount >= 6
      ? t("worker_count_group")
      : isLamCong && workerCount >= 3
        ? `${t("worker_count_family")} ${workerCount} ${t("worker_unit_person")}`
        : null;

  const { data: workers } = useGetWorkers();
  const { data: gardenOwners } = useGetGardenOwners();
  const { theme, toggleTheme } = useTheme();

  const activeWorker = (workers as any[])?.find((w: any) => w.id === workerId);
  const activeGarden = (gardenOwners as any[])?.find((g: any) => g.id === gardenOwnerId);

  useEffect(() => {
    const list = workers as any[] | undefined;
    if (workerId && list && list.length > 0 && !list.find((w: any) => w.id === workerId)) {
      setWorkerId(null);
    }
  }, [workers, workerId]);

  useEffect(() => {
    const list = gardenOwners as any[] | undefined;
    if (gardenOwnerId && list && list.length > 0 && !list.find((g: any) => g.id === gardenOwnerId)) {
      setGardenOwnerId(null);
    }
  }, [gardenOwners, gardenOwnerId]);

  const [isWorkerSheetOpen, setIsWorkerSheetOpen] = useState(false);
  const [isGardenSheetOpen, setIsGardenSheetOpen] = useState(false);
  const [isMenuSheetOpen, setIsMenuSheetOpen] = useState(false);
  const PROFILE_NAME_KEY = "pephan_nickname";
  const [profileName, setProfileName] = useState(() => localStorage.getItem(PROFILE_NAME_KEY) || "");
  const profileAvatar = useProfileAvatar();
  const profileAvatarInputRef = useRef<HTMLInputElement | null>(null);

  const handleProfileAvatarChange = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    e.target.value = "";
    if (!file) return;
    if (!file.type.startsWith("image/")) {
      toast.error(t("avatar_invalid_file"));
      return;
    }
    try {
      const dataUrl = await compressImageToAvatar(file, 256);
      const saved = setProfileAvatar(dataUrl);
      if (!saved) {
        toast.error(t("avatar_save_error"));
        return;
      }
      toast.success(t("avatar_saved"));
    } catch {
      toast.error(t("avatar_save_error"));
    }
  };
  const [isEditingName, setIsEditingName] = useState(false);
  const [editNameDraft, setEditNameDraft] = useState("");
  const [toastMessage] = useState<string | null>(null);
  const [tabBarVisible, setTabBarVisible] = useState(true);
  const [pillsVisible, setPillsVisible] = useState(true);
  const [isModalOpen, setIsModalOpen] = useState(false);
  const [scrolled, setScrolled] = useState(false);
  const [dismissedBubbleId, setDismissedBubbleId] = useState<string | null>(null);
  const { show: showIsland } = useDynamicIsland();
  const { events, setIsOpen: setNotifCenterOpen, setReminders } = useNotification();
  const [reminderKey, setReminderKey] = useState(0);

  useEffect(() => {
    const refresh = () => setReminderKey(k => k + 1);
    window.addEventListener("pephan:tour-done", refresh);
    window.addEventListener("pephan:worker-changed", refresh);
    window.addEventListener("pephan:garden-changed", refresh);
    window.addEventListener("pephan:records-changed", refresh);
    return () => {
      window.removeEventListener("pephan:tour-done", refresh);
      window.removeEventListener("pephan:worker-changed", refresh);
      window.removeEventListener("pephan:garden-changed", refresh);
      window.removeEventListener("pephan:records-changed", refresh);
    };
  }, []);

  const pendingReminderCount = useMemo(() => {
    try {
      const uid = localStorage.getItem("pephan_current_uid") || "guest";
      const wId = localStorage.getItem(`pephan_workerId_${uid}`);
      const gId = localStorage.getItem(`pephan_gardenOwnerId_${uid}`);
      const jt = localStorage.getItem(`pephan_jobType_${uid}`);
      let count = 0;
      if (!wId) count++;
      if (!gId) count++;
      if (!jt) count++;
      return count;
    } catch { return 0; }
  }, [reminderKey]);

  const inlineReminders = useMemo(
    () => getSmartReminders(navigate, t),
    // eslint-disable-next-line react-hooks/exhaustive-deps
    [location, t, reminderKey],
  );

  const PERSISTENT_BUBBLE_IDS = new Set(["no_worker", "no_garden"]);
  const firstReminder = inlineReminders[0] ?? null;
  const bubbleVisible = firstReminder !== null && firstReminder.id !== dismissedBubbleId;
  const mainRef = useRef<HTMLElement>(null);
  const lastScrollY = useRef(0);
  const pillsLockUntil = useRef(0);

  const lastRemindersSigRef = useRef<string>("");
  useEffect(() => {
    const sig = inlineReminders.map((r) => `${r.id}:${r.message}`).join("|");
    if (sig === lastRemindersSigRef.current) return;
    lastRemindersSigRef.current = sig;
    setReminders(inlineReminders.map(r => ({
      id: r.id,
      message: r.message,
      timestamp: Date.now(),
      type: r.type,
      action: r.action,
      actionLabel: r.actionLabel,
    })));
  }, [inlineReminders, setReminders]);

  useEffect(() => {
    if (!firstReminder) return;
    if (PERSISTENT_BUBBLE_IDS.has(firstReminder.id)) return;
    const timer = setTimeout(() => setDismissedBubbleId(firstReminder.id), 5000);
    return () => clearTimeout(timer);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [firstReminder?.id]);

  useEffect(() => {
    const openWorker = () => setIsWorkerSheetOpen(true);
    const openGarden = () => setIsGardenSheetOpen(true);
    const syncNickname = () => setProfileName(localStorage.getItem(PROFILE_NAME_KEY) || "");
    window.addEventListener("pephan:open-worker-sheet", openWorker);
    window.addEventListener("pephan:open-garden-sheet", openGarden);
    window.addEventListener("pephan:nickname-changed", syncNickname);
    return () => {
      window.removeEventListener("pephan:open-worker-sheet", openWorker);
      window.removeEventListener("pephan:open-garden-sheet", openGarden);
      window.removeEventListener("pephan:nickname-changed", syncNickname);
    };
  }, []);

  useEffect(() => {
    setIsWorkerSheetOpen(false);
    setIsGardenSheetOpen(false);
    setTabBarVisible(true);
    setPillsVisible(true);
    lastScrollY.current = 0;
    if (mainRef.current) mainRef.current.scrollTop = 0;
  }, [location]);

  useEffect(() => {
    const el = mainRef.current;
    if (!el) return;
    const isAndroid = document.documentElement.classList.contains("is-android");
    let rafId = 0;
    const updateScroll = () => {
      rafId = 0;
      const y = el.scrollTop;
      const delta = y - lastScrollY.current;
      const nextScrolled = y > 16;
      setScrolled((prev) => (prev === nextScrolled ? prev : nextScrolled));
      if (y <= 32) {
        setTabBarVisible((prev) => (prev ? prev : true));
        if (!isAndroid) setPillsVisible((prev) => (prev ? prev : true));
        pillsLockUntil.current = 0;
      } else if (Date.now() >= pillsLockUntil.current) {
        if (delta > 12 && y > 48) {
          setTabBarVisible((prev) => (prev ? false : prev));
          if (!isAndroid) {
            setPillsVisible((prev) => {
              if (prev) pillsLockUntil.current = Date.now() + 260;
              return false;
            });
          }
        } else if (delta < -12) {
          setTabBarVisible((prev) => (prev ? prev : true));
          if (!isAndroid) {
            setPillsVisible((prev) => {
              if (!prev) pillsLockUntil.current = Date.now() + 260;
              return true;
            });
          }
        }
      }
      lastScrollY.current = y;
    };
    const onScroll = () => {
      if (!rafId) rafId = requestAnimationFrame(updateScroll);
    };
    el.addEventListener("scroll", onScroll, { passive: true });
    return () => {
      el.removeEventListener("scroll", onScroll);
      if (rafId) cancelAnimationFrame(rafId);
    };
  }, []);

  useEffect(() => {
    let rafId = 0;
    const getZFromClass = (el: HTMLElement): number => {
      if (el.style.zIndex) {
        const inlineZ = parseInt(el.style.zIndex, 10);
        if (!Number.isNaN(inlineZ)) return inlineZ;
      }
      const cls = el.className;
      if (typeof cls === "string") {
        const bracketMatch = cls.match(/\bz-\[(\d+)\]/);
        if (bracketMatch) return parseInt(bracketMatch[1], 10);
        const stdMatch = cls.match(/\bz-(\d+)\b/);
        if (stdMatch) return parseInt(stdMatch[1], 10);
      }
      return 0;
    };
    const mayAffectModal = (nodes: NodeList): boolean => {
      for (let i = 0; i < nodes.length; i++) {
        const node = nodes[i];
        if (node.nodeType !== 1) continue;
        const el = node as HTMLElement;
        if (typeof el.className === "string" && el.className.includes("fixed")) return true;
        if (el.firstElementChild && el.querySelector(".fixed.inset-0")) return true;
      }
      return false;
    };
    const checkModals = () => {
      rafId = 0;
      const backdrops = document.querySelectorAll(".fixed.inset-0");
      let hasReal = false;
      for (let i = 0; i < backdrops.length; i++) {
        const el = backdrops[i] as HTMLElement;
        if (el.classList.contains("pointer-events-none")) continue;
        if (el.hasAttribute("data-popover-backdrop")) continue;
        if (getZFromClass(el) >= 30) {
          hasReal = true;
          break;
        }
      }
      if (!hasReal) {
        const dialogs = document.querySelectorAll('[role="dialog"]');
        for (let i = 0; i < dialogs.length; i++) {
          const d = dialogs[i] as HTMLElement;
          if (d.offsetParent !== null || getComputedStyle(d).position === "fixed") {
            hasReal = true;
            break;
          }
        }
      }
      setIsModalOpen((prev) => (prev === hasReal ? prev : hasReal));
    };
    const observer = new MutationObserver((mutations) => {
      let relevant = false;
      for (let i = 0; i < mutations.length; i++) {
        const m = mutations[i];
        if (mayAffectModal(m.addedNodes) || mayAffectModal(m.removedNodes)) {
          relevant = true;
          break;
        }
      }
      if (!relevant) return;
      if (rafId) cancelAnimationFrame(rafId);
      rafId = requestAnimationFrame(checkModals);
    });
    checkModals();
    observer.observe(document.body, { childList: true, subtree: true });
    return () => {
      observer.disconnect();
      if (rafId) cancelAnimationFrame(rafId);
    };
  }, []);

  useEffect(() => {
    const INPUTS = ["INPUT", "TEXTAREA", "SELECT"];
    let blurTimer: ReturnType<typeof setTimeout>;
    const onFocusIn = (e: FocusEvent) => {
      const tag = (e.target as HTMLElement)?.tagName;
      if (INPUTS.includes(tag)) {
        clearTimeout(blurTimer);
        setTabBarVisible(false);
      }
    };
    const onFocusOut = (e: FocusEvent) => {
      const tag = (e.target as HTMLElement)?.tagName;
      if (INPUTS.includes(tag)) {
        blurTimer = setTimeout(() => setTabBarVisible(true), 150);
      }
    };
    document.addEventListener("focusin", onFocusIn);
    document.addEventListener("focusout", onFocusOut);
    return () => {
      document.removeEventListener("focusin", onFocusIn);
      document.removeEventListener("focusout", onFocusOut);
      clearTimeout(blurTimer);
    };
  }, []);

  const selectWorker = (id: number) => {
    setWorkerId(id);
    setIsWorkerSheetOpen(false);
    sound.select();
    const workerName = (workers as any[])?.find(w => w.id === id)?.name || "";
    showIsland(t("toast_selected") + ": " + workerName, <CheckCircle className="w-4 h-4" style={{ color: CN.accent }} />);
  };

  const selectGarden = (id: number) => {
    setGardenOwnerId(id);
    setIsGardenSheetOpen(false);
    sound.select();
    const gardenName = (gardenOwners as any[])?.find(g => g.id === id)?.name || "";
    showIsland(t("toast_selected") + ": " + gardenName, <CheckCircle className="w-4 h-4" style={{ color: CN.accent }} />);
  };

  const workerHeaderLabel = isCustomJob && khoanCalcType === "sao_hecta"
    ? t("doi_lam_label")
    : isCustomJob
    ? t("worker_label_khoan")
    : !isLamCong
    ? t("worker_label")
    : workerCount === 2
      ? t("worker_count_pair")
      : workerCount >= 6
        ? t("worker_count_group")
        : workerCount >= 3
          ? t("worker_count_family")
          : t("worker_label_lc");

  const { progress: swipeProgress, side: swipeSide } = useSwipeBack();

  const dockTabs = [
    { path: "/", label: t("nav_today"), Icon: IcoDockSun, tour: undefined as string | undefined },
    { path: "/history", label: t("nav_history"), Icon: IcoDockClock, tour: undefined as string | undefined },
    { path: "/totals", label: t("nav_totals"), Icon: IcoDockBars, tour: "step-totals" },
    { path: "/advances", label: t("nav_advances"), Icon: IcoDockWallet, tour: undefined as string | undefined },
  ];

  const hasUnread = events.length > 0 || pendingReminderCount > 0;
  const isToday = location === "/";

  return (
    <div
      className="pephan-stage w-full h-full flex items-stretch justify-center overflow-hidden"
      style={{ backgroundColor: CN.canvas }}
    >
      <div
        className="w-full max-w-md sm:max-w-xl md:max-w-2xl lg:max-w-3xl h-full relative pephan-phone flex flex-col print-container overflow-hidden"
        style={{ backgroundColor: CN.canvas }}
      >
        {/* Swipe-back edge indicator */}
        {swipeSide && (
          <div
            style={{
              position: "fixed",
              top: "50%",
              [swipeSide]: 0,
              transform: "translateY(-50%)",
              zIndex: 9999,
              pointerEvents: "none",
              opacity: swipeProgress,
              transition: "opacity 0.05s",
            }}
          >
            <div
              className="flex items-center justify-center"
              style={{
                width: 36,
                height: 60,
                backgroundColor: CN.surface,
                borderRadius: swipeSide === "left" ? "0 30px 30px 0" : "30px 0 0 30px",
                boxShadow: CN.dockShadow,
              }}
            >
              <ArrowLeft
                className="w-4 h-4"
                style={{
                  color: CN.ink,
                  transform: swipeSide === "right" ? "rotate(180deg)" : undefined,
                }}
              />
            </div>
          </div>
        )}

        {/* Toast */}
        <AnimatePresence>
          {toastMessage && (
            <motion.div
              initial={{ opacity: 0, y: -30, scale: 0.94 }}
              animate={{ opacity: 1, y: 12, scale: 1 }}
              exit={{ opacity: 0, y: -20, scale: 0.94 }}
              className="absolute top-16 left-1/2 -translate-x-1/2 z-50 px-5 py-2.5 rounded-full text-[13.5px] font-bold whitespace-nowrap no-print"
              style={{
                backgroundColor: CN.cardInkBg,
                color: CN.cardInkFg,
                boxShadow: CN.dockShadow,
                fontFamily: CN.fontRounded,
              }}
            >
              {toastMessage}
            </motion.div>
          )}
        </AnimatePresence>

        {/* ── Corner Nook Top Bar (flat mist canvas + 44px white discs) ── */}
        <header
          aria-hidden={isModalOpen}
          className={cn(
            "shrink-0 px-4 sm:px-5 pt-3 pb-2.5 flex-col no-print landscape:pt-1.5 landscape:pb-1.5 transition-colors duration-200 relative",
            isModalOpen ? "hidden" : "flex z-[110]",
          )}
          style={{
            backgroundColor: CN.canvas,
            borderBottom: scrolled ? `1px solid ${CN.hairline}` : "1px solid transparent",
            paddingTop: "calc(12px + var(--safe-top, 0px))",
            paddingLeft: "max(16px, var(--safe-left, 0px))",
            paddingRight: "max(16px, var(--safe-right, 0px))",
          }}
        >
          <div className="flex items-center justify-between gap-2">
            {/* Leading: back disc (sub-pages) or PEPHAN rounded wordmark */}
            <div className="flex items-center gap-2 sm:gap-2.5 min-w-0 shrink-0">
              {!isToday && (
                <NookCircleButton
                  size={44}
                  onClick={() => (window.history.length > 1 ? window.history.back() : navigate("/"))}
                  aria-label="Quay lại"
                  style={{ border: `1px solid ${CN.hairline}` }}
                >
                  <IcoBack className="w-[19px] h-[19px]" />
                </NookCircleButton>
              )}
              <Link
                href="/"
                className="flex items-center gap-2 whitespace-nowrap shrink-0"
                style={{ fontFamily: CN.fontRounded, color: CN.ink }}
              >
                <PephanLogoMark size={34} variant="dark" className="shrink-0" />
                <span className="text-[20px] font-extrabold tracking-[-0.03em] leading-none">
                  PEPHAN
                </span>
              </Link>
            </div>

            {/* Trailing: 44px circular white action discs */}
            <div className="flex items-center gap-1.5 sm:gap-2 shrink-0">
              <NookCircleButton
                size={44}
                data-tour-step="step-search"
                onClick={() => setShowSearchOverlay(true)}
                aria-label={t("search_placeholder")}
                style={{ border: `1px solid ${CN.hairline}` }}
              >
                <IcoSearch className="w-[19px] h-[19px]" />
              </NookCircleButton>

              {SHOW_NOTIFICATIONS_BELL && (
                <div className="relative shrink-0">
                  <NookCircleButton
                    size={44}
                    onClick={() => {
                      setNotifCenterOpen(true);
                      if (firstReminder) setDismissedBubbleId(firstReminder.id);
                    }}
                    aria-label="Thông báo"
                    style={{ border: `1px solid ${CN.hairline}` }}
                  >
                    <Bell className="w-[18px] h-[18px]" strokeWidth={2.3} />
                    {hasUnread && (
                      <span
                        className="absolute top-2.5 right-2.5 w-2.5 h-2.5 rounded-full"
                        style={{ backgroundColor: CN.accent, boxShadow: `0 0 0 2px ${CN.surface}` }}
                      />
                    )}
                  </NookCircleButton>

                  {/* Inline reminder bubble */}
                  <AnimatePresence mode="wait">
                    {bubbleVisible && isToday && (
                      <motion.div
                        key={firstReminder!.id}
                        initial={{ opacity: 0, scale: 0.9, y: 4 }}
                        animate={{ opacity: 1, scale: 1, y: 0 }}
                        exit={{ opacity: 0, scale: 0.9, y: 4 }}
                        transition={{ type: "spring", damping: 24, stiffness: 320 }}
                        className="absolute top-12 right-0 z-50 select-none"
                        style={{ transformOrigin: "top right" }}
                      >
                        <div
                          className="rounded-[24px] p-3.5 min-w-[185px] max-w-[230px]"
                          style={{
                            backgroundColor: CN.surface,
                            boxShadow: CN.dockShadow,
                          }}
                        >
                          <div className="flex items-center gap-1.5 mb-1">
                            <span
                              className="w-2 h-2 rounded-full shrink-0"
                              style={{ backgroundColor: CN.accent }}
                            />
                            <span
                              className="text-[12px] font-bold"
                              style={{ color: CN.ink, fontFamily: CN.fontRounded }}
                            >
                              {t("notif_section_reminders")}
                            </span>
                            <button
                              onClick={() => setDismissedBubbleId(firstReminder!.id)}
                              className="ml-auto w-6 h-6 rounded-full flex items-center justify-center"
                              style={{ backgroundColor: CN.well, color: CN.secondary }}
                              aria-label="Đóng"
                            >
                              <X className="w-3 h-3" />
                            </button>
                          </div>
                          <p className="text-[12.5px] leading-snug font-medium" style={{ color: CN.text }}>
                            {firstReminder!.message}
                          </p>
                          {PERSISTENT_BUBBLE_IDS.has(firstReminder!.id) && firstReminder!.action && firstReminder!.actionLabel && (
                            <button
                              onClick={() => firstReminder!.action!()}
                              className="mt-2 inline-flex items-center gap-1 px-3 py-1 rounded-full text-[12px] font-bold text-white"
                              style={{ backgroundColor: CN.accent, fontFamily: CN.fontRounded }}
                            >
                              {firstReminder!.actionLabel}
                              <ChevronRight className="w-3 h-3" />
                            </button>
                          )}
                        </div>
                      </motion.div>
                    )}
                  </AnimatePresence>
                </div>
              )}

              <NookCircleButton
                size={44}
                onClick={toggleTheme}
                aria-label="Đổi giao diện"
                style={{ border: `1px solid ${CN.hairline}` }}
              >
                {theme === "dark" ? (
                  <IcoDockSun className="w-[20px] h-[20px]" />
                ) : (
                  <IcoMatTrang className="w-[19px] h-[19px]" />
                )}
              </NookCircleButton>

              {canShowQrSync && (
                <NookCircleButton
                  size={44}
                  onClick={() => setShowQrSyncModal(true)}
                  aria-label={t("sync_qr_title")}
                  style={{ border: `1px solid ${CN.hairline}` }}
                >
                  <IcoQrScan className="w-[19px] h-[19px]" />
                </NookCircleButton>
              )}
            </div>
          </div>

          {/* Row 2 on Today: Collapsible borderless white Worker & Garden selector pills */}
          {isToday && !showSearchOverlay && (!khoanCalcType || khoanCalcType === "kg" || khoanCalcType === "sao_hecta") && (
            <div
              aria-hidden={!pillsVisible}
              className={cn(
                "pephan-pills-collapse grid transition-[grid-template-rows,opacity,transform,padding-top] duration-200 ease-out",
                pillsVisible
                  ? "grid-rows-[1fr] opacity-100 translate-y-0 pt-2.5 landscape:pt-1.5"
                  : "grid-rows-[0fr] opacity-0 -translate-y-2 pt-0 pointer-events-none",
              )}
            >
              <div className="overflow-hidden">
                <div className="flex gap-2.5 landscape:gap-2">
              <div
                data-tour-step="step-worker"
                className="pephan-worker-pill flex-1 min-w-0 rounded-[24px] px-3 py-2.5 flex items-center gap-2.5"
                style={{ backgroundColor: CN.surface, border: `1px solid ${CN.hairline}` }}
              >
                <div className={cn("shrink-0 transition-opacity", activeWorker ? "opacity-100" : "opacity-45")}>
                  <WorkerAvatarIcon size={36} workerId={activeWorker?.id ?? null} />
                </div>
                <div className="flex flex-col items-start min-w-0 flex-1">
                  <span
                    className="text-[11px] font-bold leading-none mb-1 truncate w-full text-left"
                    style={{ color: CN.secondary, fontFamily: CN.fontRounded }}
                  >
                    {workerHeaderLabel}
                  </span>
                  <span
                    className="text-[14px] font-extrabold truncate w-full text-left leading-tight"
                    style={{ color: activeWorker ? CN.ink : CN.tertiary, fontFamily: CN.fontRounded }}
                  >
                    {activeWorker?.name || t("not_selected")}
                  </span>
                  {wcLabel && (
                    <span className="text-[10.5px] font-bold leading-none mt-0.5" style={{ color: CN.accent }}>
                      {wcLabel}
                    </span>
                  )}
                </div>
              </div>

              <div
                data-tour-step="step-garden"
                className="pephan-worker-pill flex-1 min-w-0 rounded-[24px] px-3 py-2.5 flex items-center gap-2.5"
                style={{ backgroundColor: CN.surface, border: `1px solid ${CN.hairline}` }}
              >
                <div className={cn("shrink-0 transition-opacity", activeGarden ? "opacity-100" : "opacity-45")}>
                  <OwnerAvatarIcon size={36} ownerId={activeGarden?.id ?? null} />
                </div>
                <div className="flex flex-col items-start min-w-0 flex-1">
                  <span
                    className="text-[11px] font-bold leading-none mb-1 truncate w-full text-left"
                    style={{ color: CN.secondary, fontFamily: CN.fontRounded }}
                  >
                    {isKhoanSaoOrHo ? t("lc_owner_fallback") : isEffectiveLamCong ? t("garden_label_lc") : t("garden_label")}
                  </span>
                  <span
                    className="text-[14px] font-extrabold truncate w-full text-left leading-tight"
                    style={{ color: activeGarden ? CN.ink : CN.tertiary, fontFamily: CN.fontRounded }}
                  >
                    {activeGarden?.name || t("not_selected")}
                  </span>
                  </div>
                </div>
              </div>
              </div>
            </div>
          )}
        </header>

        {/* ── Main Scroll Area ──────────────────────────────────── */}
        <main
          ref={mainRef}
          className="flex-1 min-h-0 overflow-y-auto overflow-x-hidden overscroll-contain hide-scrollbar relative z-0"
          style={{
            backgroundColor: CN.canvas,
            paddingBottom: "calc(132px + var(--safe-bottom, 0px))",
          }}
        >
          <motion.div
            key={location}
            initial={{ opacity: 0.72, y: 4 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ duration: 0.11, ease: "easeOut" }}
            className="min-h-full"
          >
            {children}
          </motion.div>
        </main>

        {/* ── Signature Corner Nook Split Floating Dock ────────── */}
        <motion.nav
          aria-hidden={isModalOpen}
          className={cn(
            "pephan-dock fixed bottom-0 left-1/2 -translate-x-1/2 w-full max-w-md sm:max-w-xl md:max-w-2xl lg:max-w-3xl z-30 no-print px-5",
            isModalOpen && "hidden",
          )}
          animate={{ y: tabBarVisible && !isModalOpen ? 0 : 120 }}
          transition={{ type: "spring", damping: 28, stiffness: 300 }}
          style={{ paddingBottom: "max(14px, var(--safe-bottom, 0px))", willChange: "transform" }}
        >
          <div className="flex items-center gap-[10px]">
            {/* White Capsule with 4 Tabs */}
            <div
              className="pephan-dock-capsule flex-1 flex items-center rounded-full p-[6px]"
              style={{
                height: 64,
                backgroundColor: CN.surface,
                boxShadow: CN.dockShadow,
                border: `1px solid ${CN.hairline}`,
              }}
            >
              {dockTabs.map(({ path, label, Icon, tour }) => {
                const isActive = location === path;
                return (
                  <Link
                    key={path}
                    href={path}
                    {...(tour ? { "data-tour-step": tour } : {})}
                    className="pephan-dock-tab flex-1 h-[52px] rounded-full flex flex-col items-center justify-center gap-[3px] transition-all active:scale-[0.95] whitespace-nowrap min-w-0 px-1"
                    style={{
                      backgroundColor: isActive ? CN.canvas : "transparent",
                      color: isActive ? CN.ink : CN.tertiary,
                    }}
                  >
                    <Icon className="w-[21px] h-[21px] shrink-0" />
                    <span
                      className="text-[10.5px] font-bold leading-none truncate max-w-full"
                      style={{ fontFamily: CN.fontRounded }}
                    >
                      {label}
                    </span>
                  </Link>
                );
              })}
            </div>

            {/* Detached 64px Ink Circular Disc (Menu) + Tomato Dot */}
            <button
              onClick={() => setIsMenuSheetOpen(true)}
              className="pephan-dock-menu-btn relative rounded-full flex items-center justify-center shrink-0 transition-transform active:scale-[0.95]"
              style={{
                width: 64,
                height: 64,
                backgroundColor: isMenuSheetOpen ? CN.accent : CN.ink,
                color: CN.inkInverse,
                boxShadow: CN.dockShadow,
                border: `1px solid ${CN.hairline}`,
              }}
              aria-label={t("nav_menu")}
            >
              <LayoutGrid className="w-6 h-6" strokeWidth={2.2} />
              {!isMenuSheetOpen && (
                <span
                  className="absolute top-[2px] right-[2px] w-[14px] h-[14px] rounded-full"
                  style={{
                    backgroundColor: CN.accent,
                    boxShadow: `0 0 0 2.5px ${CN.canvas}`,
                    opacity: hasUnread ? 1 : 0.95,
                  }}
                  aria-hidden="true"
                />
              )}
            </button>
          </div>
        </motion.nav>

        {/* ── Worker Sheet ─────────────────────────────────────── */}
        <BottomSheet
          open={isWorkerSheetOpen}
          onClose={() => setIsWorkerSheetOpen(false)}
          title={
            isEffectiveLamCong
              ? wcLabel
                ? `${t("pick_worker_lc")} · ${wcLabel}`
                : t("pick_worker_lc")
              : isCustomJob
              ? t("pick_worker_khoan")
              : t("pick_worker")
          }
        >
          <div className="space-y-2">
            {(workers as any[])?.length ? (
              (workers as any[]).map((w: any) => {
                const selected = workerId === w.id;
                return (
                  <button
                    key={w.id}
                    onClick={() => selectWorker(w.id)}
                    className="w-full flex items-center gap-3.5 p-3 rounded-[22px] text-left transition-transform active:scale-[0.98]"
                    style={{
                      backgroundColor: selected ? CN.ink : CN.canvas,
                      color: selected ? CN.inkInverse : CN.ink,
                    }}
                  >
                    <WorkerAvatarIcon size={40} inverted={selected} workerId={w.id} />
                    <span
                      className="flex-1 text-[15px] font-bold truncate"
                      style={{ fontFamily: CN.fontRounded }}
                    >
                      {w.name}
                    </span>
                    {selected && (
                      <span
                        className="w-6 h-6 rounded-full flex items-center justify-center shrink-0"
                        style={{ backgroundColor: CN.accent, color: "#FFFFFF" }}
                      >
                        <CheckCircle className="w-4 h-4" />
                      </span>
                    )}
                  </button>
                );
              })
            ) : (
              <div className="text-center py-10 space-y-2">
                <p className="font-bold text-[15px]" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                  {isEffectiveLamCong ? t("no_workers_lc") : isCustomJob ? t("no_workers_khoan") : t("no_workers")}
                </p>
                <p className="text-[13px]" style={{ color: CN.secondary }}>{t("add_in_settings")}</p>
              </div>
            )}
          </div>
        </BottomSheet>

        {/* ── Garden Sheet ─────────────────────────────────────── */}
        <BottomSheet
          open={isGardenSheetOpen}
          onClose={() => setIsGardenSheetOpen(false)}
          title={isEffectiveLamCong ? t("pick_garden_lc") : t("pick_garden")}
        >
          <div className="space-y-2">
            {(gardenOwners as any[])?.length ? (
              (gardenOwners as any[]).map((g: any) => {
                const selected = gardenOwnerId === g.id;
                return (
                  <button
                    key={g.id}
                    onClick={() => selectGarden(g.id)}
                    className="w-full flex items-center gap-3.5 p-3 rounded-[22px] text-left transition-transform active:scale-[0.98]"
                    style={{
                      backgroundColor: selected ? CN.ink : CN.canvas,
                      color: selected ? CN.inkInverse : CN.ink,
                    }}
                  >
                    <OwnerAvatarIcon size={40} onWell={selected} ownerId={g.id} />
                    <span
                      className="flex-1 text-[15px] font-bold truncate"
                      style={{ fontFamily: CN.fontRounded }}
                    >
                      {g.name}
                    </span>
                    {selected && (
                      <span
                        className="w-6 h-6 rounded-full flex items-center justify-center shrink-0"
                        style={{ backgroundColor: CN.accent, color: "#FFFFFF" }}
                      >
                        <CheckCircle className="w-4 h-4" />
                      </span>
                    )}
                  </button>
                );
              })
            ) : (
              <div className="text-center py-10 space-y-2">
                <p className="font-bold text-[15px]" style={{ color: CN.ink, fontFamily: CN.fontRounded }}>
                  {isLamCong ? t("no_gardens_lc") : t("no_gardens")}
                </p>
                <p className="text-[13px]" style={{ color: CN.secondary }}>{t("add_in_settings")}</p>
              </div>
            )}
          </div>
        </BottomSheet>

        {/* ── Menu Sheet ───────────────────────────────────────── */}
        <AnimatePresence>
          {isMenuSheetOpen && (
            <>
              <motion.div
                initial={{ opacity: 0 }}
                animate={{ opacity: 1 }}
                exit={{ opacity: 0 }}
                transition={{ duration: 0.16 }}
                onClick={() => setIsMenuSheetOpen(false)}
                className="fixed inset-0 z-40 no-print"
                style={{ backgroundColor: "rgba(21, 23, 28, 0.38)", backdropFilter: "blur(4px)" }}
              />
              <motion.div
                initial={{ y: "100%" }}
                animate={{ y: 0 }}
                exit={{ y: "100%" }}
                transition={{ type: "spring", damping: 28, stiffness: 320 }}
                className="fixed bottom-0 left-1/2 -translate-x-1/2 w-full max-w-md sm:max-w-lg md:max-w-xl max-h-[88dvh] landscape:max-h-[92dvh] overflow-y-auto hide-scrollbar z-50 no-print"
                style={{
                  backgroundColor: CN.surface,
                  borderRadius: "30px 30px 0 0",
                  boxShadow: "0 -10px 32px rgba(21, 23, 28, 0.12)",
                  paddingBottom: "calc(1.5rem + var(--safe-bottom, 0px))",
                }}
              >
                <div className="flex justify-center pt-3 pb-2">
                  <div className="w-10 h-1.5 rounded-full" style={{ backgroundColor: CN.well }} />
                </div>

                <div className="px-5 pt-1 pb-4 flex flex-col gap-3">
                  {/* Ink Greeting Card */}
                  <div
                    className="flex items-center gap-3.5 rounded-[26px] p-4"
                    style={{ backgroundColor: CN.cardInkBg, color: CN.cardInkFg }}
                  >
                    <input
                      ref={profileAvatarInputRef}
                      type="file"
                      accept="image/*"
                      className="hidden"
                      onChange={handleProfileAvatarChange}
                    />
                    <button
                      type="button"
                      onClick={() => {
                        sound.tap();
                        profileAvatarInputRef.current?.click();
                      }}
                      aria-label={t("avatar_pick_photo")}
                      title={t("avatar_pick_photo")}
                      className="relative rounded-full shrink-0 overflow-hidden transition-transform active:scale-95 cursor-pointer"
                      style={{ width: 48, height: 48, backgroundColor: CN.cardInkFg }}
                    >
                      {profileAvatar ? (
                        <img
                          src={profileAvatar}
                          alt=""
                          className="w-full h-full object-cover pointer-events-none select-none"
                          draggable={false}
                        />
                      ) : (
                        <WorkerAvatarIcon
                          size={48}
                          bgColor={CN.cardInkFg}
                          iconColor={CN.cardInkBg}
                        />
                      )}
                    </button>
                    <div className="flex-1 min-w-0">
                      {isEditingName ? (
                        <div className="flex items-center gap-2">
                          <input
                            autoFocus
                            value={editNameDraft}
                            onChange={e => setEditNameDraft(e.target.value)}
                            onKeyDown={e => {
                              if (e.key === "Enter") {
                                const v = editNameDraft.trim();
                                if (v) { localStorage.setItem(PROFILE_NAME_KEY, v); setProfileName(v); }
                                else { localStorage.removeItem(PROFILE_NAME_KEY); setProfileName(""); }
                                window.dispatchEvent(new Event("pephan:nickname-changed"));
                                setIsEditingName(false);
                              }
                              if (e.key === "Escape") setIsEditingName(false);
                            }}
                            placeholder={t("profile_name_ph")}
                            className="flex-1 rounded-full px-3.5 py-1.5 text-[16px] font-bold min-w-0"
                            style={{ backgroundColor: "rgba(255,255,255,0.14)", color: "#FFFFFF" }}
                          />
                          <button
                            onClick={() => {
                              const v = editNameDraft.trim();
                              if (v) { localStorage.setItem(PROFILE_NAME_KEY, v); setProfileName(v); }
                              else { localStorage.removeItem(PROFILE_NAME_KEY); setProfileName(""); }
                              window.dispatchEvent(new Event("pephan:nickname-changed"));
                              setIsEditingName(false);
                            }}
                            className="px-3.5 py-1.5 rounded-full text-white text-[13px] font-bold shrink-0"
                            style={{ backgroundColor: CN.accent, fontFamily: CN.fontRounded }}
                          >
                            {t("profile_name_save")}
                          </button>
                        </div>
                      ) : (
                        <button
                          className="w-full text-left active:opacity-80"
                          onClick={() => { setEditNameDraft(profileName); setIsEditingName(true); }}
                        >
                          <p
                            className="font-extrabold text-[17px] truncate leading-tight"
                            style={{ fontFamily: CN.fontRounded, color: CN.cardInkFg }}
                          >
                            {t("menu_greeting")}
                            {profileName.trim() ? `, ${profileName.trim()}` : ""}
                          </p>
                          <p className="text-[12.5px] mt-0.5" style={{ color: CN.cardInkMuted }}>
                            {t("menu_greeting_sub")}
                          </p>
                        </button>
                      )}
                    </div>
                  </div>

                  {/* Clean borderless well menu items */}
                  <div className="space-y-2">
                    {[
                      {
                        icon: <IcoCaiDat className="w-[21px] h-[21px]" />,
                        label: t("menu_profile"),
                        path: "/settings",
                      },
                      {
                        icon: <IcoSliders className="w-[21px] h-[21px]" />,
                        label: t("menu_app_settings"),
                        path: "/app-settings",
                      },
                      {
                        icon: <IcoThongTin className="w-[21px] h-[21px]" />,
                        label: t("menu_about_app"),
                        path: "/about",
                      },
                    ].map(item => (
                      <button
                        key={item.path}
                        onClick={() => {
                          setIsMenuSheetOpen(false);
                          navigate(item.path);
                        }}
                        className="w-full flex items-center gap-3.5 px-4 py-3.5 rounded-[22px] text-left transition-transform active:scale-[0.98]"
                        style={{ backgroundColor: CN.canvas, color: CN.ink }}
                      >
                        <div
                          className="w-10 h-10 rounded-full flex items-center justify-center shrink-0"
                          style={{ backgroundColor: CN.surface, color: CN.ink }}
                        >
                          {item.icon}
                        </div>
                        <span
                          className="flex-1 font-bold text-[15px]"
                          style={{ fontFamily: CN.fontRounded }}
                        >
                          {item.label}
                        </span>
                        <ChevronRight className="w-4 h-4 shrink-0" style={{ color: CN.tertiary }} />
                      </button>
                    ))}
                  </div>
                </div>
              </motion.div>
            </>
          )}
        </AnimatePresence>

        {/* ── Search Overlay ───────────────────────────────────── */}
        <AnimatePresence>
          {showSearchOverlay && (
            <>
              <motion.div
                initial={{ opacity: 0 }}
                animate={{ opacity: 1 }}
                exit={{ opacity: 0 }}
                transition={{ duration: 0.16 }}
                className="fixed inset-0 z-[90]"
                style={{
                  backdropFilter: "blur(4px)",
                  WebkitBackdropFilter: "blur(4px)",
                  backgroundColor: "rgba(21, 23, 28, 0.36)",
                }}
                onClick={() => setShowSearchOverlay(false)}
              />
              <motion.div
                initial={{ opacity: 0, y: 24 }}
                animate={{ opacity: 1, y: 0 }}
                exit={{ opacity: 0, y: 24 }}
                transition={{ type: "spring", damping: 30, stiffness: 340 }}
                className="fixed left-1/2 -translate-x-1/2 w-full max-w-md sm:max-w-xl md:max-w-2xl lg:max-w-3xl bottom-0 z-[100] flex flex-col overflow-hidden"
                style={{
                  top: "calc(68px + var(--safe-top, 0px))",
                  backgroundColor: CN.canvas,
                  borderRadius: "30px 30px 0 0",
                  boxShadow: "0 -10px 32px rgba(21, 23, 28, 0.14)",
                }}
              >
                <div className="flex justify-center pt-3 pb-1 shrink-0">
                  <div className="w-10 h-1.5 rounded-full" style={{ backgroundColor: CN.well }} />
                </div>
                <div className="flex items-center justify-between gap-3 px-5 pt-2 pb-2 shrink-0">
                  <div className="flex items-center gap-2.5 min-w-0">
                    <div
                      className="w-10 h-10 rounded-full flex items-center justify-center shrink-0"
                      style={{ backgroundColor: CN.surface, color: CN.ink }}
                    >
                      <IcoSearch className="w-[18px] h-[18px]" />
                    </div>
                    <span
                      className="text-[19px] font-extrabold tracking-[-0.02em] truncate"
                      style={{ color: CN.ink, fontFamily: CN.fontRounded }}
                    >
                      {t("search_placeholder")}
                    </span>
                  </div>
                  <NookCircleButton
                    size={40}
                    tone="surface"
                    onClick={() => setShowSearchOverlay(false)}
                    aria-label="Đóng tìm kiếm"
                  >
                    <IcoClose className="w-[17px] h-[17px]" />
                  </NookCircleButton>
                </div>
                <div className="flex-1 overflow-y-auto hide-scrollbar px-1">
                  <SearchPage onClose={() => setShowSearchOverlay(false)} />
                </div>
              </motion.div>
            </>
          )}
        </AnimatePresence>

        {/* ── QR Data Sync & Document OCR Modal (Hái khoán only) ── */}
        {canShowQrSync && showQrSyncModal && (
          <Suspense fallback={null}>
            <QrDataSyncModal
              open={showQrSyncModal}
              onClose={() => setShowQrSyncModal(false)}
              jobType={jobType}
              calcType={khoanCalcType ?? null}
              defaultWorkerId={workerId}
              defaultOwnerId={gardenOwnerId}
            />
          </Suspense>
        )}
      </div>
    </div>
  );
}
