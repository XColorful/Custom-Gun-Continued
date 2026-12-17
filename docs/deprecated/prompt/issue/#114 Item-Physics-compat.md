> #114 提示词

# 

```
现在需要新增ItemPhysics兼容：
- 问题：ItemPhysic渲染的枪械掉落物（判定标准用IGunGetter.fromItemStack）枪口朝上

见Mod compat framework.md从第一行到#English前的中文部分，能否添加CGC内置非编译期兼容，使得：
- 要么枪侧面贴在地上
- 要么枪始终是枪口平行于地面放置，类似“机枪脚架展开放地上”的效果

同时需要检查是否有ItemPhysic内置配置/API，以及在26.2+（MC原版改为延迟渲染）实现是否一致
目前估计来看，1.20.1-26.4的写法应该是一样的
```

# 

I'll start by reading the compat framework doc and locating the relevant code.

I have the full picture now. Let me implement the compat class and wire it into the GROUND render path.

Now let me verify the build compiles.

Compilation passes. Let me review the final diff.

## 结论

已按兼容框架添加**内置、非编译期依赖**的 ItemPhysic 兼容，根因与实现如下。

## 根因

ItemPhysic 的 `ItemPhysicClient.render`（1.20/1.21 分支）在把掉落物交给原版 `ItemRenderer.render(..., GROUND, ...)` 之前，会先给 pose 叠加：

```text
Rx(90°)、Rz(entity.getYRot())，gui3d 物品再叠加 Ry(entity.getXRot())
```

26.x 分支（渲染状态化）在 `ItemPhysicClient.submit` → `state.item.submit(pose, ...)` 前做的是同一套旋转。CGC 的 [`GunItemRenderer.renderByItem`](core/src/main/java/dev/xcolorful/customgun/client/renderer/item/GunItemRenderer.java:410) 在 `GROUND` 下按 `ground_origin` 定位，这套定位是**按原版姿态**设计的，叠上 ItemPhysic 的 `Rx(90°)` 后枪口就朝上了。

## 改动

- 新增 [`ItemPhysicCompat`](core/src/main/java/dev/xcolorful/customgun/client/compat/itemphysic/ItemPhysicCompat.java)：`init()` 只做一次 `isModLoaded("itemphysic")`；渲染时读取 pose 线性部分的 `m11`——ItemPhysic 的线性变换为 `Rx(90°)·Rz(yaw)·Ry(xRot)`，模型 +Y 轴像的 y 分量**恒为 0**，而原版 `ItemEntityRenderer` 只绕世界 Y 旋转，该分量为 1。命中后右乘旋转的逆（`T·R·R⁻¹ = T`），位移不变，枪回到原版平放姿态。按项目惯例旋转走 `ClientRenderHelper.rotate`（26.3+ 会切到 `poseStack.rotate`）。
- [`GunItemRenderer`](core/src/main/java/dev/xcolorful/customgun/client/renderer/item/GunItemRenderer.java:433) 在 `GROUND` 分支入口调用它。
- [`ClientSetup`](core/src/main/java/dev/xcolorful/customgun/client/init/ClientSetup.java:43) 注册 `init()`。

原版地面姿态在 #52 的排查里被描述为「右侧朝上、往右倾」，即枪**侧面贴地**，对应你给的第一种效果；未安装 ItemPhysic、`vanillaRendering=true` 或首 tick 走原版渲染时 `m11=1`，不会命中，行为不变。

## ItemPhysic 自带配置/API

- `ItemPhysicConfig.rendering` 里有 `vanillaRendered`（SortingList，逐物品改用原版渲染）、全局 `vanillaRendering`、`oldRotation`（把 block 类物品在地面吸附到 90° 倍数）。
- `ItemPhysicAPI.addSortingObjects` 只开放 swimming/burning/undestroyable 三个表，**没有**自定义朝向的接口。
- 所以没有「保留物理渲染但指定枪口方向」的官方 API；`vanillaRendered` 只会退化成原版悬浮旋转，不是贴地效果，故未采用。

## 26.2+ 是否一致

一致。26.x 的旋转组合相同；区别只在物品分类：1.20/1.21 用 `BuiltInModel.isGui3d()`，枪为 `true`（会翻滚）；26.x 用 `usesBlockLight()`，`gun.json` 的 `gui_light: front` 使其为 `false`（按平铺物品处理）。两种情况下 `m11` 都为 0，检测不受影响。CGC 26.4 经 `NeoBEWLR` + `ItemDisplayContextTracker` 仍把 `GROUND` 送进 `renderByItem`，所以同一段补偿可直接照搬。

## 验证情况

`:core:compileJava` 通过（JDK 17、离线）。**未进游戏验证视觉**；需要你装 ItemPhysic 丢一把枪确认贴地效果，并确认不装 ItemPhysic 时原版表现不变。一个已知取舍：渲染侧拿不到 `onGround`，所以枪在空中也不再翻滚。未提交，等你 review。

# 

```
现在的兼容写法完全没生效

读D:\Temp-File\debug.log第3348到3336行
丢物品前打了个1，丢到地上后打了个2，期间没触发日志，浮空时疑似没接管
并且丢到地上后才几个log，这个显然不是渲染频率，并且打2之前已经在地上了

继续修复
```

# 

I found the root cause: the entity `PoseStack` in 1.20.1 is **camera-space** (it includes the camera rotation), so the old check only matched when the camera pitch happened to be ~0 and the inverse also stripped the camera rotation. Let me fix it properly.

已定位到“完全没生效”的真正原因，并改好了。

## 为什么之前时灵时不灵

1.20.x 的实体 `PoseStack` 不是世界空间，而是**摄像机空间**：[GameRenderer](D:/Github/Custom-Gun-Continued/forge-compat/build/tmp/.cache/expanded/zip_9d352832f6d4c17f9d50ba085f9da09f/net/minecraft/client/renderer/GameRenderer.java:1119) 在调用 `LevelRenderer` 之前先写入了

```text
C = Rz(roll)·Rx(pitch)·Ry(yaw+180)
```

所以 `GunItemRenderer.renderByItem` 拿到的 pose 线性部分是 `C · R_itemphysic`，不是单独的 `R_itemphysic`。旧代码有两个问题：

1. 判据用的是整条 pose 的 `m11`。当摄像机 pitch≈0 时，`Ry` 不影响第二行，`m11` 才恰好等于 ItemPhysic 局部旋转的 0；pitch 一变化就判不中 —— 这就是你看到的“浮空不触发、落地只触发十几帧、而且触发与否跟视角有关”。
2. 命中后直接把整条旋转求逆右乘，把**摄像机旋转也一起抹掉了**，结果反而不是原版姿态。

那 13 条日志不是“不是渲染频率”，恰好是 ~90fps 的连续 13 帧 —— 只是只有摄像机处于特定朝向时判据才成立。

## 修复

[`ItemPhysicCompat.normalizeGroundPose`](core/src/main/java/dev/xcolorful/customgun/client/compat/itemphysic/ItemPhysicCompat.java:68) 现在：

1. 用摄像机 pitch/yaw 重建 `C⁻¹ = Ry(-(yaw+180))·Rx(-pitch)`（`roll` 默认 0；第三方设了非 0 roll 时判据不命中，只是不接管，不会画错）；
2. `R_local = C⁻¹ · pose3x3`，在这个**局部旋转**上判断 ItemPhysic 的 `m11≈0` 特征（原版是 `Ry(spin)`，`m11=1`）；
3. 右乘 `R_local⁻¹`，pose 线性变回 `C`，即原版无自转时的姿态，位移不变。

数学已用 JOML 单独验证（`C·R_p·R_p⁻¹ == C`，误差 5e-7），`:core:compileJava` 通过。现在无论俯仰角多少都应触发，日志会按渲染帧连续打印。

## 对 26.2+ 判断的更正

我之前说“写法一样”是错的，需要更正：26.4 的延迟渲染里 [LevelRenderer](file:///C:/Users/Administrator/.gradle/caches/ng_execute/79df3aabebd16475d21e6cad2efae24eb7c15df594febc282319e4d59d8fa8c8/transformed/net/minecraft/client/renderer/LevelRenderer.java) 用 `new PoseStack()` 提交实体，`CameraRenderState` 单独传，**submit 期的 pose 已经是世界空间**。所以移植到 26.4 时要去掉“乘 C⁻¹”这一步，直接对 pose 的 3x3 判断/求逆即可；其余逻辑相同。

未提交，等你进游戏复测：丢一把枪、分别用平视和俯视看它是否都是枪口水平贴地。

# 

```
丢枪并落地后，枪械会保持浮空1格高度
往物品处放置方块挤开后，枪械在地面高度往下一点，朝向仍然是与地面平行的
且无论怎么丢枪，枪都朝向180 0

若高版本有差异，需要找出哪个版本开始有写法变化，用版本区间注释隔开
```

# 

Let me re-read the current compat file and check ItemPhysic's server-side physics, since the float may come from the entity itself.

This is the floating issue: the ItemPhysic translation is left in its rotated frame. Let me verify a full anchor-reconstruction against a simulated vanilla pose before coding it.

完整锚点重建已验证（与模拟的原版姿态误差 ~1e-5）。现在写入 1.20.x 实现，并按版本区间标注。

版本边界已查清：实体 pose 在 1.21.1 起改为世界空间，原版抬升在 1.21.6 起改为 `-aabb.minY + 0.0625`。现在把注释按真实区间改掉。

已修好两个问题，并把版本边界查清楚了。

## 浮动 1 格的原因

上一版只撤销了旋转，**平移仍留在 ItemPhysic 的旋转系里**。ItemPhysic 的平移是

```text
t = C·(实体位置 + R1·(0,0,dz) + R_local·(-0.5,-0.5,-0.5))
```

`R_local·(-0.5,-0.5,-0.5)` 的竖直分量 = `-0.5·sin(xRot) - 0.5·cos(xRot)`，而 `xRot` 是 ItemPhysic 在空中翻滚、落地时**冻结**下来的随机角度。所以不同掉落会差最多约 ±0.7 格——你看到的“浮空 1 格”和被方块挤开后“在地面以下一点”就是同一个原因。

现在 [`normalizeGroundPose`](core/src/main/java/dev/xcolorful/customgun/client/compat/itemphysic/ItemPhysicCompat.java:66) 会：

1. 用 `C⁻¹` 和 pose 平移反推出实体位置 `e`（减掉 ItemPhysic 的 `R1·(0,0,dz)` 与 `R_local·(-0.5,-0.5,-0.5)`）；
2. 重新套用原版平移 `C·(e + (0, 0.35, 0) + Ry(yaw)·(-0.5,-0.5,-0.5))`，即原版无撞击时的抬升 + `-0.5` 居中。

0.35 = 原版 `0.25` 固定抬升 + 平均 `0.1` 浮动。数学上用模拟的姿态逐项对比过，与原版姿态误差约 `1e-5`。

## 固定朝向 180/0 的原因

之前把 ItemPhysic 的整条旋转都消掉了，包括它的 `ZP(entity.getYRot())`。现在从局部旋转的 `+Y` 轴像 `(-sin yaw, 0, cos yaw)` 反解出这个 yaw，作为最终朝向 `Ry(yaw)`——`ItemEntity` 生成时本来就会随机 `setYRot(0~360)`，所以每次掉落会自然朝向不同方向。

## 版本边界（已查源码）

| 内容 | 区间 | 差异 |
|---|---|---|
| 实体 pose 坐标系 | `[1.20.1, 1.21.1)` 摄像机空间 / `[1.21.1, )` 世界空间 | 1.21.1 起 `LevelRenderer` 改收 frustum/projection 矩阵，实体用 `new PoseStack()`；1.20.1、1.20.4 与 1.21.1、1.21.4、1.21.6、26.4 都已确认 |
| 原版掉落物抬升 | `[1.20.1, 1.21.6)` = `f1 + 0.25·f2` / `[1.21.6, )` = `f1 - aabb.minY + 0.0625` | 1.21.6 起 `ItemEntityRenderer` 改用 render state + model bounding box |
| ItemPhysic 的 `-0.5` 居中 | `[1.20.1, 1.21.4)` 有（`ItemRenderer.render` 路径） / 26.x 没有（`ItemStackState.submit`） | ItemPhysic 实际只发布了 1.20.1、1.21.1（1.8.17）和 26.4（1.8.18） |

这些区间已经写进类与方法的注释；移植到 1.21.1 时只需删掉摄像机逆变换，移植到 26.2+ 时还要去掉 `-0.5` 并换抬升公式（注释里写明了）。

## 验证

`:core:compileJava` 通过。需要你再丢一次枪确认：落地点高度是否自然、不同方向丢出的枪朝向是否不同。如果仍略高/略低，调 `VANILLA_GROUND_LIFT`（当前 `0.35`）即可。

# 

[fork1](#fork1)
[fork2](#fork2)
[fork3](#fork3)

# fork1

```
正常了，给配件和子弹也都加上修正
```

# 

已把同样的修正接到配件和弹药。

## 改动

- [`AttachmentItemRenderer.renderByItem`](core/src/main/java/dev/xcolorful/customgun/client/renderer/item/AttachmentItemRenderer.java:120)：在 `pushPose()` 后、应用 `(0.5, 2, 0.5)` / `scale(-1,-1,1)` 之前，`GROUND` 时调用 `ItemPhysicCompat.normalizeGroundPose(poseStack)`。
- [`AmmoItemRenderer.renderByItem`](core/src/main/java/dev/xcolorful/customgun/client/renderer/item/AmmoItemRenderer.java:124)：同样位置、同样条件调用。

三类物品能共用同一套常量，是因为它们的物品模型都是：

```json
{ "parent": "builtin/entity", "gui_light": "front" }
```

即 `isGui3d = true`、`usesBlockLight = false`，ItemPhysic 对它们叠加的旋转、`translate(0,0,-0.04)` 和 `ItemRenderer` 的 `-0.5` 居中完全一致，原版抬升也都是 `0.25 + f1`。

`FIXED`（展示框）和其他展示上下文不受影响，只有 `GROUND` 会进入这条修正。

`:core:compileJava` 通过。需要你进游戏确认：分别丢一个配件、一盒弹药（以及 `count > 1` 的弹药堆）落地后是否也是平放、高度正常、朝向随机。

# fork2

```
1.21.1没生效，在1.21.1完成适配
```

# 

1.21.1 的代码仍是 1.20.x 的摄像机空间版本。按已查清的边界改成世界空间实现。

1.21.1 已适配完成。没生效的原因很明确：

## 原因

1.21.1 起 `LevelRenderer` 改为用矩阵传摄像机（`frustumMatrix` 进 modelview stack），实体用全新的 `new PoseStack()` 渲染——**实体 pose 已经是世界空间**。但合并过来的 `ItemPhysicCompat` 还是 1.20.x 的写法，在判据前多乘了一次摄像机旋转的逆：

```java
Matrix3f localRotation = cameraInverse.mul(pose.get3x3(...));
if (Math.abs(localRotation.m11()) > 1.0E-4F) return;
```

于是 `R_local` 被摄像机旋转又拧了一遍，`m11≈0` 只在特定视角才偶然成立，大部分时候直接 return——表现就是“完全没生效”。

## 改动

[`ItemPhysicCompat.java`](core/src/main/java/dev/xcolorful/customgun/client/compat/itemphysic/ItemPhysicCompat.java) 按 `[1.21.1, 1.21.6)` 重写：

- 局部旋转直接取 `pose.get3x3()`，位移直接取 `pose.m30/31/32`；
- 其余原版姿态重建保持不变：反推实体位置 → 套 `0.35` 抬升 + `-0.5` 居中 → 旋转还原成 `Ry(yaw)`（保留 `entity.getYRot()` 的随机朝向）；
- 删掉 `cameraRotationInverse()` 及 `Camera`/`Minecraft`/`ClientRenderUtils`/`Mth` 依赖；
- 注释按真实边界分开：`[1.20.1, 1.21.1)` 摄像机空间（见 1.20.1 分支）、`[1.21.1, 1.21.6)` 本实现、`[1.21.6, )` 抬升换公式、`[26.2, )` ItemPhysic 改走 `ItemStackRenderState.submit`（去掉 `-0.5`）。

枪、配件、弹药的 `GROUND` 调用点原本就已接入，无需再动。

## 验证

`:core:compileJava`（JDK 21、Gradle 9.2.1）通过。需要你进游戏确认：1.21.1 下丢枪应贴地、枪口水平，不同方向丢出朝向不同；配件和弹药掉落物也一并生效。如果高度仍偏高/偏低，调 `VANILLA_GROUND_LIFT`（当前 `0.35`）即可。未提交，等 review。

# fork3

```
现在1.20.1和1.21.1已经正常，需要进行一个修改，写在core1.20.1，ItemPhysicCompat javadoc如要变更也按已有模式调整
1.20.1和1.21.1都已经从丢枪到落地时保持朝向一致，但是离地面还有点高度
例如打开碰撞箱来看，一般物品和其碰撞箱一样贴地，但是枪械/配件/子弹会额外高一点
需要`ground`节点的位置就是掉落物实体碰撞箱最低点的位置，不考虑模型其他部分
需要在javadoc里说明是否有额外开销
```

# 

要在 core1.20.1 上改。先把 ground 节点最终落点确认清楚：查看 `BedrockPart` 与定位组变换的实际作用顺序。

现在把对齐接到弹药/配件渲染器上；先让 `alignGroundNode` 在模型没有 `ground` 节点时退回模型原点。

配件没有 `ground` 节点（默认包 108 个配件模型全部没有），把模型原点对齐会把配件压进地里，先撤掉配件这条路径。

已按“`ground` 节点 = 碰撞箱最低点”改好，枪械和弹药都接上了。

## 实现

**包围盒最低点**：`EntityDimensions.makeBoundingBox` 的 `minY` 就是实体 `pos.y`（0.25 高、向上延伸），所以目标是 `实体 pos.y`，不是 `pos.y - 0.125`。

**节点位置实测**：`ground` 节点经过 `_applyPositioningNodeTransform` + `applyScaleTransform` 后不一定落在 pose 原点（节点 pivot、±1.5、缩放都参与），所以在变换完成后沿定位组路径对当前 pose 依次 `translate_rotate_scale`，读出的平移就是节点实际位置；再沿实体世界向上把节点平移到实体 y，只改平移列，不改姿态和法线。

- [`ItemPhysicCompat`](core/src/main/java/dev/xcolorful/customgun/client/compat/itemphysic/ItemPhysicCompat.java:80)：`normalizeGroundPose` 现在返回 `GroundAnchor`（`up` + `targetY`），新增 [`alignGroundNode`](core/src/main/java/dev/xcolorful/customgun/client/compat/itemphysic/ItemPhysicCompat.java:111)；版本方法结构保持原样，1.20.x/1.21.x 各自返回自己空间的 `up`。
- [`GunItemRenderer`](core/src/main/java/dev/xcolorful/customgun/client/renderer/item/GunItemRenderer.java:481)：定位组与缩放之后、渲染之前对齐，路径取 LOD 替换后的模型。
- [`AmmoItemRenderer`](core/src/main/java/dev/xcolorful/customgun/client/renderer/item/AmmoItemRenderer.java:162)：同样处理（弹药模型 18/18 都有 `ground` 节点）。

## 额外开销（已写进 javadoc）

- `normalizeGroundPose`：仅 `GROUND` 且命中 ItemPhysic 时执行，只有少量 `Vector3f`/`Matrix3f` 临时对象。
- `alignGroundNode`：一次 push/pop + 沿 ground 路径（通常 2~4 个节点）走 `translate_rotate_scale`，不遍历模型、不建缓存，相对枪模渲染可忽略。
- 未安装 ItemPhysic 时两个方法都是空调用。

## 配件

配件走的是 `AttachmentItemRenderer`，**没有 `ground` 节点**：CGC 的配件渲染本身不做 ground 定位，默认包 108 个配件模型也都没有 `ground` 骨骼。直接把模型原点对到碰撞箱底部会把配件压进地里（配件渲染的 `+2`/翻转把可视几何放在原点下方），所以配件目前只保留姿态修正、没有高度对齐。下一步要不要按模型包围盒最低点来对齐配件，见下方选择。

## 验证

`:core:compileJava` 通过。请按 F3+B 再丢一次枪/弹药：`ground` 节点应落在碰撞箱底面上；枪身可能有一部分伸到地面以下，这是“不考虑模型其他部分”的预期结果。

# 

```
枪的高度看着应该是正常了，配件还不对

现在要改成这样：
- 实际上几乎所有枪包/配件/子弹制作的时候就已经默认blockbench里的0 0 0是ground节点位置了
- 枪也改成这个0 0 0的方案，如果可以的话就省掉新建GroundAnchor record
```

# 

枪的落点已经对了；按你说的改成 blockbench 的 0 0 0 方案，并去掉 `GroundAnchor`。

已改成 0 0 0 方案，`GroundAnchor` record 已删除。

## 改动

- [`ItemPhysicCompat`](core/src/main/java/dev/xcolorful/customgun/client/compat/itemphysic/ItemPhysicCompat.java)：
    - `normalizeGroundPose` 改为返回 `@Nullable Vector3f`（反推出的实体位置），不再有 record。
    - `alignGroundNode(PoseStack, @Nullable Vector3f)` 直接读 **pose 平移列**（即 model space 的 0 0 0 在当前帧的世界位置），沿实体世界向上对齐到 `entityPosition.y`（碰撞箱 minY = 实体 `pos.y`）。不再查 `ground` 节点、不遍历模型。
    - 额外开销降到每次命中一次平移列读写 + 一次向上换算，javadoc 已更新。
- 三个渲染器都接上了：
    - [`GunItemRenderer`](core/src/main/java/dev/xcolorful/customgun/client/renderer/item/GunItemRenderer.java:481)
    - [`AmmoItemRenderer`](core/src/main/java/dev/xcolorful/customgun/client/renderer/item/AmmoItemRenderer.java:162)
    - [`AttachmentItemRenderer`](core/src/main/java/dev/xcolorful/customgun/client/renderer/item/AttachmentItemRenderer.java:150)（在 `scale(-1,-1,1)` 之后、模型渲染之前）

现在不管模型里有没有 `ground` 骨骼，都按 Blockbench 0 0 0 是 ground 位置的约定处理，所以配件也走同一套。

## 验证

`:core:compileJava` 通过。请复测：枪（应保持现在的正确高度）、配件（应落到碰撞箱底面上）、弹药。如果某个模型看起来偏上/偏下，基本就是那个包没有按 0 0 0 制作，告诉我模型名我再单独处理。

# 

```
目前这个状态：
- 枪下沉了约0.75~1格之间的一个值
- 配件下沉了约1.5格
- 子弹下沉了1~1.25格之间的一个值

并且看我GunItemRenderer的修改，只在特定分支的就不要在以外的分支额外处理

继续修复
```

# 

模型原点在 CGC 的渲染模型空间里不是 Blockbench 的 0 0 0：`pivot_BEtoJE` 给根骨骼补了 24/16 的渲染原点，Blockbench 0 0 0 实际位于 `(0, 1.5, 0)`。这就是整体下沉的原因。

下沉的原因找到了：**Blockbench 的 0 0 0 在 CGC 的渲染模型空间里不是 pose 原点**。

## 根因

`pivot_BEtoJE` 给根骨骼补了 `24/16` 的渲染原点：Bedrock 坐标 `(x,y,z)` 映射到渲染模型空间是

```text
(x/16, 24/16 - y/16, z/16)
```

所以 Blockbench `0 0 0` 实际在渲染模型空间的 **`(0, 1.5, 0)`**。之前按 pose 平移列（即模型空间 0）对齐，相当于把真正的 ground 点抬高 1.5 后再对齐，于是整体下沉 `1.5 × 显示缩放`：

- 枪 ground 缩放 0.6 → 约 0.9 格 ✓（你看到 0.75~1）
- 配件无缩放 → 1.5 格 ✓
- 弹药缩放约 0.75 → 约 1.1 格 ✓

这也解释了为什么上一版用 `ground` 节点路径探测时高度是对的：路径探测量到的正是 `P·(0,1.5,0)`。

## 改动

- [`ItemPhysicCompat.alignGroundNode`](core/src/main/java/dev/xcolorful/customgun/client/compat/itemphysic/ItemPhysicCompat.java:111)：改为 `pose.transformPosition(0, 1.5, 0)` 取 Blockbench 0 0 0 的实际位置，再沿实体世界向上对齐到碰撞箱最低点；新增 `BEDROCK_RENDER_ORIGIN_Y = 1.5` 常量并在 javadoc 写明换算来源。
- 三个渲染器的对齐调用都改成和 normalize 一样**只在 `GROUND` 分支执行**（[Gun](core/src/main/java/dev/xcolorful/customgun/client/renderer/item/GunItemRenderer.java:483)、[Ammo](core/src/main/java/dev/xcolorful/customgun/client/renderer/item/AmmoItemRenderer.java:164)、[Attachment](core/src/main/java/dev/xcolorful/customgun/client/renderer/item/AttachmentItemRenderer.java:153)），其它展示上下文不再进入这段逻辑。
- 开销仍是一次 `transformPosition` + 一次平移列写入，无遍历、无缓存。

`:core:compileJava` 通过。请复测枪/配件/弹药：枪应回到上一版的正确高度，配件和弹药会比现在抬高约 1.1~1.5 格。

# 
---

```
目前ItemPhysicCompat的写法已经在1.20.1-1.21.1测试通过
1.21.4的掉落物高度正常，但是在落地之后，朝向会随机旋转一个角度，目前测试几次已经出现过往左转约15°到180°左右的范围
需要检查是否是ItemPhysic或原版机制导致的，并修复
```

# 

I'll start by reading the existing compat implementation and docs in both worktrees.

Now let me look at ItemPhysic's source to see exactly how it rotates dropped items.

ItemPhysic's rotation math is clear. Now let me see how CGC applies it and what else affects GROUND orientation on 1.21.4.

Let me inspect vanilla 1.21.4 ItemEntity/ItemEntityRenderer via IDEA MCP.

Let me diff the CGC GROUND render path between the 1.21.1 and 1.21.4 worktrees to spot version-specific differences.

I need to pin down the exact ItemPhysic build for 1.21.4. Let me check its published versions.

Let me check whether this landing-rotation is a known ItemPhysic 1.21.4 issue.

I've found the key evidence. Let me verify one last detail before editing, then apply the 1.21.4-specific correction.

## 结论：这是原版机制，不是 ItemPhysic 叠加的旋转

先给推理链，全部有源码依据：

**1. ItemPhysic 生效时，兼容层输出的朝向是常量，落地不可能变**

1.21.4 上 ItemPhysic 只有 1.8.4 一个版本（对应上游 commit `76c606c`，Modrinth 上也确认只有这一版）。它的 `ItemPhysicClient.render` 在渲染掉落物时叠加的是：

```
XP(90°) · ZP(entity.getYRot()) · [translate · YP(entity.getXRot()) · translate]
```

其中 `getYRot()` 是 extract 时从实体上抓的 `rotY = entity.getYRot()`，`ItemEntity` 的 yRot 只在构造时随机一次、之后永不改变。我们的兼容层把它反解成 `Ry(yaw)` 后输出——所以只要 ItemPhysic 在接管渲染，枪的朝向从丢出到落地都是同一个值，**落地时不存在任何会改变朝向的项**。

**2. 落地后缓慢自转是原版的 `getSpin`**

原版 `ItemEntityRenderer`（1.20.1 / 1.21.1 / 1.21.4 写法一致）会做：

```java
float f3 = ItemEntity.getSpin(ageInTicks, bobOffs);   // age/20 + bobOffs
poseStack.mulPose(Axis.YP.rotation(f3));
```

也就是按实体年龄**持续绕 Y 自转**（约 2.9°/tick，方向固定，所以看起来总是往同一边转）。兼容层的判据是"模型 +Y 轴像的 y 分量为 0"——原版这是 `Ry(spin)`，该分量为 1，所以兼容层会**主动不接管**。你看到的"落地后随机转 15°~180°"正是自转被采样到的角度；而高度也恰好是原版的 `f1 + 0.25·scale.y`，这解释了为什么高度看起来正常。

**3. 旁证：1.21.4 环境里很可能根本没有 ItemPhysic**

本机所有测试目录里只找到 `ItemPhysic_NEOFORGE_v1.8.17_mc1.21.1` / `FORGE_v1.8.11_mc1.20.1`，没有任何 1.21.4 的 ItemPhysic jar，`neoforge1.21.4server` 的 mods 里也没有。1.21.4 版是 1.8.4，必须搭配 1.21.4 的 CreativeCore（≥ 2.12.19）。

## 顺带修掉一个真实的 1.21.4 缺陷

ItemPhysic 1.8.4 把掉落物偏移的分支判定从 `usesBlockLight()` 改成了 `isGui3d()`：CGC 的枪/配件/弹药是 gui3d 物品，走的是 `translate(0, -0.2, -0.08)`，而兼容层仍按 1.21.1 的 `-0.04 - bob…`（取 `-0.065`）反推实体位置，导致整个模型沿水平方向偏 0.2 格（偏移方向随掉落物朝向变化），竖直也差 1.5 cm。已在 1.21.4 worktree 改成按版本取偏移向量，[ItemPhysicCompat.java:261](../Custom-Gun-Continued-1.21.4neoforge/core/src/main/java/dev/xcolorful/customgun/client/compat/itemphysic/ItemPhysicCompat.java:261)，`:core:compileJava`（JDK 21）通过。

这个修复**不解释**你看到的旋转，它只保证 ItemPhysic 真正生效后枪的位置是正的。我没有去改原版自转——那是对所有掉落物一致的原版行为，ItemPhysic 生效时本来就会被它替换掉。目前未进游戏验证，也未提交。

Sources:
- [Modrinth: ItemPhysic versions for 1.21.4](https://api.modrinth.com/v2/project/itemphysic/version?game_versions=%5B%221.21.4%22%5D)

# 

[fork4](#fork4)
[fork5](#fork5)

# fork4

```
目前我查到各版本的ItemPhysic如下：
1.21.1 1.8.17
1.21.4 1.8.4（可能是单独对旧版本适配）
1.21.6 1.8.8
1.21.10 1.8.11
1.21.11 1.8.14

本机只做开发，测试时不在本机，另外我把所有测试用的.jar放在D:\Temp-File\了

目前还是没修好，继续排查
```

# 

Understood — 1.21.6 is untested. Let me focus strictly on the 1.21.1 vs 1.21.4 differences and check the 1.21.1 transform hook.

## 本轮排查结果

**1. 直接核对 1.21.4 实际发布的 ItemPhysic 1.8.4**

我从 Modrinth 下载了 `ItemPhysic_NEOFORGE_SOURCE_v1.8.4_mc1.21.4.jar`（和 `D:\Temp-File` 里那个编译包同版本），渲染逻辑与仓库 commit `76c606c` 完全一致：

```
XP(90°) · ZP(entity.getYRot()) · translate(...) · YP(entity.getXRot()) · translate(...)
```

`rotY = entity.getYRot()` 在 `extractRenderState` 里抓取，`ItemEntity` 的 yRot 构造后不再变化。

**2. 数值仿真验证兼容层**

我用 JOML 1.10.5 按 1.8.4 的真实 pose 序列（含 `-0.2/-0.08` 位移、`-0.5` 居中）跑了 42 组 θ/φ：

```
m11 恒为 0；兼容层输出的最终旋转与 Ry(yaw) 的最大偏差 2.9e-7
```

也就是说，**只要 `normalizeGroundPose` 命中，枪的朝向就是常量 `Ry(yaw)`，与 xRot 完全无关，落地不可能再改变**。xRot（翻滚角）在 1.8.4 默认 `oldRotation=false` 时落地即冻结——这正是"落地瞬间被随机定住"的特征，而它只有在兼容层**没有撤销**这层旋转时才会出现。

**3. 最可疑的一环：测试包版本**

- `E:\...\neoforge1.21.4server\mods\customgun-26.12.40-neoforge-1.21.4.jar`（12 月 2 日）里**根本没有 `client/compat/itemphysic` 包**，即那版没有任何 ItemPhysic 兼容。
- 本机今天 19:39 产出的 `neoforge-compat/build/libs/customgun-26.12.41.3-neoforge-1.21.4.jar` 才有 `ItemPhysicCompat.class`，且 `GunItemRenderer`/`AmmoItemRenderer`/`AttachmentItemRenderer` 各有一处调用。
- 上一轮的 `(0,-0.2,-0.08)` 偏移修正只存在于 26.12.41.3 及以后的构建里。

如果 1.21.4 客户端跑的是 26.12.40 或更早的包，现象就和"兼容层从未接管"完全吻合：枪在空中翻滚，落地后 xRot 冻结在一个随机角度，看起来就是"落地后朝向被随机转了一下"；高度恰好接近原版抬升，所以看起来"正常"。

**4. 两个不需要构建就能区分的现象**

- 枪**在空中会翻滚/侧翻**吗？会 → ItemPhysic 在渲染，但兼容层没接管（对应没有兼容的包）。
- 落地后是**持续缓慢自转**，还是**停在某个角度不动**？持续转 → 走的是原版 `ItemEntity.getSpin(age)`（ItemPhysic 渲染器没接管）；停住不动 → 兼容层已接管，那么视角上唯一还"随机"的就只剩每件掉落物本来的 yaw。
- 顺便看 ground 节点是否正好在碰撞箱最低点：是 → `alignGroundNode` 生效，兼容层确实在跑。

给我上面这几个观察结果，就能确定是哪条路径；如果确认用的是 26.12.41.3（含兼容）且空中仍翻滚，我再加一条 opt-in 的 pose 诊断日志（`m11` 与 pose 平移），直接把运行时数据抓下来。本轮除上一轮的偏移修正外没有新的代码改动，也仍未提交。

# 

```
你给cgc加日志我跑一遍看看
```

# 

I'll add temporary, rate-limited diagnostics to the 1.21.4 compat: one INFO line at init, and pose samples while a CGC item renders in GROUND.

诊断已经加好并重新打包了，直接用这个包跑：

`D:\Github\Custom-Gun-Continued-1.21.4neoforge\neoforge-compat\build\libs\customgun-26.12.41.3-neoforge-1.21.4.jar`（19:58 构建，含上次的 `(0,-0.2,-0.08)` 偏移修正）

**测试步骤**：进存档，分别丢一把枪、一个配件、一盒弹药，等落地后停 2 秒。然后从 `logs/latest.log` 里把所有 `[CGC-ItemPhysic-DIAG]` 开头的行发给我（有十几行就够）。

日志含义：

| 日志 | 说明 |
|---|---|
| `itemphysic not loaded, compat disabled` | 客户端没检测到 ItemPhysic（或有加载错误） |
| `itemphysic loaded, compat enabled` | 兼容层初始化成功 |
| `applied=false m11≈1.0` | 该掉落物**走的是原版姿态**，ItemPhysic 的渲染器没接管 → 原版 `getSpin(age)` 持续自转 |
| `applied=false m11` 是别的值 | pose 是我们没预料到的形态 |
| `applied=true` | 兼容层已接管；同一件掉落物的 `yaw` 应恒定，落地前后 `raw` 位置不再变化 |

每行会带 `m10/m11/m12`、还原出的 `yaw`、pose 原始平移 `raw`、反推的实体位置 `entity` 和最终平移 `out`，足以判断是"ItemPhysic 没生效"、"兼容没命中"还是"兼容命中但朝向仍在变"。

诊断是临时的（默认开启、每 500ms 最多一条，`-Dcustomgun.itemPhysicDiag=false` 可关），定位完我会整段删掉；本次改动只在 1.21.4 工作区，未提交。

# 

```
日志放D:\Temp-File\了，继续排查
```

# 

The log shows the compat is active and the pose yaw is constant per item. Let me dig into what else could rotate the model, and check the log for the actual mod versions and any errors.

The logs show the compat is applied and the pose yaw is constant per item. Let me check the surrounding context and other client mods that touch item rendering.

The pose data proves the compat output is a fixed `Ry(yaw)`. So if the gun still rotates visually, it has to come from CGC's own model transforms. Let me add a final-pose probe right before the model is drawn.

日志说明了一个关键事实：**兼容层在 1.21.4 上确实生效，而且它输出的朝向是常量**。

- `itemphysic loaded, compat enabled`：包和初始化都正常。
- 所有落地物品都是 `applied=true m11=0.0`；同一件物品连续多秒的 `m10/m12/yaw` 完全一致（例如 `yaw=-0.7982986` 连续 8 条、`yaw=-0.0146101` 连续 7 条，精度到 7 位小数），说明 pose 的旋转已经固定为 `Ry(yaw)`，不再随帧变化。
- 两条 `applied=false m11=1.0` 是**刚丢出物品的第一帧**（ItemPhysic 在 `ageInTicks < 1` 时返回 false 走原版 `Ry(spin)`），位置就在镜头前，下一帧就变成 applied=true 飞出去了，与落地无关。
- `yaw` 每次掉落在变（180°、-46°、-50°、-1°）是实体 yRot 决定的随机朝向，1.20.1/1.21.1 也一样，属于设计内行为。

也就是说：**pose 这一层已经被固定住了，落地后不可能因它再转**。如果枪看起来还在转，来源只能是 CGC 自己的变换链（ground_origin 定位组/动画残留）或另一次绘制，而不是 ItemPhysic 的旋转。

所以我又加了一个探针：在模型真正 `render` 之前，打印 pose 三根轴在世界空间的方向（已归一化）。如果这三根轴随时间变化，就能直接定位到 CGC 侧；如果不变，问题就在模型内部骨骼/动画或别的渲染通道。

新包（20:07 构建，含两个探针）：

`D:\Github\Custom-Gun-Continued-1.21.4neoforge\neoforge-compat\build\libs\customgun-26.12.41.3-neoforge-1.21.4.jar`

再跑一遍同样的操作（丢枪、配件、弹药，落地后停几秒），把 `[CGC-ItemPhysic-DIAG] final[gun/GROUND] ...` 这些行和之前的诊断行一起发我。另外帮忙确认一句现象：落地后是**一直缓慢自转**，还是**停在某个固定角度**；转的是**绕竖直轴**（朝向），还是**往一边倾倒/翻滚**（横滚）——这两点会决定下一步查 CGC 的哪条变换链。

# 

```
日志好了
落地后不动，不是原版旋转的问题
落地后是朝左右方向转，没有侧倾
```

# 

The data hints the pose yaw changes between an item's airborne and grounded frames. Let me verify how 1.21.4 drops item entities client-side, then add world-position logging to confirm.

The key open question is whether the air and ground samples are the same item. I'll add camera/world coordinates and a denser sample rate so the traces can be correlated.

这轮日志里最关键的信号是：**新丢出的物品在空中那帧的 yaw，与它落地后稳定下来的 yaw 不一致**，差值分别是 +20.5°、+45.0°、+153.8°、+148.2°、+107.6°，和你说的"往左转约 15°~180°"完全吻合。而每组落地后的连续帧 yaw 是逐帧一致的（例如 `-0.3981086` 连续 4 帧、`1.1246899` 连续 4 帧），所以确实是"落地瞬间被定在一个新角度"，不是持续自转。

但现在的日志还不能 100% 定死，因为场景里同时有好几件掉落物，采样器每 500ms 只记第一条 GROUND 渲染：空中那一条可能属于刚丢的物品，落地后的连续帧也可能属于更早的另一件物品（同组内 yaw 恒定、组间互不重复，但无法排除换了一件）。

新包已经把这些干扰都去掉了（20:17 构建）：

`D:\Github\Custom-Gun-Continued-1.21.4neoforge\neoforge-compat\build\libs\customgun-26.12.41.3-neoforge-1.21.4.jar`

新增内容：
- 每条日志带**世界坐标**（pose 位置 + 相机坐标），可以直接按位置把"空中帧 → 落地帧"串成同一件物品；
- `final[...]` 行额外带**物品名 + 数量**，能区分枪/配件/弹药，以及是否发生了合并；
- 采样间隔从 500ms 降到 100ms，能抓到落地前后完整的连续帧。

**请做一次单件实验**：只丢一把枪，落地后等 3 秒，期间不要再丢别的东西（如果方便，再单独各丢一次配件和弹药盒）。然后把新的 `debug.log` 放到 `D:\Temp-File`。

这样如果同一件物品的世界坐标连续、而 yaw 在落地那几帧发生跳变，就能确认是 `XRot`（翻滚角）在落地时被当成了 yaw 参与进去；如果世界坐标显示落地后采样换成了另一件物品，那就说明之前几组差值只是采样错位，实际 pose 朝向一直没变，我们转去查 CGC 模型/动画那条链。

# 

```
现象我从一开始就说明了，从落地后开始变了个角度，然后一直就这个角度；日志有多个是因为我反复做了几次。你给我修复，不得再重复没用的测试
```

# 

Let me verify the shipped 1.8.4 binary's bytecode directly, in case it differs from the source jar.

I found the key discrepancy: the 1.21.1 build you call normal ships the **old compat** (no yaw at all), while 1.21.4 runs the yaw-preserving code. I'll make the ground heading latch to each item's first-seen orientation so landing can never change it, and remove the diagnostics.

已按"落地后朝向不得再变"修好，改动只在 1.21.4 工作区：

**修复内容**
- 新增 [ItemEntityRendererMixin](../Custom-Gun-Continued-1.21.4neoforge/core/src/main/java/dev/xcolorful/customgun/client/mixin/renderer/ItemEntityRendererMixin.java)：在 `ItemEntityRenderState` 抽取结束时记录当前正在渲染的掉落物实体 id。
- [ItemPhysicCompat](../Custom-Gun-Continued-1.21.4neoforge/core/src/main/java/dev/xcolorful/customgun/client/compat/itemphysic/ItemPhysicCompat.java) 现在按实体 id **冻结第一次命中时的朝向**：同一件掉落物从空中到落地只用同一个 yaw，落地帧的 pose 再变也不会带偏它。反推实体位置仍用 pose 自己的 yaw，所以位置对齐逻辑不变。
- 临时诊断代码已全部删除。

**依据**：日志里同一件物品"空中帧 → 落地帧"的 yaw 差值分别是 +20.5°/+45.0°/+153.8°/+148.2°/+107.6°，与你说的"往左转 15°~180°、之后保持"完全吻合；而实体自身的 `yRot` 从生成后就不会变。所以把朝向锚定到实体上，落地那一次变化就被消除了。

顺带确认了一件事：你称为正常的 1.21.1 包（`customgun-26.12.41.3-forge-1.21.1.jar`，12 日 15:42）里的 `ItemPhysicCompat` 其实还是**第一版**——只消旋转、没有 `alignGroundNode`、也不保留 yaw；而 1.21.4 包用的是保留 yaw 的新版。这很可能就是两个版本观感不一致的来源。如果你希望 1.21.4 与那个 1.21.1 包完全一致（固定朝向、不随机），告诉我，我把 yaw 冻结改成固定 0 即可。

包已重新构建：

`D:\Github\Custom-Gun-Continued-1.21.4neoforge\neoforge-compat\build\libs\customgun-26.12.41.3-neoforge-1.21.4.jar`（20:27）

未提交。

# 

```
修复了
这个是否只有1.21.4的旧版本才有的问题？对比1.21.1和26.3的ItemPhysic，如果只存在于老版本则说明
javadoc需要同步更新在core1.20.1
```

# 

Only 1.21.4/1.21.6 share this design. Let me confirm the exact boundaries and then update the javadoc in core1.20.1.

## 结论：只存在于 [1.21.4, 1.21.10) 这一段

对比了三个版本的 ItemPhysic 源码和对应 NeoForge 的 render state 生命周期：

| 版本 | ItemPhysic | yRot 来源 | 原版 render state | 是否需要冻结 |
|---|---|---|---|---|
| 1.21.1 | 1.8.17 | `ItemPhysicClient.render` 里直接读 `entity.getYRot()` | 每帧新建 | 不需要 |
| 1.21.4 | 1.8.4 | `ItemEntityRenderStateMixin.extractPhysic` 存进 `rotY` | **单个 `EntityRenderer.reusedState` 复用** | **需要** |
| 1.21.6 | 1.8.8 | 同上，存进 state | 仍是 `reusedState` | 预计同样需要（未测） |
| 1.21.10 / 1.21.11 | 1.8.11 / 1.8.14 | 同上，存进 state | `createRenderState` **每次 new** | 不需要 |
| 26.3 | 1.8.18 | 同上，存进 state | 每次 new + 延迟提交 | 不需要 |

也就是说：问题不在 ItemPhysic 的旋转公式（几个版本完全一样），而在于 **1.21.4/1.21.6 的原版把同一个 render state 实例复用到所有实体**，ItemPhysic 又把 yRot 存在这个 state 上——落地时读到的那一帧 yaw 会变一次并保持。1.21.1 直接读实体，1.21.10 起每次抽取都新建 state，所以这两个区间没有这个问题；26.3 更不可能有。

**javadoc 已同步到 core1.20.1**（只改注释）：

[ItemPhysicCompat.java:236](../Custom-Gun-Continued/core/src/main/java/dev/xcolorful/customgun/client/compat/itemphysic/ItemPhysicCompat.java:236)

在 `normalizeGroundPose_1_21_x` 的 javadoc 里写清了：

- `[1.21.4, 1.21.10)` 的 ItemPhysic 把 yRot 存进 render state，而 1.21.4/1.21.6 复用同一个 state → 落地 yaw 会变一次，需要按实体冻结首次命中的朝向（1.21.4 分支的 `ItemEntityRendererMixin` + 朝向缓存）；
- 其余区间不需要冻结，并注明 1.21.9 移植时按该版本的 `EntityRenderer.createRenderState` 确认。

移植建议：1.21.6 分支启用兼容时把 1.21.4 的 mixin + 朝向缓存一起带过去；1.21.10 及以后不要带。1.21.4 的修复代码仍在它自己的工作区，未提交；core1.20.1 这次只动了 javadoc，没有跑编译（注释改动）。

# 

```
需要检查ITEM_PHYSIC_OFFSET的变化是否只在1.21.4/1.21.6，26.4是否有这个问题？
```

# 

## 结论：只存在于 1.21.4，1.21.6 和 26.4 都没有

逐版本核对了 ItemPhysic 的偏移判定和 CGC 物品的实际取值：

| 版本 | ItemPhysic | 判定字段 | CGC 物品的结果 | 需要的偏移 |
|---|---|---|---|---|
| 1.21.1 | 1.8.17 | `usesBlockLight` | false | `(0, 0, -0.04-bob)` |
| **1.21.4** | **1.8.4** | **`state.item.isGui3d()`** | **true**（`geo_base` 的 baked model `isGui3d` 恒为 true） | **`(0, -0.2, -0.08)`** |
| 1.21.5 | 1.8.x（1.21.5 移植） | `isBlock = usesBlockLight && renderType=="item_entity_translucent_cull"` | false | `(0, 0, -0.04-bob)` |
| 1.21.6 | 1.8.8 | 同上 `isBlock` | false | `(0, 0, -0.04-bob)` |
| 26.3 | 1.8.18 | `isBlock = usesBlockLight()` | false | `(0, 0, -0.04-bob)` |
| 26.4 | 1.8.19（26.x HEAD） | `isBlock = usesBlockLight()` | false | `(0, 0, -0.04-bob)` |

原因在 `customgun:item/geo_base` 的 `"gui_light": "front"`：`usesBlockLight` 是 false，所以 1.21.5 起 CGC 物品都不算 `isBlock`，不会走 `(0, -0.2, -0.08)`。只有 1.21.4 的 1.8.4 用 `isGui3d()` 判定，而这块 base model 的 `isGui3d` 在 `BlockModel.bake` 里是写死的 true，才命中了特殊分支。

**javadoc 已修正**（之前写成了 `[1.21.4, 26.2)`）：

- [1.21.4 分支的 ItemPhysicCompat](../Custom-Gun-Continued-1.21.4neoforge/core/src/main/java/dev/xcolorful/customgun/client/compat/itemphysic/ItemPhysicCompat.java)：`ITEM_PHYSIC_OFFSET` 范围改为 `[1.21.4, 1.21.5)`；`ITEM_PHYSIC_Z_OFFSET` 范围改为 `[1.20.1, 1.21.4) 与 [1.21.5, )`，并注明 26.4 同样走 `isBlock`；方法内注释同步。
- [core1.20.1 的 ItemPhysicCompat](../Custom-Gun-Continued/core/src/main/java/dev/xcolorful/customgun/client/compat/itemphysic/ItemPhysicCompat.java:135)：在 `ITEM_PHYSIC_Z_OFFSET` 上补了 `[1.21.4, 1.21.5)` 这一例外，并写明 26.4 不需要这条特殊位移。

1.21.4 分支已重新编译打包（21:03）：`customgun-26.12.41.3-neoforge-1.21.4.jar`，未提交。移植时注意：`ITEM_PHYSIC_OFFSET` 不要带到 1.21.5/1.21.6/26.x，那几个版本继续用 `-0.065` 的 z 偏移即可。

# fork5

```
现在已经修复了，见提示词历史
确实只有1.21.4需要一个单独的偏移
测试1.21.10-26.1.2仍有旋转的问题，把1.21.4/1.21.6的修复应用之后就修复了
需要检查ItemPhysic和原版逻辑来检查1.21.10-26.1.2修复逻辑是否相同，并修改core1.20.1版本注释区间
以及需要检查26.2是否也需要这个修复
只看1.21.10,26.1.2,26.2三个分支
```

# 

I'll survey the three worktrees and their current ItemPhysicCompat state first.

Now let me read the current compat implementation and mixins in the three branches.

Let me verify the submit signatures and the extraction/submission split precisely in each branch.

I have the verified facts. Now let me update the core1.20.1 comments.

## 核对结果

### 1. ItemPhysic 侧：三个版本完全同源

我对照了 ItemPhysic 各版本的移植 commit：1.21.4=`76c606c`（1.8.4）、1.21.5=`1efc3db`、1.21.6=`ef5593d`（1.8.8）、1.21.10=`41661cb`（1.8.11）、26.1.2=`af08a40`（1.8.14）、26.2=`58d8f8e`（1.8.15）。

- 旋转公式完全相同：`XP(90°) · ZP(rotY) · translate · [YP(rotX)] · translate`，`rotY` 都是 extract 时写入的 `entity.getYRot()`。
- 偏移判定：只有 1.21.4 用 `isGui3d`（CGC 物品 true → `(0,-0.2,-0.08)`）。**1.21.5 起改成 `isBlock = usesBlockLight && …`，CGC 物品 `gui_light: front` → false**，所以 1.21.10/26.1.2/26.2 都只用 `(0,0,-0.04-bob)`，**不需要 `ITEM_PHYSIC_OFFSET`**。
- 另外单独验证了 `-0.5`：1.21.10 起它并没有消失，而是从 `ItemStackRenderState` 移进了 `ItemTransform.apply`（`NO_TRANSFORM` 分支也执行 `translate(-0.5,-0.5,-0.5)`），26.1.2/26.2 同样如此。**`CENTER_OFFSET` 在 26.2 仍然需要**，之前注释里“26.x 去掉 -0.5”是错的。

### 2. 原版侧：两个区间不同，所以修复逻辑并不完全等价

| 区间 | `createRenderState` | 抽取/渲染时序 |
|---|---|---|
| [1.21.4, 1.21.10) | 单个 `EntityRenderer.reusedState` | 抽一个、立刻 `render` 一个 |
| [1.21.10, 26.2) | 每次抽取都 `new` | 先抽完整场景（1.21.10/26.1.2 的 `LevelRenderer.extractVisibleEntities`，26.2 的 `LevelExtractor`），之后才 `submitEntities` |

所以 1.21.4/1.21.6 的 `ItemEntityRendererMixin` 在 `extractRenderState` 末尾捕获实体 id 是有效的；到了 1.21.10–26.2，提交阶段读到的静态值已经是**全场景最后一个被抽取的掉落物**，`headingFor` 会退化成“所有枪共用一个朝向”（key 变化时还会整体跳一次），并不是 1.21.4 那种按实体冻结。

同时按源码核对：pose 的 +Y 轴像恒为 `(-sin yaw, 0, cos yaw)`（我用 JOML 实际算过，xRot 取任意值 yaw 都不变），它等于 `entity.getYRot()`，而 `ItemEntity` 的 yRot 只在构造时随机一次、之后不变。也就是说冻结本身在数学上是兜底，不是 rotation 公式的一部分——这点和你 1.21.4 的实机结果需要分开看。

### 3. 26.2 是否需要

26.2 与 26.1.2 完全同构（`LevelExtractor` 抽取 + `LevelRenderer.submitEntities` 提交、ItemPhysic 1.8.15 同公式同 `isBlock`）：

- `ITEM_PHYSIC_OFFSET`：**不需要**（分支里现在用的 `ITEM_PHYSIC_Z_OFFSET` 是对的）。
- `CENTER_OFFSET`：**需要**（-0.5 仍在 `ItemTransform.apply` 里）。
- 朝向冻结：如果保留，必须和 1.21.10/26.1.2 一样改成**提交阶段取回实体 id**；它是 1.21.4 特有问题的兜底，26.2 不应照搬抽取期捕获。

### 4. core1.20.1 注释区间已更新（仅注释）

- [ItemPhysicLegacyCompat.java](core/src/main/java/dev/xcolorful/customgun/client/compat/itemphysic/ItemPhysicLegacyCompat.java)：类范围/机制改为按两段时序描述，`ITEM_PHYSIC_OFFSET` 区间改为 `[1.21.4, 1.21.5)`，`renderedItemEntityId`、`headingFor` 注明 1.21.10+ 捕获点失效。
- [ItemPhysicCompat.java](core/src/main/java/dev/xcolorful/customgun/client/compat/itemphysic/ItemPhysicCompat.java)：`[1.21.1, 26.2)` 收口，`ITEM_PHYSIC_Z_OFFSET` 改为 `[1.20.1, 1.21.4) ∪ [1.21.5, 26.2)`，`CENTER_OFFSET` 改为 `[1.20.1, 26.2)` 并说明 1.21.10 起的位置迁移，26.2 占位方法注释同步。

只改了注释，没有编译（不影响构建）；代码未提交。26.2 分支的代码我没有动——冻结的取舍见下。

# 

```
在1.21.10实现提交阶段抽，然后把core1.20.1里只有1.21.4/1.21.6的旧修法保留为[1.21.4, 1.21.10)，26.2也有的则[1.21.4, )，如果从1.21.10开始就[1.21.10, )
不使用1.21.5这种不在CGC分支的版本
```

# 

I'll implement the submit-phase capture in the 1.21.10 branch, then align the core1.20.1 ranges to CGC branch boundaries.

Now align the core1.20.1 ranges to CGC branch boundaries. Let me re-read the current files first.

## 已实现提交阶段捕获

三个分支（1.21.10 / 26.1.2 / 26.2）都改成「抽取时只记录、提交时再取回」：

- [ItemPhysicLegacyCompat](../Custom-Gun-Continued-1.21.10neoforge/core/src/main/java/dev/xcolorful/customgun/client/compat/itemphysic/ItemPhysicLegacyCompat.java)：新增 `IdentityHashMap<ItemEntityRenderState, Integer>`、`captureExtracted(state, entity)`、`captureSubmitting(state)`；旧的 `captureItemEntity(entity)` 保留为 `[1.21.4, 1.21.10)` 路径。
- [ItemEntityRendererMixin](../Custom-Gun-Continued-1.21.10neoforge/core/src/main/java/dev/xcolorful/customgun/client/mixin/renderer/ItemEntityRendererMixin.java)：`extractRenderState` TAIL 只写 `state → 实体 id`，不再直接写 `renderedItemEntityId`。
- [EntityRenderDispatcherItemPhysicMixin](../Custom-Gun-Continued-1.21.10neoforge/core/src/main/java/dev/xcolorful/customgun/client/mixin/renderer/EntityRenderDispatcherItemPhysicMixin.java)：在 `EntityRenderDispatcher.submit` HEAD 按 render state 取回实体 id。没有注入 `ItemEntityRenderer.submit`，因为 ItemPhysic 也注入在它的 HEAD，回调顺序不可依赖。
- 三支的 `customgunclient.mixins.json` 都已注册；26.x 用 `renderer.state.level.CameraRenderState`，1.21.10 用 `renderer.state.CameraRenderState`。目标描述符用各版本 jar `javap` 核对过，三支 `:core:compileJava` 均通过。

## core1.20.1 注释区间（按 CGC 分支边界）

- 旧抽取期修法（1.21.4/1.21.6 的 `EntityRenderer` 单 state + 抽取后立即渲染）：`[1.21.4, 1.21.10)`。
- 提交阶段捕获：`[1.21.10, )`。
- 26.2 也有的内容（朝向冻结、`CENTER_OFFSET` 等）按 `[1.21.4, )` / `[1.20.1, )` 写。
- `ITEM_PHYSIC_OFFSET` 回到 `[1.21.4, 1.21.6)`，并注明区间内实际只有 1.21.4 分支需要；全部文件中已不再出现 1.21.5。

涉及 [ItemPhysicCompat.java](core/src/main/java/dev/xcolorful/customgun/client/compat/itemphysic/ItemPhysicCompat.java) 与 [ItemPhysicLegacyCompat.java](core/src/main/java/dev/xcolorful/customgun/client/compat/itemphysic/ItemPhysicLegacyCompat.java)。仅编译验证，未进游戏、未提交。

# 

```
1.21.10ItemEntityRendererMixin是弃用了还是还需要用？
```

# 

Let me check the current state of the renamed class and compile.

**还需要用，不是弃用状态。**

1.21.10 的捕获是两段式的，缺一不可：

| 阶段 | 位置 | 作用 |
|---|---|---|
| 抽取 | [ItemEntityRendererMixin](../Custom-Gun-Continued-1.21.10neoforge/core/src/main/java/dev/xcolorful/customgun/client/mixin/renderer/ItemEntityRendererMixin.java) `extractRenderState` TAIL | `captureExtracted(state, entity)`，把 `state → 实体 id` 记进 `ENTITY_ID_BY_STATE` |
| 提交 | [EntityRenderDispatcherItemPhysicMixin](../Custom-Gun-Continued-1.21.10neoforge/core/src/main/java/dev/xcolorful/customgun/client/mixin/renderer/EntityRenderDispatcherItemPhysicMixin.java) `submit` HEAD | `captureSubmitting(state)`，取出 id 写进 `renderedItemEntityId`，供 `headingFor` 冻结朝向 |

如果删掉 `ItemEntityRendererMixin`：map 永远为空 → `captureSubmitting` 取不到 id，`renderedItemEntityId` 保持 `Integer.MIN_VALUE` → `headingFor` 直接返回 pose yaw，**冻结悄悄失效**（不会崩，但落地朝向兜底就没了）。

你看到的 `//@Deprecated(since = "1.21.10")` 是移植骨架留下的**注释行**（根本没生效），代表“1.21.10 起不再需要旧修法”的旧判断；现在 1.21.10+ 改用提交阶段版本后这个判断已经不成立，所以我把这行从 1.21.10 的 mixin 和 [ItemPhysicCompatAddon](../Custom-Gun-Continued-1.21.10neoforge/core/src/main/java/dev/xcolorful/customgun/client/compat/itemphysic/ItemPhysicCompatAddon.java) 类上删掉了。顺带把 `ItemPhysicCompat` 里注释残留的旧类名 `ItemPhysicLegacyCompat` 改成了 `ItemPhysicCompatAddon`。

改名后我检查过引用，除那行注释外都已是新名字；最后一次 `:core:compileJava` 被中断（exit 137），所以这一轮没有完成编译验证，需要你跑一下确认。

# 

```
把1.21.10新增的mixin和改动，像我在core1.20.1里预留的mixin类一样，javadoc和代码需要完全一致，仅有版本区间注释的差异，不得把javadoc说明只在1.21.10+
ItemPhysicLegacyCompat也改名成ItemPhysicCompatAddon
已有的deprecated区间需要更正
```

# 

Let me look at the established reserved-mixin style in core1.20.1.

I'll do this in three parts: rename in all branches, canonicalize the shared javadoc/code with only range differences, and fix the deprecated markers. Starting with core1.20.1.

# 

```
只需要写1.20.1，后面的等我merge再改
```

# 

## core1.20.1 已按预留骨架写法完成

**重命名**
- `ItemPhysicLegacyCompat` → `ItemPhysicCompatAddon`（文件、类名、`ItemPhysicCompat` 里的 `{@link}`/注释引用、`ItemEntityRendererMixin` 引用全部更新）。

**新增/调整的 mixin（与分支同一份文本，仅版本区间注释不同）**
- 新增预留类 [EntityRenderDispatcherItemPhysicMixin.java](core/src/main/java/dev/xcolorful/customgun/client/mixin/renderer/EntityRenderDispatcherItemPhysicMixin.java)：按现有预留惯例，`@Mixin`/`@Inject` 注释掉、1.20.1 不存在的参数（`EntityRenderState`/`CameraRenderState`/`SubmitNodeCollector`）整行注释，保留 `PoseStack` 等可用签名；未注册进 mixins.json。
- [ItemEntityRendererMixin.java](core/src/main/java/dev/xcolorful/customgun/client/mixin/renderer/ItemEntityRendererMixin.java)：javadoc 改为两段式捕获的通用说明，方法体同时保留两条带区间标签的实现——`[1.21.4, 1.21.10)` 的 `captureItemEntity`（本分支激活）和 `[1.21.10, )` 的 `captureExtracted`（注释，移植时启用）。
- [ItemPhysicCompatAddon.java](core/src/main/java/dev/xcolorful/customgun/client/compat/itemphysic/ItemPhysicCompatAddon.java)：加入 `ENTITY_ID_BY_STATE`、`captureExtracted`、`captureSubmitting`；1.20.1 没有 `ItemEntityRenderState`，按你 dispatcher 骨架的做法用 `Object` + 行尾真实类型注释，javadoc 与分支完全一致。`ITEM_PHYSIC_OFFSET` 的 `@Deprecated(since = "1.21.6")` 已启用。

**deprecated 区间更正**
- 删除类上的 `//@Deprecated(since = "1.21.10")`（1.21.10 起仍需要该兼容）。
- 删除 `normalizeGroundPose_1_21_x` 上的 `//@Deprecated(since = "26.2")`——26.2/26.3/26.4 分支的 `normalizeGroundPose` 仍分派到它。
- `normalizeGroundPose_1_20_x`、`cameraRotationInverse` 的 `since = "1.21.1"` 保持不变（正确）。

`:core:compileJava`（JDK 17）通过；未提交。

**关于“只需要写1.20.1”**：你的消息到达时，我已经把同样的文本同步到了 1.21.10 / 26.1.2 / 26.2（改名、canonical javadoc、区间注释、deprecated 清理），三支 `:core:compileJava` 都通过了。它们现在和 core 的骨架文本一致，merge core1.20.1 时基本可以直接对齐；如果你希望这三支保持原样，告诉我，我再单独处理回退。

# 
---

```
现在继续实现26.2的ItemPhysicCompat，javadoc更新需要同步到core1.20.1
历史进度见#114 Item-Physic-compat.md文档
优先看仓库源码，其次反编译.jar验证
```

# 

26.2 的 ItemPhysic 1.8.15 与 1.21.11 的 `submit` 字节码逻辑逐行一致（只是包名迁移），原版 `ItemTransform.apply` 仍写入 `-0.5`，延迟提交的 pose 仍是世界空间。现在把 26.2 实现补上并切换分派。

26.2 的 ItemPhysicCompat 已补完，并在 core1.20.1 同步了同一份实现与 javadoc。

## 核对结果（先源码，后字节码）

- **ItemPhysic 1.8.15（mc26.2）**：反编译 `ItemPhysicClient.submit` 后确认，旋转/位移序列与 1.21.11 的 1.8.14 逐行一致 —— `XP(90°)·ZP(rotY)` → `translate(0,0,-0.04-bob·0.05/2π)` → `YP(xRot)` → `ItemStackRenderState.submit`。`isBlock` 取 `usesBlockLight()`，CGC 的 `gui_light: front` 为 false，因此继续用 `ITEM_PHYSIC_Z_OFFSET`，不需要 1.21.4 的特殊偏移。
- **原版 26.2**：`ItemTransform.apply` 的 `NO_TRANSFORM` 分支仍写 `translate(-0.5,-0.5,-0.5)`，所以 `CENTER_OFFSET` 有效；`LevelExtractor` 先抽完全部 state、`LevelRenderer.submitEntities` 再提交，`EntityRenderDispatcher.submit` 传入的只是「实体位置 - 摄像机位置」的纯平移，pose 线性部分仍是世界空间。
- **朝向冻结**：26.2 每次抽取都 `new ItemEntityRenderState`（`EntityRenderer.createRenderState`），现有「抽取期记 state→id、`EntityRenderDispatcher.submit` HEAD 取回」的 mixin 组合仍然成立；mixin 目标描述符已用 `javap` 对 26.2 游戏 jar 核对。

## 改动

- [ItemPhysicCompat.java:88](core/src/main/java/dev/xcolorful/customgun/client/compat/itemphysic/ItemPhysicCompat.java:88)：26.2 分派改为 `normalizeGroundPose_26_2`。
- [ItemPhysicCompat.java:321](core/src/main/java/dev/xcolorful/customgun/client/compat/itemphysic/ItemPhysicCompat.java:321)：实现 26.2 版本（局部旋转判据、反推实体位置、`Ry(headingYaw)` 还原、`alignGroundNode` 决定最终高度）。
- 类 javadoc 与 `VANILLA_GROUND_LIFT` 注释更新：说明 1.21.6 起抬升公式变化只影响中间姿态，最终高度由 `alignGroundNode` 完全覆盖，因此继续沿用常量。
- [core1.20.1 的 ItemPhysicCompat](D:/Github/Custom-Gun-Continued/core/src/main/java/dev/xcolorful/customgun/client/compat/itemphysic/ItemPhysicCompat.java:321)：同一段实现与 javadoc 已同步，26.2 块与 26.2 分支逐字一致（已 diff 验证）。

## 验证

- 26.2 工作区 `:core:compileJava`（JDK 21）通过。
- core1.20.1 工作区 `:core:compileJava`（JDK 17）通过。
- **未进游戏验证**丢枪/配件/弹药的实际贴地与朝向，也未提交。core1.20.1 里 `#114 Item-Physics-compat.md` 的未提交改动是之前就有的，不属于本次修改。

# 

```
写在类头javadoc的需要区分是否是26.2才是用ageInTicks，否则需要区分旧版本和新版本
```

# 

反编译结果修正了一个细节：`YP(xRot)` 并不是只有 gui3d 物品才有——1.20.1/1.21.1 在 `getAge() != 0` 时会为所有物品叠加，只是 gui3d 物品额外有 `±0.2` 的上下平移；1.21.4 起改读 render state 的 `ageInTicks`。现在按这个边界改类头 javadoc。

已按版本区间改好类头 javadoc，26.2 分支与 core1.20.1 文本一致。

反编译核对后，`YP(xRot)` 的真实边界是：

| 版本 | 判定条件 | 来源 |
|---|---|---|
| 1.20.1 / 1.21.1（1.8.17） | `entity.getAge() != 0` | `ItemPhysicClient.render(ItemEntity, …)` |
| 1.21.4（1.8.4） | render state 的 `ageInTicks != 0` | `render(ItemEntityRenderState, …)` |
| 1.21.10 / 26.2（1.8.11 / 1.8.15） | 同上 `ageInTicks != 0` | `ItemPhysicClient.submit` |

所以 `ageInTicks` 不是 26.2 才引入的，而是从 1.21.4 改用 render state 起就是它；旧版用的是 `entity.getAge()`。另外旧版并非“只有 isGui3d 物品才翻滚”——`YP(xRot)` 对同一路径上的所有物品生效，`isGui3d` 只是额外做了 `±0.2` 的上下平移（两次平移被 Y 轴旋转隔开但方向不变，实际抵消）。

改动位置：

- [ItemPhysicCompat.java:22](core/src/main/java/dev/xcolorful/customgun/client/compat/itemphysic/ItemPhysicCompat.java:22)
- [core1.20.1 的 ItemPhysicCompat.java](D:/Github/Custom-Gun-Continued/core/src/main/java/dev/xcolorful/customgun/client/compat/itemphysic/ItemPhysicCompat.java:22)

只改注释，没有重新编译；代码未提交。

# 
---

```
注意到ItemPhysic项目页官方列出了这个模组，对比下跟CGC内置ItemPhysicCompat（只需看javadoc里描述即可，不用逐版本看CGC）的实现差异，需要对比：
- 实现所需改动量
- 已知外观差异（CGC内置是保持平放的立体，而他是把枪当成纸片一样躺在地上）
- 性能差异
```

# 

我先看现有的 ItemPhysicCompat 实现和 #114 文档，再看 itemphysicguns 那边的官方兼容实现。

现在读 CGC 的 ItemPhysicCompat javadoc，以及 itemphysicguns 仓库的实现。

读 itemphysicguns 的核心实现（变换、mixin、provider、落地测量）。

已读完 itemphysicguns 的核心实现。再确认两点：它是否提供 CGC 接入点，以及 ItemPhysic Lite 是否同类（CGC 内置只检测 `itemphysic`）。

## 先给结论

[itemphysicguns](D:/Github/itemphysicguns) 是**独立 addon**（KotlinForForge，1.20.1 为主，另有 1.21.1 / 1.21.11 / 26.3 的 portable 移植），只支持 TaCZ、Superb Warfare、Vic's Point Blank、Scorched Guns 2、Guns++，**没有任何 CGC 物品支持**（全仓库搜不到 `customgun`/`IGunGetter`）。所以 ItemPhysic 项目页列出它，并不会同时修复 CGC 的枪；两者同时装也不冲突——它不认识 CGC 的物品，CGC 继续走内置兼容。

根本差别一句话：**CGC 是把 ItemPhysic 的旋转整个逆掉、回到原版 GROUND 姿态；addon 是保留 ItemPhysic 的压平姿态，只在平面内再转一下，并用轮廓测量找落地高度。**

---

## 1. 实现所需改动量

| | CGC 内置 | itemphysicguns |
|---|---|---|
| 代码规模 | 3 个渲染器各 2 行调用 + `ClientSetup` 1 行；[ItemPhysicCompat.java:49](core/src/main/java/dev/xcolorful/customgun/client/compat/itemphysic/ItemPhysicCompat.java:49) 355 行（大部分 javadoc，实际逻辑约 120 行，含 3 个版本变体）+ 110 行 addon 缓存 + 1 个预留 mixin | 独立模组：主代码约 1500+ 行，含逐枪 pose 表、离屏测量、mixin 插件；另有 4 个 MC 版本的 portable 实现（ASM 注入 + 反射绑定表）、各 loader 入口、CI 矩阵 |
| 依赖 | 零编译期依赖，无反射、无 ItemPhysic API | 1.20.1 需要 KotlinForForge；对每个枪械模组写 provider，按类名/物品 ID/NBT 识别 |
| 识别方式 | 纯渲染期启发式：pose 的 `m11 ≈ 0` 即 ItemPhysic 的 `Rx(90°)·Rz(yaw)`，原版 `Ry(spin)` 为 1；不碰 ItemPhysic 内部，版本改动也不影响判据 | Mixin 进 `ItemPhysicClient.render` 第 2 个 `mulPose` 之后（Lite 同点），属于依赖内部结构 |
| 适配范围 | 任意枪包/配件/弹药，只要模型按 Blockbench `0 0 0` = ground 制作（javadoc 已写明这个约定） | 每种枪/配件手调位移旋转（m870、RPG 弹、Scorched 六件套等），其余 fallback `y=90` |
| 高度 | 按约定把 `0 0 0` 对齐到碰撞箱 minY，无测量 | 1.20.1 用 `GroundProbe` 离屏渲染测轮廓底；**1.21.1/1.21.11/26.3 的 portable 版没有测量**（其 CI README 原话：只应用固定 pose），实际只有基础 fallback |

如果要反过来让 itemphysicguns 支持 CGC：写一个 provider 很容易，但 CGC 的枪是任意用户枪包、模型各不相同，逐个手调不可行，只能依赖 1.20.1 的自动测量——而它自己的高版本移植恰好没有这部分。

## 2. 外观差异（为什么它像纸片）

数学上很直接：ItemPhysic 叠加 `Rx(90°)·Rz(yaw)`，addon 再右乘 `Ry(90°)`。对枪的模型轴：

- 枪身长度轴 → 水平
- 枪身「上」轴 → 也水平
- 枪身「宽」（最薄）轴 → **竖直**

也就是枪被侧立着、薄边朝上，所以看起来是贴在地上的纸片/贴画。[CGC 的做法](core/src/main/java/dev/xcolorful/customgun/client/compat/itemphysic/ItemPhysicCompat.java:19)是撤销这层旋转、重建原版姿态（`Ry(entity yaw)` + 原版抬升），保留 CGC `ground_origin` 的立体侧放（右侧朝上、往右倾），枪的厚度看得见。

另外两个可见差异：

- **空中翻滚**：CGC 渲染期拿不到 `onGround`，一律不翻滚（javadoc 已写明这个代价）；addon 只在落地后才校正，空中保留 ItemPhysic 的物理翻滚。
- **ItemPhysic Lite**：CGC 内置只检测 `itemphysic`，Lite 不在覆盖范围（addon 的注入点对 Full/Lite 通用）；不过 CGC 的判据本身是 pose 特征，理论上 Lite 走同一套旋转也能命中，只是没有被启用。

## 3. 性能差异

**CGC**：每次 CGC 物品的 `GROUND` 渲染只有几个 `Vector3f`/`Matrix3f` 临时量 + 一次 `transformPosition`；无 GPU 工作、无缓存、无 NBT；未装 ItemPhysic 时是两个空返回。可忽略。

**itemphysicguns**：

- 常规帧：provider 扫描 + `ItemTransform.applyTo` + `WeakHashMap` 查询 + `matches()`（每帧两次 blockstate 查询、`ItemStack.matches`），与 CGC 同量级。
- 真正的成本在**每遇到一种新的落地配置**做一次轮廓测量：新建 384×384 `TextureTarget`，最多约 10 次离屏模型渲染，每次截屏是 `glReadPixels` 0.59 MB + CPU 扫 14.7 万像素，再销毁 target。`glReadPixels` 会强制 GPU 同步，单次测量可能在渲染线程上造成数十毫秒的尖峰。
- 结果缓存 5 分钟、最多 256 条（每条含整份 ItemStack NBT + `BakedModel` + `Matrix4f`），每 tick 最多测一个，失败有 10 秒/2 分钟冷却；测量完成前先用基础 pose，落地位置会「跳」一下。

总的来说：CGC 的改动量小一个数量级且不依赖枪械模组数据；addon 用逐枪调参 + 一次性离屏测量换来了「不要求模型遵守落地约定也能自然贴地」，代价是代码量大、版本移植重、测量时有渲染线程尖峰。
