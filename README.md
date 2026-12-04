<div align="center">
  <img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher_round.png" width="96" height="96" alt="Focus Lock Logo" />
  <h1>Focus Lock</h1>
  <p><strong>A distraction-free Android digital detox &amp; study-lock app built with Kotlin and Jetpack Compose.</strong></p>
  <p>
    <a href="https://github.com/HSG24/Focus-Lock/releases/latest">
      <img src="https://img.shields.io/github/v/release/HSG24/Focus-Lock?label=Download%20APK&color=brightgreen&style=flat" alt="Download Latest APK" />
    </a>
    <img src="https://img.shields.io/badge/Android-7.0%2B%20(API%2024--36)-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android 7.0+" />
    <img src="https://img.shields.io/badge/Kotlin-2.2.10-7F52FF?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin" />
    <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
    <img src="https://img.shields.io/badge/Widgets-Jetpack%20Glance-0F9D58?style=flat-square" alt="Jetpack Glance" />
  </p>
  <br />
  <img src="docs/images/hero_banner.jpg" width="100%" alt="Focus Lock Hero Illustration" />
</div>

<br />

**Focus Lock** helps you put your phone down when you need to concentrate by locking distractions behind a calm focus screen, keeping only essential apps within reach, and rewarding steady habits with XP, streaks, and ranks.

## Download

| | Download | Needs |
| --- | --- | --- |
| **Android** *(Standard — No Notification Blocker)* | [**Download APK**](https://github.com/HSG24/Focus-Lock/releases/latest/download/Focus-Lock-Standard.apk) | Android 7.0+ (`API 24+`). Installs cleanly **without ADB or turning off Google Play Protect** (does not include `NotificationListenerService`, Notification Blocker, or Notification Summary). |
| **Android** *(With Notification Blocker)* | [**Download APK**](https://github.com/HSG24/Focus-Lock/releases/latest/download/Focus-Lock-Notification-Blocker.apk) | Android 7.0+ (`API 24+`). **Requires ADB install or turning off Google Play Protect** (Play Protect blocks sideloaded apps declaring `NotificationListenerService`). Identical version & features plus Notification Blocker — Focus Lock **only uses Notification Access for the Notification Summary feature**. |

> Both APKs share the exact same version number and everything else is identical apart from the notification feature. Clicking either **Download APK** link starts downloading the latest release `.apk` directly.

---

## Table of Contents

- [Download](#download)
- [Why Focus Lock?](#why-focus-lock)
- [Getting Started (For Users)](#getting-started-for-users)
- [Features at a Glance](#features-at-a-glance)
- [Visual Themes & Home Screen Widgets](#visual-themes--home-screen-widgets)
- [Security, Privacy & Anti-Bypass Design](#security-privacy--anti-bypass-design)
- [Permissions Explained Simply](#permissions-explained-simply)
- [Developer Reference](#developer-reference)
  - [Tech Stack](#tech-stack)
  - [Project Structure](#project-structure)
  - [Building from Source](#building-from-source)
  - [Automated Releases (GitHub Actions)](#automated-releases-github-actions)

---

## Why Focus Lock?

Most app blockers are either too easy to dismiss with a single tap or too restrictive when you genuinely need to answer a phone call. Focus Lock gives you a distraction-free lock screen that:

- **Adds healthy friction** before you can leave early (10 fresh brain-teaser questions you cannot just muscle-memory through).
- **Keeps essentials accessible** so you can still open Phone, Camera/Lens, or apps you explicitly allow.
- **Runs on autopilot** with scheduled lock windows that start and end at exact times.
- **Respects your privacy** by keeping your data on your device with no sign-up required.

---

## Getting Started (For Users)

1. Pick your preferred variant from the **[Download](#download)** table above to download the latest signed `.apk` directly (`Focus-Lock-Standard.apk` for hassle-free normal installation, or `Focus-Lock-Notification-Blocker.apk` if you want blocked notification summaries via ADB / with Play Protect off).
2. Open **Focus Lock** and complete the quick step-by-step setup to grant **Display over other apps**, **Usage Access**, and (if using schedules) **Alarms & reminders**.
3. *(Optional)* Enable **Power Guard** (and **Notification Shield** if using the Notification Blocker build) in **Settings** for extra distraction protection.
4. Pick your favorite theme (**Dot**, **Glass**, or **Solar Amber**), choose your allowed essential apps, and slide **Focus Lock** to start your first session.

> [!NOTE]
> Because the APK is sideloaded outside the Google Play Store, Android will prompt you to allow **Install unknown apps** during installation. On Android 13+, you may also need to open **App Info → ⋮ (top-right menu) → Allow restricted settings** before Android lets you grant **Accessibility** (*Power Guard*) or **Notification Access**.

---

## Features at a Glance

<table align="center">
  <tr>
    <td align="center" valign="top">
      <img src="docs/images/Screenshot_home.png" width="220" height="auto" alt="Focus Lock Home Dashboard" /><br />
      <strong>Focus Dashboard (Dot Theme)</strong><br />
      <sub>Daily goal dial, XP rank badge, and slide-to-focus control</sub>
    </td>
    <td align="center" valign="top">
      <img src="docs/images/Screenshot_lock.png" width="220" height="auto" alt="Active Focus Mode Lock Screen" /><br />
      <strong>Active Focus Mode</strong><br />
      <sub>Live elapsed timer, streak counter, silenced count &amp; Essential Access</sub>
    </td>
    <td align="center" valign="top">
      <img src="docs/images/Screenshot_quiz.png" width="220" height="auto" alt="10-Question Unlock Challenge" /><br />
      <strong>10-Question Unlock Quiz</strong><br />
      <sub>Procedural anti-exit challenges with built-in keyboard</sub>
    </td>
  </tr>
</table>

### Focus Lock & Anti-Exit Flow
- **One-Tap Focus Mode:** Slide or tap on the home screen (or tap Quick Lock from any home screen widget) to lock your phone immediately.
- **Essential Apps Dock:** Choose exactly which apps stay usable during a lock (displayed as a **Pill Row** or **Grid**), so you never get locked out of calls or study tools.
- **10-Question Unlock Challenge:** To end a manual lock early—or trigger **Emergency Unlock** during a scheduled lock—you must solve 10 procedural questions across four categories:
  - *Odd One Out* (8 themed word pools)
  - *Number Reflex & Quick Math*
  - *Visual Emoji Algebra & Symbol Puzzles*
  - *Word Unscramble*
- **No Repeat Questions & 3 Difficulty Levels:** Choose **Easy**, **Default**, or **Hard**. Question signatures are saved locally so you never get the exact same question twice.

### Scheduled Focus Windows
- **Flexible Schedules:** Create daily, weekday, weekend, custom-day, or one-time focus schedules using a clean start/end time picker.
- **Exact Timing & Recovery:** Powered by Android exact alarms (`AlarmManager`) with automatic recovery after device reboots, app updates, or time-zone changes.
- **Auto-Unlock & Emergency Exit:** Scheduled sessions unlock automatically when the timer ends, or let you exit early via the 10-question Emergency Unlock quiz (for a `-300 XP` penalty).

### Dynamic Island & Focus Cat Companion
- **5 Modular Live Islands:** Toggle Dynamic Island as a whole or configure each everyday module individually from **Settings → Dynamic Island** (or during first-time Welcome Setup):
  - **Focus Cat:** A live, battery-friendly ginger tabby companion on your Focus Lock screen and Unlock Quiz. Pet it for soft purring vibrations and floating hearts, tap **Feed** to drop a bowl of food and watch it run over and eat every bite, watch it swat sneaking blocked notifications, and see a compact cat-only judge react live to every right or wrong answer during the Unlock Quiz.
  - **Quick Return:** Keeps a compact live focus timer (and your cat's watchful gaze) while you use an allowed essential app. Tap once to jump straight back to Focus Lock.
  - **Session Heads-Up:** Shows a compact countdown ahead of an upcoming schedule (`1m`–`30m` lead time). Tap or swipe down to expand with **Start Now** or a one-time **Delay 10 min** button.
  - **Focus Wins:** Celebrates streaks, daily goal hits, and rank-ups—automatically waiting until both Focus Lock and your phone are unlocked if earned mid-session.
  - **Missed Alerts:** Holds your silenced notification digest persistently in the island after a session. Swipe down or tap to read and tap **OK** to clear it cleanly, or turn it off to keep the classic in-app summary sheet.
- **Ultra-Crisp Dot & Material You Styles + Elastic Gestures:** Pick **Dot** (true dot-matrix LED icons and pixel timers) or **Material You** independently of your app theme, expand fluidly via tap or swipe-down, and align precisely over any camera cutout using the pure-white **Customize Position & Size** studio with curvy black cards and an always-on black cutout guide.

### XP, Ranks, Streaks & Stats
- **Progress System:**
  - **+10 XP per hour** of focused time
  - **+100 XP** bonus when you hit your daily focus goal
  - **-150 XP** daily penalty if you miss your daily goal
  - **-300 XP** penalty for unlocking a scheduled session before it finishes
- **6 Rank Tiers:** Work your way from **Initiate** (`0 XP`) → **Apprentice** (`500 XP`) → **Tactician** (`1,500 XP`) → **Vanguard** (`3,500 XP`) → **Monk** (`7,000 XP`) → **Sovereign** (`15,000 XP`).
- **Interactive Analytics:** View **Day**, **Week**, and **Month** bar charts—tap any bar to inspect that specific hour or day in the main summary card, and tap again to return to the full period total. Includes a consistency heatmap calendar and streak tracking.

<table align="center">
  <tr>
    <td align="center" valign="top">
      <img src="docs/images/Screenshot_stats.png" width="220" height="auto" alt="Focus Stats and Hourly Activity Screen" /><br />
      <strong>Stats &amp; Hourly Activity Analytics</strong><br />
      <sub>Day / Week / Month breakdowns, daily goal bar, session count &amp; heatmap access</sub>
    </td>
  </tr>
</table>

### Share Cards, Backup & In-App Updates
- **Share Recap Cards & Links:** Generate polished focus recap images to share anywhere, or optionally create live or date-range web links (`focuslock-b6c0f.web.app`) that you can refresh or delete anytime.
- **Full JSON Backup & Restore:** Export all settings, focus history, XP, streaks, schedules, widget setups, and quiz history to a single `.json` file and preview the contents before restoring.
- **Built-In GitHub Updater & What's New:** Check for the latest release directly inside **Settings**, download the signed APK in-app, and install updates seamlessly.

---

## Visual Themes & Home Screen Widgets

<p align="center">
  <img src="docs/images/themes_and_widgets.jpg" width="100%" alt="Dot, Glass, and Solar Amber Visual Themes" />
</p>

### 3 Built-In Themes
- **Dot *(Default)*:** Pure `#000000` OLED black across the entire screen with glowing red overhead matrix dots, crisp dot-matrix typography, and industrial red accents.
- **Glass:** Deep smoked obsidian with frosted translucent surfaces and cool-silver lighting.
- **Solar Amber:** Warm dusk horizon aesthetic with amber instrument accents and chronograph styling.

### 6 Home Screen Widgets (Widget Studio)
Built with Jetpack Glance and fully customizable from **Settings → Widget Studio** (theme, surface style, and corner curve) with a direct **Add to Home Screen** button for each widget:

| Widget | Size | What It Shows |
| --- | --- | --- |
| **Focus Goal Ring** | `2×2` | Dotted daily goal ring, study time, XP rank, and quick lock |
| **Focus Clock** | `2×2` | Dot-matrix clock with one-tap Quick Lock |
| **Consistency Matrix** | `4×2` | Visual focus heatmap and active streak |
| **Next Schedule** | `4×2` | Countdown to your next scheduled lock window |
| **Daily Goal Bar** | `4×1` | Compact capsule progress bar with quick lock button |
| **Streak & Rank** | `2×2` | Current streak and rank tier badge |

---

## Security, Privacy & Anti-Bypass Design

<p align="center">
  <img src="docs/images/security_shield.jpg" width="100%" alt="Focus Lock Security, Notification Shield, and Local-First Privacy Architecture" />
</p>

```mermaid
flowchart LR
    A["Active Focus Session"] -->|"Open Blocked App"| B["Overlay Intercept (Return to Lock Screen)"]
    A -->|"Press Power Button"| C["Power Guard (Dismiss Power Menu)"]
    A -->|"Tap Emergency Exit"| D["10-Question Unlock Quiz"]
    D -->|"Pass (10/10)"| E["Session Unlocked (-300 XP Penalty)"]
    D -->|"Fail or Cancel"| A
```

Focus Lock is designed to enforce focus reliably without collecting unnecessary personal data:

- **Local-First Data Storage:** Your focus sessions, schedules, XP, streaks, settings, and quiz history are stored locally on your device using `SharedPreferences` and Jetpack `DataStore`. No account or sign-in is required.
- **Cloud Auto-Backup Disabled (`allowBackup="false"`):** Standard Android cloud backup is disabled in the manifest so app state isn't silently uploaded elsewhere; instead, you control your own exports via the manual JSON Backup & Restore tool.
- **Minimal, User-Initiated Network Usage:** The app stays offline during normal use. It only makes network requests when *you* explicitly:
  1. Check for or download an app update from the GitHub Releases API (`api.github.com/repos/HSG24/Focus-Lock/releases/latest`).
  2. Create, refresh, or revoke an optional Stats Share link (`focuslock-b6c0f-default-rtdb.asia-southeast1.firebasedatabase.app` / `focuslock-b6c0f.web.app`).
- **Scoped Power Menu Guard (Anti-Bypass):** When enabled, `FocusPowerBlockerAccessibilityService` only inspects `com.android.systemui` and `android` system dialogs *while a Focus Lock session is actively running* to dismiss the power/restart menu and prevent forced restarts. It never reads passwords, messages, or screen content outside active lock sessions.
- **Call-Safe Notification Shield:** When enabled, `FocusNotificationBlockerService` suppresses distracting notifications *only during active lock sessions* while always letting incoming phone calls and dialers through. Short summaries are saved locally so you can review what you missed after unlocking.
- **Scoped APK Installer Sharing:** In-app updates are downloaded to app cache and handed to the Android package installer using a non-exported `FileProvider` (`${applicationId}.fileprovider`).
- **Signed Release Builds:** Official GitHub releases are signed via Android `apksigner` using repository signing secrets so Android verifies package integrity on every update.

---

## Permissions Explained Simply

Focus Lock only asks for permissions needed to keep the lock screen working properly:

| Permission | Why It's Needed | Required? |
| --- | --- | --- |
| **Display over other apps** (`SYSTEM_ALERT_WINDOW`) | Shows the Focus Lock screen over other apps while a session is active | Yes |
| **Usage access** (`PACKAGE_USAGE_STATS`) | Detects if you leave the lock screen so non-allowed apps stay blocked | Yes |
| **Alarms & reminders** (`SCHEDULE_EXACT_ALARM`) | Starts and unlocks scheduled focus sessions on time | For Schedules |
| **Foreground service & Wake Lock** | Keeps the focus timer and overlay reliable until your session ends | Automatic |
| **Boot & package replaced receivers** | Restores your scheduled alarms automatically after a phone restart or update | Automatic |
| **Internet & network state** | Checks GitHub for app updates and creates optional share links | Optional |
| **Install unknown apps** (`REQUEST_INSTALL_PACKAGES`) | Lets you install APK updates downloaded from the in-app updater | Only for in-app updates |
| **Notification Access** *(Service)* | Silences distracting notifications during lock sessions and saves a local recap | Optional |
| **Accessibility Service** *(Power Guard)* | Blocks the system power/restart menu during active locks to prevent bypassing | Optional |

---

## Developer Reference

<details>
<summary><strong>Tech Stack, Project Structure, Building from Source &amp; Automated Releases</strong> (click to expand)</summary>

### Tech Stack

- **Language:** Kotlin (`2.2.10`)
- **UI Framework:** Jetpack Compose + Material Design 3
- **Home Screen Widgets:** Jetpack Glance (`1.1.1`)
- **Persistence & Background Work:** Jetpack DataStore (`1.1.7`), `SharedPreferences`, WorkManager (`2.12.0`), Exact `AlarmManager`
- **Networking:** OkHttp (`4.10.0`)
- **Build & Testing:** Android Gradle Plugin (`9.1.1`), Gradle (`9.3.1`), JUnit 4, Robolectric (`4.16.1`), Roborazzi (`1.59.0`)
- **SDK Compatibility:** `minSdk 24` · `targetSdk 36` · `compileSdk 36`

---

### Project Structure

```text
.
├── .github/workflows/build.yml        # Manual GitHub Actions APK build & release workflow
├── .gitattributes                     # Linguist exclusions for pure Kotlin language stats
├── LICENSE                            # MIT License
├── docs/images/                       # README illustrations & in-app screenshots
├── app/
│   ├── build.gradle.kts               # App module build & dependencies config
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml    # Activities, services, receivers, widgets & permissions
│       │   ├── java/com/example/
│       │   │   ├── AppLauncherActivity.kt    # Essential app launcher bridge
│       │   │   ├── FocusLockApp.kt           # Application class & alarm/stats initialization
│       │   │   ├── LensLauncherActivity.kt   # Camera/Lens essential shortcut launcher
│       │   │   ├── LockService.kt            # Core focus lock overlay service
│       │   │   ├── MainActivity.kt           # App entry point, navigation & sheets
│       │   │   ├── PhoneLauncherActivity.kt  # Dialer essential shortcut launcher
│       │   │   ├── XiaomiLauncherActivity.kt # OEM-compatible essential app launcher
│       │   │   ├── data/                     # Settings, XP, Quiz Engine, Schedules, Stats, Backup & Updater
│       │   │   ├── service/                  # Dynamic Island, Notification Shield, Power Guard & Schedule Alarms
│       │   │   ├── ui/                       # Compose screens, themes, components & lock UIs
│       │   │   ├── widget/                   # 6 Jetpack Glance widgets & Quick Lock launcher
│       │   │   └── worker/                   # Daily XP goal check worker
│       │   └── res/                   # Drawables, adaptive launcher icons, widget previews & fonts
│       └── test/java/com/example/     # Unit, Robolectric & Roborazzi UI tests
├── gradle/libs.versions.toml          # Centralized dependency version catalog
├── settings.gradle.kts                # Root Gradle project config
└── web-hosting/                       # Firebase Hosting config for optional stats share links
```

---

### Building from Source

#### Prerequisites
- **JDK 17**
- **Android SDK** (Platform 36)
- **Gradle 9.3.1** (via Gradle Wrapper or Android Studio)

#### Useful Commands

```bash
# Build debug APKs for both variants
./gradlew assembleStandardDebug assembleWithNotificationsDebug

# Build signed release APKs for both variants
./gradlew assembleStandardRelease assembleWithNotificationsRelease

# Run local JVM unit tests for both variants
./gradlew :app:testStandardDebugUnitTest :app:testWithNotificationsDebugUnitTest
```

> On Windows Command Prompt, use `gradlew.bat` instead of `./gradlew` (e.g., `gradlew.bat assembleDebug`).

---

### Automated Releases (GitHub Actions)

Releases are published manually from the **Actions** tab (`Build and Publish APK` via `workflow_dispatch`):

- **Optional Input (`custom_version`):** Provide an exact version such as `1.2.0`, or leave blank to auto-generate `1.0.<run_number>`.
- **Version Code:** Automatically set to `github.run_number`.
- **Signing Secrets Required in Repository Settings:**
  - `KEYSTORE_BASE64` — Base64-encoded release `.jks` / `.keystore` file
  - `KEYSTORE_PASSWORD` — Keystore password
  - `KEY_ALIAS` — Signing key alias
  - `KEY_PASSWORD` — Signing key password
- **Release Output:** Signs both `app-standard-release.apk` (`Focus-Lock-Standard.apk`) and `app-withNotifications-release.apk` (`Focus-Lock-Notification-Blocker.apk`) with `apksigner` at the exact same version, publishes both to the latest GitHub Release (`v<version>`), and marks the commit status check as passing.

</details>
