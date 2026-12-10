> #111 提示词

# 

```
读CGC Issue #111 说明，
- TaCZ前置SBM Issue 17 描述了该问题并标记已解决，1.21.1分支有相关提交
- EMF最新几个提交明确标记了解决该兼容性问题

目前IDEA打开了1.21.1和26.4来浏览源码，core1.20.1分支仅用于记录文档

现需要在core1.20.1 docs/architecture/client/render/下加一页Sodium兼容性说明，需要包含以下内容来辅助后续开发：
- Sodium改了什么，如何找Sodium改了什么（避免后续重复浪费时间研究这个问题）
- Sodium做这个修改是干什么用，有什么优化，是否需要跟上，涉及哪些部分的渲染
- 已有其他模组做了什么适配
- 适用于哪个Sodium版本，Modrinth上发布的版本涉及CGC哪些分支
- 若未来真的新增了单独的兼容性问题，则在CGC Issue #111建sub issue以公开明示
```

# 

我先读现有的 Issue #111 草稿、相关记忆和文档结构，再对照 SBM/EMF/Sodium 源码。

我已完成事实核对：Sodium 0.8.14 的 `sodium$` 改名、SBM 2.6.4 / EMF 3.3.16 的适配方式、各分支 Sodium 版本都确认了。现在写文档。

文档已写好：[sodium-compatibility.md](docs/architecture/client/render/sodium-compatibility.md)，并在 [render/Home.md](docs/architecture/client/render/Home.md) 导航表里加了入口。

核心结论：

- **实际破坏点**是 Sodium 0.8.14 把 API 方法统一加了 `sodium$` 前缀（`push` → `sodium$push` 等），并顺带改了 `ModelQuadView` / `BakedQuadView` 的访问器。旧编译产物运行到调用点直接 `NoSuchMethodError`；0.8.14-beta.3 起 Sodium 还在 `neoforge.mods.toml` 把 `simplebedrockmodel (,2.6.4)` 标成 incompatible，直接禁止启动。
- **CGC 不受影响**：全仓库没有 `net.caffeinemc.*` / `VertexBufferWriter` 引用，枪械几何走自建 `BakedMesh`，不走 Sodium 的快速通道；#111 的 1.21.1 / 26.3 / 26.4 实机组合也都没复现。
- 文档里给了排查捷径（API sourceset、mixin 目录、tag 命名、`git log -S`、`javap`、`Sodium-VertexConsumerTracker` 日志），以及 SBM 2.6.4「反射探测 + 隔离 source set」和 EMF 3.3.16「反射桥接 + 回退」两套适配做法。
- 版本快照：1.21.1 自 0.8.14-beta.1 起、26.2 自 0.9.4-beta.1、26.3/26.4 自 0.9.4 起含改名；1.21.11 与 26.1.2 当前发布版仍是旧签名，后续 Sodium 移植时要复核。

改动未提交，按项目规则等你 review。

# 

```
你说的Sodium在mods.toml里给SBM标记了不兼容是否有源码仓库提交证明？什么时候提交的，是否有Issue通知？这个不能确保Sodium会自己发现不兼容或写进Sodium的mods.toml，需要补到文档里

CGC仓库加其他模组依赖的前提是跨版本性不小于CGC，例如：
- 加速渲染官方无1.20.1之后的版本，且该开发者以明确不使用AI为宣传，从支持版本和生产力角度都不足以追上像JEI、Sodium、EMF这些实时跟进且全版本支持的模组，并且MC26.2+延迟渲染是另一套渲染体系
- 如果引入这个模组，会卡住CGC跟进MC版本，则不引入该兼容，由支持版本/跨版本能力弱的模组自行写兼容来支持不掉版本（CGC/JEI/Sodium/EMF）的这类模组

CGC如果优化渲染，假设加编译期依赖，则是否能进一步提升性能？或者Sodium的写法是否能帮助CGC1.21.1/26.2+来直接写内存？是通过调用Sodium还是CGC自己实现？
```

# 

我先去 Sodium 仓库找那条 `simplebedrockmodel` 约束的提交来源和日期，同时确认 CGC 两条渲染路径的实际代码。

Sodium 那条约束确实有提交可查：`5c388d29`（douira，2026-11-28），只在 `1.21.1/stable`，没有关联 Issue/PR。我把证据链和依赖原则补进文档。

**1. Sodium 给 SBM 加约束的源码证据**

有提交，但没有任何公开通知：

- 提交 [`5c388d29`](https://github.com/CaffeineMC/sodium/commit/5c388d29cc523b8fc482b716361e8b6ab9eda833)，作者 douira，时间 2026-11-28 22:14 +0100，提交信息只有 `Update constraints`，只存在于 `origin/1.21.1/stable`。
- 同一提交里加了 `modId = "simplebedrockmodel"`、`type = "incompatible"`、`versionRange = "(,2.6.4)"`，附带 iris / iceberg / veil 的约束。
- 首个包含它的发布是 `0.8.14-beta.3`；`0.8.14` / `0.8.15` 保留该约束，理由改成「更新 TaCZ 内嵌的 simplebedrockmodel」。
- 该提交没有关联 Issue/PR，Sodium 仓库搜 `simplebedrockmodel` / `tacz` 也是 0 结果。也就是说，这条约束是 Sodium 手动补的，不是自动检测；不能指望它替 CGC 发现或声明不兼容。

这一点已补进文档（含提交链接），并写明结论：CGC 的兼容状态要自己测、自己记录，必要时在 CGC 自己的 `neoforge.mods.toml` / 发布说明里声明。

**2. 兼容依赖原则**

文档新增「兼容依赖原则」：对方跨版本支持不弱于 CGC 才考虑加依赖（JEI/Sodium/EMF 这类实时跟进、全版本覆盖的），否则不引依赖、不主动适配，由对方自行适配 CGC；AR 作为反例写明（无 1.20.1 之后官方版本、不使用 AI、26.2+ 延迟渲染是另一套体系）。这条规则也存进了记忆，后续方案会默认遵守。

**3. 性能问题**

先说现状：

- **1.21.1**：静态几何已经烘焙进自建 `VertexBuffer`，每帧只绑定绘制，顶点不上传；只有动态部件、粒子等逐帧发射。
- **26.4**：`BakedDrawSink` 默认把常驻 `GpuBuffer` 挂进原版 `Custom` 组直接绘制（`GPU_RESIDENT_26_2 = true`）；只有开光影、`sortOnUpload` 或拿不到组时才退回 `BakedMesh.replay`。26.3 因 `StagedVertexBuffer` 改版，这套接线要重做。

所以 Sodium 的快速通道能帮的只有 **replay 兜底 + 逐帧动态顶点** 两处，枪体静态几何已经没有可省的空间。

技术上可行：26.4 的 `CustomGeometryRenderer` 拿到的是 `StagedVertexBuffer` 里的原版 `BufferBuilder`，Sodium 的 `BufferBuilderMixin` 让它实现了 `VertexBufferWriter`；`sodium$tryOf(buffer)` 命中后，把「姿态变换后的顶点」一次性 `sodium$push`，省掉每顶点最多 7 次接口调用。这属于**调用 Sodium**，不是 CGC 自己写内存。

- 加编译期依赖本身不会解锁更快路径，只省掉反射开销；代价是要按 Sodium 版本隔离（0.8.14 前后签名不同，1.21.11 / 26.1.2 又没改名）并处理无 Sodium 启动，收益只在兜底路径，不值得。
- CGC 自己实现等价物，就是 mixin 进 `BufferBuilder` / `ByteBufferBuilder` 内部按 MC 版本对齐字段，等于重写 Sodium 那一层，且同样只覆盖兜底路径。
- 真要做的顺序：先用 `ClientRenderProfiler.countReplayDraw` 证明回放占帧时间，再在 `client/compat/sodium` 用运行时探测接 `sodium$tryOf` / `sodium$push`（SBM/EMF 模式），不动主渲染路径。

文档已更新：[sodium-compatibility.md](docs/architecture/client/render/sodium-compatibility.md)。

# 

```
编译器依赖的策略写的有问题：
- CGC目前环境尚未引入其他mod，对编译期引入的mod在CGC跨版本架构前身BattleRoyale已有写法：AbstractCompatMod，便于管理多compat mod，但写法性能可以考虑进一步提升
- SBM无版本抽象层，BR和CGC标准的写法是CustomGun.getMcRegistry().isModLoaded()，跨版本架构优先于单版本单平台模组写法，文档里把这个不规范的不提及CGC标准写法的isModLoaded换掉
- 模组依赖原则写到Mod compat framework.md里，看git工作区我已经开了二级标题，按照文档相同的简洁度和表述方式把这个规则写上，只有跨版本严格大于CGC的才会内置，并说明后面展示的是不引入仓库编译期的兼容写法；sodium这个文档里链接过去而不再复述
```

# 

我先看 BR 的 `AbstractCompatMod` 写法和你在 `Mod compat framework.md` 里新开的二级标题。

`AbstractCompatMod` 和 CGC 标准的 `getMcRegistry().isModLoaded()` 都确认了。现在把规则写进兼容框架文档，并把 Sodium 页改成链接。

已按你的三点改完：

1. **依赖原则进 wiki**：[Mod compat framework.md](docs/wiki/developer/Mod%20compat%20framework.md) 的「依赖原则 / Dependency Policy」写成——只有跨版本支持严格强于 CGC 的模组才允许在主仓库内置；其余一律不引仓库编译期依赖，后文展示的就是这类由扩展模组承接的写法。

2. **Sodium 页只留链接**：删掉了原来复述的依赖原则段落；「真要接入时」改为指向 wiki 的「依赖原则」。

3. **换成 CGC 标准写法**：加载检测改为 `CustomGun.getMcRegistry().isModLoaded(MOD_ID)`；补充了 BR 的 `AbstractCompatMod` 模式（`checkLoaded()` → `onModLoaded()`，便于管理多个 compat，性能写法可再优化），并注明 SBM 没有版本抽象层，其探测写法只作参考、不是 CGC 标准。

依赖原则也同步更新进了记忆（严格强于才内置、检测走 `getMcRegistry().isModLoaded`、compat 管理用 `AbstractCompatMod`）。

当前改动都还在工作区，未提交：

- `docs/wiki/developer/Mod compat framework.md`（含你已加好的二级标题和版本号）
- `docs/architecture/client/render/sodium-compatibility.md`
- `docs/architecture/client/render/Home.md`
