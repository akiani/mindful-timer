# Mindful Timer

A minimalist countdown timer for the [Mudita Kompakt](https://mudita.com/products/phones/mudita-kompakt/), built for its 4.3" E Ink screen with the Mudita Mindful Design (MMD) Compose library.

- Presets for 3, 5, 10 and 20 minutes, plus a stepper for any duration
- A single focal countdown ring that stays fixed in place across states
- Rings and vibrates when the timer completes
- Keeps the screen awake while the timer is running

## Build

Requires JDK 17 and the Android SDK.

```sh
./gradlew assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## Install

```sh
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

A debug APK is also built on every push by the [Build APK](.github/workflows/build.yml) workflow and uploaded as an artifact.
