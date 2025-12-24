# 🛡️ MyTracker - Stealth Digital Wellbeing & Focus Guard

> **v2.0 | Stealth Edition | Liquid Black UI**

**MyTracker** is not just another usage tracker; it is a **Stealth Mode Digital Wellbeing Assistant** designed to help users regain control over their digital lives without intrusive notifications. Built with a futuristic **"Liquid Black"** aesthetic, it operates silently in the background to monitor usage, enforce focus limits, and protect battery health.

---

## 📱 Screenshots (Add your screenshots here)
| Dashboard (Stealth) | Control Center | Focus Action |
|:---:|:---:|:---:|
| ![Home](LINK_TO_IMAGE_1) | ![Control](LINK_TO_IMAGE_2) | ![Action](LINK_TO_IMAGE_3) |

---

## 🔥 Key Features

### 1. 🌑 Stealth Dashboard (Liquid Black UI)
- Designed with a **futuristic, dark-matter aesthetic** to reduce eye strain and look professional.
- **Glassmorphism & Matte Finish** UI elements for a premium feel.
- **Visual Usage Bars** replaced with a clean, unified list view.

### 2. 🎯 3-Stage Focus Control
Unlike simple blockers, MyTracker offers a granular **3-Step Slider Mechanism**:
- **⚪ Allow (Left):** Unrestricted access.
- **🟡 Warn (Middle):** Gentle nudges to discourage usage.
- **🔴 Block (Right):** Strict lockout mode for maximum focus.

### 3. 🔋 Smart Battery Guardian
- Monitors battery levels in real-time using **Background Services**.
- Triggers a **Custom Alarm** when the battery hits a user-defined limit (e.g., 90%) to prevent overcharging.
- Works even when the app is killed (Service Persistence).

### 4. 📊 Precision Usage Analytics
- Uses `UsageStatsManager` to retrieve **accurate app time data**.
- Sorts apps intelligently based on daily usage.
- Real-time refresh logic with optimized performance.

---

## 🛠️ Tech Stack & Architecture

- **Language:** Kotlin (100%)
- **Architecture:** MVVM (Model-View-ViewModel) pattern support.
- **Core Components:**
  - `Foreground Service`: For persistent monitoring (Battery & Blocker).
  - `UsageStatsManager API`: For fetching system-level app usage data.
  - `BroadcastReceiver`: For handling system events (Boot Completed, Battery Changes).
  - `WindowManager`: For drawing overlay views (Focus blocking screen).
- **UI/UX:**
  - Custom XML Drawables (Stealth Plates, Liquid Gradients).
  - `RecyclerView` with efficient ViewBinding.
  - Dynamic Tinting Logic for Sliders (White -> Yellow -> Red).

---

## 🚀 How to Run

1. Clone the repo:
   ```bash
   git clone [https://github.com/your-username/MyTracker-Android.git](https://github.com/your-username/MyTracker-Android.git)

2. Open in Android Studio (Koala/Ladybug or later).

3. Sync Gradle and Run on a device/emulator (Min SDK: 24).

4. Permissions Required:
  - Usage Access (To track time).
  - Display Over Other Apps (To show block screen).
  - Battery Optimization (Optional, for uninterrupted background service).

Made by Nirav.
