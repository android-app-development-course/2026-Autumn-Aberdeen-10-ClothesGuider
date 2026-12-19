# 素材来源

- 应用图标 `ic_app.xml`：本项目原创衣物轮廓矢量图，无外部图片。
- 界面功能图标：AndroidX Compose Material Icons，Apache License 2.0，通过 Maven 依赖引用。
- 引导、操作文案与演示教程：本项目原创。
- 用户照片：用户主动选择/拍摄，仅保存在本机，不作为共享素材。
- `app/src/main/assets/reference/asset_00.jpg`：从用户提供的 [早期网页原型](https://github.com/android-app-development-course/2026-Autumn-Aberdeen-10-ClothesGuider/blob/v0.3.0-demo/phase1/aggrebeauty_3d.html) 无损提取的室内背景。
- `app/src/main/assets/reference/clothes/*.jpg`：2026-11-17 按用户要求，从原 `clothes/` 目录逐字节复制的 8 张单品图，供首页示例和穿搭轮转共用。当前文件已与原始图像逐一核对 SHA-256，原始文件名见下表。名称、分类与详情描述依据图片中可见的颜色、版型和装饰更新。示例不会自动加入用户衣橱。
- `assistant.png`、`assistant_head.png`：将同一 HTML 的 CSS 机器人在透明背景上渲染导出，保留原稿光影。不是人物模型或在线生成结果。
- `ic_studio_*.xml`：原稿底部五个 SVG 图标转为 Android VectorDrawable，保留原路径与描边。
- `StudioTutorial.kt` 动作图解：本项目原创 Canvas 图，未使用第三方视频或假播放控件。
- 来源与 SHA-256 清单：`app/src/main/assets/reference/manifest.json`。未另外下载参考摄影、商品图片或视频。

| 原始文件（`clothes/`） | 当前名称 | 分类 | 打包文件（`reference/clothes/`） |
| --- | --- | --- | --- |
| `406a7def666da0b27a2ff72e19942f7e.jpg` | 燕麦色斜肩针织衫 | 上装 | `oatmeal-asymmetric-top.jpg` |
| `bff676ebc7d50529837d00e9d91894a6.jpg` | 奶黄领带针织开衫 | 上装 | `yellow-tie-cardigan.jpg` |
| `ff9d8a24d74befc5e93ca131f6de1c0c.jpg` | 黑色条纹拼领上衣 | 上装 | `black-striped-collar-top.jpg` |
| `2cbb2e1af94b6dd8b6635065d5f080cf.jpg` | 米白高腰阔腿裤 | 裤装 | `ivory-wide-leg-trousers.jpg` |
| `6b6e7f5d5e8a0704aa4f414fc3d8ee6b.jpg` | 浅蓝蕾丝飘带牛仔裤 | 裤装 | `light-blue-lace-jeans.jpg` |
| `14d1e26ec6aed0870b4087d313ea099a.jpg` | 棕色不规则下摆半裙 | 半裙 | `brown-asymmetric-skirt.jpg` |
| `403da4803bd79d783efe8b4780f0ef9f.jpg` | 深棕格纹层叠短裙 | 半裙 | `brown-plaid-ruffle-skirt.jpg` |
| `6b0aa6a55907ce04dd306013e8bb91b2.jpg` | 深灰百褶长裙 | 半裙 | `charcoal-pleated-skirt.jpg` |

## 2D 穿搭演示图

应用将 15 张 WebP 资源打包在 `app/src/main/assets/stage/`。文件名由上装和下装的稳定 ID 组成，例如 `sample-oatmeal-top--sample-ivory-trousers.webp`。素材由内置 imagegen 生成，人物外观参考本轮用户提供的全身照，衣物款式参考上表的单品图。应用在本机按组合加载图片。个人衣橱用用户自己的照片做平铺预览。

生成提示词与各组合参考素材见 [生成记录](stage-image-prompts.md)。示意图仅供搭配参考。模特参考原照未打包，素材未另行发布。

## 旧版 360° 舞台资产

旧版 v2 GLB、制作脚本、清单、许可及原始服装文件可在 [v0.3.0-demo 历史源码](https://github.com/android-app-development-course/2026-Autumn-Aberdeen-10-ClothesGuider/tree/v0.3.0-demo) 查阅。本机旧版独立人偶和衣物导出仅保留压缩包 `dist/archive/aggrebeauty-stage-models-v2.zip`。
