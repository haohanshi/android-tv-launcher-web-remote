# Slate TV · Android TV Launcher & Web Remote

**English** · [简体中文](README.zh-CN.md)

Slate TV replaces the Android TV home screen with a small, ad-free launcher in Simplified Chinese. It serves a paired remote control from the TV itself. A phone or computer on the same trusted network can adjust volume, switch inputs and open apps through a browser. The computer used for installation can disconnect afterward.

[![Download latest release](https://img.shields.io/badge/Download_latest_release-APK-167766)](https://github.com/haohanshi/android-tv-launcher-web-remote/releases/latest) · [SlateHome 1.8.0](https://github.com/haohanshi/android-tv-launcher-web-remote/releases/download/v1.8.0/SlateHome-v1.8.0.apk) · [SHA256SUMS.txt](https://github.com/haohanshi/android-tv-launcher-web-remote/releases/download/v1.8.0/SHA256SUMS.txt)

| Component | Purpose |
| --- | --- |
| [SlateHome 1.8](launcher) | Required. Home screen, source picker, pairing screen and web server |
| [Web interface](launcher/assets/index.html) | Chinese remote packaged inside SlateHome |
| [SlateRemote 0.3](shortcut) | Optional app drawer shortcut to SlateHome’s pairing screen |
| [Build tools](scripts) · [Tests](tests) | Local APK builds and remote checks |

**Compatibility.** Tested on a Coocaa TV with Android 12 and HiSilicon Hi3751V350 hardware. The minimum Android API level is 26. Other firmware may restrict launcher selection, background services or app launches. HDMI 1 and 2 were tested. AV and media shortcuts depend on the device. Deep standby stops network access.

**Network privacy.** Use only on a trusted private LAN. The server uses plain HTTP on port 8080. Pairing codes and control tokens can be observed by someone able to read the traffic. Never forward this port or ADB to the internet. The service starts by default and requests startup after boot. See [pairing and revocation](#pairing) to turn it off.

**Upgrading from Qing TV.** The Chinese name remains 清简桌面. The package IDs `local.qing.tvhome` and `local.qing.web` and the example signing directory `.qing-tv-signing` are unchanged. Reuse the original keys for an in-place update. Media navigation permission does not grant Settings access.

## Install a release without compiling

Most users need only **SlateHome-v1.8.0.apk**. Android displays version 1.8. **SlateRemote-v0.3.apk** is an optional app drawer shortcut and cannot run on its own. Skip the source downloads and build tools.

1. Download both APKs and `SHA256SUMS.txt` from the release above into one folder. From that folder, run the command below on macOS or use `sha256sum -c SHA256SUMS.txt` on Linux. Expect OK for both files. If you downloaded only the launcher, compare `shasum -a 256 SlateHome-v1.8.0.apk` with its line in the checksum file. Stop if the digest differs.

```bash
shasum -a 256 -c SHA256SUMS.txt
```

2. **USB drive** — If the TV supports local APK installation, copy the verified APKs onto a USB drive. In the TV file manager, install SlateHome first and optionally SlateRemote. If prompted, temporarily allow that file manager to install unknown apps and revoke the permission afterward.
3. **Or use ADB** — Follow the connection steps in section 3. Run these commands in your download folder. The second is optional. Skip the source build and the local build installation commands in section 3.

```bash
adb install -r SlateHome-v1.8.0.apk
adb install -r SlateRemote-v0.3.apk
```

Next, see [switching and restoring Home](#home). You can try the browser remote while keeping your existing home app.

## 1. Prepare the build tools

Use macOS or Linux with Bash, Git, zip, OpenSSL and JDK 17. Install the [Android SDK command-line tools](https://developer.android.com/studio#command-tools) or Android Studio. In SDK Manager install Android SDK Platform 35, Build Tools 35.0.0 and Platform Tools. For the command-line route, set the SDK path below to your actual SDK directory and use [sdkmanager](https://developer.android.com/tools/sdkmanager).

Download the project as a ZIP and extract it, or clone the repository with Git. Run the remaining commands from the folder containing this README.

```bash
git clone https://github.com/haohanshi/android-tv-launcher-web-remote.git
cd android-tv-launcher-web-remote
```

```bash
export ANDROID_HOME="/absolute/path/to/Android/sdk"
export PATH="$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$PATH"
sdkmanager "platform-tools" "platforms;android-35" "build-tools;35.0.0"
java -version
javac -version
adb version
```

Review the SDK license prompts. If multiple JDKs are installed, set `JAVA_HOME` to JDK 17. For a custom SDK layout, set `ANDROID_JAR` to the absolute path of android.jar and `BUILD_TOOLS_DIR` to the folder with d8, aapt2, zipalign and apksigner. Use the same terminal for the next steps.

## 2. Build and sign

To check compilation without keys, run `./scripts/build.sh`. This produces two `*-unsigned.apk` files. Installing on a TV requires signed APKs.

**First build only.** If you already maintain an installation, reuse its original signing keys. For a new installation, choose a new folder outside the repository under an existing private directory. The following creates two keystores and two matching password files. The script refuses to overwrite an existing folder.

```bash
export KEY_DIR="$HOME/.qing-tv-signing"
./scripts/create-keys.sh "$KEY_DIR"
```

Back up all four files securely. Anyone with the keys and passwords can sign updates. Keep them out of Git, issue reports and release uploads. Read [Android app signing](https://developer.android.com/studio/publish/app-signing) before distributing builds.

**Every signed build.** Set the paths to your own signing files. If you use an existing keystore, its key and store passwords must match for this script.

```bash
export KEY_DIR="$HOME/.qing-tv-signing"
export HOME_KEYSTORE="$KEY_DIR/home.p12"
export HOME_PASS_FILE="$KEY_DIR/home.pass"
export REMOTE_KEYSTORE="$KEY_DIR/remote.p12"
export REMOTE_PASS_FILE="$KEY_DIR/remote.pass"
./scripts/build.sh
```

Look for two `Verified` lines from the [APK signing check](https://developer.android.com/tools/apksigner). The outputs are `build/SlateHome.apk` and `build/SlateRemote.apk`. The build runs offline after the dependencies are installed. Set `OUTPUT_DIR` to change the destination.

## 3. Connect and install

Keep the original launcher enabled and a working remote available. Use a TV you own or administer. Enable developer options and the TV’s supported debugging method. Follow [Android’s ADB guide](https://developer.android.com/tools/adb). For wireless pairing, replace the placeholders with the addresses and ports displayed by the TV. The pairing and connection ports may differ. Skip the first two commands if USB debugging is already authorized or the TV is connected.

```bash
adb pair TV_IP:PAIRING_PORT
adb connect TV_IP:CONNECTION_PORT
adb devices -l
```

Enter the code at the prompt. Confirm the intended TV shows `device`. If it shows `unauthorized`, approve the computer on the TV. If several devices are listed, add `-s SERIAL` after `adb` in each command below. Some TV firmware lacks wireless pairing. Use a manufacturer-supported installation option in that case.

```bash
adb install -r build/SlateHome.apk
adb install -r build/SlateRemote.apk
adb shell am start -n local.qing.tvhome/.Remote
```

The second installation is optional. Expect `Success` after each installation.

<a id="home"></a>
## Switch and restore the default launcher

**Keep the original launcher installed and enabled, with a working remote available.** Note the original selection under Settings → Apps → Default apps → Home app. Names vary by firmware.

1. **Record the original Home app.** If using ADB, run the following before switching. Save the full `package/activity` from the last line. If it shows ResolverActivity, no result or no default, identify the original app in Settings first. A chooser is not a restore target.

```bash
adb shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME
```

2. **Preview Slate TV.** Press Home and choose 清简桌面 → Just once, or use the command below. Check navigation, Back, Settings and the source picker.

```bash
adb shell am start -n local.qing.tvhome/.Home
```

3. **Set the default.** Press Home again and select 清简桌面 → Always, or choose it in Home app settings. On firmware supporting ADB selection, the commands below do the same. Repeat step 1 to verify `local.qing.tvhome/.Home`. If the manufacturer locks the Home button, keep the original launcher enabled and avoid forcing the change.

```bash
adb shell cmd package set-home-activity local.qing.tvhome/.Home
adb shell input keyevent 3
```

4. **Restore the original.** Select the original app in Home app settings, or replace `ORIGINAL_HOME_COMPONENT` below with the exact component recorded in step 1. Press Home to verify the original works before uninstalling. Disable debugging when finished.

```bash
adb shell cmd package set-home-activity ORIGINAL_HOME_COMPONENT
adb shell input keyevent 3
```

<a id="pairing"></a>
## 4. Pair a browser

1. Connect the TV and browser to the same trusted LAN. Ethernet and Wi-Fi can be combined if the router allows communication between them.
2. Open **网页遥控器** on the TV. If disabled, choose **启动服务**. Open the exact address shown, such as `http://TV_IP:8080/`, in a modern browser.
3. Enter the six-digit TV code and press **连接电视**. During playback, press **在电视上显示配对码** in the browser to display a temporary code without leaving the current app. The temporary code is valid for up to 90 seconds and one successful pairing.
4. Check the displayed volume. Choose **信号源** to select an input. **苹果投屏** opens [AirShow](https://github.com/omerekelly/airshow) if installed separately. No third-party APKs are included.
5. Keep using the same browser profile and address to reconnect. **退出本机** forgets the pairing in that browser only. **关闭并清除配对** on the TV stops the server and revokes all pairings. Restart with **启动服务**.

### Arrows, OK and Back

Home, All Apps and the pairing screen work without extra permissions. For either app below, use a TV remote to open **Settings → Accessibility → Installed services**. Menu names vary by firmware. Enable only the service you need.

| Service | Scope | Quick check |
| --- | --- | --- |
| 清简桌面 · 多媒体导航 | HiSilicon file manager, `com.hisilicon.explorer` | Open **信号源 → 多媒体**. Move left or right, select a category, then press Back. |
| 清简桌面 · 设置导航 | TV Settings, `com.android.tv.settings` | Open **系统设置**. Move left or right to **设备偏好设置**, press OK, move up and down, then press Back. |

Both services require Android window-content access. On each key press, the service checks the foreground package and navigates only within its assigned app. It keeps control details on the TV. **Enabling Settings navigation lets every paired browser change TV settings.** Disable either service independently in Accessibility. Other players, vendor menus and system dialogs are outside their scope.

## 5. Test and troubleshoot

```bash
node tests/remote.cjs
python3 tests/smoke.py TV_IP
```

Node.js 18+ runs a browser simulation without a TV. The optional Python 3 test takes the TV’s private IPv4 address without a port. It checks page access and rejection of unpaired requests. Press Enter to skip the paired volume read. Neither test switches inputs.

| Symptom | What to check |
| --- | --- |
| Browser cannot connect | Wake the TV, reopen 网页遥控器 and check the address. The service looks for a private IPv4 address on eth0 or wlan0. Check guest-network isolation. |
| Pairing fails | Check the current code. Wait 30 seconds after five failed attempts. Allow local storage and avoid private browsing for persistent pairing. |
| Volume works but arrows do not | Check the foreground package and its corresponding service above. Some custom controls do not expose focus movement. |
| Input or casting shortcut fails | Check the target app and [device-specific input IDs](launcher/Home.java). Other brands may use different activities. |
| Update fails with INSTALL_FAILED_UPDATE_INCOMPATIBLE | Rebuild with the original signing identity. Uninstalling loses app data and pairing state. |

## 6. Update or uninstall

For an update, keep the same signing identities and repeat the signed build and install steps. To remove Slate TV, first select the original home app and verify Home still works. Stop the remote and clear pairings. Remove the shortcut only if installed.

```bash
adb uninstall local.qing.web
adb uninstall local.qing.tvhome
```

## Contributing safely

Before sharing a change, review `git diff --cached` and `git log --format=fuller`. Check your Git author identity and use a public-safe address. Omit real network addresses, codes, access tokens, private keys, device IDs and unredacted screenshots or logs. Include Android version, expected behavior and reproduction steps in bug reports.
