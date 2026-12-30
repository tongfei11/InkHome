# 墨简桌面 · InkHome

为 Android 墨水屏手机设计的轻量桌面。主屏只放时间、天气和常用应用，左右滑动整页切换。

**当前版本 0018** · Android 9（API 28）及以上。已在 Facenote F1（HLTE202N，Android 9）实测。海信 A5 尚未实测，欢迎反馈具体型号和固件版本。

## 使用

| 操作 | 功能 |
| --- | --- |
| 从主屏向左滑 | 查看全部应用，向右滑返回上一页 |
| 长按应用图标 | 添加到主屏、取消固定、查看应用信息或选择刷新模式 |
| 长按时间 | 批量选择主屏应用，最多 9 个，自动居中、靠底排列 |
| 点时间或天气 | 打开系统时钟或选择天气城市 |
| 点底部圆点 | 搜索应用名称或包名，也可恢复隐藏的应用 |

首次使用默认固定系统设置。全应用列表按系统名称顺序显示，安装、更新、停用或卸载应用后自动刷新。部分应用提供额外的长按快捷操作。

## 设备差异

逐应用刷新模式依赖海信固件的 EPD 接口，支持清晰、均衡、流畅和极速。无法直接设置时，桌面会尝试打开海信的应用显示模式页面。其他固件可能没有该入口。时钟快捷入口也依赖系统时钟包名。

## 权限和数据

- 天气默认显示合肥，可手动切换城市。桌面不申请定位权限，使用所选城市的经纬度向 [Open-Meteo](https://open-meteo.com/) 请求天气，缓存一小时。离线城市数据整理自[和风天气城市列表](https://github.com/qwd/LocationList)。
- 通知角标可选。在系统「通知使用权」中开启墨简桌面。系统会授予读取通知的能力，桌面仅在内存中记录需要显示黑点的应用包名，不保存或上传通知内容。海信手机可能还需在「自启动管理」中允许后台自启动。
- 卸载第三方应用时调用系统确认页。隐藏应用只改变桌面显示。

## 从源码构建

准备 JDK 21、Android SDK Platform 35、Build Tools 35.0.0 和 adb。将 ANDROID_HOME 指向 SDK 根目录。构建脚本使用本机的 Android 调试签名，若还没有调试密钥，可先执行以下命令生成。

```sh
mkdir -p ~/.android
test -f ~/.android/debug.keystore || keytool -genkeypair -keystore ~/.android/debug.keystore -storepass android -keypass android -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Android Debug,O=Android,C=US"
bash build.sh
adb install -r out/InkHome.apk
```

安装后按 Home 键选择「墨简桌面」，也可以在系统的默认应用设置中切换。建议保留原厂桌面，方便切回。覆盖安装需要使用相同的签名密钥。
