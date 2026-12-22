import { useId, type SVGProps } from "react";

type SvgProps = { className?: string; style?: React.CSSProperties; size?: number } & Omit<SVGProps<SVGSVGElement>, "style" | "className">;

/**
 * Shared Corner Nook Icon Wrapper
 * Flat rounded monochrome duotone SVGs (24x24, currentColor + soft tonal fill).
 * Zero gradients, zero drop shadows, zero glossy highlights.
 * Adapts cleanly to Light mode, Dark mode, active Ink pills, and Tomato badges.
 */
function CnIcon({ className = "w-6 h-6", style, size, strokeWidth = 2, children }: SvgProps & { strokeWidth?: number | string }) {
  return (
    <svg
      viewBox="0 0 24 24"
      width={size}
      height={size}
      className={className}
      style={style}
      fill="none"
      stroke="currentColor"
      strokeWidth={strokeWidth}
      strokeLinecap="round"
      strokeLinejoin="round"
      xmlns="http://www.w3.org/2000/svg"
    >
      {children}
    </svg>
  );
}

export function IcoDevCode(props: SvgProps) {
  return (
    <CnIcon {...props}>
      <rect x="3" y="4.5" width="18" height="15" rx="3.2" fill="currentColor" fillOpacity={0.12} />
      <path d="M9 10l-2.5 2 2.5 2M15 10l2.5 2-2.5 2M13 9.2l-2 5.6" />
    </CnIcon>
  );
}

export function IcoNguoi({ className = "w-6 h-6", style, size }: SvgProps) {
  return (
    <svg viewBox="0 0 24 24" width={size} height={size} className={className} style={style} fill="none" xmlns="http://www.w3.org/2000/svg">
      <circle cx="12" cy="8.1" r="4.3" fill="currentColor" />
      <path d="M4.2 20.2C4.2 16.05 7.69 13 12 13C16.31 13 19.8 16.05 19.8 20.2C19.8 20.64 19.44 21 19 21H5C4.56 21 4.2 20.64 4.2 20.2Z" fill="currentColor" />
    </svg>
  );
}

export function IcoThemNguoi({ className = "w-6 h-6", style, size }: SvgProps) {
  return (
    <svg viewBox="0 0 24 24" width={size} height={size} className={className} style={style} fill="none" xmlns="http://www.w3.org/2000/svg">
      <circle cx="9.6" cy="8.2" r="4.1" fill="currentColor" />
      <path d="M2.6 20.2C2.6 16.2 5.7 13.2 9.6 13.2C13.5 13.2 16.6 16.2 16.6 20.2C16.6 20.64 16.24 21 15.8 21H3.4C2.96 21 2.6 20.64 2.6 20.2Z" fill="currentColor" />
      <path d="M18.8 7.6v6M15.8 10.6h6" stroke="currentColor" strokeWidth="2.6" strokeLinecap="round" />
    </svg>
  );
}

export function IcoThemChu({ className = "w-6 h-6", style, size }: SvgProps) {
  return (
    <svg viewBox="0 0 24 24" width={size} height={size} className={className} style={style} fill="none" xmlns="http://www.w3.org/2000/svg">
      <circle cx="10.2" cy="9.4" r="4" fill="currentColor" />
      <path d="M3.2 20.4C3.2 16.6 6.3 13.8 10.2 13.8C14.1 13.8 17.2 16.6 17.2 20.4C17.2 20.73 16.93 21 16.6 21H3.8C3.47 21 3.2 20.73 3.2 20.4Z" fill="currentColor" />
      <path d="M14.4 7.2L15.4 4.2L17.4 6.1L19.4 3.6L21.2 6.8V10H14.4V7.2Z" fill="#FF5533" />
    </svg>
  );
}

export function IcoCaiDat({ className = "w-6 h-6", style, size }: SvgProps) {
  const maskId = useId();
  return (
    <svg viewBox="0 0 24 24" width={size} height={size} className={className} style={style} fill="none" xmlns="http://www.w3.org/2000/svg">
      <defs>
        <mask id={maskId}>
          <rect width="24" height="24" fill="white" />
          <circle cx="12" cy="12" r="3.4" fill="black" />
        </mask>
      </defs>
      <g mask={`url(#${maskId})`} fill="currentColor">
        <circle cx="12" cy="12" r="7.5" />
        <rect x="9.6" y="2.2" width="4.8" height="19.6" rx="1.9" />
        <rect x="9.6" y="2.2" width="4.8" height="19.6" rx="1.9" transform="rotate(45 12 12)" />
        <rect x="9.6" y="2.2" width="4.8" height="19.6" rx="1.9" transform="rotate(90 12 12)" />
        <rect x="9.6" y="2.2" width="4.8" height="19.6" rx="1.9" transform="rotate(135 12 12)" />
      </g>
    </svg>
  );
}

export function IcoThongTin({ className = "w-6 h-6", style, size }: SvgProps) {
  const maskId = useId();
  return (
    <svg viewBox="0 0 24 24" width={size} height={size} className={className} style={style} fill="none" xmlns="http://www.w3.org/2000/svg">
      <defs>
        <mask id={maskId}>
          <rect width="24" height="24" fill="white" />
          <circle cx="12" cy="7.9" r="1.45" fill="black" />
          <rect x="10.7" y="11" width="2.6" height="5.8" rx="1.3" fill="black" />
        </mask>
      </defs>
      <circle cx="12" cy="12" r="9.4" fill="currentColor" mask={`url(#${maskId})`} />
    </svg>
  );
}

export function IcoBaoMat({ className = "w-6 h-6", style, size }: SvgProps) {
  const maskId = useId();
  return (
    <svg viewBox="0 0 24 24" width={size} height={size} className={className} style={style} fill="none" xmlns="http://www.w3.org/2000/svg">
      <defs>
        <mask id={maskId}>
          <rect width="24" height="24" fill="white" />
          <path d="M8.8 11.9l2.2 2.2 4.3-4.3" stroke="black" strokeWidth="2.2" strokeLinecap="round" strokeLinejoin="round" />
        </mask>
      </defs>
      <path
        d="M12 2.8l7.4 2.8c.55.21.9.74.9 1.32v4.95c0 4.65-3.15 8.2-7.82 9.48a1.85 1.85 0 0 1-.96 0C6.85 20.07 3.7 16.52 3.7 11.87V6.92c0-.58.35-1.11.9-1.32L12 2.8Z"
        fill="currentColor"
        mask={`url(#${maskId})`}
      />
    </svg>
  );
}

export function IcoBaomatOff({ className = "w-6 h-6", style, size }: SvgProps) {
  const maskId = useId();
  return (
    <svg viewBox="0 0 24 24" width={size} height={size} className={className} style={style} fill="none" xmlns="http://www.w3.org/2000/svg">
      <defs>
        <mask id={maskId}>
          <rect width="24" height="24" fill="white" />
          <path d="M3.2 3.2L20.8 20.8" stroke="black" strokeWidth="4.4" strokeLinecap="round" />
        </mask>
      </defs>
      <path
        d="M12 2.8l7.4 2.8c.55.21.9.74.9 1.32v4.95c0 4.65-3.15 8.2-7.82 9.48a1.85 1.85 0 0 1-.96 0C6.85 20.07 3.7 16.52 3.7 11.87V6.92c0-.58.35-1.11.9-1.32L12 2.8Z"
        fill="currentColor"
        mask={`url(#${maskId})`}
      />
      <path d="M4.2 4.2L19.8 19.8" stroke="currentColor" strokeWidth="2.4" strokeLinecap="round" />
    </svg>
  );
}

export function IcoLichSu(props: SvgProps) {
  return (
    <CnIcon {...props}>
      <circle cx="12" cy="12" r="8.5" fill="currentColor" fillOpacity={0.1} stroke="none" />
      <path d="M3.8 12a8.2 8.2 0 1 0 2.4-5.8L4 8.4" />
      <path d="M4 4.5v3.9h3.9" />
      <path d="M12 7.8v4.4l2.8 1.8" />
    </CnIcon>
  );
}

export function IcoTinhTong(props: SvgProps) {
  return (
    <CnIcon {...props}>
      <rect x="3.5" y="13.5" width="4.2" height="7" rx="1.6" fill="currentColor" fillOpacity={0.16} />
      <rect x="9.9" y="8.5" width="4.2" height="12" rx="1.6" fill="currentColor" fillOpacity={0.22} />
      <rect x="16.3" y="4" width="4.2" height="16.5" rx="1.6" fill="currentColor" fillOpacity={0.85} />
    </CnIcon>
  );
}

export function IcoNha(props: SvgProps) {
  return (
    <CnIcon {...props}>
      <path
        d="M3.5 10.6L12 3.5l8.5 7.1V19a2 2 0 0 1-2 2h-13a2 2 0 0 1-2-2v-8.4Z"
        fill="currentColor"
        fillOpacity={0.14}
      />
      <path d="M9.5 21v-5.2a2.5 2.5 0 0 1 5 0V21" fill="currentColor" fillOpacity={0.2} />
    </CnIcon>
  );
}

export function IcoMenu(props: SvgProps) {
  return (
    <CnIcon {...props} strokeWidth={2.2}>
      <path d="M4.5 7h15M4.5 12h15M4.5 17h10.5" />
    </CnIcon>
  );
}

export function IcoHomNay(props: SvgProps) {
  return (
    <CnIcon {...props}>
      <rect x="3.5" y="5" width="17" height="15.5" rx="3.2" fill="currentColor" fillOpacity={0.12} />
      <path d="M3.5 9.8h17" />
      <path d="M8.5 3.2v3.3M15.5 3.2v3.3" />
      <circle cx="12" cy="15" r="2.2" fill="currentColor" stroke="none" />
    </CnIcon>
  );
}

export function IcoLich({ className = "w-6 h-6", style, size }: SvgProps) {
  const maskId = useId();
  return (
    <svg viewBox="0 0 24 24" width={size} height={size} className={className} style={style} fill="none" xmlns="http://www.w3.org/2000/svg">
      <defs>
        <mask id={maskId}>
          <rect width="24" height="24" fill="white" />
          <rect x="2.5" y="9.2" width="19" height="1.5" fill="black" />
          <circle cx="8.2" cy="14" r="1.25" fill="black" />
          <circle cx="12" cy="14" r="1.25" fill="black" />
          <circle cx="15.8" cy="14" r="1.25" fill="black" />
          <circle cx="8.2" cy="17.6" r="1.25" fill="black" />
          <circle cx="12" cy="17.6" r="1.25" fill="black" />
          <circle cx="15.8" cy="17.6" r="1.25" fill="black" />
        </mask>
      </defs>
      <rect x="7.2" y="2.8" width="2.5" height="4.2" rx="1.25" fill="currentColor" />
      <rect x="14.3" y="2.8" width="2.5" height="4.2" rx="1.25" fill="currentColor" />
      <rect x="3.2" y="5" width="17.6" height="16" rx="4" fill="currentColor" mask={`url(#${maskId})`} />
    </svg>
  );
}

export function IcoXuatDuLieu({ className = "w-6 h-6", style, size }: SvgProps) {
  return (
    <svg viewBox="0 0 24 24" width={size} height={size} className={className} style={style} fill="none" xmlns="http://www.w3.org/2000/svg">
      <path
        d="M4.6 13.8v3.1c0 2.05 1.65 3.7 3.7 3.7h7.4c2.05 0 3.7-1.65 3.7-3.7v-3.1"
        stroke="currentColor"
        strokeWidth="2.8"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
      <path d="M12 14.5V5.2M7.8 9L12 4.8 16.2 9" stroke="currentColor" strokeWidth="2.8" strokeLinecap="round" strokeLinejoin="round" />
    </svg>
  );
}

export function IcoNhapDuLieu({ className = "w-6 h-6", style, size }: SvgProps) {
  return (
    <svg viewBox="0 0 24 24" width={size} height={size} className={className} style={style} fill="none" xmlns="http://www.w3.org/2000/svg">
      <path
        d="M4.6 13.8v3.1c0 2.05 1.65 3.7 3.7 3.7h7.4c2.05 0 3.7-1.65 3.7-3.7v-3.1"
        stroke="currentColor"
        strokeWidth="2.8"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
      <path d="M12 4.8v9.3M7.8 10.6L12 14.8l4.2-4.2" stroke="currentColor" strokeWidth="2.8" strokeLinecap="round" strokeLinejoin="round" />
    </svg>
  );
}

export function IcoCongViec({ className = "w-6 h-6", style, size }: SvgProps) {
  const maskId = useId();
  return (
    <svg viewBox="0 0 24 24" width={size} height={size} className={className} style={style} fill="none" xmlns="http://www.w3.org/2000/svg">
      <defs>
        <mask id={maskId}>
          <rect width="24" height="24" fill="white" />
          <rect x="2.2" y="11.6" width="19.6" height="1.5" fill="black" />
          <rect x="9.6" y="10.6" width="4.8" height="3.5" rx="1.2" fill="black" />
        </mask>
      </defs>
      <path
        d="M8.6 7.8V5.6C8.6 4.495 9.495 3.6 10.6 3.6H13.4C14.505 3.6 15.4 4.495 15.4 5.6V7.8"
        stroke="currentColor"
        strokeWidth="2.6"
        strokeLinecap="round"
      />
      <rect x="2.8" y="7.2" width="18.4" height="13.2" rx="3.8" fill="currentColor" mask={`url(#${maskId})`} />
      <rect x="10.5" y="11.5" width="3" height="1.8" rx="0.8" fill="currentColor" />
    </svg>
  );
}

export function IcoKetHop({ className = "w-6 h-6", style, size }: SvgProps) {
  const maskId = useId();
  return (
    <svg viewBox="0 0 24 24" width={size} height={size} className={className} style={style} fill="none" xmlns="http://www.w3.org/2000/svg">
      <defs>
        <mask id={maskId}>
          <rect width="24" height="24" fill="white" />
          <circle cx="8.6" cy="12" r="7.2" fill="black" />
        </mask>
      </defs>
      <circle cx="15.4" cy="12" r="5.9" fill="currentColor" fillOpacity={0.48} mask={`url(#${maskId})`} />
      <circle cx="8.6" cy="12" r="5.9" fill="currentColor" />
    </svg>
  );
}

export function IcoKhoa({ className = "w-6 h-6", style, size }: SvgProps) {
  const maskId = useId();
  return (
    <svg viewBox="0 0 24 24" width={size} height={size} className={className} style={style} fill="none" xmlns="http://www.w3.org/2000/svg">
      <defs>
        <mask id={maskId}>
          <rect width="24" height="24" fill="white" />
          <circle cx="12" cy="14.7" r="1.75" fill="black" />
          <rect x="11" y="15.3" width="2" height="2.8" rx="1" fill="black" />
        </mask>
      </defs>
      <path
        d="M8.1 10.5V7.7a3.9 3.9 0 0 1 7.8 0v2.8"
        stroke="currentColor"
        strokeWidth="2.7"
        strokeLinecap="round"
      />
      <rect x="4.5" y="10.2" width="15" height="10.8" rx="3.8" fill="currentColor" mask={`url(#${maskId})`} />
    </svg>
  );
}

export function IcoMatTroi(props: SvgProps) {
  return (
    <CnIcon {...props}>
      <circle cx="12" cy="12" r="4.2" fill="currentColor" fillOpacity={0.18} />
      <path d="M12 2.8v2.2M12 19v2.2M2.8 12H5M19 12h2.2M5.5 5.5l1.5 1.5M17 17l1.5 1.5M18.5 5.5L17 7M7 17l-1.5 1.5" />
    </CnIcon>
  );
}

export function IcoMatTrang({ className = "w-6 h-6", style, size }: SvgProps) {
  return (
    <svg viewBox="0 0 24 24" width={size} height={size} className={className} style={style} fill="none" xmlns="http://www.w3.org/2000/svg">
      <path
        d="M20.3 14.35A8.6 8.6 0 1 1 9.65 3.7a.85.85 0 0 1 1.03 1.06 6.65 6.65 0 0 0 8.56 8.56.85.85 0 0 1 1.06 1.03Z"
        fill="currentColor"
      />
    </svg>
  );
}

export function IcoMauSac(props: SvgProps) {
  return (
    <CnIcon {...props}>
      <path
        d="M12 3.2a8.8 8.8 0 1 0 0 17.6c1.2 0 2-.8 2-1.8 0-.5-.2-1-.5-1.3-.3-.4-.5-.8-.5-1.3 0-1 .8-1.8 1.9-1.8h2.2a3.7 3.7 0 0 0 3.7-3.7c0-4.3-4-7.7-8.8-7.7Z"
        fill="currentColor"
        fillOpacity={0.12}
      />
      <circle cx="8" cy="11" r="1.2" fill="currentColor" stroke="none" />
      <circle cx="10.8" cy="7.8" r="1.2" fill="currentColor" stroke="none" />
      <circle cx="15.2" cy="8.6" r="1.2" fill="currentColor" stroke="none" />
    </CnIcon>
  );
}

export function IcoCayNong({ className = "w-6 h-6", style, size }: SvgProps) {
  return (
    <svg viewBox="0 0 24 24" width={size} height={size} className={className} style={style} fill="none" xmlns="http://www.w3.org/2000/svg">
      <rect x="10.75" y="10.5" width="2.5" height="10.2" rx="1.25" fill="currentColor" />
      <path d="M12 12.2C12 7.2 15.8 3.6 20.4 3.6C20.4 8.6 16.6 12.2 12 12.2Z" fill="currentColor" />
      <path d="M12 14.6C12 10.4 8.6 7.4 4.2 7.4C4.2 11.6 7.6 14.6 12 14.6Z" fill="currentColor" fillOpacity={0.55} />
    </svg>
  );
}

export function IcoViTri(props: SvgProps) {
  return (
    <CnIcon {...props}>
      <path
        d="M12 21s6.5-5.8 6.5-10.8a6.5 6.5 0 1 0-13 0C5.5 15.2 12 21 12 21Z"
        fill="currentColor"
        fillOpacity={0.14}
      />
      <circle cx="12" cy="10" r="2.3" fill="currentColor" fillOpacity={0.28} />
    </CnIcon>
  );
}

export function IcoDollar({ className = "w-6 h-6", style, size }: SvgProps) {
  const maskId = useId();
  return (
    <svg viewBox="0 0 24 24" width={size} height={size} className={className} style={style} fill="none" xmlns="http://www.w3.org/2000/svg">
      <defs>
        <mask id={maskId}>
          <rect width="24" height="24" fill="white" />
          <path
            d="M12 6.3v11.4M14.7 9.3c0-1.15-1.15-1.95-2.7-1.95s-2.7.75-2.7 1.9c0 1.25 1.05 1.72 2.7 2.15 1.65.43 2.7.95 2.7 2.25 0 1.2-1.15 2-2.7 2s-2.7-.8-2.7-1.95"
            stroke="black"
            strokeWidth="2.05"
            strokeLinecap="round"
            strokeLinejoin="round"
          />
        </mask>
      </defs>
      <circle cx="12" cy="12" r="9.5" fill="currentColor" mask={`url(#${maskId})`} />
    </svg>
  );
}

export function IcoDockSun({ className = "w-5 h-5", style, size }: SvgProps) {
  return (
    <svg viewBox="0 0 24 24" width={size} height={size} className={className} style={style} fill="none" xmlns="http://www.w3.org/2000/svg">
      <circle cx="12" cy="12" r="4.6" fill="currentColor" />
      <rect x="10.8" y="2.2" width="2.4" height="3.2" rx="1.2" fill="currentColor" />
      <rect x="10.8" y="18.6" width="2.4" height="3.2" rx="1.2" fill="currentColor" />
      <rect x="2.2" y="10.8" width="3.2" height="2.4" rx="1.2" fill="currentColor" />
      <rect x="18.6" y="10.8" width="3.2" height="2.4" rx="1.2" fill="currentColor" />
      <rect x="4.6" y="4.9" width="2.4" height="3.2" rx="1.2" transform="rotate(-45 5.8 6.5)" fill="currentColor" />
      <rect x="17" y="15.9" width="2.4" height="3.2" rx="1.2" transform="rotate(-45 18.2 17.5)" fill="currentColor" />
      <rect x="15.9" y="4.6" width="3.2" height="2.4" rx="1.2" transform="rotate(-45 17.5 5.8)" fill="currentColor" />
      <rect x="4.9" y="17" width="3.2" height="2.4" rx="1.2" transform="rotate(-45 6.5 18.2)" fill="currentColor" />
    </svg>
  );
}

export function IcoDockClock({ className = "w-5 h-5", style, size }: SvgProps) {
  const maskId = useId();
  return (
    <svg viewBox="0 0 24 24" width={size} height={size} className={className} style={style} fill="none" xmlns="http://www.w3.org/2000/svg">
      <defs>
        <mask id={maskId}>
          <rect width="24" height="24" fill="white" />
          <path d="M12 7.2v5l3.2 2" stroke="black" strokeWidth="2.25" strokeLinecap="round" strokeLinejoin="round" />
        </mask>
      </defs>
      <circle cx="12" cy="12" r="9.3" fill="currentColor" mask={`url(#${maskId})`} />
    </svg>
  );
}

export function IcoDockBars({ className = "w-5 h-5", style, size }: SvgProps) {
  return (
    <svg viewBox="0 0 24 24" width={size} height={size} className={className} style={style} fill="none" xmlns="http://www.w3.org/2000/svg">
      <rect x="3.2" y="12.6" width="4.4" height="8" rx="2" fill="currentColor" />
      <rect x="9.8" y="3.4" width="4.4" height="17.2" rx="2" fill="currentColor" />
      <rect x="16.4" y="8.4" width="4.4" height="12.2" rx="2" fill="currentColor" />
    </svg>
  );
}

export function IcoDockWallet({ className = "w-5 h-5", style, size }: SvgProps) {
  const maskId = useId();
  return (
    <svg viewBox="0 0 24 24" width={size} height={size} className={className} style={style} fill="none" xmlns="http://www.w3.org/2000/svg">
      <defs>
        <mask id={maskId}>
          <rect width="24" height="24" fill="white" />
          <rect x="14.6" y="11.2" width="6.8" height="4.2" rx="2.1" fill="black" />
        </mask>
      </defs>
      <path d="M5.6 6.8L16.3 4.2C17.5 3.9 18.6 4.7 18.9 5.9L19.1 6.8H5.6Z" fill="currentColor" fillOpacity={0.5} />
      <rect x="2.8" y="6.8" width="18.4" height="13.2" rx="3.8" fill="currentColor" mask={`url(#${maskId})`} />
      <circle cx="16.8" cy="13.3" r="1.15" fill="currentColor" />
    </svg>
  );
}

export function IcoPrint(props: SvgProps) {
  return (
    <CnIcon {...props}>
      <path d="M7.5 8V4.2h9V8" />
      <rect x="3.8" y="8" width="16.4" height="8" rx="2.4" fill="currentColor" fillOpacity={0.14} />
      <rect x="7.5" y="13.5" width="9" height="6.5" rx="1.4" fill="currentColor" fillOpacity={0.2} />
      <circle cx="16.5" cy="11.2" r="0.9" fill="currentColor" stroke="none" />
    </CnIcon>
  );
}

export function IcoTrophy({ className = "w-6 h-6", style, size }: SvgProps) {
  return (
    <svg viewBox="0 0 24 24" width={size} height={size} className={className} style={style} fill="none" xmlns="http://www.w3.org/2000/svg">
      <path d="M6.8 6.5H4.9C3.85 6.5 3 7.35 3 8.4C3 10.6 4.75 12.4 7 12.4" stroke="currentColor" strokeWidth="2.3" strokeLinecap="round" />
      <path d="M17.2 6.5H19.1C20.15 6.5 21 7.35 21 8.4C21 10.6 19.25 12.4 17 12.4" stroke="currentColor" strokeWidth="2.3" strokeLinecap="round" />
      <path d="M6.8 4.4C6.8 3.96 7.16 3.6 7.6 3.6H16.4C16.84 3.6 17.2 3.96 17.2 4.4V10.1C17.2 12.97 14.87 15.3 12 15.3C9.13 15.3 6.8 12.97 6.8 10.1V4.4Z" fill="currentColor" />
      <rect x="10.6" y="14.2" width="2.8" height="4.8" fill="currentColor" />
      <rect x="7.4" y="18.1" width="9.2" height="2.7" rx="1.35" fill="currentColor" />
    </svg>
  );
}

export function IcoScale({ className = "w-6 h-6", style, size }: SvgProps) {
  const maskId = useId();
  return (
    <svg viewBox="0 0 24 24" width={size} height={size} className={className} style={style} fill="none" xmlns="http://www.w3.org/2000/svg">
      <defs>
        <mask id={maskId}>
          <rect width="24" height="24" fill="white" />
          <circle cx="12" cy="13.2" r="4.1" fill="black" />
        </mask>
      </defs>
      <rect x="8.2" y="2.8" width="7.6" height="2.6" rx="1.3" fill="currentColor" fillOpacity={0.55} />
      <rect x="10.7" y="4.5" width="2.6" height="3" fill="currentColor" fillOpacity={0.55} />
      <rect x="3.5" y="6.6" width="17" height="14.2" rx="4" fill="currentColor" mask={`url(#${maskId})`} />
      <path d="M12 13.2l2.2-1.8" stroke="currentColor" strokeWidth="2.1" strokeLinecap="round" />
      <circle cx="12" cy="13.2" r="1.25" fill="currentColor" />
    </svg>
  );
}

export function IcoCart({ className = "w-6 h-6", style, size }: SvgProps) {
  return (
    <svg viewBox="0 0 24 24" width={size} height={size} className={className} style={style} fill="none" xmlns="http://www.w3.org/2000/svg">
      <path d="M3.2 4.8H5.4C5.85 4.8 6.24 5.12 6.32 5.56L6.7 7.6" stroke="currentColor" strokeWidth="2.4" strokeLinecap="round" strokeLinejoin="round" />
      <path d="M5.9 7.2H20.1C20.85 7.2 21.38 7.93 21.15 8.65L19.45 14.15C19.16 15.07 18.31 15.7 17.34 15.7H9.12C8.08 15.7 7.19 14.97 6.97 13.95L5.9 7.2Z" fill="currentColor" />
      <circle cx="9.6" cy="19.1" r="1.9" fill="currentColor" />
      <circle cx="17.1" cy="19.1" r="1.9" fill="currentColor" />
    </svg>
  );
}

export function IcoWallet(props: SvgProps) {
  return (
    <CnIcon {...props}>
      <rect x="3.5" y="6.2" width="17" height="12.8" rx="3" fill="currentColor" fillOpacity={0.14} />
      <path d="M14.5 11.2h6v3.6h-6a1.8 1.8 0 0 1 0-3.6Z" fill="currentColor" fillOpacity={0.22} />
      <path d="M6.8 6.2l8.5-2.2a1.5 1.5 0 0 1 1.9 1.4v.8" strokeOpacity={0.6} />
    </CnIcon>
  );
}

export function IcoCuoc({ className = "w-6 h-6", style, size }: SvgProps) {
  return (
    <svg viewBox="0 0 24 24" width={size} height={size} className={className} style={style} fill="none" xmlns="http://www.w3.org/2000/svg">
      <path d="M5.2 19.2L15.6 8.8" stroke="currentColor" strokeWidth="3.1" strokeLinecap="round" />
      <path d="M9.6 4.6C12.8 3.2 16.8 4 19 6.8C19.8 7.8 20.1 9.1 20 10.4C18.7 10.7 17.5 11.4 16.6 12.3L11.7 7.4C10.9 6.6 10.2 5.6 9.6 4.6Z" fill="currentColor" />
      <path d="M15.4 6.1L18.1 3.4" stroke="currentColor" strokeWidth="2.6" strokeLinecap="round" />
    </svg>
  );
}

export function IcoGear(props: SvgProps) {
  return <IcoCaiDat {...props} />;
}

export function IcoBox({ className = "w-6 h-6", style, size }: SvgProps) {
  const maskId = useId();
  return (
    <svg viewBox="0 0 24 24" width={size} height={size} className={className} style={style} fill="none" xmlns="http://www.w3.org/2000/svg">
      <defs>
        <mask id={maskId}>
          <rect width="24" height="24" fill="white" />
          <path d="M3.2 7.2L12 12L20.8 7.2M12 12V21.6" stroke="black" strokeWidth="1.65" strokeLinecap="round" strokeLinejoin="round" />
        </mask>
      </defs>
      <g mask={`url(#${maskId})`}>
        <path d="M12 2.8L20.3 7.4L12 12L3.7 7.4L12 2.8Z" fill="currentColor" />
        <path d="M3.7 7.4L12 12V21.2L3.7 16.6V7.4Z" fill="currentColor" fillOpacity={0.76} />
        <path d="M20.3 7.4L12 12V21.2L20.3 16.6V7.4Z" fill="currentColor" fillOpacity={0.5} />
      </g>
    </svg>
  );
}

export function IcoCoffee(props: SvgProps) {
  return (
    <CnIcon {...props}>
      <path d="M4.5 9.5h11.5v5.8a4.2 4.2 0 0 1-4.2 4.2H8.7a4.2 4.2 0 0 1-4.2-4.2V9.5Z" fill="currentColor" fillOpacity={0.14} />
      <path d="M16 11h1.8a2.3 2.3 0 0 1 0 4.6H16" />
      <path d="M8 5.2v1.8M12 4.2v2.8" strokeOpacity={0.65} />
    </CnIcon>
  );
}

export function IcoSprout(props: SvgProps) {
  return (
    <CnIcon {...props}>
      <path d="M12 20v-7.5" />
      <path d="M12 13.5C12 9.5 15 6.8 19 6.8c0 4-2.8 6.7-7 6.7Z" fill="currentColor" fillOpacity={0.18} />
      <path d="M12 15.5c0-3.2-2.4-5.7-5.7-5.7 0 3.3 2.5 5.7 5.7 5.7Z" fill="currentColor" fillOpacity={0.12} />
    </CnIcon>
  );
}

export function IcoLeaf({ className = "w-6 h-6", style, size }: SvgProps) {
  const maskId = useId();
  return (
    <svg viewBox="0 0 24 24" width={size} height={size} className={className} style={style} fill="none" xmlns="http://www.w3.org/2000/svg">
      <defs>
        <mask id={maskId}>
          <rect width="24" height="24" fill="white" />
          <path d="M5.8 18.2L13.6 10.4" stroke="black" strokeWidth="2" strokeLinecap="round" />
        </mask>
      </defs>
      <path d="M4.8 19.2L7.4 16.6" stroke="currentColor" strokeWidth="2.6" strokeLinecap="round" />
      <path d="M5.6 18.4C5.6 10.2 10.8 4.4 19.4 4.4C19.4 13 13.8 18.4 5.6 18.4Z" fill="currentColor" mask={`url(#${maskId})`} />
    </svg>
  );
}

export function IcoTrendingUp(props: SvgProps) {
  return (
    <CnIcon {...props}>
      <path d="M3.5 16.5l5.5-5.5 4 4 7-7" strokeWidth={2.2} />
      <path d="M15.2 8h4.8v4.8" strokeWidth={2.2} />
    </CnIcon>
  );
}

export function IcoInbox({ className = "w-6 h-6", style, size }: SvgProps) {
  const maskId = useId();
  return (
    <svg viewBox="0 0 24 24" width={size} height={size} className={className} style={style} fill="none" xmlns="http://www.w3.org/2000/svg">
      <defs>
        <mask id={maskId}>
          <rect width="24" height="24" fill="white" />
          <path
            d="M5.5 11.4L7.2 6.8C7.42 6.22 7.98 5.83 8.6 5.83H15.4C16.02 5.83 16.58 6.22 16.8 6.8L18.5 11.4H15.2C14.72 11.4 14.32 11.74 14.23 12.21C14.04 13.16 13.18 13.85 12 13.85C10.82 13.85 9.96 13.16 9.77 12.21C9.68 11.74 9.28 11.4 8.8 11.4H5.5Z"
            fill="black"
          />
        </mask>
      </defs>
      <path
        d="M5.4 5.2C5.82 4.17 6.82 3.5 7.93 3.5H16.07C17.18 3.5 18.18 4.17 18.6 5.2L20.85 10.7C21.02 11.12 21.1 11.57 21.1 12.02V17.2C21.1 19.02 19.62 20.5 17.8 20.5H6.2C4.38 20.5 2.9 19.02 2.9 17.2V12.02C2.9 11.57 2.98 11.12 3.15 10.7L5.4 5.2Z"
        fill="currentColor"
        mask={`url(#${maskId})`}
      />
    </svg>
  );
}

export function IcoBookOpen(props: SvgProps) {
  return (
    <CnIcon {...props}>
      <path d="M3.5 5.8c3.2-.5 6.4.3 8.5 2v12c-2.1-1.6-5.3-2.4-8.5-2V5.8Z" fill="currentColor" fillOpacity={0.14} />
      <path d="M20.5 5.8c-3.2-.5-6.4.3-8.5 2v12c2.1-1.6 5.3-2.4 8.5-2V5.8Z" fill="currentColor" fillOpacity={0.1} />
    </CnIcon>
  );
}

export function IcoGlobe(props: SvgProps) {
  return (
    <CnIcon {...props}>
      <circle cx="12" cy="12" r="8.6" fill="currentColor" fillOpacity={0.12} />
      <ellipse cx="12" cy="12" rx="3.8" ry="8.6" />
      <path d="M3.8 12h16.4M5 8h14M5 16h14" strokeOpacity={0.7} />
    </CnIcon>
  );
}

export function IcoEraser({ className = "w-6 h-6", style, size }: SvgProps) {
  const maskId = useId();
  return (
    <svg viewBox="0 0 24 24" width={size} height={size} className={className} style={style} fill="none" xmlns="http://www.w3.org/2000/svg">
      <defs>
        <mask id={maskId}>
          <rect width="24" height="24" fill="white" />
          <path d="M7.6 10.6L14.2 17.2" stroke="black" strokeWidth="1.75" strokeLinecap="round" />
        </mask>
      </defs>
      <path
        d="M14.3 3.7L20.3 9.7C21.2 10.6 21.2 12.1 20.3 13L12.6 20.7H7.4L3.7 17C2.8 16.1 2.8 14.6 3.7 13.7L11 3.7C11.9 2.8 13.4 2.8 14.3 3.7Z"
        fill="currentColor"
        mask={`url(#${maskId})`}
      />
      <rect x="11.2" y="18.6" width="9.4" height="2.2" rx="1.1" fill="currentColor" />
    </svg>
  );
}

export function IcoAlertCircle(props: SvgProps) {
  return (
    <CnIcon {...props}>
      <circle cx="12" cy="12" r="8.8" fill="currentColor" fillOpacity={0.14} />
      <path d="M12 7.8v5.2" strokeWidth={2.2} />
      <circle cx="12" cy="16.2" r="1.1" fill="currentColor" stroke="none" />
    </CnIcon>
  );
}

export function IcoTinhHo({ className = "w-6 h-6", style, size }: SvgProps) {
  const maskId = useId();
  return (
    <svg viewBox="0 0 24 24" width={size} height={size} className={className} style={style} fill="none" xmlns="http://www.w3.org/2000/svg">
      <defs>
        <mask id={maskId}>
          <rect width="24" height="24" fill="white" />
          <ellipse cx="12" cy="14.2" rx="4.8" ry="2.2" fill="black" />
        </mask>
      </defs>
      <ellipse cx="12" cy="15.2" rx="8.6" ry="5" fill="currentColor" mask={`url(#${maskId})`} />
      <ellipse cx="12" cy="14.5" rx="4.6" ry="1.9" fill="currentColor" fillOpacity={0.35} />
      <path d="M12 3.4v7.6M8.6 8l3.4 3.4L15.4 8" stroke="currentColor" strokeWidth="2.4" strokeLinecap="round" strokeLinejoin="round" />
    </svg>
  );
}

export function IcoTinhKg(props: SvgProps) {
  return (
    <CnIcon {...props}>
      <path
        d="M7.5 8.5h9l1.8 10.2a1.8 1.8 0 0 1-1.8 2.1H7.5a1.8 1.8 0 0 1-1.8-2.1L7.5 8.5Z"
        fill="currentColor"
        fillOpacity={0.16}
      />
      <path d="M9.2 8.5a2.8 2.8 0 1 1 5.6 0" />
      <path d="M9.5 14.5h5" strokeOpacity={0.75} />
    </CnIcon>
  );
}

export function IcoTinhHecta(props: SvgProps) {
  return (
    <CnIcon {...props}>
      <rect x="3.5" y="5" width="17" height="14" rx="2.6" fill="currentColor" fillOpacity={0.12} />
      <path d="M3.5 10.5h17M9.2 5v14M14.8 10.5V19" strokeOpacity={0.75} />
    </CnIcon>
  );
}

export function IcoSearch({ className = "w-6 h-6", style, size }: SvgProps) {
  const maskId = useId();
  return (
    <svg viewBox="0 0 24 24" width={size} height={size} className={className} style={style} fill="none" xmlns="http://www.w3.org/2000/svg">
      <defs>
        <mask id={maskId}>
          <rect width="24" height="24" fill="white" />
          <circle cx="10.7" cy="10.7" r="4.5" fill="black" />
        </mask>
      </defs>
      <path d="M15.4 15.4L20 20" stroke="currentColor" strokeWidth="3.1" strokeLinecap="round" />
      <circle cx="10.7" cy="10.7" r="7.5" fill="currentColor" mask={`url(#${maskId})`} />
    </svg>
  );
}

export function IcoNhom({ className = "w-5 h-5", style, size }: SvgProps) {
  return (
    <svg
      viewBox="0 0 24 24"
      className={className}
      style={style}
      width={size}
      height={size}
      fill="none"
      xmlns="http://www.w3.org/2000/svg"
    >
      {/* Back / secondary person */}
      <circle cx="16.4" cy="9.2" r="2.9" fill="currentColor" fillOpacity={0.55} />
      <path
        d="M15.1 13.75C15.55 13.6 16.05 13.5 16.55 13.5C19.65 13.5 22 15.85 22 19.2C22 19.65 21.65 20 21.2 20H16.95C16.75 17.55 16.05 15.35 15.1 13.75Z"
        fill="currentColor"
        fillOpacity={0.55}
      />
      {/* Front / primary person */}
      <circle cx="9" cy="8.2" r="3.9" fill="currentColor" />
      <path
        d="M2.2 20C2.2 16.15 5.25 13.25 9 13.25C12.75 13.25 15.8 16.15 15.8 20H2.2Z"
        fill="currentColor"
      />
    </svg>
  );
}

export function IcoXoa({ className = "w-6 h-6", style, size }: SvgProps) {
  const maskId = useId();
  return (
    <svg viewBox="0 0 24 24" width={size} height={size} className={className} style={style} fill="none" xmlns="http://www.w3.org/2000/svg">
      <defs>
        <mask id={maskId}>
          <rect width="24" height="24" fill="white" />
          <rect x="9.1" y="11" width="1.95" height="6.2" rx="0.975" fill="black" />
          <rect x="12.95" y="11" width="1.95" height="6.2" rx="0.975" fill="black" />
        </mask>
      </defs>
      <rect x="8.8" y="3" width="6.4" height="2.4" rx="1.2" fill="currentColor" />
      <rect x="4" y="5.6" width="16" height="2.6" rx="1.3" fill="currentColor" />
      <path
        d="M6.1 8.8H17.9L17.15 18.6C17.04 19.96 15.9 21 14.54 21H9.46C8.1 21 6.96 19.96 6.85 18.6L6.1 8.8Z"
        fill="currentColor"
        mask={`url(#${maskId})`}
      />
    </svg>
  );
}

export function IcoSua({ className = "w-6 h-6", style, size }: SvgProps) {
  const maskId = useId();
  return (
    <svg viewBox="0 0 24 24" width={size} height={size} className={className} style={style} fill="none" xmlns="http://www.w3.org/2000/svg">
      <defs>
        <mask id={maskId}>
          <rect width="24" height="24" fill="white" />
          <path d="M12.2 6.2L17.8 11.8" stroke="black" strokeWidth="1.9" strokeLinecap="round" />
        </mask>
      </defs>
      <path
        d="M15.1 4.1C16.05 3.15 17.6 3.15 18.55 4.1L19.9 5.45C20.85 6.4 20.85 7.95 19.9 8.9L10.35 18.45C9.97 18.83 9.49 19.09 8.97 19.2L4.95 20.05C4.3 20.19 3.74 19.63 3.88 18.98L4.73 14.96C4.84 14.44 5.1 13.96 5.48 13.58L15.1 4.1Z"
        fill="currentColor"
        mask={`url(#${maskId})`}
      />
    </svg>
  );
}

export function IcoCaPheLogo({ className = "w-6 h-6", style, size }: SvgProps) {
  const maskId = useId();
  return (
    <svg viewBox="0 0 48 48" className={className} style={style} width={size} height={size} fill="none" xmlns="http://www.w3.org/2000/svg">
      <defs>
        <mask id={maskId}>
          <rect width="48" height="48" fill="white" />
          <path
            d="M24 19.2 C20.4 23.2 27.6 30.2 24 35.2"
            stroke="black"
            strokeWidth="3.4"
            strokeLinecap="round"
          />
        </mask>
      </defs>
      <path
        d="M24.8 12.2 C26.2 6.2 31.8 4 37.8 5 C37 11 32.8 14.8 26.8 14.2 C25.9 14.1 25.2 13.3 24.8 12.2 Z"
        fill="currentColor"
      />
      <path
        d="M23.5 14.5 C23.5 10.6 25.2 8 27.8 6.4"
        stroke="currentColor"
        strokeWidth="3.2"
        strokeLinecap="round"
      />
      <rect x="10.5" y="13" width="27" height="29" rx="13.5" fill="#FF5533" mask={`url(#${maskId})`} />
    </svg>
  );
}

export function IcoTieuLogo({ className = "w-6 h-6", style, size }: SvgProps) {
  return (
    <svg viewBox="0 0 48 48" className={className} style={style} width={size} height={size} fill="none" xmlns="http://www.w3.org/2000/svg">
      <path
        d="M24 6.5 C25 16.5 25 27.5 24 39.5"
        stroke="currentColor"
        strokeWidth="3.8"
        strokeLinecap="round"
        strokeOpacity={0.5}
      />
      <path d="M24.4 16 L14.5 17.8" stroke="currentColor" strokeWidth="3.4" strokeLinecap="round" strokeOpacity={0.5} />
      <path d="M24.8 22.8 L34.2 21" stroke="currentColor" strokeWidth="3.4" strokeLinecap="round" strokeOpacity={0.5} />
      <path d="M24.2 31 L14.8 31.6" stroke="currentColor" strokeWidth="3.4" strokeLinecap="round" strokeOpacity={0.5} />
      <circle cx="13.5" cy="18" r="6" fill="currentColor" />
      <circle cx="34.8" cy="20.8" r="6.3" fill="#FF5533" />
      <circle cx="14.2" cy="31.8" r="6" fill="currentColor" />
      <circle cx="24.5" cy="40.5" r="5.8" fill="currentColor" />
      <circle cx="31.2" cy="10.5" r="4.2" fill="currentColor" fillOpacity={0.62} />
    </svg>
  );
}


export function IcoXinChao(props: SvgProps) {
  return (
    <CnIcon {...props}>
      <path
        d="M17.5 11.5l1.2-1.2a1.6 1.6 0 0 1 2.2 2.2l-5.8 6.3a6.5 6.5 0 0 1-9.2 0 6.5 6.5 0 0 1 0-9.2L11 4.5a1.6 1.6 0 0 1 2.3 2.2L9.8 10.2"
        fill="currentColor"
        fillOpacity={0.14}
      />
      <path d="M12.5 7.5l2.8-2.8a1.6 1.6 0 0 1 2.2 2.2l-2.6 2.6" />
      <path d="M15 9.8l2.5-2.5a1.6 1.6 0 0 1 2.2 2.2l-2.2 2.2" />
      <circle cx="5.2" cy="5.2" r="1.4" fill="#FF5533" stroke="none" />
    </CnIcon>
  );
}

export function IcoTinhBao(props: SvgProps) {
  return (
    <CnIcon {...props}>
      <path
        d="M7.5 8.5h9l2 10.2a2.4 2.4 0 0 1-2.4 2.8H7.9a2.4 2.4 0 0 1-2.4-2.8l2-10.2Z"
        fill="currentColor"
        fillOpacity={0.16}
      />
      <path d="M9 8.5L7.5 4.8h9L15 8.5" fill="currentColor" fillOpacity={0.1} />
      <path d="M9.5 14.5h5" strokeOpacity={0.75} />
    </CnIcon>
  );
}

export function IcoBack({ className = "w-5 h-5", style, size }: SvgProps) {
  return (
    <svg viewBox="0 0 24 24" width={size} height={size} className={className} style={style} fill="none" xmlns="http://www.w3.org/2000/svg">
      <path
        d="M11.6 5.2L5 11.8a.3.3 0 0 0 0 .4l6.6 6.6M5.5 12H19"
        stroke="currentColor"
        strokeWidth="2.9"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
    </svg>
  );
}

export function IcoSliders({ className = "w-6 h-6", style, size }: SvgProps) {
  const maskId = useId();
  return (
    <svg viewBox="0 0 24 24" width={size} height={size} className={className} style={style} fill="none" xmlns="http://www.w3.org/2000/svg">
      <defs>
        <mask id={maskId}>
          <rect width="24" height="24" fill="white" />
          <circle cx="8.4" cy="7.2" r="4.1" fill="black" />
          <circle cx="15.6" cy="12" r="4.1" fill="black" />
          <circle cx="9.8" cy="16.8" r="4.1" fill="black" />
        </mask>
      </defs>
      <g mask={`url(#${maskId})`} fill="currentColor">
        <rect x="3" y="5.9" width="18" height="2.6" rx="1.3" />
        <rect x="3" y="10.7" width="18" height="2.6" rx="1.3" />
        <rect x="3" y="15.5" width="18" height="2.6" rx="1.3" />
      </g>
      <circle cx="8.4" cy="7.2" r="2.75" fill="currentColor" />
      <circle cx="15.6" cy="12" r="2.75" fill="currentColor" />
      <circle cx="9.8" cy="16.8" r="2.75" fill="currentColor" />
    </svg>
  );
}

export function IcoChecklist({ className = "w-6 h-6", style, size }: SvgProps) {
  const maskId = useId();
  return (
    <svg viewBox="0 0 24 24" width={size} height={size} className={className} style={style} fill="none" xmlns="http://www.w3.org/2000/svg">
      <defs>
        <mask id={maskId}>
          <rect width="24" height="24" fill="white" />
          <path d="M8.4 11.4l1.5 1.5 2.7-2.7" stroke="black" strokeWidth="1.9" strokeLinecap="round" strokeLinejoin="round" />
          <rect x="14.2" y="10.8" width="3.2" height="1.8" rx="0.9" fill="black" />
          <rect x="8.2" y="15.3" width="8.6" height="1.9" rx="0.95" fill="black" />
        </mask>
      </defs>
      <rect x="4" y="4.8" width="16" height="16.4" rx="3.8" fill="currentColor" mask={`url(#${maskId})`} />
      <rect x="8.4" y="2.4" width="7.2" height="3.8" rx="1.9" fill="currentColor" />
    </svg>
  );
}

export function IcoCalculator({ className = "w-6 h-6", style, size }: SvgProps) {
  const maskId = useId();
  return (
    <svg viewBox="0 0 24 24" width={size} height={size} className={className} style={style} fill="none" xmlns="http://www.w3.org/2000/svg">
      <defs>
        <mask id={maskId}>
          <rect width="24" height="24" fill="white" />
          <rect x="7" y="5.6" width="10" height="3.6" rx="1.2" fill="black" />
          <circle cx="8.4" cy="12.6" r="1.25" fill="black" />
          <circle cx="12" cy="12.6" r="1.25" fill="black" />
          <circle cx="15.6" cy="12.6" r="1.25" fill="black" />
          <circle cx="8.4" cy="16.4" r="1.25" fill="black" />
          <circle cx="12" cy="16.4" r="1.25" fill="black" />
          <rect x="14.3" y="15.1" width="2.6" height="2.6" rx="1.1" fill="black" />
        </mask>
      </defs>
      <rect x="4.2" y="2.6" width="15.6" height="18.8" rx="4" fill="currentColor" mask={`url(#${maskId})`} />
    </svg>
  );
}

export function IcoPlus({ className = "w-5 h-5", style, size }: SvgProps) {
  return (
    <svg viewBox="0 0 24 24" width={size} height={size} className={className} style={style} fill="none" xmlns="http://www.w3.org/2000/svg">
      <path d="M12 5v14M5 12h14" stroke="currentColor" strokeWidth="3.1" strokeLinecap="round" />
    </svg>
  );
}

export function IcoClose({ className = "w-5 h-5", style, size }: SvgProps) {
  return (
    <svg viewBox="0 0 24 24" width={size} height={size} className={className} style={style} fill="none" xmlns="http://www.w3.org/2000/svg">
      <path d="M6.8 6.8l10.4 10.4M17.2 6.8L6.8 17.2" stroke="currentColor" strokeWidth="3" strokeLinecap="round" />
    </svg>
  );
}

export function IcoCheck({ className = "w-5 h-5", style, size }: SvgProps) {
  return (
    <svg viewBox="0 0 24 24" width={size} height={size} className={className} style={style} fill="none" xmlns="http://www.w3.org/2000/svg">
      <path d="M5.5 12.6L9.9 17L18.5 7.6" stroke="currentColor" strokeWidth="3.2" strokeLinecap="round" strokeLinejoin="round" />
    </svg>
  );
}

export function IcoHopTac({ className = "w-5 h-5", style, size }: SvgProps) {
  const maskOuter = useId();
  const maskBadge = useId();
  return (
    <svg viewBox="0 0 24 24" width={size} height={size} className={className} style={style} fill="none" xmlns="http://www.w3.org/2000/svg">
      <defs>
        <mask id={maskOuter}>
          <rect width="24" height="24" fill="white" />
          <circle cx="12" cy="16" r="4.15" fill="black" />
        </mask>
        <mask id={maskBadge}>
          <rect width="24" height="24" fill="white" />
          <path d="M10.45 16h3.1M12 14.45v3.1" stroke="black" strokeWidth="1.65" strokeLinecap="round" />
        </mask>
      </defs>
      <g mask={`url(#${maskOuter})`}>
        <circle cx="7.4" cy="7.8" r="3.45" fill="currentColor" />
        <path d="M2.1 19.6C2.1 16.05 4.45 13.45 7.4 13.45C9.45 13.45 11.2 14.7 12 16.55C12.8 14.7 14.55 13.45 16.6 13.45C19.55 13.45 21.9 16.05 21.9 19.6C21.9 20.1 21.5 20.5 21 20.5H3C2.5 20.5 2.1 20.1 2.1 19.6Z" fill="currentColor" />
        <circle cx="16.6" cy="7.8" r="3.45" fill="currentColor" fillOpacity={0.76} />
      </g>
      <circle cx="12" cy="16" r="3.2" fill="currentColor" mask={`url(#${maskBadge})`} />
    </svg>
  );
}

export function IcoVolumeOn({ className = "w-5 h-5", style, size }: SvgProps) {
  return (
    <svg viewBox="0 0 24 24" width={size} height={size} className={className} style={style} fill="none" xmlns="http://www.w3.org/2000/svg">
      <path
        d="M11.6 5.2C11.6 4.35 10.6 3.9 9.95 4.46L6.4 7.5H3.8C2.92 7.5 2.2 8.22 2.2 9.1V14.9C2.2 15.78 2.92 16.5 3.8 16.5H6.4L9.95 19.54C10.6 20.1 11.6 19.65 11.6 18.8V5.2Z"
        fill="currentColor"
      />
      <path
        d="M15.1 8.8C16.25 9.75 16.95 10.8 16.95 12C16.95 13.2 16.25 14.25 15.1 15.2"
        stroke="currentColor"
        strokeWidth="2.35"
        strokeLinecap="round"
      />
      <path
        d="M18 6C19.95 7.6 21.1 9.65 21.1 12C21.1 14.35 19.95 16.4 18 18"
        stroke="currentColor"
        strokeWidth="2.35"
        strokeLinecap="round"
        strokeOpacity={0.78}
      />
    </svg>
  );
}

export function IcoVolumeOff({ className = "w-5 h-5", style, size }: SvgProps) {
  return (
    <svg viewBox="0 0 24 24" width={size} height={size} className={className} style={style} fill="none" xmlns="http://www.w3.org/2000/svg">
      <path
        d="M11.6 5.2C11.6 4.35 10.6 3.9 9.95 4.46L6.4 7.5H3.8C2.92 7.5 2.2 8.22 2.2 9.1V14.9C2.2 15.78 2.92 16.5 3.8 16.5H6.4L9.95 19.54C10.6 20.1 11.6 19.65 11.6 18.8V5.2Z"
        fill="currentColor"
      />
      <path
        d="M15.2 9.4L20.4 14.6M20.4 9.4L15.2 14.6"
        stroke="currentColor"
        strokeWidth="2.4"
        strokeLinecap="round"
      />
    </svg>
  );
}

export function IcoStopSquare({ className = "w-4 h-4", style, size }: SvgProps) {
  return (
    <svg viewBox="0 0 24 24" width={size} height={size} className={className} style={style} fill="none" xmlns="http://www.w3.org/2000/svg">
      <rect x="5" y="5" width="14" height="14" rx="3.4" fill="currentColor" />
    </svg>
  );
}

/**
 * Corner Nook notched squircle payment confirmation mark (mirrors PephanLogoMark).
 * - "confirm": solid Ink tile + Tomato dot in top-right notch + bold knocked-out check.
 * - "undo": soft Well tile + muted dot in top-right notch + bold rounded undo arrow.
 */
export function IcoPaidBadge({
  variant = "confirm",
  size = 56,
  className,
}: {
  variant?: "confirm" | "undo";
  size?: number;
  className?: string;
}) {
  const isUndo = variant === "undo";
  const tileBg = isUndo ? "var(--cn-well)" : "var(--cn-card-ink-bg)";
  const glyphFg = isUndo ? "var(--cn-ink)" : "var(--cn-card-ink-fg)";
  const dotBg = isUndo ? "var(--cn-secondary)" : "var(--cn-accent)";

  return (
    <svg
      width={size}
      height={size}
      viewBox="0 0 120 120"
      fill="none"
      xmlns="http://www.w3.org/2000/svg"
      className={className}
      aria-hidden="true"
    >
      {/* Squircle with concave filleted top-right notch matching PephanLogoMark */}
      <path
        d="M32 10 H68 C74 10 77 14 78 21 C80 35 89 44 103 46 C108 47 110 50 110 56 V88 C110 100.15 100.15 110 88 110 H32 C19.85 110 10 100.15 10 88 V32 C10 19.85 19.85 10 32 10 Z"
        fill={tileBg}
      />
      {/* Nested dot cradled inside the top-right notch */}
      <circle cx="96" cy="24" r="14" fill={dotBg} />
      {isUndo ? (
        <g
          stroke={glyphFg}
          strokeWidth="10.5"
          strokeLinecap="round"
          strokeLinejoin="round"
          fill="none"
        >
          <path d="M40 53 H64 C74.5 53 82 60.5 82 70.5 C82 80.5 74.5 88 64 88 H52" />
          <path d="M51 40 L37 53 L51 66" />
        </g>
      ) : (
        <path
          d="M36 65 L52 80.5 L83 47"
          stroke={glyphFg}
          strokeWidth="12.5"
          strokeLinecap="round"
          strokeLinejoin="round"
          fill="none"
        />
      )}
    </svg>
  );
}

/**
 * Corner Nook QR scanner viewfinder icon (matches IcoSearch & IcoMatTrang visual weight).
 */
export function IcoQrScan({ className = "w-5 h-5", style, size }: SvgProps) {
  return (
    <svg
      viewBox="0 0 24 24"
      width={size}
      height={size}
      className={className}
      style={style}
      fill="none"
      xmlns="http://www.w3.org/2000/svg"
      aria-hidden="true"
    >
      {/* Rounded viewfinder corner brackets */}
      <path
        d="M4 8.5V6.8A2.8 2.8 0 0 1 6.8 4H8.5M15.5 4h1.7A2.8 2.8 0 0 1 20 6.8v1.7M20 15.5v1.7a2.8 2.8 0 0 1-2.8 2.8h-1.7M8.5 20H6.8A2.8 2.8 0 0 1 4 17.2v-1.7"
        stroke="currentColor"
        strokeWidth="2.35"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
      {/* Crisp rounded QR module dots inside viewfinder */}
      <rect x="7.6" y="7.6" width="3.4" height="3.4" rx="1" fill="currentColor" />
      <rect x="13" y="7.6" width="3.4" height="3.4" rx="1" fill="currentColor" />
      <rect x="7.6" y="13" width="3.4" height="3.4" rx="1" fill="currentColor" />
      <rect x="13" y="13" width="3.4" height="3.4" rx="1.7" fill="currentColor" />
    </svg>
  );
}

/**
 * Corner Nook QR code generator icon for tabs and buttons.
 */
export function IcoQrGenerate({ className = "w-5 h-5", style, size }: SvgProps) {
  return (
    <svg
      viewBox="0 0 24 24"
      width={size}
      height={size}
      className={className}
      style={style}
      fill="none"
      xmlns="http://www.w3.org/2000/svg"
      aria-hidden="true"
    >
      <rect x="3.5" y="3.5" width="7" height="7" rx="2.1" fill="currentColor" fillOpacity={0.14} stroke="currentColor" strokeWidth="2" />
      <rect x="6" y="6" width="2" height="2" rx="0.6" fill="currentColor" />
      <rect x="13.5" y="3.5" width="7" height="7" rx="2.1" fill="currentColor" fillOpacity={0.14} stroke="currentColor" strokeWidth="2" />
      <rect x="16" y="6" width="2" height="2" rx="0.6" fill="currentColor" />
      <rect x="3.5" y="13.5" width="7" height="7" rx="2.1" fill="currentColor" fillOpacity={0.14} stroke="currentColor" strokeWidth="2" />
      <rect x="6" y="16" width="2" height="2" rx="0.6" fill="currentColor" />
      <rect x="13.2" y="13.2" width="3.1" height="3.1" rx="0.9" fill="currentColor" />
      <rect x="17.6" y="13.2" width="2.9" height="2.9" rx="0.9" fill="currentColor" />
      <rect x="13.2" y="17.6" width="2.9" height="2.9" rx="0.9" fill="currentColor" />
      <circle cx="19" cy="19" r="1.75" fill="#FF5533" />
    </svg>
  );
}

/**
 * Corner Nook document OCR scan icon (sheet + rounded scan brackets).
 */
export function IcoDocScan({ className = "w-5 h-5", style, size }: SvgProps) {
  return (
    <svg
      viewBox="0 0 24 24"
      width={size}
      height={size}
      className={className}
      style={style}
      fill="none"
      xmlns="http://www.w3.org/2000/svg"
      aria-hidden="true"
    >
      <path
        d="M3.6 8.2V6.6A3 3 0 0 1 6.6 3.6h1.6M15.8 3.6h1.6a3 3 0 0 1 3 3v1.6M20.4 15.8v1.6a3 3 0 0 1-3 3h-1.6M8.2 20.4H6.6a3 3 0 0 1-3-3v-1.6"
        stroke="currentColor"
        strokeWidth="2.1"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
      <rect
        x="7.1"
        y="6.4"
        width="9.8"
        height="11.2"
        rx="2.3"
        fill="currentColor"
        fillOpacity={0.14}
        stroke="currentColor"
        strokeWidth="1.9"
      />
      <path
        d="M9.6 10h4.8M9.6 12.8h4.8M9.6 15.4h2.6"
        stroke="currentColor"
        strokeWidth="1.8"
        strokeLinecap="round"
      />
    </svg>
  );
}

