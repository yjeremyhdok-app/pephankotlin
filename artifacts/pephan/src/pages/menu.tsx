import { useState, useEffect, useRef } from "react";
import { ChevronRight } from "lucide-react";
import { useT } from "@/hooks/use-language";
import { useLocation } from "wouter";
import { IcoCaiDat, IcoThongTin, IcoSliders } from "@/components/icons/AppIcons";
import { motion } from "framer-motion";
import { sound } from "@/lib/sound";
import { CN } from "@/theme/cornerNook";
import { WorkerAvatarIcon } from "@/components/SwitchFAB";
import { useProfileAvatar, setProfileAvatar, compressImageToAvatar } from "@/lib/avatars";
import { toast } from "sonner";

function getNickname(): string | null {
  try { return localStorage.getItem("pephan_nickname") ?? null; } catch { return null; }
}

export default function MenuPage() {
  const t = useT();
  const [, navigate] = useLocation();
  const [nickname, setNickname] = useState<string | null>(getNickname);
  const profileAvatar = useProfileAvatar();
  const avatarInputRef = useRef<HTMLInputElement | null>(null);

  const handleAvatarChange = async (e: React.ChangeEvent<HTMLInputElement>) => {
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

  useEffect(() => {
    const sync = () => setNickname(getNickname());
    window.addEventListener("pephan:nickname-changed", sync);
    window.addEventListener("focus", sync);
    return () => {
      window.removeEventListener("pephan:nickname-changed", sync);
      window.removeEventListener("focus", sync);
    };
  }, []);

  const menuItems = [
    {
      icon: <IcoCaiDat className="w-6 h-6" />,
      label: t("menu_profile"),
      subtitle: t("settings_title") || "Tùy chỉnh hồ sơ",
      path: "/settings",
    },
    {
      icon: <IcoSliders className="w-6 h-6" />,
      label: t("menu_app_settings"),
      subtitle: t("app_settings_title") || "Giao diện & ngôn ngữ",
      path: "/app-settings",
    },
    {
      icon: <IcoThongTin className="w-6 h-6" />,
      label: t("menu_about_app"),
      subtitle: "Phiên bản & thông tin",
      path: "/about",
    },
  ];

  const greetingName = nickname?.trim() || "PEPHAN";

  return (
    <div
      className="flex flex-col min-h-full pb-32 pt-3 px-4 gap-3 landscape:flex-row landscape:flex-wrap landscape:pb-6 landscape:items-start"
      style={{ backgroundColor: CN.canvas, fontFamily: CN.fontBody }}
    >
      {/* ── Greeting card (Ink surface) ── */}
      <div className="w-full landscape:max-w-xs landscape:shrink-0">
        <motion.div
          role="button"
          tabIndex={0}
          whileTap={{ scale: 0.97, transition: { type: "spring", stiffness: 420 } }}
          onClick={() => {
            sound.tap();
            navigate("/settings");
          }}
          onKeyDown={(e) => {
            if (e.key === "Enter" || e.key === " ") {
              e.preventDefault();
              sound.tap();
              navigate("/settings");
            }
          }}
          className="w-full text-left rounded-[30px] p-5 flex items-center gap-4 cursor-pointer"
          style={{
            backgroundColor: CN.cardInkBg,
            color: CN.cardInkFg,
          }}
        >
          <input
            ref={avatarInputRef}
            type="file"
            accept="image/*"
            className="hidden"
            onChange={handleAvatarChange}
          />
          <button
            type="button"
            onClick={(e) => {
              e.stopPropagation();
              sound.tap();
              avatarInputRef.current?.click();
            }}
            aria-label={t("avatar_pick_photo")}
            title={t("avatar_pick_photo")}
            className="relative rounded-full shrink-0 overflow-hidden transition-transform active:scale-95 cursor-pointer"
            style={{ width: 56, height: 56, backgroundColor: CN.cardInkFg }}
          >
            {profileAvatar ? (
              <img
                src={profileAvatar}
                alt=""
                className="w-full h-full object-cover pointer-events-none select-none"
                draggable={false}
              />
            ) : (
              <WorkerAvatarIcon size={56} bgColor={CN.cardInkFg} iconColor={CN.cardInkBg} />
            )}
          </button>

          <div className="flex-1 min-w-0">
            <p
              className="font-extrabold text-[19px] leading-tight truncate tracking-[-0.015em]"
              style={{ color: CN.cardInkFg, fontFamily: CN.fontRounded }}
            >
              {t("menu_greeting")}{nickname ? `, ${nickname}` : ""}
            </p>
            <p
              className="text-[13px] font-medium mt-1 truncate"
              style={{ color: CN.cardInkMuted }}
            >
              {t("menu_greeting_sub")}
            </p>
          </div>

          <div
            className="w-10 h-10 rounded-full flex items-center justify-center shrink-0"
            style={{ backgroundColor: "rgba(255,255,255,0.12)" }}
          >
            <ChevronRight className="w-4.5 h-4.5" style={{ color: CN.cardInkFg }} />
          </div>
        </motion.div>
      </div>

      {/* ── Menu items ── */}
      <div className="flex flex-col gap-2.5 landscape:flex-1 landscape:min-w-0">
        {menuItems.map((item, i) => (
          <motion.button
            key={item.path}
            type="button"
            initial={{ opacity: 0, y: 12 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ delay: i * 0.04 }}
            whileTap={{ scale: 0.97, transition: { type: "spring", stiffness: 420 } }}
            onClick={() => {
              sound.tap();
              navigate(item.path);
            }}
            className="w-full text-left rounded-[26px] p-4 flex items-center gap-3.5 cursor-pointer"
            style={{ backgroundColor: CN.surface }}
          >
            <div
              className="w-12 h-12 rounded-full flex items-center justify-center shrink-0"
              style={{ backgroundColor: CN.well, color: CN.ink }}
            >
              {item.icon}
            </div>

            <div className="flex-1 min-w-0">
              <p
                className="font-extrabold text-[17px] leading-tight truncate"
                style={{ color: CN.ink, fontFamily: CN.fontRounded }}
              >
                {item.label}
              </p>
              <p
                className="text-[13px] font-medium truncate mt-0.5"
                style={{ color: CN.secondary }}
              >
                {item.subtitle}
              </p>
            </div>

            <div
              className="w-9 h-9 rounded-full flex items-center justify-center shrink-0"
              style={{ backgroundColor: CN.canvas, color: CN.secondary }}
            >
              <ChevronRight className="w-4 h-4" />
            </div>
          </motion.button>
        ))}
      </div>
    </div>
  );
}
