<div align="center">

<img src="app/src/main/res/drawable-nodpi/ic_oblivion_logo.png" width="140" alt="Oblivion logo">

# Oblivion V2

**Anti-forensic duress-wipe system for Android**

[![License: AGPL v3](https://img.shields.io/badge/License-AGPL_v3-red.svg)](LICENSE)
[![Android: 8.0+](https://img.shields.io/badge/Android-8.0%20→%2014+-green.svg)]()
[![Offline](https://img.shields.io/badge/100%25-offline-blue.svg)]()
[![Telemetry: 0](https://img.shields.io/badge/Telemetry-0-black.svg)]()

*Independent triggers that factory-reset your phone when you can no longer protect it yourself.*

[Deutsche Anleitung & FAQ](docs/FAQ.de.md) · [Testing](docs/TESTING.md) · [Security policy](SECURITY.md) · [Known limitations](#known-limitations)

</div>

---

This is a fork of [lethe-labs/oblivion-v2](https://github.com/lethe-labs/oblivion-v2). It started
with a fix for [this bug](https://github.com/lethe-labs/oblivion-v2/issues/1) and grew into a
reduced, hardened version.

## What is different in this fork

- **Three triggers only**: Guard (duress PIN, duress password), Inactivity Wipe, Scheduled Wipe.
  SMS, USB kill, voice wipe, decoy mode, the "length trap" and "wipe after N wrong entries" are
  removed. Each of them could wipe a phone by accident or needed permissions that did not pay off.
- **Never wipes because something was switched off.** Removing the device admin, switching off
  the accessibility service or a settings read error only disables the triggers. Earlier code
  wiped in those cases.
- **Accidental-wipe guards**: a duress code that would fire while you type your real PIN or
  password is refused when saving; an interval change can no longer expire a running countdown;
  Inactivity and Scheduled Wipe ask for confirmation; alarms are re-checked against the stored
  settings before wiping.
- **Works in every state**: settings and receivers are Direct-Boot aware (Before First Unlock),
  exact alarms with a fallback (battery saver / Doze), timers are set again after a restart or an
  app update.
- **German by default**, English and French included (switch on the dashboard).
- **A readable log and a test mode** (debug builds): see [docs/TESTING.md](docs/TESTING.md).
- **Screen capture is allowed** (no `FLAG_SECURE`), so demos with scrcpy work. See *Known limitations*.

# How does it look like?

Check out this walkthrough:

<img src="demo.gif" alt="Demo" width="70%">

# How to use/build it?

1) Create this Dockerfile

```dockerfile
FROM eclipse-temurin:17-jdk-jammy

ENV ANDROID_SDK_ROOT=/opt/android-sdk
ENV PATH=${PATH}:${ANDROID_SDK_ROOT}/cmdline-tools/latest/bin:${ANDROID_SDK_ROOT}/platform-tools

RUN apt-get update && apt-get install -y --no-install-recommends \
    wget unzip git ca-certificates \
    && rm -rf /var/lib/apt/lists/*

# Android command-line tools (SDK manager)
RUN mkdir -p ${ANDROID_SDK_ROOT}/cmdline-tools \
    && cd ${ANDROID_SDK_ROOT}/cmdline-tools \
    && wget -q https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip -O tools.zip \
    && unzip -q tools.zip \
    && rm tools.zip \
    && mv cmdline-tools latest

# Accept licenses and install required SDK components (matches README: SDK 34 target, min 26)
RUN yes | sdkmanager --licenses >/dev/null \
    && sdkmanager "platform-tools" "platforms;android-34" "build-tools;34.0.0"

WORKDIR /workspace

# gradlew/gradle wrapper handles the actual Gradle version, no separate gradle install needed
ENTRYPOINT ["sh", "./gradlew"]
CMD ["assembleDebug"]
```

2. Use this script to build the apk

```bash
#!/usr/bin/env bash
# Baut Oblivion V2 komplett isoliert in Docker. Läuft nichts auf dem Host außer Docker selbst.
set -euo pipefail

WORKDIR="$(pwd)/oblivion-v2-src"
IMAGE_NAME="oblivion-builder"
BUILD_TASK="${1:-assembleDebug}"   # assembleDebug (unsigned, sofort nutzbar) oder assembleRelease

if [ ! -d "$WORKDIR" ]; then
  echo "==> Klone Repo..."
  git clone git@github.com:kmille/oblivion-v2.git "$WORKDIR"
fi

chmod +x "$WORKDIR/gradlew"

echo "==> Baue Docker-Image (einmalig, danach gecached)..."
sudo docker build -t "$IMAGE_NAME" .

echo "==> Starte Build im Container: $BUILD_TASK"
sudo docker run --rm \
  -v "$WORKDIR":/workspace \
  -v ./gradle-cache:/root/.gradle \
  "$IMAGE_NAME" "$BUILD_TASK"

echo "==> Fertig. APK liegt unter:"
find "$WORKDIR/app/build/outputs/apk" -name "*.apk"
```

Just run `./build.sh`.

## Intended audience

Oblivion is a defensive anti-forensic system designed to protect personal data
against unlawful seizure. It is built for **users who face real risk to their
data sovereignty**, including:

- Journalists operating in conflict zones or under authoritarian regimes
- Human rights activists, dissidents, and political organizers
- Whistleblowers protecting source identity
- Survivors of domestic violence and stalking
- Security researchers studying duress-resistance systems
- Privacy-conscious individuals with a concrete threat model

This software is provided under the **GNU Affero General Public License v3.0**.
Misuse for the destruction of evidence in lawful criminal proceedings is
illegal under most jurisdictions and is not endorsed by the maintainers.

---


## What it does

Every trigger ends in one place, `WipeGateway.wipeNow()`, which calls the native
`DevicePolicyManager.wipeData()` (a factory reset, silent on Android 10+).

| Trigger | How it fires |
|---|---|
| **Guard: duress PIN** | The digits typed on the lock screen's PIN pad end with the duress PIN (accessibility service watching SystemUI only) |
| **Guard: duress password** *(experimental)* | A lock screen with a password and keyboard: the characters before the last one match, then any key follows. Needs Android's "Show passwords" setting |
| **Inactivity Wipe** | The phone was not unlocked for the chosen time (1 hour to 60 days). An exact alarm fires at the deadline, a 15-minute job is the backup |
| **Scheduled Wipe** | At a chosen date and time. Cancelling needs biometric confirmation |

All three keep working after a restart, before the first unlock, in Doze and in battery saver
(see *Known limitations* for what no software can do).

## Setup on a device

Short version, full walkthrough in German in [docs/FAQ.de.md](docs/FAQ.de.md):

1. Install the APK and open Oblivion.
2. Grant **device administrator** (the right to wipe) on the dashboard.
3. For the Guard, switch on the **accessibility service** "Oblivion". On Android 13+, an app
   installed outside the Play Store is greyed out there until you open *Settings, Apps,
   Oblivion*, tap the menu (three dots) and choose **Allow restricted settings**.
4. Exempt Oblivion from battery optimisation (the dashboard offers it).
5. Configure the triggers. Test them with a **debug build and its test mode** before relying on them.

## Security notes

- **Storage**: settings live in device-protected, plain `SharedPreferences`. That is required to
  work before the first unlock. They hold switches, timestamps and a salted PBKDF2-HMAC-SHA256
  hash (100 000 iterations) of the duress codes, never a PIN or password in clear text. They are
  not encrypted beyond Android's own file-based encryption. (The upstream README claims
  `EncryptedSharedPreferences`; this fork does not use it, because it cannot be opened before the
  first unlock.)
- **No `INTERNET` permission.** Verify it in [`AndroidManifest.xml`](app/src/main/AndroidManifest.xml).
- **Logging**: release builds write nothing except errors. Debug builds write a readable log
  (never PINs, passwords or typed characters) to logcat (`adb logcat -s OBLIVION`) and a file.
- **Target SDK 33 on purpose.** Since Android 14, `wipeData()` is refused for apps that target
  API 34+ and are not Device Owner. Do not raise it without testing the wipe.
- **UI lock**: the app itself sits behind a biometric / device-credential prompt (1-minute timeout).

## Known limitations

- **Nothing runs while the phone is powered off.** Someone who switches the phone off, or puts it
  in a Faraday bag, before a trigger fires leaves only Android's own encryption.
- **Force-stop.** Force-stopping the app (needs an unlocked phone) cancels its alarms until it is opened again.
- **Phone makers' battery managers** (Xiaomi, Huawei, Samsung, Oppo ...) can kill background
  work. Exempt the app from battery optimisation and test on your own device.
- **Accessibility needs setup and is not Play-Store compatible.** Since Android 14 the lock
  screen's PIN pad only reports to services declared as accessibility tools; Google Play reserves
  that for real accessibility apps. Distribute outside Play (F-Droid, direct APK).
- **"Enhanced PIN privacy"** (Pixel) hides key presses from the Guard. Switch it off.
- **Choose a duress PIN that is not the ending of your real PIN.** The app asks for your real PIN
  once when saving and refuses a dangerous choice. If you change your real PIN later, save the
  duress PIN again.
- **The duress password is experimental.** Android shows a typed character as a dot and makes it
  readable only in the event of the next key press, so the **last character can never be read**.
  The Guard therefore fires when all characters but the last match and any last key is typed. It
  needs "Show passwords" and depends on the phone. A password saved by an older build must be
  saved again.
- **Clock changes.** Inactivity and Scheduled Wipe use the system clock. A clock set far
  forward lets the countdown expire.
- **Screen capture is allowed.** Screenshots, scrcpy and the app-switcher preview show the app.
  To forbid it again, set `FLAG_SECURE` in `MainActivity.onCreate`.
- **External SD cards are not wiped** (`wipeData()` resets internal storage only).
- **A wipe is irreversible.** Test with the debug build's test mode first.

## Threat model

Oblivion only helps if a trigger fires **before** the adversary controls the phone's power and
connectivity. Within that window it is meant for seizure, theft or coercion where you can enter a
duress code, or where the phone stays powered on and locked (Inactivity Wipe), or where you
planned the time (Scheduled Wipe).

It is **not** designed against: powered-off acquisition and hardware attacks (JTAG, chip-off);
an adversary who powers the phone off or isolates it before a trigger fires; commercial forensic
tools on an unlocked phone; kernel-level exploits; someone who watched you type your real PIN; or
lawful seizure where you are legally compelled to unlock.

## Versioning

The version is set by hand in `app/build.gradle` (`versionName` for people, `versionCode` as a
whole number that must grow with every release installed over an older one), independent of git.
It is shown at the bottom of the dashboard and written to the log at every app start.

## Testing

Unit tests (pure JVM): `./gradlew testDebugUnitTest`. For on-device tests without resetting the
phone, use a debug build with test mode, see [docs/TESTING.md](docs/TESTING.md).

## License

This project is licensed under the **GNU Affero General Public License v3.0
or later** — see [LICENSE](LICENSE) for the full text.

The AGPL ensures that any modified version of Oblivion, even when distributed
over a network as a service, must remain free and open. This protects against
proprietary forks that would erode trust in the underlying tool.

The AGPL covers the code. The bundled Vosk models are separate works under
their own licenses — see [Licensing](#licensing--read-this-before-redistributing).

```
Oblivion V2 — Anti-forensic duress-wipe system for Android
Copyright (C) 2025–present  lethe-labs

This program is free software: you can redistribute it and/or modify
it under the terms of the GNU Affero General Public License as published by
the Free Software Foundation, either version 3 of the License, or
(at your option) any later version.

This program is distributed in the hope that it will be useful,
but WITHOUT ANY WARRANTY; without even the implied warranty of
MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
GNU Affero General Public License for more details.
```

---

