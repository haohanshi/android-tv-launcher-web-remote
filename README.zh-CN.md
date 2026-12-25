# 清简桌面（Slate TV）· Android 电视桌面与网页遥控器

[English](README.md) · **简体中文**

清简桌面是一款无广告的 Android 电视桌面，内置中文网页遥控器。电视直接提供网页服务，同一可信局域网内的手机或电脑可以通过浏览器调节音量、切换信号源和打开应用。安装完成后，无需保持电脑连接。

[![下载最新版本](https://img.shields.io/badge/下载最新版本-APK-167766)](https://github.com/haohanshi/android-tv-launcher-web-remote/releases/latest) · [SlateHome 1.8.0](https://github.com/haohanshi/android-tv-launcher-web-remote/releases/download/v1.8.0/SlateHome-v1.8.0.apk) · [SHA256SUMS.txt](https://github.com/haohanshi/android-tv-launcher-web-remote/releases/download/v1.8.0/SHA256SUMS.txt)

| 组件 | 用途 |
| --- | --- |
| [SlateHome 1.8](launcher) | 必装。包含桌面、信号源选择、配对界面和网页服务 |
| [网页界面](launcher/assets/index.html) | 打包在 SlateHome 内的中文遥控器 |
| [SlateRemote 0.3](shortcut) | 可选。在应用列表中添加通往配对界面的快捷方式 |
| [构建脚本](scripts) · [测试](tests) | 在本地构建 APK 并检查遥控器功能 |

**兼容性**　本项目已在搭载海思 Hi3751V350、运行 Android 12 的酷开电视上测试。最低支持 Android API 26。不同电视固件可能限制默认桌面设置、后台服务或应用启动。已验证 HDMI 1 和 HDMI 2，AV视频和多媒体入口取决于具体机型。电视进入深度待机后，网络遥控不可用。

**网络与隐私**　请仅在可信的家庭局域网内使用。服务通过 8080 端口提供明文 HTTP，能读取网络流量的人可能看到配对码和控制令牌。请勿将网页服务或 ADB 端口映射到公网。服务默认开启，并会在电视启动后尝试运行。关闭方法见[浏览器配对与撤销授权](#pairing)。

**从旧版本升级**　Slate TV 的中文名称仍为清简桌面。为兼容旧版，应用包名 `local.qing.tvhome`、`local.qing.web` 和示例密钥目录 `.qing-tv-signing` 均保持不变。请沿用原签名密钥直接更新。已有的多媒体导航授权不会自动开启设置导航。

## 直接安装发布版

大多数用户只需安装 **SlateHome-v1.8.0.apk**。系统显示版本 1.8。可选的 **SlateRemote-v0.3.apk** 只提供应用列表快捷方式，不能独立运行。无需下载源码或安装开发环境。

1. 从上方发布页下载两个 APK 和 `SHA256SUMS.txt` 到同一目录，打开终端进入该目录。macOS 使用下方命令，Linux 也可使用 `sha256sum -c SHA256SUMS.txt`。两个文件都应显示 OK。如果只下载了主程序，可用 `shasum -a 256 SlateHome-v1.8.0.apk` 与校验文件对应行逐字比较。校验失败请勿安装。

```bash
shasum -a 256 -c SHA256SUMS.txt
```

2. **使用 U 盘**　如果电视支持本地安装应用，将已校验的 APK 复制到 U 盘。打开电视文件管理器，先安装 SlateHome，再按需安装 SlateRemote。如果系统提示授权，仅临时允许该文件管理器安装未知应用，完成后撤销权限。
3. **或使用 ADB**　按第 3 节建立授权连接，在下载目录执行下列命令。第二条可选。发布版用户跳过源码构建和第 3 节中的本地构建安装命令。

```bash
adb install -r SlateHome-v1.8.0.apk
adb install -r SlateRemote-v0.3.apk
```

安装后请阅读[切换与恢复默认桌面](#home)。如果只想试用网页遥控器，可以保留原桌面。

## 1. 准备构建环境

在 macOS 或 Linux 上准备 Bash、Git、zip、OpenSSL 和 JDK 17。安装 [Android SDK 命令行工具](https://developer.android.com/studio?hl=zh-cn#command-tools) 或 Android Studio。在 SDK 管理器中安装 Android SDK Platform 35、Build Tools 35.0.0 和 Platform Tools。如果使用命令行安装，请将下方的 SDK 路径替换为本机实际路径，然后运行 [sdkmanager](https://developer.android.com/tools/sdkmanager?hl=zh-cn)。

可以下载项目 ZIP 并解压，也可以使用下方的 Git 命令克隆仓库。后续命令均在包含本文件的项目根目录执行。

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

阅读并确认 SDK 许可提示。如果装有多个 JDK，请将 `JAVA_HOME` 指向 JDK 17。若 SDK 目录结构不同，可将 `ANDROID_JAR` 设为 android.jar 的绝对路径，将 `BUILD_TOOLS_DIR` 设为包含 d8、aapt2、zipalign 和 apksigner 的目录。请在同一个终端窗口继续操作。

## 2. 构建并签名

只想检查编译是否成功时，可以在未配置签名的情况下运行 `./scripts/build.sh`，得到两个 `*-unsigned.apk` 文件。安装到电视前必须完成签名。

**首次构建**　如果要更新已安装的应用，请沿用原来的签名密钥。全新安装时，请在仓库外的私人目录中选一个尚不存在的子目录。下列命令会生成两个密钥库和两个相应的密码文件。脚本不会覆盖已有目录。

```bash
export KEY_DIR="$HOME/.qing-tv-signing"
./scripts/create-keys.sh "$KEY_DIR"
```

请安全备份这四个文件。持有密钥和密码的人可以签署应用更新。切勿把这些文件提交到 Git、附在问题报告中或上传到发布页面。分发前请阅读 [Android 应用签名说明](https://developer.android.com/studio/publish/app-signing?hl=zh-cn)。

**每次构建签名版**　请按实际存放位置设置文件路径。使用已有密钥库时，此脚本要求密钥密码与密钥库密码相同。

```bash
export KEY_DIR="$HOME/.qing-tv-signing"
export HOME_KEYSTORE="$KEY_DIR/home.p12"
export HOME_PASS_FILE="$KEY_DIR/home.pass"
export REMOTE_KEYSTORE="$KEY_DIR/remote.p12"
export REMOTE_PASS_FILE="$KEY_DIR/remote.pass"
./scripts/build.sh
```

看到两行 `Verified` 表示两个 APK 均通过了[签名验证](https://developer.android.com/tools/apksigner?hl=zh-cn)。输出文件为 `build/SlateHome.apk` 和 `build/SlateRemote.apk`。依赖安装完成后可离线构建。需要更改输出目录时，设置 `OUTPUT_DIR`。

## 3. 连接电视并安装

保留原桌面和可用的遥控器。仅在自己拥有或有权管理的电视上操作。打开开发者选项，启用电视支持的调试方式。详见 [Android ADB 指南](https://developer.android.com/tools/adb?hl=zh-cn)。使用无线配对时，将占位符替换为电视显示的地址和端口。配对端口与连接端口可能不同。如果已通过 USB 授权或设备已连接，可跳过前两条命令。

```bash
adb pair TV_IP:PAIRING_PORT
adb connect TV_IP:CONNECTION_PORT
adb devices -l
```

按提示输入调试配对码。目标电视的状态应为 `device`。如显示 `unauthorized`，请在电视上确认电脑的授权请求。若列出多台设备，请在后续命令的 `adb` 后加上 `-s SERIAL`，并将 SERIAL 替换为目标设备的序列号。部分固件不提供无线配对，请使用厂商支持的安装方式。

```bash
adb install -r build/SlateHome.apk
adb install -r build/SlateRemote.apk
adb shell am start -n local.qing.tvhome/.Remote
```

第二条安装命令可选。每次安装成功后应显示 `Success`。

<a id="home"></a>
## 切换与恢复默认桌面

**先保留原桌面和可用的遥控器。** 无需卸载或停用厂商桌面。先在「设置 → 应用 → 默认应用 → 主屏幕应用」记下原桌面名称。不同固件的菜单可能不同。

1. **记录原桌面。** 如使用 ADB，请在切换前运行下列命令，保存最后一行完整的 `包名/活动名`。如果显示 ResolverActivity、没有结果或未设置默认值，请先在系统菜单中确定原桌面。不要将选择器当作恢复目标。

```bash
adb shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME
```

2. **先试用。** 按主页键选择「清简桌面 → 仅此一次」，或使用以下命令预览。确认方向键、返回、设置和信号源可以使用。

```bash
adb shell am start -n local.qing.tvhome/.Home
```

3. **设为默认。** 再按主页键，选择「清简桌面 → 始终」，或在主屏幕应用设置中选择清简桌面。如果固件支持 ADB 切换，可使用以下命令。再次执行第 1 步确认结果为 `local.qing.tvhome/.Home`。如果厂商锁定了主页键，请保留原桌面，不要强制停用系统组件。

```bash
adb shell cmd package set-home-activity local.qing.tvhome/.Home
adb shell input keyevent 3
```

4. **恢复原桌面。** 在主屏幕应用设置中选择原桌面，或将下方的 `ORIGINAL_HOME_COMPONENT` 替换为第 1 步记录的完整组件名后执行。按主页键确认原桌面可用，再考虑卸载。无需继续调试时，请关闭调试功能。

```bash
adb shell cmd package set-home-activity ORIGINAL_HOME_COMPONENT
adb shell input keyevent 3
```

<a id="pairing"></a>
## 4. 浏览器配对与撤销授权

1. 将电视和手机或电脑连接到同一可信局域网。电视用网线、手机用 Wi-Fi 也可以，只要路由器允许两者互访。
2. 在电视上打开 **网页遥控器**。如果服务已关闭，选择 **启动服务**。在浏览器中打开电视显示的完整地址，格式为 `http://TV_IP:8080/`。
3. 输入电视上的六位配对码，点击 **连接电视**。投屏期间可以在浏览器中点击 **在电视上显示配对码**，无需退出当前应用。临时码最长有效 90 秒，成功配对一次后即失效。
4. 查看网页显示的音量，点击 **信号源** 选择输入。**苹果投屏** 用于启动另行安装的 [AirShow](https://github.com/omerekelly/airshow)。仓库不包含第三方 APK。
5. 使用同一个浏览器配置和网址即可自动重连。**退出本机** 只会清除此浏览器的配对信息。电视上的 **关闭并清除配对** 会停止服务并撤销全部配对。需要再次使用时选择 **启动服务**。

### 方向键、确认和返回

清简桌面、全部应用和配对界面无需额外授权。在其他两个受支持的应用中，请使用电视遥控器进入安卓的 **设置 → 无障碍 → 已安装的服务**（不同机型的名称可能不同），按需分别开启下列服务。

| 服务 | 适用范围 | 验证方式 |
| --- | --- | --- |
| 清简桌面 · 多媒体导航 | 海思文件管理器 `com.hisilicon.explorer` | 打开 **信号源 → 多媒体**，左右切换分类，确认进入后按返回 |
| 清简桌面 · 设置导航 | 电视系统设置 `com.android.tv.settings` | 打开 **系统设置**，左右选择 **设备偏好设置**，按确认进入，上下移动后按返回 |

两项服务都需要安卓窗口内容访问权限。每次按键时，服务检查前台窗口所属应用，只在对应应用内导航，不会把控件内容发送到浏览器。**开启设置导航后，所有已配对的浏览器都可以更改电视设置。** 可在无障碍设置中单独关闭任一服务。其他播放器、厂商菜单和系统弹窗不在支持范围内。

## 5. 测试与排查

```bash
node tests/remote.cjs
python3 tests/smoke.py TV_IP
```

Node.js 18 及以上版本可以在没有电视的情况下运行网页模拟测试。可选的 Python 3 实机测试需要把 `TV_IP` 替换为电视的局域网 IPv4 地址，不含端口。脚本会检查网页是否可达，以及未配对的控制请求是否被拒绝。直接按回车可跳过配对后的音量读取。两项测试都不会切换信号源。

| 现象 | 排查方法 |
| --- | --- |
| 网页无法连接 | 唤醒电视，重新打开网页遥控器，确认地址。服务会在 eth0 或 wlan0 上查找局域网 IPv4 地址。检查路由器是否启用了访客网络隔离。 |
| 配对失败 | 确认使用当前配对码。连续失败五次后等待 30 秒。要保留配对，请允许本地存储，并避免使用无痕窗口。 |
| 音量正常，方向键无效 | 确认前台应用属于上表中的包名，并检查对应服务是否已启用。某些自定义控件可能不支持焦点移动。 |
| 信号源或投屏入口无效 | 请检查目标应用和[机型相关的信号源编号](launcher/Home.java)。其他品牌可能使用不同的系统组件。 |
| 更新提示 INSTALL_FAILED_UPDATE_INCOMPATIBLE | 请使用原签名密钥重新构建。卸载会丢失应用数据和配对信息。 |

## 6. 更新与卸载

更新时请沿用原签名密钥，重新执行签名构建及安装步骤。卸载前，先切回原桌面并确认主页键有效。然后停止遥控服务并清除配对。仅在安装过快捷方式的情况下执行第一条卸载命令。

```bash
adb uninstall local.qing.web
adb uninstall local.qing.tvhome
```

## 提交前的隐私检查

分享更改前，请运行 `git diff --cached` 和 `git log --format=fuller`，确认提交者姓名和邮箱适合公开。请勿上传真实网络地址、配对码、访问令牌、私钥、设备序列号或未经脱敏的截图和日志。报告问题时请提供 Android 版本、预期行为和复现步骤。
