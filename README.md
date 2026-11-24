# 衣妆有度 · AggreBeauty

基于 `aggrebeauty_3d.html` 的原生 Android 演示版，采用 Kotlin、Jetpack Compose、Room 和本地 Python API。

网页版：双击根目录 `start-web.cmd`，在浏览器注册或登录后进入原网页。需要 Python 3.9+，运行期间保持服务窗口开启。具体见 [网页登录与运行说明](docs/AUTH.md)。

## 当前功能

- 首页、场景、穿搭、美肤、我的五个主页面，以及首次使用引导。
- 衣物与化妆品的图片录入、编辑、搜索、筛选和删除，支持本地持久化。
- 基于已有物品的演示搭配、收藏、可管理的明确偏好与对话记录。
- 妆容用品检查、三种缺口推荐选择、分步教程与学习进度恢复。
- 可配置的服务端模型代理；默认使用明确标注的本地规则演示。
- 本地 2D 穿搭预览，包含同一参考模特的 15 套全身搭配图，覆盖 3 件上装与 5 件裤装、半裙的全部组合。支持切换到单品平铺。

示例图用于参考配色和版型。Android 个人衣橱用本机单品照片做平铺预览。自动试穿、自动识别、云端衣橱同步、会员支付和实时排名尚未接入。

## 使用入口

- [Android 安装包](dist/aggrebeauty-demo-debug.apk)
- [安装、构建与 API 配置](docs/RUNNING.md)
- [原稿与旧版界面对照](docs/ui-comparison.html)
- [当前验证结果和限制](docs/verification-ui.md)
- [素材来源](docs/ASSETS.md)

当前代码入口为 `ui/YizhuangApp.kt` → `ui/studio/StudioApp.kt`。数据与图片操作通过 Repository 完成；数据库历史 schema 和迁移用于已有数据升级。

## 账号与登录

网页登录、锁定规则和浏览器内按账号保存衣橱见 [账号系统说明](docs/AUTH.md)。Android 版保持原有流程。
