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
