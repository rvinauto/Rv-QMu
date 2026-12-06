# QQ 音乐金币任务助手 Android V1.1

## 已实现
- 根据用户截图建立菜鸟集运（15 秒）、唯品会（5 秒）、阿里巴巴（截图显示 4 天后开放）任务模板
- 尝试启动设备上已安装的目标 App
- 打开后启动浏览计时器
- 计时结束提示用户返回金币中心核验
- N 轮计数、用户确认完成、执行历史本地保存

## 安全与准确性边界
本版本不自动下载/安装第三方 App，不模拟真实浏览，不自动点击金币领取，不伪造任务完成，也不绕过活动限制。Android 不允许普通应用静默安装其他应用；安装需用户从官方渠道确认。计时结束不代表活动已认可任务完成。

包名可能因应用版本、地区或渠道变化而不同；若目标 App 无法打开，请在 MainActivity.kt 的 defaultTasks 中按设备实际安装包名调整。阿里巴巴任务的截图描述为“四天后打开”，此模板不擅自推断具体启动时间。

## 构建 APK
1. 电脑安装 Android Studio 和 Android SDK 35。
2. 解压 ZIP，用 Android Studio 打开项目根目录。
3. 等待 Gradle Sync。
4. Build > Build Bundle(s) / APK(s) > Build APK(s)。
5. APK 通常位于 `app/build/outputs/apk/debug/app-debug.apk`。

构建环境：JDK 17、Gradle 8.9、Android SDK 35；最低支持 Android 8.0（API 26）。本源码包未包含 Gradle Wrapper，本地命令行构建请先安装 Gradle 8.9，再运行 `gradle :app:assembleDebug`。


## 仅用 Android 手机构建 APK（GitHub Actions）
本项目附带 `.github/workflows/android-build.yml`，可在 GitHub 云端构建，无需在手机安装完整 Android SDK。

1. 在手机浏览器打开 GitHub 并登录/注册账号。
2. 创建一个新仓库（Repository），例如 `QQMusicGoldTaskHelper`，选择 Public 或 Private 均可。
3. 解压本 ZIP。使用手机文件管理器或 ZIP 工具进入解压目录。
4. 在 GitHub 仓库网页选择 Add file → Upload files，把项目内所有文件和文件夹上传到仓库根目录。务必包含 `.github/workflows/android-build.yml`（隐藏目录可能需要在文件管理器中显示隐藏文件）。
5. 提交到 `main` 分支。
6. 打开仓库的 Actions 标签页，选择 `Build Android APK` 工作流，点击 Run workflow；若 push 已自动触发，可直接打开最新运行记录。
7. 等待任务完成（绿色勾），打开该次运行页面底部 Artifacts，下载 `QQMusicGoldTaskHelper-debug-apk`。
8. 解压下载的 artifact，找到 `app-debug.apk`，点击安装。若 Android 提示限制，按系统提示允许浏览器/文件管理器“安装未知应用”。同时提供 `app-debug.apk.sha256` 校验文件。

本仓库地址：https://github.com/rvinauto/Rv-QMu 。上传到 `main` 后自动构建，也可以在 [Actions](https://github.com/rvinauto/Rv-QMu/actions/workflows/android-build.yml) 手动运行。工作流会执行 APK 编译、Android Lint 和 APK 签名验证，构建产物保留 7 天。

注意：
- 这是 Debug APK，仅用于个人测试；首次安装时 Android 可能显示安全提示。
- 云端每次使用临时 Debug 签名；后续版本可能无法直接覆盖安装，需卸载旧版（会清除本地记录），或另行配置固定签名。
- 如果 GitHub 上传网页未显示隐藏的 `.github` 文件夹，需用支持显示隐藏文件的 ZIP/文件管理器重新确认上传，或在 GitHub 网页手动创建 workflow 文件。
- 云端构建只负责编译，不会自动连接金币中心。真实任务识别/自动化仍需后续开发和实际页面验证。
