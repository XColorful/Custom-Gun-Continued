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
