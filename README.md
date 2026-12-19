<p align="center">
  <img src="app/src/main/assets/reference/assistant.png" width="100" alt="衣妆有度的智能造型助手小依" />
</p>

<h1 align="center">衣妆有度 · AggreBeauty</h1>

<p align="center">
  <strong>管理自己的衣橱，探索喜欢的穿搭，跟着教程学化妆。</strong>
</p>

<p align="center">
  从日常通勤到约会出行，结合已有衣物、化妆品和个人偏好，让每天的造型选择更简单。
</p>

<p align="center">
  <strong>4 类常用场景 · 6 种穿搭风格 · 15 套穿搭示意 · 3 种图文妆容</strong>
</p>

<p align="center">
  <img alt="版本 0.3.0" src="https://img.shields.io/badge/Version-0.3.0-866345?style=flat-square" />
  <img alt="Android 8.0 及以上" src="https://img.shields.io/badge/Android-8.0%2B-6E523A?style=flat-square&logo=android&logoColor=white" />
  <img alt="本地优先" src="https://img.shields.io/badge/Local--first-4D7257?style=flat-square" />
  <img alt="Kotlin 与 Jetpack Compose" src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7B667D?style=flat-square&logo=kotlin&logoColor=white" />
</p>

<p align="center">
  <a href="https://github.com/android-app-development-course/2026-Autumn-Aberdeen-10-ClothesGuider/releases/tag/v0.3.0-demo">下载 Android APK</a> ·
  <a href="#核心功能">核心功能</a> ·
  <a href="#快速上手">快速上手</a> ·
  <a href="#可选的-ai-服务">AI 服务</a> ·
  <a href="#项目资料">项目资料</a>
</p>

| 数字衣橱 | 穿搭预览 | 妆容学习 |
| :---: | :---: | :---: |
| <img src="docs/screenshots/readme/home.png" width="220" alt="首页与数字衣橱" /> | <img src="docs/screenshots/readme/outfit.png" width="220" alt="示例服装的搭配预览与单品切换" /> | <img src="docs/screenshots/readme/makeup.png" width="220" alt="妆教需求匹配与教程筛选" /> |

<p align="center"><sub>Android 模拟器实际运行界面，使用内置示例衣橱。</sub></p>

## 核心功能

### 👚 数字衣橱与化妆品库

把衣柜里的衣服和梳妆台上的用品收进手机，随时查找、整理和搭配。

- **随手录入**　拍照、相册选择或手动添加，图片可选。
- **分类管理**　覆盖上衣、下装、外套、鞋包、配饰、化妆品与化妆工具，支持搜索、筛选、编辑和删除。
- **照片辅助整理**　支持白色背景去除、颜色与标签的本机建议，所有信息均可手动修改。
- **个人化记录**　保存品牌、色号、用途和备注，图片与物品信息保留在本机。

### 🧥 场景穿搭与搭配预览

今天去上课、上班、约会还是拍照？选好场景和风格，就能从已有衣物出发探索搭配。

- **4 类常用场景**　日常通勤、约会、出片专场、日常出行。
- **6 种穿搭风格**　学院千金、美拉德、轻熟风、ins 风、法式慵懒、高知感。
- **搭配建议**　结合已录入的衣物与明确偏好，展示搭配理由、配色、可替换单品和缺口说明。
- **即时切换**　选择不同上装或下装，查看参考模特的全身组合，个人衣橱支持单品照片平铺。
- **收藏心仪搭配**　随时回看搭配记录，再利用已有物品尝试新组合。

<p align="center">
  <img src="docs/screenshots/readme/scenes.png" width="200" alt="场景与风格选择" />
  &nbsp;
  <img src="docs/screenshots/readme/editor.png" width="200" alt="单品图片录入与预览" />
</p>

<p align="center">
  <img src="docs/screenshots/readme/outfit-grid.jpg" width="680" alt="三件上装与五件下装组成的十五套示例搭配" />
</p>

<p align="center"><sub>内置 3 件上装 × 5 件下装，共 15 套合成搭配示意图，供配色与版型参考。</sub></p>

### 💄 妆容教程与护肤

提供清新自然妆、柔和约会妆、自然光影妆等图文课程，按步骤了解用品和动作，学习进度自动保存。

- **教程搜索**　根据妆教需求查找本地图文课程，并打开 B 站、抖音的相关教程搜索结果。
- **用品检查**　根据自己的化妆品库检查所需用品，优先提示能够替代的已有产品。
- **分步学习**　每一步提供目标、用品、动作示意和注意事项，支持恢复进度及随时询问小依。
- **肤质自测**　按额头、鼻翼、两颊和下巴记录感受，保留历史自测与已知不耐受成分提醒。

缺少化妆用品时，你可以自行选择下一步。

| 现在推荐 | 不需要 | 稍后推荐 |
| :--- | :--- | :--- |
| 先查看用品类别建议，再继续教程。 | 立即开始学习，本次相同缺口不再提示。 | 先学习，主动退出教程时仅提示一次。 |

### 🤖 小依智能顾问

可以随时向小依咨询穿搭与妆容问题。

> “今天去约会，想穿得温柔一点。”
>
> “只用已有的衣服，帮我搭一套。”
>
> “我想学清淡的日常妆，缺少眉笔怎么办？”

小依会结合当前物品库、场景与已确认偏好提供建议。支持对话记录、失败重试，以及将明确表达保存为个人偏好。

默认可使用有清楚标识的本地规则演示，配置服务端模型代理后可以请求在线 AI 建议。

### 🔖 个人档案、收藏与隐私

- **三种使用模式**　优先已有物品、全网灵感混搭、无痕隐私。无痕隐私模式的对话临时保留在本机运行期间。
- **个人偏好**　查看、修改或删除明确记录的风格与穿衣偏好。
- **可选个人资料**　身高体重、五官标签、素颜照片均按需填写。
- **学习与搭配沉淀**　收藏妆容和搭配、恢复教程进度、回看已有记录。
- **账号与访客体验**　支持本机账号服务与无需登录的访客入口，物品数据独立保存在当前设备。

## 快速上手

### Android 版（推荐）

直接前往 [v0.3.0-demo 发布页](https://github.com/android-app-development-course/2026-Autumn-Aberdeen-10-ClothesGuider/releases/tag/v0.3.0-demo) 下载 Debug APK，即可在兼容的 Android 手机上安装体验。

在 Android Studio 中打开项目根目录，配置 **JDK 17、Android SDK 36**，选择模拟器或已连接的 Android 手机，点击 **Run**。应用兼容 Android 8.0（API 26）及以上版本。

也可以通过终端构建并安装 Debug APK。

```bash
git clone https://github.com/android-app-development-course/2026-Autumn-Aberdeen-10-ClothesGuider.git
cd 2026-Autumn-Aberdeen-10-ClothesGuider
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n cn.yizhuang.app/.MainActivity
```

Windows 使用 `gradlew.bat assembleDebug`。已配置本项目模拟器的 macOS 开发环境可直接运行 `./scripts/preview-android.command`。

进入 App 后选择「先逛逛」，完成简单引导即可体验衣橱、穿搭、图文妆教和本地小依。真实模型和账号服务可按需连接。

### 网页版

网页版保留早期网页原型和本机账号功能。安装 Python 3.9 或以上版本，从项目根目录运行以下命令。

```bash
python3 scripts/run_web.py
```

Windows 也可双击 `start-web.cmd`。服务启动后在浏览器访问 `http://127.0.0.1:8877/` 即可注册或登录。网页与 Android 可以使用同一组账号，物品库分别保存在浏览器和手机本地。

## 可选的 AI 服务

本地演示模式无需网络或模型密钥。如果希望使用外部模型，可以在服务端配置支持 Chat Completions 协议的服务。

1. 参考 [服务端环境变量示例](backend/.env.example)，配置 `AI_BASE_URL`、`AI_API_KEY` 和 `AI_MODEL`。
2. 按[服务启动说明](docs/RUNNING.md#可替换的真实模型)运行 Python API。
3. 在 App「我的 → 账号与个人信息 → AI 服务与隐私」中填写代理服务地址并检查连接。

在线请求使用文字、物品摘要、已确认偏好和当前五官标签，个人照片和身体尺寸保留在本机。模型密钥由服务端管理。

## 当前版本

当前为 **0.3.0 Android 可体验版本**，包含本地衣橱、搭配建议、2D 搭配示意、图文教程、用品检查、肤质记录、收藏与偏好管理。

后续能力包括真实虚拟试衣、跨设备衣橱同步、完整照片识别、实时教程及商品数据。外部视频由相应平台提供，用品推荐目前以类别和替代建议为主。

近期验证涵盖 16 项 Android 单元测试、14 项服务端测试、Android Debug APK 构建、Lint 检查及模拟器核心页面操作，320 dp 窄屏控件布局测试通过。更多记录见 [验证详情](docs/verification-ui.md)。

## 项目资料

| 文档 | 内容 |
| --- | --- |
| [安装与构建](docs/RUNNING.md) | Android、模拟器、API 服务及运行方式 |
| [账号系统](docs/AUTH.md) | 网页与 Android 登录、访客使用与本机数据 |
| [第三阶段汇报](phase3/衣妆有度_第三阶段汇报.pptx) | 产品功能、测试记录和问题改进成果 |
| [素材来源](docs/ASSETS.md) | 示例衣物、合成搭配图及教程素材记录 |

<p align="center">
  <img src="app/src/main/assets/reference/assistant_head.png" width="64" alt="小依" />
</p>
<p align="center"><sub>AggreBeauty · 衣妆有度</sub></p>
