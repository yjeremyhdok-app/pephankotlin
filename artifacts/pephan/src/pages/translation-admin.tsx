import { useState, useMemo } from "react";
import { useLanguage } from "@/hooks/use-language";
import { translations, type TranslationKey } from "@/i18n/translations";
import { TRANSLATION_SECTIONS } from "@/i18n/translation-sections";
import {
  ArrowLeft,
  Search,
  X,
  RotateCcw,
  Copy,
  Check,
  AlertTriangle,
  ChevronDown,
  ChevronRight,
  ChevronsUpDown,
} from "lucide-react";
import { useLocation } from "wouter";
import { CN } from "@/theme/cornerNook";

type FilterMode = "all" | "changed" | "same_as_vi";

/** Include every single key from translations.vi, catching any newly added ungrouped keys automatically. */
const ALL_SECTIONS: Array<{ title: string; keys: TranslationKey[] }> = (() => {
  const seen = new Set<string>();
  const base = TRANSLATION_SECTIONS.map(sec => {
    const valid = sec.keys.filter(k => {
      if (seen.has(k) || !(k in translations.vi)) return false;
      seen.add(k);
      return true;
    });
    return { title: sec.title, keys: valid };
  }).filter(sec => sec.keys.length > 0);

  const extra = (Object.keys(translations.vi) as TranslationKey[]).filter(k => !seen.has(k));
  if (extra.length > 0) {
    base.push({ title: "Mục khác (chưa phân nhóm)", keys: extra });
  }
  return base;
})();

const TOTAL_KEYS = ALL_SECTIONS.reduce((sum, s) => sum + s.keys.length, 0);

export default function TranslationAdminPage() {
  const [, navigate] = useLocation();
  const { edeOverrides, setEdeOverride, clearEdeOverride, resetAllEdeOverrides } = useLanguage();
  const [search, setSearch] = useState("");
  const [filterMode, setFilterMode] = useState<FilterMode>("all");
  const [copied, setCopied] = useState(false);
  const [expanded, setExpanded] = useState<Record<string, boolean>>({});
  const [allExpanded, setAllExpanded] = useState(false);
  const [confirmReset, setConfirmReset] = useState(false);
  const [notice, setNotice] = useState<string | null>(null);

  const q = search.trim().toLowerCase();

  const changedCount = useMemo(
    () =>
      Object.entries(edeOverrides).filter(
        ([k, v]) => v !== undefined && v !== (translations.ede as Record<string, string>)[k],
      ).length,
    [edeOverrides],
  );

  const sameAsViCount = useMemo(() => {
    let n = 0;
    for (const sec of ALL_SECTIONS) {
      for (const k of sec.keys) {
        const vi = translations.vi[k] ?? "";
        const ede = edeOverrides[k] ?? translations.ede[k] ?? "";
        if (!ede.trim() || (vi.trim().length > 0 && ede.trim() === vi.trim())) n++;
      }
    }
    return n;
  }, [edeOverrides]);

  const filtered = useMemo(() => {
    return ALL_SECTIONS.map(sec => ({
      ...sec,
      keys: sec.keys.filter(k => {
        const vi = translations.vi[k] ?? "";
        const edeDefault = translations.ede[k] ?? "";
        const current = edeOverrides[k] ?? edeDefault;
        const isChanged = edeOverrides[k] !== undefined && edeOverrides[k] !== edeDefault;
        const isSameAsVi = !current.trim() || (vi.trim().length > 0 && current.trim() === vi.trim());

        if (filterMode === "changed" && !isChanged) return false;
        if (filterMode === "same_as_vi" && !isSameAsVi) return false;

        if (!q) return true;
        return (
          k.toLowerCase().includes(q) ||
          vi.toLowerCase().includes(q) ||
          current.toLowerCase().includes(q)
        );
      }),
    })).filter(sec => sec.keys.length > 0);
  }, [q, filterMode, edeOverrides]);

  const isFiltering = q.length > 0 || filterMode !== "all";

  const handleExport = () => {
    const entries = Object.entries(edeOverrides).filter(
      ([k, v]) => v !== undefined && v !== (translations.ede as Record<string, string>)[k],
    );
    if (entries.length === 0) {
      setNotice("Chưa có thay đổi nào để xuất.");
      setTimeout(() => setNotice(null), 2500);
      return;
    }
    const lines = entries.map(([k, v]) => `  ${k}: ${JSON.stringify(v)},`).join("\n");
    const output = `// Êđê overrides — ${new Date().toLocaleDateString("vi-VN")}\n{\n${lines}\n}`;
    navigator.clipboard
      .writeText(output)
      .then(() => {
        setCopied(true);
        setTimeout(() => setCopied(false), 2000);
      })
      .catch(() => {
        setNotice("Không thể truy cập clipboard.");
        setTimeout(() => setNotice(null), 2500);
      });
  };

  const handleReset = () => {
    if (!confirmReset) {
      setConfirmReset(true);
      setTimeout(() => setConfirmReset(false), 3000);
      return;
    }
    resetAllEdeOverrides();
    setConfirmReset(false);
  };

  const toggleSection = (title: string) => {
    setExpanded(prev => ({ ...prev, [title]: !(prev[title] ?? allExpanded) }));
  };

  const toggleExpandAll = () => {
    const next = !allExpanded;
    setAllExpanded(next);
    const map: Record<string, boolean> = {};
    for (const s of ALL_SECTIONS) map[s.title] = next;
    setExpanded(map);
  };

  const goBack = () => {
    if (window.history.length > 1) window.history.back();
    else navigate("/app-settings");
  };

  return (
    <div
      className="fixed inset-0 flex flex-col overflow-hidden"
      style={{
        backgroundColor: CN.canvas,
        fontFamily: CN.fontBody,
        paddingTop: "env(safe-area-inset-top, 0px)",
      }}
    >
      <div className="w-full max-w-2xl mx-auto flex-1 min-h-0 flex flex-col overflow-hidden">
        {/* Fixed header */}
        <div
          className="shrink-0 z-20 px-4 pt-3 pb-2.5 space-y-2.5"
          style={{ backgroundColor: CN.canvas }}
        >
          <div className="flex items-center gap-2">
            <button
              type="button"
              onClick={goBack}
              className="w-10 h-10 rounded-full flex items-center justify-center shrink-0 cursor-pointer active:scale-95 transition-transform"
              style={{ backgroundColor: CN.surface, color: CN.ink }}
              aria-label="Quay lại"
            >
              <ArrowLeft className="w-5 h-5" />
            </button>
            <div className="flex-1 min-w-0">
              <p
                className="font-extrabold text-[17px] leading-tight truncate"
                style={{ color: CN.ink, fontFamily: CN.fontRounded }}
              >
                Admin Translation (Êđê)
              </p>
              <p
                className="text-[11.5px] font-bold truncate tabular-nums"
                style={{
                  color: changedCount > 0 ? CN.accent : CN.secondary,
                  fontFamily: CN.fontRounded,
                }}
              >
                {TOTAL_KEYS} bản dịch · {changedCount} đã sửa
              </p>
            </div>
            <button
              type="button"
              onClick={handleExport}
              className="flex items-center gap-1.5 px-3 py-2 rounded-full text-[12px] font-extrabold shrink-0 cursor-pointer active:scale-95 transition-transform"
              style={{
                backgroundColor: changedCount > 0 ? CN.ink : CN.surface,
                color: changedCount > 0 ? CN.inkInverse : CN.secondary,
                fontFamily: CN.fontRounded,
              }}
            >
              {copied ? <Check className="w-3.5 h-3.5" /> : <Copy className="w-3.5 h-3.5" />}
              {copied ? "Đã copy!" : "Export"}
            </button>
            <button
              type="button"
              onClick={handleReset}
              className="flex items-center gap-1 px-3 py-2 rounded-full text-[12px] font-extrabold shrink-0 cursor-pointer active:scale-95 transition-transform"
              style={{
                backgroundColor: confirmReset ? CN.accent : CN.surface,
                color: confirmReset ? "#FFFFFF" : CN.secondary,
                fontFamily: CN.fontRounded,
              }}
            >
              <RotateCcw className="w-3.5 h-3.5" />
              {confirmReset ? "Chắc chắn?" : "Reset"}
            </button>
          </div>

          {/* Search */}
          <div className="relative">
            <Search
              className="absolute left-4 top-1/2 -translate-y-1/2 w-4 h-4"
              style={{ color: CN.tertiary }}
            />
            <input
              type="text"
              value={search}
              onChange={e => setSearch(e.target.value)}
              placeholder="Tìm key, tiếng Việt hoặc Êđê..."
              className="w-full pl-11 pr-10 py-2.5 rounded-full text-[14px] font-medium outline-none"
              style={{ backgroundColor: CN.surface, color: CN.ink }}
            />
            {search && (
              <button
                type="button"
                onClick={() => setSearch("")}
                className="absolute right-3 top-1/2 -translate-y-1/2 w-7 h-7 rounded-full flex items-center justify-center cursor-pointer"
                style={{ backgroundColor: CN.well, color: CN.secondary }}
                aria-label="Xoá tìm kiếm"
              >
                <X className="w-3.5 h-3.5" />
              </button>
            )}
          </div>

          {/* Filter pills + expand/collapse toggle */}
          <div className="flex items-center gap-1.5 overflow-x-auto hide-scrollbar pb-0.5">
            {(
              [
                { id: "all", label: `Tất cả (${TOTAL_KEYS})` },
                { id: "changed", label: `Đã sửa (${changedCount})` },
                { id: "same_as_vi", label: `Giống Việt (${sameAsViCount})` },
              ] as Array<{ id: FilterMode; label: string }>
            ).map(tab => {
              const active = filterMode === tab.id;
              return (
                <button
                  key={tab.id}
                  type="button"
                  onClick={() => setFilterMode(tab.id)}
                  className="px-3 py-1.5 rounded-full text-[12px] font-extrabold whitespace-nowrap shrink-0 cursor-pointer active:scale-95 transition-transform tabular-nums"
                  style={{
                    backgroundColor: active ? CN.ink : CN.surface,
                    color: active ? CN.inkInverse : CN.secondary,
                    fontFamily: CN.fontRounded,
                  }}
                >
                  {tab.label}
                </button>
              );
            })}
            {!isFiltering && (
              <button
                type="button"
                onClick={toggleExpandAll}
                className="ml-auto flex items-center gap-1 px-3 py-1.5 rounded-full text-[11.5px] font-extrabold whitespace-nowrap shrink-0 cursor-pointer active:scale-95 transition-transform"
                style={{
                  backgroundColor: CN.well,
                  color: CN.ink,
                  fontFamily: CN.fontRounded,
                }}
              >
                <ChevronsUpDown className="w-3.5 h-3.5" />
                {allExpanded ? "Thu gọn" : "Mở hết"}
              </button>
            )}
          </div>
        </div>

        {/* Scrollable body (notice + sections) */}
        <div
          className="flex-1 min-h-0 overflow-y-auto overscroll-y-contain hide-scrollbar"
          style={{
            WebkitOverflowScrolling: "touch",
            paddingBottom: "calc(2.5rem + env(safe-area-inset-bottom, 0px))",
          }}
        >
          {/* Notice */}
          <div
            className="mx-4 mt-1 mb-2 rounded-[22px] p-3 flex items-start gap-2.5"
            style={{ backgroundColor: CN.accentSoft }}
          >
            <AlertTriangle className="w-4 h-4 shrink-0 mt-0.5" style={{ color: CN.accent }} />
            <p className="text-[12px] font-medium leading-relaxed" style={{ color: CN.ink }}>
              {notice ??
                `Đã hiển thị đầy đủ ${ALL_SECTIONS.length} nhóm (${TOTAL_KEYS} mục). Mọi chỉnh sửa lưu ngay trên máy và áp dụng tức thì khi bật tiếng Êđê — bấm Export để sao chép gửi cập nhật.`}
            </p>
          </div>

          {/* Sections */}
          <div className="px-4 py-1.5 space-y-2">
          {filtered.length === 0 && (
            <div
              className="rounded-[26px] p-10 text-center"
              style={{ backgroundColor: CN.surface, color: CN.secondary }}
            >
              <Search className="w-8 h-8 mx-auto mb-2 opacity-50" />
              <p className="font-bold text-[14px]" style={{ fontFamily: CN.fontRounded }}>
                Không tìm thấy mục nào phù hợp
              </p>
            </div>
          )}

          {filtered.map(section => {
            const isOpen = isFiltering ? true : (expanded[section.title] ?? allExpanded);
            const changedInSection = section.keys.filter(
              k =>
                edeOverrides[k] !== undefined &&
                edeOverrides[k] !== (translations.ede as Record<string, string>)[k],
            ).length;

            return (
              <div
                key={section.title}
                className="rounded-[24px] overflow-hidden"
                style={{ backgroundColor: CN.surface }}
              >
                <button
                  type="button"
                  onClick={() => toggleSection(section.title)}
                  className="w-full flex items-center justify-between px-4 py-3 cursor-pointer"
                >
                  <div className="flex items-center gap-2 min-w-0">
                    <span
                      className="font-extrabold text-[14.5px] truncate"
                      style={{ color: CN.ink, fontFamily: CN.fontRounded }}
                    >
                      {section.title}
                    </span>
                    <span
                      className="text-[11.5px] font-bold tabular-nums shrink-0"
                      style={{ color: CN.tertiary, fontFamily: CN.fontRounded }}
                    >
                      {section.keys.length}
                    </span>
                    {changedInSection > 0 && (
                      <span
                        className="text-[10.5px] px-2 py-0.5 rounded-full font-extrabold shrink-0"
                        style={{
                          backgroundColor: CN.accentSoft,
                          color: CN.accent,
                          fontFamily: CN.fontRounded,
                        }}
                      >
                        {changedInSection} sửa
                      </span>
                    )}
                  </div>
                  {isOpen ? (
                    <ChevronDown className="w-4 h-4 shrink-0" style={{ color: CN.secondary }} />
                  ) : (
                    <ChevronRight className="w-4 h-4 shrink-0" style={{ color: CN.secondary }} />
                  )}
                </button>

                {isOpen && (
                  <div className="px-3 pb-3 space-y-2">
                    {section.keys.map(key => {
                      const viVal = translations.vi[key] ?? "";
                      const edeDefault = translations.ede[key] ?? "";
                      const current = edeOverrides[key] ?? edeDefault;
                      const isChanged =
                        edeOverrides[key] !== undefined && edeOverrides[key] !== edeDefault;
                      const isSame =
                        !current.trim() ||
                        (viVal.trim().length > 0 && current.trim() === viVal.trim());
                      const rows = Math.min(5, Math.max(1, Math.ceil(Math.max(current.length, viVal.length) / 28)));

                      return (
                        <div
                          key={key}
                          className="rounded-[18px] p-2.5"
                          style={{ backgroundColor: CN.canvas }}
                        >
                          <div className="flex items-center justify-between gap-2 mb-1.5 px-1">
                            <div className="flex items-center gap-1.5 min-w-0">
                              <code className="text-[10.5px] font-mono truncate" style={{ color: CN.secondary }}>
                                {key}
                              </code>
                              {isSame && !isChanged && (
                                <span
                                  className="text-[9.5px] font-extrabold px-1.5 py-0.5 rounded-full shrink-0"
                                  style={{ backgroundColor: CN.well, color: CN.secondary, fontFamily: CN.fontRounded }}
                                >
                                  Chưa dịch
                                </span>
                              )}
                            </div>
                            {isChanged && (
                              <button
                                type="button"
                                onClick={() => clearEdeOverride(key)}
                                className="text-[11px] font-bold flex items-center gap-0.5 shrink-0 cursor-pointer"
                                style={{ color: CN.accent, fontFamily: CN.fontRounded }}
                              >
                                <RotateCcw className="w-3 h-3" /> hoàn
                              </button>
                            )}
                          </div>

                          <div className="grid grid-cols-2 gap-2">
                            <div
                              className="rounded-[14px] p-2.5"
                              style={{ backgroundColor: CN.surface }}
                            >
                              <p
                                className="text-[9.5px] font-extrabold uppercase tracking-wide mb-0.5"
                                style={{ color: CN.tertiary, fontFamily: CN.fontRounded }}
                              >
                                Tiếng Việt
                              </p>
                              <p
                                className="text-[12px] leading-relaxed break-words"
                                style={{ color: CN.text }}
                              >
                                {viVal}
                              </p>
                            </div>

                            <div
                              className="rounded-[14px] p-2.5"
                              style={{ backgroundColor: isChanged ? CN.accentSoft : CN.well }}
                            >
                              <p
                                className="text-[9.5px] font-extrabold uppercase tracking-wide mb-0.5"
                                style={{
                                  color: isChanged ? CN.accent : CN.secondary,
                                  fontFamily: CN.fontRounded,
                                }}
                              >
                                Êđê {isChanged ? "✎" : ""}
                              </p>
                              <textarea
                                value={current}
                                onChange={e => setEdeOverride(key, e.target.value)}
                                rows={rows}
                                className="w-full text-[12px] leading-relaxed bg-transparent outline-none resize-y"
                                style={{ color: CN.ink }}
                                spellCheck={false}
                              />
                            </div>
                          </div>
                        </div>
                      );
                    })}
                  </div>
                )}
              </div>
            );
          })}
          </div>
        </div>
      </div>
    </div>
  );
}
