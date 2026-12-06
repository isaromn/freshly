<div align="center">

<img src="docs/assets/logo.png" alt="Freshly logo" width="110" />

# Freshly

**Scan your groceries, eat them before they expire, and see what you save.**

[![CI](https://github.com/isaromn/freshly/actions/workflows/ci.yml/badge.svg)](https://github.com/isaromn/freshly/actions/workflows/ci.yml)
![Tests](https://img.shields.io/badge/tests-247%20passing-brightgreen)
![Shared code](https://img.shields.io/badge/shared%20code-95%25-7F52FF)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Compose Multiplatform](https://img.shields.io/badge/Compose%20Multiplatform-1.12-4285F4?logo=jetpackcompose&logoColor=white)](https://www.jetbrains.com/compose-multiplatform/)
[![License: MIT](https://img.shields.io/badge/License-MIT-green.svg)](LICENSE)

**Android · iOS · Desktop** from one Kotlin Multiplatform codebase, UI included.

[🎬 Demo video](https://drive.google.com/file/d/1UE3sSy_K7aebWQOUcv81W_sNFWcuIiA7/view?usp=sharing) · [⬇️ Android APK](https://github.com/isaromn/freshly/releases/latest) · [⬇️ macOS app (Apple Silicon)](https://github.com/isaromn/freshly/releases/latest) · [▶️ Judge's walkthrough](#judges-walkthrough-2-minutes)

<img src="docs/assets/demo.gif" alt="Scanning the demo receipt, the pantry filling up and a recipe built from what expires first" width="300" />

</div>

---

> *"I'll cook it tomorrow."*

That is what my friends say when they open the fridge. Most of them live alone for the first time, between
classes, work and a tight budget, and tomorrow keeps ending the same way: slimy spinach, sour milk, money in the
bin. They don't want to waste food; they **forget what they have and when it expires**. Freshly remembers for them.

| 1.05 B tonnes | 60% | 673 M | 9.76 M tonnes |
|:---:|:---:|:---:|:---:|
| of food wasted in 2022 ([UNEP](https://www.unep.org/resources/publication/food-waste-index-report-2024)) | of it wasted at home ([UNEP](https://www.unep.org/resources/publication/food-waste-index-report-2024)) | people facing hunger in 2024 ([FAO](https://www.fao.org/newsroom/detail/sofi-2025--fao-calls-for-urgent--coordinated-and-inclusive-action-to-end-global-hunger)) | of food lost or wasted in Colombia every year ([DNP](https://www.tetrapak.com/es-co/about-tetra-pak/news-and-events/newsarchive/colombia-pierde-9-76-millones-de-toneladas-de-alimentos-al-ano--)) |

People who live alone waste the most food per person, and young adults waste more than older ones
([household study](https://edspace.american.edu/foodfueled/issues/volume-i/from-the-shelf-to-the-landfill-the-effect-of-socio-demographic-factors-on-wasting-behavior-and-the-impact-of-survey-methods-on-food-waste-reporting/),
[young adults, 2025](https://www.ncbi.nlm.nih.gov/pmc/articles/PMC12538431/)). Freshly is built for them.

## Contents

- [Judge's walkthrough (2 minutes)](#judges-walkthrough-2-minutes)
- [Kotlin Multiplatform highlights](#kotlin-multiplatform-highlights)
- [Screenshots](#screenshots)
- [What Freshly solves](#what-freshly-solves)
- [Features](#features)
- [Technical challenges](#technical-challenges)
- [Architecture and tech stack](#architecture-and-tech-stack)
- [Getting started, API keys, tests and limitations](#getting-started)
- [Roadmap](#roadmap)

## Judge's walkthrough (2 minutes)

**No API keys and no environment variables to configure.** The release builds and the source code include
**temporary Gemini and Unsplash keys for the judging period**, so the AI scanner, AI recipes and recipe photos work
out of the box on Android, iOS and Desktop.

### Option A: install the release (fastest)

Download the files from the [latest release](https://github.com/isaromn/freshly/releases/latest).

**Android (7.0 or newer)**

1. On the phone, download `Freshly-1.0-android.apk` and open it.
2. When Android asks, allow installing apps from this source, then tap **Install**.
3. Open **Freshly**.

On an emulator, drag the APK onto its window, or run `adb install Freshly-1.0-android.apk`.

**macOS (Apple Silicon)**

1. Download `Freshly-1.0-macos.dmg`, open it and drag **Freshly** to **Applications**.
2. Open Freshly. The app is not notarized, so the first time macOS blocks it: go to
   **System Settings → Privacy & Security**, scroll down and click **Open Anyway**.
   Alternatively, run `xattr -dr com.apple.quarantine /Applications/Freshly.app` in Terminal and open it again.

On Windows, Linux or an Intel Mac, use option B to run the desktop app.

### Option B: clone and run from source

**What you need**

| To run | You need |
|---|---|
| Desktop (Windows, macOS, Linux) | **Git**, **internet** and a **JDK 17 or newer** (JDK 21 recommended) |
| Android | Android Studio, which brings its own JDK and the Android SDK |
| iOS | A Mac with Xcode and a JDK installed on the Mac |

Nothing else: no environment variables, no API keys and no other installs. Gradle downloads every library by
itself.

1. **Check Java.** Run `java -version` and look at the first line:

   | It shows | What to do |
   |---|---|
   | version **21** | Go to step 2. Gradle uses this JDK and downloads nothing extra. |
   | version 17 to 20, or 22 or newer | Go to step 2. It works, but Gradle also downloads a JDK 21 (about 200 MB) on the first run. To skip that download, install JDK 21 as below. |
   | an error, or a version older than 17 | Install JDK 21 as below, then **open a new terminal** and run `java -version` again. |

   | System | Command to install JDK 21 |
   |---|---|
   | Windows | `winget install EclipseAdoptium.Temurin.21.JDK` |
   | macOS (with Homebrew) | `brew install --cask temurin@21` |
   | Ubuntu 22.04 or newer, Debian 13 | `sudo apt install openjdk-21-jdk` |
   | Debian 12 (no JDK 21 package) | `sudo apt install openjdk-17-jdk` |

   Or download the installer of [Temurin 21](https://adoptium.net) for any system.

   **How long the first run takes.** With JDK 21 already installed, the first run only downloads the libraries
   and takes about 5 to 15 minutes depending on the connection. If Gradle also has to download JDK 21, it can
   take 10 to 30 minutes, and during that download the terminal only shows `Starting a Gradle Daemon...`: it is not
   frozen. Later runs open the app in under a minute.

2. Clone the project:

   ```bash
   git clone https://github.com/isaromn/freshly.git
   cd freshly
   ```

3. Run it on the platform you want:

   | Platform | How to run |
   |---|---|
   | Desktop on Windows | `.\gradlew.bat :desktopApp:run` |
   | Desktop on macOS or Linux | `./gradlew :desktopApp:run` |
   | Android | Open the `freshly` folder in **Android Studio**, wait for the Gradle sync, pick the `androidApp` configuration and a device or emulator, and press **Run** |
   | iOS (Mac with Xcode) | Open `iosApp/iosApp.xcodeproj` in Xcode, pick an iOS 18.2+ simulator and press **Run**. Install a JDK on the Mac first (step 1): Xcode does not see Android Studio's JDK |

Closing the desktop window does not quit Freshly: it keeps running in the system tray (menu bar on macOS) so
expiration alerts can still fire, and the terminal keeps waiting. To quit, right-click the Freshly tray icon and
choose **Quit Freshly**, or press `Ctrl+C` in the terminal.

If Gradle says `JAVA_HOME is not set and no 'java' command could be found`, install a JDK as in step 1 and open a
new terminal. Warnings about `iosSimulatorArm64Test` (iOS tests need a Mac) and
`SLF4J(W): No SLF4J providers were found` are harmless and can be ignored. To build Android from a terminal instead
of Android Studio, see [Getting started](#getting-started).

### What to try

Steps 1 to 5 need no key at all.

1. Open **Scanner** and tap **Load sample receipt (Demo Mode)**. Edit anything you like and tap
   **Add 5 items to my pantry**. Food that expires soon triggers an alert a few seconds later.
2. On **Pantry**, mark an item as *Consumed* and another one as *Discarded*.
3. Open **Recipes**, switch between *Use what expires* and *Cook with what I have*, and open a recipe to see
   its steps and nutrition per serving.
4. Open **Impact** to see the money saved and lost (COP or USD), and the **Shopping** list, which now
   suggests what ran out.
5. Tap the gear on **Pantry** to open **Settings**: change when alerts arrive and tap **Send a test alert**.
6. Scan a real receipt or a photo of your fridge with **Take photo** or **Choose from gallery**. If the temporary
   keys have expired, use your own free keys: see [Add your API keys](#add-your-api-keys).

## Kotlin Multiplatform highlights

- **One UI for three platforms.** Every screen is Compose Multiplatform in `commonMain`, with an adaptive
  layout: a bottom bar on phones, a side rail and a multi-column grid on wide desktop windows.
- **Decide once, deliver natively.** `ExpirationAlertPlanner` decides in shared code *when* an alert arrives and
  *what* it says; each platform only delivers it with its own API.
- **One `expect fun` for the language.** `systemLanguageCode()` drives both the UI texts and the prompts sent to
  Gemini, so the AI answers in the language of the device.
- **Shared data and logic.** SQLDelight (with migrations), Ktor, Koin, the offline recipe engine and the MVI
  ViewModels all live in `commonMain`; about **95%** of the Kotlin code is shared.

```kotlin
// commonMain: one contract for every platform
expect class NotificationService : ExpirationNotifier {
    override suspend fun scheduleExpirationAlert(
        item: PantryItem,
        daysBefore: Int,
        alertHour: Int,
        notifyIfLate: Boolean,
    )
    override fun cancelNotification(itemId: String)
    override fun showInstantNotification(title: String, message: String)
    override suspend fun requestPermission(): Boolean
}
```

| Platform | `actual` implementation |
|---|---|
| Android | One WorkManager job per item and day, so alerts survive app restarts and reboots |
| iOS | A `UNCalendarNotificationTrigger` kept by the system |
| Desktop | A timer while the app lives in the macOS menu bar or the system tray |

| Same screen, three platforms | | |
|:---:|:---:|:---:|
| **Android** | **iOS** | **Desktop** |
| <img src="docs/assets/screenshots/android-pantry.png" width="220" alt="Pantry on Android" /> | <img src="docs/assets/screenshots/ios-pantry.png" width="220" alt="Pantry on iOS" /> | <img src="docs/assets/screenshots/desktop-pantry.png" width="420" alt="Pantry on Desktop" /> |

## Screenshots

| AI scanner | Smart recipes | Recipe | Impact |
|:---:|:---:|:---:|:---:|
| <img src="docs/assets/screenshots/android-scan.png" width="200" alt="AI scanner" /> | <img src="docs/assets/screenshots/android-recipes.png" width="200" alt="Smart recipes" /> | <img src="docs/assets/screenshots/android-recipe-detail.png" width="200" alt="Recipe with nutrition" /> | <img src="docs/assets/screenshots/android-impact.png" width="200" alt="Impact" /> |

| Shopping list | Notification settings | Spanish, dark mode |
|:---:|:---:|:---:|
| <img src="docs/assets/screenshots/android-shopping.png" width="200" alt="Shopping list" /> | <img src="docs/assets/screenshots/android-settings.png" width="200" alt="Settings" /> | <img src="docs/assets/screenshots/android-pantry-es-dark.png" width="200" alt="Pantry in Spanish and dark mode" /> |

## What Freshly solves

| The problem | What Freshly does |
|---|---|
| "I forgot I had it." | One photo of the receipt fills the pantry, with an expiry date for every item. |
| "I didn't see it was going bad." | The pantry is ordered by urgency, and alerts arrive every day from 2 days or 1 day before, or only on the day, at the hour you choose. |
| "I don't know what to cook with this." | Recipes built from the food that expires first, with or without internet. |
| "It's just a few coins." | The Impact screen shows the money saved and the money lost to waste, in COP or USD. |
| "I bought milk again." | A shopping list built from what you used up or threw away, which you can share. |

**An optimization problem.** With a fixed stock of food and limited time, the goal is to eat as much as possible
before it expires. Freshly estimates every expiry date, orders the pantry by urgency (first to expire, first out),
reminds you at the right moment, and turns the items that expire first into recipes.

**SDGs.** Freshly works towards **SDG 2, Zero Hunger** (food eaten instead of thrown away, and a budget that goes
further), **SDG 9, Industry, Innovation and Infrastructure** (AI and one multiplatform codebase in everyday life)
and **SDG 12.3**, halving food waste per person. To be honest about its reach: an app will not end hunger, and
every figure it shows is an estimate. But it can help one household, and one friend, waste less.

## Features

- **AI scanner**: a photo of a receipt or of your food becomes a list of items (name, quantity, unit, category,
  nutrition as sold) through Gemini Vision. Every field can be edited before saving.
- **Receipt checks**: the receipt date is read and old receipts are flagged, so expiry dates are not counted
  from a purchase made months ago. Spoiled food in a photo comes with composting advice.
- **Pantry**: expiry dates estimated per food, category filters, *Consumed* / *Discarded* actions, editable
  quantities, and calories on every item (typical values of its category when it was added by hand).
- **Expired food banner**: a compact banner that unfolds to explain how to dispose of each kind of food.
- **Hybrid recipes**: Gemini recipes with the ingredients closest to expiring, always together with an
  **offline recipe engine**; servings, calories and macros per cooked serving, and Unsplash photos with credit.
- **Expiration alerts**: local notifications every day from the lead time you choose until the expiration
  day, at the hour you choose.
- **Shopping list**: suggestions from what you used up or threw away, products added by hand, and sharing.
- **Impact dashboard**: money saved and lost (COP or USD), kilograms saved, CO₂e avoided, calories, servings
  and protein.
- **Offline-first and bilingual**: data stays on the device; English and Spanish follow the device language.
- **Demo Mode**: try the scanner with a sample receipt, without an API key.

## Technical challenges

- **A desktop app cannot wake itself up.** Android has WorkManager and iOS keeps calendar notifications, but a
  closed JVM app runs nothing. Closing the window now hides Freshly in the macOS menu bar or the system tray, its
  timers keep running, and `PantryAlerts.keepInSync` plans every alert again on start.
- **Every pantry change must update the alerts.** Instead of touching each screen, `AlertingPantryRepository`
  decorates the repository: the scanner, demo mode, manual entry, recipes and the pantry buttons all schedule
  or cancel alerts through the same path, and a notification error never stops food from being saved.
- **AI that can fail.** Recipes ask Gemini with a JSON response schema and always add the offline engine's
  recipes, so the screen is never empty without network, key or quota.
- **Dates that lie.** Receipt dates are read and checked, so a two-month-old receipt does not produce
  "fresh" milk. Expiry days also respect the user's time zone: at 10 p.m. in Colombia it is already tomorrow
  in UTC, a bug that once moved alerts a day late and is now covered by tests.

## Architecture and tech stack

```mermaid
flowchart LR
    A[Photo or receipt] --> B{Gemini key?}
    B -- yes --> C[Gemini Vision<br/>structured JSON]
    B -- no --> D[Demo receipt]
    C --> E[Expiry estimate<br/>+ receipt date check]
    D --> E
    E --> F[(SQLDelight<br/>pantry)]
    F --> G[AlertingPantryRepository]
    G --> H[ExpirationAlertPlanner]
    H --> I[NotificationService<br/>Android · iOS · Desktop]
    F --> J[Hybrid recipes<br/>Gemini + offline engine]
    F --> K[Impact and<br/>shopping list]
```

<details>
<summary><b>Source sets and <code>expect</code>/<code>actual</code> declarations</b></summary>

| Source set | Lines of Kotlin | What lives there |
|---|---|---|
| `commonMain` | ~13,200 | Domain, use cases, repositories, Gemini/Unsplash clients, SQLDelight schema, ViewModels, all Compose screens |
| `androidMain` | ~290 | Platform `actual`s + notification worker |
| `iosMain` | ~240 | Platform `actual`s + `MainViewController` |
| `jvmMain` | ~250 | Platform `actual`s + menu bar / tray icon |

| `expect` declaration | Purpose |
|---|---|
| `DatabaseDriverFactory` | SQLDelight driver (Android, Native, JDBC SQLite) |
| `ShareService` | Native share sheet for recipes and shopping lists |
| `rememberCameraLauncher` | Camera access for the scanner |
| `PlatformBackHandler` | System back navigation |
| `systemLanguageCode()` | Device language for the UI and AI prompts |
| `NotificationService` | Local notifications on each platform |
| `rememberNotificationPermissionRequest` | Notification permission (runtime dialog on Android 13+, system prompt on iOS) |
| `platformModule` | Koin bindings for the platform services |

</details>

<details>
<summary><b>Tech stack</b></summary>

| Area | Technology |
|---|---|
| Language | Kotlin 2.4 |
| UI | Compose Multiplatform 1.12 + Material 3 |
| Architecture | Clean Architecture (domain / data / presentation) + MVI ViewModels (State, Intent, Effect) |
| Dependency injection | Koin |
| Database | SQLDelight with `.sqm` migrations |
| Networking | Ktor Client + kotlinx.serialization |
| Dates | kotlinx-datetime |
| AI | Google Gemini API (structured JSON output with a response schema) |
| Images | Coil 3, Unsplash API |
| Camera / gallery | FileKit |
| Notifications | WorkManager (Android), UserNotifications (iOS), AWT SystemTray (Desktop) |

</details>

<details>
<summary><b>Project structure</b></summary>

```
.
├── androidApp/   # Android entry point (Activity, Application)
├── desktopApp/   # Desktop (JVM) entry point, window and menu bar icon
├── iosApp/       # Xcode project and SwiftUI entry point
├── docs/assets/  # Logo, demo GIF and screenshots used in this README
└── shared/
    └── src/
        ├── commonMain/
        │   ├── kotlin/com/ecoalacena/app/
        │   │   ├── core/           # Dates, i18n
        │   │   ├── data/           # Repositories, database, Gemini and Unsplash clients, notifications, demo data
        │   │   ├── di/             # Koin modules
        │   │   ├── domain/         # Models, use cases, offline recipe engine
        │   │   ├── platform/       # expect declarations for platform services
        │   │   └── presentation/   # Screens, ViewModels, theme
        │   ├── sqldelight/         # Database schema and migrations
        │   └── composeResources/   # Shared images
        ├── androidMain/ iosMain/ jvmMain/   # Platform implementations
        └── commonTest/ jvmTest/             # Tests
```

The code package is `com.ecoalacena.app`: *EcoAlacena* ("eco pantry") was the working name of the project before
it became Freshly.

</details>

## Getting started

<details>
<summary><b>Requirements, setup and run</b></summary>

**Requirements**

- **Android Studio** (or IntelliJ IDEA) with the **Kotlin Multiplatform** plugin. It brings a JDK and installs
  the **Android SDK (API 37)** the first time the project is opened.
- **Java**: any JDK 17 or newer to start Gradle from a terminal (the one inside Android Studio works). Gradle
  builds with JDK 21: it uses the one you have installed, or downloads one by itself (about 200 MB). For iOS, install a JDK on the Mac itself (for example
  [Temurin 21](https://adoptium.net)): Xcode runs Gradle in a build step and does not see Android Studio's JDK.
- **iOS, only on a Mac**: a current Xcode (the project is built with Xcode 27) and an iOS 18.2+ simulator.
  The simulator needs no account; to run on a real iPhone, write your Apple team ID after `TEAM_ID=` in
  `iosApp/Configuration/Config.xcconfig` (a free Apple ID works).
- **Internet** for the first build (Gradle downloads the dependencies) and for the AI features.
- **Nothing else to install**: no CocoaPods, no npm, no environment variables and no keys. Gradle downloads every
  library on the first build, which takes about 5 to 15 minutes, or 10 to 30 if it also downloads JDK 21.

Freshly runs on Android 7.0 (API 24) or newer, iOS 18.2 or newer, and macOS, Windows or Linux desktops.

If you build Android from a terminal without ever opening the project in Android Studio, tell Gradle where the
Android SDK is: either set `ANDROID_HOME`, or add `sdk.dir=/path/to/Android/sdk` to `local.properties`
(Android Studio writes that line for you).

Even with no API key at all the app works: the scanner has Demo Mode, recipes come from the offline engine and
each recipe shows the illustration of its category.

**Setup**

```bash
git clone https://github.com/isaromn/freshly.git
cd freshly
```

No key setup is needed: the project includes temporary API keys for the judging period, so it runs with its AI features right
after cloning. To use your own keys, see [Add your API keys](#add-your-api-keys).

**Run**

| Platform | Command |
|---|---|
| Android | `./gradlew :androidApp:installDebug` with a device or emulator connected, or *Run* in the IDE |
| Desktop | `./gradlew :desktopApp:run` (hot reload: `./gradlew :desktopApp:hotRun --auto`) |
| iOS | Open `iosApp/iosApp.xcodeproj` in Xcode, pick a simulator and run the `iosApp` scheme |

The iOS build links the system SQLite library through `iosApp/Configuration/Config.xcconfig`.

</details>

### Add your API keys

**For the contest judging period the project already includes temporary Gemini and Unsplash keys**, so nothing
needs to be configured. They will be revoked after the contest; these steps are for using your own keys, which always take
precedence. Without any key Freshly still builds and works with Demo Mode and the offline recipes.
**One file, `local.properties`, configures Android, iOS and Desktop**: when the project is built, Gradle turns it
into a Kotlin object in the shared code (`Secrets`, under `shared/build/`), so the same key reaches every platform
and never reaches the repository.

**1. Get the keys (both are free)**

- **Gemini** (AI scanner and AI recipes): sign in at [aistudio.google.com/apikey](https://aistudio.google.com/apikey)
  and click **Create API key**.
- **Unsplash** (recipe photos, optional): create an app at [unsplash.com/developers](https://unsplash.com/developers)
  and copy its **Access Key**.

**2. Create the file `local.properties` in the root folder of the project**, the same folder that has
`settings.gradle.kts` and `gradlew`:

```
freshly/
├── androidApp/
├── desktopApp/
├── iosApp/
├── shared/
├── gradlew
├── settings.gradle.kts
└── local.properties   ← create this file here
```

If you opened the project in Android Studio, the file already exists with the `sdk.dir` line: just open it.
Otherwise create it from a terminal in that folder:

```bash
touch local.properties
```

**3. Paste this inside, with your own values** (no quotes and no spaces around `=`):

```properties
# Path to your Android SDK (Android Studio writes this line for you)
# macOS: /Users/YOUR_USER/Library/Android/sdk · Windows: C\:\\Users\\YOUR_USER\\AppData\\Local\\Android\\Sdk · Linux: /home/YOUR_USER/Android/Sdk
sdk.dir=/Users/YOUR_USER/Library/Android/sdk

# AI scanner and AI recipes
GEMINI_API_KEY=paste_your_gemini_key_here

# Recipe photos (optional)
UNSPLASH_ACCESS_KEY=paste_your_unsplash_access_key_here
```

**4. Build and run the app again** on any platform (see [Run](#getting-started)). After changing a key, run it
again so Gradle regenerates the shared `Secrets` object.

> `local.properties` is listed in `.gitignore`, so it never reaches GitHub. Never put a real key in any other file.

<details>
<summary><b>About notifications</b></summary>

Notifications are local to each device and need the user's permission, asked on first launch (Android 13+ and iOS).

- **Android**: each alert is a WorkManager job, so it arrives with the app closed and is scheduled again after
  the phone restarts.
- **iOS**: alerts are calendar notifications kept by the system.
- **Desktop**: alerts go to Notification Center on macOS and appear as tray messages on Windows/Linux. Closing the
  window keeps Freshly running in the menu bar or tray, so alerts keep arriving; choose **Quit Freshly** in that icon's menu to
  stop it. Once it has quit, alerts are planned again the next time it starts.

</details>

<details>
<summary><b>Tests and coverage</b></summary>

247 tests in `commonTest` and `jvmTest` cover the offline recipe engine, expiry and alert planning, nutrition
estimates, use cases, repositories (against a real in-memory SQLite database) and ViewModels. CI runs them on
every push, on the JVM and on the iOS simulator.

```bash
./gradlew :shared:jvmTest                 # common tests on the JVM
./gradlew :shared:iosSimulatorArm64Test   # common tests on the iOS simulator
```

Line coverage measured with [Kover](https://github.com/Kotlin/kotlinx-kover) on the JVM target:

| Code | Coverage |
|---|---|
| Domain (models, use cases, recipe engine) | 98% |
| Everything except Compose screens | 86% |
| Whole shared module, Compose screens included | 43% |

The Compose screens are checked by hand on Android, iOS and Desktop.

</details>

<details>
<summary><b>Limitations</b></summary>

- Expiry dates, nutrition, money, CO₂e and equivalences are **estimates** based on averages.
- Data is stored only on the device; there are no accounts and nothing is synced between devices.
- The release builds and the source code carry temporary API keys that will be revoked after the contest; after
  that, the AI features need your own key in `local.properties` (see [Add your API keys](#add-your-api-keys)). A store release
  would need a small backend that keeps the key on a server.
- The macOS app is built for Apple Silicon and is not signed: the first time, allow it in **System Settings →
  Privacy & Security → Open Anyway**.

</details>

## Roadmap

- **Web target** with Compose Multiplatform for Wasm, reusing the same `commonMain`.
- **Household sync** so roommates share one pantry and one shopping list.
- **A small backend** that keeps the Gemini key on the server, needed for a store release.

## License

Released under the [MIT License](LICENSE).
