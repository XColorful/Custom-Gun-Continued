---
name: version-range-comment-guide
description: 在 Minecraft 跨版本模组中使用版本区间注释来分段维护处理版本差异的使用说明
---

若 Agent 应用该规范时仍有疑问，则进一步阅读`docs/wiki/developer/skills/Version range comment guide.md`

## 目的

- 降低跨版本开发时的移植成本
- 指明各种版本区间注释写法的使用场景

## 背景

- Minecraft 许多版本差异满足语义不变性或调用链相同，可以通过单点维护一个提供方来集中处理
- 单点维护的提供方需要在不同版本执行不同逻辑，因此需要分段维护
- 核心低版本开发分支同时包含多版本实现代码，在开发时能提前了解并感知未来频繁出现的版本差异，有利于针对性地进行跨版本开发

### 设计说明

（跨版本开发经验）跨版本开发流程能够降低移植成本的原理：
- 当移植到高版本遇到版本差异时，手动向后在低版本构造版本差异封装
- 封装类自身的各版本区间实现，同时也充当了版本差异文档
	- 使得在低版本开发时能够感知频繁出现的版本差异，引导自觉使用版本差异封装接口，有助于规避不必要的移植变更
- 当项目各处都复用版本差异封装时，既省下了大量移植变更，也让后续浏览或开发时通过现有写法了解到版本差异
	- 当遇到不可避免的版本差异时，能够留下解决方式或提示，不必每次重新学习

必须满足的关键条件：
- 当移植到高版本发现版本差异时，Javadoc、注释修改必须原样更新到核心低版本分支（最终会由主分支合并至其他版本分支）
- 若只保留部分注释信息或完全不向后同步，则仅能靠人工记忆和本地 Agent 记忆来感知版本差异，不利于在项目范围内共享信息从而避坑

对于版本差异极其巨大的场景，不适合也不值得构造版本差异封装，需要主动退化为暴力逐版本移植的方式来实现：
- Minecraft 1.20.1-26.1.2 的渲染差异主要分为 5 大段：`[1.20.1, 1.21.1)`、`[1.21.1, 1.21.6)`、`[1.21.6, 1.21.10)`、`[1.21.10, 26.1x)`、`[26.1.x, 26.1.2)`
	- 每段内部仅有较小差异，且并非所有渲染差异都涉及分 5 段维护
- 从 Minecraft 26.2 改为延迟渲染体系并开始向 Vulkan 过渡起，实现方式与`[1.20.1, 26.2)`差异过大，且后续每版本更新仍有较大渲染差异
- 对于渲染注册/定义处，由于通常只是一次性代码，对频繁变动而功能不影响调用方的则可省略向后同步版本区间注释

### 实现方式
> 为[使用规范](#使用规范)中用户决策提供参考

根据已知或预估的版本差异频率、版本变更总量，动态选择不同程度的分段维护方式:
- 根据版本变更总量，选择不同承载能力的写法：[单次注释](#单次注释) < （最常见）[分段区间](#分段区间) << [无冲突分段区间](#无冲突分段区间)/[函数版本区间](#函数版本区间)/[版本隔离区间](#版本隔离区间)
- 版本差异频繁或涉及函数体内代码段变更：从[分段区间](#分段区间)升级为[无冲突分段区间](#无冲突分段区间)
- 涉及完整方法变更：使用[函数版本区间](#函数版本区间)，通常用于分隔 26.2 变更分界线，使 26.2+ 逐版本单独维护
- 涉及当前类整体方法变更：使用[版本隔离区间](#版本隔离区间)
- （特殊）类本身方法名随 Minecraft 变更，而适配方式可复用：[复制粘贴层](#复制粘贴层)

## 使用规范

1. 当合并到高版本，编译时首次发现版本差异：
	1. 检查该方法是否已有相关 utils/封装类，如有则效仿已有模式封装至相应位置，默认使用[分段区间](#分段区间)并继续下一步
		- 可能会得知区间信息，避免移植到高版本时才确定右开区间`[, xxx)`范围
	2. 检查当前开发环境 worktree 是否有最新版本分支，若提前窥探得知不变则使用[单次注释](#单次注释)
		- 可能需要配合参数换行等方式来隔离注释行
	3. 若该方法为单行调用（如`Entity#invulnerableTime`），则开始尝试跨版本排查：
		1. 如本地没有最新版本 worktree 或发现在高版本机制改动较大，则取消排查
		2. 如发现高版本差异仅为方法更名/变更简单，则二分排查首个变更的版本：
			- 可能在二分途中发现中间版本也有变更，例如发现 26.4 变更，排查时发现 1.21.6 是另一种变更
			- 只要两个版本之间调用完全一致，就优先跳过这两个版本间的逐版本排查
				- 如后续编译验证“两个版本相同但中间的版本不同”，则在变更的版本单独修改，不同步至其他版本分支
				- 常见于：其他模组对 1.20.2/1.20.4 仅含旧版本，1.20.2/1.20.4 Forge/NeoForge 差异，1.21.4 临时没有`RenderPipeline`
			- 最终应得知每个首个引发变更的版本及写法，提前确定[分段区间](#分段区间)内容
		3. 除非完全没有变更，否则不视为一次性变更，即优先使用[分段区间](#分段区间)
2. 对已有[分段区间](#分段区间)内容，当在高版本发现新的差异时（通常为新增支持的 Minecraft 版本或测试出特定版本存在问题）：
	1. 研究当前版本的适配写法，若机制改动不大，则：
		1. 更新分段区间范围
			- 通常为确定当前右开区间，新建分段区间（例如从`[1.21.1, )`变为`[1.21.1, 26.3)`+`[26.3, )`）
		2. 向后同步并合并至高版本，通常一定会引入合并冲突，但属于可接受范围
			- 常见于分段区间前后引入的冲突
			- 合并至高版本时:
				- 对于原本已经切换至对应分段区间的，则解决冲突时保持区间启用情况
				- 对于新增的还未切换的，则不在合并冲突时进行区间切换，而在后续修改并 cherry pick
	2. 若机制改动较大、代码变更量大，则需向用户提供预估维护复杂度、代码变更量，并询问用户是否考虑升级为[无冲突分段区间](#无冲突分段区间)或[函数版本区间](#函数版本区间)写法
		- （跨版本开发经验）对于已在使用跨版本封装维护的版本差异，除非突发 26.2 延迟渲染这类移植黑天鹅，一般不会遇到需要用户专门设计系统性解决方案
		- 示例：将`GlStateManager`相关方法在封装类内进一步建立专门的`public static class`则属于需要用户决策的重大改动
3. 对已知[分段区间](#分段区间)内容（通常为当前新增）而尚未在高版本切换区间时：
	- 示例：对于`[1.20.1, 1.21.1)`+`[1.21.1, 1.21.6)`+`[1.21.6, )`三段：
		- 在`1.21.1`引入变更 commit，cherry pick 到所有高版本分支，此时`1.21.6`分支的启用情况应为`[1.21.1, 1.21.6)`
		- 在`1.21.6`引入变更 commit，cherry pick 到所有高版本分支，此时`1.21.6`分支对于`[1.21.1, 1.21.6)`区间的注释项的 git 历史应比`1.20.1`更厚
4. 如果类末尾已有[复制粘贴层](#复制粘贴层)，则优先复用该策略；默认不引入该策略
	- 该策略完全由用户决定是否引入，仅适合特定场景

### 标准写法示例

#### 单次注释

未来生效行，适用于已知仅 1 次变更的版本差异：
```java
// 1.20.1
public static void schedule(Minecraft mc, Runnable task){
	mc.tell(task); // mc.schedule(task);
}

// 1.21.4
public static void schedule(Minecraft mc, Runnable task){
	mc.schedule(task);
}
```

可通过调整参数/逗号换行来隔离 git diff 变更行：
```java
// 1.20.1
arm.render(poseStack, // ...
		, 1.0F, 1.0F, 1.0F, 1.0F // 1.21.1移除
);

// 1.21.1
arm.render(poseStack, // ...
//		, 1.0F, 1.0F, 1.0F, 1.0F // 1.21.1移除
);
```

替换注释行，通常用于参数微调：
```java
// 1.20.1
arm.render(poseStack, // ...
		red, green, blue, 1.0F
//		argb32
);

// 1.21.1
arm.render(poseStack, // ...
//		red, green, blue, 1.0F
		argb32
);
```

装饰器：
```java
// 1.20.1
// @Deprecated(since = "26.2")
public static void render(MultiBufferSource buffer) {
}

// 26.2
@Deprecated(since = "26.2")
public static void render(Object buffer) {
}
```

#### 分段区间

- 每次修改区间或区间内容都将引入合并冲突
- 常用于一次性移植差异
```java
// 1.20.1
public static void setThrower(ItemEntity itemEntity, Entity thrower) {
	// [1.20.1, 1.20.4)
	itemEntity.setThrower(thrower.getUUID());
	
	// [1.20.4, )
//	itemEntity.setThrower(thrower);
}
```

如果方法在低版本同样可用，可以将首次启用区间段改为移除拦截守卫
```java
// 1.20.1
public static void _enableBlend() {
	// [1.20.1, 1.21.6)
	RenderSystem.enableBlend();
	
	// [1.21.6, 26.2)
	if (true) return; // 让IDE保留下面的引用关系
	GlStateManager._enableBlend();
	
	// [26.2, )
//	if (_isOpenGlBackend()) GlStateManager._enableBlend(0);
}
```

#### 无冲突分段区间

- 主要用于为跨版本多次变更或移植改动范围较大的场景构建一个无冲突区间
- 当移植到指定版本时，两段首尾各引入一次启用/关闭注释区间的变更，共 +4 -4 diff
- 后续修改区间内部实现或修改区间支持的版本段时，合并冲突控制在区间段首尾处
- 注意任意两个`/* */`之间不能有交集
```java
// 1.20.1
public void render() {
//	/* [1.20.1, 1.21.6)
	// ...
//	*/
	
	/* [1.21.6, 26.2)
	// ...
	*/
}
```

#### 函数版本区间

在不同版本调用异名异参函数
- 通常在[版本隔离区间](#版本隔离区间)使用，这里举一个适配`查找替换`的专用写法
```java
// 1.20.1
public static void setFirstPersonArmCollector(Object collector) {
	if (collector == null) {
		FIRST_PERSON_ARM_COLLECTOR.remove();
	} else {
		FIRST_PERSON_ARM_COLLECTOR.set(collector);
	}
}
public static void setFirstPersonArmCollector_(Object collector) {
	if (collector == null) {
		dummyCollector.remove();
	} else {
		dummyCollector.set(collector);
	}
}
```

#### 版本隔离区间

分隔范围涉及当前类，通常配合多种实现方式来综合应用：
- 用[分段区间](#分段区间)来路由方法，集中控制调用方对入口的认知成本及观测复杂度
- 用[无冲突分段区间](#无冲突分段区间)来让内部分段开发和一键批量注释
- 区间内常量适用范围可以是 >= 该版本，如果跟旧版本相同但隔了差异，无需强行复用旧版本常量
```java
// 1.20.1
public class Foo {
	public void render() {
		// [1.20.1, 1.21.1)
		render1_20_1()
		
		// [1.21.1, 26.2)
//		render1_21_1()
		
		// [26.2, )
//		render26_2()
	}
	
	// --------1.20.1--------
	
//	@Deprecated(since = "1.21.1")
	public static final Vec3 OFFSET_1_20_1 = new Vec3(0, 0, 0);
	
//	@Deprecated(since = "1.21.1")
	public void render1_20_1() {
//		/* [1.20.1, 1.21.1)
		// ...
//		*/
	}
	
	// --------1.21.1--------
	
	@ApiStatus.AvailableSince("1.21.1")
//	@Deprecated(since = "1.21.10")
	public static final Vec3 OFFSET_1_21_1 = new Vec3(1, 1, 1);
	
	public static final Vec3 OFFSET_1_21_10 = new Vec3(0, 0, 0);
	
	@ApiStatus.AvailableSince("1.21.1")
//	@Deprecated(since = "26.2")
	public void render1_21_1() {
		/* [1.21.1, 1.21.10)
		// ... // 1.21.4移除
		*/
		/* [1.21.10, 26.2)
		// ...
		*/
	}
	
	// --------26.2--------
	
	@ApiStatus.AvailableSince("26.2")
	public void render26_2() {
		/* [26.2)
		Vec3 offset = OFFSET_1_21_10;
		// ...
		*/
	}
	
	@ApiStatus.AvailableSince("26.2")
	public void submit(Object collector) { // SubmitNodeCollector
	}
}
```

#### 复制粘贴层

较为特殊的一类跨版本适配层：
- 通常为继承某个 Minecraft 原版类
- 每个类的方法名都随 Minecraft 版本强制变更
- 参数可能变动，而仅需少量适配代码
- 包含适合建立中间父类来封装的，以及由于需要引入自由度而适合各类自行适配的
	- 逐类适配：通常内部也会对原版方法加一层版本无关接口，相当于复制粘贴适配层本身充当 utils/封装类
	- 建中间父类：可提前保留签名，仅对`@Override`和参数类型应用[单次注释](#单次注释)

```java
public class ClientXxxTooltip {
	
	// --------Compat--------
	// 跨版本适配层
	// 其他类可直接Ctrl CV
	
	@Override
	public int getHeight() {
		// ...
	}
}
```

```java
public abstract class NoBackgroundScreen extends Screen {

	// --------移除虚化背景--------
    
	@ApiStatus.AvailableSince("1.20.2")
//	@Override
	public void renderTransparentBackground(
			@NotNull GuiGraphics graphics
	) {
	}
	@ApiStatus.AvailableSince("1.21.1")
//	@Override
	protected void renderBlurredBackground(
			float partickTick
	) {
	
    // ...
```
