import { createRoot } from "react-dom/client";
import App from "./App";
import "./index.css";

const isAndroid = /Android/i.test(navigator.userAgent);
if (isAndroid) {
  document.documentElement.classList.add("is-android");
}

const isEditableTarget = (target: EventTarget | null) =>
  target instanceof HTMLElement &&
  Boolean(target.closest('input, textarea, select, [contenteditable="true"], [contenteditable=""]'));

// Prevent Safari/iOS from showing the selection loupe or native callout on
// the app surface. Form controls are intentionally excluded so they remain
// selectable/editable while typing.
document.addEventListener("selectstart", (e) => {
  if (!isEditableTarget(e.target)) e.preventDefault();
});
document.addEventListener("contextmenu", (e) => {
  if (!isEditableTarget(e.target)) e.preventDefault();
});

// Safari exposes pinch and gesture zoom through these non-standard events.
// Skip non-passive gesture listeners on Android Chrome so the browser can
// scroll and respond to taps immediately without waiting on the main thread.
if (!isAndroid) {
  for (const eventName of ["gesturestart", "gesturechange", "gestureend", "dblclick"]) {
    document.addEventListener(eventName, (e) => {
      if (!isEditableTarget(e.target)) e.preventDefault();
    }, { passive: false });
  }

  let lastTouchEnd = 0;
  let lastTouchX = 0;
  let lastTouchY = 0;
  document.addEventListener("touchend", (e) => {
    if (e.touches.length > 0 || e.changedTouches.length !== 1) return;
    const touch = e.changedTouches[0];
    const now = Date.now();
    const isInteractive = e.target instanceof HTMLElement &&
      Boolean(e.target.closest('button, a, input, textarea, select, label, [role="button"], [contenteditable="true"], [contenteditable=""]'));
    const sameSpot =
      Math.abs(touch.clientX - lastTouchX) < 28 &&
      Math.abs(touch.clientY - lastTouchY) < 28;
    if (!isInteractive && sameSpot && now - lastTouchEnd <= 320 && e.cancelable) {
      e.preventDefault();
    }
    lastTouchEnd = now;
    lastTouchX = touch.clientX;
    lastTouchY = touch.clientY;
  }, { passive: false });
}

createRoot(document.getElementById("root")!).render(<App />);
