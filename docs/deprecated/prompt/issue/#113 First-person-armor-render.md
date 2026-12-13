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
