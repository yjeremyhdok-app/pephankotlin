import { useEffect, useRef, useState, useCallback } from "react";
import { createPortal } from "react-dom";
import { Capacitor, registerPlugin } from "@capacitor/core";
import { ArrowLeft, Printer } from "lucide-react";
import { CN } from "@/theme/cornerNook";

interface NativePrintPlugin {
  printHtml(options: { html: string; jobName?: string }): Promise<void>;
}

const NativePrint = registerPlugin<NativePrintPlugin>("NativePrint");

function hasNativePrint(): boolean {
  try {
    if (Capacitor.isNativePlatform() && Capacitor.isPluginAvailable("NativePrint")) {
      return true;
    }
    const cap = typeof window !== "undefined" ? (window as any).Capacitor : null;
    if (cap?.PluginHeaders?.some?.((h: any) => h?.name === "NativePrint")) {
      return true;
    }
    return false;
  } catch {
    return false;
  }
}

interface PrintPayload {
  html: string;
  title: string;
}

type Listener = (payload: PrintPayload | null) => void;
const listeners = new Set<Listener>();
let currentPayload: PrintPayload | null = null;

function emit(payload: PrintPayload | null) {
  currentPayload = payload;
  listeners.forEach((fn) => fn(payload));
}

function sanitizePrintHtml(rawHtml: string): string {
  // Strip inline scripts (e.g. legacy window.onload auto-print) so preview never traps navigation or double-prints.
  return rawHtml.replace(/<script\b[^>]*>[\s\S]*?<\/script>/gi, "");
}

export function openPrintPreview(html: string, title = "Bản in"): void {
  const cleanHtml = sanitizePrintHtml(html);
  emit({ html: cleanHtml, title });
}

export function closePrintPreview(): void {
  emit(null);
}

export function PrintPreviewHost() {
  const [payload, setPayload] = useState<PrintPayload | null>(currentPayload);
  const [printing, setPrinting] = useState(false);
  const iframeRef = useRef<HTMLIFrameElement | null>(null);
  const pushedHistoryRef = useRef(false);

  useEffect(() => {
    const onChange: Listener = (next) => setPayload(next);
    listeners.add(onChange);
    return () => {
      listeners.delete(onChange);
    };
  }, []);

  const handleClose = useCallback(() => {
    if (pushedHistoryRef.current) {
      pushedHistoryRef.current = false;
      emit(null);
      try {
        if (window.history.state?.pephanPrintPreview) {
          window.history.back();
        }
      } catch {}
      return;
    }
    emit(null);
  }, []);

  // Intercept Android hardware back / swipe-back so it closes the preview instead of leaving the app.
  useEffect(() => {
    if (!payload) {
      pushedHistoryRef.current = false;
      return;
    }

    try {
      if (!window.history.state?.pephanPrintPreview) {
        window.history.pushState({ ...(window.history.state || {}), pephanPrintPreview: true }, "");
        pushedHistoryRef.current = true;
      }
    } catch {}

    const onPopState = () => {
      pushedHistoryRef.current = false;
      emit(null);
    };

    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === "Escape") {
        handleClose();
      }
    };

    window.addEventListener("popstate", onPopState);
    window.addEventListener("keydown", onKeyDown);
    return () => {
      window.removeEventListener("popstate", onPopState);
      window.removeEventListener("keydown", onKeyDown);
    };
  }, [payload, handleClose]);

  const handleTriggerPrint = useCallback(async () => {
    if (!payload || printing) return;
    setPrinting(true);
    try {
      if (hasNativePrint()) {
        await NativePrint.printHtml({
          html: payload.html,
          jobName: payload.title || "PEPHAN",
        });
        return;
      }
      const win = iframeRef.current?.contentWindow;
      if (win) {
        win.focus();
        win.print();
      } else {
        window.print();
      }
    } catch {
      try {
        iframeRef.current?.contentWindow?.print();
      } catch {}
    } finally {
      window.setTimeout(() => setPrinting(false), 350);
    }
  }, [payload, printing]);

  if (!payload || typeof document === "undefined") return null;

  return createPortal(
    <div
      className="fixed inset-0 z-[9995] flex flex-col"
      style={{ backgroundColor: CN.canvas, fontFamily: CN.fontBody }}
      role="dialog"
      aria-modal="true"
      aria-label={payload.title}
    >
      <div
        className="shrink-0 flex items-center justify-between gap-2 px-3 pb-2.5"
        style={{
          paddingTop: "calc(10px + var(--safe-top, 0px))",
          paddingLeft: "max(12px, var(--safe-left, 0px))",
          paddingRight: "max(12px, var(--safe-right, 0px))",
          backgroundColor: CN.surface,
          borderBottom: `1px solid ${CN.hairline}`,
        }}
      >
        <button
          type="button"
          onClick={handleClose}
          className="h-9 px-3 rounded-full inline-flex items-center gap-1.5 text-[13px] font-extrabold active:scale-95 transition-transform cursor-pointer shrink-0"
          style={{
            backgroundColor: CN.well,
            color: CN.ink,
            fontFamily: CN.fontRounded,
          }}
        >
          <ArrowLeft className="w-4 h-4 shrink-0" />
          <span>Quay lại</span>
        </button>

        <span
          className="text-[14px] font-extrabold truncate text-center min-w-0 flex-1"
          style={{ color: CN.ink, fontFamily: CN.fontRounded }}
        >
          {payload.title}
        </span>

        <button
          type="button"
          onClick={handleTriggerPrint}
          disabled={printing}
          className="h-9 px-3.5 rounded-full inline-flex items-center gap-1.5 text-[13px] font-extrabold active:scale-95 transition-transform cursor-pointer shrink-0 disabled:opacity-60"
          style={{
            backgroundColor: CN.ink,
            color: CN.inkInverse,
            fontFamily: CN.fontRounded,
          }}
        >
          <Printer className="w-4 h-4 shrink-0" />
          <span>In / PDF</span>
        </button>
      </div>

      <div
        className="flex-1 min-h-0 overflow-hidden bg-white"
        style={{
          paddingBottom: "var(--safe-bottom, 0px)",
        }}
      >
        <iframe
          ref={iframeRef}
          title={payload.title}
          srcDoc={payload.html}
          sandbox="allow-same-origin allow-modals"
          className="w-full h-full border-0 bg-white"
        />
      </div>
    </div>,
    document.body
  );
}
