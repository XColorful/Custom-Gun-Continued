---
name: resource-location-usage-convention
description: 在 Minecraft 跨版本模组中使用`ResourceLocation`/`Identifier`时必须遵守的使用规范
---

若 Agent 应用该规范时仍有疑问，则进一步阅读`docs/wiki/developer/skills/ResourceLocation usage convention.md`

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

## 使用规范

1. 临时变量类型必须使用`var`，以下为例外：
	- 新增`for (Map<K, V> : )`默认需要显式指明`ResourceLocation`，除非已有代码刻意使用`var`
	- 已有遗留的平台侧兼容代码不强制改为`var`，除非当前任务正在重构该部分
2. 变量名后缀必须为`location`，以下为例外：
	- 变量过于简单，赋值处不包含指定领域语义
	- 变量名同时用于多个原版注册表键，例如通用处理方法或可复用模板代码
3. 参数包含`ResourceLocation`时，默认需要单独换行，以下为例外：
	- 参数只有`ResourceLocation`

### 标注写法示例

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
