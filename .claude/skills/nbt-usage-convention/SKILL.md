---
name: nbt-usage-convention
description: 在 Minecraft 跨版本模组中使用`CompoundTag`时必须遵守的使用规范
---

若 Agent 应用该规范时仍有疑问，则进一步阅读`docs/wiki/developer/skills/NBT usage convention.md`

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

## 使用规范

1. 所有`CompoundTag`相关操作必须经由`NBTUtils`
2. 获取物品`CompoundTag`必须先经由`NBTUtils.getCustomData(@Nullable ItemStack)`得到`@Nullable var customData`，再通过`NBTUtils.getCustomDataTag(@NotNull CustomData customData)`取得，以下为例外：
	- 只需要读写 1 个变量，则可复用`NBTUtils`中的便利重载方法，自动包含上述行为
	- 明确为写入操作，则使用`NBTUtils.getOrCreateCustomData(@NotNull ItemStack)`
3. 传入`NBTUtils`的键默认需要建立专门的`XxxTag`类集中引用，以下为例外：
	- 一次性逐版本维护，且为 Minecraft 原版使用键名

### 标注写法示例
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
