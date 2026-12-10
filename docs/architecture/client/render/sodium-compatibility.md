# Sodium 兼容性说明

> 关联：[CGC #111](https://github.com/XColorful/Custom-Gun-Continued/issues/111)（预警）、[TaCZ #822](https://github.com/MCModderAnchor/TACZ/issues/822)（实际崩溃）、[SBM #17](https://github.com/MCModderAnchor/SimpleBedrockModel/issues/17)（根因与修复）。
> 快照日期 2026-12-10。Sodium 每个小版本都可能动 API，改渲染前按「怎么查」复核，不要凭本页的版本结论直接开写。

## 结论

- **CGC 不依赖 Sodium API**：`core/`、`neoforge-compat/`、`forge-compat/` 中没有 `net.caffeinemc.*`、`VertexBufferWriter`、Embeddium API 的任何引用。枪械几何走自建 `BakedMesh`，不经过 Sodium 的即时模式快速通道。
- **CGC 自身未复现 Sodium 崩溃**：2026-12-10 在 1.21.1 / 26.3 / 26.4 实机测试第一人称、第三人称、开火，均正常（组合见下）。
- 已发生的破坏来自 Sodium 0.8.14 的 `sodium$` 方法改名，**只影响直接调用 Sodium API 的模组**。首当其冲的是 SBM（TaCZ 1.21.1 随包 2.6.3），CGC 不在此列。
- **长期义务**：新增渲染实现必须上「最新 Sodium + 最新 Iris」实机测试。真出现新的 Sodium 兼容问题，在 #111 下开 sub issue 公开，而不是只改代码。

### CGC #111 实机验证（2026-12-10）

| 分支 | CGC | Iris | Sodium | 结果 |
|---|---|---|---|---|
| 1.21.1 | `26.12.40` | `1.8.14-beta.1` | `0.8.15` | 未复现 |
| 26.3 | `26.12.41.1` | `1.11.7` | `0.9.3-beta.3` | 未复现 |
| 26.3 | `26.12.41.1` | `1.12.3` | `0.9.3` | 启动崩溃（Iris 1.12.3 + Sodium 0.9.3 组合；上一行已用更高 Sodium 版本验证 CGC，不计入 CGC 问题） |
| 26.4 | `26.12.41.1` | — | `0.9.4` | 未复现 |

## Sodium 改了什么

### 0.8.14：Sodium API 加 `sodium$` 前缀

`VertexBufferWriter` 的方法改名：

| 0.8.13 及更早 | 0.8.14+ |
|---|---|
| `of(VertexConsumer)` | `sodium$of(...)` |
| `tryOf(VertexConsumer)` / `tryOf(VertexConsumer, VertexFormat)` | `sodium$tryOf(...)` |
| `push(MemoryStack, long, int, VertexFormat)` | `sodium$push(...)` |
| `canUseIntrinsics()` / `canUseIntrinsics(VertexFormat)` | `sodium$canUseIntrinsics(...)` |

同一提交还改了其它会被模组调用的接口：`ModelQuadView` / `BakedQuadView` 的 `getSprite`、`getLight`、`getColorIndex`、`getLightFace`、`hasShade`、`hasAO` 等也都加了前缀。只盯着 `VertexBufferWriter` 会漏。

各分支的落地版本与提交：

| 分支线 | 首个含改名的版本 | 提交 / PR |
|---|---|---|
| 1.21.1 | `0.8.14-beta.1`（2026-11-25） | `272a4aa3` / [#3955](https://github.com/CaffeineMC/sodium/pull/3955) |
| 26.2 | `0.9.4-beta.1` | `a764b11e` / [#3952](https://github.com/CaffeineMC/sodium/pull/3952) |
| 26.3 | `0.9.4` | `148151cf` / [#3952](https://github.com/CaffeineMC/sodium/pull/3952) |
| 26.4 | `0.9.4` | 随 dev 合入 |

这是**二进制不兼容**：旧编译产物里是 `invokeinterface VertexBufferWriter.push`，运行到该调用点直接 `NoSuchMethodError`。TaCZ 1.21.1 的表现是「开枪时崩溃」；SBM #17 列出的受影响调用点包括枪口火焰 / 粒子用的 `SodiumParticleVertexWriter`。

Sodium 同时加了一层启动拦截。证据链：

- 提交 [`5c388d29`](https://github.com/CaffeineMC/sodium/commit/5c388d29cc523b8fc482b716361e8b6ab9eda833)（douira，2026-11-28 22:14 +0100，提交信息只有 `Update constraints`），只在 `1.21.1/stable` 分支，在 `neoforge.mods.toml` 里把 `simplebedrockmodel` 标为 `incompatible`，范围 `(,2.6.4)`；同一提交顺手加了 iris / iceberg / veil 的约束。
- 该提交**没有关联 Issue/PR**，Sodium 的 issue 与 PR 也搜不到 simplebedrockmodel / TaCZ 相关报告。它是在自己的发布节奏里「知道了才写」，不是自动检测出来的。
- 首次带这条约束的发布是 `0.8.14-beta.3`；`0.8.14` 起把理由改成「更新 TaCZ 内嵌的 simplebedrockmodel」。

所以：

- `0.8.14-beta.2`：无约束，进游戏开枪才崩；
- `0.8.14-beta.3` 起：直接禁止启动，报模组不兼容。

**不能把「Sodium 会替我们声明不兼容」当兜底**：它既不会自动检测，也没有公开的通知渠道。CGC 一侧的兼容状态要自己测、自己记录；必要时在 CGC 自己的 `neoforge.mods.toml` 或发布说明里声明不兼容范围。

### 版本覆盖快照

「含改名」指该版本的 `VertexBufferWriter` 已使用 `sodium$` 前缀方法。

| CGC 分支 | MC | Sodium（Modrinth 最新） | 含改名 |
|---|---|---|---|
| `core1.20.1` | 1.20.1 | `0.5.13`（仅 Fabric/Quilt，无 Forge 版；Forge 用 Embeddium） | 否 |
| `1.20.2` | 1.20.2 | `0.5.5`（Fabric/Quilt） | 否 |
| `1.20.4` | 1.20.4 | `0.5.8`（Fabric/Quilt） | 否 |
| `1.21.1neoforge` | 1.21.1 | `0.8.15` | 是（≥ `0.8.14-beta.1`） |
| `1.21.1forge` | 1.21.1 | 无官方 Forge 版 | — |
| `1.21.4neoforge` | 1.21.4 | `0.6.13` | 否 |
| `1.21.6neoforge` | 1.21.6 | `0.7.3` | 否 |
| `1.21.10neoforge` | 1.21.10 | `0.7.3` | 否 |
| `1.21.11neoforge` | 1.21.11 | `0.8.15` | 否（`0.8.15` 仍是旧签名） |
| `26.1.xneoforge` | 26.1 / 26.1.1 | `0.8.9` | 否 |
| `26.1.2neoforge` | 26.1.2 | `0.9.4` | 否 |
| `26.2neoforge` | 26.2 | `0.9.4` | 是（≥ `0.9.4-beta.1`） |
| `26.3neoforge` | 26.3 | `0.9.4` | 是（≥ `0.9.4`） |
| `26.4neoforge` | 26.4 | `0.9.4` | 是（`0.9.4`） |

26.1.2 / 1.21.11 两条线当前发布版仍是旧签名（改名尚未移植），不代表以后不会有；按下面的方法自查。

## 怎么查 Sodium 改了什么

源码布局固定，先记住四个位置：

| 内容 | 位置 |
|---|---|
| 对外 API（独立 sourceset） | 1.21.1+：`common/src/api/java/net/caffeinemc/mods/sodium/api/...`；1.20.1：`src/api/java/...` |
| 注入原版的 Mixin | `common/src/main/java/net/caffeinemc/mods/sodium/mixin/...` |
| 启动约束 | `neoforge/src/mod/resources/META-INF/neoforge.mods.toml` |
| 发布说明 | 各分支 `CHANGELOG.md` |

分支名 `<mc>/stable`，tag 名 `mc<mc>-<版本>`，例如 `mc1.21.1-0.8.15`。

定位步骤，按成本从低到高：

1. **先读 changelog**：破坏性改动通常会写「may break some third-party mods」。
2. **diff API 包**：

   ```powershell
   git -C D:/Github/sodium diff mc1.21.1-0.8.13 mc1.21.1-0.8.15 -- common/src/api
   ```

3. **按符号找改名/删除**（跨所有分支）：

   ```powershell
   git -C D:/Github/sodium log --all --oneline -S "sodium$push"
   ```

4. **看发布 jar 的真实签名**，不依赖源码分支：

   ```powershell
   javap -p -classpath sodium-neoforge-0.8.15+mc1.21.1.jar net.caffeinemc.mods.sodium.api.vertex.buffer.VertexBufferWriter
   ```

5. **看启动约束**：用压缩软件打开 jar，读 `META-INF/neoforge.mods.toml` 里的 `[[dependencies.sodium]]`。1.21.1 / 26.x 的源码路径是 `neoforge/src/mod/resources/META-INF/neoforge.mods.toml`。

6. **运行期找谁在退化**：日志里 `Sodium-VertexConsumerTracker` 会为每个不支持的类打一次
   `Class X does not support optimized vertex writing code paths`。这条 warn 就是「某个模组绕过了 Sodium 快速通道」的直接证据，不会崩。

## 为什么改、保留了什么优化、涉及哪些渲染

### 改名目的：Mixin 成员命名卫生，不是性能优化

Sodium 用 Mixin 往原版类里注入成员。注入成员名不统一时，两个模组往同一个类注入同名成员会冲突。#3955 / #3952 把遗漏的成员统一加上 `sodium$` 前缀；`VertexBufferWriter`、`ModelQuadView` 这类会被模组实现 / 调用的接口也随之改名。副作用是 API 二进制不兼容。

### 保留的优化：`VertexBufferWriter` 快速通道

模组把已变换好的顶点直接写进原生内存，Sodium 版 `BufferBuilder` 走一次 `memcpy`（格式不同才转换），跳过逐顶点的 `VertexConsumer` 虚调用与临时分配。

- 原版模型路径里 Sodium 用它替换 `ModelPart.Cube#compile`（`CubeMixin`）、烘焙模型、粒子、字体等。
- 不合规的 consumer 不会崩：`VertexConsumerUtils#convertOrLog` 返回 null，回退原版路径并打上面那条 warn。
- 这套机制从 0.5 起就存在，0.8.14 改的只是方法名。

### 涉及范围

| 区域 | Sodium 注入点 |
|---|---|
| 即时模式 | `BufferBuilder`（实现 writer）、`VertexConsumer` 的矩阵变换、`SheetedDecalTextureGenerator`、`SpriteCoordinateExpander`、`VertexMultiConsumer`、`EntityOutlineGenerator` |
| 实体模型 | `ModelPart.Cube#compile` 直写顶点、`ModelPart#translateAndRotate` |
| 烘焙模型 | `BakedQuad`、`MultiPartBakedModel` / `WeightedBakedModel`、`ModelBlockRenderer`、`ItemRenderer` |
| 粒子 / 字体 | `SingleQuadParticle` / `QuadParticleRenderState`、`BakedGlyph` |
| 区块 / 世界 | 区块网格编译、`LevelRenderer`、`EntityRenderDispatcher`、`Biome` |

### CGC 是否需要跟上

- **改名：不用。** CGC 没有 Sodium API 调用，保持零依赖就是最省事的兼容策略。
- **快速通道：不用。** CGC 枪械几何不走 `ModelPart.Cube` 和烘焙模型：`BakedMesh` 在 26.2 前直接写自建 `VertexBuffer`；26.4 的 `BakedDrawSink` 把常驻 `GpuBuffer` 挂进原版 `Custom` 组绘制，回放只是兜底。Sodium 的快速通道不产生行为差异。
- **真要接入时**：主仓库不引编译期依赖，见 [模组兼容框架](docs/wiki/developer/Mod%20compat%20framework.md#依赖原则)。若单独做 Sodium 扩展模组，沿用 Custom BattleRoyale 的 `AbstractCompatMod`：`checkLoaded()` 里用 `CustomGun.getMcRegistry().isModLoaded(MOD_ID)` 判断，命中后执行 `onModLoaded()`，便于管理多个 compat；这套写法性能仍有优化空间。SBM 没有版本抽象层，其探测写法只作参考，不是 CGC 标准。
- **新增渲染路径时**：自己实现 `VertexConsumer` 并塞进原版模型编译链，若它没实现 `VertexBufferWriter`，Sodium 会回退原版并打 warn；若实现了，Sodium 直写底层 writer，不会逐顶点调用你的方法。需要逐顶点钩子就不要实现 writer。

### 如果未来要提速

现状：

- `1.21.1`：静态几何烘焙进自建 `VertexBuffer`，每帧只绑定绘制，顶点不上传；只有动态部件与粒子逐帧发射。
- `26.4`：`BakedDrawSink` 默认把常驻 `GpuBuffer` 挂进原版 `Custom` 组直接绘制（`StaticBake.GPU_RESIDENT_26_2 = true`）；只有开光影、`sortOnUpload` 或拿不到组时才退回 `BakedMesh.replay`。26.2 的同名优化在 26.3 因 `StagedVertexBuffer` 改版需要重做，回放路径始终可用。

Sodium 快速通道能帮的只有后两处：`replay` 兜底与逐帧动态顶点。技术上可行：26.4 的 `CustomGeometryRenderer` 拿到的是 `StagedVertexBuffer` 的 `BufferBuilder`（26.4 源码确认），Sodium 的 `BufferBuilderMixin`（`core.render.immediate.consumer`）让它实现 `VertexBufferWriter`，`sodium$tryOf(buffer)` 命中后可以把「姿态变换后的顶点」一次性 `sodium$push`，省掉每顶点最多 7 次接口调用。

但这是**调用 Sodium**，不是 CGC 自己写内存：

- CGC 自己实现等价物要 mixin 进 `BufferBuilder` / `ByteBufferBuilder` 内部，按 MC 版本重新对齐字段；收益只覆盖兜底路径，维护成本高于收益。
- 加编译期依赖能省反射，但 0.8.14 前后签名不同、1.21.11 / 26.1.2 又没改名，仍要按分支隔离；按上面的原则不引入。
- 真要做的顺序：先用 `ClientRenderProfiler.countReplayDraw` 证明回放占帧时间，再在 `client/compat/sodium` 用运行时探测接 `sodium$tryOf` / `sodium$push`（SBM / EMF 模式），不要动主渲染路径。

## 已有模组怎么适配

| 模组 | 版本 / 提交 | 做法 |
|---|---|---|
| SimpleBedrockModel | `2.6.4` / `aae0711`（2026-11-28） | 运行时反射探测 `sodium$push`；命中则走独立 source set 编译的直调实现，否则走旧签名 |
| Entity Model Features | `3.3.16` / `49fde80`（2026-12-08） | 反射桥接，优先 `sodium$tryOf` / `sodium$push`，回退旧名；加载期跳过；失败永久停用 |
| TaCZ | 1.21.1 | 不自行适配，升级随包 SBM 到 `2.6.4`，随后关闭 #822 |
| CGC | — | 无适配，无 Sodium API 依赖 |

同类破坏不止这几家：Flerovium（`BakedQuadView.getSprite()` 改名后 `NoSuchMethodError`）、CreateBetterFPS（跟改 `sodium$push`）、Veil（0.8.14 崩溃修复）都做过对应适配。

### SBM 的做法

- `SodiumVertexPush#resolve()`：
  `VertexBufferWriter.class.getMethod("sodium$push", MemoryStack.class, long.class, int.class, VertexFormat.class)`；
  命中返回 `Sodium0814VertexPush::push`，否则返回 `VertexBufferWriter::push`。
- `Sodium0814VertexPush` 放在 `src/sodium0814` source set，编译依赖 `0.8.14-beta.2+mc1.21.1`，产物并入主 jar。旧环境不会解析到它的方法，因此不会 `NoSuchMethodError`。
- 主编译基线从 Sodium `0.6.13` 换到 `0.8.13`（`net.caffeinemc:sodium-neoforge-mod`）。
- 当时受影响的调用点：`ISodiumVertexWriter#flush`、`SodiumParticleVertexWriter`、`SodiumBakedChunkWriter#flush`、`SodiumTreeGeometryWriter#flush`。

### EMF 的做法

- 类初始化反射探测 `sodium$tryOf` / `sodium$push`，`NoSuchMethodException` 时回退 `tryOf` / `push`。
- 同时反射 `EntityVertex.FORMAT` 与 `STRIDE`，因为格式类型在不同版本换了包/类型。
- `EMF.isLoadingPhase` 期间不写（别的模组会把模型预烘焙进自己的缓冲），出错一次就永久 disable，并打日志。
- 有配置开关 `sodiumFastVertexWriting`，可被系统属性 `emf.sodiumVertexWriter` 覆盖。

## 新增兼容性问题的处理

1. 在 [CGC #111](https://github.com/XColorful/Custom-Gun-Continued/issues/111) 下建 sub issue，公开明示。
2. 标题：`[Sodium] <症状> @ <CGC 分支> / <Sodium 版本>`。
3. 至少写清：CGC / Sodium / Iris 版本、MC 与 NeoForge 版本、触发场景（第一人称 / 第三人称 / 开火 / 开镜 / GUI / 启动）、不装 CGC 能否复现、`latest.log` 与 crash report。
4. 修复优先走运行时探测（SBM 模式），避免为 Sodium 增加编译期硬依赖；只是性能回退（`Sodium-VertexConsumerTracker` 警告）就记到本页，不单开 issue。
