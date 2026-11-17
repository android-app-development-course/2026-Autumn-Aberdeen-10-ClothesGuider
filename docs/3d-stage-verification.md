# 参考模特与空心衣物验收

此页记录已归档的三维舞台。当前 Android 验证见 [演示版验证](verification-ui.md)。

日期：2026-11-18。交付为 Kotlin / Compose + Filament 1.66.0 本地演示：参考图近似人偶、八件独立空心衣壳、十五套上下装组合、四种发型。左右拖动连续旋转；换衣保留角度，纵向手势滚动页面。新增“只看衣物 / 显示模特”，隐藏模特后仍可旋转当前衣物。旧 v1 模型已移出 APK。

## 实际验证

| 检查 | 结果与证据 |
| --- | --- |
| JVM | 16 项通过，零失败 |
| Android 回归 | 独立 Mannequin_V2_QA / API35 ARM64；18 项中 17 通过、1 跳过、零失败；[完整日志](test-results/stage-android.txt) |
| 跳过项 | 未提供 serviceUrl 的真实 AI 代理调用；本轮未启动代理，不声称验证了真实模型服务 |
| 离线 | 飞行模式开启、WiFi 关闭，本地流程与三维功能可用 |
| 实际渲染 | 15 套 × 四方向共 60 张设备截图；[上装一](screenshots/stage/top-1.html)、[上装二](screenshots/stage/top-2.html)、[上装三](screenshots/stage/top-3.html)；[实际选择与角度回执](screenshots/stage/stage-qa/presented.csv) |
| 空心结构 | 读取八个实际导出的 GLB，检查 UV 缝焊接、单连通主壳、每边两面与欧拉示性数；上衣四开口、裤装三开口、裙装两开口；[数据](test-results/stage-hollow-shells.json) |
| 内壁与身体间距 | 射线测得主壳壁厚约 1.7–2.6mm；全部主壳三角面中心位于碰撞人体外；[数据](test-results/stage-fit.json)。这不等于任意两三角形之间零相交的数学证明；结合全部 60 张 Blender 方向图和设备截图检查 |
| 完整人体 | 已准备的八件衣壳不使用身体分区隐藏；只移除被新封闭人偶脚替代的旧脚网格 |
| 交互与恢复 | 换衣、横向拖动、纵向滚动、前后台、导航返回、Activity 重建；“只看衣物”切换后 IDs 与角度不变，重建后状态恢复；[截图](screenshots/stage/stage-flow/clothes-only.png) |
| 四发型与异常 | 实际几何切换、失败重试、无三维模型的个人物品显示基础打底与明确提示 |
| 首次显示 | 材质编译完成并通过中央 GPU 像素回读后结束加载；三次强制停止后的冷启动无需旋转即可显示；[记录](test-results/stage-cold-start.json)、[最后一次](screenshots/stage/cold-3.png) |
| 空闲开销 | 静止后停止绘制与帧回调；设备测试确认提交帧数不再增长 |
| 构建与 Lint | Debug 成功；Lint 0 错误、15 警告（13 项版本提示、2 项既有 Compose 参数顺序提示）；[日志](test-results/build.txt) |

完整回归包含衣物和化妆品 CRUD、图片持久化、教程缺口三种选择与进度恢复、对话失败重试、迁移和五页导航。测试仅使用独立 QA 安装与数据。原始 clothes/ 八张 JPG 和 aggrebeauty_3d.html 的哈希保持不变，APK 内八张参考服装图与源资产逐字节一致。

初次冷启动检查中的旧脚本使用固定点击坐标，误点首页后报未就绪；修正为读取导航控件实际位置后，三次均通过。没有以该误报宣称模型失败，也没有隐藏实际测试结果。

## 资产与性能

运行 GLB 8,360,844 字节（约 7.97 MiB）；默认发型下每套可见 80,772–90,744 个三角面；确切 GLB 哈希与节点归属见 [几何检查](test-results/stage-geometry.json)。人体、衣物共享旋转根节点，底座固定。独立人偶不含衣物；八个独立衣物 GLB 不含人体或头发。

Apple M3 主机 OpenGL ES 3.0 转译、2 核、2560 MiB 模拟器上，合成连续旋转约 31.6 次渲染提交/秒；[原始数据](screenshots/stage/stage-qa/performance.json)。这是模拟器提交速率，不是物理手机 GPU 呈现帧率或跨设备保证。

[最终 Debug APK](../dist/aggrebeauty-demo-debug.apk) 为 53,645,347 字节（约 51.16 MiB），进入“穿搭”即可体验，无需 API；[独立人偶与八件衣物 ZIP](../dist/aggrebeauty-stage-models-v2.zip)。最终包在设备测试后仅更新 NOTICE 来源说明，运行代码与模型相同；已校验最终 ZIP 内模型和来源说明。完整 SHA-256 见 [摘要](test-results/build-summary.json)。

本轮模拟器已关闭且独立 QA AVD 已移除；原有 Yizhuang_API35 AVD 及数据保留。预览浏览器、临时服务和本项目 Gradle 守护进程均已关闭。

## 当前边界

- 人偶按单张正面图制作近似造型，侧背面是推定；脸部、发型与面料偏风格化，不是照片级复刻。
- 衣物为静态裁形与有限碰撞松弛，未实现实时布料物理、真实尺码适配、动作动画或个人身体重建。
- 新上传照片自动建模与供应商服务尚未接入；个人物品仍可录入和参与建议，舞台明确提示暂无模型，不伪造生成状态。
- 仅验证模拟器，未验证真实手机、API26 低端 GPU 和所有厂商驱动。

[可编辑建模脚本与素材记录](../tools/stage-model/README.md) 包含 CC0 来源、两张 image_gen 位图的编辑/生成模式、输出路径和完整提示词。三维几何由 Blender 脚本生成，image_gen 仅用于面部与发丝纹理。
