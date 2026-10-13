# 验证记录

日期：2026-10-12。范围：开发顺序第 1、2 阶段，附初始风格文字浏览。

## 环境与自动检查

JDK 17，Gradle 8.13，Android SDK 36，Android 35 / API 35 ARM64 专用 Pixel 5 模拟器。主机内存 8 GB，构建限制为 2 个 worker；Gradle 堆 1536 MB、Kotlin 编译器堆 768 MB。SDK、AVD 与构建缓存隔离在项目忽略目录中。模拟器关闭动画；首次启动时无关 Digital Wellbeing 组件出现无响应，已在此专用模拟器停用该组件。

实际运行：

```sh
JAVA_HOME=/opt/homebrew/opt/openjdk@17 GRADLE_USER_HOME="$PWD/.gradle-home" ./gradlew testDebugUnitTest lintDebug assembleDebug connectedDebugAndroidTest --console=plain --no-daemon
```

最终结果：**BUILD SUCCESSFUL**。

| 检查 | 实际结果 |
| --- | --- |
| Kotlin 编译、Debug APK 构建 | 通过，APK 位于 `app/build/outputs/apk/debug/app-debug.apk` |
| JVM 单元测试 | 4/4 通过，0 失败、0 跳过 |
| Android 设备测试 | 4/4 通过，0 失败、0 跳过 |
| Android Lint | 0 错误，12 个依赖新版本提示；保留已验证的兼容版本，未隐藏提示 |
| Gradle 分发包、Wrapper | 对照官方 SHA-256 校验通过；分发包校验值写入 Wrapper 配置 |

报告：`app/build/reports/tests/testDebugUnitTest/`、`app/build/reports/androidTests/connected/debug/`、`app/build/reports/lint-results-debug.html`。报告及 APK 为构建产物，未作为源码提交。

## 自动验证覆盖

- 同名物品的 ID 不冲突，编辑保留 ID 与创建时间。
- 名称/标签搜索与类别、衣橱/化妆品筛选正确组合；空白查询不误筛。
- 空名称、过长输入校验；标签去空格、去重；改为服饰类别后清除化妆品专属字段。
- 真实 Room 数据库关闭并重新打开后，记录保持一致。
- 删除源照片后，私有副本仍存在；删除物品同时删除私有照片。
- 无效照片不写入物品、不留下导入文件；无照片仍可保存化妆品与用途。
- 文件引用拒绝路径穿越与外部 URI。
- 完整界面流程：不透露性别 → 首页 → 添加衣物 → 标签搜索 → 修改名称 → Activity 重建 → 添加化妆品及用途 → 自动切换到化妆品库 → 确认删除。
- 编辑中停到后台超过 5 秒，再恢复，仍保留编辑路由及已输入名称，之后可继续保存。回归验证了外部相机/选图期间个人资料流重启导致导航重建的问题。

## 补充实际操作

通过 ADB 与界面层次读取在同一专用模拟器操作，未使用真实个人照片：

- 系统 Photo Picker 能打开；取消后仍可编辑。
- 系统相机能打开；停留后取消，仍回到编辑页。实际拍摄并确认后可以保存；替换后仅保留一份私有照片，相机临时目录为空。
- 从系统相册选择一张本应用自有截图作为临时测试照片，保存物品；确认数据库只关联应用私有图片文件。
- 删除相册源文件，强制停止并重新启动应用；进入物品详情，照片仍正常显示。
- 将屏幕调到约 320dp 宽度并展开软键盘，输入框与保存按钮可见，照片按钮换行/表单滚动正常。
- 关闭模拟器 Wi-Fi 与移动数据，强制停止、重启应用后，已保存的物品和实际拍照副本仍可查看；检查后恢复网络。
- 浅色背景下状态栏文字对比度已检查并修复。

截图：[首次引导](screenshots/onboarding.png)、[删除源图并重启后的照片](screenshots/photo-after-restart.png)、[320dp 软键盘](screenshots/narrow-keyboard.png)。照片截图中的 `PhotoCheck` 是手动测试物品，图片使用应用自身截图，不是预置衣橱数据或风格参考素材。

测试安装中的临时记录与照片在本轮结束时清除，不会随 APK 自动导入。

## 未验证或后续范围

- 尚未连接真实安卓手机；API 26 等其他系统版本未运行，只执行了 minSdk 26 的 Lint 兼容性检查。
- 当前使用系统选图与外部相机，不申请广泛照片权限或本应用相机权限；无权限申请弹窗可供拒绝。已检查取消路径，未覆盖所有厂商相机、图片格式、存储满和系统强杀时刻。
- 当前版本无网络权限、无在线 AI。已验证断网后的本地物品读取；真实网络异常、超时、限流尚待接入服务后验证。
- 穿搭推荐、妆容学习、缺失用品三种选择、聊天与偏好、收藏、全量数据清理尚未实现，不在本轮通过范围。
