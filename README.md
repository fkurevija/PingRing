# 🎯 PingRing

**Serverless, Real-Time P2P Crowd-Finding & Peer Coordination for Android**

[![Build APK](https://github.com/fkurevija/PingRing/actions/workflows/build-apk.yml/badge.svg)](https://github.com/fkurevija/PingRing/actions/workflows/build-apk.yml)
[![Instrumented Tests](https://github.com/fkurevija/PingRing/actions/workflows/instrumented-tests.yml/badge.svg)](https://github.com/fkurevija/PingRing/actions/workflows/instrumented-tests.yml)
[![Platform](https://img.shields.io/badge/Platform-Android_10%2B_%28API_29%2B%29-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://developer.android.com)
[![Language](https://img.shields.io/badge/Language-Kotlin-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![UI](https://img.shields.io/badge/UI-Jetpack_Compose_&_Material_3-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Mesh](https://img.shields.io/badge/Mesh-Nearby_Connections-FF6F00?style=for-the-badge&logo=google&logoColor=white)](https://developers.google.com/nearby/connections/overview)
[![Ranging](https://img.shields.io/badge/Precision-Ultra--Wideband_%28UWB%29-00599C?style=for-the-badge&logo=radar&logoColor=white)](https://developer.android.com/guide/topics/connectivity/uwb)
<img src="https://img.shields.io/badge/License-Proprietary-red.svg?style=for-the-badge" alt="License" />

<p align="center">
  Locate, rally, chat, and coordinate with friends at crowded events, concerts, or festivals.<br/>
  <b>100% Serverless & Offline &bull; No Network Needed &bull; No Sign-in, No Accounts</b>
</p>

---

## 📖 Overview

**Offline is the product** — this app exists for the moment a venue's data network stops working. There is no server, no account, and nothing to configure; phones find each other directly over BLE and Nearby Connections. Ranging degrades where hardware supports it; RSSI proximity requires an extended-advertising-capable controller.

Using **Nearby Connections** with BLE discovery, it forms an ad-hoc host-and-guests group directly between nearby phones. Where supported, UWB ranges the focused member; individually signed extended BLE advertisements provide authenticated member identity and RSSI proximity on capable controllers. Participants locate each other on a real-world radar, raise haptic beacons, and chat in real time — with no cellular data and no external server.

Location permission is required because the radios doing the ranging are proximity sensors Android gates behind it, not because anything is uploaded. There is nowhere to upload it to.

---

## 📑 Documentation

| Document | What's in it |
| :--- | :--- |
| **[📖 User Guide](docs/user-guide.md)** | **Start here to use the app** — hosting, joining, the radar, beacons, chat, every setting, and what the messages on screen mean. |
| [✨ Features](docs/features.md) | What PingRing does and why each piece works the way it does. |
| [🏗 Architecture & Offline Operation](docs/architecture.md) | System architecture, protocol flow, what offline means here, and background operation. |
| [🔒 Security Review](docs/security-review.md) | BLE/Nearby threat model, findings, and recommended hardening. |
| [🚀 Building & Testing](docs/building.md) | Prerequisites, gradle commands, releases and signing, the LAN debug transport, and scripted-distance testing. |
| [📋 Roadmap & Known Limitations](docs/roadmap.md) | Unverified items, known limitations, deliberate non-goals, and planned work. |

Every document links back here at the top and bottom.

---

## ✨ Key Features

### 📡 Mesh & Connectivity

<p align="center">
  <img src="docs/screenshots/host-setup.png" alt="Hosting screen - QR code, 6-character code, tap-to-pair and settings" width="260" />
</p>
*Hosting screen - QR code, 6-character code, tap-to-pair and settings*
- **One-tap hosting**, no server registration. Joining is by the host's **QR code** or their **6-character code** — a ring is never advertised as findable, so nothing appears in a list on a phone that wasn't told about it.
- **Host admission control**: **Prevent New Users From Joining** closes the ring to arrivals. A guest joining by code is put to the host for approval; a guest who scanned the host's own QR code is admitted directly, because the host chose to show it.
- **Bounded capacity**: max **8 participants** (1 Host + 7 Guests), enforced by the Host.
- **Multiple ranging sources**: fresh UWB supplies distance and bearing; compatible Wi-Fi Aware phones can supply phone-to-phone RTT distance without access points. Members always share GPS coordinates, rounded to about 10 m and published every ten seconds, and display a distance estimate with uncertainty. RTT and GPS do not infer direction. Signed, live-key-gated BLE RSSI remains the local proximity fallback on capable controllers. Hardware compatibility and delivery still require [verification](docs/roadmap.md#unverified).

### 👤 Identity & Join

<p align="center">
  <img src="docs/screenshots/join-ring.png" alt="Joining by code or host QR, with NFC tap-to-pair where supported" width="260" />
</p>
*Joining by code or host QR, with NFC tap-to-pair where supported*

<p align="center">
  <img src="docs/screenshots/home.png" alt="PingRing home screen - create or join a ring" width="260" />
</p>
*PingRing home screen - create or join a ring*
- **Custom usernames**, saved locally and unique within a session.
- **Join via QR, NFC tap-to-pair,** or a **6-character PingRing Code** (`e.g. AB12CD`), with the same validated invitation-secret handshake for QR and NFC. NFC requires host card-emulation support and NFC enabled on both phones; QR and code joining remain available as fallbacks. A code-only join is additionally held for the host to allow or deny.
- **Per-member BLE identity**: V5 advertisements use ephemeral per-event signing keys registered over the SAS-confirmed Nearby connection; the radar rejects unregistered or invalid signatures.
- **Localized interface** in English, Croatian, Spanish, French, Canadian French, German, and Russian. Android 13+ offers an app-specific language setting; older versions follow the device language.

### 🚨 Beacons & Chat
- **Intent presets** with 5 colour palettes and 5 vibration rhythms. The device that raises a beacon vibrates too, not only the ones that receive it.
- **Offline group chat** with sender-labelled bubbles, beacons in the transcript, and host-replayed history for latecomers.
- **12 chat bubble colours** — red, orange, amber, yellow, lime, green, teal, cyan, blue, indigo, violet and pink — drawn at random when you enter a PingRing and changeable afterwards from **Chat Settings** on the radar. Each colour belongs to one member at a time, and switching hands your old one back.

### 🧭 Radar

<p align="center">
  <img src="docs/screenshots/radar-chat.png" alt="PingRing radar with member list and chat" width="260" />
</p>
*PingRing radar with member list and chat*
- **Sensor-fusion tracking** with a directional needle, proximity haptics under 2 m, and a member filter that is always available and always the local user's own choice. Guests default to the host and the host to the earliest joiner; one tap overrides either.
- **UWB readings cross-checked against BLE.** In a crowd, UWB's dominant error is not noise but *obstruction* — a body between two phones makes the distance read long, often by metres. BLE degrades under that same body, so it is an independent measurement of the same geometry, and the radar reports **Cross-checked**, **Someone may be in the way**, or **Distance estimate only** when there is only one source.
- **Connection recovery and last-known direction**: guests can configure a delayed prompt after losing host contact; a genuine UWB bearing can remain visible as a timestamped, frozen last-known direction.
- **Device-aware permissions** — unsupported hardware is explained, never asked for.

### ⚙️ Settings & Localization
- **Theme and language**: system-default theme and interface language, with an app-specific language picker on Android 13+.
- **Notifications** (chat push, sound, vibration), **connection** (nearby verification, recovery prompt, join timeout), **accessibility** (screen-reader features), and **developer options** (LAN debug transport) are all configurable in-app.


<p align="center">
  <img src="docs/screenshots/app-settings.png" alt="App settings - theme, language, notifications, connection, accessibility" width="260" />
</p>
*App settings - theme, language, notifications, connection, accessibility*

Full detail, and the reasoning behind each of these: **[Features](docs/features.md)**.

---

## 🛠 Tech Stack

| Component | Library / Framework |
| :--- | :--- |
| **Language** | Kotlin 2.4+ |
| **UI / Navigation** | Jetpack Compose + Material 3, Navigation 3 (`androidx.navigation3`) |
| **P2P Transport** | Google Nearby Connections API (`play-services-nearby`) |
| **Spatial Ranging** | Jetpack UWB (`androidx.core.uwb`) |
| **QR Scanning** | CameraX + Google ML Kit Barcode Scanning |
| **NFC Pairing** | Android Host Card Emulation + ISO-DEP reader mode |
| **Serialization** | Moshi (relay payloads) + kotlinx.serialization |
| **Persistence / Asynchrony** | Jetpack DataStore Preferences, Kotlin Coroutines & StateFlow |
| **Testing** | JUnit 4, `kotlinx-coroutines-test`, Compose UI Test, JaCoCo |

---

## 🚀 Build it

**Prerequisites**: Android Studio (Ladybug+), JDK 17, Android SDK 37, and a physical device on **Android 10 (API 29)+**.

```bash
git clone https://github.com/fkurevija/PingRing.git
cd PingRing

./gradlew testDebugUnitTest   # unit tests
./gradlew uiTest              # Compose UI + device tests (needs a booted device)
./gradlew assembleDebug       # debug APK
```

`check` and `build` deliberately skip the instrumented tests so a slow machine can stay fast — CI runs them on every push instead. `check` does enforce an 80% per-class coverage floor over the code a JVM test can reach; the Compose screens and the framework-bound plumbing are measured by the instrumented suite instead. CI runs `test jacocoVerify lintDebug` on every push; lint uses `app/lint-baseline.xml` so only new lint issues fail.

Releases, signing, CI behaviour, the emulator↔device LAN debug transport and scripted-distance testing are all in **[Building & Testing](docs/building.md)**.

---

## 🤖 AI Disclosure

Portions of this codebase, documentation, or tests were generated or refactored with the assistance of AI tools (e.g. GitHub Copilot, Claude, ChatGPT). All AI-generated outputs have been reviewed, tested, and verified by human maintainers.

---

## 📄 License

This software is proprietary and all rights are reserved by the copyright holder. No license or other permission is granted. See [NOTICE](NOTICE) for the full notice.

---

<div align="center">
  <sub>Built with ❤️ for staying connected when the network isn't.</sub>
</div>
