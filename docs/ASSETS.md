# 素材来源

- 应用图标 `ic_app.xml`：本项目原创衣物轮廓矢量图，无外部图片。
- 界面功能图标：AndroidX Compose Material Icons，Apache License 2.0，通过 Maven 依赖引用。
- 引导、操作文案与演示教程：本项目原创。
- 用户照片：用户主动选择/拍摄，仅保存在本机，不作为共享素材。
- `app/src/main/assets/reference/asset_00.jpg`：从用户提供的 `aggrebeauty_3d.html` 无损提取的室内背景。人物及旧示例卡片图片不再打包，原始素材仍保留在 HTML 中。
- `app/src/main/assets/reference/clothes/*.jpg`：2026-11-17 按用户要求，从根目录 `clothes/` 逐字节复制的 8 张单品图，供首页示例和穿搭轮转共用。名称、分类与详情描述依据图片中可见的颜色、版型和装饰更新；不推断品牌、价格或未经确认的材质。示例不会自动加入用户衣橱。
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

## 360° 舞台资产（2026-11-18）

`models/studio_avatar_v2.glb`：按用户提供的陈列人偶正面参考制作的近似成人模特、八件独立空心衣壳、四种发型和基础打底。人体拓扑与成年形态来自 MakeHuman v1.3.0 的 CC0 图形数据；衣服、头发和配饰几何由本项目 Blender 脚本生成。八张服装正面参考和原 HTML 未改动，缺失侧背面为设计推定。旧 v1 模型已移出运行资源。

脸部彩绘与发丝位图由内置 image_gen 生成，分别使用编辑与生成模式；不是三维重建服务。完整提示词、输出路径、来源与哈希见 [模型资产说明](../tools/stage-model/README.md)。用户提供的人偶参考保存在 `tools/stage-model/references/mannequin-reference.png`，不作为其他用户的公开素材。

独立人偶与八件 GLB 交付到 `dist/stage-models/`；运行清单 `models/stage-manifest.json` 使用稳定物品 ID。应用包含 NOTICE 与 Filament Apache 2.0 许可。Filament / gltfio / utils 统一固定 1.66.0，兼容 Kotlin 2.2.21。
