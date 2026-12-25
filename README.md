# Slate TV · Android TV Launcher & Web Remote

**English** · [简体中文](README.zh-CN.md)

Slate TV replaces the Android TV home screen with a small, ad-free launcher in Simplified Chinese. It serves a paired remote control from the TV itself. A phone or computer on the same trusted network can adjust volume, switch inputs and open apps through a browser. The computer used for installation can disconnect afterward.

| Component | Purpose |
| --- | --- |
| [SlateHome 1.8](launcher) | Required. Home screen, source picker, pairing screen and web server |
| [Web interface](launcher/assets/index.html) | Chinese remote packaged inside SlateHome |
| [SlateRemote 0.3](shortcut) | Optional app drawer shortcut to SlateHome’s pairing screen |
| [Build tools](scripts) · [Tests](tests) | Local APK builds and remote checks |

**Compatibility.** Tested on a Coocaa TV with Android 12 and HiSilicon Hi3751V350 hardware. The minimum Android API level is 26. Other firmware may restrict launcher selection, background services or app launches. HDMI 1 and 2 were tested. AV and media shortcuts depend on the device. Arrows work on Slate TV screens. For the HiSilicon media browser, enable **清简桌面 · 多媒体导航** in Android Accessibility settings. This optional service uses Android’s window-content permission to move focus and activate controls only in `com.hisilicon.explorer`. It checks the active window package before navigating and sends no node contents to the browser. Other apps and players are outside its scope. Disable the same service to revoke access. Deep standby stops network access.

**TV Settings (optional).** Enable **清简桌面 · 设置导航** separately in Android Accessibility settings. This permits paired browsers to navigate and change settings in `com.android.tv.settings` only. It checks the active window package and keeps control details on the TV. Disable the service to revoke access. Android system dialogs, vendor menus and other apps are outside its scope.

**Network privacy.** Use only on a trusted private LAN. The server uses plain HTTP on port 8080. Pairing codes and control tokens can be observed by someone able to read the traffic. Never forward this port or ADB to the internet. The service starts by default and requests startup after boot. See [pairing and revocation](#pairing) to turn it off.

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

The second install is optional. Each installation should print `Success`. Test the pairing screen and use Home to choose **清简桌面**. Only make it permanent after confirming the launcher works. On devices without a chooser, look under Settings → Apps → Default apps → Home. Disable debugging afterward if you no longer need it.

<a id="pairing"></a>
## 4. Pair a browser

1. Connect the TV and browser to the same trusted LAN. Ethernet and Wi-Fi can be combined if the router allows communication between them.
2. Open **网页遥控器** on the TV. If disabled, choose **启动服务**. Open the exact address shown, such as `http://TV_IP:8080/`, in a modern browser.
3. Enter the six-digit TV code and press **连接电视**. During playback, press **在电视上显示配对码** in the browser to display a temporary code without leaving the current app. The temporary code is valid for up to 90 seconds and one successful pairing.
4. Check the displayed volume. Choose **信号源** to select an input. **苹果投屏** opens [AirShow](https://github.com/omerekelly/airshow) if installed separately. No third-party APKs are included.
5. Keep using the same browser profile and address to reconnect. **退出本机** forgets the pairing in that browser only. **关闭并清除配对** on the TV stops the server and revokes all pairings. Restart with **启动服务**.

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
