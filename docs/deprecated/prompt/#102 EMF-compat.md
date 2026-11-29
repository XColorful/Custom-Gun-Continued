> #102 提示词

# 

```
测试用mod和资源包见D:\Temp-File\
- 测试安装了这些mod和资源包，即有玩家动画

需要完成几个任务：
- 目前CGC第一人称渲染时，手部仍会有移动，检查是否是CGC实现仅模拟恢复了原版手臂移动，而EMF/ETF写入了第一人称手臂摆动导致的，能否修改CGC内部写法来强行覆盖（不引入import或gradle依赖）
- 第三人称下举枪动画是否能像FreshAnimation PlayerAnimation资源包一样只用一个资源包覆盖上去来实现？是否能复用原本用于CGC Animation Addon的手部部分（TaCZ仓库下\src\main\resources\assets\tacz\custom\tacz_default_gun\assets\tacz\player_animator\rifle_default.player_animation.json），而腿部/身体动画仍保留FreshAnimation的资源包？
```

# 

I'll start by surveying the docs, the test setup in `D:\Temp-File`, and the relevant memory notes.

Test setup confirmed: FA + FA Player, EMF, ETF. Now let me read the client architecture docs and inspect the resource packs' contents.

Key insight already: `FA+Player-v1.1.zip` is an **EMF CEM** pack, and it contains `a_player_firstperson.jpm` — that's what animates the first-person arm. Let me read the render docs and locate CGC's first-person code.

The EMF pack writes `fp_rarm*`/`fp_larm*` variables — first-person arm animation confirmed. Let me find CGC's actual source layout.

Source is in `core/` + `forge-compat/`. Let me read the first-person entry points and hand rendering.

The `PlayerModelMixin` comment already explains the arm path. Let me read the actual `renderFirstPersonArm` implementation and the perspective handler.

Let me trace how the hand render event is dispatched and where the vanilla hand-cancel happens.

CGC cancels Forge's `RenderHandEvent` and renders both gun and arm itself. Now let me inspect what EMF actually does to the player model and first-person arm.

Found it: EMF ships `Mixin_WrapFirstPersonHandRender`. Let me disassemble it and the player renderer mixin.

EMF has `Mixin_PlayerModel_ReApplyPoseToExtraCallsMadeByMods` — it re-applies poses to mods' extra render calls. That's likely the exact culprit. Let me disassemble all three.

The reapply-pose class is an empty marker interface. Let me use IDEA's decompiler on the EMF jar entries to get readable source, starting with the model-part and model mixins.

IDEA can't read outside the project. I'll extract the jar and grep bytecode for `isInHand` to find where EMF applies the pose.

This is the exact mechanism: EMF overrides the arm's transform at render time via `rightArmPositioners`/`leftArmPositioners`. Let me find what sets those EMFState flags.

The held-item hook targets `ItemInHandLayer` (third-person). Let me check EMF's `PlayerRenderer` mixin targets and the with-state part's transform.

Let me resolve `m_117775_` via EMF's refmap.

`m_117775_` is `PlayerRenderer#renderHand` (confirmed by param ids). CGC bypasses it. Let me check the with-state part's transform, which may apply stored CEM pose regardless.

# 

```
优先看源码仓库，.jar反编译仅供验证
```

# 

Understood — I'll switch to the source repos and use the jar only to confirm. Let me read EMF's actual source.

Source is present. Let me read the actual EMF source for the first-person path.

This master-branch source is version-gated. Let me trace where `isFirstPersonHand` and the model animation are applied, plus CGC's `FirstPersonArmHelper`.

Key: EMF has a config `preventFirstPersonHandAnimating`. Let me read that logic and how `setupAnim` interacts.

EMF animates on every part render (`root.animate()` inside `EMFModelPartWithState.render`), so `resetPose()` gets overwritten. Let me check the pause mechanism, the config default, and the FA player model's arm structure.

Config default is `false` — so EMF intends first-person arms to animate. Let me inspect the FA player model's bone hierarchy.

The FA model keeps vanilla bones (`right_arm`, `right_sleeve`) and writes `right_arm.rx = if(is_first_person_hand, fp…, <walk/idle formula>)`. Since CGC bypasses `renderHand`, `is_first_person_hand` is false → the arm gets the normal walk/idle sway. Let me confirm the arm has no custom boxes and check `ModelPart` field visibility.

Let me confirm `ModelPart`'s public API in 1.20.1 and read the rest of CGC's arm renderer.

`ModelPart.cubes` is private in 1.20.1. Let me check whether CGC's AT exposes it, and how EMF's `oneTimeRunnable`/`visit` behave.

EMF doesn't override `visit`, and CGC has no AT for `ModelPart.cubes`. Let me check EMF's public pause API and `oneTimeRunnable`.

EMF exposes public pause listeners (`EMFAnimationApi.registerPauseCondition`) meant for third-party mods. Let me check if CGC already references EMF/ETF anywhere.

CGC docs mention a past `emf.MixinEMFModelPart*` compat. Let me read that context — it may already solve this.

Q1 cause is confirmed. Now let me verify the render dispatch and move to Q2 (third-person animation addon).

ModelPart dispatch confirmed enough. Now Q2: let me inspect the animation addon's pipeline and how it reads `player_animation.json`.

The addon runs on KosmX PlayerAnimator with upper/lower layers. Let me read the loader and applier.

The addon is already resource-pack-driven (reads `player_animator/*.json`) and splits upper/lower layers. Let me inspect the TaCZ JSON structure and whether EMF resets unmentioned parts.

Let me check the addon's config for any lower/upper toggles, then I'll have enough to answer.

Let me confirm what `EMFState.isInHand` affects (vs `isFirstPersonHand`), to be precise about which FA formula applies.

Let me confirm FreshAnimations v1.11.2 itself has no player animation (only the separate FA+Player EMF pack does).

Let me verify EMF's `is_holding_item_right` (a pure-pack route could key off it).

## 问题一：第一人称手部为什么还在动

**结论：确认是 EMF（不是 ETF）在 CGC 清零之后又把手臂动画写回去了。** ETF 只管纹理，不写姿态。

**CGC 现在的链路**（1.20.1）：

- Forge 的 `RenderHandEvent` 被 [FirstPersonRender.java:68](core/src/main/java/dev/xcolorful/customgun/client/renderer/shooter/FirstPersonRender.java:68) 取消，原版手不画，改由 CGC 自己画枪和手。
- 手走 [HandRender.java:65](core/src/main/java/dev/xcolorful/customgun/client/renderer/model/HandRender.java:65) → [ClientRenderHelper.java:122](core/src/main/java/dev/xcolorful/customgun/client/util/ClientRenderHelper.java:122)，它直接拿 `renderer.getModel().rightArm/leftArm`，先 `arm.resetPose()`，再 `arm.render(...)`。`PlayerModelMixin` 的注释也写明了这条路径已不经 `renderRightHand`。

**EMF 做了什么**（源码在 `D:\Github\Entity_Model_Features`）：

- 装了 EMF 后 `renderer.getModel()` 的手臂是 `EMFModelPartVanilla`。
- `EMFModelPartWithState.render()`（`models/parts/EMFModelPartWithState.java:38-58`）在每次绘制前都会调 `root.oneTimeRunnable(); root.animate();`。`animate()` 按“每实体每帧一次”的守卫执行（`EMFModelPartRoot.java:338-390`）。
- 所以顺序是：CGC `resetPose()` 清零 → CGC `arm.render()` → **EMF 在这里重新跑玩家动画、把手臂姿态又写回去** → 真正绘制。清零被覆盖。

**用的是哪套公式**：`is_first_person_hand` 只在 vanilla `PlayerRenderer#renderHand` 的 HEAD 被置 true（`MixinPlayerEntityRenderer.java:59-65`）。CGC 完全绕开 `renderHand`，所以该变量为 false。FA 玩家包里的 JPM 写的是 `right_arm.rx = if(is_first_person_hand, var.fp_rarmrx, <行走/待机/跳跃公式>)`，因此你现在看到的是**普通行走/待机摆动**，不是 `a_player_firstperson.jpm`。

**两个看似能用的开关其实没用**：

- `EMFConfig.preventFirstPersonHandAnimating` 默认 `false`，而且它要求 `is_first_person_hand == true` 才生效，CGC 不设这个标志，所以打开也没用。
- `resetPlayerModelEachRender_v2` 默认 `true`，会每帧把玩家部件复位后再套 EMF 动画，同样不依赖这个标志，帮不上忙。

### 三种“强行覆盖”改法（都不引入 import / gradle 依赖）

1. **反射注册 EMF 暂停条件（推荐，语义最正）**  
   EMF 本来就为第三方提供了公共 API：`EMFAnimationPauseHandler.pauseListeners`（public static `List<Function<EMFEntity,Boolean>>`）/ `EMFAnimationApi.registerPauseCondition`。  
   在 CGC 的 `client/compat` 下加一个软兼容：`Class.forName("traben.entity_model_features.utils.EMFAnimationPauseHandler")` → 取 `pauseListeners` → `add` 一个 `Function`（泛型擦除，编译期不需要 EMF 类型），当且仅当 `renderFirstPersonArm` 执行期间返回 true。  
   这样 `animate()` 里 `shouldAnimationsPause` 命中，EMF 直接跳过动画，`resetPose()` 生效。只影响 CGC 画枪手的那一下，非枪物品仍走原版 `renderHand`，FA 的第一人称手动画不受影响。EMF 未安装时 `Class.forName` 抛异常直接跳过。

2. **零耦合：先“隐形预渲染”吃掉这一次动画，再清零**  
   `arm.visible=false; arm.render(...)` 会先触发 EMF 的 `root.animate()`（`animate` 在 `visible` 判断之前），但 `renderLikeVanilla` 因不可见不写几何；然后 `visible=true; resetPose();` 再正常渲染，此时本帧守卫已消耗，EMF 不会再写。只对 `arm.getClass().getName().startsWith("traben.entity_model_features.")` 时执行，EMF 不在时零开销。缺点：依赖 EMF 的“每帧一次”内部守卫，属于行为耦合。

3. **加 AT + 渲染纯 vanilla 克隆**  
   1.20.1 的 `ModelPart.cubes/children` 是 private（无 getter），当前 AT 里也没有。给 `forge-compat/.../accesstransformer.cfg` 加一条暴露后，用 `new ModelPart(arm.cubes, ..., arm.getInitialPose())` 建一个普通部件来渲染，EMF 的 `render` 覆写根本不参与。最干净，但要多维护一个 clone 和 AT。

我建议 **方案 1**：它用的是 EMF 明确给第三方留的口子，不会像方案 2 那样和 EMF 的内部守卫绑死，也不需要 AT。

## 问题二：第三人称举枪动画能否“一个资源包覆盖”

先把两套资源包的真实机制分清：

- 你给的 `FA+Player-v1.1.zip` 是 **EMF CEM** 玩家包（`assets/minecraft/emf/cem/*.jem/.jpm`，要求 EMF + ETF）；`FreshAnimations_v1.11.2` 本体里**没有 player 条目**，只管生物。
- CGC Animation Addon 是 **KosmX PlayerAnimator** 扩展：动画数据确实是资源包里的 JSON（`AssetsFolderType.PLAYER_ANIMATOR`，`PlayerAnimationManager.java:31,40-79` 用 `FileToIdConverter(PLAYER_ANIMATOR, ".json")` 读），每个枪包在 display 里用 `playerAnimatorLocation` 指向它。但**触发**是 CGC 通过 `PlayerAnimatorCompat.playAnimation` 交给 addon 的（`PlayerAnimatorCompat.java` 是空实现骨架，addon 用 mixin 填）。

**addon 其实已经做了上/下半身拆分**：`AnimationManager.java:184-305` 用 `LOWER_ANIMATION` / `LOOP_UPPER_ANIMATION` 等独立层；`rifle_default.player_animation.json` 里 `hold_upper` 的骨骼是 `right_arm / left_arm / torso / head`，`hold_lower` 是 `right_leg / left_leg`。所以“上半身动画”在数据层是现成的——但注意它**包含 torso 和 head**，不是纯手。

**为什么不能直接叠出“addon 手臂 + FA 腿/身”**：

- 这是两个动画引擎写同一个 `PlayerModel`。PlayerAnimator 在模型 setup 阶段写关键帧；EMF 在**模型部件渲染时**（`EMFModelPartWithState.render` → `root.animate()`）再写一遍，时间上更晚。EMF 的玩家包对 `right_arm/left_arm/torso/head/leg` 都有通道，所以任何两边都动的骨骼，**EMF 赢**。
- 而且 EMF 的 `resetPlayerModelEachRender_v2` 默认每帧复位玩家部件，playerAnimator 写的手臂也会被冲掉。
- 结论：**靠“只换资源包”叠不出这个组合**。纯资源包只能二选一：要么 EMF CEM 包，要么 playerAnimator JSON（且必须装 addon + PlayerAnimator）。

**可行的路线**：

1. **纯资源包（最接近你说的 FA 方式）**：写一个 EMF CEM 玩家包，在 FA 的腿/身动画之上加一段“持枪”手臂动画。EMF 有现成变量 `is_holding_item_right`（`EMFMath.isHoldingItem`，主手非空即为 true），枪在主手时就能命中，不需要 CGC 状态。  
   限制：只能用 JPM 重写，**不能直接复用 TaCZ 的 `player_animation.json`**（格式不同）；而且只能做“静态持枪/行走持枪”，做不出 CGC 的瞄准/换弹/开火，因为这些状态 EMF 看不到，除非 CGC 额外把状态桥接成 EMF 变量。

2. **代码层做叠层（保留 addon 上半身 + FA 下半身）**：需要在 addon/CGC 侧加兼容，让上半身关键帧在 EMF 的渲染期动画**之后**再写回（或让 EMF 跳过手臂通道），并把 `hold_upper` 裁成只剩 `right_arm/left_arm`，腿部/身体继续由 FA 提供。这不是资源包能完成的，属于代码改动。

3. **单引擎**：关掉 EMF 对玩家模型的处理，全用 playerAnimator（臂/腿都走 addon），代价是失去 FA 的身体/腿部动画。

所以，直接回答你的两个“能否”：

- “像 FA 那样只用一个资源包覆盖举枪动画” —— **可以，但那个包必须是 EMF CEM/JPM 包**，且只能覆盖静态持枪一类的姿态，不能复用 TaCZ 的 JSON，也覆盖不了 CGC 的瞄准/换弹/开火。
- “复用 addon 的手部，腿/身仍用 FA” —— **不能靠叠资源包实现**；要么改成 EMF JPM（放弃复用），要么在代码层做优先级/叠层处理（并裁剪 `hold_upper` 只留手臂）。

需要的话，我可以先按方案 1 把第一人称手部的 EMF 抑制补上；第三人称那条线更适合单独评估走“EMF JPM 包”还是“代码层叠层”。

# 

[fork1](#fork1)
[fork4](#fork4)

# fork1

```
先做内置反射注册，写在core1.20.1，并说明一下反射开销是否在运行时不存在
```

# 

I'll implement the reflection-based EMF pause registration in `core`, first verifying the exact EMF 1.20.1 (3.3.12) API surface and CGC's compat/init patterns.

EMF mod id and API confirmed. Implementing the compat class now.

Now compiling the core module to verify.

Compiles clean. I notice two docs changes in the working tree that I did not make — let me check them so I don't collide.

已完成，改动都在 `core`（core1.20.1 检出），`./gradlew :core:compileJava` 通过。

## 改了什么

**新增** [EntityModelFeaturesCompat.java](core/src/main/java/dev/xcolorful/customgun/client/compat/emf/EntityModelFeaturesCompat.java)

- `init()`：`isModLoaded("entity_model_features")` → `Class.forName("traben.entity_model_features.utils.EMFAnimationPauseHandler")` → `getField("pauseListeners")` → 往这个 public static `List` 里 `add` 一个 lambda。
- 该 lambda 返回 `renderingFirstPersonArm`，只有 `beginFirstPersonArmRender()` / `endFirstPersonArmRender()` 之间为 true。

**接线**

- [ClientSetup.java:35](core/src/main/java/dev/xcolorful/customgun/client/init/ClientSetup.java:35)：和 ShoulderSurfing/PlayerRevive 一起，在 `onClientSetup` 调 `EntityModelFeaturesCompat.init()`。
- [ClientRenderHelper.java:184](core/src/main/java/dev/xcolorful/customgun/client/util/ClientRenderHelper.java:184)：`arm.resetPose()` 之后、`arm.render` 之前 begin，`sleeve.render` 之后 end（1.20.1 分支）。

**生效原理**：EMF 的 `EMFModelPartRoot.animate()` 先查 `shouldAnimationsPause(state)`，返回 true 就整段跳过 `animation.run()`。于是 `arm.render` / `sleeve.render` 内部不会再按 CEM 公式覆盖手臂，`resetPose()` 的清零保持到绘制。非枪物品仍走原版 `renderHand`，FA 的第一人称手动画不受影响。

## 反射开销：运行时基本为零

- **反射只发生在 `init()`**：`Class.forName` / `getField` / `get` 各一次，之后没有任何 `Method.invoke` 或字段查找。
- **注册的是非捕获 lambda**（只读静态字段），JVM 会缓存成单例，不会每帧 `new`；EMF 通过普通 `Function.apply` 接口调用它，不是反射。
- **返回值**是 `Boolean.TRUE/FALSE` 缓存常量，不产生装箱分配。
- **每帧新增**：`begin`/`end` 两次静态布尔写，加上 EMF 检查时一次布尔读。没有反射、没有分配。
- **EMF 未安装**：`isModLoaded` 直接返回，连 `Class.forName` 都不执行；`begin/end` 只多一个 `if (available)` 分支。
- **对其它实体的影响**：EMF 给所有实体的暂停检查多迭代一个 listener（一次接口调用 + 布尔读），可忽略；而且该 lambda 在非 CGC 手部渲染期间返回 false，不改变原有行为。

唯一耦合点是 EMF 的 `pauseListeners` 字段名。若 EMF 大版本改名，`init()` 会抛 `RuntimeException` 启动失败——这与现有 ShoulderSurfing 反射兼容的失败方式一致，便于第一时间发现。

## 验证状态

- 已编译通过；**未进游戏实测**（我这边无法启动客户端）。
- 工作区里 `docs/architecture/client/Home.md` 和 `docs/deprecated/prompt/#102 EMF-compat.md` 有改动，不是我这次改的，我没动。

# 

[fork2](#fork2)
[fork3](#fork3)

# fork2

```
看一下26.2里ClientRenderHelper延迟渲染是否也用现在的方式包住来兼容EMF，如果不是就在1.20.1里说明
```

# 

I'll inspect the 26.2 worktree's `ClientRenderHelper` first (read-only), then decide what to note in 1.20.1.

26.2 has no `EntityModelFeaturesCompat`, and its arm render runs inside the `submitCustomGeometry` flush lambda. Let me confirm there's no other EMF handling there and read the current 1.20.1 block.

Confirmed: 26.2 has no EMF compat, and its arm render is deferred inside `submitCustomGeometry`. I'll add the explanation in the 1.20.1 call site.

## 结论：26.2 没有用现在的方式包住

看了 `D:\Github\Custom-Gun-Continued-26.2neoforge`：

- 整个 `core` / `neoforge-compat` 里**没有任何 EMF 相关代码**（没有 `EntityModelFeaturesCompat`，也没有 `begin/endFirstPersonArmRender`）。
- 26.2 的 [ClientRenderHelper.java:166](D:\Github\Custom-Gun-Continued-26.2neoforge\core\src\main\java\dev\xcolorful\customgun\client\util\ClientRenderHelper.java:166) 是：

```java
collector.submitCustomGeometry(matrixStack, bakedRenderType, (pose, vertexConsumer) -> {
    ...
    arm.resetPose();
    ...
    arm.render(_poseStack, vertexConsumer, combinedLight, OverlayTexture.NO_OVERLAY); // [26.2, )
});
```

也就是说 `resetPose` / `arm.render` 是在 **flush 回调**里执行的，不是提交时。现有 1.20.1 的 begin/end 包在 `renderFirstPersonArm` 调用点，在 26.2 只能包住 `submitCustomGeometry` 这一次提交，**包不到真正执行 `arm.render` 的延迟回调**，所以对 EMF 无效。

在 26.2 里要生效，得把 begin/end 挪进那个 lambda 内部；而且 flush 时 `EMFState` 的玩家渲染状态可能已经卸载（EMF 的状态是在 `submitHandsWithItems` 返回后 unmount 的），`shouldAnimationsPause(null)` 会直接返回 false，暂停监听不一定被命中——这一点需要按 26.2 的 EMF 实现单独验证，不能直接搬 1.20.1 的写法。

## 已在 1.20.1 里补说明

没有改 26.2 工作树（按约定只动当前任务分支）。在 [ClientRenderHelper.java:216](core/src/main/java/dev/xcolorful/customgun/client/util/ClientRenderHelper.java:216) 的 `endFirstPersonArmRender()` 后加了 `[26.2, )` 注释，写明：

- 26.2 走 `submitCustomGeometry` 延迟提交，`arm.render` 在 flush 回调执行；
- begin/end 必须挪进 lambda；
- flush 时 EMF 玩家状态是否仍挂载、暂停监听是否命中需单独确认；
- 26.2 分支当前未实现对应处理。

# 

```
目前只是先探测一下26.2里是否按这个方式包裹，需要查EMF26.2的实现；如果lambda是指collector.submitCustomGeometry(，那应该已经在lambda里了？
```

# 

你说得对，我上一条的表述含糊了：`arm.render` 本来就在 `submitCustomGeometry` 的 lambda 里，我指的“挪进 lambda”是 begin/end 这两个调用要加在同一个 lambda 内。现在按你说的，先去查 EMF 26.2 的实现，确认 flush 阶段 EMF 的状态还在不在、`root.animate()` 走哪条路。

`versions/26.2-neoforge` 只有 gradle.properties，源码是同一份带 `//#if MC >= …` 的预处理源。我先按 MC=26.2 的条件读关键实现（state 生命周期、submit 阶段的 animate）。

关键发现：EMF 的 `Mixin_ModelPartRenderer` 只对 `MC >= 12109 && MC < 26.2` 生效——26.2 走的是另一条路。我继续核对 `EMFState.state()` 的生命周期和 26.2 的 flush 时机。

`submitCustomGeometry` 只是把 lambda 存进 `SubmitNodeCollection`，`drainPhases` 之后才执行——确实是延迟的。我再确认 26.2 的 `ModelPart.render` 重载和 EMF 在 26.2 的专门分支。

核对完了：26.2 的 `ModelPart` 4 参 `render` 会虚分派到 5 参，所以 EMF 的 `EMFModelPartWithState.render → root.animate()` 在 flush 阶段确实会跑；但 EMF 的玩家状态在 `submitHandsWithItems` 返回时就 unMount 了。我把 1.20.1 的说明改成已核实的结论。

先回答 lambda 的疑问：**是的，`arm.resetPose()` / `arm.render()` 本来就在 `collector.submitCustomGeometry(...)` 的 lambda 里**。我之前说“挪进 lambda”指的是 begin/end 这两个调用（1.20.1 里在调用点外层）在 26.2 要加进那个 lambda 内，表述不清楚，抱歉。

## 核对 EMF 26.2 后的结论：暂停监听在 26.2 不成立

按 `versions/26.2-neoforge` 的版本条件（`MC=26.2`、`NEOFORGE=true`）读源码：

1. **状态生命周期**  
   `Mixin_WrapFirstPersonHandRender` 在 26.2 用 `@WrapMethod("submitHandsWithItems")` 包 `ItemInHandRenderer.submitHandsWithItems`：`pre()` mount `manualPlayerState()`，`finally post()` unMount。也就是说**方法一返回，状态栈就弹掉了**。

2. **lambda 真正执行的时间**  
   `SubmitNodeCollector.submitCustomGeometry` 只是把 lambda 存进 `SubmitNodeStorage` / `SubmitNodeCollection`（`SubmitNodeStorage.java` 的 `submitCustomGeometry`），真正执行在之后的 `drainPhases` 阶段。所以 CGC 的 lambda 跑的时候，`submitHandsWithItems` 已经返回，状态已 unMount。

3. **`EMFState.state()` 的实现**  
   `EMFState.state()` = `ETFState.state()` = `stateStack.peek()`；`unMount()` 把 mount 的玩家状态 pop 掉后栈顶为空 → `null`。

4. **`shouldAnimationsPause(null)` 直接返回 false**  
   反编译字节码确认第一句就是 `if (state == null) return false;`，**根本不会遍历 `pauseListeners`**。所以把 begin/end 放进 lambda 也没用，我们的暂停监听不会被调用。

5. **26.2 没有 EMF 侧的兜底**  
   `Mixin_ModelPartRenderer`（1.21.9–26.1 里给 mod 自绘部件设 `isFirstPersonHand` / `isPlayerArm` 的那段）条件是 `MC >= 12109 && MC < 26.2`，**26.2 上是空实现**。CGC 又不走 `renderHand`，所以 `isFirstPersonHand` 始终 false。

6. **手臂仍会被覆盖**  
   26.2 的 `ModelPart.render(4 参)` 内部虚调用 5 参 `render(..., int color)`；EMF 的 `EMFModelPartWithState.render` 覆写的正是 5 参，里面仍会 `root.oneTimeRunnable(); root.animate()`。flush 时 state 为 null，`animate()` 会继续执行 `animation.run()`（用降级/空变量算一遍），仍然会覆盖 `resetPose`。

## 26.2 需要改成别的思路

暂停监听依赖“有玩家状态”，26.2 的 flush 阶段没有，所以不能照搬。可行的方向是**利用 EMF 自己的“每实体每帧一次”守卫**：

- 在 **submit 阶段**（state 还挂着时）先对 `arm` 做一次 `visible=false` 的预渲染 / 空渲染，触发 `EMFModelPartRoot.animate()`；
- 到 **flush 阶段**再 `resetPose()` + 正式 `arm.render`，此时 `lastMobCountAnimatedOn == entityRenderCount`，`animate()` 变成 no-op，清零保持。
- `entityRenderCount` 在 `pre()` 里加一，submit 和 flush 之间不变，所以这个守卫能挡住 flush 的这次重跑。

这属于 26.2 的独立实现，等你要动 26.2 时再落。

## 1.20.1 的说明已更新

[ClientRenderHelper.java:216](core/src/main/java/dev/xcolorful/customgun/client/util/ClientRenderHelper.java:216) 的 `[26.2, )` 注释已改为上面核实后的结论（flush 时 `EMFState.state()` 为 null、暂停监听不生效、需要在 submit 阶段先消耗守卫）。26.2 工作树未改动。

# fork3

```
看一下DefaultShooterAnimator在有第三人称玩家动画的时候是否会干扰EMF的手部动画？
能否获取是否有第三人称玩家动画的信息并提前取消内置动画或覆盖？
```

# 

I'll trace `DefaultShooterAnimator` and how it writes player poses in third person, then check the detection points for an active third-person player animation.

Key finding: `ShooterAnimationManager` already skips `DefaultShooterAnimator` when the addon's `playAnimation` returns true. Let me read the injection point and the addon's takeover logic.

Now let me check EMF's per-part "is this animated by EMF" API, which is the cleanest detection point.

`isSetByAnimation` is never set in 3.3.12, so `isModelPartAnimatedByEMF` is unreliable. Let me confirm the model-level API and the render/reset ordering.

## 结论

**有 addon 的第三人称动画时，`DefaultShooterAnimator` 已经被跳过了**，不会干扰 EMF；只有 EMF 时，它仍会写手臂，但 EMF 在部件渲染期会覆盖掉，最终画面以 EMF 为准。

## 实际调用链

1. [HumanoidModelMixin.java:28](core/src/main/java/dev/xcolorful/customgun/client/mixin/model/HumanoidModelMixin.java:28)：`HumanoidModel#setupAnim` 的 TAIL 调 `setRotationAnglesHead`；`ageInTicks == 0`（第一人称）直接返回。
2. [ShooterAnimationManager.java:96](core/src/main/java/dev/xcolorful/customgun/client/animation/shooter/ShooterAnimationManager.java:96)：

```java
if (PlayerAnimatorCompat.playAnimation(entityIn, gunDisplayInstance, limbSwingAmount)) return;
this.playVanillaAnimation(...);   // ← DefaultShooterAnimator / AddonShooterAnimator
```

addon 的 `PlayerAnimatorCompatMixin` 在枪有 `player_animator` 数据时 `setReturnValue(true)`，所以**内置动画这一行根本不会执行**。这一层已经是“有第三人称玩家动画就取消内置”的现成机制。

3. 只有 EMF（没装 addon，或该枪没有 addon 动画）时：`playVanillaAnimation` 执行，`DefaultShooterAnimator` 在 `setupAnim` 末尾写 `right_arm/left_arm` 的 x/y/zRot（[DefaultShooterAnimator.java:41](core/src/main/java/dev/xcolorful/customgun/client/animation/shooter/animator/DefaultShooterAnimator.java:41)）。
4. EMF 的 `EMFModelPartWithState#render` 在每次绘制部件前跑 `root.animate()`，按 JPM 写 `right_arm/left_arm/torso/head`。它在 `setupAnim` **之后**，所以覆盖了内置动画的手臂。

补充一点：`AddonShooterAnimator` 只是替换了 `DEFAULT` 分类并**委托给** `DefaultShooterAnimator.INSTANCE.animateShooter`；所以“addon 装了但该枪没动画数据”时，内置姿态仍会生效，这是有意的回退。

**会不会干扰 EMF**：

- FA 玩家包（`right_arm.*` / `left_arm.*` 都有通道）→ 内置的手臂写被完整覆盖，**不可见**。
- 如果某个 CEM 包只动腿、不动手臂 → 内置的举枪姿态会保留下来。这是唯一会“混进”EMF 结果的情况。
- `DefaultShooterAnimator` 只写三轴旋转，不写 `tx/ty/tz`、也不写 `head/body`，所以不会污染 EMF 的输入变量。

## 能否检测并提前取消

可以，但要选对 API：

- **addon 的第三人称动画**：`PlayerAnimatorCompat.playAnimation(...)` 的返回值就是“是否接管”，现成可用；如果只想要查询而不播放，addon 侧有 `AnimationManager.hasPlayerAnimator3rd(display)`（core 的 `hasPlayerAnimator3rd` 目前是废弃 stub）。
- **EMF 的玩家动画**：用 **model 级** `EMFAnimationApi.isModelAnimatedByEMF(EntityModel<?>)`（或 `isModelCustomizedByEMF`）。
   - 不要用 `isModelPartAnimatedByEMF(ModelPart)`：我在 3.3.12 的 jar 里核对过，它依赖的 `isSetByAnimation` 只在构造器里置 `false`，全 jar 没有任何写入点，**永远返回 false**。
   - 该 API 需要 model 实例；`HumanoidModelMixin` 里的 `this` 就是它（`PlayerModel`），可以传进去。
   - 反射每帧调用一次 `Method.invoke`，建议在 `EntityModelFeaturesCompat` 里按 model 实例缓存（`WeakHashMap` 或资源重载时清空），避免每实体每帧反射。

**落地位置**：检查要放在 `playVanillaAnimation` 之前，而不是 `setRotationAnglesHead` 开头——否则会连 addon 的 `playAnimation` / `stopAllAnimation` 一起跳过，导致停止持枪后 playerAnimator 图层残留。

因为 `IShooterAnimationManager#setRotationAnglesHead` 目前没有 model 参数，需要加一个带 `EntityModel<?>` 的重载（给旧签名一个 default 委托即可），由 `HumanoidModelMixin` 调用新重载。

## 取消还是覆盖

建议**取消内置**（让 EMF 赢）：覆盖需要在内置写完之后再抢回手臂，而 EMF 是渲染期写入，只能像第一人称那样暂停 EMF 或事后重写，代价大且会把 EMF 的腿部也一起影响。取消的代价是：EMF + 只动腿的 CEM 包会失去内置举枪姿态——对 FA 包没有影响。

需要的话我按这个方案加：`EntityModelFeaturesCompat.isModelAnimatedByEMF`（带缓存）+ `IShooterAnimationManager` 的 model 重载 + 在 `playVanillaAnimation` 前跳过。

# 

```
目前测试环境是不装CGC Animation Addon的
测试下来冲刺时：
- 举剑没有抬手
- 举蓄满的弩会抬手
- 举弓（没蓄力）没有抬手
- 举枪时镜头不动时保持抬手，当转动镜头时会手掉下去然后恢复，转的快的时候可能会抖得多一点

排查下原因，是否需要取消DefaultShooterAnimator，或者能否直接让持枪时直接用弩蓄满时的手部动画
```

# 

I'll inspect FA's third-person arm formulas to see whether EMF explains the "drop on camera rotation" behavior.

FA's idle arm formula has `headyaw_speed`/`headpitch_speed`/`headyaw_drag` terms — that matches the "drop on camera rotation". Let me confirm how EMF applies these (absolute vs relative to the vanilla pose), since the charged-crossbow pose still shows.

The third-person arm formulas matter here. Let me check the sprint/idle variables and head-speed definitions in FA's pack.

Let me check FA's equipment animation (item-holding arm poses), which could explain a raised gun arm under EMF.

Let me verify on 1.20.1 that the third-person model render actually dispatches through EMF's overridden 8-arg `render` (which is what runs `root.animate()`).

Let me verify in the actual 3.3.12 jar that the part `render` triggers EMF's animation (this decides whether EMF overwrites the setup-time arm pose on 1.20.1).

This behavior pattern suggests EMF's player *animation* may not actually be running (only its model). Let me check the test logs for EMF animation errors.

The applier's semantics (set vs add) decide whether EMF preserves the vanilla crossbow pose. Let me check it in 3.3.12.

DefaultShooterAnimator tracks `head.yRot`; let me confirm what `netHeadYaw` is relative to in 1.20.1 (body lag is the suspected transient source).

# 

```
看下像dev.xcolorful.cgctactical.core.item.throwable.ThrowableItem这样加个UseAnim.CROSSBOW再让手持枪械的时候始终是使用状态是否能自动适配动画？
以及这个做法是否有更好的兼容性？
```

# 

You've sent a follow-up; I'll fold it in. Let me look at the addon's `ThrowableItem` and how CGC's gun item currently exposes use state.

Let me verify whether vanilla's arm-pose selection keys off `getUseAnimation()` or the item identity, and what `isUsingItem` affects.

`getArmPose` keys off `UseAnim` for the *using* case but yields `CROSSBOW_CHARGE`, not `CROSSBOW_HOLD`. Let me confirm the side effects of `isUsingItem` on speed/sprinting, and how CGC's gun item exposes client extensions.

Let me confirm the `getArmPose` structure and the `isUsingItem` side effects (sprint/rotation) in 1.20.1.

Let me confirm the sprint gate, the `CROSSBOW_HOLD` two-handed flag, and the Forge `getArmPose` signature.

Let me confirm the charge-vs-hold difference to be precise.

## 直接回答：`UseAnim.CROSSBOW` + 常驻“使用中”不行，兼容性反而最差

### 1. 它拿不到“蓄满”姿态，拿到的是“拉弩中”

1.20.1 的 `PlayerRenderer#getArmPose`（`PlayerRenderer.java:103-145`）只在 `getUsedItemHand() == hand && getUseItemRemainingTicks() > 0` 时读 `UseAnim`：

```java
if (useanim == UseAnim.CROSSBOW && hand == player.getUsedItemHand()) {
    return HumanoidModel.ArmPose.CROSSBOW_CHARGE;   // 不是 HOLD
}
...
} else if (!swinging && stack.getItem() instanceof CrossbowItem && CrossbowItem.isCharged(stack)) {
    return HumanoidModel.ArmPose.CROSSBOW_HOLD;      // 要求真的是 CrossbowItem
}
```

所以自定义枪：

- 就算常驻 `isUsingItem`，也只能命中 `CROSSBOW_CHARGE`，走 `AnimationUtils.animateCrossbowCharge`——按 `getTicksUsingItem()/25` 从“拉弩”插值到接近满，姿态 `yRot=-0.8`，和真正的 `CROSSBOW_HOLD`（`yRot=-0.3+head.yRot`、`xRot=-π/2+head.xRot+0.1`）不是一套。
- 想走 `HOLD` 分支必须 `item instanceof CrossbowItem`，自定义 `GunItem` 做不到。

### 2. “常驻使用状态”会直接破坏玩法

`isUsingItem()` 不是随便设的客户端标志，它是服务端同步的 `startUsingItem` 状态。常驻会产生这些硬副作用（1.20.1 实测代码）：

- `LocalPlayer.aiStep`：`isUsingItem` 时 `leftImpulse *= 0.2F; forwardImpulse *= 0.2F` → **移速只剩 20%**。
- `LocalPlayer.canStartSprinting()`：要求 `!this.isUsingItem()` → **不能起跑**。你测试的正是“冲刺时”，这一条就等于判死刑。
- `LivingEntity.updateUsingItem` 每 tick 调 `onUseTick`，切物品/松手调 `releaseUsing`；和射击的右键逻辑、盾牌、其他 mod 的 `isUsingItem` 判断全都会打架。
- 服务端/其他玩家也要同步，否则第三人称看不到；而客户端单方面“常驻使用”又会被服务端纠正。

所以这个做法**兼容性最差**，不建议。

## 更好的做法：`IClientItemExtensions#getArmPose`

CGC 的枪已经在 `forge-compat/.../GunItemMixin.java:29-37` 注册了 `IClientItemExtensions`，直接加一个方法即可：

```java
@Override
public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
    return HumanoidModel.ArmPose.CROSSBOW_HOLD;
}
```

- 它是 Forge 官方扩展点，`PlayerRenderer#getArmPose` 末尾（`PlayerRenderer.java:141-142`）会对**所有玩家**调用，返回 `CROSSBOW_HOLD` 后 `HumanoidModel.poseRightArm` 自动走 `AnimationUtils.animateCrossbowHold`——正好是“弩蓄满”姿态。
- 纯客户端、per-item、**零玩法副作用**：不改 `isUsingItem`、不影响冲刺/移速/服务端/其他 mod。
- 注意 `CROSSBOW_HOLD` 是 `twoHanded=true`（`HumanoidModel.ArmPose` 常量表），会同时摆副手。如果枪要单手，用 Forge 的 `ArmPose.create(name, false, transformer)` 定义自己的单手姿态（`HumanoidModel.java:445`），也走同一扩展点。

**需要同步改一处**：`DefaultShooterAnimator` 在 `HumanoidModel.setupAnim` 的 TAIL 执行，晚于 `poseRightArm`，会把这个 `ArmPose` 覆盖掉。要让 `getArmPose` 生效，得让 CGC 在持枪时不再跑 `playVanillaAnimation`（或者只在瞄准时跑）。否则两者姿态接近，但控制权仍在 CGC 手里。

## 与 EMF 的关系（关键）

`getArmPose` / `UseAnim` 都只影响 **vanilla `HumanoidModel`**。EMF 的 applier 是绝对赋值（`part.xRot = value`，已核对 3.3.12 字节码），并且它在**部件渲染期**执行，晚于 `setupAnim`。所以：

- 装了 EMF/FA 时，`getArmPose` 给的姿态和 `DefaultShooterAnimator` 一样都会被 EMF 覆盖，**不会因为 `is_using_item` 就自动变成弩姿**（FA 的 JPM 只把 `is_using_item` 用在长矛蓄力上）。
- 要在 EMF 下保留这个姿态，仍然得走前面说的“持枪时暂停 EMF 对手臂部件的写入”，这是两条独立的线。

## 兼容性排序

1. **最好**：`IClientItemExtensions#getArmPose` 返回 `CROSSBOW_HOLD` 或自定义单手 `ArmPose`——纯客户端、无副作用、对所有玩家生效。
2. **次之**：保留 `DefaultShooterAnimator`（它本来就是这个姿态，缺点是要自己处理站位/朝向）。
3. **最差**：`UseAnim.CROSSBOW` + 常驻使用——拉弩姿态、锁冲刺、移速 20%、服务端同步问题。

补充一点：`getArmPose` 只被 `PlayerRenderer` 查询，非玩家的人形生物（比如拿枪的僵尸）不会走它，那类实体仍需要 `DefaultShooterAnimator`。

要我按方案 1 接进 `GunItemMixin`，并让 `DefaultShooterAnimator` 在持枪时让位（`getArmPose` 优先）吗？

# 

```
26.2neoforge IItemExtension没有这个扩展点
需要研究这个做法在26.2是否成立，如不成立就不再1.20.1做

最理想的状态是能在原版下用弩蓄力状态+瞄准时把持枪手伸直，在EMF下能用弩动画+瞄准时抬手（可以加资源包动画）
如果EMF不行，始终保持弩蓄力姿势也行

不考虑UseAnim.CROSSBOW方案
先看能不能检测动画并暂停DefaultShooterAnimator写入
```

# 

I'll check the 26.2 NeoForge workspace for the item client-extension API, then assess the "detect animation + pause DefaultShooterAnimator" path.

26.2.0.88 sources are present. Let me locate the item client-extension and arm-pose APIs.

`getArmPose` does exist in 26.2 — on `IClientItemExtensions`, not `IItemExtension`. Let me confirm its source and the call order.

26.2 checks the extension **first**, so it will take priority. Let me confirm the exact `IClientItemExtensions#getArmPose` signature in 26.2.

26.2 does have it — on `IClientItemExtensions`, and it's consulted first. Let me confirm how an item registers client extensions in 26.2 and whether CGC's 26.2 side already does.

Let me confirm the 26.2 side has the same mixin hook and `ArmPose` constants.

Let me confirm the 26.2 core shares the same manager/hook and check CGC's existing client-extension abstraction.

## 26.2 结论：`getArmPose` 存在，只是不在 `IItemExtension`

你查的 `IItemExtension` 是 common 层；客户端专用扩展在：

```java
net.neoforged.neoforge.client.extensions.common.IClientItemExtensions
  default HumanoidModel.@Nullable ArmPose getArmPose(LivingEntity entityLiving, InteractionHand hand, ItemStack itemStack)
```

26.2.0.88 的 `AvatarRenderer.getArmPose`（`net/minecraft/client/renderer/entity/player/AvatarRenderer.java:96-99`）**第一步**就查它，甚至排在 `isEmpty` 和 `UseAnim` 之前：

```java
var extensions = IClientItemExtensions.of(itemInHand);
var armPose = extensions.getArmPose(avatar, hand, itemInHand);
if (armPose != null) return armPose;
```

所以在 26.2 返回 `CROSSBOW_HOLD` 不但成立，优先级还比 1.20.1 更高（1.20.1 是在方法末尾查）。26.2 还多了一个 `IClientItemExtensions#setupModelAnimations(...)` 钩子，可以作为以后给单件物品做手臂动画的入口。

注册方式两版不同，但 CGC 都已具备：

- 1.20.1：`forge-compat/.../GunItemMixin.java:29` 的 `initializeClient(Consumer<IClientItemExtensions>)`。
- 26.2：`neoforge-compat/.../NeoModItems.java:48` 的 `RegisterClientExtensionsEvent`（目前是空壳校验），在 `event.registerItem(new IClientItemExtensions(){ getArmPose... }, gunItem)` 即可。

**所以不需要放弃 1.20.1。**

## “检测动画并暂停 DefaultShooterAnimator 写入”：可行

两版 `ShooterAnimationManager.setRotationAnglesHead` 结构一致（26.2 在 `core` 同一份），关键在两行：

```java
if (PlayerAnimatorCompat.playAnimation(...)) return;   // 第 96 行：addon/playerAnimator 已接管
this.playVanillaAnimation(...);                        // 第 99 行：DefaultShooterAnimator
```

方案：

1. `IShooterAnimationManager` 加一个带 `EntityModel<?>` 的重载（default 委托旧方法），`HumanoidModelMixin` 把 `this`（`HumanoidModel`）传进去。26.2 的 mixin 走 `setupAnim(HumanoidRenderState)`，同样是 `this`。
2. `ShooterAnimationManager` 在第 96 行之后、第 99 行之前加：
   ```java
   if (EntityModelFeaturesCompat.isModelAnimatedByEMF(model)) return;
   ```
   这样 addon 的 `playAnimation`/`stopAllAnimation` 语义不变，只跳过内置写入。
3. `EntityModelFeaturesCompat.isModelAnimatedByEMF(Object model)`：反射调用 EMF 的**模型级** API `EMFAnimationApi.isModelAnimatedByEMF(EntityModel<?>)`。
    - 不要用 `isModelPartAnimatedByEMF`：3.3.12 里它依赖的 `isSetByAnimation` 初始化后从未被置 true，恒 false。
    - 用 `WeakHashMap<EntityModel<?>, Boolean>` 按模型实例缓存，避免每帧反射；资源重载会换模型实例，缓存自然失效。
    - EMF 未加载时返回 false，行为和现在一致。

**检测语义**：`isModelAnimatedByEMF` = EMF 根模型 `hasAnimation()`（有 JPM 就是 true）。playerAnimator 那边 `playAnimation` 的返回值已经是“有没有接管”，两者合起来覆盖两类第三方动画。

**代价**：EMF 接管后手臂归 EMF；若 FA 包不写手臂，才会留下 `getArmPose`/原版 `setupAnim` 的姿态。也就是说这步只解决“别打架”，不保证 EMF 下一定是弩姿。

## 最理想状态怎么拼

- **原版**：`getArmPose` 返回 `CROSSBOW_HOLD`（或 `ArmPose.create("GUN_HOLD", false, transformer)` 自定义单手姿态），transformer 里读 `ILivingShooter` 的瞄准进度，把“弩蓄力 → 伸直”一起做掉。这样就不再依赖 `DefaultShooterAnimator` 写玩家手臂；它只保留给非玩家的人形生物（`AvatarRenderer` 的扩展点只覆盖玩家）。
- **EMF**：用 EMF 的公共 API `EMFAnimationApi.registerSingletonAnimationVariable(name, modid, desc, BooleanSupplier)`（反射注册，和现有 compat 同一套路）暴露两个变量，例如：
    - `cgc_holding_gun`（是否持 CGC 枪）
    - `cgc_aim_progress`（0~1）

  然后资源包的 JPM 就能写 `if(var.cgc_holding_gun, <弩姿>, <正常>)`，并用 `cgc_aim_progress` 插值抬手。这就是你说的“EMF 下用弩动画 + 瞄准抬手（加资源包动画）”，而且完全不和 EMF 抢写入。
- **兜底（EMF 包不做）**：用 EMF 的 `pauseCustomAnimationsForThesePartsOfEntity(player, rightArm, leftArm)`（反射）暂停 EMF 对手臂通道的写入，让 `getArmPose`/内置姿态显示，腿/身体仍归 FA。注意 EMF 的 held-item positioner 可能仍按 CEM 手臂摆枪，需要实测。

## 建议顺序

1. 先落 `EntityModelFeaturesCompat.isModelAnimatedByEMF` + manager 的 model 重载 + 跳过 `playVanillaAnimation`（两版同一份 core）。
2. 再在 1.20.1 `GunItemMixin` 和 26.2 `RegisterClientExtensionsEvent` 里接 `getArmPose`（先返回 `CROSSBOW_HOLD`）。
3. EMF 变量注册 + 资源包 JPM 作为第三阶段，决定“EMF 下瞄准抬手”是否走包。

要我先做第 1、2 步吗？

# 

```
需要研究下如果做资源包的话能否只覆盖手的动作（即加载PA玩家动画的同时把他资源包里手部动作用叠加的资源包给替换掉）
可以接受没有瞄准时抬手，直接复用FA+Player-v1.1.zip的弩动画，只让动画把持枪检测为弩蓄满即可（完全不加新资源包），最好直接往这个方向做
无EMF时也可以接受只有弩蓄满的姿态，如果可以只注册一个原版pose（甚至不是自写transformer）
```

# 

I'll research the resource-pack direction. First, what FA's pack actually keys on for a crossbow-hold arm pose.

This is the key finding: FA **detects the vanilla ArmPose by matching the arm values written by `setupAnim`** (`varb.rcrossbow_hold` compares `rarm_ry`/`rarm_rx` against `-0.3+head_yaw` / `-π/2+head_pitch+0.1`). Let me confirm the variable source and the full detection/capture formulas.

Let me confirm `var.rarm_rx` reads the live model part (set by `setupAnim`).

The key is the exact `setupAnim` ordering (walk bob vs `poseRightArm`). Let me read it, plus FA's `body_yaw`/`head_yaw`.

The mechanism is confirmed: FA detects `CROSSBOW_HOLD` by matching the arm values vanilla `setupAnim` writes (`var.rarm_rx/ry` read `right_arm`). So the fix is to give the gun the vanilla crossbow pose and stop CGC overwriting the arm. Let me confirm the Forge `getArmPose` signature, then implement.

The mechanism is confirmed. Implementing: give `GunItem` the vanilla `CROSSBOW_HOLD` ArmPose, and stop `DefaultShooterAnimator` from overwriting the third-person arm.

Compiles. Let me verify FA's `head_yaw` convention (relative vs absolute) to be sure the vanilla pose matches its detector.

`poseRightArm` does run for a non-using item, so `getArmPose` takes effect. I also see `DefaultShooterAnimator.init()` was commented out on disk — leaving that. Let me recompile and review the diff.

My manager edit was reverted concurrently (the parent is editing in parallel); `DefaultShooterAnimator.init()` is commented out there instead. Let me see what changed in `DefaultShooterAnimator` and rebuild the current state.

**结论：不需要新增资源包。FA+Player 的“弩姿”是按原版写入 `right_arm` 的 rx/ry 值识别的，只要让枪走原版 `CROSSBOW_HOLD`，它就会自动套用弩动画。** 已改 `GunItemMixin` 并编译通过，未提交。

## 资源包覆盖问题

- **不能只覆盖手部**：EMF CEM 是**文件级**加载，`assets/minecraft/emf/cem/player.jem` 及其引用的 `.jpm` 由最高优先级资源包整份胜出，没有按骨骼/通道的跨包合并。想只改手臂，必须复制整份 `player.jem` 再改手臂行（不是薄叠加）。PlayerAnimator 同理，动画文件整体覆盖。
- **但不需要覆盖**：FA 的 `a_player_variables.jpm` 里有：
  ```
  varb.rcrossbow_hold = between(var.rarm_ry, -0.3+torad(head_yaw))
      && between(var.rarm_rx - walkBob, -pi/2 + torad(head_pitch) + 0.1 ± 0.0501)
  var.rarm_rx = right_arm.rx + walkBob - crouchAdjust - body.ry
  var.rarm_ry = wraprad(right_arm.ry)
  ```
  它比对的就是原版 `HumanoidModel.setupAnim` 写进 `right_arm` 的弩蓄满值（`eat` 容差 ±0.0501 正是留给 `bobModelPart` 的）。命中后 `varb.Raction` → `var.raction` → `RarmRX_drag` 捕获手臂并淡入，等于复用 FA 自己的弩动画。**没有 `is_using_item` 条件**，所以不需要“常驻使用状态”。

## 已做改动（1.20.1）

- `forge-compat/.../GunItemMixin.java`：在已有的 `IClientItemExtensions` 匿名类里加
  ```java
  @Override
  public HumanoidModel.ArmPose getArmPose(LivingEntity entityLiving, InteractionHand hand, ItemStack itemStack) {
      return HumanoidModel.ArmPose.CROSSBOW_HOLD;
  }
  ```
  这是原版 pose，没有自写 transformer。
- `DefaultShooterAnimator` 不再注册（并发改动：`ClientSetup` 注释了 `init()`，`init` 标 `@Deprecated`），避免它覆盖原版姿态导致 FA 识别不到。我原先加在 `ShooterAnimationManager` 的 DEFAULT 跳过逻辑已被并发改回，不再重复添加。
- 编译：`:core:compileJava :forge-compat:compileJava` **BUILD SUCCESSFUL**。

## 26.2 结论（成立）

- 扩展点是 `net.neoforged.neoforge.client.extensions.common.IClientItemExtensions#getArmPose(LivingEntity, InteractionHand, ItemStack)`，**不在 `IItemExtension`**。
- 26.2.0.88 的 `AvatarRenderer.getArmPose` **第一步**就查它（`AvatarRenderer.java:96-99`），比 1.20.1 末尾查优先级更高。
- 注册方式：26.2 走 `RegisterClientExtensionsEvent`（`NeoModItems.registerClientExtensions` 目前是空壳）；1.20.1 走 `GunItem.initializeClient`。
- 所以 26.2 可用，1.20.1 的实现方向成立。

## 风险/待处理

1. **addon 回退**：`AddonShooterAnimator.animateShooter` 会委托 `DefaultShooterAnimator.animateShooter`。装了 CGC Animation Addon 且该枪没有 playerAnimator 数据时，回退仍会写手臂，覆盖弩姿、FA 识别失败。需要在那条回退上也跳过。
2. **无瞄准抬手**：`CROSSBOW_HOLD` 是固定姿态，瞄准不会伸直；符合“可以接受”。
3. **趴下/骑乘**：现在也会保持弩姿；若要保留原来的趴下处理，可在 `DefaultShooterAnimator` 里只对趴下保留写入。
4. 代码未提交，等你 review。

# fork4

```
读`#102 EMF-compat.md`
目前已改用原版姿势方案，已经正常工作和复用EMF动画
需要调整手持枪械物品的左右旋转
目前枪械朝向是跟手臂朝向一致的，但是弩蓄满的姿态下左右手不是朝前的，原版弩有对准前方
需要以原版姿势且0 0朝向下弩跟手臂转向角度差，看能不能让枪械也用上这个角度修正
```

# 

I'll read the EMF-compat doc first to see the current vanilla-pose approach.

Now I understand the current vanilla-pose approach. Let me read how CGC renders the gun in third person and the vanilla crossbow-hold pose math.

Let me get the exact vanilla crossbow-hold pose and the third-person item transform.

Vanilla values confirmed: at head 0,0, right arm = yRot −0.3, xRot −π/2+0.1; left arm = yRot 0.6, xRot −1.5. Let me read where CGC applies the gun's third-person transform.

Let me read the vanilla `ItemInHandLayer` transform, the crossbow item model's display, and CGC's old `DefaultShooterAnimator` pose.

This is the key: the old `DefaultShooterAnimator` javadoc explicitly says vanilla's crossbow compensates the −0.3 yaw/−0.1 pitch via `crossbow.json`'s `display.thirdperson_righthand`, which gun models lack. Let me read that display and the ItemInHandLayer base transform.

Let me verify the exact item-transform composition and numerically check what the crossbow's display does to the forward axis.

Let me confirm the gun item model has no display transform (identity), which changes where the correction goes.

CGC's gun item model has no display transform (identity), so the correction can go in `GunItemRenderer.renderByItem` for third person. Let me read the rest of `animateCrossbowHold` (zRot/positions).

Let me numerically verify the correction quaternion and its axis/angle.

The correction is exact: 17.19° about `Rx(xRot)⁻¹·Ŷ`. Let me verify the player layer's override and the `renderItem` target signature.

I have an exact correction. Let me confirm the current `getArmPose` state and that `DefaultShooterAnimator` is disabled before editing.

I have an exact, dependency-free correction: cancel the arm's constant CROSSBOW_HOLD yaw (0.3 rad / 17.19°) for the gun item, using the live arm rotation so it stays exact at any head pitch. Let me implement it in the existing `ItemInHandLayerMixin`.

Now let me compile the affected modules.

`getParentModel()` needs a `@Shadow` since mixins aren't compile-time subclasses. Let me check its visibility.

Build passes. Let me review the final mixin.

Let me confirm `ModelPart.translateAndRotate`'s rotation order matches `rotationZYX`.

Let me validate the premise against the actual crossbow model geometry.

Let me review the final diff to confirm only the intended file changed.

One refinement: cancel the constant directly in the arm's yRot field (matching the old aim pose semantics) rather than a body-Y rotation, so zRot doesn't introduce error.

Implemented and compiling. Let me mark the plan done.

## 能做，而且角度差就是 CROSSBOW_HOLD 自带的常量

先回答“差多少”：

- 原版 `AnimationUtils.animateCrossbowHold`（1.20.1）对持械手写的是 `yRot = ∓0.3 + head.yRot`、`xRot = -π/2 + head.xRot + 0.1`。
- 所以 0,0 视角下，**左右差就是 0.3 rad = 17.19°**（右主手 −0.3，左主手 +0.3）；副手是 ∓0.6（34.38°），但 CGC 的副手枪本来就不渲染。
- 弩看起来朝前，是因为它把这 0.3 交给了 `crossbow.json` 的 `display.thirdperson_righthand`（`rotation: [-90, 0, -60]` 那套）去补；枪械模型没有这层 display，常量就原样变成了枪口的左右偏差。这一点 `DefaultShooterAnimator` 的旧注释里已经写过。

所以“让枪械也用上这个角度修正”= 对枪械抵消持械手 yRot 里的常量。

## 已实现的改动

只改了 [ItemInHandLayerMixin.java](core/src/main/java/dev/xcolorful/customgun/client/mixin/renderer/ItemInHandLayerMixin.java)：

- 在 `ItemInHandLayer.renderArmWithItem` 的 `ItemInHandRenderer.renderItem` 调用点加了一个 `@Redirect`。此时 PoseStack 已经含 `translateToHand` + `Rx(-90°)·Ry(180°)`，手臂姿态已写进去。
- 命中条件：实体是 `Player`、物品是 CGC 枪、`THIRD_PERSON_RIGHT_HAND/LEFT_HAND`。非玩家的人形生物（僵尸拿枪）不会吃到这个修正。
- 修正用**当前手臂的 `xRot/yRot/zRot`** 现算，不是写死 0,0：
  ```
  R  = rotationZYX(z, y, x)
  R' = rotationZYX(z, y + δ, x)      // δ = 右主手 +0.3 / 左主手 -0.3
  X  = (R·B)⁻¹ · R' · B              // B = Rx(-90°)·Ry(180°)
  ```
  等价于把 `arm.yRot` 里的常量去掉、只保留 `head.yRot`，和旧 `_animateShooterAimingMainArm` 的 `yRot = 视线偏航` 一致。用实时值而不是常量，是因为补正轴是 `Rx(xRot)⁻¹·Ŷ`，会随视角俯仰变化；写死 0,0 只在大致水平时准。
- 0,0 时数值上就是绕该轴转 17.189°，已验证 `pose·X == 去掉常量后的姿态`。

编译：`:core:compileJava :forge-compat:compileJava` **BUILD SUCCESSFUL**，未进游戏实测。

## 两个要注意的点

1. **俯仰没动**：弩姿的 `+0.1 rad`（5.73°）仍保留，枪会略朝下。你只提了左右，所以我没一起抵消；要的话在同一处把 `xRot` 也减 0.1 即可。
2. **前提是枪仍走 `CROSSBOW_HOLD`**：修正量 `0.3` 直接对应 `GunItem.getArmPose` 返回的 `CROSSBOW_HOLD`。以后若改回自定义 pose 或改常量，这里要同步。

另外 `docs/deprecated/prompt/#102 EMF-compat.md` 在我开始前就有改动，不是我写的，我没动它。

# 

```
那能不能用内置assets里写json（跟原版一样）的方式来抵消掉？而不使用mixin？
并且当前代码实际上mixin失败，见D:\Temp-File\debug.log第1710行
这样即使需要取消这个修正（仍然用老的player animation addon）也可以加资源包的方式实现
并且把原版弩的所有修正都带上，包括竖直的
```

# 

Let me read the current file, the mixin failure at debug.log:1710, and confirm how `ItemRenderer` applies display transforms.

The mixin failed because `@Shadow` can't find an inherited `RenderLayer` method in the target class. The assets-JSON route avoids that entirely. Let me confirm `ItemRenderer` applies the item display transform before the BEWLR.

`handleCameraTransforms` applies the model's display transform before the BEWLR (line 112 vs 151), so a `gun.json` display works. Let me confirm JOML's `rotationXYZ` order before computing Euler angles.

Confirmed `rotationXYZ` = `Rx·Ry·Rz`. Now let me compute the display rotations for right and left hands (yaw + pitch cancellation).

Verified: a `gun.json` display of `[5.7296, -17.1887, 0]` cancels both yaw and pitch at 0,0. Let me confirm Forge applies display transforms to custom-renderer models.

Forge applies the display transform even for custom-renderer models, so `gun.json` is a valid replacement for the mixin. Let me revert the mixin and add the correction to the built-in model.

The mixin shows as modified with no content diff — likely line endings from my rewrite. Let me check.

Normalized hashes match (mixin is truly reverted); the `M` is only LF vs CRLF. Let me align the line endings with the rest of the working tree.

Let me quantify how the fixed 0,0 display behaves at other head pitches.

The assets route is in place. Let me verify the final state and close out.

## 可以，已改成内置 assets

**Mixin 失败原因**（debug.log:1710）：

```
@Shadow method m_117386_ ... was not located in the target class ItemInHandLayer
```

`getParentModel()` 是 `RenderLayer` 声明的方法（`m_117386_`），继承到 `ItemInHandLayer`。Mixin 的 `@Shadow` 只会在目标类自身查找，不会沿继承链找，所以整个 mixin 应用失败。绕开它当然可以，但按你的要求，现在改成 assets 了。

## 改动

[gun.json](app://localhost/epitaxy/core/src/main/resources/assets/customgun/models/item/gun.json) 增加第三人称 display：

```json
"display": {
  "third_person_righthand": { "rotation": [5.7296, -17.1887, 0] },
  "third_person_lefthand":  { "rotation": [5.7296, -17.1887, 0] }
}
```

- 这组角度同时抵消 CROSSBOW_HOLD 的两个常量：`yRot ∓0.3`（17.1887°）和 `xRot +0.1`（5.7296°）。
- 左手 JSON 故意和右手相同：`ItemTransform.apply(true)` 会自动把 y/z 取反，得到镜像后的修正。
- 生效路径已核对：`ItemRenderer.render` → `ForgeHooksClient.handleCameraTransforms`（第 112 行）→ `BuiltInModel` 默认 `applyTransform` → `getTransforms().getTransform(ctx).apply(...)`，在 `renderByItem`（第 151 行）之前执行，所以对 BEWLR 枪械同样有效。

`ItemInHandLayerMixin` 已还原到改动前，`git status` 里不再有它（只有 `gun.json` 和你在追加的 `#102` 文档）。`:core:compileJava :forge-compat:compileJava` **BUILD SUCCESSFUL**，未进游戏实测。

## 取消修正的方式

资源包覆盖 `assets/customgun/models/item/gun.json` 即可：

```json
{
  "parent": "builtin/entity",
  "gui_light": "front",
  "display": {
    "third_person_righthand": { "rotation": [0, 0, 0] },
    "third_person_lefthand":  { "rotation": [0, 0, 0] }
  }
}
```

这样用老 player animation addon 的玩家把资源包一放就恢复原样，不依赖模组改动。

## 两个必须知道的副作用

1. **它是 0,0 标定，俯仰大了会偏。** 固定 item transform 无法跟随随视角俯仰变化的补偿轴，实测残差：
    
    |头部俯仰|残差|
    |---|---|
    |0°|0°|
    |15°|4.5°|
    |30°|8.9°|
    |45°|13.1°|
    |60°|17.1°|
    |90°|24.3°|
    
    原版弩本身也是固定 display，属于同一类近似；但长枪比弩更容易看出。
    
2. **它对所有持枪的人形生物生效。** display 是物品级的，区分不了实体；僵尸这类非玩家不存在 CROSSBOW_HOLD，也会被多转 17°。之前的 mixin 有 `entity instanceof Player` 这个门，assets 做不到。
    

如果这两条不能接受，就得回到运行时版本——不用 `@Shadow`，改成 `Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player)` 拿 `PlayerModel`（或给 `RenderLayer` 加 accessor），就能按实时手臂姿态精确补正并只作用于玩家，但那样就没有“资源包关闭”这个特性了。

# 

```
目前依然没生效，无论加不加EMF资源包，见debug.log
还是改回运行时方案
能用于全部实体就不要刻意限定成只有玩家
```

# 

Let me see what the log says and how the gun item's model is resolved.

No model-load error for `customgun:gun`. Let me confirm the gun item's actual registry name/model.

Let me check why the display didn't take effect, and the `HumanoidModel` arm-pose field visibility for the runtime fix.

Let me check whether the jar you tested actually contained the `gun.json` change.

The jar did contain the display, so it genuinely didn't apply. Let me check the item's actual model id and the `applyTransform` path.

Let me check the jar and log timestamps to see whether the tested jar actually had the display.

The installed jar at 14:08 was 26.11.39 with the reverted mixin, so the display likely was tested. Let me verify the `builtin/entity` display path against vanilla shield.

The log shows the 14:08 run loaded a `26.11.39` jar, but the installed mods folder now has the old `26.11.35` (no display), and the build artifacts with the display were produced at 14:10 — after the run started. I'll still switch to the runtime version as you asked, and make it apply to any entity whose arm is actually in `CROSSBOW_HOLD`.

Build passes. Let me refresh resources and confirm the refmap maps the accessor and the `renderItem` redirect.

Let me verify the final diff and that `gun.json` is fully reverted.

Let me confirm the build resources no longer carry the display (so a rebuild/test is clean).

## 已改回运行时方案

**上次 mixin 失败的原因**：`getParentModel()` 声明在 `RenderLayer` 上，`ItemInHandLayer` 只是继承；`@Shadow` 只在目标类自身查找，所以报 `m_117386_ was not located in the target class`。这次没有再碰 `@Shadow`，而是加了一个 accessor：

- 新增 [RenderLayerAccessor.java](app://localhost/epitaxy/core/src/main/java/dev/xcolorful/customgun/client/mixin/model/RenderLayerAccessor.java)
    
    ```java
    @Mixin(RenderLayer.class)
    public interface RenderLayerAccessor {
        @Invoker("getParentModel")
        EntityModel<?> cgc$getParentModel();
    }
    ```
    
    已注册进 `customgunclient.mixins.json`，refmap 生成了 `getParentModel -> m_117386_()`。

**修正点**：[ItemInHandLayerMixin.java](app://localhost/epitaxy/core/src/main/java/dev/xcolorful/customgun/client/mixin/renderer/ItemInHandLayerMixin.java) 在 `ItemInHandRenderer.renderItem` 的调用点补旋转：

- 用当前手臂的实时 `xRot/yRot/zRot` 计算，去掉 `CROSSBOW_HOLD` 的常量：`yRot ∓0.3`、`xRot +0.1`，因此左右和上下都修正，且任意视角俯仰下都精确（不是 0,0 固定标定）。
- 条件只有三个：物品是 CGC 枪、第三人称上下文、**该手当前是 `HumanoidModel.ArmPose.CROSSBOW_HOLD`**。没有 `entity instanceof Player`，任何实体只要持械手真处于这个姿态都会修正；不是这个姿态（比如僵尸拿枪）就不会被误转。
- `@Redirect` 的 refmap 已确认映射到 `ItemInHandRenderer.m_269530_`。

`gun.json` 的 `display` 已完全还原（工作区哈希与 HEAD 一致），不会和运行时修正叠加。

编译：`:core:compileJava :forge-compat:compileJava` **BUILD SUCCESSFUL**，未进游戏实测。

## 关于 assets 版本的日志

这份 `debug.log` 里没有任何 model 加载错误；但时间线有个疑点：

- 14:08 的运行加载的是 `mods/customgun-26.11.39-forge-1.20.1.jar`；
- 当前 `E:\Software\Minecraft\1.20.1test\mods` 里只剩 `customgun-26.11.35-forge-1.20.1.jar`（11-02 构建，`gun.json` 没有 display）；
- 带 display 的 `26.11.39` 构建产物时间戳是 **14:10:04/08**，晚于 14:08 的运行开始、早于 14:10:45 退出。

所以那次运行到底有没有加载到带 display 的 jar 无法确认。不管结论如何，现在已按你的要求改回运行时，装新构建后再测即可。

# 

```
目前这个Redirect写法是否影响其他模组的兼容性？是否只能这么写？
是否能获取ItemStack gunItem, LivingEntity livingEntity, InteractionHand hand来调用GunItem的static方法做匹配？
```

# 

Let me read `GunItem`'s static arm-pose method and assess the redirect alternatives.

The `GunItem.getArmPose(ItemStack, LivingEntity, InteractionHand)` javadoc already references a `GunItemPoseCorrection` class. Let me check the current state.

The user has refactored it into `GunItemPoseCorrection`. Let me read the current state.

Let me verify how the arm-pose field is populated (player vs mob) so I can answer the tradeoff accurately.

## `@Redirect` 的兼容性

`@Redirect` 是替换调用：**只有另一个 mod 对同一条 `renderItem` 调用也做 `@Redirect` 时才会冲突**（Mixin 会直接报 `Cannot redirect the same call twice`，整个 mixin 加载失败）。你当前的 mod 组合里没人重定向这条——EMF 的 `MixinHeldItemFeatureRenderer` 是在 `renderArmWithItem` / `translateToHand` 上做 `@Inject`，不是 `renderItem`——所以现在没冲突。

但它不是唯一写法，也不是最稳的。按兼容性排序：

1. **`@Inject` 到同一个 `INVOKE` 点（默认 BEFORE）** — 推荐。不替换调用，只先跑回调改 `PoseStack`，能和别的 `@Inject`、`@Redirect`、`@WrapOperation` 共存。
2. `@WrapOperation`（MixinExtras 已经是依赖）— 也能链式共存，代码多一层 `Operation.call`。
3. `@Redirect`（当前）— 只要有人也 redirect 同一处就爆。
4. 改手臂姿态本身（不写 −0.3/+0.1）— 会让 FA 的 `rcrossbow_hold` 识别不到，不建议。

## 拿三个参数调 `GunItem.getArmPose`

可以。`@Inject` 的 handler 能拿到方法的全部参数（`LivingEntity`、`ItemStack`、`ItemDisplayContext`、`HumanoidArm arm`、`PoseStack`、`MultiBufferSource`、`int`），`InteractionHand` 自己推：

```java
@Inject(method = "renderArmWithItem(...)",
        at = @At(value = "INVOKE",
                 target = "Lnet/minecraft/client/renderer/ItemInHandRenderer;renderItem(...)V"))
private void cgc$correctCrossbowHold(LivingEntity livingEntity,
                                     ItemStack itemStack,
                                     ItemDisplayContext displayContext,
                                     HumanoidArm arm,
                                     PoseStack poseStack,
                                     MultiBufferSource buffer,
                                     int packedLight,
                                     CallbackInfo ci) {
    if (itemStack.isEmpty()
            || IGunGetter.fromItemStack(itemStack) == null
            || (displayContext != ItemDisplayContext.THIRD_PERSON_RIGHT_HAND
                && displayContext != ItemDisplayContext.THIRD_PERSON_LEFT_HAND)) return;

    InteractionHand hand = arm == livingEntity.getMainArm()
            ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
    if (GunItem.getArmPose(itemStack, livingEntity, hand) != HumanoidModel.ArmPose.CROSSBOW_HOLD) return;

    if (!(((RenderLayerAccessor) (Object) this).cgc$getParentModel() instanceof HumanoidModel<?> model)) return;
    boolean leftHand = arm == HumanoidArm.LEFT;
    cgc$_applyCrossbowHoldCorrection(poseStack, leftHand ? model.leftArm : model.rightArm, leftHand);
}
```

注意这里有个语义差：`GunItem.getArmPose` 现在**无条件**返回 `CROSSBOW_HOLD`，而 Forge 只在 `PlayerRenderer.getArmPose` 里查询这个扩展，**怪物不查**。所以僵尸拿枪时，物品声明是 `CROSSBOW_HOLD`，实际手臂却是 `EMPTY/ITEM`——用静态方法判会把僵尸也转 17°。

`HumanoidModel.leftArmPose/rightArmPose` 才是 `setupAnim` 真正用到的姿态：玩家身上它就是 `GunItem.getArmPose` 的结果，怪物身上是怪物自己的姿态。所以“适用全部实体且只在真的处于该姿态时修正”，继续用模型字段更准确。

如果想让 `GunItem.getArmPose` 成为唯一来源，建议同时让它对非枪返回 `EMPTY`，并接受“怪物不会真的摆这个姿势”的前提；否则保持模型字段做门。

# 

```
那就不用GunItem的static方法
用Inject
```

# 

I'll switch `GunItemPoseCorrection` to `@Inject` at the `renderItem` invocation (before the call), keeping the model arm-pose check.

已按你说的改好，`GunItemPoseCorrection` 现在是 `@Inject`：

```java
@Inject(method = "renderArmWithItem(...)",
        at = @At(value = "INVOKE",
                 target = "...ItemInHandRenderer;renderItem(...)"))
private void cgc$renderItemWithCrossbowHoldCorrection(
        LivingEntity livingEntity, ItemStack itemStack,
        ItemDisplayContext displayContext, HumanoidArm arm,
        PoseStack poseStack, MultiBufferSource buffer,
        int packedLight, CallbackInfo ci) { ... }
```

要点：

- 注入点在 `renderItem` 调用**之前**，只修改传入的 `PoseStack`，不替换调用，因此可以和别的 mod 在同一处做 `Redirect` / `WrapOperation` / `Inject` 而不冲突。
- 没有用 `GunItem.getArmPose`；仍然用 `HumanoidModel.leftArmPose / rightArmPose == CROSSBOW_HOLD` 作为门，怪物不会因为没有这个姿态而被误转。
- `leftHand` 现在由方法参数 `arm == HumanoidArm.LEFT` 推出，不再依赖 `renderItem` 的 boolean 参数。
- `@Inject` 的 handler 参数顺序与 `renderArmWithItem` 完全一致，编译通过；refmap 已确认 `renderArmWithItem -> m_117184_`、`renderItem -> m_269530_`。

`RenderLayerAccessor`、`GunItemPoseCorrection` 的 mixin 注册都保持不变。未进游戏实测。

# 
---

```
读26.2的ClientRenderHelper#renderFirstPersonArm，目前测试下来应该是没问题的，检查下EntityModelFeaturesCompat在26.2是否成立，测试用的.jar在D:\Temp-File\下，优先看EMF仓库源码，.jar字节码仅供验证
```

# 

I'll start by reading the docs index and locating the relevant classes.

# 

```
如果没问题就改coer1.20.1里的注释
```

# 

I've confirmed the EMF 26.2 mechanics. Now let me verify the 26.2 render pipeline ordering (where the hand collector is flushed) from the actual platform sources.

Let me verify the actual 26.2 jar bytecode against the source findings.

分析完成。我用 EMF 3.3.13 的 26.2 分支源码（master 即 3.3.13）逐条对照，并用 `D:\Temp-File` 的 jar 字节码验证了关键点。

## 26.2 的 `renderFirstPersonArm` 链路

[ClientRenderHelper.java:125](core/src/main/java/dev/xcolorful/customgun/client/util/ClientRenderHelper.java:125) 里 `resetPose` / `arm.render` / `begin`·`end` 都写在 `collector.submitCustomGeometry(...)` 的 lambda 内。26.2 的 `GameRenderer` 是：

```java
itemInHandRenderer.submitHandsWithItems(...);
featureRenderDispatcher.renderAllFeatures(handAndScreenSubmitNodeStorage);  // lambda 在这里才执行
```

## 核对结果：EntityModelFeaturesCompat 在 26.2 **不成立**

反射本身没问题（jar 已确认 `EMFAnimationPauseHandler.pauseListeners` 是 `public static List<Function<EMFEntity,Boolean>>`），`init()` 不会崩；但监听器永远不会被调用：

1. **状态在 flush 前就弹栈了**：EMF 的 `Mixin_WrapFirstPersonHandRender` 用 `@WrapMethod("submitHandsWithItems")`，`finally post()` 里 `ETFState.unMount()`。`submitHandsWithItems` 一返回状态栈即空，而 `renderAllFeatures` 在它之后。
2. **`shouldAnimationsPause(null)` 直接返回 false**：字节码第 0–5 行就是 `if (state == null) return false;`，根本不会遍历 `pauseListeners`。
3. **flush 时动画仍会重跑**：CGC 调的是 4 参 `ModelPart.render`，26.2 里它虚调用 5 参，正好命中 `EMFModelPartWithState.render` → `root.animate()`。守卫是 `lastMobCountAnimatedOn != entityRenderCount`；submit 阶段没有任何地方给玩家 root 消耗守卫（枪的主手被 `RenderHandEvent` 取消、空副手又不画手臂），所以到 flush 守卫仍不相等。
4. `unMount` 里的 `deactivate` 是空实现，不增加计数——这点只影响「submit 阶段消耗守卫」方案的可行性，不改变第 3 点。

空状态下 `EMFMath` 返回 0 而不是 NaN，所以重跑的是 FA Player 的**非第一人称** idle/movement 公式。

## 为什么测试看起来没问题

站立不动时，FA 的非第一人称公式在 limb/head 全为 0 时与 `resetPose` 很接近，肉眼差别小；**走动、冲刺、转头时手臂就会摆**。另一种可能是测试时没启用 `FA+Player`（`player.jem` + `a_player_firstperson.jpm`）——那样本来就没有玩家 CEM 动画。

## 若要在 26.2 真正压住

注释里写的「submit 阶段先消耗守卫」可行，但依赖 submit→flush 之间 `entityRenderCount` 不变；hand storage 的 prepare 阶段若有 model submit，ETF 的 `prepareModel` mount/unmount 会把计数改掉。更稳的是**在同一个 flush lambda 内双渲染**：

```java
arm.visible = false; arm.render(...);  // 消耗守卫（EMF 不可见时也会先 animate）
arm.visible = true; arm.resetPose();
arm.render(...);                       // 守卫相等 → animate 变 no-op
```

因为现有判断被证实是对的，我没有按「没问题」去改 core1.20.1 的注释，等你定方向。

补充一点判定建议：用同一个测试环境启用 `FA+Player` 后持枪**走动或冲刺**再看手臂。若待机正常、走动摆动，就证实是空状态下的 idle/movement 公式在 flush 重跑，而不是兼容生效。

# 

```
目前26.2手臂位置跟26.1.2有点偏差，刚进游戏的时候有点抖动，并且26.1.2-按下暂停时手臂位置不变，26.2按暂停会偏移一点位置，写到1.20.1注释
```

# 

已写入 core1.20.1 的 [ClientRenderHelper.java:224](D:/Github/Custom-Gun-Continued/core/src/main/java/dev/xcolorful/customgun/client/util/ClientRenderHelper.java:224)，紧跟在原 [26.2, ) EMF 说明之后：

```java
/*
 * [26.2, ) 第一人称手臂与 26.1.2 的实测差异（原因未查）
 * <ul>
 *     <li>手臂位置与 26.1.2 略有偏差</li>
 *     <li>刚进游戏时手臂有轻微抖动</li>
 *     <li>26.1.2 按暂停（Esc）手臂位置不变；26.2 按暂停会偏移一点</li>
 * </ul>
 */
```

只动了 core1.20.1 检出，26.2 工作树未修改。这三条都标了「原因未查」——如果要继续排查，「按暂停偏移」通常指向暂停时 `partialTick`/玩家渲染状态的取值差异，「刚进游戏抖动」则可能是首帧 `entityRenderCount`/状态初始化造成的，可以分别单独看。

# 

```
先写个26.2双渲染我看下问题有没解决
```

# 

已写好，编译并打包完成。

## 改了什么

**双渲染**（[ClientRenderHelper.java:171](core/src/main/java/dev/xcolorful/customgun/client/util/ClientRenderHelper.java:171)）：

```java
if (EntityModelFeaturesCompat.isAvailable()) {
    arm.visible = false;
    arm.render(_poseStack, vertexConsumer, combinedLight, OverlayTexture.NO_OVERLAY); // 消耗守卫
}
arm.resetPose();
arm.visible = true;
...
arm.render(_poseStack, vertexConsumer, ...); // animate() 此时是 no-op
```

- 不可见渲染仍会走 `EMFModelPartWithState.render` → `root.animate()`，把 `lastMobCountAnimatedOn` 更新到当前 `entityRenderCount`；随后正式渲染时守卫相等，EMF 不再写回姿态。
- 两次渲染都在同一个 flush lambda 内，中间没有 mount/unmount，`entityRenderCount` 不会变。
- [EntityModelFeaturesCompat](core/src/main/java/dev/xcolorful/customgun/client/compat/emf/EntityModelFeaturesCompat.java) 加了 `isAvailable()` 门控，未装 EMF 时不执行预渲染。
- 原注释已同步改成实际实现，`begin/end` 包裹保留（无害，若 EMF 以后在 flush 期间挂状态仍会生效）。

## 待测试

jar 在 [neoforge-compat/build/libs/customgun-26.11.39-neoforge-26.2.jar](neoforge-compat/build/libs/customgun-26.11.39-neoforge-26.2.jar)（`jarJar` 产物，含嵌入依赖）。

重点看两件事：
1. **启用 FA+Player 后持枪走动/冲刺**：手臂是否还跟 CEM 动画摆动（这是双渲染直接针对的问题）。
2. **刚进游戏抖动、按暂停（Esc）偏移**：这两条不一定来自 EMF 写姿态——双渲染只保证 `resetPose` 不被覆盖。如果它们还在，需要另查 `partialTick`/玩家渲染状态在 26.2 的取值。

未提交，测完告诉我结果。

# 

```
都正常了
那么目前这个双渲染的方式是否1.20.1-26.2都可以只用提前渲染一次来解决？
如果26.2以后又启用了这个标志位是否会导致每tick都多一次计数？
26.2是否有不双渲染的方式？
```

# 

三个问题分开答。

## 1. 1.20.1–26.2 能否统一用「提前渲染一次」？

机制上成立：EMF 3.3.x 各版本都是 `EMFModelPartWithState.render` 在 `visible` 检查之前就 `root.animate()`，所以不可见预渲染在任何版本都能消耗掉那条每帧守卫。EMF 3.3.12 和 3.3.13 这段代码是一致的。

但不建议拿它替换老版本的暂停监听：

- 暂停监听是 EMF 的公开 API，作用范围只有「这一次手臂渲染」。
- 预渲染消耗的是**整个 root 本帧**的守卫。如果同一帧后面还有别的流程渲染同一个玩家模型（肩上视角、某些 mod 的额外渲染），那一帧的动画会被吃掉。

想统一成一份代码也可以：把预渲染放进 `begin/end` 里面。监听有效时预渲染自己会被暂停（空操作），监听无效时它消耗守卫。两边都正确，代价只是老版本每帧多一次不可见 `render` 调用（很便宜）。

## 2. 以后暂停标志生效，会不会每 tick 多一次计数？

不会多计数：

- `entityRenderCount` 只被 `ETFState` 的 mount/unMount 和逐层循环增加；预渲染不 mount、不逐层渲染，碰不到它。
- 预渲染真正写的只有该 root 的 `lastMobCountAnimatedOn`，每个 root 独立，不会累加。

唯一会多的是**每帧一次动画计算**，原因恰恰是现在预渲染在 `begin/end` 外面：将来监听生效时，预渲染还不知道要暂停，仍会先跑一遍动画（然后正式渲染被暂停）。把它挪进 `begin/end` 后，监听生效 → 预渲染的 `animate()` 直接被 `shouldAnimationsPause` 挡掉，零额外开销；监听无效时行为和现在完全一样。所以建议挪进去。

## 3. 26.2 不双渲染的方式

按可行性排序：

1. **反射调一次 `arm.getRoot().animate()`**：`getRoot()`、`animate()` 都是 public（jar 已核对），不渲染、只消耗守卫。比双渲染少一次部件遍历，但仍是同一种「依赖每帧守卫」的耦合。
2. **反射 mount/unmount EMF 状态**：flush 期间调 `EMFEntityRenderState.manualPlayerState()` + `ETFState.mount()` / `unMount()`，让现有暂停监听生效。语义最接近原方案，但每帧要构造并激活一个 render state，且必须 try/finally 配平状态栈，异常风险高于双渲染。
3. **渲染纯 vanilla 克隆**：给 `ModelPart.cubes/children` 加 AT（或 accessor），用普通 `ModelPart` 渲染，完全绕开 EMF 的 `render` 覆写。这是唯一和 EMF 内部守卫/状态彻底解耦的方案，代价是 AT、克隆和各版本构造参数维护。

另外 `EMFAnimationApi.registerAnimationHook` 看着最像公开 API，但 `EMFAnimationHook` 是 **abstract class** 而不是接口，纯反射没法实例化（`Proxy` 只能代理接口），要生成子类就得写字节码，不建议。

我的建议：保留现在的双渲染（已实测正常）；只在「不想依赖 EMF 每帧守卫」时才值得走 vanilla 克隆。要不要我先把预渲染挪进 `begin/end`？这个改动今天行为不变，只是为将来监听重新生效做准备。
