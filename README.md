# Qing TV · 清简桌面

An ad-free Simplified Chinese home screen and browser remote for a Coocaa TV running Android 12 on the HiSilicon Hi3751V350 platform. The TV hosts the web page on its own local network. No desktop service is needed.

## Project map

| Folder | Contents | Output |
| --- | --- | --- |
| [launcher](launcher) | Android home screen, input picker, pairing screen and foreground HTTP service | QingHome.apk |
| [launcher/assets](launcher/assets) | Chinese HTML, CSS and JavaScript served directly by the TV | Bundled in QingHome |
| [shortcut](shortcut) | Optional app-drawer shortcut that opens the launcher's pairing screen | QingRemote.apk |
| [scripts](scripts) | Offline build script for both apps | |
| [tests](tests) | Browser simulation and optional live checks | |

The current APKs are QingHome 1.6 and QingRemote 0.3. Earlier source snapshots are preserved as import commits. The original standalone remote became a shortcut when the TV firmware repeatedly stopped standalone apps. The latest launcher contains the whole web service.

## Build

Use Bash, JDK 17, zip, Android SDK Platform 35 and Build Tools 35.0.0. Start in the repository root.

```sh
export ANDROID_HOME="/path/to/android-sdk"
./scripts/build.sh
node tests/remote.cjs
```

The script uses the JDK on PATH or in JAVA_HOME. For an unpacked SDK, set ANDROID_JAR to the absolute path of android.jar and BUILD_TOOLS_DIR to the directory containing d8, aapt2, zipalign and apksigner. OUTPUT_DIR defaults to build/. The Node test requires Node 18 or later. Neither command contacts a TV.

By default the build creates unsigned APKs. To sign them, set these environment variables to absolute file paths before building.

| APK | Keystore | File containing its password |
| --- | --- | --- |
| QingHome | HOME_KEYSTORE | HOME_PASS_FILE |
| QingRemote | REMOTE_KEYSTORE | REMOTE_PASS_FILE |

Keep both signing identities and password files backed up separately. Android requires the original signing identity for an in-place update. The script assumes the key and keystore use the same password. An unsigned APK cannot be installed.

## Run on a TV

Keep a working fallback launcher available. On a test TV with an authorized ADB connection, install the signed launcher first. The shortcut is optional.

```sh
adb install -r build/QingHome.apk
adb install -r build/QingRemote.apk
adb shell am start -n local.qing.tvhome/.Remote
```

Use Android's Home chooser to select 清简桌面. The launcher starts the remote when enabled and registers for boot and package updates. Firmware behavior can vary. To stop it and revoke all pairings, choose **关闭并清除配对** on the TV.

Open **网页遥控器** on the TV. Enter the displayed HTTP address in a browser on the same trusted LAN, then enter the six-digit code. During playback, **在电视上显示配对码** requests a temporary on-screen code without opening the pairing activity. The temporary code expires after 90 seconds or one successful use. The browser stores its pairing locally. Traffic uses plain HTTP on port 8080. Keep it on a trusted network and do not expose it to the internet.

## Verification and limitations

- Run `python3 tests/smoke.py TV_IP` to check the page and unpaired access. The optional paired test only reads volume. It does not change inputs or start playback.
- Test the arrows on the launcher, app list and pairing screen. They cannot control arbitrary third-party app screens.
- **信号源** uses HiSilicon's TV activity and model-specific source IDs. HDMI 1 and 2 were verified on this TV. Check AV inputs and media behavior on other hardware before relying on them.
- **苹果投屏** opens the separately installed AirShow app. The repository does not include third-party APKs or firmware.
- Deep standby disconnects networking. The web remote cannot wake this TV in that mode.
