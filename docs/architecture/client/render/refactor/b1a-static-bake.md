# B1-a 静态烘焙：实施记录

> 对应 [TODO](../TODO.md) 阶段 1。方案取舍见 [B 几何烘焙](./scheme-b-baked-mesh.md)，成本事实见 [渲染链路](../chain/Home.md)。
> 本文只记录**本次落地的实现事实**：改了哪些路径、缓存键与失效条件、哪些情况会退回即时管线，以及验收清单。
> 状态：已实现，默认开启（`StaticBake.ENABLED = true`），**待人工验收**（开 / 关光影各一次）。

## 覆盖范围

|场景|枪体|非瞄具配件|瞄具（镜身 / 目镜环 / 瞄具模型本体）|备注|
|---|---|---|---|---|
|物品展示框（FIXED）|烘焙|烘焙|烘焙|主目标|
|地面物品（GROUND）|烘焙|烘焙|烘焙|实例矩阵来自实体姿态，不进缓存|
|第三人称|烘焙|烘焙|烘焙|同上|
|GUI / Tooltip|—|—|—|仍走槽位贴图，不经过模型渲染|
|第一人称|即时（B1-b）|即时|即时|不在本阶段范围|

瞄具那组 pass 由 `_AttachmentModelRender#renderModelPart` 单独烘焙（按节点路径做子网格），
枪体与配件模型由 `ModelObject#render` 烘焙；两者共用同一套缓存与绘制逻辑。

## 着色器：实例矩阵必须参与着色

烘焙网格是**模型空间**顶点，实例矩阵通过 `drawWithShader` 的 `ModelViewMat` 传入。原版实体着色器不能直接吃这个矩阵
（1.20.1 / 1.20.2 / 1.20.4 / 1.21.1 的 `rendertype_entity_cutout.vsh` 相同）：

```glsl
vertexDistance = fog_distance(ModelViewMat, IViewRotMat * Position, FogShape);
vertexColor    = minecraft_mix_light(Light0_Direction, Light1_Direction, Normal, Color);
```

- 光照用**原始 `Normal`**：原版在 CPU 端用 `PoseStack.Pose#normal()` 把法线算到视图空间再写顶点，烘焙网格存的是模型空间法线；
- 雾用 `IViewRotMat * Position`：原版 `Position` 已是视图空间，烘焙网格是模型空间；
- **法线口径与即时块对齐**（1.21.1 起）：着色器的 `ModelViewMat` 只放调用方姿态，`RenderSystem` 的 modelview 并入 `ProjMat`。
  这样 `IT(ModelViewMat)` 恰好等于即时块 CPU 写进顶点的 `IT(姿态)`；带上 modelview 会多/少一次旋转
  （1.21.1 手部渲染的 modelview 是摄像机旋转的逆，`GameRenderer#renderItemInHand`）——表现为枪体亮度不随视角变化、
  而弹匣（即时块）正常（2026-11-15 修）。位置不变：`Proj × mv × 姿态 == (Proj × mv) × 姿态`。

因此「持久 VBO + 每实例矩阵」必须配一个**会消费 `ModelViewMat` 的着色器**。落地成两条路径：

|条件|使用的着色器|说明|
|---|---|---|
|无光影包|`customgun:cgc_baked_entity`|CGC 自己的 core shader，见 `core/src/main/resources/assets/customgun/shaders/core/`：位置 `ProjMat * ModelViewMat * Position`，法线 `inverse-transpose(mat3(ModelViewMat))`（对任意仿射姿态都与原版 `PoseStack.Pose#normal()` 等价，含非等比缩放），雾先算 `CgcViewMat * ModelViewMat * Position`（1.20.1 为 `IViewRotMat`）再交给 `fog_distance`；片元逐行照抄 `entity_cutout`|
|开光影包|光影包自己的实体 program|Oculus/Iris 在 `GameRenderer.getRendertype*Shader()` 注入，把该 `RenderType` 的 shader 换成 `ENTITIES_CUTOUT_DIFFUSE`（按 shadow / hand / block-entity / entities 阶段分支）；`ExtendedShader.apply()` 用 `ModelViewMat` 算 `NormalMat = inverse-transpose(ModelViewMat)`，位置、法线、雾全部由实例矩阵驱动。调用方只需 `setupRenderState()` 后用 `RenderSystem.getShader()`|

1.21.6 起位置与法线**共用** `DynamicTransforms.ModelViewMat`（mv × 姿态），不能照抄 1.21.1 的换挡：烘焙管线额外带一个 `CgcBaked`
块，内容为 `IT(姿态)`，着色器只用它算法线，`ModelViewMat` 仍供位置与雾。否则 `IT(ModelViewMat)` 比即时块在 CPU 写的
`IT(姿态)` 少一次摄像机旋转，表现为转视角枪体亮度不变（2026-11-15 修）。

光影包看不到 `CgcBaked`：Iris 的 `iris_NormalMat` 取自 `RenderSystem.getModelViewMatrix()`（不是 `ModelViewMat`），
所以烘焙绘制期间要把本次姿态并进那个栈（`ModelViewMat` 本来就是 mv × 姿态，是同一个矩阵），光影下枪体才与弹匣一致
（2026-11-16 修）。这条只对用 `gl_NormalMatrix` 的光影包等价（Complementary 是）；直接读 `gl_Normal` 的包不经过这个矩阵，
uniform 补不回来，烘焙块的法线仍会少一次姿态。只在 `[1.21.6, )` 需要：1.21.1 – 1.21.4 的 `ModelViewMat` 只放调用方姿态，
不存在该差异。

**平台接线**（`core` 不允许直接 import Forge 事件，沿用 `ClientRenderRegistry` 的注册点约定）：

- core：`ClientRenderRegistry#onRegisterShaders(ICoreShaderRegistrar)` 声明要注册哪些 shader；
  `ClientRenderRegistry.BakedEntityRenderState` 保存最新实例；
- forge-compat：`ForgeClientRenderRegistry` 监听 `RegisterShadersEvent`，把事件转成 `IShaderRegistrar`
  （每次资源重载都会重新注册 `cgc_baked_entity`）；
- `StaticBake#resolveEntityShader()` 每次绘制时查询（资源重载会换 `ShaderInstance` 实例）。

**光影侧不需要改 cgccshader**：1.20.1 的 Oculus 按 `GameRenderer` getter 换 shader，用现有的
`IrisCompat.isUsingRenderPack()` 就够；1.20.1 的 RenderType 没有 26.x 的 `RenderPipeline` 映射表，不需要 `assignPipeline`。
前置条件仍是装了 `cgccshader`（`IrisCompat` 的 mixin 由它提供）；没装时 `isUsingRenderPack()` 恒为 false，
烘焙路径仍能正确退回即时管线，只是光影下拿不到优化（见「退回即时管线」第 5 条）。

### 光影包会扩展顶点格式

开光影包时 Iris 的 `MixinBufferBuilder` 把 `NEW_ENTITY` 换成 `IrisVertexFormats.ENTITY`（多出 entityId / midTexCoord / tangent）。
烘焙网格的 VBO 布局因此随光影状态变化：

- 缓存键带 `shaderPack` 布尔；
- `BakedMesh` 记录烘焙时**实际**写出的格式是否被扩展，绘制前和当前光影状态比对；
  不一致（刚切光影包）本帧退回即时管线，下一帧重新烘焙。
- **1.21.6 起** `RenderType#format()` 改为返回 `RenderPipeline#getVertexFormat()`，而 Iris 扩展的正是这个 getter，
  声明格式与写入格式恒为同一个对象，上面的「格式对象比对」恒为 `false`。改判**步长**：
  `BakedMesh#stride()`（烘焙时实际写出的顶点字节数）与当前 `renderType.format().getVertexSize()` 比对。
  1.21.1 / 1.21.4 没有这个问题。

## 渲染流程

每帧对每个静态实例：

1. **状态段**（`BedrockPart#renderStatus`）：递归执行 functional 回调、确定 `visible`、登记委托，
   同时累加节点状态指纹。子树内没有 functional 节点时只做指纹累加，不维护 `PoseStack`。
2. **缓存查找**：`StaticBakeCache`，键见下。
3. **几何段**（未命中时）：`BedrockPart#renderGeometry` 用单位 `PoseStack` 把节点姿态烘进顶点，
   上传到 `VertexBuffer(Usage.STATIC)`。几何段**不执行** functional 回调——回调已在状态段执行过，
   因此委托拿到的仍是真实姿态矩阵，也不会重复登记。
   `BufferBuilder` 按烘焙嵌套深度**复用**：1.20.1 的构造会申请 `容量 × 6` 的原生内存且没有释放路径，每次重建新建会在 F12 强制重建下几秒耗尽页面文件。
4. **绘制**：`RenderType.setupRenderState()` → 选着色器（见上）→ `VertexBuffer.bind()` →
   `drawWithShader(姿态矩阵, 投影矩阵 × RenderSystem.getModelViewMatrix(), shader)`（1.21.1 起，矩阵口径见上；
   1.20.1 仍传 `RenderSystem.getModelViewMatrix() * 姿态矩阵` 与投影矩阵，mv 为单位阵时两者等价）→
   `VertexBuffer.unbind()` → `clearRenderState()`。**不上传、不 flush、不经过 `BufferSource`。**
5. **委托**：与即时管线相同，在网格之后执行（配件 / 文字 / 火焰 / 抛壳按各自条件早退）。

## 缓存键与失效条件

`StaticBakeCache.Key`：

|字段|含义|失效表现|
|---|---|---|
|`owner`|`ModelObject` 实例（身份比较）|换模型 / 换 LOD 变体即换键|
|`subKey`|同一模型内的子网格（例如瞄具的节点路径）|不同部件互不覆盖|
|`renderType`|纹理 + 渲染状态（1.20.1 按纹理 memoize）|换纹理即换键|
|`light` / `overlay`|光照已烘进顶点|展示框亮度变化时重烘|
|`fingerprint`|状态段采集的节点状态指纹|见下|
|`shaderPack`|是否开着光影包（顶点格式随之扩展）|切换光影包时整体换键|
|`red/green/blue/alpha`|顶点颜色|颜色变化时重烘|

指纹覆盖**子树内每个可见节点**的全部变换字段：`x/y/z`、`xRot/yRot/zRot`、
`offsetX/Y/Z`、`additionalQuaternion`、`xScale/yScale/zScale`、`visible`。
节点姿态由动画（offset / 四元数 / 缩放）或 addon 直接改写时都会命中失效。

其它失效入口：

- **资源重载**：`_AssetsInstanceManager#clear` 调用 `StaticBakeCache.clearAll()`，
  在渲染线程释放全部 `VertexBuffer`（旧模型对象会被整体替换，不释放会泄漏显存）。
- **强制重建**：`StaticBake.FORCE_REBUILD = true` 时跳过查找、每帧重烘，用于人工验收「失效是否正确」并测量烘焙成本。
  默认关闭，且与 F12（`ClientRenderProfiler.enabled`）解耦——开启时静态场景退化为每帧重烘，9 把枪的帧时间会跌到约 167 FPS，采集必须保持稳态。
- **LRU 上限**：128 个网格 / 32 MiB，超出时淘汰最久未用的网格并在渲染线程释放；
  淘汰至少保留一个，避免单个超大网格刚插入就被关闭（那会让模型直接不画）。
  条目上限按「一把枪 = 枪体 + 若干配件 + 瞄具子网格、配置不同会各自成键」估算，内存上限由字节数兜底。

> 风险：光照已烘进顶点，**每个不同的 `light` 值都要一份完整网格**。展示框分散在不同亮度位置时，
> 同款枪会分裂成多份，容易撞上 32 项上限而反复重烘（比原遍历还慢）。按 [B1-c 光照解耦](./lighting-decoupling.md)
> 把 uv2 拆成独立光照流后，缓存键不再包含 `light`，本条随之消失。

## 退回即时管线的情况

以下情况不做烘焙，走原路径（`fail loud` 而不是画出错误结果）：

1. **第一人称**：本阶段直接排除；B1-b 已改为分块烘焙，见 [B1-b 实施记录](./b1b-first-person-bake.md)。
2. **functional 回调直接发射几何**（而不是登记委托）：状态段用 `DiscardVertexConsumer`
   计数顶点，发现非零即退回即时管线，并丢弃状态段登记的委托以免重复渲染。
   目前内置节点里只有换弹时的附加弹匣（`MAG_ADDITIONAL`，静态场景恒为隐藏）属于这一类，
   该项是为第三方渲染 addon 准备的安全网。
   B1-b 的第一人称路径已改为「该节点即时、其余烘焙」的单节点退回，见 [B1-b 实施记录](./b1b-first-person-bake.md)。
3. **没有可用着色器**：`cgc_baked_entity` 注册失败（资源缺失 / 编译失败，注册处会记录错误日志）
   且没有光影包时，本帧退回即时管线；网格被缓存淘汰后再被绘制也会退回。
4. **顶点格式与光影状态不一致**：刚切换光影包时（VBO 是另一种格式），本帧退回即时管线，下一帧重烘。
   没装 `cgccshader` 的 Oculus 用户会一直命中这一条：画面正确，但没有烘焙收益。

> 第 2、3 条的退回发生在状态段之后：functional 回调会在同一帧被执行两次（状态段一次、即时遍历一次）。
> 内置回调都是幂等的（只写 `visible` / 登记委托），第三方 addon 若在回调里做非幂等的副作用需要注意。

## 顺带完成的 A 项

- **去掉 1.20.1 的双重节点快照**：`ModelObject#render` 里两组 `NodeTransform.capture` +
  两次 `apply` 在即时模式下是纯开销（multi 实测 0.135 ms/帧），已移除；26.2 需要的
  保存 / 恢复以 `[26.2, )` 注释保留。
- **同纹理 flush**：静态路径不再调用 `endBatch`，每个网格就是一次 draw，纹理相同也无需分桶。

## 静态展示的模板流程（无条件移除，2026-11-14）

- **改动**：非第一人称不再进入瞄具模板流程——`_renderScope` 不开窗口；展示实例结束时不再 `_stencilOp`、`disableItemEntityStencilTest()` 与 `glClear(GL_STENCIL_BUFFER_BIT)`。没有开关。
- **收益**：约 **0.09 ms / 帧**（9 个展示框）。模板测试与状态切换 ≈0.05 ms（`26.11.35.1-7` 满配 multi 空手档 2.146 → 1.725 ms 的差 0.42 ms − B2 的 draw 节省 48 × 7.8 µs ≈ 0.37 ms），每枪清空 ≈0.04 ms（`Stencil clear` 实测 3.6–4.5 µs/枪）。**都是推算，不是独立 A/B**。
- **省掉的是**：每框 `glEnable(GL_STENCIL_TEST)` / `stencilFunc` / `glDisable`、stencil 缓冲源的 flush（烘焙路径下为空），以及一次全屏 `glClear(GL_STENCIL_BUFFER_BIT)`。主渲染目标的模板附件在首次 `enableStencil()` 时一次性重建后常驻。
- **行为**：静态展示只有「开启测试」、从不写模板值（写值只在第一人称的 `renderBoth / renderScope / renderSight` 与目镜三角扇）。旧行为等价于拿别处残留的模板值比较：`EQUAL 0`（长筒镜）在残留为 0 时与移除后一致；`GREATER 127`（组合镜）在残留为 0 时理论上会整块剔除枪体、非 0 时可能切掉一块。移除后不再有这种歧义。
- **第一人称完全未改**：窗口、准心、镜内遮罩与每枪清空仍在第一人称路径。

## 未完成 / 明确搁置

|项|原因|
|---|---|
|同模型不同光照的二级缓存|见上「风险」，先用 LRU 上限兜住；B2 曾让展示框共享一份网格，已随 B2 回退，展示框仍按光照建键|

> 2026-11-12 补齐了原先搁置的三项探针：`CGC GPU busy`（分段计时 + 查询池）、`Distinct / Dirty nodes`、GPU 查询与分配采样改为每 4 帧一次。
> 采集口径见 [`b1-a-5/标准.txt`](../benchmark/26.11.35.1-4/b1-a-5/标准.txt)。

## 1.21.6+ 的绘制路径

`[1.21.6, )` 不走 `VertexBuffer#drawWithShader`，改为自建 `RenderPass`（`BakedMesh#draw`）：

- **管线**：取 `RenderType` 自带管线 `toBuilder()`，换成本项目的烘焙着色器并 `withUniform("CgcBaked", UNIFORM_BUFFER)`。
  NeoForge 上 Iris 的 `PipelineMixin#toBuilder` + `PipelineBuilderMixin#build` 会把 base 管线的 program 映射**自动拷给派生实例**，
  1.21.6 上不需要 `assignPipeline`（移植到其他版本时先确认 Iris 仍会拷贝）；26.3 是另一套 API，见下。
- **状态**：`RenderType#setupRenderState()` 仍负责贴图 / lightmap / overlay；`DynamicTransforms` 由
  `RenderSystem.getDynamicUniforms().writeTransform(...)` 写入，法线另走 `CgcBaked`。
- **绑定**：采样器 `RenderSystem.getShaderTexture(i)` → `pass.bindSampler("Sampler" + i, …)`；
  索引用 `RenderSystem.getSequentialBuffer(mode)`，非排序输出没有独立索引缓冲。
- **1.21.10 起**：`RenderSystem.getModelOffset()` 移除，`writeTransform` 传零向量；
  `RenderSystem.STENCIL_TEST` 移除，模板状态由 `RenderPipeline` 携带并在 `setPipeline` 内注入，不再逐 pass 手动 `enableStencilTest`。

## 1.21.11

原版 API 差异单独记录在 [1.21.11 渲染系统差异参考](../1.21.11-rendering-differences.md)；这里只写烘焙路径的实现事实。

`[1.21.11, )` 没有 `setupRenderState` / `clearRenderState`，`BakedMesh#draw` 改为按 `RenderSetup` 组 pass：

1. layering 修饰器作用于 `RenderSystem.getModelViewStack()`；
2. `writeTransform(mv × 姿态, 白, 零偏移, Setup.textureTransform)`（4 参重载）；
3. **先**取 `getTextures()` 与 `outputTarget`，再建 `RenderPass`；
4. pass 内：`setPipeline(烘焙管线)` → `bindDefaultUniforms` → `DynamicTransforms` / `CgcBaked` →
   scissor（`getScissorStateForRenderTypeDraws`）→ 顶点 / 顺序索引 → 逐项 `bindTexture` → `drawIndexed`。

- **贴图必须在建 pass 之前取**：`RenderSetup#getTextures()` 会惰性上传纹理，pass 内调用直接崩
  （2026-11-16 实测，第一把枪的第一个未加载贴图触发 `IllegalStateException: Close the existing render pass…`）。
- **`CgcBaked` 要在每条用烘焙着色器的管线上各自声明**（1.21.11）：原版 `GlProgram` 只绑定管线声明过的 UBO，
  未声明的块会打 `Found unknown and unsupported uniform` 且永远拿不到数据。实际绘制用的是从**调用方 RenderType 管线**派生的管线
  （不是 `bakedEntityPipeline`），所以派生处必须 `withUniform("CgcBaked")`；基础 `bakedEntityPipeline` 也要声明一份，
  它在注册时会被预编译，否则同样告警。2026-11-16 一次只保留基础管线声明的改动，导致无光影下转视角枪体亮度不再变化（弹匣正常），已回退。
- `RenderSetup` 字段包可见：core 经 `IClientAccessTransformer` 的 `getRenderSetupTextures` /
  `getRenderSetupTextureTransform` / `getRenderSetupLayering` 读取，兼容层用 AT 放开 `RenderType#state` 与
  `RenderSetup` 的 `outputTarget` / `textureTransform` / `layeringTransform`。
- 管线派生（`bakedPipelineFor`）与着色器 id 不变；`LaserBeamRenderState` 不再继承已移除的 `RenderStateShard`；
  `DiscardVertexConsumer` 补齐新增的 `setLineWidth` / `setColor(int)`。
- **验收**：无光影下已实机确认烘焙块绘制、转视角枪体亮度随视角变化（与弹匣一致，2026-11-16）。
  光影包路径未覆盖（测试机 `enableShaders=false`）：开光影后的亮度、`cgc_baked_entity` 的 `#version 150`
  在 vanilla 已用 `#version 330` 的 1.21.11 下能否编译，均待测。

## 26.1.x

原版 API 差异见 [26.1 渲染系统差异参考](../26.1-rendering-differences.md)；这里只写烘焙路径的实现事实。

`[26.1.x, )` 的结构与 1.21.11 相同（`RenderSetup` 组 pass、先取贴图再建 pass、`CgcBaked` 各管线自声明），只需编译适配（2026-11-16）：

- 基础烘焙管线：`DefaultVertexFormat.NEW_ENTITY` → `ENTITY`，`withBlend` → `withColorTargetState(new ColorTargetState(...))`；
  `withUniform("CgcBaked", UNIFORM_BUFFER)` 原样保留（26.1.x 尚未 renderpearl）。
- `uv2Offset` 改判 `element == VertexFormatElement.UV2`（`Usage` 已移除）。
- 调试输出 `ClientRenderProfiler` 的聊天消息改 `sendSystemMessage`。
- **未实机验证**：烘焙块画面、光影路径、`cgc_baked_entity` 的 `#version 150` 能否被 26.1 的 `GlProgram` 接受。

## 26.2（已完成实机验收，2026-11-16）

### 结论

26.2 引入延迟提交：`MultiBufferSource` 移除，几何只能在 `submitCustomGeometry(poseStack, renderType, (pose, buffer) -> …)`
的回调里写顶点，回调在 **prepare 阶段**执行。烘焙网格因此改为「保留交错顶点副本 + 回放」：

- `BakedMesh` 只存一份 CPU 交错顶点副本（不再建 `GpuBuffer`）；`replay(pose, consumer)` 按属性名把顶点写回原版
  `VertexConsumer`，位置/法线用提交时姿态变换，**法线从位置矩阵现算**（与即时块同口径）。
- 回放走 `submitCustomGeometry`：与其它 CGC 几何同一 feature type、同一提交顺序、同一套原版管线。
- 光照解耦（B1-c-B）仍然成立：光照变化改写副本里的 uv2，不需要重新发射几何。
- 即时块在绘制回调里写回提交时快照的节点姿态（`NodeTransform`），画完还原；烘焙网格本身不需要节点状态。
- 26.2 起**手部与配件**不再走委托通道：`_GunModelRender` 在提交阶段沿手部 / 配件定位组路径显式提交（委托在 flush 阶段拿不到收集器）。
  其余委托（文字）仍由 `cgc$submitDelegates` 在绘制回调里执行；枪口火焰与抛壳的例外见下一条。
- **枪口火焰 / 抛壳**（2026-11-29 修正，已实机确认）改为在提交阶段直接提交：`MuzzleFlashRender.render()` 直接 `doRender`，
  `ShellRender.renderShell()` 直接遍历 `shellQueue`。留在绘制回调里会整帧丢失
  （flush 阶段 `FirstPersonArmHelper` 的收集器已清空，且新增提交不会进入本帧）。
  不能把所有委托都挪到提交阶段——手部 / 配件已有显式提交，会重复渲染。
- 代价：每帧一次顶点拷贝。**这一代价已于 2026-11-17 消除**，见下节「静态优化：常驻显存绘制」。
- 代码组织（2026-11-17 起）：旧版本独有的函数保留原名与原签名（参数类型可放宽为 `Object`），内部实现可整段删除；
  26.2 的新实现使用 `26_2` 后缀（`bake26_2` / `drawOrBake26_2` / `drawOrBakePatchable26_2` / `drawMesh26_2`），
  旧签名只做转发或空实现。规则见 [`PLAN.md`](../PLAN.md) 的「跨版本代码写法」。

### 静态优化：常驻显存绘制（2026-11-17 实现，画面已实机验收）

**做法**：仍用 `submitCustomGeometry` 提交（顺序、模板、光影 program 映射都不变），但回调换成 `BakedGeometryRenderer`：

- 回调不写顶点，而是往**当前 `RenderTypeFeatureRenderer$Group` 追加一条外部绘制**：顶点用 `BakedMesh` 的 `GpuBuffer`
  （`USAGE_VERTEX | USAGE_COPY_DST`），索引走原版顺序索引缓冲（`PrimitiveTopology#indexCount`）；
- `DynamicTransforms`：`ModelViewMat` = 模型视图 × 实例姿态（调 `prepare` 前把姿态压进 `RenderSystem` 的模型视图栈），
  `TextureMat` = **姿态本身**；layering 修饰器照原版再作用一次（`entityTranslucent` 的 Z 偏移靠它）；
- **无光影换成烘焙管线**（`RenderType#pipeline().toBuilder()` 只换 `.vsh/.fsh`，状态全保留）：
  26.2 的 `core/entity` 直接用顶点里的 `Normal` 点乘世界空间光照方向、用原始 `Position` 算雾，
  而烘焙网格是模型空间——`cgc_baked_entity` 用 `TextureMat` 复现即时块的 `pose * Position`（雾）与 `IT(姿态) * Normal`（光照）。
  不换时的表现是**整枪偏暗、转动时亮度不变化**（2026-11-17 实测）。着色器保留 `PER_FACE_LIGHTING` / `ALPHA_CUTOUT` /
  `EMISSIVE` / `NO_OVERLAY` 分支，与调用方管线的 define 对齐（枪体是 `entityCutout`，走边面光照）；
  **颜色目标必须逐个重放**：`toBuilder()` 只拷贝数组、不还原数量，`build()` 会落回 `ColorTargetState.DEFAULT`，
  丢掉 `NO_COLOR_WRITE`（瞄具模板遮罩）与半透明混合——表现为开镜后**目镜被黑色盖住、看不到场景**（2026-11-17 实测；
  同一处坑 `NeoStencilOperator` 里已有注释，本处是派生烘焙管线自己踩到的）；
- **开光影包仍用 RenderType 自带的管线**：光影包的 program 按 `iris_NormalMat = IT(模型视图)` 处理法线，
  换管线反而找不到 program；绘制期把同一次姿态再压一次模型视图栈就是给它用的；
- **退回**：拿不到组（mixin 未生效、或不在 prepare 阶段）、`sortOnUpload()` 的 RenderType、或取不到烘焙管线时走原有回放，画面始终正确；
  `StaticBake.GPU_RESIDENT_26_2` 可整体关掉做 A/B。

**为什么这条路不重复「已排除的做法」**：不新开 feature type（顺序与瞄具模板不变）；管线是**从调用方管线派生**的，
Iris 的 `PipelineMixin#toBuilder` / `PipelineBuilderMixin#build` 会把 program 映射拷给派生实例，且无光影分支根本不经过 Iris。
下一节前两条现象各由这两点解释。

**接线（mixin，均在 `core/client/mixin/renderer/`）**：

|类|作用|
|---|---|
|`RenderTypeFeatureRenderer$Group`|构造时登记为当前组；追加外部 draw（`appendDraw` + 自建 `PreparedRenderType`）、预扩容顺序索引缓冲、重置 `lastDraw`；无光影时派生烘焙管线并把姿态写进 `TextureMat`|
|`RenderTypeFeatureRenderer`|`prepareGroup` 返回时清空当前组；`executeGroup` 的 `drawFromBuffer` 调用点包一层姿态压栈（给光影包的 `iris_NormalMat`）|
|`StagedVertexBuffer$Draw`|外部缓冲字段（缓冲 / 索引数 / 拓扑 / 姿态）|
|`StagedVertexBuffer`|`getExecuteInfo` 对这类 draw 在判空前改报外部缓冲，并登记本次绘制的姿态|

**实测（2026-11-17，关光影、第一人称持镜，1618 帧）**：`Baked GPU draws 1 / Baked replays 0 / Baked empties 5`、`Bake rebuilds 0`。
即 6 个分块里只有 1 个有几何，且路径上没有一次回放。空块（分块后未显示的分支）原本每帧仍要一次 `submitCustomGeometry`
加原版的一次 `prepare`，现已改为**空网格不提交**，`Draw calls` 随之从 6 降到 1。

**失效与显存**：显存归 `BakedMesh`，`close()` 经 `RenderSystem.queueFencedTask` 释放（本帧可能已提交过它的绘制）；
光照原地改写（B1-c-B）改为改完 CPU 副本后 `CommandEncoder#writeToBuffer` 回传，仍在提交阶段、没有打开的 render pass。

**未验收 / 风险**：

- 老探针 `Upload bytes` / `Cubes submitted` / `endBatch *` / `Geometry traverse` 在 26.2 已没有调用方（`BufferUploader` 移除、
  烘焙不再发 cube），**不能**用它们的 0 值判断优化是否生效；判断路径看 `Baked GPU draws` / `Baked replays`。
- 画面已实机确认（2026-11-17：关 / 开光影、第一人称与第三人称、瞄具模板、倍镜开镜）；**帧时间仍无基准测试数据**
  （现有采样不是测试场景，只作量级参考：第一人称持镜 `CGC render 0.134 ms / Model render 0.062 ms`）。
- 烘焙着色器占用 `TextureMat` 传姿态：烘焙网格因此不支持纹理变换（glint 这类 RenderType 不进烘焙路径）。
- 没装 `cgccshader` 的 Oculus 用户 `isUsingRenderPack()` 恒为 false，会走烘焙管线；派生管线能继承 Iris 的 program 映射，
  但 `TextureMat` 被光影包当 UV 变换时未验证（安装 `cgccshader` 的常规配置不会走到这里）。
- 与其它模组对这两个原版类的 mixin 可能冲突（`executeGroup` 的包装只认我们的执行信息，其它绘制原样透传）。
- 26.3 的 `StagedVertexBuffer` / `RenderSetup` 已改（renderpearl、`OitPipelineSet`），这套接线需要在 26.3 重做；回放路径在 26.3 上仍然可用。

### 排查记录（已排除的做法，26.3 重做时先读这里）

先按 1.21.11 的结构实现了「自定义 `FeatureRenderer` + 自有 `GpuBuffer` + 派生烘焙管线」（`RegisterFeatureRenderersEvent`
注册、`submitSpecial` 投递、`PreparedRenderType` + 逐实例 `DynamicTransforms`），编译通过、实机可画，但暴露出结构性冲突：

| 现象 | 原因 |
|---|---|
| 目镜显示模型自身颜色，模板效果丢失 | 独立 `FeatureRendererType` 让所有烘焙块整段执行，与原版 `Custom` 组的几何分成两段；瞄具模板「写值 → 读值」的严格顺序被打乱（`SimpleFeatureRenderPhase` 按 feature type 分组） |
| 开光影后全枪偏暗，弹匣正常 | 派生烘焙管线不在 Iris 的管线映射里，`iris_NormalMat` 取不到姿态，法线少一次旋转 |
| 开光影后第三人称完全不画 | 同上：自定义管线没有 `assignPipeline`，找不到 program |
| 第三人称进游戏正常，切过一次第一人称后只剩瞄具 | 见下节第一条硬约束 |

回放方案落地后又出现同一个「只剩瞄具」现象，最后定位到三条独立的硬约束（均已修复）：

- **包装后的 `RenderType` 必须缓存**（`RenderTypePipelineBake` 按「基础 RenderType + 修饰后管线」缓存）。烘焙缓存以
  `RenderType` 实例为键；每次新建包装会让键每帧翻新，第一人称的模板状态把共享缓存撑满并持续触发淘汰。
- **淘汰要在两套缓存间均衡**（`StaticBakeCache` 的整模静态 vs 单实例子网格）。固定优先淘汰整模缓存会把第三人称的枪体与配件整体挤空，
  只剩走单实例路径的瞄具子网格。
- **回放不检查「已关闭」**：提交与绘制分离，淘汰可能发生在两者之间；关闭只表示不再复用（下次重新烘焙），本帧仍要画完，
  否则整片几何静默消失。`drawOrBake*` 命中已关闭条目时按未命中处理、当场重烘。

### 26.2 API 差异（本阶段踩到的）

- `VertexFormat.Mode` → `PrimitiveTopology`；`RenderType#mode()` → `primitiveTopology()`。
- `VertexFormatElement` 变为 `(name, offset, GpuFormat)`：按名字取偏移，`byteSize()`/`index()` 移除。
- `RenderSetup` 的贴图改为按需解析，统一由 `RenderType#prepare()` 产出；不再经 AT 读 `getTextures()`。
- `LayeringTransform#getModifier()` 改为 `Consumer<Matrix4f>`；`TextureTransform#createMatrix()`。
- 管线：`withSampler` / `withUniform` / `withVertexFormat` 移除，改 `withBindGroupLayout` / `withVertexBinding` / `withPrimitiveTopology`。
- `RenderPipeline#toBuilder()` 不还原颜色目标数量：派生管线必须按 `getColorTargetStates()` 重新 `withColorTargetState`。
- 文字渲染不再走 `drawInBatch`；本分支文字改为 `TextRenderOverlay` 排队重画。

### 验收状态

实机通过（用户确认，2026-11-16）：关光影下视角旋转时枪体与弹匣亮度一致、准心正常、目镜模板遮罩正常、
第一↔第三人称来回切换不再丢几何；开光影下全枪亮度与弹匣一致、准心与目镜正常、第三人称正常显示。

遗留：回放后的帧时间未测（`Bake upload bytes` 现为拷贝字节数，口径已变，旧报告数值不可直接对比）；
`CgcBaked` 与 `cgc_baked_entity` 在 26.2 已不参与绘制，相关管线声明保留给低版本。
2026-11-17 起的常驻显存路径（见上「静态优化」）编译通过，画面与帧时间**均未实机验收**。

## 26.3（编译适配完成，实机未验收）

26.3 沿用 26.2 的「CPU 顶点副本 + `submitCustomGeometry` 回放」。原版 API 差异见
[26.3 渲染系统差异](../26.3-rendering-differences.md)。

- 不再需要「自定义 `RenderPipeline` + 自定义 `FeatureRenderer`」：那套正是 26.2 已排除的做法
  （见上「排查记录」），`IrisCompat.assignPipeline` 与 OIT 的问题随之不需要单独处理。
  常驻显存绘制（26.2 的「静态优化」）是另一条路线：复用原版 `Custom` 组与原版管线，26.3 需按新版 `StagedVertexBuffer` 重做。
- 本次移植（2026-11-17）：
  - 换包：`VertexFormat` / `VertexFormatElement` → `renderpearl.api.vertex`；`PrimitiveTopology` / `UniformType` 等管线类 →
    `renderpearl.api.pipeline`（`blaze3d.vertex` 的 `BufferBuilder` / `MeshData` / `VertexConsumer` / `PoseStack` 未动）。
  - `DiscardVertexConsumer` 补 `setUv3`（26.3 新增的抽象方法）。
  - `RenderSetup` 不可变 + `OitPipelineSet`：`new_RenderSetup` 按 26.3 的字段顺序重建；`getOutputState` 没有调用方，返回 `null`。
  - `cgc_baked_entity` 的着色器改写为 26.3 写法（`#version 330` + `#include <minecraft:...>` + `layout(location=…)`）：
    26.3 用 shaderc 编译 SPIR-V，不支持 `#moj_import`；管线是 required，编译不过会直接启动黑屏。
    已用与 26.3 同版本的 shaderc（lwjgl 3.4.3）单独编译两条 shader 验证通过。
  - 合并残留：`BeamRender` 里 26.2 之前的即时管线两行（`MultiBufferSource`）删除，与 26.2 一致；
    `GunItemRenderer#_renderSlotTexture` 补回 `profSlot` 起点。
- **枪口火焰（2026-11-29）**：套用 26.2 的同一修正——`MuzzleFlashRender.renderMuzzleFlash` 改为在 `render()` 的提交阶段直接 `doRender`，
  不再走委托（机制见上「26.2」）。26.3 原本就能显示，但提交时机从委托前移到模型状态段；关 / 开光影均实机确认正常。
- 若收回自有绘制权（把 26.2 的「常驻显存」路径搬到 26.3）：`entity.vsh` 用原始 `Position` 算雾，而烘焙网格是模型空间，
  需要标量雾或自定义着色器确认；自定义管线要 `assignPipeline(…, IrisProgram.ENTITIES)`，走自定义管线还要处理 OIT（「改进透明」）。
- 未完成：实机画面与光影路径；`Bake rebuilds`、烘焙帧时间与 pass 计时（26.3 的 render pass 是最大单项，按 pass 计时验收，
  见 [TODO](../TODO.md) 阶段 4）。`Bake upload bytes` 口径与 26.2 相同（拷贝字节数），旧报告数值不可直接对比。

## 新增探针

|名称|类型|含义|
|---|---|---|
|`Static bake`|计时|一次烘焙的耗时|
|`Bake rebuilds`|计数|每帧烘焙次数；静态场景稳态应为 0|
|`Distinct RenderTypes`|计数|本帧出现过的 `RenderType` 实例数（只统计 CGC 经过的位置），B2 的 draw 下限|
|`CGC GPU busy`|GPU|CGC 提交窗口内的 `GL_TIME_ELAPSED`，用于归因 multi 的 0.97 ms / 26.3 的 4.38 ms 未归因项；与整帧查询共用分段计时器，每 4 帧采样一次|
|`Baked GPU draws` / `Baked replays` / `Baked empties`|计数|26.2：烘焙网格走常驻显存外部 draw / 退回顶点回放 / 因烘成空网格而未提交的次数；稳态应为「GPU > 0、replay = 0」，replay 大于 0 说明钩子没生效|
|`Distinct nodes` / `Dirty nodes` / `Dirty subtree nodes`|计数|本帧遍历到的节点数（按帧去重）、其中状态变化的节点数、以及这些脏节点覆盖的子树节点数；B1-b 的脏子树比例，只在即时管线统计，根节点不计|

`Node snapshot` 在 1.20.1 上不再有命中（报告里显示 `-`），属预期。

## 验收清单（人工）

> 2026-11-11/12 验收（1.20.1）：第 1、2、4、5、6、7 项通过；第 3 项（雾）通过；第 8 项（内置探针）已于 [`b1-a-5`](../benchmark/26.11.35.1-4/b1-a-5/测试数据计算报告.md) 补齐：`Bake rebuilds = 0`、上传 30.8 KB/帧。数据见 [阶段验收报告](../benchmark/26.11.35.1-4/测试数据计算报告.md)。

单把枪、9 个展示框各跑一次，**开 / 关光影各一次**：

1. **画面**：枪体、瞄具镜身与目镜环、配件（枪口 / 激光 / 握把 / 弹匣 / 枪托）位置正确。
2. **光照**：把展示框放到亮度不同的位置，枪体亮度跟随；旋转展示框 / 掉落物，光照随朝向正确变化
   （这是烘焙着色器最容易出错的一项）。
3. **雾**：远处的展示框 / 掉落物有雾，近处没有；与关掉烘焙时对比一致。
4. **失效**：改装界面换配件、换弹匣类别（扩容 1/2/3）、装 / 卸瞄具后展示框内容立即更新。
5. **掉落物**：地面枪随实体旋转，姿态正确。
6. **资源重载**：F3+T 后不再复现旧模型，显存不增长（LRU + `clearAll`）。
7. **光影**：Oculus 开光影包后画面与关闭时一致（含阴影、发光、半透明）；切换光影包时不应出现
   一帧的旧格式画面（格式不一致会退回即时管线）。
8. **探针**：F12 后 `Bake rebuilds` 稳态为 0；`endBatch calls` / `Upload bytes` 在静态场景显著下降；
   `Cubes submitted` 只出现在首帧（`FORCE_REBUILD = true` 时每帧都有）。

## 已排除的做法（不要重试）

- **把绘制矩阵塞进 `TextureMat` 当法线矩阵**：光影包普遍用 `gl_TextureMatrix[0]` 变换 UV，占用该槽位会让贴图随视角错乱。
- **光影下退回即时管线**：画面正确，但等于放弃光影下的烘焙收益。
- **`skipBake` 跳过模型弹匣**：能消除两份重合，但装弹时枪自身的弹匣一起消失。
- **改法线公式（绘制矩阵的逆转置 / `TextureMat`）补亮度**：无效；无光影下跑的正是自定义着色器，问题不在公式本身。
- **改用 `RenderType` 自带管线（`cgc-bake-base-pipeline`）**：对亮度无影响；派生管线与自带管线被 Iris 派到同一个 program。
- 已逐一排除、无需再查：顶点格式 / 步长错位（光影下 54/54、无光影 36/36）、采样器未绑定、
  `no_color_write` / `no_depth_test` 修饰器泄漏（只出现在瞄具模板窗口内的子网格）。

## 已知风险

- **没装 `cgccshader` 的 Oculus 用户**：`isUsingRenderPack()` 拿不到真值，烘焙在光影下退回即时管线（画面正确、无收益）。
- **OptiFine 光影**：不在本次目标内。`IrisCompat.isUsingRenderPack` 只反映 Oculus/Iris，OptiFine 光影下会走无光影分支的自定义着色器，画面与性能均未验证。
- **缓存漏判**：指纹覆盖节点全字段，但**不覆盖**由 functional 回调写入、又不体现在 `visible` 上的语义
  （目前内置回调没有这种状态）。第三方 addon 若这样做，需要自己触发重建或退回即时管线。
- **半透明**：静态场景的枪体固定使用 `entityCutout`，不涉及排序；透明枪只在第一人称路径出现。
