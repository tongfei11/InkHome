# 墨简桌面 · InkHome

为 Android 墨水屏手机设计的轻量桌面。主屏只放时间、天气和常用应用，左右滑动整页切换。

**当前版本 0018** · Android 9（API 28）及以上。已在 FaceNote F1（HLTE202N，Android 9）实测。海信 A5 尚未实测，欢迎反馈具体型号和固件版本。

## 使用

| 操作 | 功能 |
| --- | --- |
| 从主屏向左滑 | 查看全部应用，向右滑返回上一页 |
| 长按应用图标 | 添加到主屏、取消固定、查看应用信息或选择刷新模式 |
| 长按时间 | 批量选择主屏应用，最多 9 个，自动居中、靠底排列 |
| 点时间或天气 | 打开系统时钟或选择天气城市 |
| 点底部圆点 | 搜索应用名称或包名，也可恢复隐藏的应用 |

首次使用默认固定系统设置。全应用列表按系统名称顺序显示，安装、更新、停用或卸载应用后自动刷新。部分应用提供额外的长按快捷操作。

## FaceNote F1 与海信 A5

FaceNote 是掌阅旗下掌阅智能推出的阅读品牌。[F1 发布报道](https://www.geekpark.net/news/258802)和[同期机型对比](https://post.smzdm.com/p/alpwoppp/)显示，掌阅 FaceNote F1 与海信 A5 使用相同模具，主要硬件配置一致。海信在 [A5 官方固件公告](https://fans.hisense.com/forum.php?mod=viewthread&page=1&tid=171079)中将 A5 标为 `HLTE202N` 系列。

本项目实测的 F1 使用海信 A5 平台。ADB 读取到厂商为 `Hisense`，型号为 `HLTE202N`，内部子型号为 `HLTE202N.B8`，固件版本为 `L1657.6.01.02`。相机型号标识为 `FaceNote F1`，系统预装了掌阅和掌阅精选（`com.zhangyue.read.iReader`、`com.chaozh.iReaderFree`）。

海信 A5 用户可以参考下方设置和清理清单。尚未逐项比对两款设备的固件，不能确定差异仅限于预装应用。上述海信固件公告也没有列出 `.B8`，请勿据此判断刷机包通用。

## 设备差异

逐应用刷新模式依赖海信固件的 EPD 接口，支持清晰、均衡、流畅和极速。无法直接设置时，桌面会尝试打开海信的应用显示模式页面。其他固件可能没有该入口。时钟快捷入口也依赖系统时钟包名。

## 权限和数据

- 天气默认显示合肥，可手动切换城市。桌面不申请定位权限，使用所选城市的经纬度向 [Open-Meteo](https://open-meteo.com/) 请求天气，缓存一小时。离线城市数据整理自[和风天气城市列表](https://github.com/qwd/LocationList)。
- 通知角标可选。在系统「通知使用权」中开启墨简桌面。系统会授予读取通知的能力，桌面仅在内存中记录需要显示黑点的应用包名，不保存或上传通知内容。海信手机可能还需在「自启动管理」中允许后台自启动。
- 卸载第三方应用时调用系统确认页。隐藏应用只改变桌面显示。

## 可选：用 ADB 精简预装应用

安装墨简桌面不需要精简系统。下面的包名来自一台 FaceNote F1（厂商字段 `Hisense`，型号 `HLTE202N`，Android 9）。这台设备上已逐项停用并回读确认下列 14 个包的状态。海信 A5 和其他固件的包名、关联功能可能不同，使用前请先核对。

脚本只操作机主用户（用户 0），无需 Root，不卸载 APK，也不清除应用数据。停用后，应用入口、后台任务和通知可能一并消失。建议每次只改一项，确认需要的功能正常后再继续。

<details>
<summary>展开查看包名、影响和可复制的清理脚本</summary>

| 功能 | 包名 | 停用影响 |
| --- | --- | --- |
| 用户体验计划 | `com.hmct.userexperienceprogram` | 关闭该体验计划组件 |
| 问卷调查 | `com.hmct.questionnaire` | 无法参加系统问卷 |
| 用户反馈 | `com.hmct.userfeedback` | 系统反馈入口不可用 |
| 今日头条 | `com.ss.android.article.news` | 应用和推送不可用 |
| 百度 | `com.baidu.searchbox` | 百度应用及相关搜索入口可能不可用 |
| 起点读书 | `com.qidian.QDReader` | 无法打开起点读书 |
| 语音助手 | `com.hmct.voiceassist` | 语音唤醒和相关按键入口可能失效 |
| 语音翻译 | `com.hmct.voicetranslate` | 系统语音翻译不可用 |
| 游戏悬浮窗 | `com.hmct.gamemodefloatwindow` | 部分全屏快捷操作不可用 |
| 手机服务 | `com.android.hmctconsumerservice` | 厂商服务入口不可用，勿与电话服务混淆 |
| 墨迹天气 | `com.moji.hmct` | 原厂天气数据可能停止更新 |
| 时钟天气小组件 | `com.hmct.clock.systemwidget` | 原厂桌面天气组件不可用，与系统闹钟分属不同包 |
| 海信应用商店 | `com.hisense.hiphone.appstore` | 无法再通过该商店安装或更新应用 |
| 系统杀毒 | `com.hmct.antivirus` | **会减少安全防护，建议保留** |

在电脑上安装 ADB，手机开启 USB 调试并授权。以下命令适用于 macOS、Linux 或 Windows 的 Git Bash。先用 `adb devices` 确认只有目标手机处于 `device` 状态。多台设备同时连接时先用 `export ANDROID_SERIAL=目标设备序列号` 指定手机。

将下面整段复制到同一个终端。首次执行只查看状态，未安装的包会显示「未找到」。

```bash
inkhome_packages='com.hmct.userexperienceprogram com.hmct.questionnaire com.hmct.userfeedback
com.ss.android.article.news com.baidu.searchbox com.qidian.QDReader
com.hmct.voiceassist com.hmct.voicetranslate com.hmct.gamemodefloatwindow
com.android.hmctconsumerservice com.moji.hmct com.hmct.clock.systemwidget
com.hisense.hiphone.appstore com.hmct.antivirus'

inkhome_status() {
  local installed disabled pkg
  installed=$(adb shell pm list packages --user 0) || return 1
  disabled=$(adb shell pm list packages -d --user 0) || return 1
  for pkg in $(printf '%s\n' "$inkhome_packages"); do
    if ! printf '%s\n' "$installed" | tr -d '\r' | grep -Fxq "package:$pkg"; then
      echo "未找到  $pkg"
    elif printf '%s\n' "$disabled" | tr -d '\r' | grep -Fxq "package:$pkg"; then
      echo "已停用  $pkg"
    else
      echo "已启用  $pkg"
    fi
  done
}

inkhome_package() {
  case "$1" in
    disable-user|enable) ;;
    *) echo '仅支持 disable-user 或 enable'; return 1 ;;
  esac
  case "$2" in
    ''|*[!a-zA-Z0-9._]*) echo '包名格式错误'; return 1 ;;
  esac
  if ! printf '%s\n' "$inkhome_packages" | tr ' ' '\n' | grep -Fxq -- "$2"; then
    echo '请指定上表中的单个包名'
    return 1
  fi
  adb shell pm "$1" --user 0 "$2" || return 1
  inkhome_status
}

inkhome_status
```

例如，确认不用系统问卷后，执行以下命令停用它。其他应用可替换为上表中对应的包名。

```bash
inkhome_package disable-user com.hmct.questionnaire
```

要恢复该应用，执行以下命令。只重新启用自己停用过的包，避免改变原有配置。

```bash
inkhome_package enable com.hmct.questionnaire
```

重新打开终端后需要先重新加载上面的函数。也可以直接运行 `adb shell pm enable --user 0 com.hmct.questionnaire` 恢复问卷组件。若系统拒绝操作，请保留该组件。

</details>

建议保留原厂桌面作为备用。不要批量停用系统设置、SystemUI、Launcher3、电话、输入法、水墨屏服务或系统更新组件。只想让图标消失时，优先使用墨简桌面的「隐藏应用」。智慧识屏可在「设置 → 智能辅助 → 智慧识屏」关闭，并检查无障碍服务开关。

## 从源码构建

准备 JDK 21、Android SDK Platform 35、Build Tools 35.0.0 和 adb。将 ANDROID_HOME 指向 SDK 根目录。构建脚本使用本机的 Android 调试签名，若还没有调试密钥，可先执行以下命令生成。

```sh
mkdir -p ~/.android
test -f ~/.android/debug.keystore || keytool -genkeypair -keystore ~/.android/debug.keystore -storepass android -keypass android -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Android Debug,O=Android,C=US"
bash build.sh
adb install -r out/InkHome.apk
```

安装后按 Home 键选择「墨简桌面」，也可以在系统的默认应用设置中切换。建议保留原厂桌面，方便切回。覆盖安装需要使用相同的签名密钥。
