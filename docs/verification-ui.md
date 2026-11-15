# AggreBeauty 演示版验证

日期：2026-11-15。交付范围依据 `aggrebeauty_3d.html`，用户已确认先交付可用演示版。人物区域按要求暂缓；原稿文件保留原样。

## 实际环境与执行方式

JDK 17.0.19、Gradle 8.13、AGP 8.13.2、Android SDK 36。设备为项目专用 Android 15 / API 35 ARM64 Pixel 5 模拟器。构建使用单 worker；设备测试集中运行，结束时自动关闭模拟器。

```sh
JAVA_HOME=/opt/homebrew/opt/openjdk@17 GRADLE_USER_HOME="$PWD/.gradle-home" ./gradlew testDebugUnitTest lintDebug assembleDebug assembleDebugAndroidTest --offline --console=plain --no-daemon --max-workers=1
cd backend
python3 -m unittest -v test_server.py
```

Gradle 离线环境缺少 UTP 主机测试调度器的部分 JAR，因此没有将 `connectedDebugAndroidTest` 标记为成功。实际设备验证改为安装同一批已编译 APK，再直接运行官方 AndroidJUnitRunner：

```sh
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w -r -e serviceUrl http://10.0.2.2:8877 cn.yizhuang.app.test/androidx.test.runner.AndroidJUnitRunner
```

## 当前证据

| 检查 | 结果 |
| --- | --- |
| Kotlin 编译与 Debug APK | BUILD SUCCESSFUL |
| JVM 规则测试 | 12/12，0 失败、0 跳过 |
| Android Lint | 0 错误、2 个 Composable 参数顺序建议；未使用 baseline 隐藏问题 |
| Python API 测试 | 6/6 通过 |
| 本机实际 HTTP | `/health`、`/v1/outfits`、`/v1/chat` 均返回 200，演示状态明确 |
| 素材校验 | 13 个在用素材的 SHA-256 与 manifest 一致 |
| Android 完整回归 | 清理后单批 14/14 通过，0 失败、0 跳过；含实际 HTTP 联调及教程完成/恢复/重新学习 |

## 验证覆盖

- 稳定物品 ID、同名物品、编辑保留创建时间、名称与标签搜索、类别筛选、化妆品字段。
- 引导不要求照片或尺寸；手动录入、修改、删除、Activity 重建、后台停留超过 5 秒。
- 旧 v1 数据库升级 v2 保留衣橱；对话、教程、偏好和收藏关闭重开数据库后保留。
- 原始照片移除后私有副本保留；删除记录清理私有照片；无效图片不写入记录。
- 本地白底抠图保留封闭白色衣物区域，生成的透明 PNG 能导入持久化，原图不变。
- 真实物品搭配、缺口说明、无效/重复/示例 ID 拒绝、明确偏好优先及删除后失效。
- 教程“现在推荐”“不需要”“稍后推荐”、AI 临时打开/后台不触发、主动退出仅展示一次、主导航退出、取消待推荐。
- 清新自然妆从第一步走到第五步并记录完成；重建 Activity 后返回详情，延后推荐展示一次；重新学习重置步骤、完成标记和缺口选择。
- 失败对话保留草稿，重试不重复插入、不消耗本机额度；无痕模式不调用已配置的不可达服务。
- Android 通过真实 HTTP 调用本机 API，携带测试衣橱上下文，明确返回演示状态。
- 通过五个主页面、护肤与对话实际截图检查布局。修复搜索键盘展开时浮动导航挡住物品卡片的问题；编辑关闭时清理输入焦点，并按键盘实际占用高度恢复导航，避免系统可见标记残留造成导航消失。

原始结果保存在 [构建日志](test-results/build.txt)、[构建与 APK 摘要](test-results/build-summary.json)、[后端测试](test-results/backend.txt) 和 [Android 回归输出](test-results/android-regression.txt)。以上均为删除旧代码后的最新结果，教程完成测试已合并到完整回归中。五个主页面截图已同步更新，见 [逐页对照](ui-comparison.html)。验证结束后已关闭模拟器与本轮启动的本机 API；无配置的本地演示仍可独立使用。

## 代码与文档清理

移除旧首页/风格详情、旧物品列表、旧全屏编辑页、旧个人页及其三项导航；删除无人调用的图片占位组件、机器人备用绘制、旧深色主题分支、分类回传逻辑、68 条旧资源文案、2 条未引用文案及 3 项无用依赖。当前统一物品库复用经过测试的名称/标签/类别筛选规则。

删除旧阶段验收文档、重复实施清单、旧界面截图与分批测试记录；README 仅描述当前功能。保留仍在用的引导、共用数据层、数据库 v1 schema 和升级迁移。原始设计稿、演讲展示和商业计划书保留。

验证后保留最新安装包 `dist/aggrebeauty-demo-debug.apk` 及 SHA-256，再清理构建目录、Gradle 派生缓存、浏览器临时记录、测试临时输出和 Python 缓存。SDK、AVD 数据、Wrapper 及离线依赖包保留；清理明细见构建与 APK 摘要。

## 视觉与交付边界

按原稿使用暖木色背景、玻璃模糊、三列物品卡、五项浮动导航、轮转卡片、五官表单、折叠菜单和助手抽屉。机器人由原稿 CSS 渲染，导航矢量来自原稿 SVG；附加功能放在已有入口展开后，减少默认页面布局差异。原稿第 804 行未定义变量阻断初始化，对照截图在临时副本中修复该遗留行，不修改用户原文件。

原稿的桌面手机外框不嵌套到 Android 屏幕内；系统状态栏、键盘与字体使用 Android 实际渲染。因此不将跨系统截图描述为逐像素完全相同。人物区域、实时排名、真实支付、云账号和真实供应商模型效果不属于已验证能力；演示版已如实标注。未验证真实手机、API 26、所有厂商相机和存储耗尽场景。

安装和服务配置见 [RUNNING.md](RUNNING.md)。
