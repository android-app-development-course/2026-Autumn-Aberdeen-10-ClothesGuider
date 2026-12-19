# 安装、运行与服务配置

## 快速预览现有安装包

在项目终端执行 `./scripts/preview-android.command`，或在 Finder 中双击该文件。脚本会打开项目已有的 `Yizhuang_API35` 模拟器，等待系统启动，安装交付 APK（本地有更新的 Debug 构建时优先使用），并打开应用。账号服务需要 Python 3.9+，脚本会复用或启动本机服务并设置 ADB 转发。重复运行会复用同一个模拟器，安装时保留应用数据。

模拟器窗口保持打开供你操作；看完后关闭该窗口即可。只检查工具是否齐全可运行 `./scripts/preview-android.command --check`，不会启动模拟器。

## Android

当前工程：Kotlin + Jetpack Compose + Material 3，Gradle 8.13、AGP 8.13.2、JDK 17、compileSdk / targetSdk 36，最低 Android 8.0（API 26）。首版只交付原生 Android。

本机 JDK 17：`/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home`。VS Code 工作区 `.vscode/settings.json` 已为 Gradle 导入指定该路径及项目缓存。换机器时调整该文件中的本机路径。Java 语言服务本身可使用扩展自带 JDK；**Gradle JVM 使用 JDK 17**。Android Studio 的 Gradle JDK 也选择 17。

项目 SDK 位于忽略目录 `.android-sdk`，由不提交的 `local.properties` 指定。新环境用 Android Studio 安装 Android SDK Platform 36、Build Tools 36.0.0、Platform Tools；需要模拟器时再安装系统镜像并创建 AVD。

```sh
JAVA_HOME=/opt/homebrew/opt/openjdk@17 GRADLE_USER_HOME="$PWD/.gradle-home" ./gradlew testDebugUnitTest lintDebug assembleDebug --console=plain --no-daemon --max-workers=1
```

本轮交付的 Debug APK 保存在 `dist/aggrebeauty-demo-debug.apk`，校验值在同目录的 `.sha256` 文件。重新构建会生成 `app/build/outputs/apk/debug/app-debug.apk`。连接手机并开启 USB 调试后安装交付包：

```sh
adb install -r dist/aggrebeauty-demo-debug.apk
adb shell am start -n cn.yizhuang.app/.MainActivity
```

首次可以登录、注册或选择「先逛逛」，再完成性别引导。升级前的衣橱保存在访客入口。示例图与真实衣橱分开；点击“我的物品”或“＋”录入自己的衣物和化妆品。没有照片、尺寸、网络或账号也能使用本地核心功能。

在底部进入「穿搭」，使用上下装选择器切换组合。示例衣橱包含 15 张内置模特图，打开「只看衣物」可查看两件原始单品照片。切换到「我的物品」时使用本机照片平铺。

## 本地 API

Python 3.9 或更新版本，无第三方依赖：

```sh
cd backend
python3 -m unittest -v test_server.py
python3 server.py
```

默认只监听 `127.0.0.1:8877`，不公开发布。`GET /health` 返回服务状态；`POST /v1/outfits` 接收真实物品摘要与已确认偏好，返回经过物品 ID 验证的搭配；`POST /v1/chat` 接收同样上下文、文字和稳定 `request_id`。无模型配置时明确返回 `demo: true`。服务端不保存物品、照片、尺寸、完整对话或密钥日志；重试结果只在进程内短暂缓存。

Android 模拟器访问宿主机使用 `http://10.0.2.2:8877`。真机 USB 调试可使用：

```sh
adb reverse tcp:8877 tcp:8877
```

然后在 App「我的 → 账号与个人信息 → AI 服务与隐私」输入 `http://127.0.0.1:8877`，检查连接并保存。本机 HTTP 只在 Debug 包的指定本机域名放行；远程服务必须使用 HTTPS。模拟器在同一入口填写 `http://10.0.2.2:8877`。

## Android 账号服务

App 的注册、登录、会话恢复与退出共用上述 Python API 的 `/v1/auth/*` 接口。昵称须为 1–24 字，账号为 3–32 位英文字母、数字或下划线，密码为 8–64 位。同账号连续输错 5 次锁定 60 秒，会话有效期为 30 天。

账号数据库默认保存于 `backend/.runtime/accounts.sqlite3`，可通过 `AUTH_DB` 指定位置。密码使用带随机盐的 PBKDF2-HMAC-SHA256 散列，服务端只保存会话令牌摘要。登录后的会话保存在 Android 私有 DataStore，每个账号有独立的本地物品库和图片。远程部署时需配置 HTTPS 与持久数据库。

运行 `python3 -m unittest discover -s backend -v` 验证账号及 AI 服务。访客入口可离线体验核心功能。

## 可替换的真实模型

复制 `backend/.env.example` 为 `backend/.env`，仅在服务器填写支持 Chat Completions 协议的服务地址、模型标识与密钥：

- `AI_BASE_URL`：服务 API 根路径，通常以 `/v1` 结束。
- `AI_API_KEY`：模型供应商密钥，仅服务端使用。
- `AI_MODEL`：该服务可用的模型标识。
- `PORT`：本机 API 端口，默认 8877。

启动前加载配置：

```sh
cd backend
set -a
source .env
set +a
python3 server.py
```

三项 `AI_*` 全部填写后才启用在线模型；App 中仍需设置代理服务地址。请求包含当前用户物品摘要、已确认偏好、场景与风格，照片和身体尺寸不会发送。无痕模式只执行本地演示，不调用配置的在线服务，也不持久化本次对话。

模型失败、限流、超时或无效结果会作为可重试错误返回，不静默伪装成功。客户端保留失败输入与消息 ID。当前没有真实模型凭证，因此交付验证只覆盖本地规则、HTTP 服务与错误处理测试，不能宣称已验证某个供应商的真实效果。

## 集中设备验证

先启动本地 API，再连接专用模拟器运行：

```sh
JAVA_HOME=/opt/homebrew/opt/openjdk@17 GRADLE_USER_HOME="$PWD/.gradle-home" ./gradlew connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.serviceUrl=http://10.0.2.2:8877 --console=plain --no-daemon --max-workers=1
```

**界面测试会清空专用测试安装的数据**，不要在含个人数据的手机运行。数据库持久化测试使用独立临时数据库。未提供 `serviceUrl` 时网络集成测试跳过，不会冒充通过。

使用完模拟器后 `adb -s emulator-5554 emu kill` 关闭，避免持续占用与发热。单元测试、Lint、APK 构建和服务端测试不需要启动模拟器。

若离线环境缺少 Gradle 的 UTP 主机调度器依赖，测试 APK 编译完成后可直接执行同一批 AndroidJUnitRunner 测试：

```sh
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w -r -e serviceUrl http://10.0.2.2:8877 cn.yizhuang.app.test/androidx.test.runner.AndroidJUnitRunner
```

输出必须出现 `OK (... tests)` 才表示本批测试全部通过；命令退出码本身不能作为通过依据。页面截图由 `StudioScreenshotsTest` 保存到测试安装的外部私有文件目录，可用 ADB 取回。

偏好、收藏、数据管理和服务设置收在「我的 → 账号与个人信息」内。默认不配置服务地址也可使用本地演示。正常体验无需运行设备测试。

当前界面文案集中在 `data/StudioCopy.kt`，引导和通用错误文案在 `res/values/strings.xml`。主题颜色与通用组件集中在 `ui/studio/StudioComponents.kt`。实际页面截图见 [项目介绍](../README.md)。

Android SDK、原有 AVD 配置、Gradle Wrapper 和离线依赖包已保留；构建缓存可在无需继续开发时清理。数据库 v1 schema 与 v1→v2 迁移仍用于已有数据升级，属于当前维护代码。

## 外部能力边界

内置 15 套正面全身 2D 示例搭配在手机本地运行，无需 API。进入“穿搭”后可切换上装和下装，查看组合示意图或单品平铺。个人衣橱使用本机照片进行平铺预览。自动照片识别、全网商品、教程实时排名和会员支付尚未接入。外部教程为可打开的平台搜索，内置教程为原创图文。

素材来源及历史原稿见 [素材记录](ASSETS.md)；无损提取文件与 SHA-256 见 `app/src/main/assets/reference/manifest.json`。
