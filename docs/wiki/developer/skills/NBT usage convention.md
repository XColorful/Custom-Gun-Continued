[English](#English)

# NBT使用规范
> wiki 版本：`26.12.42`.0

最具代表性的降低移植复杂度的思想

在 Minecraft 跨版本模组中使用`CompoundTag`时必须遵守的使用规范
> 对应 SKILL `nbt-usage-convention`

## 目的

- 降低跨版本开发时的移植成本

## 背景

- 自 Minecraft 1.21.1 起引入数据组件，原物品`CompoundTag`位于`DataComponents.CUSTOM_DATA`
- 自 Minecraft 1.21.6 起原实体存取`CompoundTag`改用`ValueInput`/`ValueOutput`
- 当模组维护版本横跨 1.21.1 与 1.21.6 时，移植成本大于`查找替换`，而行为语义不变

### 设计说明

- （跨版本开发经验）对已知具有跨版本语义不变性的，可以将移植复杂度优化为单点维护
- `CompoundTag`作为贯穿 Minecraft 各处数据存储标准，尽管存储位置有变化，但可认为很长一段时间内不会被抛弃
- 数据组件区分了 Minecraft 自身使用的数据类型和自定义 NBT，相较于模组新建`DataComponents`，`DataComponents.CUSTOM_DATA`不会因临时卸载模组而立即丢失数据
- 主模组`NBTUtils`同样可使其扩展模组复用跨版本统一的自定义 NBT 读写方式

### 实现方式

#### 物品NBT

在 1.20.x 从`ItemStack`获取`CompoundTag`的方式：
```java
@Nullable nbt = itemStack.getTag();

CompoundTag nbt = itemStack.getOrCreateTag();
```
在 1.21.1+ 从`ItemStack`获取`CompoundTag`的方式：
```java
@Nullable CustomData customData = itemStack.get(DataComponents.CUSTOM_DATA);
@Nullable CompoundTag nbt = customData != null ? customData.copyTag() : null;

CustomData customData = itemStack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.of(new CompoundTag()));
CompoundTag nbt = customData.copyTag();
```
注意到两种写法的数据流：
- 1.20.x：`ItemStack` -> `CompoundTag`
- 1.21.1+：`ItemStack` -> `CustomData` -> `CompoundTag`

对 1.20.x 引入无害中间变量即可达成必要调用链长度统一：
- 1.20.x：`ItemStack` -> `?` -> `CompoundTag`
- 1.21.1+：`ItemStack` -> `CustomData` -> `CompoundTag`

新增封装函数将调用链统一：
- `NBTUtils.getCustomData(ItemStack)` -> `NBTUtils.getCustomDataTag(customData)` -> `CompoundTag`

实际返回类型：

|Minecraft 版本|`NBTUtils.getCustomData(ItemStack)`|`NBTUtils.getCustomDataTag(CompoundTag/CustomData)`|
|---|---|---|
|1.20.x|`CompoundTag`|`CompoundTag`|
|1.21.1+|`CustomData`|`CompoundTag`|

对于需要 1.21.1+ `@Nullable ItemStack#get(DataComponentType<? extends T>)`而使用临时变量的，则让调用方使用`var`不显式指明`NBTUtils`返回类型：
- 1.20.x：`var` -> `var` -> `CompoundTag`
- 1.21.1+：`var` -> `var` -> `CompoundTag`

对于自定义NBT写入同理，从而实现跨版本统一

#### 实体NBT存取
> 适用于实体/方块的硬盘IO

1.20.1 `Entity#readAdditionalSaveData`：
```java
@Override
public void addAdditionalSaveData(@NotNull CompoundTag compoundTag) {
    super.addAdditionalSaveData(compoundTag);
    // ...
}
```
1.21.6+ `Entity#readAdditionalSaveData`：
```java
@Override
public void addAdditionalSaveData(@NotNull ValueOutput compoundTag) {
    super.addAdditionalSaveData(compoundTag);
    // ...
}
```
注意到两种类型方法的语义不变性、必要调用链长度相同：

|1.21.6 操作|`CompoundTag`|`ValueInput`/`ValueOutput`|
|---|---|---|
|读`String`|`getString(key).orElse(null)`|`getString(key).orElse(null)`|
|写`String`|`putString(key, value)`|`putString(key, value)`|
|读`CompoundTag`|`getCompound(key).orElse(null)`|`read(key, CompoundTag.CODEC).orElse(null)`|
|写`CompoundTag`|`put(key, value)`|`store(key, CompoundTag.CODEC).orElse(null)`|

使用与[物品NBT](#物品NBT)相同的`NBTUtils`实现方式，即可实现函数体内根据`NBTUtils`自动选择对应的重载方法

对于函数签名，移植操作为`查找替换`：
- 查找：`public void readAdditionalSaveData(@NotNull CompoundTag`、`public void addAdditionalSaveData(@NotNull CompoundTag`
- 替换：`public void readAdditionalSaveData(@NotNull ValueInput`、`public void addAdditionalSaveData(@NotNull ValueOutput`
> 若项目未约定该方法签名统一带`@NotNull`，则需要额外执行`查找替换`

#### NBT方法差异

|Minecraft 版本|`CompoundTag`方法|返回类型|
|---|---|---|
|1.20.1|`getString(key)`|`String`|
|1.21.6|`getString(key)`|`Optional<String>`|

经`NBTUtils`封装并单点维护，则调用方实现跨版本统一：

|Minecraft版本|`NBTUtils#getString(key)`实现|返回类型|
|---|---|---|
|1.20.1|`getString(key)`|`String`|
|1.21.6|`getString(key).orElse(null)`|`String`|

### 移植复杂度分析
> 符号定义见[移植复杂度与移植成本](https://github.com/XColorful/Custom-Gun-Continued/wiki/Port-complexity-and-port-cost)

对于使用`@Override`和`super.addAdditionalSaveData`的场景，`查找替换`前后 1 行都被固定，默认不引入合并冲突

对于跨版本模组长久开发，一次性的`NBTUtils`单点维护成本可忽略

|内容|移植操作|移植复杂度|最优移植复杂度|
|---|---|---|---|
|N 个`CompoundTag`字段/方法签名|`0`|`0`|`0`|
|N 个`Entity#readAdditionalSaveData`|`查找替换`|`O(1 * V)` ≈ `O(V)`|`O(V)`|
|N 个`Entity#addAdditionalSaveData`|`查找替换`|`O(1 * V)` ≈ `O(V)`|`O(V)`|

实际开发中
- 通常每实体仅存在一次`查找替换`并执行当前支持版本数次数的 cherry pick
- 每新建实体 Merge 的一次`查找替换`远小于实体本身的功能开发

## 使用规范

1. 所有`CompoundTag`相关操作必须经由`NBTUtils`
2. 获取物品`CompoundTag`必须先经由`NBTUtils.getCustomData(@Nullable ItemStack)`得到`@Nullable var customData`，再通过`NBTUtils.getCustomDataTag(@NotNull CustomData customData)`取得，以下为例外：
	- 只需要读写 1 个变量，则可复用`NBTUtils`中的便利重载方法，自动包含上述行为
	- 明确为写入操作，则使用`NBTUtils.getOrCreateCustomData(@NotNull ItemStack)`
3. 传入`NBTUtils`的键默认需要建立专门的`XxxTag`类集中引用，以下为例外：
	- 一次性逐版本维护，且为 Minecraft 原版使用键名

### 标准写法示例
> 注：实际传入的键名通常有专门的`XxxTag`类，参照项目已有代码规范来创建

创建`CompoundTag`：
```java
CompoundTag nbt = new CompoundTag();
```

从`ItemStack`读写单个 NBT：
```java
@Nullable String value = NBTUtils.getString(itemStack, "key");

NBTUtils.setString(itemStack, "key", value)
```

从`ItemStack`读取多个NBT，不含写入：
```java
@Nullable var customData = NBTUtils.getCustomData(itemStack);
if (customData == null) return;
@NotNull CompoundTag customDataTag = NBTUtils.getCustomDataTag(customData);

@Nullable String value1 = NBTUtils.getString(customDataTag, "key1");
@Nullable CompoundTag value2 = NBTUtils.getString(customDataTag, "key2");
```

从`ItemStack`读取多个NBT，含写入：
```java
@Nullable var customData = NBTUtils.getCustomData(itemStack);
if (customData == null) return;
@NotNull CompoundTag customDataTag = NBTUtils.getCustomDataTag(customData);

@Nullable String value1 = NBTUtils.getString(customDataTag, "key1");
@Nullable CompoundTag value2 = NBTUtils.getCompoundTag(customDataTag, "key2");

value1 = "value3";
value2 = new CompoundTag();

{	
	NBTUtils.setString(customDataTag, value1);
	NBTUtils.setCompoundTag(customDataTag, value2);
}
NBTUtils.setCustomDataTag(itemStack, customDataTag);
```

## 项目应用示例

从`ItemStack`读写单个 NBT：
```java
default @Nullable String getManagerGroupTag(ItemStack gunItem) {
    return NBTUtils.getString(gunItem, GunProperty.MANAGER_GROUP.getTagName());
}

default void setManagerGroupTag(ItemStack gunItem, String managerGroupTag) {
    NBTUtils.setString(gunItem, GunProperty.MANAGER_GROUP.getTagName(), managerGroupTag);
}
```

从`Entity`读写单个 NBT：
```java
default @Nullable String getManagerGroupTag(Entity gunProjectile) {
    return NBTUtils.getString(gunProjectile, GunProjectileProperty.MANAGER_GROUP.getTagName());
}

default void setManagerGroupTag(Entity gunProjectile, String managerGroupTag) {
    NBTUtils.setString(gunProjectile, GunProjectileProperty.MANAGER_GROUP.getTagName(), managerGroupTag);
}
```

遗留的早期旧代码：
```java
default void setAttachmentCustomDataTag(ItemStack gunItem, AttachmentCategory attachmentCategory, CompoundTag attachmentCustomDataTag) {
    @Nullable var customData = NBTUtils.getCustomData(gunItem);
    if (customData == null && attachmentCustomDataTag == null) return;

    @NotNull CompoundTag customDataTag = customData != null ? NBTUtils.getCustomDataTag(customData) : new CompoundTag();

    // 将attachment Tag写入tag
    NBTUtils.setCompoundTag(customDataTag, attachmentCategory.getTagName(), attachmentCustomDataTag);

    // 将tag存入item
    NBTUtils.setCustomDataTag(gunItem, customDataTag);
}
```
后续新增内容应标准化：
- 由于该处需要写入`null`时不额外新建`CustomData`，从而不使用`NBTUtils.setCompoundTag(@NotNull ItemStack, String key, @Nullable CompoundTag value)`便利方法
- 使用花括号后跟`NBTUtils.setCustomDataTag`，则无需注释重复说明该规范
```java
default void setAttachmentCustomDataTag(ItemStack gunItem, AttachmentCategory attachmentCategory, CompoundTag attachmentCustomDataTag) {
    @Nullable var customData = NBTUtils.getCustomData(gunItem);
    if (customData == null && attachmentCustomDataTag == null) return;

    @NotNull CompoundTag customDataTag = customData != null ? NBTUtils.getCustomDataTag(customData) : new CompoundTag();

    {
        NBTUtils.setCompoundTag(customDataTag, attachmentCategory.getTagName(), attachmentCustomDataTag);
    }
    NBTUtils.setCustomDataTag(gunItem, customDataTag);
}
```

该规范的综合应用：
```java
default @NotNull ResourceLocation getAttachmentLocation(ItemStack gunItem, AttachmentCategory attachmentCategory) {
    return AttachmentNBTAccessor.INSTANCE.getAttachmentLocation(this.getAttachmentCustomDataTag(gunItem, attachmentCategory));
}

private void _doZeroing(IGun iGun, ItemStack gunItem,
                        int fromScopeZeroingIndex, int toScopeZeroingIndex) {
    final var SCOPE = AttachmentCategory.SCOPE;
    @Nullable CompoundTag scopeCustomDataTag = iGun.getAttachmentCustomDataTag(gunItem, SCOPE);
    if (scopeCustomDataTag == null) return;

    var scopeLocation = iGun.getAttachmentLocation(gunItem, SCOPE);
    @Nullable AttachmentIndexInstance attachmentIndexInstance = ResourceApi.getAttachmentIndexInstance(scopeLocation);
    if (attachmentIndexInstance == null) return;

    // ...

    int scopeZeroingIndex = AttachmentNBTAccessor.INSTANCE.getScopeZeroingIndex(scopeCustomDataTag);
    // ...

    toScopeZeroingIndex = Mth.clamp(toScopeZeroingIndex, 0, scopeZeroing.length - 1);
    if (scopeZeroingIndex == toScopeZeroingIndex) return;

    { // 写入操作需要保存
        AttachmentNBTAccessor.INSTANCE.setScopeZeroingIndex(scopeCustomDataTag, toScopeZeroingIndex);
    }
    iGun.setAttachmentCustomDataTag(gunItem, SCOPE, scopeCustomDataTag);

    return;
}
```

# English
> wiki version: `26.12.42`.0

The most representative idea for reducing port complexity

Usage conventions that must be followed when using `CompoundTag` in cross-version Minecraft mods.
> Corresponding skill: `nbt-usage-convention`

## Purpose

- Reduce porting cost during cross-version development

## Background

- Since Minecraft 1.21.1 introduced data components, the original item `CompoundTag` is stored in `DataComponents.CUSTOM_DATA`
- Since Minecraft 1.21.6, the original entity `CompoundTag` storage uses `ValueInput`/`ValueOutput` instead
- When a mod's supported versions span 1.21.1 and 1.21.6, the porting cost is greater than `Find and replace`, even though the behavior semantics are unchanged

### Design rationale

- (Cross-version development experience) For things known to have cross-version semantic invariance, port complexity can be optimized to single-point maintenance
- `CompoundTag` is the standard for data storage throughout Minecraft; although storage locations change, it can be assumed that it will not be abandoned for a long time
- Data components distinguish the data types used by Minecraft itself from custom NBT; compared with a mod creating new `DataComponents`, `DataComponents.CUSTOM_DATA` does not immediately lose data when the mod is temporarily uninstalled
- The main mod's `NBTUtils` also allows addon mods to reuse a cross-version unified way of reading and writing custom NBT

### Implementation

#### Item NBT

Get a `CompoundTag` from an `ItemStack` in 1.20.x:
```java
@Nullable nbt = itemStack.getTag();

CompoundTag nbt = itemStack.getOrCreateTag();
```
Get a `CompoundTag` from an `ItemStack` in 1.21.1+:
```java
@Nullable CustomData customData = itemStack.get(DataComponents.CUSTOM_DATA);
@Nullable CompoundTag nbt = customData != null ? customData.copyTag() : null;

CustomData customData = itemStack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.of(new CompoundTag()));
CompoundTag nbt = customData.copyTag();
```
Note the data flow of the two forms:
- 1.20.x: `ItemStack` -> `CompoundTag`
- 1.21.1+: `ItemStack` -> `CustomData` -> `CompoundTag`

Introducing a harmless intermediate variable in 1.20.x is enough to equalize the required call chain length:
- 1.20.x: `ItemStack` -> `?` -> `CompoundTag`
- 1.21.1+: `ItemStack` -> `CustomData` -> `CompoundTag`

New wrapper functions unify the call chain:
- `NBTUtils.getCustomData(ItemStack)` -> `NBTUtils.getCustomDataTag(customData)` -> `CompoundTag`

Actual return types:

|Minecraft version|`NBTUtils.getCustomData(ItemStack)`|`NBTUtils.getCustomDataTag(CompoundTag/CustomData)`|
|---|---|---|
|1.20.x|`CompoundTag`|`CompoundTag`|
|1.21.1+|`CustomData`|`CompoundTag`|

Where 1.21.1+ requires `@Nullable ItemStack#get(DataComponentType<? extends T>)` and a temporary variable is used, let the caller use `var` without explicitly specifying the return type of `NBTUtils`:
- 1.20.x: `var` -> `var` -> `CompoundTag`
- 1.21.1+: `var` -> `var` -> `CompoundTag`

The same applies to writing custom NBT, thereby achieving cross-version unification

#### Entity NBT read/write
> Applies to entity/block disk IO

1.20.1 `Entity#readAdditionalSaveData`:
```java
@Override
public void addAdditionalSaveData(@NotNull CompoundTag compoundTag) {
    super.addAdditionalSaveData(compoundTag);
    // ...
}
```
1.21.6+ `Entity#readAdditionalSaveData`:
```java
@Override
public void addAdditionalSaveData(@NotNull ValueOutput compoundTag) {
    super.addAdditionalSaveData(compoundTag);
    // ...
}
```
Note the semantic invariance of the two method types and the same required call chain length:

|1.21.6 operation|`CompoundTag`|`ValueInput`/`ValueOutput`|
|---|---|---|
|Read `String`|`getString(key).orElse(null)`|`getString(key).orElse(null)`|
|Write `String`|`putString(key, value)`|`putString(key, value)`|
|Read `CompoundTag`|`getCompound(key).orElse(null)`|`read(key, CompoundTag.CODEC).orElse(null)`|
|Write `CompoundTag`|`put(key, value)`|`store(key, CompoundTag.CODEC).orElse(null)`|

Using the same `NBTUtils` implementation approach as [Item NBT](#Item-nbt), the function body automatically selects the corresponding overload method based on `NBTUtils`

For method signatures, the porting operation is `Find and replace`:
- Find: `public void readAdditionalSaveData(@NotNull CompoundTag`, `public void addAdditionalSaveData(@NotNull CompoundTag`
- Replace: `public void readAdditionalSaveData(@NotNull ValueInput`, `public void addAdditionalSaveData(@NotNull ValueOutput`
> If the project does not have a convention that this method signature always includes `@NotNull`, an additional `Find and replace` is needed

#### NBT method differences

|Minecraft version|`CompoundTag` method|Return type|
|---|---|---|
|1.20.1|`getString(key)`|`String`|
|1.21.6|`getString(key)`|`Optional<String>`|

Maintained in one place via `NBTUtils` wrappers, callers achieve cross-version unification:

|Minecraft version|`NBTUtils#getString(key)` implementation|Return type|
|---|---|---|
|1.20.1|`getString(key)`|`String`|
|1.21.6|`getString(key).orElse(null)`|`String`|

### Port complexity analysis
> See [Port complexity and port cost](https://github.com/XColorful/Custom-Gun-Continued/wiki/Port-complexity-and-port-cost#English) for symbol definitions

For scenarios using `@Override` and `super.addAdditionalSaveData`, both lines before and after `Find and replace` are fixed, so merge conflicts are not introduced by default

For long-term cross-version mod development, the one-time single-point maintenance cost of `NBTUtils` is negligible

|Item|Porting operation|Port complexity|Optimal port complexity|
|---|---|---|---|
|N `CompoundTag` fields/method signatures|`0`|`0`|`0`|
|N `Entity#readAdditionalSaveData`|`Find and replace`|`O(1 * V)` ≈ `O(V)`|`O(V)`|
|N `Entity#addAdditionalSaveData`|`Find and replace`|`O(1 * V)` ≈ `O(V)`|`O(V)`|

In actual development:
- Usually there is only one `Find and replace` per entity, executed as many times via cherry pick as the number of currently supported versions
- One `Find and replace` per new entity merge is far smaller than developing the entity's own features

## Usage conventions

1. All `CompoundTag`-related operations must go through `NBTUtils`
2. Getting an item's `CompoundTag` must first obtain `@Nullable var customData` via `NBTUtils.getCustomData(@Nullable ItemStack)`, then obtain it via `NBTUtils.getCustomDataTag(@NotNull CustomData customData)`, with the following exceptions:
	- If only one variable needs to be read or written, the convenience overload methods in `NBTUtils` can be reused, which automatically include the above behavior
	- For explicit write operations, use `NBTUtils.getOrCreateCustomData(@NotNull ItemStack)`
3. Keys passed to `NBTUtils` by default require a dedicated `XxxTag` class for centralized references, with the following exceptions:
	- One-off per-version maintenance, and the key name is used by Minecraft vanilla

### Standard style examples
> Note: the actual key names passed in usually have a dedicated `XxxTag` class; create them following existing project code conventions

Creating a `CompoundTag`:
```java
CompoundTag nbt = new CompoundTag();
```

Reading/writing a single NBT on an `ItemStack`:
```java
@Nullable String value = NBTUtils.getString(itemStack, "key");

NBTUtils.setString(itemStack, "key", value)
```

Reading multiple NBT from an `ItemStack` without writing:
```java
@Nullable var customData = NBTUtils.getCustomData(itemStack);
if (customData == null) return;
@NotNull CompoundTag customDataTag = NBTUtils.getCustomDataTag(customData);

@Nullable String value1 = NBTUtils.getString(customDataTag, "key1");
@Nullable CompoundTag value2 = NBTUtils.getString(customDataTag, "key2");
```

Reading multiple NBT from an `ItemStack` including writing:
```java
@Nullable var customData = NBTUtils.getCustomData(itemStack);
if (customData == null) return;
@NotNull CompoundTag customDataTag = NBTUtils.getCustomDataTag(customData);

@Nullable String value1 = NBTUtils.getString(customDataTag, "key1");
@Nullable CompoundTag value2 = NBTUtils.getCompoundTag(customDataTag, "key2");

value1 = "value3";
value2 = new CompoundTag();

{	
	NBTUtils.setString(customDataTag, value1);
	NBTUtils.setCompoundTag(customDataTag, value2);
}
NBTUtils.setCustomDataTag(itemStack, customDataTag);
```

## Project application examples

Reading/writing a single NBT from an `ItemStack`:
```java
default @Nullable String getManagerGroupTag(ItemStack gunItem) {
    return NBTUtils.getString(gunItem, GunProperty.MANAGER_GROUP.getTagName());
}

default void setManagerGroupTag(ItemStack gunItem, String managerGroupTag) {
    NBTUtils.setString(gunItem, GunProperty.MANAGER_GROUP.getTagName(), managerGroupTag);
}
```

Reading/writing a single NBT from an `Entity`:
```java
default @Nullable String getManagerGroupTag(Entity gunProjectile) {
    return NBTUtils.getString(gunProjectile, GunProjectileProperty.MANAGER_GROUP.getTagName());
}

default void setManagerGroupTag(Entity gunProjectile, String managerGroupTag) {
    NBTUtils.setString(gunProjectile, GunProjectileProperty.MANAGER_GROUP.getTagName(), managerGroupTag);
}
```

Legacy early code:
```java
default void setAttachmentCustomDataTag(ItemStack gunItem, AttachmentCategory attachmentCategory, CompoundTag attachmentCustomDataTag) {
    @Nullable var customData = NBTUtils.getCustomData(gunItem);
    if (customData == null && attachmentCustomDataTag == null) return;

    @NotNull CompoundTag customDataTag = customData != null ? NBTUtils.getCustomDataTag(customData) : new CompoundTag();

    // Write the attachment tag into the tag
    NBTUtils.setCompoundTag(customDataTag, attachmentCategory.getTagName(), attachmentCustomDataTag);

    // Store the tag into the item
    NBTUtils.setCustomDataTag(gunItem, customDataTag);
}
```
New content should be standardized:
- Because this place needs to write `null` without additionally creating `CustomData`, the convenience method `NBTUtils.setCompoundTag(@NotNull ItemStack, String key, @Nullable CompoundTag value)` is not used
- Using braces followed by `NBTUtils.setCustomDataTag` makes comments repeating this convention unnecessary
```java
default void setAttachmentCustomDataTag(ItemStack gunItem, AttachmentCategory attachmentCategory, CompoundTag attachmentCustomDataTag) {
    @Nullable var customData = NBTUtils.getCustomData(gunItem);
    if (customData == null && attachmentCustomDataTag == null) return;

    @NotNull CompoundTag customDataTag = customData != null ? NBTUtils.getCustomDataTag(customData) : new CompoundTag();

    {
        NBTUtils.setCompoundTag(customDataTag, attachmentCategory.getTagName(), attachmentCustomDataTag);
    }
    NBTUtils.setCustomDataTag(gunItem, customDataTag);
}
```

Comprehensive application of this convention:
```java
default @NotNull ResourceLocation getAttachmentLocation(ItemStack gunItem, AttachmentCategory attachmentCategory) {
    return AttachmentNBTAccessor.INSTANCE.getAttachmentLocation(this.getAttachmentCustomDataTag(gunItem, attachmentCategory));
}

private void _doZeroing(IGun iGun, ItemStack gunItem,
                        int fromScopeZeroingIndex, int toScopeZeroingIndex) {
    final var SCOPE = AttachmentCategory.SCOPE;
    @Nullable CompoundTag scopeCustomDataTag = iGun.getAttachmentCustomDataTag(gunItem, SCOPE);
    if (scopeCustomDataTag == null) return;

    var scopeLocation = iGun.getAttachmentLocation(gunItem, SCOPE);
    @Nullable AttachmentIndexInstance attachmentIndexInstance = ResourceApi.getAttachmentIndexInstance(scopeLocation);
    if (attachmentIndexInstance == null) return;

    // ...

    int scopeZeroingIndex = AttachmentNBTAccessor.INSTANCE.getScopeZeroingIndex(scopeCustomDataTag);
    // ...

    toScopeZeroingIndex = Mth.clamp(toScopeZeroingIndex, 0, scopeZeroing.length - 1);
    if (scopeZeroingIndex == toScopeZeroingIndex) return;

    { // Write operations must be saved
        AttachmentNBTAccessor.INSTANCE.setScopeZeroingIndex(scopeCustomDataTag, toScopeZeroingIndex);
    }
    iGun.setAttachmentCustomDataTag(gunItem, SCOPE, scopeCustomDataTag);

    return;
}
```
