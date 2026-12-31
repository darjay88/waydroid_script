# Waydroid Smoke Test

A small Android app for checking Waydroid's launcher, display, touch, keyboard,
toast notifications, and clipboard integration. It has no permissions or network
dependencies.

## Build

Needs a JDK (built with 21), Android SDK Platform 37.2 and Build-Tools 37.0.0:

```sh
export JAVA_HOME="$HOME/jdk/jdk-21.0.13.1+2"
export ANDROID_HOME="$HOME/Android/Sdk"
./gradlew assembleDebug
```

SDK auto-download is turned off in `gradle.properties`, so a missing SDK package
fails with an error instead of stalling on a slow download.

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## Install in Waydroid

Start Waydroid, then run:

```sh
waydroid app install app/build/outputs/apk/debug/app-debug.apk
waydroid app launch dev.waydroid.smoketest
```

Open **Waydroid Smoke Test** from the app launcher. Tap the button, enter text,
show a toast, and copy the clipboard test text to exercise common desktop
integration paths.
