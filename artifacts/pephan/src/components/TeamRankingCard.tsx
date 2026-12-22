import { useMemo } from "react";
import { motion } from "framer-motion";
import { IcoTrophy } from "@/components/icons/AppIcons";
import { useLocalData } from "@/hooks/use-local-data";
import { useAppState } from "@/hooks/use-app-state";
import { CN } from "@/theme/cornerNook";
import { WorkerAvatarIcon } from "@/components/SwitchFAB";
import { KEYS, userKeys } from "@/lib/storage-keys";
import { getRecordPrice, getRecordCoopCount } from "@/lib/local-db";
import { useT } from "@/hooks/use-language";

type RankedTeam = {
  workerId: number;
  name: string;
  kg: number;
  income: number;
};

type Props = {
  selectedDate: string;
  jobType: string | null;
  calcType: string | null;
  activeWorkerId: number | null;
  activeGardenOwnerId: number | null;
  liveDailyTotalKg: number;
  activeSelectedPrice: number | null;
};

function getUid(): string {
  try {
    return localStorage.getItem(KEYS.currentUid) || "guest";
  } catch {
    return "guest";
  }
}

function getWorkerPricePerKg(
  uid: string,
  workerId: number,
  activeWorkerId: number | null,
  activeSelectedPrice: number | null
): number {
  if (workerId === activeWorkerId && activeSelectedPrice && activeSelectedPrice > 0) {
    return activeSelectedPrice;
  }
  try {
    const saved = localStorage.getItem(userKeys.price(uid, workerId));
    const parsed = saved ? parseFloat(saved) : NaN;
    if (Number.isFinite(parsed) && parsed > 0) return parsed;
  } catch {}
  return activeSelectedPrice && activeSelectedPrice > 0 ? activeSelectedPrice : 0;
}

function formatMoney(amount: number): string {
  const rounded = Math.round(amount);
  if (rounded >= 10_000_000) {
    return `${(rounded / 1_000_000).toLocaleString("vi-VN", { maximumFractionDigits: 1 })}tr`;
  }
  return `${rounded.toLocaleString("vi-VN")}đ`;
}

function RankColumnPanel({
  title,
  items,
  activeWorkerId,
  accentLabel,
}: {
  title: string;
  items: RankedTeam[];
  activeWorkerId: number | null;
  accentLabel?: boolean;
}) {
  const t = useT();
  const maxKg = items.length > 0 ? Math.max(...items.map((i) => i.kg), 1) : 1;

  return (
    <div
      className="flex-1 min-w-0 rounded-[22px] p-2.5 flex flex-col"
      style={{ backgroundColor: CN.canvas }}
    >
      <div className="flex items-center justify-between gap-1 mb-2 px-0.5">
        <span
          className="text-[11.5px] font-extrabold truncate"
          style={{
            color: accentLabel ? CN.accent : CN.ink,
            fontFamily: CN.fontRounded,
          }}
        >
          {title}
        </span>
        {items.length > 0 && (
          <span
            className="text-[9.5px] font-bold px-1.5 py-0.5 rounded-full tabular-nums shrink-0"
            style={{
              backgroundColor: CN.surface,
              color: CN.secondary,
              fontFamily: CN.fontRounded,
            }}
          >
            {items.length} {t("doi_label").toLowerCase()}
          </span>
        )}
      </div>

      {items.length === 0 ? (
        <div className="flex-1 min-h-[140px] flex items-center justify-center px-2 text-center">
          <span
            className="text-[11px] font-semibold"
            style={{ color: CN.tertiary, fontFamily: CN.fontRounded }}
          >
            {t("team_ranking_empty")}
          </span>
        </div>
      ) : (
        <div className="overflow-x-auto hide-scrollbar pb-0.5">
          <div className="flex items-end gap-1.5 min-w-max h-[158px] pt-1">
            {items.map((item, idx) => {
              const rank = idx + 1;
              const isTop = rank === 1;
              const isActive = item.workerId === activeWorkerId;
              const barHeight = Math.max(22, Math.round((item.kg / maxKg) * 78));
              const barBg = isTop
                ? CN.accent
                : rank === 2
                  ? CN.ink
                  : CN.well;

              return (
                <div
                  key={item.workerId}
                  className="flex flex-col items-center justify-end w-[58px] shrink-0 h-full"
                >
                  <div className="flex flex-col items-center mb-1">
                    <span
                      className="text-[9px] font-black leading-none mb-0.5 tabular-nums"
                      style={{
                        color: isTop ? CN.accent : CN.secondary,
                        fontFamily: CN.fontRounded,
                      }}
                    >
                      #{rank}
                    </span>
                    <div
                      className="rounded-full"
                      style={{
                        boxShadow: isActive
                          ? `0 0 0 1.5px ${CN.canvas}, 0 0 0 3px ${isTop ? CN.accent : CN.ink}`
                          : "none",
                      }}
                    >
                      <WorkerAvatarIcon size={24} workerId={item.workerId} />
                    </div>
                  </div>

                  <motion.div
                    initial={{ height: 0 }}
                    animate={{ height: barHeight }}
                    transition={{ duration: 0.35, ease: "easeOut" }}
                    className="w-9 rounded-t-[10px] flex items-start justify-center pt-1 shrink-0"
                    style={{ backgroundColor: barBg }}
                  >
                    <span
                      className="text-[8.5px] font-extrabold leading-none tabular-nums"
                      style={{
                        color: isTop || rank === 2 ? "#FFFFFF" : CN.ink,
                        fontFamily: CN.fontRounded,
                      }}
                    >
                      {Math.round(item.kg)}
                    </span>
                  </motion.div>

                  <div
                    className="w-full pt-1 flex flex-col items-center border-t"
                    style={{ borderColor: CN.hairline }}
                  >
                    <span
                      className="text-[9.5px] font-extrabold leading-tight truncate max-w-full"
                      style={{
                        color: isTop ? CN.accent : CN.ink,
                        fontFamily: CN.fontRounded,
                      }}
                      title={item.name}
                    >
                      {item.name}
                    </span>
                    <span
                      className="text-[9px] font-bold leading-tight tabular-nums whitespace-nowrap"
                      style={{ color: CN.ink, fontFamily: CN.fontRounded }}
                    >
                      {item.kg.toLocaleString("vi-VN", { maximumFractionDigits: 1 })} kg
                    </span>
                    <span
                      className="text-[8.5px] font-semibold leading-tight tabular-nums whitespace-nowrap"
                      style={{ color: CN.secondary, fontFamily: CN.fontRounded }}
                    >
                      {formatMoney(item.income)}
                    </span>
                  </div>
                </div>
              );
            })}
          </div>
        </div>
      )}
    </div>
  );
}

export function TeamRankingCard({
  selectedDate,
  jobType,
  calcType,
  activeWorkerId,
  activeGardenOwnerId,
  liveDailyTotalKg,
  activeSelectedPrice,
}: Props) {
  const { allRecords, workers } = useLocalData();
  const { jobType: stateJobType } = useAppState();
  const t = useT();
  const targetJobType = jobType ?? stateJobType ?? "hai_ca_phe";
  const targetCalcType = calcType ?? null;

  const { todayRanks, totalRanks } = useMemo(() => {
    const uid = getUid();
    const workerNameMap = new Map<number, string>();
    workers.forEach((w) => workerNameMap.set(w.id, w.name));

    const todayMap = new Map<number, { kg: number; income: number }>();
    const totalMap = new Map<number, { kg: number; income: number }>();
    let savedActiveTodayKg = 0;
    let savedActiveTodayIncome = 0;
    let activeTodayCoopCount = 1;

    allRecords.forEach((r) => {
      const rJob = r.jobType || "hai_ca_phe";
      if (rJob !== targetJobType) return;
      if (targetCalcType !== null && (r.calcType ?? null) !== targetCalcType) return;
      if (!workerNameMap.has(r.workerId)) return;

      const kg = Number(r.totalKg) || 0;
      if (kg <= 0) return;

      const fallbackPrice = getWorkerPricePerKg(
        uid,
        r.workerId,
        activeWorkerId,
        activeSelectedPrice
      );
      const recPrice = getRecordPrice(r, fallbackPrice);
      const coopCount = getRecordCoopCount(r);
      const recIncome = Math.round((kg * recPrice * 1000) / coopCount);

      // Tổng hợp: sum across ALL garden owners
      const prevTotal = totalMap.get(r.workerId) ?? { kg: 0, income: 0 };
      totalMap.set(r.workerId, { kg: prevTotal.kg + kg, income: prevTotal.income + recIncome });

      // Hôm nay: keep scoped to the currently selected garden owner (if any)
      const matchesGarden = activeGardenOwnerId === null || r.gardenOwnerId === activeGardenOwnerId;
      if (r.date === selectedDate && matchesGarden) {
        const prevToday = todayMap.get(r.workerId) ?? { kg: 0, income: 0 };
        todayMap.set(r.workerId, { kg: prevToday.kg + kg, income: prevToday.income + recIncome });
        if (r.workerId === activeWorkerId) {
          savedActiveTodayKg += kg;
          savedActiveTodayIncome += recIncome;
          activeTodayCoopCount = coopCount;
        }
      }
    });

    // Reflect live unsaved edits for the currently selected worker & garden on Today
    if (activeWorkerId !== null && activeGardenOwnerId !== null) {
      const livePrice = getWorkerPricePerKg(uid, activeWorkerId, activeWorkerId, activeSelectedPrice);
      const delta = liveDailyTotalKg - savedActiveTodayKg;
      const nextToday = Math.max(0, liveDailyTotalKg);
      const nextTodayIncome = Math.round((nextToday * livePrice * 1000) / activeTodayCoopCount);
      if (nextToday > 0) todayMap.set(activeWorkerId, { kg: nextToday, income: nextTodayIncome });
      else todayMap.delete(activeWorkerId);

      const prevTotal = totalMap.get(activeWorkerId) ?? { kg: 0, income: 0 };
      const nextTotal = Math.max(0, prevTotal.kg + delta);
      const nextTotalIncome = Math.max(0, prevTotal.income - savedActiveTodayIncome + nextTodayIncome);
      if (nextTotal > 0) totalMap.set(activeWorkerId, { kg: nextTotal, income: nextTotalIncome });
      else totalMap.delete(activeWorkerId);
    }

    const buildList = (map: Map<number, { kg: number; income: number }>): RankedTeam[] =>
      Array.from(map.entries())
        .filter(([, agg]) => agg.kg > 0)
        .map(([wId, agg]) => ({
          workerId: wId,
          name: workerNameMap.get(wId) || `#${wId}`,
          kg: Math.round(agg.kg * 10) / 10,
          income: agg.income,
        }))
        .sort((a, b) => b.kg - a.kg || b.income - a.income);

    return {
      todayRanks: buildList(todayMap),
      totalRanks: buildList(totalMap),
    };
  }, [
    allRecords,
    workers,
    targetJobType,
    targetCalcType,
    activeGardenOwnerId,
    selectedDate,
    activeWorkerId,
    liveDailyTotalKg,
    activeSelectedPrice,
  ]);

  return (
    <div
      className="rounded-[28px] p-3.5 space-y-2.5"
      style={{ backgroundColor: CN.surface }}
    >
      <div className="flex items-center justify-between px-1">
        <div className="flex items-center gap-2">
          <div
            className="w-7 h-7 rounded-full flex items-center justify-center shrink-0"
            style={{ backgroundColor: CN.accentSoft, color: CN.accent }}
          >
            <IcoTrophy className="w-4 h-4" />
          </div>
          <h3
            className="text-[15px] font-extrabold tracking-[-0.015em]"
            style={{ color: CN.ink, fontFamily: CN.fontRounded }}
          >
            {t("team_ranking_title")}
          </h3>
        </div>
        {todayRanks.length > 0 && (
          <span
            className="text-[10.5px] font-bold px-2 py-0.5 rounded-full truncate max-w-[140px]"
            style={{
              backgroundColor: CN.well,
              color: CN.secondary,
              fontFamily: CN.fontRounded,
            }}
          >
            {t("ranking_leader_label")}: {todayRanks[0].name}
          </span>
        )}
      </div>

      <div className="grid grid-cols-2 gap-2">
        <RankColumnPanel
          title={t("legend_today")}
          items={todayRanks}
          activeWorkerId={activeWorkerId}
          accentLabel
        />
        <RankColumnPanel
          title={t("tong_label")}
          items={totalRanks}
          activeWorkerId={activeWorkerId}
        />
      </div>
    </div>
  );
}
