> #112 提示词

# 

```
1.20.1和26.3均测试过，相同问题：

目前跟First-person Model装时默认取消CGC的第一人称渲染
- 当把First-person Model配置加上CGC枪械物品时，完全被CGC渲染

需要研究是否能直接做成内置非编译期依赖兼容（见 Mod compat framework.md 1-342行中文部分）
- 如果不行，则再考虑做额外的compat mod来配合
- 注意MC从26.2起变成延迟渲染，需要检查26.3注入点是否一致
```

# 

I'll research this. Let me start by reading the relevant docs.

Now let me locate CGC's first-person render entry points and how the hand event is handled.

`D:\Github\FirstPersonModel` is in the session's folders — let me inspect its actual hooks.

Now let me see CGC's hand-event wiring on both branches.

Let me trace how FPM uses these predicates in its render path.

Let me look at what CGC's first-person render draws, and FPM's player-model path.

# 

```
预期的兼容效果是手用CGC渲染，然后是First-person Model继续
```

# 

User clarified the target: CGC renders the hand, FPM keeps rendering its model. Let me verify FPM's 1.20.1 branch behaves like the 26.x one.

The coordination is via FPM's config, not CGC's draw hook — but let me verify the platform event points in the decompiled/patched sources for both versions.

Important detail found in FPM's config screen — let me verify it and the 1.20 branch's render gating.

I've got the full picture on both branches. Let me close out the plan and summarize.

## 结论

**可以做内置非编译期依赖兼容，不需要额外的 compat mod。** 预期效果（手由 CGC 渲染、First-person Model 继续渲染身体）正是 FPM 自带 **Auto Vanilla Hands** 的语义，CGC 只需要在运行时把动画物品登记进去。

## 根因

CGC 的 `FirstPersonRender` 注册时 `receiveCanceled = false`（[ClientEventHandlers.java:37](core/src/main/java/dev/xcolorful/customgun/client/event/custom/ClientEventHandlers.java:37)），而 [EventDispatcher.java:95](core/src/main/java/dev/xcolorful/customgun/core/event/EventDispatcher.java:95) 会跳过已取消事件的这类处理器。

FPM 的 `RenderHandEventListener` 在 `RenderHandEvent` 上取消事件（FPM `RenderHandEventListener.java:35-38`），条件是 `!showVanillaHands()`。默认 `vanillaHandsMode = OFF` 且枪不在 `autoVanillaHands` 里，所以 FPM 先取消 → CGC 被跳过 → 第一人称枪不渲染。

**第二个现象是 FPM 的配置页 bug**：26.x 的 Auto Vanilla Hands 标签页勾选时写入的是 `autoToggleModItems`（Disable Items），而不是 `autoVanillaHands`（`ConfigScreenProvider.java:75-85`）。写进 Disable Items 会让 FPM 的 `ActivationHandler.preventFirstperson()` 返回 true，FPM 整个不渲染，于是只剩 CGC 的手+枪——这正是“完全被CGC渲染”。

正确的语义：
- **Disable Items** → FPM 完全关闭；
- **Auto Vanilla Hands** → `showVanillaHands() = true`（FPM 不取消事件）+ `hideArmsAndItems() = true`（FPM 隐藏自己的手臂和模型手持物）→ FPM 继续画身体，CGC 画手+枪。

1.20.1 的 FPM 2.2 没有这个标签页，`autoVanillaHands` 需要直接改 `config/firstperson.json`。

## 内置兼容方案

沿用项目现有的 EMF / ShoulderSurfing 反射模式：

1. 新增 `client/compat/firstperson/FirstPersonModelCompat`：
    - `init()` 检测 `firstperson` 模组，反射解析两种形态：
        - 1.21+ / 26.x：`FirstPersonModelCore.instance` → `getLogicHandler().addAutoVanillaHandsItem(Item)`；
        - 1.20.x（FPM 2.2）：`FirstPersonModelCore.instance` 上的私有 `autoVanillaHandItems` 字段。
    - 暴露 `beforeHandRender()`：读 `Minecraft.getInstance().player.getMainHandItem()`，若 `IAnimationItemGetter.fromItemStack(stack) != null` 则 ensure 进 FPM 的集合。
    - 反射失败只打日志并禁用，不崩溃。
2. `ClientSetup` 调 `FirstPersonModelCompat.init()`。
3. `ClientEventHandlers` 新注册一个 `BEFORE_RENDER_HAND_EVENT`、`EventPriority.HIGHEST` 的处理器调用 `beforeHandRender()`。

选 `BEFORE_RENDER_HAND_EVENT` 的理由：它在 `renderHandsWithItems` / `submitHandsWithItems` 的 HEAD 派发，**早于**逐手的 `RenderHandEvent`，所以同一帧内 FPM 检查时集合已经就绪。而且 FPM 配置页保存时会 `reloadAutoVanillaHandsSettings()` 清空集合，每帧 ensure 可以自愈。

只登记**主手**物品：CGC 的第一人称接管只针对主手；副手枪让 FPM 按默认方式画模型。

## 注入点核对（含 26.2 延迟渲染）

| 版本 | 原版手部入口 | NeoForge/Forge 事件 | CGC 的 BeforeRenderHandEvent |
|---|---|---|---|
| 1.20.1 | `ItemInHandRenderer.renderArmWithItem` | Forge `ForgeHooksClient.renderSpecificFirstPersonHand` → `RenderHandEvent`（取消即 return） | `ItemInHandRendererMixin` HEAD `renderHandsWithItems` |
| 26.1 / 26.2 | `ItemInHandRenderer.submitArmWithItem` | `ClientHooks.renderSpecificFirstPersonHand(... SubmitNodeCollector ...)`，取消即跳过提交 | `ItemInHandRendererMixin` HEAD `submitHandsWithItems` |
| 26.3 | `FirstPersonHandsAndItemsRenderer.submitArmWithItem` | 同上；反编译源里 `submitHandsWithItems` 用 `if(!ClientHooks.renderSpecificFirstPersonHand(...))` 包住 `submitArmWithItem` | `FirstPersonHandsAndItemsRendererMixin` HEAD `submitHandsWithItems`（26.3 分支里是活动 mixin） |

26.3 的 `ClientHooks.renderSpecificFirstPersonHand` 确认仍是 `EVENT_BUS.post(new RenderHandEvent(...)).isCanceled()`（`ClientHooks.java:252-253`）。FPM 的 26.3 mixin 也注入同一个 `submitArmWithItems`。

**延迟渲染不改变这个方案**：兼容只修改 FPM 的 CPU 侧物品集合，不涉及几何提交；CGC 的 26.3 延迟绘制链路本身已经跑通。26.3 唯一的变化是事件载荷从 `MultiBufferSource` 变成 `SubmitNodeCollector`/`PlayerRenderState`，CGC 的 `NeoRenderHandEvent` 已适配。

## 边界

- 主手切枪时 `KeepingItemRenderer` 还在播放收枪动画，但 FPM 读的是实际手持物品，可能出现几帧手臂闪现；要彻底消除需要 mixin 进 FPM（那时才考虑独立 compat mod）。
- 副手拿着同一个已在集合里的 CGC 物品时，FPM 也会进入 vanilla hands 模式；属于罕见边角。
- FPM 若未来删除 `autoVanillaHands` 机制，反射会失效；届时才需要兼容模组。

需要的话，我可以按上面的方案直接改 `core1.20.1` 和 `26.3neoforge` 两个分支。

# 

```
我的看法是本体可加mixin注入点告知keepitemrenderer是否有东西（兼容模组不需要知道keepitemrenderer存在）、给物品注册id（防止泄露引用，仅供读配置），init让扩展模组更高优先级监听render hand或者让扩展模组直接注入到他渲染前面
再mixin到hideArmsAndItems，为当前摄像机实体或localplayer时，只要cgc keepitemrenderer有东西（cgc第一人称有渲染）且物品不在fp配置里，就标记跳过fp的手的渲染，不取消事件来让cgc接管
几帧手臂闪是不能接受的
看下是否可行，cgc本体钩子类能提供多少信息？
```

# 

Good counter-design. Let me verify the two version-critical facts before judging it: where FPM's model item gets hidden in 26.x, and whether entity extraction precedes the hand render.

Let me verify where `cgc$keep` is actually used — this决定 the stow-window story.

Correction: Forge 1.20.1 fires `RenderHandEvent` in the **caller** (`renderHandsWithItems`), not inside `renderArmWithItem`. Let me confirm the same for 1.21.1 and 26.2.

## 结论

**可行，但这条路必须落在独立的 compat mod 上**：CGC 本体提供 hook 类，compat mod 去 mixin FPM 的判定方法。纯内置反射（我上一轮提的加 `autoVanillaHandItems`）做不到“无闪烁”——FPM 那个集合是按**实际手持物品**匹配的，收枪 keep 窗口里实际手持物已经变成新物品，集合无法表达“keeper 里还有枪”，所以收枪动画那一小段一定会闪。你的设计正好绕开了这一点。

## 关键事实核对

**1. keeper 状态在帧内是可靠的**

- 1.20.1：`Minecraft.tick()` 先 `handleKeybinds()`（设置选中槽位），再 `GameRenderer.tick()` → `ItemInHandRenderer.tick()`（刷新 `mainHandItem`）；Forge `TickEvent.ClientTickEvent.END` 里 CGC 的 `_LocalAnimHandler` 才调 `cgc$keep(gun, putAwayTime)`，而 `cgc$keep` 会直接写 `mainHandItem = itemStack`。之后才进入 render。
- 26.3：`LocalPlayer.tick()` 里 `FirstPersonHandsAndItems.tick(this)`；`_LocalAnimHandler` 同样在 client tick END 调 `cgc$keep`；`LevelExtractor` 里才做 `extractRenderState`。
- FPM 的手臂隐藏发生在实体抽取阶段（`PlayerRendererMixin#extractRenderState` / `LivingEntityRendererMixin`），**早于** `submitHandsWithItems`。

所以 `cgc$getCurrentItem()` 在抽取时已经包含 keep 物品，和即将用于 `RenderHandEvent` 的 stack 是同一个来源，同帧一致。**不会有一帧闪。**

**2. 事件优先级方案确实可行，但不是必需**

四个版本我都核对了补丁位置，`RenderHandEvent` 都发在**外层方法**、`renderArmWithItem` / `submitArmWithItem` 之前：

| 版本 | 事件触发位置 |
|---|---|
| 1.20.1 | Forge 补丁在 `ItemInHandRenderer.renderHandsWithItems`，`if (!ForgeHooksClient.renderSpecificFirstPersonHand(...)) this.renderArmWithItem(...)` |
| 1.21.1 | 同上，仍是 `renderHandsWithItems` 外层 |
| 26.2 | NeoForge 补丁在 `ItemInHandRenderer.submitHandsWithItems` 外层 |
| 26.3 | `FirstPersonHandsAndItemsRenderer.submitHandsWithItems` 外层，`ClientHooks.renderSpecificFirstPersonHand(...)` 返回 true 就不调 `submitArmWithItem` |

也就是说 FPM 的 `HeldItemRendererMixin`（1.20/1.21.1）或 `submitArmWithItem` mixin（26.x）只有在事件没被取消时才会执行。**CGC 用 HIGHEST 就能先手接管，FPM 的 `RenderHandEvent` 监听也不会再收到取消后的事件。**

但只靠优先级不够：FPM 的模型手臂/手持物是按 `showVanillaHands` / `hideArmsAndItems` 决定的，和事件无关。所以**必须** mixin 这两个判定。

**3. 推荐覆盖的 FPM 方法（按版本）**

| FPM 版本 | 目标方法 | 作用 |
|---|---|---|
| 2.2（MC 1.20.x） | `FirstPersonModelCore#showVanillaHands()` | 同时驱动事件不取消、手臂隐藏、模型手持物隐藏 |
| 2.4+（1.21+） | `LogicHandler#showVanillaHands()` | 让 FPM 不取消事件（收枪窗口也不取消） |
| 2.4+（1.21+） | `LogicHandler#hideArmsAndItems(LivingEntity)` | 隐藏模型手臂 + 模型手持物 |

覆盖 `showVanillaHands` 之后，事件顺序就不再敏感（FPM 无论先跑后跑都不会取消），比依赖 HIGHEST 更稳。这两个方法的调用点本身都只在第一人称渲染摄像机实体时发生（`isRenderingPlayer` / `isCameraEntity` 已经做了门控），但仍建议在 mixin 里再判一次 `livingEntity == Minecraft.getInstance().player`。

## CGC 钩子类能提供什么

建议放在 `client/compat/firstperson/`，方法都直接读 `KeepingItemRenderer.cgc$getRenderer().cgc$getCurrentItem()`（版本差异已经由该接口吸收，compat mod 完全不需要知道它存在）：

| 能力 | 可行性 | 说明 |
|---|---|---|
| `hasFirstPersonItem()`：本帧是否有 CGC 接管的第一人称物品 | ✅ | `IAnimationItemGetter.fromItemStack(current) != null && IAnimateGeoItem.cgc$getCustomRenderer(current) != null`；与 `FirstPersonRender` 的前置判断一致，包含 keep 窗口 |
| `getFirstPersonItemId()`：当前物品注册 id | ✅ | `BuiltInRegistries.ITEM.getKey(item).toString()`，只传字符串，不外泄 `Item` 引用 |
| `forEachFirstPersonItemId(Consumer<String>)` | ✅ | 供 compat mod 做配置界面 / 读配置 |
| 是否为本地玩家第一人称 | ✅ | `mc.player == entity && options.getCameraType().isFirstPerson()`，或由 compat 自己判断 |
| CGC 本帧实际是否画了 | ❌ | 手部渲染在实体抽取之后，来不及决定 FPM 手臂隐藏 |
| `renderFirstPerson` 会不会因资源缺失提前 return | ⚠️ 近似 | `cgc$getCustomRenderer != null` 覆盖了主要门槛，但 `GunDisplayInstance` / 模型缺失仍是运行期错误态 |

另外建议给 `init()` 保留成扩展模组注入点（默认空实现），但**本方案不需要在里面改事件优先级**；它的用途是让 compat mod 注册自己的监听、初始化和 CGC 侧开关。

## 对“物品不在 fp 配置里”这个条件的修正建议

这个条件会把收枪闪烁带回来：

- 物品在 `autoVanillaHands` 里时，稳态下 FPM 原逻辑返回 true；但收枪 keep 窗口里 FPM 读的是**新物品**，原逻辑返回 false → 手臂又出现，和 CGC 的收枪动画同帧冲突。
- 物品在 `autoToggleModItems`（Disable Items）里时，FPM 的 `ActivationHandler` 直接禁止第一人称模型，`hideArmsAndItems` 根本不会影响它，这个条件也没有意义。

所以要让收枪窗口也稳定，**override 应该只看 keeper，不看 FPM 的配置列表**。如果需要一个用户逃生口，建议做成 CGC 自己的配置开关，而不是依赖 FPM 的 Auto Vanilla Hands / Disable Items。

## 最终形态

1. CGC 本体：新增 `FirstPersonModelCompat` 钩子类（`hasFirstPersonItem` / `getFirstPersonItemId` / `init`），直接读 keeper，不加任何 mixin。
2. 独立 compat mod：
   - FPM 2.2：mixin `FirstPersonModelCore#showVanillaHands()`。
   - FPM 2.4+：mixin `LogicHandler#showVanillaHands()` + `LogicHandler#hideArmsAndItems(LivingEntity)`。
   - 两个 mixin 都只调 CGC 的钩子，不碰 `KeepingItemRenderer`，也不需要知道物品引用。
3. 事件优先级不用动；如果以后不想覆盖 `showVanillaHands`，才需要 CGC 在 FPM 存在时把 `FirstPersonRender` 提到 HIGHEST，但那会引入和 CGC 自身 NORMAL 注册重复渲染的问题，不推荐。

这样收枪/切枪都是零帧闪烁，CGC 画手和枪，FPM 继续画身体。

# 

```
FPM的autoVanillaHands和DisableItems有什么区别？是否效果相同可以并入shouldRenderVanillaHand？还是要单独区分？
我现在的设计见dev.xcolorful.customgun.client.compat.firstperson.FirstPersonCompat，预计额外留一个json配置和游戏内指令来开关，兼容策略为类javadoc说明的
目前看到源码里残留着FirstPersonRender#onRenderHand里写event提供的物品是被修改过的，这个是否是错的注释？应该拿event还是KeepingItemRenderer的？
看下是否可行，以及检查注释
```

# 

Let me look at the new compat class and the current diff in both worktrees.

Let me verify the registry API used by the new hook and re-read the exact `FirstPersonRender` lines.

Let me confirm the 26.3 render-state item source so the comment verdict is airtight.

## 总体结论

设计可行，方向也对：钩子拿 keeper 的状态、compat mod 按配置决定是否强制 FPM 让出手部。有 4 处需要修正/确认。

## 1. Auto Vanilla Hands 与 Disable Items 的区别

两者**不一样**，差别在 FPM 的模型还画不画：

| | Auto Vanilla Hands | Disable Items |
|---|---|---|
| 内部集合 | `autoVanillaHandItems` | `autoDisableItems` |
| `showVanillaHands()` | ✅ true | ✅ true（也包含该列表） |
| `hideArmsAndItems()` | ✅ true | ✅ true |
| `ActivationHandler` | 无 | ✅ 主/副手命中时 `preventFirstperson()` 返回 true → `shouldApplyThirdPerson` false |
| 实际效果 | FPM **不取消手部渲染**；隐藏自己的手臂和模型手持物；**身体/腿继续渲染** | FPM **整体不渲染**（连身体都没有）；只剩原版/CGC 的手 |

证据：`LogicHandler.java:226-233`（两个列表都进 `showVanillaHands`）、`:254-265`（都进 `hideArmsAndItems`）、`:50-53`（只有 `autoDisableItems` 进 ActivationHandler）。1.20 的 FPM 2.2 没有 Disable Items，只有 `autoVanillaHands` + 全局 `vanillaHands` 布尔。

**能否并入 `shouldRenderVanillaHand`：**

- 如果这个钩子只用于回答“FPM 是否已经让出第一人称手部渲染”，**可以合并**——两个列表都使 `showVanillaHands()` 为 true，CGC 都能接管。
- 但它**不能**再用来判断“FPM 身体是否继续渲染”：Disable Items 下 FPM 是整体关闭的。所以你 javadoc 里写 `true` 时“第一人称仅 CGC 渲染”对 Auto Vanilla Hands 是不准确的（FPM 身体还在），建议改成“FPM 已让出第一人称手部渲染”；如果以后需要知道身体是否渲染，就得拆成两个方法。

**另外提醒一个 26.x 的 FPM UI bug**：`ConfigScreenProvider.java:75-85` 的 Auto Vanilla Hands 标签页勾选时写入的是 `autoToggleModItems`（Disable Items），不是 `autoVanillaHands`。所以在 26.3 用界面勾选会得到“FPM 整体关闭”的效果，看起来两个列表完全一样；要让 FPM 身体继续渲染，得直接改 `config/firstperson.json` 的 `autoVanillaHands`。1.20.1 本来就没有这个界面，只能改 JSON。

## 2. `FirstPersonRender` 第 86 行注释：**正确**

```java
// 事件给的是被延长渲染修改过后的物品，不是玩家实际手持的
ItemStack animationItem = event.getItemStack();
```

证据链（两个分支都核对过）：

- **1.20.1**：Forge 补丁在 `ItemInHandRenderer.renderHandsWithItems` 里把 `this.mainHandItem` 传给 `renderSpecificFirstPersonHand`；而 `ItemInHandRendererMixin.tick` 在 keep 期间把 `this.mainHandItem = cgc$keepItem`。所以事件物品就是被 keep 逻辑改写过的物品。
- **26.3**：`FirstPersonHandsAndItems.extractRenderState` 里 `state.mainHandItem = this.mainHandItem`（`FirstPersonHandsAndItems.java:92`），`ClientHooks.renderSpecificFirstPersonHand` 传的也是 `state.mainHandItem`；CGC 的 `FirstPersonHandsAndItemsMixin` 改的就是这个字段。

所以 `FirstPersonRender` 里**继续用 `event.getItemStack()` 是对的**：

- 它是本次手部渲染真正要画的那个 stack，已经包含 keep 窗口；
- 换用 `cgc$getCurrentItem()` 反而多余——那里多了一次 keep 过期重判，且在过期边界上可能和实际传入事件的 stack 产生差异。

建议把注释写得更具体一点，避免以后又被怀疑：

```java
// 事件物品来自 mainHandItem，已被 KeepingItemRenderer 的 keep 逻辑改写过（含收枪窗口），不是 player.getMainHandItem()
```

**兼容钩子则必须用 keeper**：它在实体抽取阶段被 FPM 调用，此时还没有 `RenderHandEvent`。两者指向同一个 `mainHandItem` 字段，所以语义一致。

## 3. `FirstPersonCompat` 审查

整体可行，有几个点需要改：

1. **`getFirstPersonAnimatedItemLocation()` 少了渲染器判断**（[FirstPersonCompat.java:31](core/src/main/java/dev/xcolorful/customgun/client/compat/firstperson/FirstPersonCompat.java:31)）。
   它现在只判 `IAnimationItemGetter`，但 `FirstPersonRender` 还会用 `IAnimateGeoItem.cgc$getCustomRenderer(stack) != null` 把关（[FirstPersonRender.java:103](core/src/main/java/dev/xcolorful/customgun/client/renderer/shooter/FirstPersonRender.java:103)）。少了这一层，遇到“实现了 IAnimationItem 但没有渲染器”的物品时会返回非 null → compat 强制 FPM 藏手，但 CGC 又不画 → 手臂直接消失。javadoc 写“判断同 FirstPersonRender#onRenderHand”，实现目前并不一致。

2. **`KeepingItemRenderer.cgc$getRenderer()` 可能为 null**（1.20.1 取 `EntityRenderDispatcher` 上的 `ItemInHandRenderer`，未初始化时是 null）。加空值判断后再调 `cgc$getCurrentItem()`。

3. **返回类型跨版本不稳**：1.20.1 的 `IMcRegistry` 用 `ResourceLocation`，26.3 用 `Identifier`。既然这个 id 只用来读 FPM 配置（字符串集合），建议直接返回 `@Nullable String`（`getItemRl(...).toString()`），这样 26.3 移植时不需要改签名，也正好符合你说的“防泄露、仅供读配置”。

4. **`shouldRenderVanillaHand` 的实现方要覆盖全局模式**：除了两个物品列表，1.20 还要看 `config.vanillaHands`，26.x 还要看 `vanillaHandsMode`（ALL/ALL_DOUBLE/ITEMS）。javadoc 说“是否勾选了渲染原版手”，实现上别只查物品列表。

5. **`shouldRenderVanillaHand` 的语义要写清楚**：它应表示“FPM 已经让出手部渲染”，而不是“FPM 完全接管”。Disable Items 和 Auto Vanilla Hands 都会让它为 true，但 FPM 的模型状态不同。

6. **javadoc 里的“冲突项”两条是准确的**：FPM 读实时手持槽位、拿不到 keeper；FPM 取消事件后 `FirstPersonRender` 被跳过（事件发在外层方法，取消后 `renderArmWithItem`/`submitArmWithItem` 都不会被调）。

7. **`init()` 作为注入点没问题**，但提醒一点：如果 compat mod 走“更高优先级监听 RenderHand”这条路，CGC 自己的 NORMAL 注册仍会再跑一遍，会重复渲染；更稳的还是 mixin FPM 的 `showVanillaHands` + `hideArmsAndItems`（1.21+ 两个都要，1.20 只需 `showVanillaHands`），让事件顺序无关。

8. **调用方需要自己判实体**：钩子注释写了“不包含是否为当前玩家的判断”，compat mod 在 `hideArmsAndItems(LivingEntity)` 里要加 `livingEntity == Minecraft.getInstance().player`；`showVanillaHands()` 本身只针对本地玩家，不需要。

9. 小问题：`javax.annotation.Nullable` 在仓库里有用，没问题；但和你其它地方常用的 `org.jetbrains.annotations.Nullable` 不统一，可顺手统一。

## 结论

方案可行；`FirstPersonRender` 的注释是对的，不用改成 keeper。`FirstPersonCompat` 按上面 1/2/3 三点修完，再配合 compat mod 覆盖 `showVanillaHands` + `hideArmsAndItems`，就能做到零帧闪烁、CGC 画手和枪、FPM 继续画身体。
