# 衣妆有度 · AggreBeauty

基于 `aggrebeauty_3d.html` 的原生 Android 演示版，采用 Kotlin、Jetpack Compose、Room 和本地 Python API。

## 当前功能

- 首页、场景、穿搭、美肤、我的五个主页面，以及首次使用引导。
- 衣物与化妆品的图片录入、编辑、搜索、筛选和删除，支持本地持久化。
- 基于已有物品的演示搭配、收藏、可管理的明确偏好与对话记录。
- 妆容用品检查、三种缺口推荐选择、分步教程与学习进度恢复。
- 可配置的服务端模型代理；默认使用明确标注的本地规则演示。
- 本地 360° 参考模特舞台，8 件独立空心衣物、15 套搭配和 4 种发型，支持拖动旋转及“只看衣物”。

三维服装是依据示例照片制作的参考造型，侧背面为推测建模，不表示精确尺码适配。个人新照片自动建模、自动识别、云账号、会员支付和实时排名尚未接入。

## 使用入口

- [Android 安装包](dist/aggrebeauty-demo-debug.apk)
- [安装、构建与 API 配置](docs/RUNNING.md)
- [原稿与实际界面对照](docs/ui-comparison.html)
- [当前验证结果和限制](docs/verification-ui.md)
- [素材来源](docs/ASSETS.md)
- [360° 数字人换装实现与验收](docs/3d-stage-plan.md)

当前代码入口为 `ui/YizhuangApp.kt` → `ui/studio/StudioApp.kt`。数据与图片操作通过 Repository 完成；数据库历史 schema 和迁移用于已有数据升级。
