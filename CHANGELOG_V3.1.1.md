# v3.1.1 — Quick Fix

A performance, UI elasticity, dynamic color, blur consistency, and download engine update building on **v3.1.0**.

---

## Quick Fix Highlights

* **Dynamic Song Color on Mini-Player & Bottom Dock:** Synced the liquid-glass mini-player, bottom dock, and active selection pill with live artwork-driven accent colors when dynamic theming is enabled.
* **Clean Update & UI Labels:** Removed leftover legacy labels across update prompts, download paths, and localized interface strings.

---

## Download System Upgrades

* **Flexible Download Organization:** Configurable download folder structures—**Single Folder**, **By Artist**, **By Album**, or **Artist / Album / Song**—alongside customizable download destination paths under **Settings › Downloads**.
* **Faster Parallel Downloads:** Upgraded batch download throughput with **4 parallel download workers**, larger stream buffers, cleaner cancellation, and consistent progress reporting.

---

## UI Elasticity, Blur & Visual Fixes

* **Major UI Elasticity Improvements:** Refined elastic touch physics, press/stretch response, and liquid droplet dock interactions for a noticeably more tactile and responsive feel.
* **Blur & Live Appearance Fixes:** Fixed multiple areas where dynamic blur, glass effects, and live appearance changes failed to apply or retain across theme switches, style changes, and back navigation.
* **Crisp Surface & Corner Highlights:** Improved glass surface clarity, corner specular highlights, and layered backdrop rendering.

---

## Animations & Performance

* **More Stable & Smoother Animations:** Full R8 Compose optimization paired with Baseline Profile AOT compilation for consistent **60/120fps** scrolling, page transitions, and lower frame drops.
* **Upgraded Like & Menu Motion:** Bouncier heart-pop animation with **1-second floating mini-hearts** and burst particles, alongside retuned spring physics for faster, snappier menus.
* **Lower Heat & Audio Stability:** Improved stream fallback reliability alongside lock-free audio buffering and low-allocation DSP paths for cooler, stutter-free playback.

---

## Additional Polish

* **Notification & Status Icon Refinement:** Sharp, consistent playback and download notification icons across Android versions.
* **Reliable In-App Updates:** Pre-install APK archive validation and clean update prompt formatting.

---

## Installation Notes

* **Architecture:** `arm64-v8a` (Android 8.0 / API 26+).
* **Upgrading from v3.1.0:** Installs directly over the previous release build when signed with the same release key. If upgrading from a debug or test build, uninstall the test build first before installing this release.
