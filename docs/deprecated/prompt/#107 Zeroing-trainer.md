> #107 提示词

# 

```
现在CGC Compat Shader的IrisCompatMixin需要补跟BattleRoyale一样的注册，git工作区已补当时BattleRoyale的写法
直接用irisApi调用不过，看下是否用等价写法换掉
以及看CGC IrisCompat里registerRenderPipelines在11/17新增的注释，一并处理
```

# 

我先定位两个仓库里的 IrisCompat/IrisCompatMixin 与 BattleRoyale 的写法。

现在改 mixin：把两处 irisApi 直调换成 `IrisPipelines.assignPipeline` + `ShaderKey`，并补上 11/17 注释要求的 `DEBUG_TRIANGLE_FAN → BASIC`（带重复派发保护）。

改完了，只动了 [IrisCompatMixin.java](core/src/main/java/dev/xcolorful/cgccompat/shader/client/mixin/iris/IrisCompatMixin.java)。

**等价写法（BattleRoyale 那套）**

现在四条注册全部是 `IrisPipelines.assignPipeline(pipeline, ShaderKey)`：

| 管线 | 原写法 | 现写法 |
|---|---|---|
| `SOLID_OPAQUE_COLOR_PIPELINE` | （工作区已补） | `ShaderKey.BASIC_COLOR` |
| `SOLID_TRANSLUCENT_COLOR_PIPELINE` | （工作区已补） | `ShaderKey.BASIC_COLOR` |
| `LASER_BEAM_PIPELINE` | `IrisProgram.BEACON_BEAM` | `ShaderKey.BEACON` |
| `LASER_BEAM_ENTITY_PIPELINE` | `IrisProgram.EMISSIVE_ENTITIES` | `ShaderKey.ENTITIES_EYES` |

`IrisApi.assignPipeline` 内部是 `ShaderKey.findBestMatch(pipeline, ProgramId.fromAPI(...))`，而 `findBestMatch` 用 `==` 比较顶点格式**实例**：CGC 的 `POSITION_COLOR_TEX_LIGHTMAP` 和 `ShaderKey.BEACON` 用的 `BLOCK` 是同元素的两个对象，匹配不上就退化到「program 相同」的兜底并刷 Iris 警告，最坏情况返回 null。`ShaderKey.BEACON` / `ENTITIES_EYES` 是我从 1.21.6 用的 Iris 1.9.6 jar 里核对的（`BEACON` → `ProgramId.BeaconBeam`，`ENTITIES_EYES` → `ProgramId.SpiderEyes`，即原 `EMISSIVE_ENTITIES` 的映射），直接给 key 不再经过匹配。

**11/17 注释的另外两条要求**

- 目镜 INVERT 圆 → `RenderPipelines.DEBUG_TRIANGLE_FAN` 派 `ShaderKey.BASIC`（Iris 只映射了 `DEBUG_LINE_STRIP`；本分支 `_AttachmentModelRender` 画的正是 `RenderType.debugTriangleFan()`）。
- 防重复派发：`assignPipeline` 对已有映射抛 `IllegalStateException`，所以先 `IrisPipelines.getPipeline(null, …) == null` 再派，Iris 正式版将来补上这条映射时不会崩。

`./gradlew :core:compileJava --offline` 通过；没有进游戏实测，`Missing program` 是否消失、激光在光影下表现如何还需要你实机看一眼。CGC 侧 `IrisCompat` 的 11/17 注释本身没有失效，未改动；其它版本分支（1.21.10、26.x）的 `DEBUG_TRIANGLE_FAN` 绑定按注释仍待补。

# 

```
用IrisApi.assignPipeline和IrisPipelines.assignPipeline哪个比较合适？BattleRoyale当时开发的时候没有Agent技术来细读Iris结构，可能不是最优写法；以及javadoc是否可以增量更新而不删掉已有内容（方便cherry pick到高版本时无冲突）？
```

# 

我先核实一下 IrisApi 那条路径到底可能在哪儿出问题，再回答取舍问题；javadoc 我按最小增量改。

两个问题都值得按证据来定。我先把 javadoc 改成纯增量（恢复原文，只在 `</ul>` 前追加新条目）。

**一、用哪个更合适：这个模块用 `IrisPipelines`，但不是因为 `IrisApi` 一定跑不通**

我反编译了项目锁定的 Iris 1.9.6 jar，两者其实是同一条路，区别只在中间一步：

- `IrisApi.assignPipeline(p, IrisProgram)` → `IrisPipelines.assignPipeline(p, ShaderKey.findBestMatch(p, ProgramId.fromAPI(program)))`
- `IrisPipelines.assignPipeline(p, ShaderKey)` → 直接 `coreShaderMap.put(...)`，重复映射抛 `IllegalStateException`
- `findBestMatch` 用 `==` 比较**顶点格式实例**，匹配不上时退化成「program 相同」的兜底并发 `warn` 日志，最后找不到返回 `null`（Iris 随后会报 Missing program）

四条管线在 1.21.6 的实际结果：

| 管线 | 顶点格式 vs key | IrisApi 的结果 |
|---|---|---|
| solid opaque/translucent | `POSITION_COLOR` 与 `BASIC_COLOR` **同一实例** | 精确匹配，干净 |
| `LASER_BEAM_PIPELINE` | `POSITION_COLOR_TEX_LIGHTMAP` ≠ `BEACON` 用的 `DefaultVertexFormat.BLOCK`（同元素、不同对象，MC 源码确认） | 退化到 program 兜底 → 仍是 `BEACON`，但刷警告 |
| `LASER_BEAM_ENTITY_PIPELINE` | `NEW_ENTITY` ≠ Iris 自建的 `IrisVertexFormats.ENTITY` | 兜底 → `ENTITIES_EYES`；但它和 `ENTITIES_EYES_TRANS` 同 program，靠枚举顺序选中，脆 |
| `DEBUG_TRIANGLE_FAN` | `POSITION_COLOR` | **会挑成 `BASIC_COLOR`，不是注释要求的 `BASIC`** |

所以对照你说的「irisApi 调用不过」：我在字节码里没找到会硬失败的点（`IrisApi.getInstance()` 也只是反射读一个静态单例，启动期安全），最像是兜底匹配带来的警告/选错表，而不是抛异常——这点我没法实机复现，先按事实说清楚。

我的取舍建议：

- **能明确指定 key 的兼容模块用 `IrisPipelines`**。这个模块本来就依赖 Iris 内部（`HandRenderer`、`ShadowRenderingState`、`FullyBufferedMultiBufferSource`），且每个 MC 版本一个分支、Iris 锁版本，内部 API 变动会以编译错误的形式暴露在对应分支上，可接受。而且 `DEBUG_TRIANGLE_FAN → BASIC` 这条用 `IrisApi` 根本表达不出来。
- **只能用公开 API 的场景（例如不锁版本的第三方 mod）才用 `IrisApi`**。它的价值是 `api.v0` 的稳定性，代价就是 `findBestMatch` 的模糊匹配；对 solid color 这类格式实例完全一致的管线它是干净的。

BattleRoyale 的写法不算错，只是它只覆盖了「格式恰好一致」的场景；激光这种格式对不上的情况，直接给 `ShaderKey` 才是确定的那条。如果你更在意少依赖内部包，也可以混合（solid 用 `IrisApi`，其余三条用 `IrisPipelines`），但两套机制并存不划算，我倾向统一。

**二、javadoc 已改成纯增量**

我把刚才重写过的几行恢复成原文（`把 CGC 的激光束管线…`、`派成 BEACON_BEAM…` 一字未动），新内容全部追加在原 `<ul>` 末尾；现在 `git diff` 的 javadoc 那段只有 `+` 行，没有 `-` 行，cherry-pick 到高版本时只要对方没动这段尾部就不会冲突。方法体那一段仍会冲突（本来就是按版本各写一份），私有方法名从 `cgcc$assignLaserPipelines` 改成了 `cgcc$assignRenderPipelines`——如果你想连这一行都尽量少动，可以改回原名，告诉我就行。

`./gradlew :core:compileJava --offline` 通过；仍未进游戏验证 `Missing program` 是否消失。

# 

```
CGC 1.21.10似乎没再用DEBUG_TRIANGLE_FAN了，继续检查后续分支是否都复用同一个IrisCompatMixin写法，应该查1.21.6调用DEBUG_TRIANGLE_FAN的地方，然后看后续版本是否改成别的，进而不同适配
```

# 

我按版本逐个核对：先看 1.21.6 那处 INVERT 圆的调用点在后续版本变成了什么，再看各分支的 IrisCompatMixin 现状。

1.21.10 其实还在用同一处 `RenderType.debugTriangleFan()`。我再核对各分支的改动状态和 26.2/26.3 的派生管线细节。

各分支的 mixin 基本是同一份；现在关键是每个版本锁定的 Iris 里这些内部符号是否还在、以及 `DEBUG_TRIANGLE_FAN` 是否已被 Iris 自己映射。我逐个核对 jar。

各版本 MC 侧调用点已确认：1.21.10 仍是 `RenderType.debugTriangleFan()`，1.21.11–26.1.x 是 `RenderTypes.debugTriangleFan()`，26.2/26.3 是 `bakePipelineState(...)`。现在逐个编译五个分支，看同一份 mixin 是否真的都能过。

五个分支都能编译。再确认两件事：这些提交是谁产生的（1.21.10/1.21.11/26.1.x 已是 HEAD 内容，26.2/26.3 还是工作区改动），以及 26.3 的 OIT 管线是否也需要派。

核对结果：**1.21.10 其实还在用 `DEBUG_TRIANGLE_FAN`**，后续版本也没有换成别的管线，只是调用形式变了，最终都落到 `RenderPipelines.DEBUG_TRIANGLE_FAN` 这一个 base 实例上，所以五个分支复用同一份注册是对的。

**各版本的调用点**

| 版本 | CGC 侧写法 | 实际管线 |
|---|---|---|
| 1.21.6 / 1.21.10 | `RenderType.debugTriangleFan().draw(...)`（`_AttachmentModelRender:435`） | base `RenderPipelines.DEBUG_TRIANGLE_FAN` |
| 1.21.11 / 26.1.x | `RenderTypes.debugTriangleFan().draw(...)` | `RenderSetup.builder(RenderPipelines.DEBUG_TRIANGLE_FAN)`，仍是 base |
| 26.2 / 26.3 | `bakePipelineState(RenderTypes.debugTriangleFan())` | 修饰器链 `apply` 出的实例；修饰器栈为空时原样返回 base |

26.2/26.3 的派生实例：我查了 Iris 的字节码，`PipelineMixin` → `RenderPipeline#toBuilder()` → `PipelineBuilderMixin.build()` → `IrisPipelines.copyPipeline(old, new)`，映射会在派生时复制，所以派 base 就能覆盖派生实例，和 CGC 里 11/17 注释的判断一致。26.3 的 `RenderPipelines` 已换成 renderpearl 类型，Iris 1.11.7 也跟着换了类型，签名一致。

**Iris 各版本内部符号**

锁定的 1.9.7 / 1.10.7 / 1.10.9 / 1.11.4 / 1.11.7 里，`IrisPipelines.assignPipeline/getPipeline/copyPipeline` 和 `ShaderKey.BASIC/BASIC_COLOR/BEACON/ENTITIES_EYES` 全部存在，且 `IrisPipelines` 里 `DEBUG_TRIANGLE_FAN` 的引用数都是 0——目前 guard 不会跳过注册；注释里说的「26.3 dev 分支补了映射」在 1.11.7 正式版里还没有。

**编译与仓库状态**

`./gradlew :core:compileJava --offline` 五个分支全部 BUILD SUCCESSFUL。不过仓库状态需要你留意：

- 1.21.10、1.21.11、26.1.x 的 mixin 改动**已经在 HEAD 提交**（作者 XiaoColorful，今天 20:37，仅该文件 +25/−5），不是我提交的，应该是你那两个 fork 会话做的。
- 26.2、26.3 仍是**工作区改动**：只补了 `import net.minecraft.client.renderer.RenderPipelines;`，也就是说它们的 HEAD 里正文引用了这个类却没有 import、单独 checkout 编译不过；工作区加上后能过。

**一个残留不确定项**：26.3 的 `RenderTypes.DEBUG_TRIANGLE_FAN` 还挂了 `OIT_DEBUG_TRIANGLE_FAN`，而 Iris 1.11.7 里没有任何 OIT 相关代码。如果 26.3 的 OIT pass 真的会用那套管线绘制这个圆，它仍是未映射的；目前我没有证据表明 CGC 这条路径会走 OIT，所以没改，值得以后实机确认。

# 

```
26.3三个挡位（safe, basic, unlimited）的改进透明显示在瞄具模板测试下看起来都没什么问题，这个OIT是否不需要处理？
```

# 

我先看清 26.3 里 OIT 管线在什么条件下被选中，以及瞄具这条绘制路径是否会走到它。

OIT 是否真的会被触到，取决于 `bakePipelineState` 派生出的 RenderSetup 有没有保留 OIT 管线集；我确认一下这条链。

对，**OIT 不需要处理**，而且不该给它注册 ShaderKey。你的三挡位测试结果和我查到的代码路径是一致的：

**这条圆的真实走向（26.3）**

1. `DEBUG_FILLED_SNIPPET` 带 `BlendFunction.TRANSLUCENT`，所以 `bakedRenderType.hasBlending()` 为 true，`SubmitNodeCollection.submitCustomGeometry` 会把它提交进 `translucentCustomGeometry`；开启改进透明时，该阶段就是 `oitTranslucent`。
2. `bakePipelineState` 派生 RenderSetup 时经 `NeoClientAccessTransformer.new_RenderSetup` 复制，`oitPipelineSet` 是原样保留的，所以三个 `OitStage` 实际用 `OIT_DEBUG_TRIANGLE_FAN` 的 depth bounds / transmittance / accumulate 三条管线绘制。
3. Iris 26.3 里完全没有 OIT 概念（jar 中 0 处 OIT 引用）。`MixinShaderManager_Overrides.redirectIrisProgram` 查到 `IrisPipelines.getPipeline` 为 null 时，把它加进 `missingShaders`、打一条日志（`minecraft` 命名空间是 fatal 级），**不设置返回值**，于是继续用 vanilla 编译管线绘制。

所以三个挡位下看到的是 vanilla 的 OIT 着色器在画这个模板圆——这恰恰是正确的：那三条管线是 OIT 合成 pass 专用的，Iris 若把任何 `ShaderKey` 派上去，会拿普通 program 顶掉合成着色器，反而可能污染 accumulate / transmittance 缓冲。vanilla 回退 + 一次性日志是这里最合适的结果。

**唯一代价**是开光影且改进透明开启时，日志里每个未映射的 OIT 管线各出现一次 Missing program（三条），不影响功能。26.2 没有 OIT，不存在这个问题。

如果以后想减少这条日志，也不要通过派 ShaderKey 来解决；除非 Iris 自己引入 OIT 支持，否则保持现状即可。

# 

```
目前26.3开光影时会提示不能用改进透明，以及目前OIT相关排查，在core1.20.1分支docs/architecture/client/render下找个位置补上
```

# 

已补在 core1.20.1 检出的渲染文档目录里，改动都在 `D:\Github\Custom-Gun-Continued`。

**新增**：[26.3-iris-improved-transparency.md](../Custom-Gun-Continued/docs/architecture/client/render/26.3-iris-improved-transparency.md)

内容按「一处写全、别处只链接」组织：

1. **开光影时改进透明不可用**——Iris 1.11.7 的 `MixinDisableFabulousGraphics#iris$disableFabulousGraphics` 在光影启用时把 `Options#improvedTransparency` 置 `false` 并把 Graphics Preset 改成 `CUSTOM`，所以光影下 OIT 路径根本不运行。
2. **无光影、改进透明开启时的路径**——`hasBlending()` → `translucentCustomGeometry` →（改进透明时即 `oitTranslucent`）→ `executeOit` 按三个 `OitStage` 用 `RenderType` 的 `OitPipelineSet`；`bakePipelineState` 经 `new_RenderSetup` 保留了 `oitPipelineSet`，所以目镜 INVERT 圆走 `OIT_DEBUG_TRIANGLE_FAN` 的三条管线。
3. **Iris 对未映射管线的处理**——`MixinShaderManager_Overrides#redirectIrisProgram` 加进 `missingShaders`、记日志（minecraft 命名空间为 fatal 级）后保持 vanilla 编译管线；并写明**不要**给 OIT 管线派 `ShaderKey`，否则会顶掉 OIT 合成着色器。
4. **验证与源码位置**——三挡位实机测试记录、26.2 无 OIT、反编译源路径与 Iris jar 版本。

**顺带的两处一行链接**：

- [Home.md](../Custom-Gun-Continued/docs/architecture/client/render/Home.md) 导航表新增一行；
- [26.3-rendering-differences.md](../Custom-Gun-Continued/docs/architecture/client/render/26.3-rendering-differences.md) 的 `OitPipelineSet` 条目加了一行指向新文档，不重复内容。

改动未提交。另外该检出里还有一个已暂存的 `docs/deprecated/prompt/#107 Zeroing-trainer.md`（本次对话记录，不是我写的），提交时注意别把它一起带上。
