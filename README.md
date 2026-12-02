# Bonk 🛑🔨

> [!WARNING]
> **Work in Progress (WIP)** — This project is actively under development. Features, UI, and behavior are still evolving and may change frequently.

**Bonk** is a lightweight, distraction-free Android digital wellbeing utility (built with Kotlin and Jetpack Compose) designed to break mindless short-form video doomscrolling on **Instagram Reels** and **YouTube Shorts** (including ReVanced & Morphe YouTube).

---

## Planned & Current Features

- ⏱ **Session Limit Tracker**: Configurable unbroken watch-time limit before intervention.
- 💨 **Snappy 0ms Launcher Detection**: Dismisses tracking immediately when you switch apps or go Home.
- 📊 **Weekly Activity Graph**: Clean, two-tone daily breakdown of Reels vs. Shorts watch time.
- 🌙 **Custom Day Rollover**: Configurable day boundary (e.g. 12:00 AM to 12:00 PM) for late-night tracking accuracy.
- 🔒 **Privacy-First & Offline**: Zero network calls, zero tracking, zero ads, no third-party analytics.

---

## Permissions & Transparency

Bonk uses:
1. **Accessibility Service (`BIND_ACCESSIBILITY_SERVICE`)**: Used strictly to detect when the foreground view enters whitelisted short-form video packages (Instagram, YouTube, ReVanced, Morphe). No sensitive screen content or keystrokes are recorded.
2. **Display over other apps (`SYSTEM_ALERT_WINDOW`)**: Displays the session timer and intervention bubble.

---

## Status

Currently in active development — check back soon for updated builds and documentation.
