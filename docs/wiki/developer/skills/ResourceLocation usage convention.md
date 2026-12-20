[English](#English)

# ResourceLocation使用规范
> wiki 版本：`26.12.43`.1

入门了解移植复杂度分析

在 Minecraft 跨版本模组中使用`ResourceLocation`/`Identifier`时必须遵守的使用规范
> 对应 SKILL `resource-location-usage-convention`

## 目的

- 降低跨版本开发时的移植成本
- 统一变量命名，避免滥用`id`命名而与`Entity#id`等其他标识符类型混淆

## 背景

- 自 Minecraft 1.21.11 去混淆后，`net.minecraft.resources.ResourceLocation`的类名为`net.minecraft.resources.Identifier`
- 当模组维护版本横跨 1.21.11 时，定义/提供处无法避免引入移植变更，而调用方使用`var`可省去`import`处变更

### 设计说明

- （跨版本开发经验）对已知跨版本容易变更类型而实际逻辑几乎不变的，都尽可能使用`var`承接
- 对于`ResourceLocation`提供方/定义处，无法避免版本差异，无论是使用 CI 自动化执行还是手动操作
- 对于`for (Map<K, V> : )`场景，有必要知晓类型，不因为省略移植成本而引入对其他类型的第一眼认知障碍
- 相较于`Identifier`只表达一种广义的唯一性语义，`location`则指定用于`命名空间`+`文件路径`这一组合标识语义

### 移植复杂度分析
> 符号定义见[移植复杂度与移植成本](https://github.com/XColorful/Custom-Gun-Continued/wiki/Port-complexity-and-port-cost)

定义/提供处：

|内容|移植操作|移植复杂度|最优移植复杂度|
|---|---|---|---|
|N 个`ResourceLocation`字段/方法签名|`查找替换`|`O(1 * M + C)` ≈ `O(M + C)`|（无冲突时）`O(M)`|
|1 个`import`|`查找替换`|`O(1 * F + C)` ≈ `O(F + C)`|（无冲突时）`O(m)`|

调用方：

|内容|移植操作|移植复杂度|最优移植复杂度|
|---|---|---|---|
|N 个`var location`变量|`0`|`0`|`0`|
|N 个`for (var location: )`|`0`|`0`|`0`|
|N 个`for (Map<K, V> : )`|`查找替换`|`O(1 * F + 1 * M + C)` ≈ `O(F + M + C)`|（无冲突时）`O(m)`|

在纯调用方场景，`ResourceLocation`的版本差异几乎无可见影响，但通常配合至少`O(1)`的定义/提供方，可能在同一模组内或前置模组中

## 使用规范

1. 临时变量类型必须使用`var`，以下为例外：
	- 新增`for (Map<K, V> : )`默认需要显式指明`ResourceLocation`，除非已有代码刻意使用`var`
	- 已有遗留的平台侧兼容代码不强制改为`var`，除非当前任务正在重构该部分
2. 变量名后缀必须为`location`，以下为例外：
	- 变量过于简单，赋值处不包含指定领域语义
	- 变量名同时用于多个原版注册表键，例如通用处理方法或可复用模板代码
3. 参数包含`ResourceLocation`时，默认需要单独换行，以下为例外：
	- 参数只有`ResourceLocation`

### 标准写法示例

创建`ResourceLocation`：  
```java  
var xxxLocation = ModMainClass.getMcRegistry().createResourceLocation("namespace:path");
```

临时变量：  
```java
var xxxLocation = IApi.getXXXLocation(xxx);
var xxxLocation = event.getLocation();
var xxxLocation = event.getId();
var xxxLocation = ResourceTag.NULL_LOCATION;
```

迭代变量以`location`结尾的`for`与临时变量等价：
```java
for (var xxxLocation : IApi.getLocations()) {
}
```

复杂类型的`for`不强制使用`var`，但循环体内临时变量仍使用`var`：
```java
for (Map.Entry<ResourceLocation, V> entry : IApi.getXXX()) {
	var xxxLocation = entry.getKey();
}
```

提供方接口声明为`@Nullable`：
```java
@Nullable var xxxLocation = IApi.getXXXLocation(xxx);
if (xxxLocation == null) return;
```

`ResourceLocation`参数换行：
```java
// 1.20.1
public void foo(ResourceLocation xxxLocation) {
}

public void foo(int entityId,
				ResourceLocation xxxLocation,
				int r, int g, int b) {
}

// 1.21.11
public void foo(Identifier xxxLocation) {
}

public void foo(int entityId,
				Identifier xxxLocation,
				int r, int g, int b) {
}
```

## 项目应用示例

标准用法：
```java
public static @Nullable GunTooltip fromItem(@Nullable ItemStack gunItem) {
    @Nullable IGun iGun = IGunGetter.fromItemStack(gunItem);
    if (iGun == null) return null;

    var gunLocation = iGun.getGunLocation(gunItem);

    @Nullable GunIndexInstance gunIndexInstance = ResourceApi.getGunIndexInstance(gunLocation);
    if (gunIndexInstance == null) return null;

    // ...
}
```
```java
case GUN, ATTACHMENT, AMMO -> {
    @Nullable var pojoLocation = pojo.getPojoLocation();
    if (pojoLocation == null) pojoLocation = ResourceTag.NULL_LOCATION;

    yield new TableResult(pojo, null, pojo.getTabGroupLocation(), new _TableResultRaw(resultType, pojoLocation, resultCount));
}
```

复杂类型的`for`：
```java
public static <T extends ResourcePojo<T>, I extends PojoInstance<T>> void buildPojoInstance(
        Set<Map.Entry<ResourceLocation, T>> entries,
        Map<ResourceLocation, I> targetMap,
        Function<T, @Nullable I> instanceFactory,
        Class<I> instanceClass) {

    for (Map.Entry<ResourceLocation, T> entry : entries) {
        var location = entry.getKey();
        T pojo = entry.getValue();
        // ...
    }
}
```
```java
private <T extends ResourcePojo<T>> Map<ResourceLocation, T> parseFromNetworkAsync(Map<ResourceLocation, String> cache,
                                                                                   JsonUtils.ReadFunction<T> parser) {
    Map<ResourceLocation, T> map = new HashMap<>();
    for (Map.Entry<ResourceLocation, String> entry : cache.entrySet()) {
        String jsonStr = entry.getValue();
        // ...
    }
    return map;
}
```

`ResourceLocation`参数换行：
```java
// 1.20.1
public record S2CMessageResourceSound(int entityId,
                                      ResourceLocation gunLocation, ResourceLocation gunDisplayLocation,
                                      String soundName, float volume, float pitch, int distance)
        implements IMessage<S2CMessageResourceSound> {

// 1.21.11
public record S2CMessageResourceSound(int entityId,
                                      Identifier gunLocation, Identifier gunDisplayLocation,
                                      String soundName, float volume, float pitch, int distance)
        implements IMessage<S2CMessageResourceSound> {

```

# English
> wiki version: `26.12.43`.1

Introduction to port complexity analysis.

Usage conventions that must be followed when using `ResourceLocation`/`Identifier` in cross-version Minecraft mods.
> Corresponding skill: `resource-location-usage-convention`

## Purpose

- Reduce porting cost during cross-version development
- Unify variable naming to avoid overusing `id` and confusing it with other identifier types such as `Entity#id`

## Background

- Since Minecraft 1.21.11 was deobfuscated, the class name of `net.minecraft.resources.ResourceLocation` is `net.minecraft.resources.Identifier`
- When a mod's supported versions span 1.21.11, definitions/providers cannot avoid introducing porting changes, while callers using `var` can avoid changes to `import` statements

### Design rationale

- (Cross-version development experience) For things known to change type across versions while their actual logic rarely changes, use `var` to hold them whenever possible
- For `ResourceLocation` providers/definitions, version differences cannot be avoided, whether handled by CI automation or manually
- For `for (Map<K, V> : )` scenarios, knowing the type is necessary; do not introduce a first-glance comprehension barrier for other types just to save porting cost
- Whereas `Identifier` expresses only a broad notion of uniqueness, `location` specifically denotes the combined identity of `namespace` + `file path`

### Port complexity analysis
> See [Port complexity and port cost](https://github.com/XColorful/Custom-Gun-Continued/wiki/Port-complexity-and-port-cost#English) for symbol definitions

Definitions/providers:

|Content|Porting operation|Port complexity|Optimal port complexity|
|---|---|---|---|
|N `ResourceLocation` fields/method signatures|`Find and replace`|`O(1 * M + C)` ≈ `O(M + C)`|(when conflict-free) `O(M)`|
|1 `import`|`Find and replace`|`O(1 * F + C)` ≈ `O(F + C)`|(when conflict-free) `O(m)`|

Callers:

|Content|Porting operation|Port complexity|Optimal port complexity|
|---|---|---|---|
|N `var location` variables|`0`|`0`|`0`|
|N `for (var location: )`|`0`|`0`|`0`|
|N `for (Map<K, V> : )`|`Find and replace`|`O(1 * F + 1 * M + C)` ≈ `O(F + M + C)`|(when conflict-free) `O(m)`|

In a caller-only scenario, the version differences of `ResourceLocation` have almost no visible impact, but callers usually pair with at least an `O(1)` definition/provider, possibly within the same mod or in a dependency mod

## Usage conventions

1. Temporary variable types must use `var`, with the following exceptions:
	- Newly added `for (Map<K, V> : )` loops should explicitly specify `ResourceLocation` by default, unless existing code deliberately uses `var`
	- Existing legacy platform-side compatibility code is not required to be changed to `var`, unless the current task is refactoring that part
2. Variable names must end with `location`, with the following exceptions:
	- The variable is too simple, and its assigned value carries no specific domain semantics
	- The variable name is used for multiple vanilla registry keys at the same time, such as in generic handling methods or reusable template code
3. Parameters containing `ResourceLocation` must be placed on their own line by default, with the following exceptions:
	- The only parameter is `ResourceLocation`

### Standard style examples

Creating a `ResourceLocation`:  
```java  
var xxxLocation = ModMainClass.getMcRegistry().createResourceLocation("namespace:path");
```

Temporary variables:  
```java
var xxxLocation = IApi.getXXXLocation(xxx);
var xxxLocation = event.getLocation();
var xxxLocation = event.getId();
var xxxLocation = ResourceTag.NULL_LOCATION;
```

A `for` loop whose iteration variable ends with `location` is equivalent to a temporary variable:
```java
for (var xxxLocation : IApi.getLocations()) {
}
```

For complex types, `for` loops are not required to use `var`, but temporary variables inside the loop body still use `var`:
```java
for (Map.Entry<ResourceLocation, V> entry : IApi.getXXX()) {
	var xxxLocation = entry.getKey();
}
```

Provider interfaces are declared as `@Nullable`:
```java
@Nullable var xxxLocation = IApi.getXXXLocation(xxx);
if (xxxLocation == null) return;
```

`ResourceLocation` parameter line breaks:
```java
// 1.20.1
public void foo(ResourceLocation xxxLocation) {
}

public void foo(int entityId,
				ResourceLocation xxxLocation,
				int r, int g, int b) {
}

// 1.21.11
public void foo(Identifier xxxLocation) {
}

public void foo(int entityId,
				Identifier xxxLocation,
				int r, int g, int b) {
}
```

## Project application examples

Standard usage:
```java
public static @Nullable GunTooltip fromItem(@Nullable ItemStack gunItem) {
    @Nullable IGun iGun = IGunGetter.fromItemStack(gunItem);
    if (iGun == null) return null;

    var gunLocation = iGun.getGunLocation(gunItem);

    @Nullable GunIndexInstance gunIndexInstance = ResourceApi.getGunIndexInstance(gunLocation);
    if (gunIndexInstance == null) return null;

    // ...
}
```
```java
case GUN, ATTACHMENT, AMMO -> {
    @Nullable var pojoLocation = pojo.getPojoLocation();
    if (pojoLocation == null) pojoLocation = ResourceTag.NULL_LOCATION;

    yield new TableResult(pojo, null, pojo.getTabGroupLocation(), new _TableResultRaw(resultType, pojoLocation, resultCount));
}
```

`for` loops over complex types:
```java
public static <T extends ResourcePojo<T>, I extends PojoInstance<T>> void buildPojoInstance(
        Set<Map.Entry<ResourceLocation, T>> entries,
        Map<ResourceLocation, I> targetMap,
        Function<T, @Nullable I> instanceFactory,
        Class<I> instanceClass) {

    for (Map.Entry<ResourceLocation, T> entry : entries) {
        var location = entry.getKey();
        T pojo = entry.getValue();
        // ...
    }
}
```
```java
private <T extends ResourcePojo<T>> Map<ResourceLocation, T> parseFromNetworkAsync(Map<ResourceLocation, String> cache,
                                                                                   JsonUtils.ReadFunction<T> parser) {
    Map<ResourceLocation, T> map = new HashMap<>();
    for (Map.Entry<ResourceLocation, String> entry : cache.entrySet()) {
        String jsonStr = entry.getValue();
        // ...
    }
    return map;
}
```

`ResourceLocation` parameter line breaks:
```java
// 1.20.1
public record S2CMessageResourceSound(int entityId,
                                      ResourceLocation gunLocation, ResourceLocation gunDisplayLocation,
                                      String soundName, float volume, float pitch, int distance)
        implements IMessage<S2CMessageResourceSound> {

// 1.21.11
public record S2CMessageResourceSound(int entityId,
                                      Identifier gunLocation, Identifier gunDisplayLocation,
                                      String soundName, float volume, float pitch, int distance)
        implements IMessage<S2CMessageResourceSound> {

```
