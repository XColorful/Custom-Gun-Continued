> #113 提示词

# 

```
CGC第一人称手臂渲染位于ClientRenderHelper#renderFirstPersonArm
目前未包含手臂盔甲（通常是chestplate）的渲染，看下怎么加上
需要同时看1.21.4和26.2的写法，在1.21.4和26.2实现相同结构并编译，效仿已有注释写法使core1.20.1包含新增1.21.4和26.2内容
```

# 

I'll start by reading the issue doc and the cross-version render conventions, then locate `renderFirstPersonArm` in all three worktrees.

Now I'll read the three `ClientRenderHelper` implementations to compare.

I need to see the rest of core's method and the vanilla first-person/armor rendering APIs for each version. Let me load the IDEA tools.

Now I understand the vanilla path. Let me check CGC's existing mixin conventions and the 26.2 submit API.

There's already a `RenderLayerAccessor` mixin. Let me read it and its usages.

I have the vanilla paths worked out. Let me verify a couple of remaining field names before editing.

Now I'll implement in 1.21.4: add the accessor mixin, then the armor rendering helper and call.

Now the same structure in 26.2.

Let me check the changed files for compile errors in both worktrees.

Compile errors are clear (only pre-existing javadoc ones). Now let me compile both branches.

While those compile, I'll back-fill core1.20.1 with the commented 1.21.4/26.2 code.

Both version branches compiled successfully. Let me confirm the 1.21.4 build actually recompiled, and check core's file problems.

Core file is clean. Now compile core1.20.1.

All three branches compile. Let me do a final review of the core comment blocks.

Let me document the known 26.2 pipeline-state caveat and add the accessor import note in core.

已完成。三个 worktree 都通过 `:core:compileJava`。

## 改动

**1.21.4** — [ClientRenderHelper.java](../Custom-Gun-Continued-1.21.4neoforge/core/src/main/java/dev/xcolorful/customgun/client/util/ClientRenderHelper.java)
- `renderFirstPersonArm` 在画完手臂后调用新增的 `renderFirstPersonArmArmor(...)`，走 `MultiBufferSource`。
- 新增 [EntityRenderDispatcherAccessor.java](../Custom-Gun-Continued-1.21.4neoforge/core/src/main/java/dev/xcolorful/customgun/client/mixin/renderer/EntityRenderDispatcherAccessor.java) 暴露 `equipmentAssets`，并在 `customgunclient.mixins.json` 注册。

**26.2** — [ClientRenderHelper.java](../Custom-Gun-Continued-26.2neoforge/core/src/main/java/dev/xcolorful/customgun/client/util/ClientRenderHelper.java)
- 同样结构的 `renderFirstPersonArmArmor26_2(...)`，在 `submitCustomGeometry` 之外以提交阶段调用，走 `SubmitNodeCollector`。

**core1.20.1** — [ClientRenderHelper.java](core/src/main/java/dev/xcolorful/customgun/client/util/ClientRenderHelper.java)
- 按现有 `[1.21.4, 26.2)` / `[26.2, )` 注释写法收录两版实现、调用点、所需 import 与 mixin 说明；1.20.1 的实机路径不变。

## 实现要点

- 装备贴图、皮革染色、盔甲纹饰都由装备资产描述，所以直接复用原版 `EquipmentLayerRenderer`，没有自己拼贴图。
- 只画胸甲对应的那只手臂：把烘出来的手臂 `ModelPart` 包成 `Model.Simple`，并烘在**私有**盔甲模型里。26.2 的 `ModelFeatureRenderer.prepareModel` 会在绘制阶段调 `PlayerModel#setupAnim`，把 body/双臂重新设为可见；共享的原版盔甲模型也会在提交与绘制之间被其他玩家改写，所以不能直接改原版模型的可见性。
- 1.21.4/26.2 的玩家盔甲宽臂、窄臂共用同一份手臂几何，无需判断 slim。
- 缓存按 `Minecraft#getEntityModels()` 实例判断，资源重载后会自动重烘模型与重建 `EquipmentLayerRenderer`。

## 未验证 / 需要注意

- 没有进游戏实测（本次只做了编译验证）。
- 26.2 的盔甲层经 `submitModel` 提交，其 RenderType 没有走 `bakePipelineState`；**开镜模板测试生效时盔甲不会被镜片遮罩**，这点已在代码注释里标明，需要实机确认影响。
- 按项目约定未提交，请 review。

# 

```
你漏了1.20.1的实现，并不需要把import加注释到1.20.1，只需要把实现部分加注释留着就行
1.21.4测试模板正常挡住
26.2测试盔甲确实没被模板给挡住，这个有什么办法？
```

# 

我先看 1.20.1 的盔甲渲染 API 和 26.2 的提交接口，再补 1.20.1 实现并解决模板问题。

1.20.1 的盔甲层 API 已确认。现在补 1.20.1 实现、去掉注释 import，并用包装提交器给 26.2 烘焙模板状态。

已补上 1.20.1 的实现，并处理了 26.2 的模板问题。三个分支都编译通过。

## 1.20.1（core 实机实现）

[ClientRenderHelper.java](core/src/main/java/dev/xcolorful/customgun/client/util/ClientRenderHelper.java)

- 在 `[1.20.1, 1.21.4)` 区间的 `sleeve.render` 之后调用 `renderFirstPersonArmArmor(...)`。
- 1.20.1 没有装备资产，所以：
    - 新增 [LivingEntityRendererAccessor.java](core/src/main/java/dev/xcolorful/customgun/client/mixin/renderer/LivingEntityRendererAccessor.java)，从 `PlayerRenderer` 的 `layers` 里取 `HumanoidArmorLayer`；
    - 用它 public 的 `getArmorResource(...)` 解析贴图（包含 Forge 的 `getArmorTexture` hook，能正确处理带命名空间的材料名）；
    - 按原版 `renderArmorPiece` 的顺序自己渲染单臂：皮革染色 + overlay、盔甲纹饰（trim atlas sprite）、附魔光效；
    - 模型只 `bakeLayer(PLAYER_OUTER_ARMOR)` 后直接 `ModelPart.render`，不经过 `HumanoidArmorModel.renderToBuffer`（它默认 `young = true`，会套一层婴儿缩放）。
- 已按你的要求去掉 core 里的注释 import；1.21.4 / 26.2 只保留实现部分作为注释。

## 26.2 模板问题

原因：26.2 的模板测试是**跟着管线走**的，而 `EquipmentLayerRenderer` 自己 `RenderType.create(...)` 出盔甲层 RenderType，没有 `bakePipelineState` 的入口；延迟绘制时拿不到提交时的模板状态。

做法：新增 [BakedSubmitNodeCollector.java](../Custom-Gun-Continued-26.2neoforge/core/src/main/java/dev/xcolorful/customgun/client/util/BakedSubmitNodeCollector.java)，在 `renderFirstPersonArmArmor26_2` 里包住事件传入的 `SubmitNodeCollector`：

- `order(n)` 返回包装后的 `OrderedSubmitNodeCollector`；
- 它的 `submitModel(...)` 把参数里的 `RenderType` 先过一遍 `ClientRenderHelper.bakePipelineState(...)`，再交给真实提交器；
- 其余提交方法原样转发，NeoForge 的两个扩展方法保持接口默认空实现（这个包装只用于盔甲层这一次提交）。

这样盔甲的 base 层、染色层、纹饰和 glint 都会携带当前模板状态，开镜时应当和手臂一样被镜片挡住。core1.20.1 里对应的 26.2 注释实现也已同步为 `BakedSubmitNodeCollector.wrap(collector)`。

## 验证

- `core1.20.1`、`26.2`：`:core:compileJava` 通过（1.21.4 无改动，UP-TO-DATE）。
- 1.20.1 实现与 26.2 模板修复都还没进游戏实测，麻烦你分别开镜看一下；另外 1.20.1 暂未走 Forge 的自定义盔甲模型 hook（`getArmorModel`），模组的 3D 盔甲在第一人称会按原版人形盔甲形状显示。
- 未提交。

# 

[fork1](#fork1)
[fork2](#fork2)
[fork3](#fork3)

# fork1

```
现在完成1.20.2ClientRenderHelper的适配改动
```

# 

我先看 1.20.2 的现况和 1.20.1 的最终实现，确认版本 API 后照搬。

1.20.2 已合入 #113 的实现。我先看 `FirstPersonArmorHelper` 与当前编译状态。

1.20.2 已经合入了占位式实现，先编译看 1.20.2 的 API 差异。

1.20.2 的差异找到了：`ArmorTrim.getTrim` 多一个 boolean，`Sheets.armorTrimsSheet` 需要 boolean。我确认下原版用法。

根因是 1.20.2 的原版 API 有两处变化，按现有版本区间写法适配。

1.20.2 的适配已完成，编译通过。

## 差异与修改

[ClientRenderHelper.java](core/src/main/java/dev/xcolorful/customgun/client/util/ClientRenderHelper.java)（`FirstPersonArmorHelper`）里只有两处 1.20.2 原版 API 变化：

1. `ArmorTrim.getTrim(RegistryAccess, ItemStack)` → 1.20.2 多一个 `boolean`：
   ```java
   ArmorTrim.getTrim(player.level().registryAccess(), chest, true)
   ```
   `true` 与原版 `HumanoidArmorLayer#renderArmorPiece` 一致，表示解析失败时不打警告。
2. `Sheets.armorTrimsSheet()` → 1.20.2 需要 decal 参数：
   ```java
   Sheets.armorTrimsSheet(trim.pattern().value().decal())
   ```

按仓库的版本区间写法保留了两份：

- `// [1.20.1, 1.20.2)`：旧的 `getTrim(ra, stack)` / `armorTrimsSheet()`，整段注释；
- `// [1.20.2, 1.21.4)`：当前 1.20.2 的实机代码。

同时在 `FirstPersonArmorHelper` 的 javadoc 里补了一行说明这两处 1.20.2 变化，方便后续 1.20.3/1.20.4 分支对照。

## 验证

- `1.20.2`：`:core:compileJava` 通过（只剩一个与本次无关的 `SyncConfig.ENABLE_TABLE_FILTER` 弃用警告）。
- 其余带版本区间的代码（1.21.4 / 26.2 的注释实现、占位 mixin）保持不变。
- 没有提交；core1.20.1（canonical 分支）本次没有改动，它目前仍是单个 `[1.20.1, 1.21.4)` 区间。如果希望把这条 1.20.2 差异也作为注释补回 core1.20.1，告诉我即可。

# 

```
在1.21.1forge适配，直接修改而不加版本区间，我需要参考修改量
```

# 

我先看 1.21.1forge 的现状与 1.21.1 的原版盔甲 API。

1.21.1forge 也已合入 #113。先编译定位 1.21.1 的 API 差异。

1.21.1 的原版盔甲层 API 变化较大（ArmorMaterial.Layer、DyedItemColor、平台贴图 hook）。我先确认文件里其余引用，再直接改。

开始直接适配 1.21.1：改贴图解析、染色/纹饰 API，并给兼容层加一个平台贴图 hook。

1.21.1 编译通过。我把这版 API 差异记入长期记忆，便于后续分支移植。

1.21.1forge 已直接适配，没有加版本区间注释。`core` 与 `forge-compat` 均编译通过。

## 修改量

| 文件 | +/− |
|---|---|
| [ClientRenderHelper.java](core/src/main/java/dev/xcolorful/customgun/client/util/ClientRenderHelper.java) | +23 / −40 |
| [IClientAccessTransformer.java](core/src/main/java/dev/xcolorful/customgun/client/api/minecraft/access/IClientAccessTransformer.java) | +21 / −0 |
| [ForgeClientAccessTransformer.java](forge-compat/src/main/java/dev/xcolorful/customgun/forgeclient/minecraft/access/ForgeClientAccessTransformer.java) | +17 / −0 |
| **合计** | **+61 / −40**（3 个文件，净 +21） |

## 适配内容

1. **贴图**：1.21.1 的 `ArmorMaterial` 变成 `Holder<ArmorMaterial>`，贴图按 `layers()` 逐层解析。原 `HumanoidArmorLayer#getArmorResource` 已不存在，改为：
  - 兼容层新增 `IClientAccessTransformer#getArmorTexture(Entity, ItemStack, EquipmentSlot, Object layer, boolean inner)`（`layer` 用 `Object` 占位，保证该接口仍能在 1.20.1 编译）；
  - Forge 实现转调 `ForgeHooksClient.getArmorTexture(...)`，保留模组对贴图的覆盖。
2. **染色**：`DyeableLeatherItem` 已在 1.20.5 删除，改为原版写法 `ItemTags.DYEABLE` + `DyedItemColor.getOrDefault(chest, -6265536)` + `FastColor.ARGB32.opaque(...)`，再按 `layer.dyeable()` 决定每层 tint。
3. **纹饰**：`ArmorTrim.getTrim(...)` → `chest.get(DataComponents.TRIM)`；`armorTrimsSheet()` → `armorTrimsSheet(trim.pattern().value().decal())`；`outerTexture` 接收 `Holder<ArmorMaterial>`。
4. **颜色参数**：1.21.1 的 `ModelPart.render` / `renderToBuffer` 用单个 int 颜色，`renderArmorModel` 相应改成 int。
5. **删减**：1.21.1 不再需要从 `LivingEntityRenderer` 的 `layers` 里找 `HumanoidArmorLayer`，因此删除了 `findFirstPersonArmorLayer`、`renderer` 参数和相关 import。`LivingEntityRendererAccessor` 的 mixin 文件与注册保留未动（仍被注释里的 1.20.x 区间引用）。

## 移植时要注意

- 这次改动给 `IClientAccessTransformer` 加了抽象方法；合并回 core1.20.1 及其它分支时，各 loader 的 `*ClientAccessTransformer` 都要补实现（1.20.x 可以返回 `layer.texture(inner)` 或 `null`）。
- NeoForge 21.1 的 hook 参数顺序不同：`ClientHooks.getArmorTexture(entity, armor, layer, inner, slot)`，Neo 分支只需转调时换序。
- 未进游戏实测；`FirstPersonArmorHelper` 里原有的 1.21.4 / 26.2 注释实现未改动。未提交。

# fork2

```
现在完成1.21.10的适配改动
- 不要动1.21.4以前的
- 原地修改，我需要参考修改量后决定怎么合并
- javadoc更新同步到core1.20.1
```

# 

我先看 1.21.10 当前的 `ClientRenderHelper`、mixin 配置与相关 API，再决定结构。

仓库已经被另一次重构推进过了（`FirstPersonArmorHelper` 嵌套类 + 配置项）。我先读清四个 worktree 的现状再动手。

1.21.10 的代码已被重构进 `FirstPersonArmorHelper`。我先编译看当前缺口，同时核对 1.21.10 的原版 API。

1.21.10 的 API 已确认（`EquipmentLayerRenderer` 在 1.21.10 已是提交式、`HumanoidArmorModel` 已移除、改用 `PlayerModel`+`ArmorModelSet`）。开始原地修改。

1.21.10 编译通过。最后确认 core 的 javadoc 改动不破坏编译。

1.21.10 适配完成，原地修改，1.21.4 以前未动。

## 1.21.10 缺什么

1.21.10 的原版 API 已经变了，旧代码实际不可用：

- `EquipmentLayerRenderer#renderLayers` 在 1.21.10 已是 `SubmitNodeCollector` 式（多 `renderState`、`outlineColor` 参数），不再是 `MultiBufferSource`。
- `HumanoidArmorModel`、`ModelLayers.PLAYER_OUTER_ARMOR` 已被移除；玩家盔甲改成 `PlayerModel` + `ArmorModelSet`（`PLAYER_ARMOR.chest()`）。
- `PlayerModel#setupAnim` 仍在绘制阶段重设 `body/双臂` 可见性，所以仍需 `Model.Simple` + `Unit` 只画单臂。
- 1.21.10 的 `bakePipelineState` 原样返回（烘焙只在 `[26.2, )` 生效），因此这里不需要 `BakedSubmitNodeCollector`。

## 改动

[ClientRenderHelper.java](../Custom-Gun-Continued-1.21.10neoforge/core/src/main/java/dev/xcolorful/customgun/client/util/ClientRenderHelper.java)（+56/−10）

- 把盔甲调用从即时手臂块里移出，放到 `ARCompat` 块之后：
    - `[1.21.10, 26.2)` 活代码：`FirstPersonArmorHelper.renderFirstPersonArmArmor1_21_10(collector, ...)`。
    - 旧 `[1.21.4, 1.21.10)` 即时调用与实现改为注释。
- 新增 `renderFirstPersonArmArmor1_21_10` / `ensureFirstPersonArmorModel1_21_10`：
    - `PlayerModel(modelSet.bakeLayer(ModelLayers.PLAYER_ARMOR.chest()), false)`
    - `Model.Simple(armorModel.rightArm/leftArm, RenderType::entityTranslucent)`
    - `AtlasIds.ARMOR_TRIMS` + `getAtlasManager().getAtlasOrThrow(...)`
- javadoc 拆成 `[1.21.4, 1.21.10)` 与 `[1.21.10, 26.2)` 两段。

core1.20.1 只同步了同一段 javadoc（+9/−2），代码未动。

## 验证

- 1.21.10 `:core:compileJava`：BUILD SUCCESSFUL。
- core1.20.1 `:core:compileJava`：BUILD SUCCESSFUL（纯注释改动）。
- 未进游戏实测。建议重点看 1.21.10 开镜时盔甲是否被模板挡住、以及手臂位置是否对齐；如果 1.21.10 也出现穿镜片，需要把 `BakedSubmitNodeCollector` 的实现区间前移到 1.21.10。
- 未提交，按你的要求留给合并时参考。

# 

```
之前实现26.2时发现盔甲需要专门走模板测试，现在测试下来1.21.10就开始需要了
把26.2工作区里的dev.xcolorful.customgun.client.util.BakedSubmitNodeCollector移到1.21.10的dev.xcolorful.customgun.client.compat.minecraft.BakedSubmitNodeCollector框架下实现
同时core1.20.1和1.21.10的ClientRenderHelper 1_21_10方法也需要改，参照26.2写法就行
并更正版本区间注释，以及同步到core1.20.1的注释
```

# 

我先确认 1.21.10 的 RenderType/管线与提交接口，再实现 compat 版包装器和烘焙。

现在开始实现。先让 1.21.10 的 `bakePipelineState` 真正生效，再填 compat 包装器。

1.21.10 通过。现在验证 26.2 的移动结果。

已完成。核心变化：**1.21.10 起盔甲也需要模板烘焙**，现在 `bakePipelineState` 在 1.21.10 真正生效，包装器统一到 `compat/minecraft`。

## 1.21.10

- [RenderTypePipelineBake.java](../Custom-Gun-Continued-1.21.10neoforge/core/src/main/java/dev/xcolorful/customgun/client/api/minecraft/pipeline/RenderTypePipelineBake.java)：新增 `[1.21.10, 26.2)` 实现。
    - 管线：`RenderSystem.applyPipelineModifiers(accessTransformer.getRenderPipeline(base))`
    - 重建：`RenderType.create(name, bufferSize, affectsCrumbling, sortOnUpload, modified, (CompositeState) getState(base))`
    - 缓存仍按「基础 RenderType × 修饰后管线」身份复用。
- [IClientAccessTransformer.java](../Custom-Gun-Continued-1.21.10neoforge/core/src/main/java/dev/xcolorful/customgun/client/api/minecraft/access/IClientAccessTransformer.java)：`getState` 区间改为 `[1.21.10, )`（1.21.10 返回 `CompositeState`，1.21.11+ 返回 `RenderSetup`）；Neo/Forge 实现同步。
- [BakedSubmitNodeCollector.java](../Custom-Gun-Continued-1.21.10neoforge/core/src/main/java/dev/xcolorful/customgun/client/compat/minecraft/BakedSubmitNodeCollector.java)：按 1.21.10 的提交接口全量实现（`[1.21.10, 26.2)` 活代码，26.2 版本保留为注释）。
- [ClientRenderHelper.java](../Custom-Gun-Continued-1.21.10neoforge/core/src/main/java/dev/xcolorful/customgun/client/util/ClientRenderHelper.java)：`renderFirstPersonArmArmor1_21_10` 改为 `BakedSubmitNodeCollector.wrap(collector)`；`bakePipelineState` 标注改 `1.21.10`；相关 javadoc 也已更正。

## 26.2

- 把 `util.BakedSubmitNodeCollector` 移入 [compat/minecraft/BakedSubmitNodeCollector.java](../Custom-Gun-Continued-26.2neoforge/core/src/main/java/dev/xcolorful/customgun/client/compat/minecraft/BakedSubmitNodeCollector.java)（`[26.2, )` 活代码，1.21.10 版本保留为注释），并删除了 util 下的旧文件。
- 该 worktree 里 live 的 `renderFirstPersonArmArmor1_21_10` 调用也补上了 `wrap`；javadoc 中「1.21.10 无需烘焙」已更正。
- 注意：util 文件是已 staged 的新文件，现在状态是 `AD`（索引里仍为 added），合并时需要 `git add`/`git restore --staged` 收尾。

## core1.20.1

同步了注释：1.21.10 注释实现改为 `wrap` 写法、javadoc 改为「需要烘焙」、`RenderTypePipelineBake` 增加 1.21.10 区间、`getState`/`bakePipelineState` 的版本标注更正。

## 验证

- 1.21.10 `:core:compileJava :neoforge-compat:compileJava`：**BUILD SUCCESSFUL**。
- core1.20.1 `:core:compileJava`：**BUILD SUCCESSFUL**。
- 26.2 `:core:compileJava`：**失败**，但原因是该 worktree 当前处于合并中间态（`ClientRenderHelper`/`IClientAccessTransformer` 还引用了 `PlayerModel`、`ResourceLocation`、`MultiBufferSource` 等其它版本的类），与本轮移动无关；import 理顺后 compat 类即可编译。
- 未进游戏实测，未提交。

# 

```
1.21.10模板没生效，继续修复
```

# 

我先确认 1.21.10 里模板窗口和盔甲提交的时序，看看烘焙时 `CURRENT_STENCIL` 是否还在。

我先核对 1.21.10 的绘制/模板注入路径和 delegate 执行时机。

1.21.10 的症状更像是模板缓冲在延迟绘制前被清掉了（`_GunModelRender` 收尾的 `_clearStencilBuffer`）。我确认一下 core 与 1.21.10 的当前写法。

找到第二个原因了：只烘焙管线还不够，**模板缓冲在盔甲绘制前就被清掉了**。

## 原因

1.21.10 的手部/盔甲走 `SubmitNodeCollector`，盔甲的绘制被推迟到枪械渲染结束之后。
但 `_GunModelRender.render` 在关闭模板窗口后立刻调用了 `_clearStencilBuffer()`：

```
super_render(...)              // 盔甲在这里提交
disableItemEntityStencilTest()
_clearStencilBuffer()          // ← 模板值在这里被清成 0
... 帧末 flush                 // 盔甲这时才真正绘制，读到的全是 0
```

长筒镜用的是 `GL_EQUAL 0`，缓冲全 0 时测试处处通过，所以盔甲不会被挡住。26.2 能正常工作，正是因为它的 `_clearStencilBuffer` 已经是空实现。

## 修改

- [\_GunModelRender.java](../Custom-Gun-Continued-1.21.10neoforge/core/src/main/java/dev/xcolorful/customgun/client/model/_GunModelRender.java)：`_clearStencilBuffer` 的区间改为
    - `[1.21.6, 1.21.10)`：保留原来的 `clearStencilTexture`（注释掉，供低版本 uncomment）
    - `[1.21.10, )`：改为空实现，模板值保留到 flush 之后
    - 窗口外的残留值没有读取者：模板测试只在窗口内被 `bakePipelineState` 烘焙进 RenderType，这一点与 26.2 的结论一致。
- core1.20.1 的 `_GunModelRender` 注释同步了同样的区间。

编译：1.21.10 `:core:compileJava` 与 core1.20.1 `:core:compileJava` 均通过。未提交。

麻烦再进游戏测一次开镜。如果仍不生效，下一个怀疑点就是**提交盔甲时 `CURRENT_STENCIL` 是否还在**（例如被嵌套的瞄具窗口提前清掉）；那种情况需要在 `_renderScope` 开窗时把模板状态快照下来、供盔甲烘焙使用，我可以接着做。

# fork3

```
现在完成1.21.11 ClientRenderHelper.FirstPersonArmorHelper#ensureFirstPersonArmorModel1_21_10的适配改动
- 不要动1.21.10以前的
- 原地修改，我需要参考修改量后决定怎么合并
- javadoc更新同步到core1.20.1
```

# 

我先查看当前三处的 `FirstPersonArmorHelper` 状态，确认 1.21.11 的落点。

1.21.11 的 `ClientRenderHelper` 已无编译错误；同时发现兼容类的 `RenderType` 包名和 `submitHitbox` 是 1.21.10 残留，一并原地修掉。

1.21.11 的适配已改完（`PlayerModel` 包名、`RenderTypes`，以及 1.21.11 已删除的 `submitHitbox`），IDEA 检查两个文件均无错误。Gradle 首次在 1.21.11 上跑冷编译，目前仍在 `neoFormTransformSource` 阶段；编译结果一出我就把修改量和结论汇总给你。

1.21.11 只剩一处 1.21.10 残留：`RenderTypePipelineBake` 里对 `RenderType.CompositeState` 的强转。我先确认 1.21.11 的 `RenderType.create` 签名。

1.21.11 的 `RenderSetup` 是包可见构造器 + 11 个参数。我按 26.2 的思路补上 AT 和 `new_RenderSetup`，并原地更新烘焙调用。

AT 校验要求同时放开 `TextureBinding` 的构造器，补上再跑。

适配改动已经落地，1.21.11 的 Gradle 冷编译还在跑 `neoforge-compat` 的 neoForm 转换。上一轮已确认 `core` 编译通过；AT 校验刚刚提示需要同时放开 `TextureBinding` 构造器，我已补上，等这轮任务结束后会用新 AT 再跑一遍并汇总修改量。

最后一轮校验编译（含刚补的 `TextureBinding` 构造器 AT）正在跑；完成后我会把 1.21.11 的修改清单、修改量和 core 的同步项一次汇总给你。

1.21.11 适配完成，`:core:compileJava` 和 `:neoforge-compat:compileJava` 都通过。

## 1.21.11 修改量（6 个文件，+48 / −23）

`core/src/main/java/dev/xcolorful/customgun/client/util/ClientRenderHelper.java`（+12 / −6）
- `PlayerModel` 改用 `net.minecraft.client.model.player`。
- `ensureFirstPersonArmorModel1_21_10`：`RenderType::entityTranslucent` → `RenderTypes::entityTranslucent`。
- 补 1.21.11 迁移说明的 javadoc。
- 你本地已有的 `renderArmorModel` 注释改动未碰。

`core/.../client/compat/minecraft/BakedSubmitNodeCollector.java`（−8）
- `RenderType` import 改到 `rendertype` 包。
- 删除 `submitHitbox` 与 `HitboxesRenderState`：1.21.11 的 `OrderedSubmitNodeCollector` 已没有这个方法。

`core/.../client/api/minecraft/pipeline/RenderTypePipelineBake.java`（+9 / −6）
- 旧 1.21.10 的 6 参 `RenderType.create(..., CompositeState)` 标为 `[1.21.10, 1.21.11)`。
- 1.21.11 起改为 `getState(base)` → `new_RenderSetup(modified, state)` → `RenderType.create(name, setup)`。

`neoforge-compat/.../NeoClientAccessTransformer.java`（+17 / −1）
- 实现 `new_RenderSetup`：用 1.21.11 的 11 参 `RenderSetup` 构造器换管线（比 26.2 多一个末尾 `bufferSize`）。

`neoforge-compat/.../META-INF/accesstransformer.cfg`（+11）
- 放开 `RenderSetup` 构造器、`textures/useLightmap/useOverlay/outlineProperty/affectsCrumbling/sortOnUpload/bufferSize`，以及 `TextureBinding` 及其构造器（AT 校验要求）。

`core/.../IClientAccessTransformer.java`（1 行）
- `new_RenderSetup` 的 `@ApiStatus.AvailableSince` 从 26.2 改为 1.21.11。

`settings.gradle` 对 1.21.11 只 include `core` + `neoforge-compat`，所以 forge-compat 未动。之前那条 `TextureBinding` record 的 AT 告警已随构造器条目消失。

## core1.20.1 同步（+10 / −8，仅注释/元数据）

- [ClientRenderHelper.java](core/src/main/java/dev/xcolorful/customgun/client/util/ClientRenderHelper.java)：`FirstPersonArmorHelper` javadoc 增加同一条 1.21.11 迁移说明。
- [IClientAccessTransformer.java](core/src/main/java/dev/xcolorful/customgun/client/api/minecraft/access/IClientAccessTransformer.java)：`new_RenderSetup` 的 AvailableSince 同步为 1.21.11。
- [RenderTypePipelineBake.java](core/src/main/java/dev/xcolorful/customgun/client/api/minecraft/pipeline/RenderTypePipelineBake.java)：注释块同步为 1.21.11 的两步写法（1.20.1 实机仍是原样返回）。

1.21.10 以前的代码和注释没有改动；未提交，开镜模板遮挡还没在 1.21.11 里实测。

# 
---

```
完成26.3 BakedSubmitNodeCollector和ClientRenderHelper.FirstPersonArmorHelper的适配
原地修改即可，不需要向后同步到1.20.1
```

# 

编译确认了 10 个错误全部集中在这两个类。现在开始适配 26.3 的提交接口。

26.3 适配完成，`./gradlew build -x test --offline` 通过。

**改动**

[BakedSubmitNodeCollector.java](core/src/main/java/dev/xcolorful/customgun/client/compat/minecraft/BakedSubmitNodeCollector.java)
- `submitModel` 改为 26.3 签名：`TextureAtlasSprite` → `UvMapping`，`CrumblingOverlay` 移出，改为独立 `submitCrumblingOverlay`
- 新增 `submitTextBackground` 转发
- `submitBreakingBlockModel` 补 `isBlockTranslucent` 参数
- `submitItem` 的 quads 改为 `ItemQuads`
- `BakedOrdered.submitModel` 仍在烘焙 `bakePipelineState` 后转发

[ClientRenderHelper.java](core/src/main/java/dev/xcolorful/customgun/client/util/ClientRenderHelper.java)
- `EquipmentLayerRenderer` 构造第二参改为 `Minecraft#getPalettedTextureManager()`（26.3 纹饰贴图不再走 AtlasManager）
- 方法就地升级为 `renderFirstPersonArmArmor26_3` / `ensureFirstPersonArmorModel26_3`，调用点同步
- 移除失效的 `AtlasIds` import

说明：编译验证只覆盖 API 正确性；模板遮罩与第一人称盔甲遮挡效果仍需进游戏实测（本机无可用 OpenGL 硬件环境）。改动未提交，按项目规则留给你 review。

# 

```
注释标记保留26.2，只是实现改成26.3就行
```

# 

已还原所有版本标记：

- [BakedSubmitNodeCollector.java](core/src/main/java/dev/xcolorful/customgun/client/compat/minecraft/BakedSubmitNodeCollector.java) 的区间标记恢复为 `//    /* [26.2, )`
- [ClientRenderHelper.java](core/src/main/java/dev/xcolorful/customgun/client/util/ClientRenderHelper.java) 恢复 `[26.2, )` 注释、`--------26.2--------` 分节、`@ApiStatus.AvailableSince("26.2")`，方法与调用名回到 `renderFirstPersonArmArmor26_2` / `ensureFirstPersonArmorModel26_2`，并删掉了新增的 26.3 说明行

实现内容保持不变（26.3 的 `UvMapping` 签名、`submitCrumblingOverlay`、`ItemQuads`、`PalettedTextureManager`）。`./gradlew build -x test --offline` 通过，改动未提交。
