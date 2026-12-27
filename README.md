# Dopamine Lock

**Break the scroll. Reclaim your focus.**

An Android app that helps you cut down phone addiction by blocking distracting apps with quizzes, urge-surfing exercises, and journaling, wrapped in a clean Jetpack Compose UI.

---

## Key Features

- **App Blocking:** Select any app to lock. When opened, the lock screen appears.
- **Quiz Unlock:** Answer educational questions (loaded from `questions.json`) to earn 5 minutes of usage.
- **Urge Surfing:** Guided mindfulness exercises to ride out cravings without giving in.
- **Journaling:** Log thoughts, triggers, and daily progress to build self-awareness.
- **Usage Tracking:** Background service tracks how long you spend in apps.
- **Auto-Restart:** Tracking resumes automatically after device reboot (via `BootReceiver`).
- **Brain Gate:** An extra mindfulness checkpoint before unlocking (see `BrainGateActivity`).

---

## Important Permissions

This app requires special Android permissions to block apps properly. You will be prompted to enable them on first launch:

| Permission | Why it is needed |
| :--- | :--- |
| **Device Administrator** | To reliably lock and manage apps (`DeviceAdminReceiver`). |
| **Overlay / Draw over other apps** | To show the lock screen overlay when a blocked app is opened (`OverlayActivity`). |
| **Accessibility Service** | To detect when blocked apps are launched. |
| **Storage (optional)** | For exporting or importing journal data. |

Without these permissions, app blocking will not work as expected.

---

## Tech Stack

| Component | Technology |
| :--- | :--- |
| Language | Kotlin |
| UI Toolkit | Jetpack Compose (Material 3) |
| Architecture | MVVM (ViewModel + Repository) |
| Local Database | Room (SQLite) |
| Dependency Injection | Manual (no Dagger/Hilt) |
| Background Processing | `Service` + `BroadcastReceiver` |
| Build System | Gradle (Kotlin DSL) |

---

## How to Run

1. Clone the repo:
   ```bash
   git clone https://github.com/Sushanth-Patel/Dopamine_Lock.git
   ```
2. Open the project in Android Studio.
3. Wait for Gradle sync to finish.
4. Connect a device or emulator (API 24+) and hit Run.
5. Enable Device Administrator, Overlay, and Accessibility Service when prompted.

---

## Download

[![Download APK](https://img.shields.io/badge/Download-APK-blue)](https://github.com/Sushanth-Patel/Dopamine_Lock/releases/download/v1.0.0/app-debug.apk)

---

## License

Licensed under the [MIT License](./LICENSE).
