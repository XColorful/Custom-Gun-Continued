[English](#English)

# 模组兼容框架
> wiki version: `26.12.43`.11

## 设计意图

### 依赖原则

只有跨版本支持能力**严格大于** CGC 的模组，才允许在 CGC 仓库引入编译期依赖。

引入编译期依赖所需要满足的必要条件：
- 首发跟进 Minecraft 最新版本或 API 接口跨版本稳定并及时对变更项发布更新
- 该模组影响范围大，“由各模组自行实现兼容”已成为事实上的标准

### 兼容状态

不妨用以下标准来直观感受：

|模组|是否能够跨版本|是否已支持多版本|是否实时跟进 Minecraft 最新版本|没了这个模组会怎样？|影响范围|
|---|---|---|---|---|---|
|JEI|✅|✅|✅首发跟进|不可能|Minecraft 模组界最知名的山之一|
|Sodium|✅|✅|✅首发跟进|帧数暴跌/Minecraft 最新版本已实现相同效果|绝大部分低配机玩家|
|Iris Shaders|✅|✅|✅首发跟进，NeoForge版跟进但不实时|无光影|绝大部分光影玩家|
|Cloth Config API|✅|✅|✅首发跟进|巨量模组的配置界面不可用|绝大部分含配置项的模组|
|Entity Model Features|✅|✅|✅首发跟进|绝大多数实体动画全部失效|部分模组及包含 Fresh Animation 系列在内的资源包|
|越肩视角|✅|✅|✅跟进但不实时|第三人称视角退化|部分玩家|
|PlayerRevive|✅|✅|✅实时跟进|特定玩法退化/不可用|特定玩法受众|
|ItemPhysic|✅|✅|✅首发跟进|特定场景外观退化|特定外观受众|
|First-person Model|✅|✅|✅实时跟进|第一人称外观退化|特定外观受众|
|OpenYSM|❌|❌|❌|Yes Steve Model 继续闭源加密|特定 IP 受众|
|Yes Steve Model|❌|❌|❌|大量其他 IP 形象失去高模|特定 IP 受众|
|加速渲染|❌|❌|❌|已有替代优化模组|减少对其他模组的不兼容性|

> “跟进 Minecraft 最新版本速度”以 26.4 为例，“首发跟进”指 Minecraft 新版本更新的 0~48 小时范围内

截止至 CGC `26.12.43`，对于目前各种模组兼容情况的原因说明：

|模组|兼容状态|是否可兼容|理由|
|---|---|---|---|
|JEI|❌尚未兼容|⚠️需添加 JEI 物品注册|计划会兼容，但 CGC 尚未实现生存模式配方，兼容优先级与当前已覆盖场景相关|
|Sodium|尚未兼容|暂无待兼容项|暂无兼容性问题|
|Cloth Config API|✅内置兼容已拆至 [CGC Config Addon](https://github.com/XColorful/CGC-Config-Addon)|可添加游戏内配置项|可自行用其他更好的实现替代，CGC 不指定官方唯一维护的兼容标准|
|Iris Shaders|✅内置兼容已为 [CGC Compat: Shader](https://github.com/XColorful/CGC-Compat-Shader) 预留钩子类|需添加渲染兼容|新版本常变更而 NeoForge 版更新不够实时，采用内置无害钩子类配合 [CGC Compat: Shader](https://github.com/XColorful/CGC-Compat-Shader) 延迟上线的兼容策略；不覆盖低配机关光影场景|
|Entity Model Features|✅已内置非编译期依赖兼容|需添加第一人称渲染兼容|CGC 官方推荐的 [playerAnimator](https://github.com/KosmX/minecraftPlayerAnimator)/[Player Animation Library](https://github.com/PlayerAnimationLibrary/PlayerAnimationLibrary) 替代方案，满足[引入编译期依赖的原则](#依赖原则)，但内置兼容的实现方式更简单迅速|
|越肩视角|✅已内置非编译期依赖兼容|需添加后坐力兼容、切视角兼容|内置后坐力兼容具有必要性，但不满足[引入编译期依赖的原则](#依赖原则)|
|PlayerRevive|✅已内置非编译期依赖兼容，由 [CGC Compat: Revive](https://github.com/XColorful/CGC-Compat-Revive) 扩展游戏内配置项|需添加倒地禁枪|PlayerRevive 本应拦截倒地使用物品，CGC 自身的枪械机制使得无法被拦截，需要 CGC 来兼容；“手动允许倒地使用枪械”则由扩展模组实现|
|ItemPhysic|✅已内置非编译期依赖兼容|需修正掉落物渲染朝向|“枪半截在地里”显然需要兼容，由于 ItemPhysic 对掉落物渲染旋转跨版本稳定、扩展模组可复用以及对渲染的改动面小，由 CGC 官方内置兼容点并跨版本统一|
|First-person Model|✅已添加非内置编译期依赖兼容，由 [CGC Compat: FpModel](https://github.com/XColorful/CGC-Compat-FpModel) 实现兼容|需处理两个模组接管第一人称的冲突/重复接管|兼容方案分析见 [#112](https://github.com/XColorful/Custom-Gun-Continued/issues/112)，适合在 CGC 自身加内置兼容点，并将兼容实现外置到单独模组|
|OpenYSM|❌未兼容|添加第三人称手持物动画|模组完全接管第三人称渲染，且仅支持特定版本|
|Yes Steve Model|❌不兼容|添加第三人称手持物动画|模组完全接管第三人称渲染，其闭源实现多次变更，且仅支持特定版本|
|加速渲染|❌内置钩子类沿用 TaCZ 兼容写法，无 1.21.4-26.1.2 及 26.2+（延迟渲染）实现|需规避加速渲染对渲染的干扰|优化不覆盖 CGC 渲染场景，且由加速渲染自身接管部分渲染环节引起对其他模组的不兼容性|

### 兼容设计

模组兼容的设计为：
- 主模组预留 _Mixin 注入点_，默认行为/默认返回值对应不启用兼容
- 将原先内容移植扩展模组

原因：
- 主模组卸下包袱，保持轻量
- 不是所有模组都全版本更新
- 兼容部分放到扩展模组则可以**并行开发**

### 谁来维护兼容

对编译期依赖的模组兼容：
- 意味着 CGC 官方接纳对应的依赖维护，包括 API 变更、跨版本兼容实现，如 JEI/Sodium
- 编译期依赖模组的兼容优先级高于非编译期依赖的兼容

对非编译期依赖的模组兼容：
- 其他模组可提 PR 申请显式添加钩子类（_Mixin 注入点_），对 CGC 本体默认仅执行无害的`boolean`读取
	- 若多个模组需同一注入点或存在机制冲突，则应由 CGC 重构设计
- 当 CGC 需要重构或跨版本改造时，不保证继续维护钩子类语义相同或继续存在
	- 由兼容模组作者负责追踪 CGC 本体更新，玩家暂时卸下兼容模组

如对该策略有疑问，请先尝试以 CGC 的视角回答以下问题：
- 当某个第三方模组只在 1.20.1/1.21.1，且 26.2+ 逻辑已经完全改变，则 CGC 还要不要保证未定义的钩子类？
- 当 26.2+ 逻辑已经完全改变，CGC 是否需要研究第三方模组预期实现并调整钩子类？
- 当某个第三方模组停更后，钩子类是否还需要保留？
- 当 CGC 本体更新时，为什么要等待第三方模组先更新？

对于非内置兼容：

| |TaCZ|CGC|
|---|---|---|
|扩展模组对本体进行 Mixin 注入|✅可以|✅可以|
|本体更新后能否独立启动|✅可以|✅可以|
|本体更新后扩展模组能否启动|❌可能崩溃|❌可能崩溃|
|本体是否提供扩展模组的功能|❌需要额外安装模组|❌需要额外安装模组|
|明天写好的扩展模组|❌不内置|❌不内置|
|本体 1.21.1 NeoForge 版与扩展模组 1.20.1 Forge 版一起启动|❌不保证兼容|❌不保证兼容|
|本体 1.21.1 NeoForge 版与 26.4 Fabric 模组一起启动|❌不保证兼容|❌不保证兼容|
|本体进行重大更新后，扩展模组 Mixin 注入点兼容性如何|❌更新日志声明崩溃风险|❔可能通过钩子类协作事前解决一部分|
|扩展模组之间不冲突|❌不保证兼容|❔可能用钩子类事前规避|
|扩展模组之间的冲突|❌无法处理|❔可能安排钩子类来实现|
|扩展模组注入点是否在本体可见|❌需手动调研|❔可能有可见钩子类|
|公开某个 TaCZ 授权的闭源模组的内部实现|❌理发师悖论|❌与我无关|
|Minecraft 26.4 修改 API 后，扩展模组兼容性如何|❌尚未跟进新版本|❔可能复用本体维护的跨版本统一 ABI|
|当本体需要重大架构改进时|⚠️已有生态还能跟上吗？|⁉️全世界大变而钩子类不变？|

最重要的一个问题是：
- 若重大架构改进将引起已有生态的大规模重新适配，还有没有足够的号召力让整个生态一起全部从零开始重建？
- 走向新版本，所有扩展模组都得跟着各自学习版本差异吗？
- 如果本体已经先行一步并提供了跨版本稳定的 ABI 方案，扩展模组应该用脚投票吗？
- 扩展模组一定得是传统的逐版本适配模式吗？自 Minecraft 去除混淆之后，有一种版本叫 1.21.11+

## 简要展示

### 内置非编译期依赖

```java
package dev.xcolorful.customgun.client.compat.shouldersurfing;

public class ShoulderSurfingCompat {

	/**
	 * @return 当前是否是越肩视角
	 */
	public static boolean isShoulderSurfing() {
		// mixin注入点
		if (enableBuiltinCompat) return _isShoulderSurfing();
		return false;
	}

	public static float getXRot() {
		// mixin注入点
		if (enableBuiltinCompat) return _getXRot();
		return 0;
	}
}
```

当未安装`越肩视角`及兼容模组时：
- 默认返回值即表示未启用兼容
- 不需要检查`modid`是否加载
- 极简的方法体利于 JIT 进行内联优化，并触发死代码消除

```java
package dev.xcolorful.customgun.client.compat.emf;

/**
 * (黑魔法)
 * <ul>
 *     <li>反射访问第三方内部实现，避免引入编译期依赖</li>
 *     <li>利用泛型擦除绕过编译期泛型约束</li>
 *     <li>利用 Lambda 的参数无关性适配第三方函数接口</li>
 *     <li>通过运行时动态注册监听器注入行为</li>
 * </ul>
 */
public class EntityModelFeaturesCompat {

	public static void init() {
		if (available) return;
		if (!CustomGun.getMcRegistry().isModLoaded(MOD_ID)) return;

		try {
			Class<?> pauseHandler = Class.forName(PAUSE_HANDLER_CLASS);
			Field pauseListeners = pauseHandler.getField(PAUSE_LISTENERS_FIELD);
			@SuppressWarnings("unchecked") // 泛型擦除：List<Function<EMFEntity, Boolean>> 与 Function<Object, Boolean> 运行时具有相同的原始类型
			List<Function<Object, Boolean>> listeners = (List<Function<Object, Boolean>>) pauseListeners.get(null);
			listeners.add(entity -> renderingFirstPersonArm);
			available = true;
		} catch (ReflectiveOperationException e) {
			throw new RuntimeException("Failed to initialize Entity Model Features compatibility", e);
		}
	}

	/**
	 * 必须在第一人称手臂 render 之前调用，与 {@link #endFirstPersonArmRender()} 成对使用
	 * <ul>
	 *     <li>EMF 的 {@code EMFModelPartWithState#render} 在每次绘制部件前都会执行 {@code EMFModelPartRoot#animate()}</li>
	 *     <li>这会把 CGC 在第一人称手臂上{@code resetPose()} 清零的姿态按 CEM 动画重新写回</li>
	 *     <li>这里借用 EMF 的暂停监听表：只在 CGC 渲染第一人称手臂期间让动画暂停，使清零后的姿态真正生效</li>
	 *     <li>非枪物品仍走原版 {@code renderHand}，不受影响</li>
	 *     <li>不引入 EMF 的编译期依赖：反射只发生在 {@link #init()}</li>
	 *     <li>运行时是 EMF 对普通 {@link Function} 的接口调用 + 一次布尔读取</li>
	 * </ul>
	 */
	public static void beginFirstPersonArmRender() {
		if (available) renderingFirstPersonArm = true;
	}

	public static void endFirstPersonArmRender() {
		if (available) renderingFirstPersonArm = false;
	}
}
```

即使为非编译期依赖，但仍由 CGC 官方维护的兼容：
- 官方维护不代表只能用编译期依赖，由维护复杂度和运行时性能决定
- 针对 1.20.2-1.20.4 等仅有特定老版本 EMF 的也会单独兼容

### 指定方法钩子类

```java
package dev.xcolorful.customgun.client.compat.playerrevive;

import dev.xcolorful.customgun.core.compat.playerrevive.PlayerReviveCompat;

public class PlayerReviveClientCompat {

	/**
	 * (客户端) 是否为倒地状态
	 * <ul>
	 *     <li>逻辑服务端侧要用{@link PlayerReviveCompat}</li>
	 * </ul>
	 */
	public static boolean isBleeding(LocalPlayer localPlayer) {
		// mixin注入点
		if (enableBuiltinCompat) return _isBleeding(localPlayer);
		return false;
	}

	// --------Config--------

	public static boolean shouldDisableShoot() {
		// mixin注入点
		if (enableBuiltinCompat) return _shouldDisableShoot();
		return false;
	}
}
```

当未安装`PlayerRevive`及兼容模组时：
- 执行内置拦截逻辑
- 不需要检查`modid`是否加载

当安装`PlayerRevive`及兼容模组时：
- Mixin 注入接管逻辑，并修改返回值
- 由兼容模组提供随时取消接管的方式

```java
package dev.xcolorful.customgun.client.compat.iris;

/**
 * <ul>
 *     <li>1.20.1为Oculus</li>
 *     <li>1.21.1+为Iris Shaders</li>
 * </ul>
 */
public class IrisCompat {

	/**
	 * 把 CGC 用到的管线派给 Iris 的 program（实现在 CGC Compat Shader 的
	 * {@code IrisCompatMixin#registerRenderPipelines}，这里是它的 mixin 注入点）
	 * <ul>
	 *     <li>Iris 按 {@code RenderPipeline} <b>实例</b>查 program 表，没派过的管线不会替换成光影包的着色器</li>
	 *     <li>激光束：{@code LASER_BEAM_PIPELINE} → {@code BEACON_BEAM}，
	 *     {@code LASER_BEAM_ENTITY_PIPELINE} → {@code EMISSIVE_ENTITIES}，所有版本都已派。
	 *     这里只覆盖主 pass；阴影 pass 查的是另一张映射表，激光在 {@code BeamRender} 里直接跳过</li>
	 *     <li>目镜 INVERT 圆：需要派 {@code RenderPipelines.DEBUG_TRIANGLE_FAN} → {@code BASIC}。
	 *     Iris 的正式分支都没有这条映射（1.21.6 只映射了 {@code DEBUG_LINE_STRIP}，26.3 的 dev 分支
	 *     最近才在 {@code IrisPipelines} 里补上）</li>
	 * </ul>
	 * <b>不是所有 CGC 版本都画 {@code DEBUG_TRIANGLE_FAN}</b>，补绑定前先看对应分支：
	 * <ul>
	 *     <li>1.20.1–1.21.4：Tesselator + {@code BufferUploader.drawWithShader}，没有 RenderType / 管线，不需要</li>
	 *     <li>1.21.6–1.21.10：{@code RenderType.debugTriangleFan()}；1.21.11–26.1.x：{@code RenderTypes.debugTriangleFan()}。
	 *     两者画到的都是 base 管线</li>
	 *     <li>26.2–26.3：{@code bakePipelineState(RenderTypes.debugTriangleFan())}，画的是被修饰器派生的实例；
	 *     Iris 的 NeoForge mixin（{@code PipelineMixin} / {@code PipelineBuilderMixin}）在
	 *     {@code RenderPipeline#toBuilder()} 时复制映射，所以派 base 管线即可覆盖派生实例</li>
	 * </ul>
	 * 因此只有 1.21.6 及以上需要补这条绑定，其余分支待补。
	 * 另外 Iris 的 {@code assignPipeline} 对已存在的映射会抛 {@code IllegalStateException}，
	 * 将来 Iris 正式版合入 {@code 26.3-new} 的映射后要防重复派发。
	 */
	@ApiStatus.AvailableSince("1.21.6")
	public static void registerRenderPipelines(Consumer<RenderPipeline> registrar) {
		// mixin注入点
	}

	/**
	 * 当前是否处于 Iris 手部通道的「半透明」那一遍
	 * <ul>
	 *     <li>光影开启时 Iris 把手部渲染搬进 {@code LevelRenderer}，一帧跑两遍：
	 *     {@code HandRenderer#renderSolid} 与 {@code HandRenderer#renderTranslucent}</li>
	 *     <li>两遍都会调 {@code ItemInHandRenderer#submitHandsWithItems}，于是 RenderHandEvent 每帧派发两次</li>
	 *     <li>vanilla 的物品由 Iris 在 {@code submitArmWithItem} 头部按「物品是否半透明」过滤掉其中一遍</li>
	 *     <li>CGC 取消 RenderHandEvent 会跳过 {@code submitArmWithItem}，也就绕过了那道过滤：
	 *     枪与手臂在两遍里各画一次，第二遍落到 hand_water 程序上，两遍深度相同时互相覆盖
	 *     （表现为手臂外层与枪械反射闪烁）</li>
	 * </ul>
	 * CGC 的动画物品（枪械/配件/弹药）都不是 {@code BlockItem}，Iris 一律按「不透明」处理，
	 * 所以半透明那一遍直接不渲染即可
	 * <ul>
	 *     <li>[1.20.1, 26.2) 无此问题：Iris 尚未把手部渲染搬进 LevelRenderer，手部只画一遍</li>
	 * </ul>
	 * @return 未安装光影兼容模组 / 未开光影 / 不在 Iris 手部通道时返回 false
	 */
	@ApiStatus.AvailableSince("26.2")
	public static boolean isTranslucentHandPass() {
		// mixin注入点
		return false;
	}
}
```

调用处：
```java
    private void onRenderHand(IRenderHandEvent event) {
    LocalPlayer player = Minecraft.getInstance().player;
    if (player == null) return;

    if (IrisCompat.isTranslucentHandPass()) return;
    
    // ...
	}
}
```

CGC 官方维护的指定方法钩子类：
- CGC 负责研究与 Iris Shaders 的兼容性问题
- 兼容模组用 Mixin 提供指定 Iris Shaders 方法，无运行时反射
- 当 CGC 本体调整 Iris Shaders 方法调用位置时，兼容模组不需要更新
- 当 CGC 本体新增渲染管线时，兼容模组需要查找并对接到合适的 Iris 管线

## 开发流程
>  理由见[谁来维护兼容](#谁来维护兼容)

新增模组兼容时：
- 若现有代码足够满足需求，则直接在扩展模组中**独立开发**

若需要新增注入点，则：
  - fork 主模组仓库进行开发
  - 同步开发扩展模组，并**测试未安装与安装后的行为**
  - 确认兼容逻辑稳定后，仅提交必要的注入点修改 PR

提交的 PR 需满足以下限制：
- 默认**不允许在主模组仓库中引入额外的 Gradle 依赖**
- 在推进 Minecraft 版本时，主模组仓库**不负责更新注入点接口**
- 当主模组进行重构并与注入点发生冲突时，**不负责研究如何修改**该注入点

### 牢记要点

CGC 不保证钩子类的继续存在：
- 并不意味着更新时一定会立即删除
- **扩展模组后续仍然能再提 PR**

当一个注入点被多个扩展模组使用时：
- **该协作也同时参与了对 CGC 的改进**
- CGC 更有机会意识到应将其重新设计为更好的“正规渠道”

若扩展模组作者不再更新：
- CGC 不会替你回答“如何在 26.4 NeoForge 加载一个 1.20.1 Forge 模组”

# English
> wiki version: `26.12.43`.11

## Design Intent

### Dependency Principles

Only mods whose cross-version support capabilities are **strictly superior** to those of CGC are allowed to be introduced as compile-time dependencies in the CGC repository.

The following requirements must be met to introduce a compile-time dependency:
- The mod either supports the latest Minecraft version shortly after its release, or provides a cross-version-stable API and promptly releases updates to accommodate API changes.
- The mod has a broad impact, making "each mod implementing compatibility on its own" the de facto standard.

### Compatibility Status

The following criteria provide an intuitive overview:

|Mod|Cross-version capable|Currently supports multiple versions|Keeps up with the latest Minecraft version in real time|What would happen without this mod?|Scope of impact|
|---|---|---|---|---|---|
|JEI|✅|✅|✅Day-one support|Impossible|One of the most iconic mods in the Minecraft modding ecosystem|
|Sodium|✅|✅|✅Day-one support|Severe FPS drops / The latest Minecraft version already provides equivalent functionality|The vast majority of players with low-end hardware|
|Iris Shaders|✅|✅|✅Day-one support; NeoForge version follows updates but not in real time|No shaders|The vast majority of shader users|
|Cloth Config API|✅|✅|✅Day-one support|Configuration screens for a huge number of mods become unavailable|The vast majority of mods with configurable options|
|Entity Model Features|✅|✅|✅Day-one support|Animations for most entities stop working entirely|Certain mods and resource packs, including the Fresh Animations series|
|Shoulder Surfing Reloaded|✅|✅|✅Follows updates, but not in real time|Third-person perspective becomes more limited|Some players|
|PlayerRevive|✅|✅|✅Real-time updates|Certain gameplay mechanics become degraded or unavailable|Players who use specific gameplay mechanics|
|ItemPhysic|✅|✅|✅Day-one support|Appearance degrades in specific scenes|Players who care about specific appearances|
|First-person Model|✅|✅|✅Real-time updates|First-person appearance degrades|Players who care about specific appearances|
|OpenYSM|❌|❌|❌|Yes Steve Model remains closed-source and encrypted|Users of specific IP characters|
|Yes Steve Model|❌|❌|❌|Many other IP character models lose their high-poly models|Users of specific IP characters|
|Accelerated Rendering|❌|❌|❌|Alternative optimization mods are already available|Fewer incompatibilities with other mods|

> Taking Minecraft 26.4 as an example, "update speed for the latest Minecraft version" refers to the time taken to support a new Minecraft release. "Day-one support" means support is released within 0–48 hours of the new Minecraft version's release.

As of CGC `26.12.43`, the reasons behind the current compatibility status of various mods are as follows:

|Mod|Compatibility status|Remaining compatibility work|Reason|
|---|---|---|---|
|JEI|❌ Not yet compatible|⚠️ JEI item registration needs to be added|Compatibility is planned, but CGC has not yet implemented survival-mode recipes. Compatibility priority depends on the features currently covered.|
|Sodium|Not yet compatible|No compatibility work currently required|No known compatibility issues.|
|Cloth Config API|✅ Built-in compatibility has been extracted into [CGC Config Addon](https://github.com/XColorful/CGC-Config-Addon)|Allows in-game configuration options to be added|Other, potentially better implementations can be used instead. CGC does not mandate a single officially maintained compatibility standard.|
|Iris Shaders|✅ Built-in compatibility hooks have been reserved for [CGC Compat: Shader](https://github.com/XColorful/CGC-Compat-Shader)|Rendering compatibility needs to be added|New versions frequently introduce changes, while the NeoForge version does not receive sufficiently timely updates. The strategy is to retain harmless built-in hook classes and defer the actual compatibility implementation to [CGC Compat: Shader](https://github.com/XColorful/CGC-Compat-Shader). This compatibility strategy does not cover shader use cases on low-end hardware.|
|Entity Model Features|✅ Built-in compatibility without compile-time dependencies|First-person rendering compatibility needs to be added|CGC officially recommends [playerAnimator](https://github.com/KosmX/minecraftPlayerAnimator)/[Player Animation Library](https://github.com/PlayerAnimationLibrary/PlayerAnimationLibrary) as alternatives, which satisfy [the principles for introducing compile-time dependencies](#Dependency-Principles), but the built-in compatibility approach is simpler and faster to implement|
|Shoulder Surfing Reloaded|✅ Built-in compatibility without compile-time dependencies|Recoil compatibility and perspective-switching compatibility need to be added|Built-in recoil compatibility is necessary, but does not meet [the principles for introducing compile-time dependencies](#Dependency-Principles).|
|PlayerRevive|✅ Built-in compatibility without compile-time dependencies; in-game configuration options are extended by [CGC Compat: Revive](https://github.com/XColorful/CGC-Compat-Revive)|Preventing weapon use while downed needs to be added|PlayerRevive is supposed to intercept item usage while a player is downed. However, CGC's own weapon mechanics prevent PlayerRevive from intercepting weapon usage, so CGC itself needs to implement the compatibility.|
|ItemPhysic|✅ Built-in compatibility without compile-time dependencies|Dropped-item render orientation needs to be fixed|"A gun half-buried in the ground" clearly calls for compatibility. Since ItemPhysic's dropped-item render rotation is stable across versions, addon mods can reuse it, and the rendering change surface is small, CGC officially builds in the compatibility point and unifies it across versions.|
|First-person Model|✅ Non-built-in compile-time dependency compatibility has been added, implemented by [CGC Compat: FpModel](https://github.com/XColorful/CGC-Compat-FpModel)|The conflict/redundant takeover of first-person by the two mods needs to be handled|See [#112](https://github.com/XColorful/Custom-Gun-Continued/issues/112) for the compatibility approach analysis. It is suitable to add a built-in compatibility point in CGC itself and externalize the compatibility implementation into a separate mod.|
|OpenYSM|❌ Not compatible|Add third-person held-item animations|The mod completely takes over third-person rendering and only supports specific versions.|
|Yes Steve Model|❌ Not compatible|Add third-person held-item animations|The mod completely takes over third-person rendering. Its closed-source implementation has undergone multiple changes, and it only supports specific versions.|
|Accelerated Rendering|❌ Built-in hook classes retain the TaCZ compatibility implementation. No implementation is available for 1.21.4–26.1.2 or 26.2+ (deferred rendering).|Prevent interference with CGC rendering caused by Accelerated Rendering|Its optimizations do not cover CGC rendering scenarios. In addition, Accelerated Rendering takes over certain rendering stages itself, causing incompatibilities with other mods.|

### Compatibility Design

The mod compatibility is designed as follows:
- The main mod reserves _Mixin injection points_, where the default behavior/return value corresponds to disabling the compatibility.
- The original compatibility content is migrated to addon mods.

Reasons:
- Relieves the main mod of unnecessary burdens, keeping it lightweight.
- Not all mods are updated across all versions.
- Placing the compatibility parts into addon mods allows for **parallel development**.

### Who Maintains Compatibility

For compatibility with compile-time dependency mods:
- This means CGC officially takes on maintenance of the corresponding dependency integration, including API changes and cross-version compatibility implementations, such as JEI/Sodium.
- Compatibility for compile-time dependency mods has higher priority than compatibility for non-compile-time dependency mods.

For compatibility with non-compile-time dependency mods:
- Other mods may submit PRs to request explicitly adding hook classes (_Mixin injection points_). By default, CGC itself only performs a harmless `boolean` read.
	- If multiple mods need the same injection point or there is a mechanism conflict, CGC should refactor the design.
- When CGC needs refactoring or cross-version rework, there is no guarantee that hook classes will continue to be maintained with the same semantics or continue to exist.
	- Compatibility mod authors are responsible for tracking updates to CGC itself; players should temporarily remove the compatibility mod.

If you have any questions about this strategy, please first try to answer the following questions from CGC's perspective:
- If a third-party mod only supports 1.20.1/1.21.1, and the logic in 26.2+ has completely changed, should CGC still guarantee undefined hook classes?
- If the logic in 26.2+ has completely changed, does CGC need to study the third-party mod's intended implementation and adjust the hook classes?
- If a third-party mod is no longer updated, should the hook classes still be retained?
- When CGC itself is updated, why should it wait for third-party mods to update first?

For non-built-in compatibility:

| |TaCZ|CGC|
|---|---|---|
|Addon mod injects Mixin into the main mod|✅OK|✅OK|
|Can the main mod start independently after an update?|✅Yes|✅Yes|
|Can the addon mod start after the main mod updates?|❌May crash|❌May crash|
|Does the main mod provide the addon mod's functionality?|❌Requires installing an additional mod|❌Requires installing an additional mod|
|An addon mod written by tomorrow|❌Not built in|❌Not built in|
|Main mod 1.21.1 NeoForge version starting together with addon mod 1.20.1 Forge version|❌Compatibility not guaranteed|❌Compatibility not guaranteed|
|Main mod 1.21.1 NeoForge version starting together with a 26.4 Fabric mod|❌Compatibility not guaranteed|❌Compatibility not guaranteed|
|After a major update to the main mod, how compatible are the addon mod's Mixin injection points?|❌Changelog states crash risk|❔Some may be resolved in advance through hook-class collaboration|
|Addon mods do not conflict with each other|❌Compatibility not guaranteed|❔May be avoided in advance using hook classes|
|Conflicts between addon mods|❌Cannot be handled|❔May be implemented by arranging hook classes|
|Are addon mod injection points visible in the main mod?|❌Requires manual investigation|❔Visible hook classes may exist|
|Disclosing the internal implementation of a closed-source mod authorized by TaCZ|❌Barber paradox|❌Irrelevant to me|
|After Minecraft 26.4 changes the API, how compatible are addon mods?|❌Has not yet caught up with the new version|❔May reuse the cross-version unified ABI maintained by the main mod|
|When the main mod requires a major architectural overhaul|⚠️Can the existing ecosystem keep up?|⁉️The whole world changes drastically, but the hook classes remain unchanged?|

The most important question is:
- If a major architectural overhaul would require the existing ecosystem to undergo large-scale re-adaptation, is there still enough rallying power to get the entire ecosystem to rebuild from scratch together?
- When moving to a new version, must every addon mod learn the version differences on its own?
- If the main mod has already taken the lead and provides a cross-version-stable ABI solution, should addon mods vote with their feet?
- Must addon mods necessarily follow the traditional per-version adaptation model? Since Minecraft removed obfuscation, there is a version line called 1.21.11+.

## Brief Showcase

### Built-in Non-Compile-Time Dependencies

```java
package dev.xcolorful.customgun.client.compat.shouldersurfing;

public class ShoulderSurfingCompat {

	/**
	 * @return whether the current perspective is shoulder surfing
	 */
	public static boolean isShoulderSurfing() {
		// Mixin injection point
		if (enableBuiltinCompat) return _isShoulderSurfing();
		return false;
	}

	public static float getXRot() {
		// Mixin injection point
		if (enableBuiltinCompat) return _getXRot();
		return 0;
	}
}
```

When `Shoulder Surfing Reloaded` and its compatibility mod are not installed:
- The default return value indicates that the compatibility is not enabled.
- There is no need to check if the `modid` is loaded.
- The dead-simple method body facilitates JIT method inlining and triggers dead code elimination.

```java
package dev.xcolorful.customgun.client.compat.emf;

/**
 * (Black magic)
 * <ul>
 *     <li>Access third-party internal implementations via reflection to avoid introducing compile-time dependencies</li>
 *     <li>Use generic erasure to bypass compile-time generic constraints</li>
 *     <li>Use the parameter-independence of Lambda expressions to adapt to third-party functional interfaces</li>
 *     <li>Inject behavior by dynamically registering listeners at runtime</li>
 * </ul>
 */
public class EntityModelFeaturesCompat {

	public static void init() {
		if (available) return;
		if (!CustomGun.getMcRegistry().isModLoaded(MOD_ID)) return;

		try {
			Class<?> pauseHandler = Class.forName(PAUSE_HANDLER_CLASS);
			Field pauseListeners = pauseHandler.getField(PAUSE_LISTENERS_FIELD);
			@SuppressWarnings("unchecked") // Generic erasure: List<Function<EMFEntity, Boolean>> and Function<Object, Boolean> have the same raw type at runtime
			List<Function<Object, Boolean>> listeners = (List<Function<Object, Boolean>>) pauseListeners.get(null);
			listeners.add(entity -> renderingFirstPersonArm);
			available = true;
		} catch (ReflectiveOperationException e) {
			throw new RuntimeException("Failed to initialize Entity Model Features compatibility", e);
		}
	}

	/**
	 * Must be called before the first-person arm render, and used in pair with {@link #endFirstPersonArmRender()}.
	 * <ul>
	 *     <li>EMF's {@code EMFModelPartWithState#render} executes {@code EMFModelPartRoot#animate()} before each part is drawn.</li>
	 *     <li>This writes back the pose that CGC zeroed out with {@code resetPose()} on the first-person arm according to CEM animations.</li>
	 *     <li>This borrows EMF's pause listener table: animations are paused only while CGC renders the first-person arm, so the zeroed pose actually takes effect.</li>
	 *     <li>Non-gun items still go through vanilla {@code renderHand} and are unaffected.</li>
	 *     <li>No compile-time dependency on EMF is introduced: reflection only happens in {@link #init()}.</li>
	 *     <li>At runtime, it is an interface call from EMF to a normal {@link Function} plus one boolean read.</li>
	 * </ul>
	 */
	public static void beginFirstPersonArmRender() {
		if (available) renderingFirstPersonArm = true;
	}

	public static void endFirstPersonArmRender() {
		if (available) renderingFirstPersonArm = false;
	}
}
```

Compatibility that is not a compile-time dependency but is still officially maintained by CGC:
- Official maintenance does not mean that only compile-time dependencies can be used; this is determined by maintenance complexity and runtime performance.
- Separate compatibility is also provided for versions such as 1.20.2–1.20.4 that only have specific older versions of EMF.

### Method-Specific Hook Classes

```java
package dev.xcolorful.customgun.client.compat.playerrevive;

import dev.xcolorful.customgun.core.compat.playerrevive.PlayerReviveCompat;

public class PlayerReviveClientCompat {

	/**
	 * (Client side) Whether the player is in a downed state
	 * <ul>
	 *     <li>The logical server side should use {@link PlayerReviveCompat}</li>
	 * </ul>
	 */
	public static boolean isBleeding(LocalPlayer localPlayer) {
		// Mixin injection point
		if (enableBuiltinCompat) return _isBleeding(localPlayer);
		return false;
	}

	// --------Config--------

	public static boolean shouldDisableShoot() {
		// Mixin injection point
		if (enableBuiltinCompat) return _shouldDisableShoot();
		return false;
	}
}
```

When `PlayerRevive` and its compatibility mod are not installed:
- The original logic continues to execute.
- There is no need to check if the `modid` is loaded.

When `PlayerRevive` and its compatibility mod are installed:
- Mixin injects and takes over the logic, modifying the return value.
- The compatibility mod provides a way to cancel the takeover at any time.

```java
package dev.xcolorful.customgun.client.compat.iris;

/**
 * <ul>
 *     <li>Oculus on 1.20.1</li>
 *     <li>Iris Shaders on 1.21.1+</li>
 * </ul>
 */
public class IrisCompat {

	/**
	 * Assign the pipelines used by CGC to Iris programs (implemented in
	 * {@code IrisCompatMixin#registerRenderPipelines} of CGC Compat Shader; this is its Mixin injection point).
	 * <ul>
	 *     <li>Iris looks up the program table by {@code RenderPipeline} <b>instance</b>; pipelines that have not been assigned will not be replaced with the shader pack's shaders.</li>
	 *     <li>Laser beam: {@code LASER_BEAM_PIPELINE} → {@code BEACON_BEAM},
	 *     {@code LASER_BEAM_ENTITY_PIPELINE} → {@code EMISSIVE_ENTITIES}; assigned in all versions.
	 *     This only covers the main pass; the shadow pass looks up a different mapping table, and lasers are skipped directly in {@code BeamRender}.</li>
	 *     <li>Scope INVERT circle: need to assign {@code RenderPipelines.DEBUG_TRIANGLE_FAN} → {@code BASIC}.
	 *     None of Iris's release branches have this mapping (1.21.6 only maps {@code DEBUG_LINE_STRIP}; the 26.3 dev branch
	 *     only recently added it in {@code IrisPipelines}).</li>
	 * </ul>
	 * <b>Not all CGC versions draw {@code DEBUG_TRIANGLE_FAN}</b>; check the corresponding branch before adding the binding:
	 * <ul>
	 *     <li>1.20.1–1.21.4: Tesselator + {@code BufferUploader.drawWithShader}; no RenderType / pipeline, so not needed</li>
	 *     <li>1.21.6–1.21.10: {@code RenderType.debugTriangleFan()}; 1.21.11–26.1.x: {@code RenderTypes.debugTriangleFan()}.
	 *     Both draw to the base pipeline</li>
	 *     <li>26.2–26.3: {@code bakePipelineState(RenderTypes.debugTriangleFan())}, which draws a modifier-derived instance;
	 *     Iris's NeoForge mixins ({@code PipelineMixin} / {@code PipelineBuilderMixin}) copy the mapping in
	 *     {@code RenderPipeline#toBuilder()}, so assigning the base pipeline is enough to cover derived instances</li>
	 * </ul>
	 * Therefore, only 1.21.6 and above need this binding added; other branches remain to be done.
	 * In addition, Iris's {@code assignPipeline} throws {@code IllegalStateException} for an existing mapping;
	 * once the mappings from {@code 26.3-new} are merged into an Iris release in the future, duplicate assignment must be prevented.
	 */
	@ApiStatus.AvailableSince("1.21.6")
	public static void registerRenderPipelines(Consumer<RenderPipeline> registrar) {
		// Mixin injection point
	}

	/**
	 * Whether the current pass is the "translucent" pass of Iris's hand pass
	 * <ul>
	 *     <li>When shaders are enabled, Iris moves hand rendering into {@code LevelRenderer} and runs it twice per frame:
	 *     {@code HandRenderer#renderSolid} and {@code HandRenderer#renderTranslucent}</li>
	 *     <li>Both passes call {@code ItemInHandRenderer#submitHandsWithItems}, so RenderHandEvent is dispatched twice per frame</li>
	 *     <li>For vanilla items, Iris filters out one of the passes at the head of {@code submitArmWithItem} based on whether the item is translucent</li>
	 *     <li>When CGC cancels RenderHandEvent, it skips {@code submitArmWithItem} and thus bypasses that filter:
	 *     the gun and arm are drawn once in each pass; the second pass falls onto the hand_water program, and when the two passes have the same depth they overwrite each other
	 *     (manifesting as flickering on the outer layer of the arm and gun reflections)</li>
	 * </ul>
	 * CGC's animated items (guns/attachments/ammo) are not {@code BlockItem}, so Iris treats them all as "opaque";
	 * therefore the translucent pass can simply be skipped.
	 * <ul>
	 *     <li>No such issue in [1.20.1, 26.2): Iris has not yet moved hand rendering into LevelRenderer, so hands are drawn only once</li>
	 * </ul>
	 * @return false if the shader compatibility mod is not installed / shaders are not enabled / not in Iris's hand pass
	 */
	@ApiStatus.AvailableSince("26.2")
	public static boolean isTranslucentHandPass() {
		// Mixin injection point
		return false;
	}
}
```

Call site:
```java
    private void onRenderHand(IRenderHandEvent event) {
	LocalPlayer player = Minecraft.getInstance().player;
	if (player == null) return;

	if (IrisCompat.isTranslucentHandPass()) return;

	// ...
}
```

Method-specific hook classes officially maintained by CGC:
- CGC is responsible for researching compatibility issues with Iris Shaders.
- Compatibility mods use Mixin to provide the specified Iris Shaders methods, with no runtime reflection.
- When CGC itself adjusts the call sites of Iris Shaders methods, the compatibility mod does not need to be updated.
- When CGC itself adds new render pipelines, the compatibility mod needs to find and map them to the appropriate Iris pipelines.

## Development Workflow
> See [Who Maintains Compatibility](#Who-Maintains-Compatibility) for the rationale.

When adding new mod compatibility:
- If the existing code is sufficient to meet the requirements, develop it independently within the addon mod directly.

If new injection points need to be added:
- Fork the main mod repository to proceed with development.
- Develop the addon mod concurrently, and **test the behavior both with and without the mod installed**.
- Once the compatibility logic is confirmed to be stable, submit a PR containing only the necessary modifications for the injection points.

Submitted PRs are subject to the following limitations:
- By default, **introducing additional Gradle dependencies into the main mod repository is strictly prohibited**.
- When bumping the Minecraft version, the main mod repository **is not responsible for updating the injection point interfaces**.
- When refactoring of the main mod conflicts with the injection points, **no responsibility is taken for researching how to modify or adapt** them.

### Key Points to Remember

CGC does not guarantee that hook classes will continue to exist:
- This does not mean they will necessarily be deleted immediately upon an update.
- **Addon mods can still submit PRs later.**

When an injection point is used by multiple addon mods:
- **This collaboration also contributes to improving CGC.**
- CGC has a better chance to realize that it should be redesigned into a better "official channel."

If the addon mod author stops updating it:
- CGC will not answer on your behalf: "How do I load a 1.20.1 Forge mod on 26.4 NeoForge?"
