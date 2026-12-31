# Build an Android app and run it in Waydroid

Instructions for a coding agent. Follow the steps in order. Each step has a
command block and an **Expect** line; don't go on until the output matches.

- **Result:** a debug APK, built from the command line, running in Waydroid and tested over adb.
- **Working example:** `waydroid-test-app/` in this repo uses the same setup.
- **Known to work with:** Fedora 45 x86_64, X11, Waydroid on Android 13 (API 33).

## Rules

1. Use the exact versions below. They are installed and cached, and they work together.
   Don't upgrade one because a newer one exists.

   | Part | Version | Location |
   |---|---|---|
   | JDK | Temurin 21.0.13.1+2 | `~/jdk/jdk-21.0.13.1+2` |
   | Android SDK Platform | 37.2 | `~/Android/Sdk/platforms/android-37.2` |
   | Build-Tools | 37.0.0 | `~/Android/Sdk/build-tools/37.0.0` |
   | Gradle | 9.9.3 | `~/.gradle/wrapper/dists/gradle-9.9.3-bin` |
   | Android Gradle Plugin (AGP) | 9.5.3 | Gradle cache |

2. `java`, `gradle` and `sdkmanager` are **not** on `PATH`, and `ANDROID_HOME` is not set.
   That doesn't mean they are missing. `env.sh` (step 2) sets them.
3. Don't install or download toolchain parts without asking the user. The connection is
   often a slow phone hotspot.
4. Always build with a time limit. A Gradle build that prints nothing for minutes is
   stuck on a download, not working.
5. Never use `sudo`. If a step needs it, give the user the command to run.
6. "Install succeeded" and "launch succeeded" are not proof. Check as in steps 6 and 7.

## Step 0: Choose the names

Replace these example values everywhere below:

| Value | Example | Rule |
|---|---|---|
| Project folder | `$HOME/android-projects/myapp` | new, empty folder |
| Package | `dev.example.myapp` | lowercase, at least two parts joined by dots; must be unique on the device |
| App name | `My App` | shown in the launcher |

## Step 1: Check the toolchain

```sh
for p in "$HOME/jdk/jdk-21.0.13.1+2/bin/javac" \
         "$HOME/Android/Sdk/platforms/android-37.2/android.jar" \
         "$HOME/Android/Sdk/build-tools/37.0.0/aapt2" \
         "$HOME/waydroid_script/waydroid-test-app/gradle/wrapper/gradle-wrapper.jar"; do
  [ -f "$p" ] && echo "ok      $p" || echo "MISSING $p"
done
ls -d "$HOME"/.gradle/wrapper/dists/gradle-9.9.3-bin/*/gradle-9.9.3
command -v adb waydroid
```

**Expect:** four `ok` lines, one Gradle folder, and paths for `adb` and `waydroid`.
If something is `MISSING`, stop and see [Missing toolchain parts](#missing-toolchain-parts).

## Step 2: Create the project and its environment file

Many agents run every command in a new shell, so exported variables get lost. Put them
in `env.sh` and load it at the start of every block.

```sh
mkdir -p "$HOME/android-projects/myapp" && cd "$HOME/android-projects/myapp" || exit 1
mkdir -p gradle/wrapper app/src/main/java/dev/example/myapp

cat > env.sh <<'EOF'
export JAVA_HOME="$HOME/jdk/jdk-21.0.13.1+2"
export ANDROID_HOME="$HOME/Android/Sdk"
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/build-tools/37.0.0:$PATH"
PKG=dev.example.myapp
APK=app/build/outputs/apk/debug/app-debug.apk
DEV=192.168.240.112:5555
a() { timeout 20 adb -s "$DEV" "$@"; }
EOF

# Gradle wrapper: copy the working one. No system Gradle is needed.
T="$HOME/waydroid_script/waydroid-test-app"
cp "$T/gradlew" "$T/gradlew.bat" .
cp "$T/gradle/wrapper/gradle-wrapper.jar" "$T/gradle/wrapper/gradle-wrapper.properties" gradle/wrapper/
chmod +x gradlew

. ./env.sh && java -version 2>&1 | head -1
```

**Expect:** `openjdk version "21.0.13.1"`.

## Step 3: Write the build files

```sh
cd "$HOME/android-projects/myapp" || exit 1

cat > .gitignore <<'EOF'
.gradle/
build/
app/build/
local.properties
EOF

cat > gradle.properties <<'EOF'
org.gradle.jvmargs=-Xmx2g -Dfile.encoding=UTF-8
org.gradle.parallel=true
android.builder.sdkDownload=false
EOF

cat > settings.gradle.kts <<'EOF'
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "MyApp"
include(":app")
EOF

cat > build.gradle.kts <<'EOF'
plugins {
    id("com.android.application") version "9.5.3" apply false
}
EOF

cat > app/build.gradle.kts <<'EOF'
plugins {
    id("com.android.application")
}

android {
    namespace = "dev.example.myapp"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }
    buildToolsVersion = "37.0.0"

    defaultConfig {
        applicationId = "dev.example.myapp"
        minSdk = 23
        targetSdk = 33
        versionCode = 1
        versionName = "1.0"
    }
}
EOF
```

Three settings here prevent known failures. Keep them:

- `compileSdk { version = release(37) { minorApiLevel = 2 } }`: the installed platform is
  37**.2**. Plain `compileSdk = 37` looks for a different platform and fails.
- `buildToolsVersion = "37.0.0"`: without it, AGP 9.5.3 wants Build-Tools 36, which isn't installed.
- `android.builder.sdkDownload=false`: a missing SDK part gives an error right away.
  Without it, Gradle downloads silently and looks frozen.

`targetSdk = 33` matches Waydroid's Android 13.

## Step 4: Write the app

Start with this minimal app. It uses plain Java and no libraries, so it builds offline.
Get it running first (steps 5 to 7), then add the real features.

```sh
cd "$HOME/android-projects/myapp" || exit 1

cat > app/src/main/AndroidManifest.xml <<'EOF'
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
    <application
        android:theme="@android:style/Theme.Material.Light.NoActionBar"
        android:label="My App"
        android:allowBackup="false"
        android:supportsRtl="true">
        <activity
            android:name=".MainActivity"
            android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
EOF

cat > app/src/main/java/dev/example/myapp/MainActivity.java <<'EOF'
package dev.example.myapp;

import android.app.Activity;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {
    private int taps = 0;

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        int pad = Math.round(24 * getResources().getDisplayMetrics().density);
        page.setPadding(pad, pad, pad, pad);

        TextView status = new TextView(this);
        status.setText("Taps: 0");
        status.setTextSize(20);
        page.addView(status);

        Button button = new Button(this);
        button.setText("Tap me");
        button.setOnClickListener(view -> status.setText("Taps: " + (++taps)));
        page.addView(button);

        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setHint("Type here");
        page.addView(input);

        setContentView(page);
    }
}
EOF
```

Rules for the manifest and code:

- The Java folder path, the `package` line, `namespace` and `applicationId` must all match.
- Don't put a `package=` attribute in the manifest. `namespace` replaces it.
- An activity with an `<intent-filter>` must have `android:exported="true"`.
- For internet access, add `<uses-permission android:name="android.permission.INTERNET" />`
  above `<application>`.

## Step 5: Build and check the APK

```sh
cd "$HOME/android-projects/myapp" && . ./env.sh || exit 1
timeout 300 ./gradlew --offline --console=plain assembleDebug > build.log 2>&1; echo "exit $?"
grep -E 'BUILD|What went wrong|error:' -A4 build.log | head -40
aapt2 dump badging "$APK" | grep -E '^package|launchable-activity'
apksigner verify "$APK" && echo "signature ok"
```

**Expect:** `exit 0`, `BUILD SUCCESSFUL`, your package name, a `launchable-activity`
line and `signature ok`.

- `--offline` works because everything this app needs is cached. Remove it only when you add a
  library, and tell the user first that it will download.
- `exit 124` means the time limit was hit. See [Problems](#problems-and-fixes).
- Debug builds are signed automatically. No keystore setup is needed.

## Step 6: Start Waydroid, install and launch

Check the state first:

```sh
waydroid status | head -2
R="${XDG_RUNTIME_DIR:-/run/user/$(id -u)}/wayland-0"
if [ -S "$R" ] && flock -n "$R.lock" true; then echo "display crashed"; fi
```

- `Session` is `RUNNING` and there is no `display crashed` line: leave it alone and don't restart it.
- `STOPPED`, or `display crashed`: start it with the command below. After a crash, `Session` still
  says `RUNNING`, but Android has no display. The command then restarts Android, which closes open apps.

This opens a window on the user's screen. The first line is for shells that have no `DISPLAY`:

```sh no-test
[ -n "$DISPLAY" ] || export $(systemctl --user show-environment | grep -E '^(DISPLAY|XAUTHORITY)=')
nohup setsid "$HOME/.local/bin/android" > /tmp/waydroid-start.log 2>&1 &
```

`~/.local/bin/android` is this laptop's own Waydroid starter. It opens Weston, because
Waydroid needs Wayland and this desktop is X11. It is **not** Google's "Android CLI",
which has the same name. On a Wayland desktop, use `waydroid show-full-ui` instead (not tested here).

Then wait for the boot, connect, install and launch:

```sh
cd "$HOME/android-projects/myapp" && . ./env.sh || exit 1

# 1. Wait for Android to boot (about 20 seconds from a cold start).
for i in $(seq 1 30); do
  [ "$(timeout 5 waydroid prop get sys.boot_completed 2>/dev/null | tail -1)" = 1 ] && { echo booted; break; }
  sleep 2
done

# 2. Connect adb.
timeout 10 adb connect "$DEV"; sleep 1; adb devices

# 3. Install, then confirm that Android really has the package.
a install -r "$APK"
for i in $(seq 1 15); do a shell pm path "$PKG" | grep package: && break; sleep 1; done

# 4. Launch, then confirm that the app is in front.
a logcat -c
a shell am start -W -n "$PKG/.MainActivity"
sleep 1
a shell dumpsys activity activities 2>/dev/null | grep topResumedActivity
echo "pid: $(a shell pidof "$PKG")"
a logcat -d | grep -E 'FATAL EXCEPTION|AndroidRuntime: ' | head -20
```

**Expect:** `booted`, the device listed as `device`, `Success`, a `package:` path,
`Status: ok`, a `topResumedActivity` line with your package, a pid, and no crash lines.

- If `adb devices` says `unauthorized`, ask the user to tap **Allow** in the Android window.
- If the IP is different, get it from `waydroid status` and change `DEV` in `env.sh`.

## Step 7: Test the app

Don't stop at "it launched". Use this helper to read the screen, tap and type:

```sh
cd "$HOME/android-projects/myapp" || exit 1
cat > ui.py <<'EOF'
"""Usage: ui.py list | tap TEXT | type TEXT | shot FILE.png"""
import html, re, subprocess, sys, time

env = open("env.sh").read()
DEV = re.search(r"^DEV=(\S+)", env, re.M)[1]
PKG = re.search(r"^PKG=(\S+)", env, re.M)[1]

def adb(*args):
    return subprocess.run(["adb", "-s", DEV, *args], capture_output=True, timeout=25).stdout

def nodes():
    adb("shell", "uiautomator", "dump", "/data/local/tmp/ui.xml")
    xml = adb("shell", "cat", "/data/local/tmp/ui.xml").decode()
    adb("shell", "rm", "-f", "/data/local/tmp/ui.xml")
    found = []
    for node in re.findall(r"<node [^>]*>", xml):
        get = lambda key: html.unescape(re.search(rf'\b{key}="([^"]*)"', node)[1])
        if get("package") == PKG:
            box = list(map(int, re.findall(r"\d+", get("bounds"))))
            found.append((get("text") or get("content-desc"), get("class").split(".")[-1], box))
    return found

def tap(box):
    adb("shell", "input", "tap", str((box[0] + box[2]) // 2), str((box[1] + box[3]) // 2))
    time.sleep(0.7)

cmd, arg = sys.argv[1], sys.argv[2] if len(sys.argv) > 2 else ""
if cmd == "list":
    for text, kind, box in nodes():
        if text or kind == "EditText":
            print(f"{kind:12} {text!r} {box}")
elif cmd == "tap":
    match = [box for text, _, box in nodes() if text.lower() == arg.lower()]
    sys.exit(f"not on screen: {arg}") if not match else tap(match[0])
elif cmd == "type":  # types into the first text field; letters and digits are safe
    match = [box for _, kind, box in nodes() if kind == "EditText"]
    if not match:
        sys.exit("no text field on screen")
    tap(match[0])
    adb("shell", "input", "text", arg.replace(" ", "%s"))
elif cmd == "shot":
    data = adb("exec-out", "screencap", "-p")
    open(arg, "wb").write(data)
    print(len(data), "bytes")
else:
    sys.exit(__doc__)
EOF
```

```sh
cd "$HOME/android-projects/myapp" && . ./env.sh || exit 1
python3 ui.py tap "Tap me"
python3 ui.py tap "Tap me"
python3 ui.py type "hello123"
python3 ui.py list
python3 ui.py shot screen.png
```

**Expect:** the list shows `'Taps: 2'` and an `EditText` with `'hello123'`, and the
screenshot is larger than 0 bytes. Open the screenshot and look at it.

Buttons show their text in capitals (`TAP ME`). The helper ignores case.

## Step 8: Add the real features

Repeat this loop for each feature:

1. Change the code.
2. Run step 5. Rebuilds take a few seconds.
3. Run parts 3 and 4 of the step 6 block. `install -r` keeps the app's data.
4. Test the new feature as in step 7, and check logcat for crashes.

## Step 9: Clean up and report

```sh
cd "$HOME/android-projects/myapp" && . ./env.sh || exit 1
./gradlew --offline --stop
adb disconnect "$DEV"
rm -f build.log screen.png
```

- `./gradlew --stop` stops every idle Gradle 9.9.3 daemon, and each one holds up to 1.3 GB of memory.
  Skip it if another Gradle build is running.
- Run `android stop` only if you started Waydroid in step 6.
- Tell the user the APK path, what you tested, and what you did not test.

## Problems and fixes

| What you see | Cause | Fix |
|---|---|---|
| Build prints nothing, then `exit 124` | Gradle is downloading over a slow connection | Check the three settings in step 3, and use `--offline` |
| `ERROR: JAVA_HOME is not set and no 'java' command could be found in your PATH.` | `env.sh` was not loaded in this shell | Start the block with `. ./env.sh` |
| `SDK location not found. Define a valid SDK location with an ANDROID_HOME environment variable` | `ANDROID_HOME` is not set | Same as above |
| `Failed to find target with hash string 'android-37.0'` or `Failed to install ... platforms;android-37` | `compileSdk = 37` was used | Use the `compileSdk` block from step 3 |
| `Failed to find Build Tools revision 36.0.0` | `buildToolsVersion` is missing | Add `buildToolsVersion = "37.0.0"` |
| `No cached version of <library> available for offline mode.` | A new library or plugin is not cached | Tell the user, then build once without `--offline` |
| Home screen still showing after the launch | Android was still settling after the boot or install | Run `am start` again. This happened twice, and the second try worked |
| `INSTALL_FAILED_UPDATE_INCOMPATIBLE` | The installed copy was signed with a different key | Uninstalling fixes it but deletes the app's data, so ask the user first |
| Screenshot is 0 bytes, and step 6 prints `display crashed` | Weston crashed. The app can still have a pid and look launched | Run `~/.local/bin/android` again. It restarts Android, so open apps close |
| Screenshot is 0 bytes, and the display is fine | The app blocks screenshots (`FLAG_SECURE`) | Use `ui.py list` to read the screen |
| Weston crashes after a few idle minutes | Weston 15.0.2 aborts when it unlocks after its 5-minute idle lock | The launcher needs `--idle-time=0` on its `weston` line. It was added on 2026-12-31 |
| App has no internet, but the laptop does | Docker's firewall blocks Waydroid's traffic | Check that `systemctl is-active waydroid-docker-forward.service` says `active`. If not, ask the user to start it |
| Commands stored in a variable don't run in zsh | zsh doesn't split unquoted variables | Use a function, like `a()` in `env.sh` |
| Waydroid's display crashes in a loop at boot | A changed `resetprop.rc` path in `waydroid_script` | See "Known quirks" in `CLAUDE.md`. It isn't caused by your app |

## Missing toolchain parts

Ask the user before installing anything. These are the package names to use; the install
itself was not re-tested for this guide.

- **JDK 21:** unpack a Temurin 21 `.tar.gz` into `~/jdk/`, then set its folder name in `env.sh`. No root needed.
- **SDK packages:**

  ```sh no-test
  export JAVA_HOME="$HOME/jdk/jdk-21.0.13.1+2"
  "$HOME/Android/Sdk/cmdline-tools/latest/bin/sdkmanager" --sdk_root="$HOME/Android/Sdk" \
    "platforms;android-37.2" "build-tools;37.0.0"
  ```

- **Gradle and AGP:** run the first build without `--offline`. The wrapper downloads both.

## Not covered

These have not been tried with this setup, so don't assume they work: Kotlin, Jetpack Compose,
AndroidX libraries, native code (NDK), signed release builds, and Play Store publishing.
Physical phones should also work over adb, but that has not been tested here either.
