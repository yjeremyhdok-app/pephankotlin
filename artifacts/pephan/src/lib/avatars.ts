import { useEffect, useState } from "react";

const WORKER_AVATARS_KEY = "pephan_worker_avatars";
const OWNER_AVATARS_KEY = "pephan_owner_avatars";
const PROFILE_AVATAR_KEY = "pephan_profile_avatar";
export const AVATARS_CHANGED_EVENT = "pephan:avatars-changed";

type AvatarMap = Record<string, string>;

const avatarMapCache = new Map<string, AvatarMap>();

function readMap(storageKey: string): AvatarMap {
  const cached = avatarMapCache.get(storageKey);
  if (cached) return cached;
  try {
    const raw = localStorage.getItem(storageKey);
    if (!raw) {
      const empty: AvatarMap = {};
      avatarMapCache.set(storageKey, empty);
      return empty;
    }
    const parsed = JSON.parse(raw);
    const result = parsed && typeof parsed === "object" ? (parsed as AvatarMap) : {};
    avatarMapCache.set(storageKey, result);
    return result;
  } catch {
    const empty: AvatarMap = {};
    avatarMapCache.set(storageKey, empty);
    return empty;
  }
}

function writeMap(storageKey: string, map: AvatarMap): boolean {
  try {
    const copy = { ...map };
    localStorage.setItem(storageKey, JSON.stringify(copy));
    avatarMapCache.set(storageKey, copy);
    window.dispatchEvent(new CustomEvent(AVATARS_CHANGED_EVENT, { detail: { storageKey } }));
    return true;
  } catch {
    return false;
  }
}

export function getWorkerAvatar(workerId?: number | null): string | null {
  if (!workerId) return null;
  return readMap(WORKER_AVATARS_KEY)[String(workerId)] ?? null;
}

export function setWorkerAvatar(workerId: number, dataUrl: string): boolean {
  const map = readMap(WORKER_AVATARS_KEY);
  map[String(workerId)] = dataUrl;
  return writeMap(WORKER_AVATARS_KEY, map);
}

export function removeWorkerAvatar(workerId: number): void {
  const map = readMap(WORKER_AVATARS_KEY);
  const key = String(workerId);
  if (!(key in map)) return;
  delete map[key];
  writeMap(WORKER_AVATARS_KEY, map);
}

export function getOwnerAvatar(ownerId?: number | null): string | null {
  if (!ownerId) return null;
  return readMap(OWNER_AVATARS_KEY)[String(ownerId)] ?? null;
}

export function setOwnerAvatar(ownerId: number, dataUrl: string): boolean {
  const map = readMap(OWNER_AVATARS_KEY);
  map[String(ownerId)] = dataUrl;
  return writeMap(OWNER_AVATARS_KEY, map);
}

export function removeOwnerAvatar(ownerId: number): void {
  const map = readMap(OWNER_AVATARS_KEY);
  const key = String(ownerId);
  if (!(key in map)) return;
  delete map[key];
  writeMap(OWNER_AVATARS_KEY, map);
}

function useAvatarFromKey(storageKey: string, id?: number | null): string | null {
  const [src, setSrc] = useState<string | null>(() => {
    if (!id) return null;
    return readMap(storageKey)[String(id)] ?? null;
  });

  useEffect(() => {
    if (!id) {
      setSrc((prev) => (prev === null ? prev : null));
      return;
    }
    const next = readMap(storageKey)[String(id)] ?? null;
    setSrc((prev) => (prev === next ? prev : next));
    const onChanged = (e: Event) => {
      const detail = (e as CustomEvent)?.detail;
      if (detail?.storageKey && detail.storageKey !== storageKey) return;
      const updated = readMap(storageKey)[String(id)] ?? null;
      setSrc((prev) => (prev === updated ? prev : updated));
    };
    const onStorage = (e: StorageEvent) => {
      if (e.key === storageKey || e.key === null) {
        if (e.key === null) avatarMapCache.clear();
        else avatarMapCache.delete(storageKey);
        const updated = readMap(storageKey)[String(id)] ?? null;
        setSrc((prev) => (prev === updated ? prev : updated));
      }
    };
    window.addEventListener(AVATARS_CHANGED_EVENT, onChanged);
    window.addEventListener("storage", onStorage);
    return () => {
      window.removeEventListener(AVATARS_CHANGED_EVENT, onChanged);
      window.removeEventListener("storage", onStorage);
    };
  }, [storageKey, id]);

  return src;
}

export function useWorkerAvatar(workerId?: number | null): string | null {
  return useAvatarFromKey(WORKER_AVATARS_KEY, workerId);
}

export function useOwnerAvatar(ownerId?: number | null): string | null {
  return useAvatarFromKey(OWNER_AVATARS_KEY, ownerId);
}

export function getProfileAvatar(): string | null {
  try {
    return localStorage.getItem(PROFILE_AVATAR_KEY) || null;
  } catch {
    return null;
  }
}

export function setProfileAvatar(dataUrl: string): boolean {
  try {
    localStorage.setItem(PROFILE_AVATAR_KEY, dataUrl);
    window.dispatchEvent(
      new CustomEvent(AVATARS_CHANGED_EVENT, { detail: { storageKey: PROFILE_AVATAR_KEY } })
    );
    return true;
  } catch {
    return false;
  }
}

export function removeProfileAvatar(): void {
  try {
    localStorage.removeItem(PROFILE_AVATAR_KEY);
    window.dispatchEvent(
      new CustomEvent(AVATARS_CHANGED_EVENT, { detail: { storageKey: PROFILE_AVATAR_KEY } })
    );
  } catch {
    // ignore
  }
}

export function useProfileAvatar(): string | null {
  const [src, setSrc] = useState<string | null>(() => getProfileAvatar());

  useEffect(() => {
    const sync = () => setSrc(getProfileAvatar());
    sync();
    const onChanged = () => sync();
    const onStorage = (e: StorageEvent) => {
      if (e.key === PROFILE_AVATAR_KEY || e.key === null) sync();
    };
    window.addEventListener(AVATARS_CHANGED_EVENT, onChanged);
    window.addEventListener("storage", onStorage);
    return () => {
      window.removeEventListener(AVATARS_CHANGED_EVENT, onChanged);
      window.removeEventListener("storage", onStorage);
    };
  }, []);

  return src;
}

export async function compressImageToAvatar(file: File, outputSize = 256): Promise<string> {
  const dataUrl = await new Promise<string>((resolve, reject) => {
    const reader = new FileReader();
    reader.onload = () => resolve(String(reader.result ?? ""));
    reader.onerror = () => reject(new Error("read_failed"));
    reader.readAsDataURL(file);
  });

  const img = await new Promise<HTMLImageElement>((resolve, reject) => {
    const el = new Image();
    el.onload = () => resolve(el);
    el.onerror = () => reject(new Error("decode_failed"));
    el.src = dataUrl;
  });

  const srcW = img.naturalWidth || img.width;
  const srcH = img.naturalHeight || img.height;
  if (!srcW || !srcH) throw new Error("invalid_dimensions");

  const side = Math.min(srcW, srcH);
  const sx = Math.max(0, Math.round((srcW - side) / 2));
  const sy = Math.max(0, Math.round((srcH - side) / 2));

  const canvas = document.createElement("canvas");
  canvas.width = outputSize;
  canvas.height = outputSize;
  const ctx = canvas.getContext("2d");
  if (!ctx) throw new Error("canvas_failed");

  ctx.imageSmoothingEnabled = true;
  ctx.imageSmoothingQuality = "high";
  ctx.drawImage(img, sx, sy, side, side, 0, 0, outputSize, outputSize);

  const webp = canvas.toDataURL("image/webp", 0.82);
  if (webp.startsWith("data:image/webp")) return webp;
  return canvas.toDataURL("image/jpeg", 0.82);
}
