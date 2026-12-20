---
name: code-style-convention
description: 在 Minecraft 跨版本模组中的代码风格规范
---

若 Agent 应用该规范时仍有疑问，则进一步阅读`docs/wiki/developer/skills/Code style convention.md`

## 目的

- 降低跨版本开发时的移植成本
- 统一代码风格，提高外部可读性、内部可维护性

## 背景

- 当模组需要跨版本维护时，合适的代码结构有利于集中版本差异并降低外部观测复杂度
- 缺失统一的代码风格规范将导致反复制造相同的缺陷，难以维护

### 设计说明

隔离“顺序直读”与“关注内部细节”时的观测复杂度：
- 当多行代码属于同一类行为/同一阶段时，中间不留空格以形成整体；反之需要空格隔离两个流程
- 若多个临时变量只为读取某个值服务，引入一层缩进将中间步骤折叠，能够使关注业务逻辑时隔离初期取值的内部复杂度

使用花括号缩进显式提示`push`/`pop`，可用于：
- 强调中间步骤不能提前返回，以避免破坏调用栈
- 强调某些操作结束时必须补充的附加行为

在使用`@Nullable`区分返回值是否可空时：
- 避免链式调用`.getA().getB().getC().getD()`而未注意到`.getB()`可空，并导致 IDE 省略`.getD()`可空的黄波浪线提示
- 不混用`Optional`包装，并避免后续顺序流程因`Optional`链式调用缩进以及产生复杂内联 lambda

当`if`排列过多或层级过深时，需要进行可读性优化：
- 避免用`if`/`else if`/`else`覆盖所有枚举增加复杂度
- 当多个`if`守卫均直接返回时，集中至同一个`if`括号缩进内可隔离内外观测复杂度；若包含双端/多处可复用逻辑，则将相同判定部分提取公共函数
- 显然有多种方式来避免这个问题，而不是什么技术难题；前人一时的懒惰很可能导致后人浪费百倍精力来清理技术债

> Linux 内核官方编码规范在[缩进部分](https://github.com/torvalds/linux/blob/master/Documentation/process/coding-style.rst#1-indentation)写道：
> - Tabs are 8 characters, and thus indentations are also 8 characters. There are heretic movements that try to make indentations 4 (or even 2!) characters deep, and that is akin to trying to define the value of PI to be 3.
> - Rationale: The whole idea behind indentation is to clearly define where a block of control starts and ends. Especially when you've been looking at your screen for 20 straight hours, you'll find it a lot easier to see how the indentation works if you have large indentations.

（跨版本开发经验）版本差异容易出现在同一代码段内，在各部分隔离内外观测复杂度时，有助于引入或复用花括号缩进来隔离并维护版本差异，空行本身充当 git diff 屏障

## 使用规范

1. 不同流程/代码段之间空一行，以下为经典的代码段：
	- 二行取值：取值+判空提前返回，与后续用空行分隔
	- 三行取值：取可空中间值+判空提前返回+取值，与后续用空行分隔
	- 多行取值：中间步骤包含多个取值结果，且后续需要使用多个
2. 使用花括号缩进：
	- 复杂取值：中间步骤包含多个取值结果（生命周期均截至取值结束），且后续仅使用最终取值
	- 显式`push`/`pop`场景、操作结束时需附加行为的场景
	- 代码中出现版本差异且达到[分段区间](docs/wiki/developer/skills/Version range comment guide.md#分段区间)级别，则用花括号原地制造跨版本维护区间并隔离版本差异
	- 函数内包含多个顺序执行的代码段+中间不提前返回+中间不新增临时变量，则各代码段在空行分隔的基础上各加一层花括号缩进
3. 避免方法链式调用：
	- 每个取值结果均需单独一行临时变量，并根据接口按需添加`@Nullable`
	- 函数返回值可使用`return xxx.getA()`并把`@Nullable`提至函数签名
	- 同类型场景在全项目优先统一使用`@Nullable`，如有需要则统一使用`Optional`且不得混用
4. `if`可读性优化：
	-  `if`超过三层或每个`if`内都重复相同行为时，改用`boolean`标志位、封装函数+利用提前返回、多态枚举等任一方式来减少层级
	- 当需要使用`else if`处理两个及以上枚举时，必须改用`switch`
	- 当出现多个`if`守卫而无返回前操作时：
		- 集中至同一个`if`内，每条件使用一行注释+一行判定
		- 若包含双端/多处可复用逻辑，需将相同判定部分提取公共函数

### 标准写法示例

二行取值：
```java
@Nullable Object foo = IApi.get(input);
if (foo == null) return;
```

三行取值：
```java
@Nullable Object intermediate = IApi.get();
if (intermediate == null) return null;
Object data = intermediate.getData();
```

多行取值：
```java
public void attack(float multiplier) {
	@Nullable Object intermediate = IApi.get();
	if (intermediate == null) return null;
	Object data = intermediate.getData();
	float baseDamage = data.getDamage();
	boolean hasEffect = data.hasEffect();
	
	final float damage = baseDamage * multiplier;
	// ...
	
	if (hasEffect) {
		// ...
	}
	
	Logger.debug("{} {}", baseDamage, damage)
}
```

复杂取值：
```java
public void attack(float multiplier) {
	float baseDamage; {
		@Nullable Object intermediate = IApi.get();
		if (intermediate == null) return null;
		Object data = intermediate.getData();
		float baseDamage = data.getDamage();
	}
	
	// ...
	
	final damage = headshot ? baseDamage * multiplier : baseDamage;
	victim.hurt(damage);
}
```

显式`push`/`pop`：
- 中间不引入`return`
- 避免`Optional`内联 lamba 导致误判`return`，改用`if`或封装函数
```java
poseStack.pushPose(); {
	// ...
}
poseStack.popPose();
```

原地制造跨版本维护区间：
```java
// 修改前
public void render() {
	// ...
	
	arm.render();
	sleeve.render();
	
	// ...
}

// 修改后
public void render() {
	// ...
	
	{
		// [1.20.1, 1.21.4)
		arm.render();
		sleeve.render();
		
		// [1.21.4, )
//		arm.render();
	}
	
	// ...
}
```

额外花括号缩进：
```java
// 修改前
public void apply() {
	this.delegate.x = this.x;
	this.delegate.y = this.y;
	this.delegate.z = this.z;
	this.delegate.damage = this.damage;
	this.delegate.health = this.health;
	this.delegate.multiplier = this.multiplier;
	this.delegate.initState();
	this.delegate.invulnerable = this.invulnerable;
}

// 修改后
public void apply() {
	{
		this.delegate.x = this.x;
		this.delegate.y = this.y;
		this.delegate.z = this.z;
	}
	{
		this.delegate.damage = this.damage;
		this.delegate.health = this.health;
		this.delegate.multiplier = this.multiplier;
	}
	
	this.delegate.initState();
	
	this.delegate.invulnerable = this.invulnerable;
}
```

避免链式调用：
```java
// 修改前
public Object foo() {
	return IApi.getA().getB().getC().getResult();
}

// 修改后
public @Nullable Object foo() {
	@Nullable C c; {
		A a = IApi.get();
		@Nullable B b = a.getB();
		if (b == null) return null;
		C c = b.getC();
	}
	
	return c != null ? c.getResult() : null;
}
```

`if`可读性优化：
```java
// 修改前
public @Nullable Object foo() {
	Object result = null;
	A a = IApi.getA();
	if (a != null) {
		B b = a.getB();
		if (b != null) {
			C c = b.getC();
			if (c != null) {
				result = c.foo();
			}
		}
	}
	return result;
}

// 修改后
public @Nullable Object foo() {
	Object result = null;
	
	@Nullable C c = this.getC(IApi.getA());
	if (c != null) {
		result = c.foo();
	}
	
	return result;
}
public @Nullable C getC(@Nullable A a) {
	if (a == null) return null;
	
	@Nullable B b = a.getB();
	if (b == null) return null;
	
	return b.getC();
}
```
```java
// 修改前
ABC abc = IApi.get();
if (abc == ABC.A) {
}
else if (abc == ABC.B) {
}
else {
}

// 修改后
ABC abc = IApi.get();
switch (abc) {
	case A -> {
	}
	case B -> {
	}
	case C -> {
	}
}
```
```java
// 修改前
public void foo(int a, int b, int c) {
	if (a == 1) return;
	
	if (b == 1) return;
	
	Data d = IApi.getD();
	if (c == 1 || (d == null || d != null && !d.getEnable())) {
		reset();
		return;
	}
	
	// ...
}

// 修改后
public void foo(int a, int b, int c) {
	if (
		// 注释1
		a == 1
		// 注释2
		|| b == 1
	) return;
	@Nullable Data d = IApi.getD();
	if (
		// 注释3
		c == 1
		// 注释4
		|| (d == null || d != null && !d.getEnable())
	) {
		reset();
		return;
	}
	
	// ...
}
```
