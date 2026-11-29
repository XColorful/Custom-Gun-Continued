> #104 提示词

# 

```
1.20.1, 1.20.4forge, 26.3neoforge枪口火焰位置正常
1.20.2forge, 1.20.2neoforge, 1.21.1forge, 1.21.1neoforge, 1.21.4neoforge, 1.21.11neoforge, 26.1.2neoforge第三人称枪口火焰偏下
26.2neoforge没有第一和第三人称枪口火焰

枪包在D:\Temp-File\tacz_default_gun.jar，测试用tacz:ak47，无配件
需要检查1.20.2forge, 1.21.1forge, 26.2neoforge这几个分支并修复
检查26.2+（原版改成了延迟渲染体系）问题
同时需要检查GunItemPoseCorrection是否有影响
```

# 

I'll investigate the muzzle flash rendering across versions. Let me start by understanding the codebase structure and locating the muzzle flash implementation.

Let me diff the muzzle render and pose correction across versions.

MuzzleFlashRender is byte-identical across 1.20.1/1.20.2/1.21.1, and 26.2/26.3 differ only in the deferred submit API. So the position bug is elsewhere. Let me trace the collector/capture path.

The 1.20.4 branch lives in the same repo and is reported working — let me diff it against 1.20.2 to find the fix.

Let me inspect the actual Minecraft sources via IDEA MCP to see how held items are rendered per version.

More worktrees exist than initially listed. Let me enumerate them and inspect the 1.20.4 vanilla source.

The 26.2 path shows a likely root cause: the flash's deferred delegate re-reads the collector ThreadLocal at flush time, when it's already cleared. Let me verify the vanilla 26.2 submit behavior and diff 1.20.2 vs 1.20.4 item renderer.

Let me check for uncommitted changes in each worktree — a local fix could explain why 1.20.4 behaves differently.

Let me check the upstream TACZ implementation for comparison.

A TACZ checkout was just added. Let me inspect its muzzle flash implementation.

# 

```
tacz仓库
```

# 

I found a strong lead: the AK47 LOD model's `muzzle_flash` node sits ~4.4 bedrock units below the barrel, while the high-poly node is aligned. Let me verify how LOD is selected per version.

Now let me verify the 26.2 submit-collector behavior, since the flash fix depends on whether nested submits work at flush time.

Let me check whether this LOD muzzle-node misalignment is systematic across the pack's guns.

The LOD models' muzzle nodes are inconsistent across the pack, so that's a real data problem. Let me check whether the LOD model parses differently by version (which would explain the version split).

I've found the two root causes. Before changing behavior, I need one decision from you.

**Findings:**
- **Third-person "too low" (1.20.2/1.21.1/1.21.4/1.21.11/26.1.2):** not version-specific code. In third person CGC renders the gun's **LOD model** (`GunLodRenderDistance` default `0` = always LOD), and the default pack's LOD models have misaligned `muzzle_flash` bones. For AK47 the LOD `muzzle_flash` is ~4.4 bedrock units (~0.27 block) **below** the LOD barrel, while the high-poly node is aligned (+0.03). Other guns' LOD nodes are off too, in both directions. First person bypasses LOD, which is why only 3rd person is wrong.
- **26.2 no flash (either person):** `ModelObject.cgc$submitDelegates` runs functional delegates inside the deferred draw callback. At that point `FirstPersonArmHelper`'s collector ThreadLocal is already cleared (so `MuzzleFlashRender.doRender` returns immediately), and a nested submit during the draw phase wouldn't be picked up that frame anyway.
- **GunItemPoseCorrection:** not the cause. It rotates the pose stack *before* `ItemInHandRenderer.renderItem`, so the gun and the captured muzzle-flash pose both include it. It can't create a gun-vs-flash offset.

Confirmed by your retest. I'll document the LOD cause as an issue TODO and fix the 26.2 missing flash now.

Now let me compile the 26.2 core module to verify the change.

# 

```
交接文档我重新放D:\Temp-File了，可能过时了，需要检查跟render/PLAN.md周围文件的时效性，把交接文档里剩余的docs下没有的信息填进去后删掉就即刻
```

# 

The 26.2 compile is running in the background. Meanwhile, let me handle the handoff-doc reconciliation.

# 

```
文档写在core1.20.1分支
```

# 

Docs worktree is now on `core1.20.1`. Let me pinpoint the gaps and add only what's missing.

All referenced docs exist and the missing facts are now recorded. Deleting the handoff file as requested.

While the build runs, let me make sure enabling delegates at submit time won't double-render first-person hands/arms in 26.2.

Good catch — I need to check which effects the 26.2 branch already renders explicitly, to avoid duplicate rendering.

This change would double-render hands/attachments in 26.2, since `_GunModelRender` already submits them explicitly. Reverting the broad change and fixing only the muzzle flash.

My earlier docs note assumed the broad fix; correcting it to match the actual narrow change.

The 26.2 fix is in place (muzzle flash now submits during the submit phase instead of the deferred draw callback); the core build is still running in the background. I'll report the build result when it finishes.

There's a new `#104 Muzzle-offset-fix.md` issue file staged. Let me read it.

找茬已定位，26.2 的修复已写入；`core:compileJava` 仍在后台运行，完成后我会立刻回报结果。

**当前结论**
- **第三人称偏下（1.20.2 / 1.21.1 / 1.21.4 / 1.21.11 / 26.1.2）**：与版本无关。第三人称默认走 LOD（`GunLodRenderDistance=0` 表示总是低模），而默认包 LOD 模型的 `muzzle_flash` 骨骼相对自身枪管偏移：`tacz:ak47` 的 LOD 节点低约 4.4 bedrock 单位（≈0.27 格），高模节点是对齐的；其它枪偏移方向和量都不同。你复测 `GunLodRenderDistance=0` 能复现，已确认。按你的要求记为 Issue TODO，暂不改代码。
- **26.2 完全没有火焰**：`ModelObject.cgc$submitDelegates` 把委托放进 `submitCustomGeometry` 的延迟回调，回调在 flush 阶段执行，`FirstPersonArmHelper` 的收集器已被清空，且此时新增提交也不进本帧。已把 `MuzzleFlashRender` 改为在提交阶段直接提交（不动其他委托，避免和 `_GunModelRender` 里已有的手部/配件显式提交重复渲染）。
- **GunItemPoseCorrection**：不影响。它在 `renderItem` 之前旋转 poseStack，枪与枪口火焰捕获的位姿都包含它，不会产生两者之间的相对偏移。
- **交接文档**：已对照 `PLAN.md` / `b1a` / `26.2` 文档核过时效性，补齐了 1.21.10 仅构建、1.20.1–1.21.11 跨版本完成、26.3 雾/`assignPipeline`/OIT、`isTranslucentHandPass` 等缺失信息，并删除了 `D:\Temp-File\HANDOFF-static-bake-render.md`。

文档改动都在 `core1.20.1` 工作区（当前分支）。等编译结果。

构建通过（`:core:compileJava`，`BUILD SUCCESSFUL`，只有既有的弃用告警）。这一轮的最终状态：

**26.2 枪口火焰（已修，未实机验证）**
- 根因：委托在 `submitCustomGeometry` 的延迟回调里执行，回调到 flush 阶段才跑；此时 `FirstPersonArmHelper` 的收集器已清空，而且 flush 阶段新增的提交不会进入本帧，所以火焰整帧丢失。
- 修法：只改 `MuzzleFlashRender`——在 `render()`（提交阶段）直接调用 `doRender` 提交，不再走 `delegateRender`。
- 我一开始试过“所有委托都改到提交阶段”，但发现 26.2 的 `_GunModelRender` 已经显式提交手部和配件，那样会让它们重复渲染，所以已回退，只保留火焰的窄修。

**第三人称偏下（已确认，未改代码）**
- 就是 LOD：默认 `GunLodRenderDistance=0` 表示总是低模，而默认包 LOD 的 `muzzle_flash` 骨骼与自身枪管不齐（ak47 低约 4.4 bedrock 单位 ≈0.27 格，高模是对齐的；各枪偏移方向和量都不同）。第一人称绕过 LOD，所以只影响第三人称。已按你的要求记成 Issue TODO：[functional-renderers.md](docs/architecture/client/render/functional-renderers.md)、[TODO.md](docs/architecture/client/render/TODO.md)。
- `GunItemPoseCorrection` 不影响：它在 `renderItem` 前旋转 poseStack，枪和火焰捕获的位姿都包含它，不会产生两者间的相对偏移。

**交接文档**
- 已对照 `PLAN.md` / `b1a` / 26.2 文档补齐缺失信息：1.21.10 仅构建未实机、1.20.1–1.21.11 跨版本完成、26.3 雾/`assignPipeline(…, IrisProgram.ENTITIES)`/OIT、`IrisCompat#isTranslucentHandPass` 等；过时的“版本区间注释约定”没有迁入（已被 `PLAN.md` 的新规则取代）。文档改动都在 `core1.20.1` 工作区。
- `D:\Temp-File\HANDOFF-static-bake-render.md` 已删除，并将一处指向它的旧链接改为指向 [b1a-static-bake.md](docs/architecture/client/render/refactor/b1a-static-bake.md)。

**未做 / 待验证**
- 26.2 需要你进游戏确认第一/第三人称火焰；第三人称仍会因 LOD 偏低（火焰已可见，但位置是 LOD 节点的问题）。
- `ShellRender` 与火焰同根因，26.2 的抛壳也可能缺失（已记 TODO；上面按钮就是问这个）。
- 改动未提交，等你 review。

# 

[fork1](#fork1)
[fork2](#fork2)
[fork3](#fork3)

# fork1

```
26.2枪口火焰修复了，这个修复是否能cherry pick到26.3？是否改变26.3已有行为？
```

# 

我把两份文件和 26.3 的执行时序核一下，再回答能不能 cherry-pick、会不会改变行为。

能，而且补丁本质上是干净的；但它**确实会改变 26.3 的执行时机**，所以值不值得套取决于你要不要统一两版的写法。

**能不能 cherry-pick**
可以，无冲突。修复前 26.2 与 26.3 的 `MuzzleFlashRender` 逐字节相同，`ModelObject`、`ClientRenderHelper.FirstPersonArmHelper` 两端也一致；补丁只动 `MuzzleFlashRender`（`renderMuzzleFlash` 不再 `delegateRender`，改为在 `render()` 里直接 `doRender`）。你现在 26.2 文件里把 `doRender` 包了一层 `{ }`，功能不变，套过去时按你的格式保留即可。
如果 26.2 还没提交，就是把这一个文件的 diff 复制到 26.3；提交之后再走 `git cherry-pick` 也一样。

**会不会改变 26.3 已有行为**
会，但只影响“什么时候、按什么顺序提交”，不影响画什么：
- **提交阶段前移**：现在走委托，回调在 `prepareGroup`（prepare 阶段）执行；打完补丁后在模型状态段（submit）直接提交，同一帧、同一个收集器、同样的 `entityTranslucent` + `energySwirl` 两个 RenderType，**不会重复提交**。
- **顺序变化**：`translucentCustomGeometry` 里的插入点会提前到 `super_render` 内（相对手部、文字、激光更早）。有深度测试兜底，通常看不出差别，但第一人称下火焰与手/瞄具的叠放属于需要肉眼确认的部分。
- 不涉及 OIT/模板：RenderType 没变，`OitPipelineSet` 走原RenderType。
- 26.3 现在能正常显示，说明它当前的委托路径能拿到收集器；我静态对比时两端 `prepareGroup` 都会执行 `buildGroup`，所以具体是收集器窗口与 prepare 时机哪一处把它救了回来，我没法只靠代码断言。补丁的好处正是不再依赖这一点——提交阶段收集器一定有效。

**建议**：26.3 不修也能用；如果目标是 26.2/26.3 写法统一、去掉对后端时序的隐式依赖，就套用并做一次第一/第三人称实机确认。你要是选“打到26.3并编译”，我就按你的文件格式改好并跑 `:core:compileJava`。

# 

```
先应用相同修改在26.3我测一下
```

# 

已把相同的改动套到 26.3：`renderMuzzleFlash` 不再走 `delegateRender`，改在 `render()` 里直接 `doRender`（提交阶段提交）。26.2 与 26.3 的 `MuzzleFlashRender` 现在逐字节一致。`:core:compileJava` 正在后台跑，完成后我回报结果，然后你就可以进游戏测了。

26.3 已应用相同修改，编译通过。

- **改动**：`MuzzleFlashRender.renderMuzzleFlash` 不再 `delegateRender`，改为在 `render()`（提交阶段）直接 `doRender`；现在 26.2 与 26.3 的这个文件逐字节一致。
- **验证**：`:core:compileJava` `BUILD SUCCESSFUL`（只有既有的弃用告警），尚未实机。
- **未提交**，等你测。

测试时建议覆盖：第一人称与第三人称各开几枪；有条件的话分别关/开光影各看一次，重点确认火焰出现、位置随枪口、以及第一人称下和手/瞄具的叠放没有明显异常。测完告诉我结果，我再决定是否把 26.3 这条也记进 b1a 的 26.3 小节。

# 

```
26.3开关光影都没问题
```

# 

26.3 确认通过，已把这结果记进 [b1a-static-bake.md](docs/architecture/client/render/refactor/b1a-static-bake.md) 的 26.3 小节（提交时机从委托前移到模型状态段，关/开光影均正常）。

当前状态：
- `26.2neoforge`：`MuzzleFlashRender` 修复，编译通过、你已实测。
- `26.3neoforge`：同一修改，编译通过、你已实测（关/开光影）。
- `core1.20.1`：文档更新（含 LOD Issue TODO、交接文档并入）。
- 三处都**未提交**，等你 review。

提醒一句：这次的修复只解决“火焰不显示”。第三人称“火焰偏低”仍是独立问题——默认 `GunLodRenderDistance=0`（总是低模）时，LOD 模型的 `muzzle_flash` 骨骼比枪管低，和这次改动无关；如果你刚才的 26.3 测试包含第三人称且没设 LOD 距离，那里应该仍会偏低。LOD 的修法还挂在 TODO 里。

# fork2

```
现在修26.2抛壳的问题
```

# 

我来修 26.2 的抛壳。先读 `ShellRender` 的完整实现，确认它与枪口火焰是否同一条委托路径。

`ShellRender` 和枪口火焰是同一条委托路径（`ammoModelObject.render` 在 flush 阶段取不到收集器）。按同样方式改成提交阶段直接渲染。

构建在跑。同时把抛壳修复同步进文档（先读一遍，因为 b1a 在磁盘上被改过）。

26.2 抛壳修好了，构建通过。

**改动**（`D:\Github\Custom-Gun-Continued-26.2neoforge\core\...\renderer\model\ShellRender.java`）
- 根因与枪口火焰相同：`renderShell` 把实际绘制放进 `delegateRender`，而委托要到 flush 阶段才执行，此时 `FirstPersonArmHelper` 的收集器已清空，`ammoModelObject.render(...)` 直接返回。
- 改为在 `renderShell()`（提交阶段）直接遍历 `shellQueue` 调 `renderSingleShell`，不再走委托。
- 抛壳用 `entityCutout`（不透明 + 深度测试），提交顺序不影响遮挡，所以不需要像手部/配件那样额外加显式路径。
- 只改 26.2；26.3 的 `ShellRender` 源码相同，但它的委托路径本来可用（枪口火焰也是“原本能显示、只是提交时机前移”），因此未动。

**验证**
- `:core:compileJava` → `BUILD SUCCESSFUL`（15s，exit 0），只有既有弃用告警。未实机验证。

**文档**
- 现在有两处已过时：`b1a-static-bake.md` 的「其余委托（枪口火焰 / 抛壳 / 文字）仍由 cgc$submitDelegates 在绘制回调里执行」，以及 `TODO.md` 的「抛壳尚未处理」。
- 当前工作区切到了 `1.20.1`，而你说文档写 `core1.20.1`，所以这两处我先没改。等切回 `core1.20.1` 我再补；如果你希望直接写在当前 `1.20.1`（docs 两个分支内容目前一致），也可以。

改动未提交，等你 review。

# fork3

```
火焰和抛壳的问题都已经修了，现在看LOD枪口火焰的位置怎么代码修复，在core1.20.1上实现，同时需要考虑26.2+是否可行
```

# 

Data check: all 64 LOD/high pairs share identical `thirdperson_hand` origins and no rotations in the muzzle chains, so a model-space correction matrix from LOD→high-poly is exact. Let me verify when model paths are populated, then implement.

Implementation plan is clear: compute a model-space LOD→high-poly correction from the two muzzle-flash bone paths (origins verified identical), store it on the LOD model, and apply it when capturing the flash pose. Implementing on core1.20.1 now.

While the build runs, let me rigorously verify the two models' positioning origins match in rotation/scale too (not just translation).

Build passed (`:core:compileJava`, `BUILD SUCCESSFUL`). Let me confirm the final change set and update the task list.

已在 core1.20.1 实现 LOD 枪口火焰位置修正，`core:compileJava` 通过（`BUILD SUCCESSFUL`，仅既有弃用告警）。

**改动（3 个文件）**
- [GunModelObject.java](core/src/main/java/dev/xcolorful/customgun/client/model/GunModelObject.java)：新增 `muzzleFlashCorrection` 字段、getter/setter，以及 `computeMuzzleFlashCorrection(高模, LOD)`。它用 `muzzle_flash` 骨骼路径在模型空间累乘出两个矩阵，修正 = `inverse(LOD) × 高模`。
- [GunDisplayInstance.java](core/src/main/java/dev/xcolorful/customgun/client/resource/instance/assets/GunDisplayInstance.java)：`resetCache()` 里创建完 LOD 模型后计算并挂到 LOD 模型上（资源重载会重算）。
- [MuzzleFlashRender.java](core/src/main/java/dev/xcolorful/customgun/client/renderer/model/MuzzleFlashRender.java)：捕获火焰位姿时右乘修正矩阵；法线按 `(C⁻¹)ᵀ` 同步修正。

**为什么这样是对的**
- 逐把枪核对了 64 组高模/LOD：`thirdperson_hand`、`fixed`、`ground` 三个定位组的完整矩阵**完全一致**，`muzzle_flash` 链上也没有旋转，所以 `W×L×C = W×高模骨骼` 是精确解，不依赖近似。
- 偏移量确实因枪而异：`ak47` LOD 比高模低 4.45 bedrock 单位（≈0.27 格），`db_long` 差 7、`rpk` 差 19、很多枪还有 1~2 格的 Z 偏差——所以只改 Y 不够，这次是三轴一起修。
- 只影响本机玩家自己的第三人称（`isSelf`）；第一人称走 LOD 之外的高模，修正为 `null`，不受影响。

**26.2+ 可行性：可行，且改动量相同**
- `MuzzleFlashRender` 的捕获块（`muzzleFlashStartMark` 里的 normal/pose）在 1.21.11、26.1.2、26.2、26.3 中都存在且结构相同；`GunDisplayInstance` 的 LOD 创建块和 `GunModelObject` 也一致。
- 每个分支只需同样三处：加字段/方法、LOD 创建后挂钩、捕获时应用。26.2 之前改过的“提交阶段直接提交”与这个修正互不冲突（修正发生在捕获矩阵上）。
- 26.2/26.3 的 LOD 同样参与第三人物渲染，因此移植后同样受益。

**未做/待确认**
- 未实机验证；枪包 LOD 数据本身仍不齐，代码以高模为基准，改包数据后修正会自动跟随。
- 改动未提交，等你 review；文档已同步（[functional-renderers.md](docs/architecture/client/render/functional-renderers.md)、[TODO.md](docs/architecture/client/render/TODO.md)）。
- 其他版本尚未改，等你确认是否按上面方式移植。

# 

```
看下能否在低模缺失节点时仍然接上高模的枪口火焰渲染位置？
```

# 

Good question — for a LOD that lacks `muzzle_flash`, I'll attach the flash to an existing positioning node and offset it to the high-poly muzzle position. Let me first check that a safe anchor exists in all LOD models (no geometry/children, visible ancestry).

The pack has exactly this case: `cz75`, `g36k`, `m1866` LODs lack `muzzle_flash` while their high-poly models have it. I'll add a safe fallback: bind the flash to `thirdperson_hand` (verified geometry-free/visible in every LOD) and offset it to the high-poly muzzle. Let me read the current files first (they changed on disk).

Fallback logic added. Compiling core1.20.1 again.

`MuzzleFlashRender` no longer shows in the diff — let me check whether the correction application was moved or reverted.

One robustness fix: detect the real node by graph reachability, not just map presence (the callback can leave an orphan across repeated resets).

可以，已经实现并通过编译。低模没有 `muzzle_flash` 时，现在会自动挂到一个无几何的定位组上，再用同一套修正挪到高模枪口位置。

**改动（core1.20.1，3 个源文件）**
- [GunModelObject.java](core/src/main/java/dev/xcolorful/customgun/client/model/GunModelObject.java)：
    - 新增 `hasMuzzleFlashNode` / `muzzleFlashAnchorPath`；`bindMuzzleFlashFallback()` 在缺骨骼时把 `MuzzleFlashRender` 挂到锚点末端节点。
    - `computeMuzzleFlashCorrection` 改用 **实际锚点路径** 求差，并先检查高模是否真的有 `muzzle_flash`。
- [_GunLoader.java](core/src/main/java/dev/xcolorful/customgun/client/model/_GunLoader.java)：
    - 绑定前记录模型是否真的有该骨骼。注意不能看 `modelMap`，因为 `setFunctionalRenderer` 在节点缺失时会补一个**孤儿节点**；这里用场景图可达性（有父节点或在 `shouldRender` 里）判断。
    - 锚点顺序：`muzzle_flash` → `thirdperson_hand` → `fixed` → `ground`。
- [GunDisplayInstance.java](core/src/main/java/dev/xcolorful/customgun/client/resource/instance/assets/GunDisplayInstance.java)：算完修正后调用 `bindMuzzleFlashFallback()`。

**为什么安全**
- 默认包里正好有 5 把枪的 LOD 没有 `muzzle_flash`：`cz75`、`g36k`、`m1866`、`m320`、`rpg7`。前 3 把高模有该骨骼 → 会挂到 `thirdperson_hand` 并修正到高模枪口；后 2 把高模也没有 → 仍不渲染。
- 全量核对了所有 LOD：`thirdperson_hand` 都存在、无方块、无子节点、祖先链没有 `visible:false`；高模/LOD 的 `thirdperson_hand`、`fixed`、`ground` 完整矩阵完全一致（含上述 5 把），所以 `锚点⁻¹ × 高模骨骼` 是精确解。
- 锚点只替换该叶子节点，不会少画枪体；第一人称仍走 `muzzle_flash` 正常路径。

**26.2+ 可行性**
同样可行：三处改动在 1.21.11 / 26.1.2 / 26.2 / 26.3 都有对应位置，`MuzzleFlashRender` 的捕获块结构一致，26.2 提交阶段直提与本次修正不冲突。

**待确认**
- 未实机验证；改动未提交。
- 文档已同步：[functional-renderers.md](docs/architecture/client/render/functional-renderers.md)、[TODO.md](docs/architecture/client/render/TODO.md)。
