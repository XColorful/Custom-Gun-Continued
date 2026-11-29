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
