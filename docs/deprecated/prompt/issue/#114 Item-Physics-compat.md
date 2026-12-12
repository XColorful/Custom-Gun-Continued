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
