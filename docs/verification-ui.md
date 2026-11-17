# AggreBeauty 演示版验证

最近更新：2026-11-18。当前交付包含参考模特 v2、八件独立空心衣物、十五套组合、四种发型、360° 拖动与“只看衣物”。完整模型检查、设备证据和限制见 [三维验收](3d-stage-verification.md)。

本轮实际执行：16 项 JVM 测试通过；API35 ARM64 独立模拟器运行 AndroidJUnitRunner，18 项中 17 项通过、1 项真实 API 调用因未配置服务地址跳过，零失败。Debug APK 构建成功，Lint 0 错误、15 警告（13 项依赖版本提示、2 项已有 Compose 参数顺序建议）。

安卓回归覆盖衣物与化妆品 CRUD、图片持久化、教程三种缺口选择、进度恢复、聊天失败重试、迁移与五页导航；三维测试读取实际 GLB，记录 15 套 × 4 方向截图与渲染回执，检查旋转、换衣、静止停止绘制、生命周期恢复和衣物独立显示。设备测试直接安装主 APK 与测试 APK 后运行官方 Runner，没有将 `connectedDebugAndroidTest` 标记为成功。

构建与运行记录：[构建日志](test-results/build.txt)、[安卓回归](test-results/stage-android.txt)、[摘要与 APK 校验值](test-results/build-summary.json)。当前页面截图见 [首页](screenshots/stage/ui-reference/home.png)、[场景](screenshots/stage/ui-reference/scenes.png)、[穿搭](screenshots/stage/ui-reference/outfit.png)。

原始 `clothes/` 八张 JPG 与 `aggrebeauty_3d.html` 未改动；示例图片及原始页面的来源映射见 [素材说明](ASSETS.md)。旧示例图和 v1 人物模型已移出运行资源。

当前为固定站姿的风格化参考预览，非照片级复刻、尺码预测或实时布料模拟；背面和侧面根据正面参考推定。个人新照片自动建模、自动识别、云账号、支付与实时排名尚未接入。真实手机、API26 与所有厂商驱动尚未验证。本轮没有启动真实 AI 代理，也不将此前 API 联调结果描述为本轮执行。

安装、预览与服务配置见 [RUNNING.md](RUNNING.md)。
