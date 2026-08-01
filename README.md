#  🧠⚡ Dopamine Lock

**Break the scroll. Reclaim your focus.**

An Android app that helps you break phone addiction by blocking distracting apps with quizzes, urge‑surfing exercises, and journaling—all wrapped in a clean Jetpack Compose UI.

---

## 🌟 Key Features

- 🎯 **App Blocking** – Select any app to lock. When opened, the lock screen appears.
- 🧩 **Quiz Unlock** – Answer educational questions (loaded from `questions.json`) to earn 5 minutes of usage.
- 🌊 **Urge Surfing** – Guided mindfulness exercises to help you ride out cravings without giving in.
- 📝 **Journaling** – Log your thoughts, triggers, and daily progress to build self-awareness.
- 📊 **Usage Tracking** – Background service tracks how long you use apps.
- 🔄 **Auto‑Restart** – Tracking resumes automatically after device reboot (via `BootReceiver`).
- 🧠 **Brain Gate** – An extra checkpoint for mindfulness before unlocking (see `BrainGateActivity`).

---

## ⚠️ Important Permissions (Required!)

This app needs special permissions to work properly. You'll be prompted to enable them on first launch:

| Permission | Why it’s needed |
|------------|-----------------|
| 👑 **Device Administrator** | To reliably lock and manage apps (`DeviceAdminReceiver`). |
| 🪟 **Overlay / Draw over other apps** | To show the lock screen overlay when a blocked app is opened (`OverlayActivity`). |
| ♿ **Accessibility Service** | To detect when blocked apps are launched (uses `accessibility_service_config.xml`). |
| 📂 **Storage (optional)** | For exporting/importing journal data. |

> ❗ **Important:** Without these permissions, the app will not block apps correctly. Make sure to grant them when prompted.

---

## 🛠️ Tech Stack

| Component              | Technology                     |
|------------------------|--------------------------------|
| Language               | Kotlin 100%                    |
| UI Toolkit             | Jetpack Compose (Material 3)   |
| Architecture           | MVVM (ViewModel + Repository)  |
| Local Database         | Room (SQLite)                  |
| Dependency Injection   | Manual (no Dagger/Hilt)        |
| Background Processing  | `Service` + `BroadcastReceiver` |
| Build System           | Gradle (Kotlin DSL)            |

---

## 🚀 How to Run

1. **Clone the repo**  
   ```bash
   git clone https://github.com/Sushanth-Patel/Dopamine_Lock.git
2. **Open in Android Studio** – Select Open an existing project.
3. **Sync Gradle** - Wait for dependencies to download.
4. **Build & Run** - Connect a device/emulator (API 24+) and hit Run.
5. **Grant Permissions** - When the app launches:
Enable Device Administrator.
Enable Overlay permission.
Enable Accessibility Service for the app.

---
**Download the App**

[![Download APK](https://img.shields.io/badge/Download-APK-blue)]([https://github.com/Sushanth-Patel/Dopamine_Lock/releases/tag/v1.0.0])
https://github.com/Sushanth-Patel/Dopamine_Lock/releases/download/v1.0.0/app-debug.apk

---
