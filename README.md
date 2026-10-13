# 衣妆有度 · Android

按 [AGENTS.md](AGENTS.md) 开发的 Kotlin 原生 Android 应用。当前增量覆盖开发顺序第 1、2 阶段，附带三个初始风格的文字浏览。

## 已实现

- Jetpack Compose / Material 3 主题、简体中文文案、深浅色、导航与返回。
- 首次引导：性别可选，默认“不透露”，在“我的”中可修改；无需注册、尺寸或素颜照片。
- 衣橱、化妆品与工具：12 个分类，新增、编辑、删除、按名称或标签搜索、按类别筛选。
- 名称、颜色、标签、备注；化妆品和工具另有用途、品牌、色号。
- Photo Picker 与系统相机；照片可选，取消选择仍可手动保存。无需广泛相册或相机权限。
- Room 持久化，DataStore 保存引导及性别。保存时将照片复制到应用私有目录，数据库仅保存文件引用。最大 20 MB，拒绝无效图片；保存失败保留表单，支持重新选图或移除照片重试。
- 加载、空数据、搜索无结果、读取失败重试、保存失败、未保存退出确认和删除确认。
- 知性、休闲、简约风格介绍、特征和适用场景。

当前没有连接在线 AI，没有示例物品自动写入用户库，没有网络权限。穿搭推荐、妆容学习、聊天与偏好、收藏、全量数据清理尚待后续阶段实现。风格参考照片尚未加入；当前不包含第三方图片或视频。

## 环境与启动

- JDK 17；Android Studio 可用于 SDK、模拟器、运行与调试，VS Code 可用于编辑。
- Android SDK Platform 36、Build Tools 36.0.0、Platform Tools。
- 手机或模拟器 Android 8.0 / API 26 及以上。优先用 API 35/36 ARM64 模拟器验证。
- Gradle Wrapper 8.13、AGP 8.13.2、Kotlin 2.2.21；依赖在 `app/build.gradle.kts` 集中声明。首次构建需联网下载 Maven 依赖。

在 Android Studio 打开此目录，设置 Gradle JDK 为 17，SDK Manager 安装上述组件，选择设备并运行 `app`。

在项目根目录创建不提交的 `local.properties`，例如：

```properties
sdk.dir=/Users/你的用户名/Library/Android/sdk
```

命令行：

```sh
export JAVA_HOME=/你的/JDK17/路径
./gradlew testDebugUnitTest lintDebug assembleDebug
./gradlew installDebug
```

APK：`app/build/outputs/apk/debug/app-debug.apk`。

本次工作环境使用项目内 `.android-sdk` 和 `.gradle-home` 隔离下载，均已忽略；已有的 Android SDK 未被覆盖。当前机器命令为：

```sh
JAVA_HOME=/opt/homebrew/opt/openjdk@17 GRADLE_USER_HOME="$PWD/.gradle-home" ./gradlew testDebugUnitTest lintDebug assembleDebug
```

另一台机器请设置自己的 SDK 路径；无需复制这些缓存目录。默认 `./gradlew` 会使用标准 Gradle 用户缓存重新下载依赖。

## 实际操作

1. 选择“不透露”或其他性别，点击“开始探索”。
2. 首页点击“添加物品”，录入名称、类别；可从相册选图或拍照，然后保存。
3. 在“我的物品”搜索名称/标签，切换衣橱或化妆品与工具，点击物品进行修改、移除照片或删除。
4. 关闭并重新启动 App，检查物品与照片是否仍可读取。
5. 在首页浏览风格详情；在“我的”修改性别。

## 验证

实际结果见 [docs/verification.md](docs/verification.md)。

- JVM 测试：稳定 ID、编辑保留身份、搜索/分类组合、输入校验与标签归一化、类别转换字段处理。
- 设备测试：数据库重开、源照片删除后私有副本保留、删除物品同时删除照片、坏图片回滚、无照片保存、路径越界防护。
- Compose 流程测试：首次引导 → 添加衣物 → 标签搜索 → 编辑 → 后台恢复/Activity 重建 → 添加化妆品 → 删除确认。

设备测试只应在专用模拟器或测试安装中运行。`InventoryFlowTest` 要求首次安装状态，且会录入测试数据。不要在承载真实个人物品的安装中清除数据以运行测试。

```sh
./gradlew connectedDebugAndroidTest
```

## 数据边界与后续开发

- `data/` 为模型、Room、DataStore、文件保存和 Repository；`ui/` 为页面与 ViewModel。
- 服饰和化妆用品共用 `inventory` 表，以稳定枚举类别区分；不以名称作为身份。后续服务可映射成独立衣物/化妆品摘要。
- Room schema 版本 1，schema JSON 随代码保留。当前无旧版本需要迁移；后续升级必须增加版本并提供迁移，禁止破坏性回退或静默清空。
- 图片存在 `files/inventory_images/`，只接受本应用生成的文件名。删除物品/移除照片会清理对应已保存副本；相机临时文件在保存或放弃编辑后清理。
- 本机优先，关闭系统备份；卸载会移除数据，当前尚无导出/恢复能力。
- 应用名称与用户文案集中在 `res/values/strings.xml`，主题在 `ui/Theme.kt`。
- 下一阶段：基于真实物品 ID 的本地演示搭配，再实现妆容用品匹配、教程与三种推荐选择的持久化状态机。
- 当前无需 `.env`。后续真实 AI 只经服务端/安全代理接入，并在服务端提供不含秘密的 `.env.example`；供应商密钥不可写入客户端。

依赖兼容性参考：[AGP 8.13 官方说明](https://developer.android.com/build/releases/agp-8-13-0-release-notes)、[Compose BOM](https://developer.android.com/develop/ui/compose/bom)、[Room](https://developer.android.com/jetpack/androidx/releases/room)。
