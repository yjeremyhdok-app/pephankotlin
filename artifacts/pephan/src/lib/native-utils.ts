import { Capacitor, registerPlugin } from "@capacitor/core";

interface NativeUtilsPlugin {
  copyText(options: { text: string; label?: string }): Promise<{ copied: boolean }>;
  shareText(options: { text: string; title?: string }): Promise<void>;
  saveFile(options: {
    fileName: string;
    content: string;
    mimeType?: string;
  }): Promise<{ saved: boolean; canceled?: boolean; uri?: string }>;
  saveImage(options: {
    fileName: string;
    dataUrl: string;
  }): Promise<{ saved: boolean; canceled?: boolean; uri?: string }>;
}

const NativeUtils = registerPlugin<NativeUtilsPlugin>("NativeUtils");

function hasNativeUtils(): boolean {
  try {
    if (Capacitor.isNativePlatform() && Capacitor.isPluginAvailable("NativeUtils")) {
      return true;
    }
    const cap = typeof window !== "undefined" ? (window as any).Capacitor : null;
    return Boolean(cap?.PluginHeaders?.some?.((h: any) => h?.name === "NativeUtils"));
  } catch {
    return false;
  }
}

export async function copyTextNative(text: string, label = "PEPHAN"): Promise<boolean> {
  if (!text) return false;
  if (hasNativeUtils()) {
    try {
      const res = await NativeUtils.copyText({ text, label });
      if (res?.copied) return true;
    } catch {}
  }
  try {
    if (typeof navigator !== "undefined" && navigator.clipboard?.writeText) {
      await navigator.clipboard.writeText(text);
      return true;
    }
  } catch {}
  try {
    const el = document.createElement("textarea");
    el.value = text;
    el.style.position = "fixed";
    el.style.opacity = "0";
    document.body.appendChild(el);
    el.select();
    const ok = document.execCommand("copy");
    document.body.removeChild(el);
    return ok;
  } catch {
    return false;
  }
}

export async function shareTextNative(text: string, title = "PEPHAN"): Promise<boolean> {
  if (!text) return false;
  if (hasNativeUtils()) {
    try {
      await NativeUtils.shareText({ text, title });
      return true;
    } catch {}
  }
  try {
    if (typeof navigator !== "undefined" && typeof navigator.share === "function") {
      await navigator.share({ title, text });
      return true;
    }
  } catch {}
  return copyTextNative(text, title);
}

export async function saveTextFileNative(
  fileName: string,
  content: string,
  mimeType = "application/json"
): Promise<{ saved: boolean; canceled?: boolean }> {
  if (hasNativeUtils()) {
    try {
      return await NativeUtils.saveFile({ fileName, content, mimeType });
    } catch {
      return { saved: false };
    }
  }
  try {
    const blob = new Blob([content], { type: mimeType });
    const url = URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = url;
    a.download = fileName;
    a.click();
    setTimeout(() => URL.revokeObjectURL(url), 1000);
    return { saved: true };
  } catch {
    return { saved: false };
  }
}

export async function saveImageNative(
  fileName: string,
  dataUrl: string
): Promise<{ saved: boolean; canceled?: boolean }> {
  if (!dataUrl) return { saved: false };
  if (hasNativeUtils()) {
    try {
      return await NativeUtils.saveImage({ fileName, dataUrl });
    } catch {
      return { saved: false };
    }
  }
  try {
    const link = document.createElement("a");
    link.href = dataUrl;
    link.download = fileName;
    link.click();
    return { saved: true };
  } catch {
    return { saved: false };
  }
}
