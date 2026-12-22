import { useT } from "@/hooks/use-language";
import { CN } from "@/theme/cornerNook";
import { PephanLogoMark } from "@/components/corner-nook/PephanLogoMark";

const DEVELOPER_NAME = "Jeremy S.M Hendrawan";

function DeveloperAvatarIcon({ size = 46 }: { size?: number }) {
  const iconSize = Math.round(size * 0.54);
  const badgeSize = Math.round(size * 0.42);
  const badgeIconSize = Math.round(badgeSize * 0.58);
  return (
    <span className="relative inline-flex shrink-0" style={{ width: size, height: size }}>
      <span
        className="w-full h-full rounded-full flex items-center justify-center"
        style={{ backgroundColor: CN.ink, color: CN.inkInverse }}
      >
        <svg width={iconSize} height={iconSize} viewBox="0 0 24 24" fill="none">
          <circle cx="12" cy="8" r="4.5" fill="currentColor" />
          <path d="M4.5 20.5C4.5 16.63 7.86 13.5 12 13.5C16.14 13.5 19.5 16.63 19.5 20.5" fill="currentColor" />
        </svg>
      </span>
      <span
        className="absolute -bottom-0.5 -right-0.5 rounded-full flex items-center justify-center"
        style={{
          width: badgeSize,
          height: badgeSize,
          backgroundColor: CN.accent,
          color: "#FFFFFF",
          boxShadow: `0 0 0 2.5px ${CN.surface}`,
        }}
      >
        <svg width={badgeIconSize} height={badgeIconSize} viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.8" strokeLinecap="round" strokeLinejoin="round">
          <path d="M8.5 7.5L4 12l4.5 4.5" />
          <path d="M15.5 7.5L20 12l-4.5 4.5" />
        </svg>
      </span>
    </span>
  );
}

export default function AboutPage() {
  const t = useT();

  return (
    <div
      className="flex flex-col min-h-full px-5 pb-28 pt-4 space-y-4"
      style={{ background: CN.canvas }}
    >
      {/* Hero App Card: App Name + Version */}
      <div
        className="relative overflow-hidden flex flex-col items-center text-center px-6 py-8 gap-4 rounded-[30px]"
        style={{ background: CN.cardInkBg, color: CN.cardInkFg }}
      >
        <PephanLogoMark size={68} variant="light" />

        <div className="space-y-2.5 flex flex-col items-center">
          <h1
            className="text-[32px] font-extrabold leading-none tracking-[-0.03em]"
            style={{ fontFamily: CN.fontRounded, color: CN.cardInkFg }}
          >
            PEPHAN
          </h1>
          <span
            className="inline-block text-[12px] font-bold px-3.5 py-1.5 rounded-full"
            style={{
              background: "rgba(255,255,255,0.14)",
              color: CN.cardInkFg,
              fontFamily: CN.fontRounded,
            }}
          >
            {t("about_version")}
          </span>
        </div>
      </div>

      {/* Developer Card */}
      <div
        className="rounded-[26px] p-4 flex items-center gap-3.5"
        style={{ background: CN.surface }}
      >
        <DeveloperAvatarIcon size={46} />
        <div className="min-w-0">
          <p
            className="text-[12px] font-medium"
            style={{ color: CN.secondary, fontFamily: CN.fontBody }}
          >
            {t("about_author_role")}
          </p>
          <p
            className="font-bold text-[16px] truncate mt-0.5"
            style={{ color: CN.ink, fontFamily: CN.fontRounded }}
          >
            {DEVELOPER_NAME}
          </p>
        </div>
      </div>
    </div>
  );
}
