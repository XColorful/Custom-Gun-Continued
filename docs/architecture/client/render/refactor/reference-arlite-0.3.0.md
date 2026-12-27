# 外部参照：TaCZ-AR-lite 0.3.0（1.20.1）

> **定位**：本文只登记 AR Lite 的机制、它与 CGC 重构方案的重合度、1660S 批次里「无收益」的原因，以及视频 / 评论中各项技术对 1.20.1 / 26.2 / 26.4 的可行性。**它不是 CGC 的实现方案**；CGC 路线仍以 [重构方案](./Home.md) 的 B1 为准（B2 已否决并回退）。
>
> 来源：本地检出 `D:\Github\TaCZ-AR-lite`（release `cfda240`，0.3.0 beta）与 `D:\Github\TaCZ-AR-lite-benchmarks`；对比批次见 [26.12.42 报告](../benchmark/26.12.42/测试数据计算报告.md)。日期：2026-12-27。

## 为什么只能当参照

|事实|后果|
|---|---|
|只有 Forge 1.20.1 实现（依赖 TaCZ 1.2.x；要求 GL 4.0 索引间接绘制 + 16 KiB UBO）|没有 26.2 / 26.4 版本；26.2+ 的延迟提交与 renderpearl 抽象下无法照搬|
|不依赖 compute / SSBO / 持久映射 / DSA / 多重间接绘制|比完整版 AR 1.0.16（GL 4.6 + compute）门槛低，但仍是裸 GL 路径|
|MIT；设计参考 AR 1.0.16 的 1.20.1 分支|机制可直接从源码确认；性能结论只取本项目批次与它自己的复测数据|
|以 `BedrockPart.compile` / `BedrockModel.render` 为拦截点，只服务 TaCZ 模型|CGC 是独立重写，模型遍历与渲染器都是自己的，不能直接挂它的 mixin|

## 一、它做什么（源码结论）

一句话：**把 TaCZ 每帧 CPU 逐顶点变换换成「首次烘焙局部空间网格 + 每部件 128 B 姿态块 + 顶点着色器刚性变换」**，再用 **GL 4.0 索引间接绘制**提交；0.3.0 额外把世界实体阶段相邻且同网格 / 同材质的枪合并成一次实例化绘制。它是 [外部参照：AR 1.0.16](./reference-ar-1.0.16.md) 里 B1 那一半的轻量实现，去掉了计算着色器与全量顶点流。

```mermaid
flowchart LR
  A["TaCZ BedrockModel.render 根节点"] --> B["GunPipeline.begin\n检查 context / RenderType / BufferSource"]
  B --> C["拦截 BedrockPart.compile\n只记部件 + 姿态，不写顶点"]
  C --> D["Mesh.bake 首次烘焙\n局部空间顶点(36 B)+骨骼号+索引+20 B 命令"]
  D --> E["每帧写 128 B/部件\npose + normal + overlay + light 到 16 KiB 姿态块"]
  E --> F{"第一人称 or 世界实体阶段"}
  F -->|第一人称| G["单根节点 glDrawElementsIndirect\n（即时，不顺延）"]
  F -->|世界实体| H["同网格/同材质/同可见集合的连续根节点\n合并为 gl_InstanceID 实例"]
  H --> I["实体阶段结束 / 满批 / 投影变化时统一提交"]
```

|#|机制|源码证据|
|---|---|---|
|1|**拦截范围**：仅 `BedrockGunModel` / `BedrockAttachmentModel` 的 `BedrockModel.render` 根节点；第一人称、第三人称右手、掉落物、固定展示；alpha=1、`NEW_ENTITY`/QUADS、`entity_cutout` / `tacz_gun_entity_cutout`、`BufferSource` 且 `BufferBuilder.building()` 且当前批次为空|`ModelMixin`、`GunPipeline.begin`|
|2|**只记姿态不写顶点**：取消 `BedrockPart.compile`，把部件、姿态、光照、覆盖层、`UnshadedVertexConsumer` 状态记进 `Batch`（最多 128 部件）|`PartMixin`、`Batch.add`|
|3|**首次烘焙网格**：用单位姿态调 `cube.compile`，顶点 9 float = 位置 3 + UV 2 + 法线 3 + 骨骼号 1（36 B）；按部件记录起止顶点与局部包围盒；超过 65 536 顶点用 32 位索引；单根节点上限 262 144 顶点|`Mesh.bake`、`Mesh.upload`、`VisibleIndices`|
|4|**退化面剔除**：烘焙时对四个顶点按实际两个三角形分别算叉积，两个面积都为 0 才丢弃；不碰背面剔除、不读纹理透明度、不做遮挡|`FaceCull.degenerate`|
|5|**每帧姿态块**：每部件 128 B（std140 `mat4 + mat3 + ivec4` 的 overlay/light）；16 KiB = 128 部件；`Batch.writeAt` 写进共享块|`Batch`、`DrawList`|
|6|**顶点着色器刚性变换**：`#version 150`，`bone[i].pose * Position`、法线矩阵、`minecraft_mix_light`、`texelFetch` 光照 / 覆盖层、`ModelViewMat` 与雾；片元着色器直接复用 `rendertype_entity_cutout`|`gun.vsh`、`LiteRenderer.setUniforms`|
|7|**每根节点间接绘制**：20 B 命令（indexCount / instanceCount / firstIndex / baseVertex / reserved=0）；绑定自己的 VAO / EBO / `GL_DRAW_INDIRECT_BUFFER` 后 `glDrawElementsIndirect`|`Mesh.draw`、`LiteRenderer.flushPending`|
|8|**骨骼视锥剔除**：每帧用投影×模型视图×部件姿态检查 6 个齐次裁剪平面；整盒在同一平面外才剔除，相交 / 非法 / 接近浮点误差时保留；可见集合变化才重写索引缓冲，否则只更新命令|`Mesh.visible`、`PartBounds.outside`、`VisibleIndices`|
|9|**整把枪离屏**：`visible()` 返回空时不写姿态、不入队、不绘制；重新入镜复用原网格|`LiteRenderer.draw`|
|10|**0.3.0 跨枪合批**：只在世界实体阶段，收集普通裁切材质的枪；连续且 mesh / RenderType / 可见集合 / 部件数都相同的根节点合并为一条实例化命令；第一人称、带镜、委托、粒子窗口、模板 / 裁剪测试保持即时（仍走 Lite 的网格 + 间接绘制，只是不顺延）|`ModelMixin` 的 `defer` 条件、`DrawList.append`、`LiteRenderer.draw`|
|11|**资源上限**：32 MiB 几何 + 256 个根节点；满载时淘汰 ≥250 ms 未用的网格；放不下的模型 250 ms 内回退 TaCZ 且不重试烘焙|`LiteRenderer.mesh`|
|12|**回退 TaCZ**：光影包生效、非标准缓冲（含 Oculus 全缓冲源 / Embeddium `SodiumBufferBuilder` 的精确类检查）、半透明、非白色顶点色、自定义 Cube 类、GUI / 未知状态、单根 >128 部件或估算 >262 144 顶点、GL 能力 / 布局不符、首次间接绘制出错；运行期异常暂停到资源重载|`LiteRenderer.register / ready / draw / flushPending`、`GunPipeline.begin`|

### 它和 TaCZ 原路径的分工

- **第一人称**：仍走 TaCZ 的根节点入口，模板窗口、手臂、粒子窗口、委托都保持原顺序；Lite 只替换「根节点下普通部件的顶点生成 + 绘制」。第一人称**不参与跨枪合批**（`defer` 只在 `!context.firstPerson()` 时成立），每个根节点即时 flush 一次。
- **世界实体**：只有 `source == entitySource`（`LevelRenderer` 实体阶段）、无模板 / 裁剪、同一 framebuffer 时才顺延到阶段末尾；带镜、附加弹匣委托、粒子窗口、非 `BedrockGunModel` 自动回退即时。
- **完整版 AR 同装**：`register` 发现 `acceleratedrendering` 已加载直接停用；`taczarlite.disabled` / `disableBatching` / `disableCulling` 是调试开关。

## 二、与 CGC 重构方案的重合度

|#|AR Lite 机制|CGC 对应|重合度|
|---|---|---|---|
|1|模型空间网格缓存 + 每实例姿态矩阵|B1-a 静态烘焙 / B1-b 第一人称分块|**B1**：前提相同（CGC 更进一步：每帧零顶点重生成）|
|2|每部件 128 B 姿态 UBO，换弹只更新姿态|B1-b 脏子树分块重烘|**同一目标，不同切法**：CGC 只重烘脏块，AR Lite 全量更新姿态块；CGC 实测残留已是 draw / 模板 / delegate，不需要再引入姿态 UBO|
|3|顶点着色器按骨骼刚性变换|CGC 烘焙网格 + `ModelViewMat`（也是 GPU 顶点着色器变换）|**等价**；AR Lite 多一次每顶点 UBO 查表，CGC 把实例矩阵放在 uniform|
|4|退化面剔除（AK −32.4% 顶点 / VK78 −60.8% / M392 −5.1%）|无|**D 的低价值子项**：只减 GPU 顶点，不减 draw；CGC 当前 draw 主导，低优先|
|5|按骨骼视锥剔除、整枪离屏零提交|D 的剔除项|**D**：不减少 draw 数（整枪级原版实体视锥已处理），CGC 评估收益低|
|6|世界实体阶段相邻同款实例化合批|B2（已否决并回退）/ C|**B2 / C**：AR Lite 的边界是「连续同网格、同材质、同可见集合」，与 B2「同纹理合批」同一限制；CGC 已按「实际游玩中同款重复展示罕见」否决 B2|
|7|逐部件光照 / 覆盖层随姿态更新|B1-c 光照解耦（B1-c-B 原地改写 uv2）|**重合**：验证 CGC「光照与几何分离」的方向|
|8|间接绘制 / 无多重间接 / 无 compute|无（CGC 用原版 draw）|**不重合**：间接绘制只是提交形式，不消除顶点成本；CGC 26.2+ 也没有裸 GL 接口|
|9|光影 / 半透明回退 TaCZ|CGC 光影双路径（烘焙 / 退回即时）|**不重合**：AR Lite 直接放弃光影收益；CGC 的目标包含开光影|

**结论**：AR Lite ≈ **B1 的轻量实现 + 少量 D + 可选 C**。它证明「只做网格复用 + 姿态更新就能把单枪从 ~0.84 ms 降到 0.19 ms 量级」与 CGC 的 4.42× 单枪收益一致；它没有提供 B1 之外的量级收益。

## 三、1660S 批次：AR Lite 生效结果与 CGC 的差距（不是老设备原理）

### 数据

[26.12.42 报告](../benchmark/26.12.42/测试数据计算报告.md)：GTX 1660 SUPER / i5-9400F / 1080p165；六端都不开光影包，每端 5 次（第 5 次严格保证第 1、2 步间隔 >1 分钟；`cgc3` 另有第 6 次，`cgc3 (4)` 缺第 1 步）。`cgc1` / `tacz1` / `tacz3` 含 Oculus 1.8.0 + Embeddium 0.3.31；`cgc3` / `tacz5` 无 Oculus、无 Embeddium（纯净渲染器）；`tacz4` 无 Oculus、仍有 Embeddium。

|端|第一人称 ak47|单枪渲染增量（配对中位）|结论|
|---|---:|---:|---|
|CGC 26.12.42（含 Oculus+Embeddium）|1060.2 ± 14.3 FPS|0.1895 ms（均值 0.1913）|比 TaCZ 成本 4.53×（均值 4.42×）|
|**CGC 26.12.42（纯净渲染器）**|**1055.3 ± 25.7 FPS**（n=6）|**0.1970 ms**（均值 0.1984，n=5）|**4.35×（均值 4.26×）；与含模组端一致（0.4σ / 0.8σ）；仍领先 AR Lite 纯净端**|
|TaCZ 1.2.0|627.3 ± 15.0 FPS|0.8576 ms（均值 0.8459）|基线（含 Oculus）|
|TaCZ + AR Lite（含 Oculus）|638.2 ± 50.9 FPS（含 728.3 离群）|0.8623 ms|**0.99×，未激活**|
|TaCZ + AR Lite（无 Oculus）|672.1 ± 36.7 FPS（含 736.7 离群）|0.7686 ms|**1.12×，去掉 Oculus 的持枪开销，AR Lite 未激活**|
|**TaCZ + AR Lite（纯净渲染器）**|**991.6 ± 2.6 FPS**（989–995）|**0.2531 ms**（均值 0.2483）|**3.39×（均值 3.41×），AR Lite 生效；CGC 仍快 6.9%、单枪成本低 23.0%、1% low 高 26.3%**|

- 纯净端相对 TaCZ：持枪 +364.3 FPS（53.4σ，1.58×），单枪渲染帧时间 −70.7%，1% low +48.5 FPS（1.15×）。
- 纯净端相对 CGC（含模组）：持枪 −68.6 FPS（CGC +6.9%，10.5σ），单枪增量 0.2483 vs 0.1913 ms（CGC 低 23.0%，5.6σ），1% low 381.6 vs 482.0（CGC 高 26.3%，1.26×）。
- **同环境（都无 Oculus / Embeddium）**：CGC 纯净 1055.3 ± 25.7 FPS vs AR Lite 纯净 991.6 ± 2.6 FPS（CGC +63.7 FPS，+6.4%，6.0σ）；单枪增量 0.1984 vs 0.2483 ms（CGC 低 20.1%，4.4σ，成本比 1.25×）；1% low 401.6 vs 381.6（CGC +5.2%，4.1σ）。空手 / 切换槽位 / 清空三步骤同环境差异基本在噪声内（切换槽位 CGC 纯净 +16 FPS ≈ 2.0σ 的小波动）。**「AR Lite 比 CGC 好」不成立**；AR Lite 唯一占优的是跨次均值稳定性（CV 0.27% vs CGC 纯净 2.43% / CGC 含模组 1.35%）。
- CGC 纯净端与含模组端平均性能一致（1055.3 vs 1060.2 FPS、0.1984 vs 0.1913 ms）；1% low 绝对值 401.6 vs 482.0 是因为 `cgc3` 整套步骤的 1% low 都更低（空手 429.6 vs 537.7、切换槽位 452.9 vs 565.2、清空 463.1 vs 605.4），属 vanilla 渲染器与 Embeddium/Oculus 环境差异，不是 CGC 持枪路径变差。

### 生效与未生效的原因

1. **纯净端 `tacz5` 生效**：五份日志（`debug (1..5).log`，本次未入库；时间戳与 `tacz5 (1..5).txt` 对应）mod 列表都是 `[minecraft, tacz, mixinextras, forge, simplebedrockmodel, tacz_ar_lite]`，五份都出现 `TaCZ-AR-lite active: GL 4.0 indexed indirect, 29 parts in first draw`。GTX 1660 SUPER（Turing，驱动 621.47）是 GL 4.6 设备，满足 AR Lite 的 GL 4.0 索引间接 + 16 KiB UBO 要求；「旧显卡 / Mac 待实机验证」只是作者未实测，不是老设备原理问题（真正被挡的是 GL < 4.0 设备与 FCL 等 GLES 环境；macOS 需 GL 4.1 核心上下文，实验性）。
2. **Embeddium 门槛（除纯净端外的四端都有，`tacz4` 的单一门槛）**：Embeddium 0.3.31 的 `fast_delegate.BufferSourceMixin` 用 `@ModifyReturnValue(getBuffer)` 在返回时把 `BufferBuilder` 换成 `SodiumBufferBuilder`（`implements VertexConsumer`，不是 `BufferBuilder` 子类）；AR Lite 的 `GunPipeline.begin` 要求 `out.getClass() == BufferBuilder.class`，`tacz4` 因此被静默拒绝（上一轮五份无 Oculus 日志确认无任何 `active` 输出，且确认 `BufferSourceMixin` 混入 `MultiBufferSource$BufferSource`）。
3. **Oculus 门槛（`tacz1` / `tacz3`）**：Oculus 的 batched entity rendering 在关卡渲染期间把 `RenderBuffers.bufferSource()` 换成 `FullyBufferedMultiBufferSource`；AR Lite 的 `GunPipeline.begin` 还要求 `source.getClass() == MultiBufferSource.BufferSource.class`（精确类比较），先于 `out` 检查拒绝所有根节点。
4. **被拒绝时没有任何日志**：`LiteRenderer.ready()` 只看光影包是否启用，不打印 `inactive`；`active` 只在首次成功间接绘制时打印，因此「装了插件、日志无报错、性能等于 TaCZ」正是被静默拒绝的表现。要测 AR Lite 必须使用既无 Oculus 也无 Embeddium / Sodium 快速委托的纯净渲染器。
5. **与宣传口径的差异**：AR Lite 自己的 833.8 → 1034.2 FPS 是 RTX 4070 Laptop、隐藏窗口 1024×640、无 Oculus / Embeddium；本批纯净端 1660S、1080p 全屏、完整客户端循环测得 991.6 FPS，量级一致但不可直接换算。

### 为什么 AR Lite 同环境仍比 CGC 慢 0.050 ms

- **AR Lite 的更重逐部件 CPU 工作**：AR Lite 保留 TaCZ 整棵部件树递归，每帧逐部件计算变换、写 128 B 姿态块（AK-47 29 部件 ≈ 3.7 KB）、逐部件写 3×3 法线矩阵、逐部件做 6 平面视锥判断、逐部件比较 mesh 缓存；每次 flush 还要保存 / 恢复 7 个 GL 绑定并上传姿态块。CGC 的静态块不再逐部件算姿态 / 法线 / 包围盒，法线在烘焙时存模型空间、着色器按姿态求一次逆转置，也不做逐部件剔除；代价是 CGC 分块 draw 次数更多，但本场景 draw 不是瓶颈。
- **AR Lite 的收益**：每根节点 1 条 `glDrawElementsIndirect`、网格首次烘焙后顶点永不变；退化面剔除使 AK-47 顶点 11856 → 8016（−32.4%）。本场景 GPU 不是瓶颈，剔除只花烘焙期 CPU；换弹 / 检视等动画帧 AR Lite 也不重烘几何（只更新姿态块），这是 CGC 分块重烘的对标点，但本轮只测静止持枪，未能体现。
- **其余 CGC 提升点见 [26.12.42 报告第 4 节](../benchmark/26.12.42/测试数据计算报告.md)**：同环境复测已完成（见下条）；其次评估换弹段的姿态块方案是否比脏子树重烘更平、以及低优先的烘焙期退化面剔除；不建议引入逐部件视锥剔除或改为姿态块单 draw（当前净结果更慢）；AR Lite 的跨次 CV 0.27% 对 CGC 纯净 2.43% 只作观察项，n=5–6 不足以判定原因。
- **同环境复测已补齐**：`cgc3`（仅 `cgccpackloader` + `customgun`，无 cgccshader / Embeddium / Oculus）与 `tacz5` 同为纯净渲染器。CGC 纯净端 1055.3 FPS / 0.1984 ms，与含模组端一致，并仍领先 AR Lite 纯净端 6.4% / 单枪成本 20.1% / 1% low 5.2%；此前「CGC 带模组导致领先被低估」的猜测不成立（均值层面无拖累），1% low 的差距在含模组对比中主要来自环境。

### 第 1、2 步间隔与离群点

n=30 下间隔与持枪帧数 Pearson −0.041 / Spearman −0.100，与单枪增量 +0.064 / +0.096；AR Lite 纯净端 5 次间隔 18.3–76.5 s，持枪始终 989–995 FPS（无离群点）；第 5 次严格 >1 min 间隔未带来一致收益；离群点仍是 `tacz3 (4)`（33.5 s）与 `tacz4 (3)`（51.8 s）。`cgc3` 单端 +0.94 由第 5 次（67.5 s、1103 FPS）单点驱动，第 6 次（32.2 s）回落到 1034.9，不可外推。详见 [26.12.42 报告第 5 节](../benchmark/26.12.42/测试数据计算报告.md)。

## 四、视频与评论逐条对照

|说法 / 技术|核实|对 CGC|
|---|---|---|
|旧显卡也能试试；macOS 实验性；GL 4.0 接口限制；旧显卡 / Mac 待实测|README + `LiteRenderer.register`：GL 4.0 索引间接 + 16 KiB UBO；Mac 需 4.1 核心上下文；仅在 Windows 用 LWJGL 限制验证|CGC 1.20.1 沿用原版 GL 能力要求，无此门槛；26.2+ 无裸 GL 实现|
|间接绘制 / 每个合格根节点绘制一次；换弹只更新姿态 / 光照|源码属实：网格静态，每部件 128 B 姿态块，每根节点一条间接命令|收益来自**不重算顶点**，不是间接绘制本身；CGC B1 已经每帧零顶点生成|
|整把枪离屏提交量归零；骨骼视锥剔除|`Mesh.visible` + `PartBounds.outside`；可见集合变化才重写索引|CGC D 方案已评估：不减 draw，第一人称 / 展示几乎全可见，收益低|
|世界实体阶段同款合批：64→16 次、每批 4 把 AK|`DrawList` + `gl_InstanceID`；仅连续同网格 / 同材质 / 同可见集合；STRESS 自测相对关闭合批 −21.6%|与 CGC B2 同一收益边界（同款重复），B2 已否决；且第一人称不参与，本批场景本就不受益|
|「+一个间接绘制就够了，计算着色器纯滚木」|部分成立：TaCZ 的主要成本是 CPU 逐顶点变换；但「间接绘制」单独并不消除它，前提是网格缓存 + 姿态更新|CGC 已用 B1 消掉顶点生成；再上间接绘制 / compute 都没有可消除的成本，反而增加固定开销与兼容面|
|计算着色器少量实体负优化、GL 4.6 拦 Mac / 老卡|与 [AR 1.0.16 参照](./reference-ar-1.0.16.md) 的 0.15–0.2 ms/帧固定税一致|CGC 不做 compute；26.2+ 的提交模型也不允许裸 compute 插入|
|1660S 1080p 虚空 AK 1017 FPS，「真不每帧重算应更高」|`26.11.35.1-9` CGC 1017.7 FPS；本批 CGC 1060.2 FPS（增量 0.1913 ms），AR Lite 纯净端 991.6 FPS（增量 0.2483 ms）|CGC 仍快 6.9%、单枪成本低 23.0%、1% low 高 26.3%；AR Lite 仅跨次 CV 更低|
|AR 在 1660S 跑不出优化（完整版）|`26.11.35.1` / `-4` 已记录完整 AR 固定成本；本批未重测完整 AR|与 AR Lite 无直接关系；完整 AR 的 compute / GL 4.6 门槛见原参照文档|
|纯净渲染器端的 AR Lite|`tacz5` 五份日志无 Oculus / Embeddium，均出现 `active: 29 parts`；991.6 FPS 对 TaCZ 提升 3.41×；同环境 CGC 纯净端 1055.3 FPS / 0.1984 ms|同环境 CGC 仍领先 6.4% / 单枪成本 20.1% / 1% low 5.2%；AR Lite 仅跨次 CV 更低|
|「不敢动瞄具，瞄准镜事故高发」/ 全屏后处理|AR Lite 对带镜、模板、委托、粒子窗口保留即时绘制（不参与跨枪合批），未识别的状态回退 TaCZ|CGC 瞄具已重写；26.4 的 Compat Shader 专门补 Iris GL / Vulkan 管线模板状态，新渲染路径不能绕过（见下节）|
|生存放一堆箱子能吃到合批，PVP 同款枪收益有限，不必刻意放大|与 CGC B2 否决理由一致|维持 B2 否决；不顺带重开|

## 五、1.20.1 / 26.2 / 26.4 可行性

### 技术逐项

|技术|1.20.1|26.2|26.4|对 CGC 的建议|
|---|---|---|---|---|
|模型空间网格缓存 + 每实例 / 每部件姿态|✅ 已落地（B1-a / B1-b）|✅ 已落地（`BakedDrawSink` 常驻 `GpuBuffer` + 外部 draw）|✅ 已落地（同上，`PreparedRenderType.pipelineProvider` 按阶段选管线）|不新增；AR Lite 核心已被 B1 覆盖|
|每部件 128 B 姿态 UBO 替代脏子树重烘|⚠️ 可行但不必要；B1-b 已证明残留不在顶点|⚠️ 需派生管线 + 新 UBO / 属性，收益未证明|⚠️ 同左，且需处理 OIT / Vulkan / Iris program 映射|不采纳（除非后续第一人称脏块烘焙成为实测大头）|
|烘焙期退化面剔除|✅ 纯烘焙期 CPU，可在 `BakedMesh` 里做|✅ 同左|✅ 同左|低优先可选；不影响路线，与 compat 无关|
|骨骼级视锥剔除 / 可见索引集合|⚠️ 可做，但减 GPU 顶点不减 draw，且可见集合变化要重写索引；CGC 判定低价值|❌ 外部 draw 走原版顺序索引缓冲，要自定义索引需扩 `StagedVertexBuffer` mixin|❌ 同左，且与 Vulkan / OIT 阶段交互|不采纳|
|GL 4.0 索引间接绘制|⚠️ 可加（GL 4.0），但 draw 数不变，状态恢复 / 光影回退复杂，收益≈0|❌ 无直接 GL；提交走 `SubmitNodeCollector` / command encoder|❌ renderpearl GL / Vulkan 双后端，裸 GL 不可移植|不采纳；1.20.1 维持 `drawWithShader`，26.2+ 维持外部 draw|
|相邻同款跨枪实例化合批|⚠️ 条件可行；AR Lite 自测相对关闭合批 −21.6%，但只在世界实体、连续同款|❌ 需自定义实例化管线 / 顶点属性；原版无实例化接口|❌ 同左，且 26.4 有 `pipelineProvider` OIT 阶段与 Iris Vulkan 模板状态|不采纳；与已否决的 B2 同一收益边界|
|计算着色器全量顶点变换|❌ 固定税 0.15–0.2 ms + GL 4.6，与 B1 冲突|❌ 不适用|❌ 不适用|不采纳|
|光照 / 覆盖层与几何分离|✅ 已落地（B1-c-B 原地改 uv2）|✅ 已落地（CPU 副本 + `CommandEncoder#writeToBuffer`）|✅ 已落地（同 26.2）|保持；这是两边共同方向|

### 26.4 与 CGC Compat Shader 的影响

26.4 的烘焙后端的现状（[b1a 实施记录](./b1a-static-bake.md) 26.2 节、26.4 工作区源码）：`BakedDrawSink` 把常驻 `GpuBuffer` 作为 `RenderTypeFeatureRenderer$Group` 的外部 draw 追加，`PreparedRenderType` 用 `pipelineProvider` 选管线（只替换非 OIT 阶段，OIT 阶段沿用原管线）；无光影用从调用方 `RenderType` 派生的 `cgc_baked_entity`（`toBuilder`），开光影用原 `RenderType` 管线并在绘制期把姿态压入模型视图栈供 `iris_NormalMat`。这与 AR Lite 的「静态网格 + 每实例姿态」目标等价，**不需要 AR Lite 的裸 GL / 间接绘制**。

CGC Compat Shader（`CGC-Compat-Shader-iris-26.4neoforge`）里与渲染路径相关的改动：

|Compatibility 改动|影响 / 对新路径的约束|
|---|---|
|`IrisCompatMixin.cgcc$assignRenderPipelines`：把 CGC 的 solid 色、激光束管线派给 Iris program；`registerRenderPipelines` 是注入点|任何新增自定义管线要么从调用方 `RenderType` 的管线 `toBuilder()` 派生（Iris 的 `PipelineMixin#toBuilder` 会拷 program 映射），要么显式 `IrisPipelines.assignPipeline`；否则开光影后找不到 program 或进错 pass。AR Lite 风格的自定义着色器管线必须先满足这条|
|`IrisCompatMixin` 的 `isUsingRenderPack` / `isRenderShadow` / `isHandPoseStackWorldSpace` / `isTranslucentHandPass`|`isUsingRenderPack` 决定烘焙走无光影派生管线还是光影原管线；`isRenderShadow` 用于挡阴影 pass 里的火焰 / 抛壳；`isHandPoseStackWorldSpace` / `isTranslucentHandPass` 处理 Iris 手部 pass 的基底与两遍渲染。AR Lite 式世界实体合批若接入，必须同样跳过阴影 pass、保持手部两遍过滤|
|`IrisGlPipelineStencilMixin`、`IrisVulkanPipelineStencilMixin`、`IrisVulkanFragmentLibraryStencilMixin`、`IrisVulkanRenderPassStencilMixin`：把源管线 `DepthStencilState.stencilTest` 补进 Iris 自己的 GL / Vulkan 管线，并保留 render pass 的模板 load/store|26.4 起 Iris 用自己的 GL / Vulkan 管线绘制被光影替换的几何；任何新 draw / 管线都必须把模板状态留在 `DepthStencilState` 里并经过这些路径。**裸 GL 的间接绘制 / 自建 command 会绕过它们，开光影后瞄具目镜 / 准心模板失效，Vulkan 后端更直接不可用**|
|`IrisCenterDepthSamplerViewMixin`、`IrisRenderFramebufferDepthViewMixin`：把 combined depth-stencil 采样视图收窄为 DEPTH aspect|只影响深度采样，不影响 draw 提交；但新增 pass / 自定义目标若接触主深度纹理，必须保持 depth / stencil aspect 正确（主目标开模板后是 combined 格式）|
|`PreparedRenderType.pipelineProvider`（26.4 原版 + `BakedDrawSink` 适配）|烘焙管线只替换非 OIT 阶段；任何替换管线的新路径都要保留 `base.pipelineProvider().apply(stage)` 给 OIT 阶段，否则改进透明（OIT）下画错|
|`RenderTypeFeatureRenderer` / `StagedVertexBuffer` 的外部 draw mixin|CGC 已对这两个原版类做 mixin（b1a 记录：与其它模组对同类 mixin 有冲突风险）。AR Lite 的实例化 / 自定义索引 / 间接绘制若继续扩这条 mixin 面，兼容与维护成本按量级上升|

**结论**：CGC Compat Shader 的 26.4 改动**不会**影响现有的 B1 烘焙路径（它们正是为当前路径与瞄具模板服务的）；只要不引入绕过 renderpearl / `RenderType` 管线 / `DepthStencilState` 的裸 GL 路径，AR Lite 的技术没有必须接入的项。若只做「烘焙期退化面剔除」，它发生在 CPU 烘焙阶段，与所有兼容 mixin 无交互。

## 六、结论

1. AR Lite 0.3.0 是 **B1 的轻量独立实现**：静态网格 + 128 B 姿态块 + 每根节点间接绘制 + 可选相邻同款实例化；它把完整 AR 的 GL 4.6 / compute 门槛降到 GL 4.0，但不覆盖光影（直接回退 TaCZ）。
2. 对 CGC 而言，它**没有提供 B1 之外的新增收益**：核心（模型空间网格、每实例矩阵、光照解耦）已被 B1-a / B1-b / B1-c 覆盖；它的 D（骨骼剔除、退化面）与 C（跨枪合批）分别落在 CGC 已判定低价值 / 已否决（B2）的区域。
3. 1660S 纯净端（无 Oculus / Embeddium）AR Lite 已生效：持枪 991.6 ± 2.6 FPS、单枪增量 0.2483 ms（对 TaCZ 3.41×）；**同环境** CGC 纯净端 1055.3 ± 25.7 FPS（n=6）/ 0.1984 ms（n=5 配对）/ 1% low 401.6，仍领先 AR Lite 6.4%（6.0σ）、单枪成本低 20.1%（4.4σ）、1% low 高 5.2%（4.1σ）；AR Lite 仅跨次均值稳定性（CV 0.27% vs CGC 纯净 2.43%）占优。CGC 含模组端 1060.2 / 0.1913 ms 与纯净端一致。含 Oculus / Embeddium 的端因全缓冲源 `source.getClass()` / `SodiumBufferBuilder` 的 `out.getClass()` 精确类检查被静默拒绝，与老设备 GPU 能力无关（1660S 为 GL 4.6）。
4. 跨版本：1.20.1 的 B1 已落地，无需改动；26.2 / 26.4 的 B1 已用常驻 `GpuBuffer` 外部 draw 实现同样的「静态网格 + 每实例姿态」，没有裸 GL 间接绘制的可行入口；26.4 的 `pipelineProvider`、OIT 与 CGC Compat Shader 的 Iris GL / Vulkan 模板补丁进一步要求新路径都走原版管线与 `DepthStencilState`。

## 七、待验证点

|ID|问题|判定方式|状态|
|---|---|---|---|
|V1|1660S 同时去掉 Oculus 与 Embeddium 后 AR Lite 是否生效并相对 TaCZ 有收益？|原版渲染器重跑 TaCZ + AR Lite，日志出现 `TaCZ-AR-lite active`，对比本批单枪增量|**已验证**：`tacz5` 五份日志均 `active: 29 parts`；991.6 FPS、增量 0.2483 ms（对 TaCZ 3.41×），仍慢于 CGC|
|V2|Embeddium 0.3.31 的 `BufferSourceMixin` 运行时是否总把 `getBuffer` 换成 `SodiumBufferBuilder`？|已在 0.3.31 jar 字节码确认 `@ModifyReturnValue`；可加拒绝日志 / 打印 `out.getClass()` 做运行时直证|**机制已确认**（日志确认 mixin 已混入；AR Lite 无 active 输出与之吻合，但未打拒绝日志）|
|V3|CGC 烘焙期退化面剔除能省多少？|在 GPU 受限 / 光影场景 A/B 对比顶点数与帧时间|**未测**（当前 draw 优先，低优先）|
|V4|26.2 / 26.4 若要做每部件姿态 UBO 或实例化，收益是否盖过管线兼容成本？|需先有第一人称脏块烘焙占大头的实测依据；否则不做|**未测**（当前无依据）|
|V5|CGC 在纯净渲染器（无 Oculus / Embeddium）下的帧时间与稳定性？|同 `tacz5` 环境跑 CGC，对比 1060.2 FPS / 0.1913 ms / CV 1.35%|**已验证**：`cgc3` 1055.3 FPS（n=6）/ 0.1984 ms（与含模组一致）；同环境仍领先 AR Lite 6.4% / 单枪成本 20.1% / 1% low 5.2%；CV 2.43%|

## 八、数据边界

- AR Lite 的 833.8 → 1034.2 FPS、Cube 压测与 64 枪合批数据来自它自己的仓库：RTX 4070 Laptop、隐藏窗口 1024×640 或离屏绘制，**没有 Oculus / Embeddium**；本批纯净端是 1660S、1080p 全屏、同样无 Oculus / Embeddium（991.6 FPS），含 Oculus / Embeddium 的端则未激活。两组数据不可直接换算。
- AR Lite 的 Cube / 检视数字是客户端循环或离屏计时，不是正常游玩整帧；作者也在 README / STRESS 中注明离群、升序 / 降序差异未隔离。
- 1660S 本批运行日志：`tacz4 (1..5)`（无 Oculus、有 Embeddium）无任何 `TaCZ-AR-lite active` 输出，Embeddium 0.3.31 字节码确认 `getBuffer` 返回 `SodiumBufferBuilder`；`tacz5 (1..5)`（无 Oculus、无 Embeddium）五份均出现 `active: 29 parts`。`cgc3`（CGC 纯净渲染器）无日志留存，`cgc3` 共 6 次、`cgc3 (4)` 缺第 1 步（第 1 步 / 配对 / 间隔 n=5，第 2–4 步 n=6）。未加拒绝分支日志做运行时直证（受拒绝端）。
- Oculus 字节码核对使用本地 1.7.0 jar；1.8.0 的同类行为来自项目既有文档（`FullyBufferedMultiBufferSource` / `UnflushableWrapper` / `endBatch(RenderType)` 空实现），未在本批 Oculus 端日志上直接复验（本批日志只覆盖无 Oculus 的 `tacz4` / `tacz5`）。
