> #106 提示词

# 

```
需要实现客户端第一人称开镜归零
- 目前已经实现dev.xcolorful.customgun.client.input.shooter.IncreaseZeroingKey/DecreaseZeroingKey向服务端通知写入归零NBT
- 客户端读取归零方式同dev.xcolorful.customgun.client.entity.shooter.LocalShooterZoom
- 需要根据开镜进度达到归零修正效果的0~100%，非开镜或第三人称时应该无归零效果
- 记录新旧归零值，做平滑过渡
- MathUtils.Fov已有一些辅助函数，可能有用
- 有可能跟GunRendererAddon修改点重合，但不因此合并两个类
- GunZeroingAddon.Debugger已固定测试数据
- 归零相关计算需要的物理运动模拟写在ProjectilePhysicsManager下的函数，如zeroingCalculation，传参待定，可增加函数
- 需要区分本地获取到的玩家朝向（服务端实际发射子弹的起点，以后可能会改成发包时读本地玩家朝向，但仍然是跟服务端相同的读取方式）和玩家在屏幕上看到的朝向（通过介入第一人称渲染来让玩家手动抬镜头才能对准）
- 计算结果需要满足：假设以当前玩家朝向开始，每tick推进距离，直到该tick会使距离超过落点距离时，不能取tick头或tick尾来近似（大多数时候都不会落点刚好到距离，除非刚刚好），需要精确
- 换句话说：在保持实际发射方向不变的前提下，找到一个屏幕朝向，使玩家准心对准归零距离处的目标是，子弹按实际方向发射后弹道落点恰好经过目标位置
- 可以预估需要的tick数，然后求出tick头尾的位置（可用公式），再求得该tick的速度向量，仅模拟1tick来求解，从而保证每帧更新的性能（以后可能被别的模组改成复杂求解）；但需要估计失败时能回退，结果必须保证精确
- 可以假设没有下坠/快速预判需要几tick来做快速路径（如有必要）
- 目前测试场景已稳定（游戏日志）：Gun Projectile (0.5, -58.37999999523163, 0.5) Hit (0.5, -59.07717189021235, 310.0)，可作为验证参考，但不以这个场景的具体数值为准
- 需要给出归零实现的开销说明，可能要把归零这一步加到渲染流程里（docs/architecture/client/render/），并且归零需要单独一页说明计算方式
```

# 

I'll start by getting oriented in the project docs and the current state of the zeroing code.

Now let me read the docs and the zoom/input side.

Now let me look at the camera-angle event, the projectile launch path, and the render docs.

Let me check how event handlers are registered and where the fire angles come from.

I have the full picture now. Let me record progress and implement the physics solver first.

Now let me compile to catch API/type issues. Checking the JDK note first.

Compiles clean. Now let me numerically verify the solver against a brute-force tick simulation (including the logged scenario).

The math checks out: closed form matches tick simulation, the quadratic solve lands exactly on the trajectory (direction diff ~5e-9), and the log scenario yields a 0.129° correction. Now the documentation.

Let me compile the dependent module and review the final diff.

实现完成，改动集中在三处代码与渲染文档。

## 改动内容

**1. 物理解算** — [ProjectilePhysicsManager.java:220](core/src/main/java/dev/xcolorful/customgun/core/projectile/physics/ProjectilePhysicsManager.java:220)

`zeroingCalculation` 与服务端 `physicMove` 使用同一套弹道：

- 每 tick 位移后更新速度，由此得到解析式 `p(n) = v0·A(n) + (0, -g·B(n), 0)`，其中 `A(n)=(1-aⁿ)/f`、`B(n)=(n-A(n))/f`；
- 忽略下坠估算跨越归零距离的 tick 数，再用解析式修正到「上一 tick 未超过、该 tick 超过」的区间；估算失败时线性回退；
- 对该 tick 的直线段解二次方程 `|w + s·u|² = D²`，得到精确落点，不取 tick 头/尾近似；
- 初速度按 `shootFromRotation` 同款构造（含射手速度继承），重力/阻力的每 tick 衰减也按 `1.0F - friction` 对齐服务端。

**2. 客户端接入** — [GunZeroingAddon.java:137](core/src/main/java/dev/xcolorful/customgun/client/renderer/item/gun/GunZeroingAddon.java:137)

- 每 client tick / 开始开镜时从瞄具 NBT 读归零档位换算成距离，渲染时只读字段；
- 每帧在 `COMPUTE_CAMERA_ANGLES_EVENT`（`LOWEST`，在 [ClientEventHandlers.java:39](core/src/main/java/dev/xcolorful/customgun/client/event/custom/ClientEventHandlers.java:39) 注册）解算：仅第一人称、开镜进度 > 0 生效；归零距离经二阶动力学平滑；子弹速度走配件 modifier + 全局倍率再 `/20`，与服务端一致；
- 只偏转摄像机角度，**不改玩家朝向**，所以服务端发射方向不变；三人称与非开镜权重为 0。

**3. 文档** — 新增 [gun-zeroing.md](docs/architecture/client/render/gun-zeroing.md)（两个朝向的定义、弹道解析式、求解步骤、接入点、每帧开销、限制），并更新 [render-pipeline.md:58](docs/architecture/client/render/render-pipeline.md:58)、[gun-render-addons.md:56](docs/architecture/client/render/gun-render-addons.md:56) 与导航表。

## 验证情况

- `:core:compileJava` 与 `:forge-compat:compileJava` 均通过；
- 用独立脚本把解算与逐 tick 暴力模拟对比：闭式位置与模拟最大误差 9e-5（相对 3e-7），落点方向差 5e-9，多 tick / 不可达 / 小距离边界均正确；
- 日志场景（42 格/tick、重力 0.0245、阻力 0.03322、归零 310）：跨越第 9 tick、屏幕俯仰偏移 +0.129°。模型落点 y 比日志多约 0.004 格，差异应来自实弹射击时的实际朝向或数据精度，不影响解算本身。
- **未进游戏实测**，手感与开镜过渡建议你实际跑一次。

## 两个需要你决定的点

- `LocalShooterZoom._doZeroing`（客户端与服务端两处）把档位 clamp 到 `zeroingData.length` 而非 `length - 1`，最高档能写入越界索引 4。我在读取处做了兜底 clamp，没有改动写入端；要不要顺手修掉由你定。
- 解算不含散布

（按期望 0 处理）、世界碰撞与网络延迟；另外若以后子弹改从枪口而非眼部生成，`zeroingCalculation` 需要增加起点参数。

# 

```
需要检查是否满足：
- 开镜0~100%过程逐渐应用归零效果
- 归零换挡（每tick NBT变动）的归零距离变化，跟开镜0~100%是独立的
- 归零应该只取服务端会取的玩家朝向为准（客户端取值可能更加实时），枪械本身的射击动画（渲染模型的抬升）应该不影响计算，也要检查跟后坐力效果之间的影响
- 目前310米，15倍镜人眼瞄准2格高（玩家眼睛处上取整的方块位置）命中为Hit (0.4406541130799342, -58.00895175177633, 310.0)，精度似乎够了
- 服务端写入越界我修了
```

# 

I'll verify the three requirements against the actual code: event ordering vs recoil, aiming progress behavior, and the smoothing independence.

Ordering and aim progress confirmed. Two small fixes: make gear smoothing advance regardless of perspective, and document the priority constraint vs recoil.

The file changed on disk — let me re-read it and check your fix.

Your clamp fix is in. Now let me numerically cross-check the 310 m scenario end-to-end.

End-to-end check: the solver predicts a hit 1.6 mm from the aim point; your measured shot was 9 mm off and 5.9 cm lateral (0.011° of aim) — consistent with human aim, not solver error. Now compiling your edits together with mine.

逐项核对结果如下。

## 1. 开镜 0~100% 逐渐生效 ✅

[GunZeroingAddon.java:152](core/src/main/java/dev/xcolorful/customgun/client/renderer/item/gun/GunZeroingAddon.java:152) 用的是 `ILocalShooterGetter.cgc$getRenderAimingProgress(partialTicks)`，与世界 FOV 完全同一个值：

- [LocalShooterAim.java:105](core/src/main/java/dev/xcolorful/customgun/client/entity/shooter/LocalShooterAim.java:105) 每 tick 按 `alphaProgress` 累加并 clamp 到 `[0,1]`，没瞄准时为 0；
- 渲染时按 partialTick 在 `oldAimingProgress` 与当前值间插值，所以是连续量。

pitch / yaw 两个差角都乘这个进度（[GunZeroingAddon.java:180](core/src/main/java/dev/xcolorful/customgun/client/renderer/item/gun/GunZeroingAddon.java:180)），开镜开始时与世界放大同步渐入，收镜时渐出，非开镜时权重为 0。

## 2. 换挡平滑与开镜进度独立 ✅（本次有改动）

原来平滑推进在「第一人称」判断之后；现在把 `SMOOTH_ZEROING.update_tick_get(this.zeroing)` 提前到视角判断之前（[GunZeroingAddon.java:146](core/src/main/java/dev/xcolorful/customgun/client/renderer/item/gun/GunZeroingAddon.java:146)）：

- 目标值只来自每 tick 从 NBT 读到的归零档位，平滑每帧都推进，不看开镜进度，第三人称也会收敛；
- 开镜进度只作为效果权重，与归零距离的过渡速率互不影响；
- `IncreaseZeroingKey` 仍要求 `isAim()`，所以正常换挡发生在开镜中；若 NBT 因脚本或同步在非开镜时变化，也会先平滑到位。

## 3. 朝向来源、动画与后坐力 ✅

- **实际发射方向**只取 `player.getXRot()/getYRot()`（[GunZeroingAddon.java:167](core/src/main/java/dev/xcolorful/customgun/client/renderer/item/gun/GunZeroingAddon.java:167)）——与旋转包同源，服务端 `player::getXRot` 读到的就是这些字段；不使用 `event.getPitch()/getYaw()`，所以摄像机动画、枪械模型与射击抬升动画都不进入解算。
- 子弹起点是眼位（`IGunProjectile#getProjectileSpawnPos` → `cgc$getShooterEyePos`），不是模型枪口，模型抬升不影响起点或方向。
- **后坐力**：`GunCameraHelper._applyCameraRecoil`（[GunCameraHelper.java:162](core/src/main/java/dev/xcolorful/customgun/client/renderer/item/gun/GunCameraHelper.java:162)）在同一事件里直接 `setXRot/setYRot` 改写玩家字段。我们注册在 `LOWEST`，`EventDispatcher` 按 `HIGHEST→LOWEST` 顺序分发，所以读到的是改写后的值（即服务端能收到的值），已在方法注释里写明这个顺序约束。归零只写 `event.setPitch/setYaw`，不写玩家字段，不会反向干扰后坐力的 `xRotO/yRotO` 样条累计。
- 唯一固有近似：后坐力按帧写字段、服务端按 tick 收旋转包，客户端读数最多比服务端新约 1 tick 的后坐力——即你说的「客户端更实时」，无法在不改后坐力/发包节奏的前提下消除。

## 4. 310m 精度 ✅

用同一套常数把 310m、目标 `(0.5, -58, 310)` 反解出玩家应有的实际朝向：俯仰需上抬 0.1997°，即归零修正 0.1294°；按该朝向逐 tick 模拟，弹道在 z=310 处的落点为 **y=-57.9984**，与瞄准点相差 1.6mm。

对比实测 `(0.44065, -58.00895, 310)`：

- y 偏差 9.0mm ≈ 0.0017°，属瞄准/目标取点误差；
- x 偏差 59mm 对应瞄准角 0.011°，明显是人眼在 15 倍镜下手动瞄准的偏差，不是解算误差。

## 其他

- 你的服务端 clamp 修正已包含在编译里；客户端读取仍保留 `[0, length-1]` 兜底。客户端 `LocalShooterZoom` 仍 clamp 到 `length`，最高档按一次会多发一个无效包，服务端现在会拒绝，无副作用（未改动）。
- 本次另外只改了注释与文档（[gun-zeroing.md](docs/architecture/client/render/gun-zeroing.md) 补充了朝向来源与后坐力顺序）；`:core:compileJava`、`:forge-compat:compileJava` 均通过。

一个可选的设计点：目前偏转量是相对「玩家朝向字段」计算，摄像机动画与后坐力的一帧插值会以原有方式叠在画面上；若改成相对事件角度，准心会严格等于解算方向，但开镜时的摄像机动画会被抵消。我倾向保持现状，你决定是否需要切换。

# 
---

```
1.20.1里DefaultGunHud里用cgc$getRenderAimingProgress会在快完全透明的时候闪成不透明的，cgc$getAimingProgress是好的
当前代码状态下用cgc$getAimingProgress在1.21.1测试也有闪的问题
需要检查原版对于ARGB缺少alpha的自动补全的限制，ColorUtils.ARGB32.transparent是否能防住，以及是否cgc$getRenderAimingProgress的原因
如果各版本修复相同则写在core1.20.1
```

# 

I'll start by reading the related memory and locating the code in question.

Now let me read the relevant source files.

The alpha path is becoming clear. Let me verify the vanilla threshold per version and read the helper fully.

Confirmed the root cause. Vanilla `Font#adjustColor` bumps **α<4** to opaque (`0xFC000000` mask), and `transparent()` only fixes α==0 → α=1, which is still inside that band. Let me apply the fix.

Now let me compile the changed files through the IDE.

Build passed with only pre-existing warnings. Let me check whether the docs describe this helper, and update the related memory.

The prompt archive confirms the task. Let me review the final diff and update the related memory.

## 结论：不是 `cgc$getRenderAimingProgress` 的锅，是原版的 alpha 补全区间

1.20.1 和 1.21.1 的 `Font` 里是同一个方法：

```java
private static int adjustColor(int color) {
    return (color & 0xFC000000) == 0 ? color | 0xFF000000 : color;
}
```

掩码 `0xFC000000` 是 alpha 的高 6 位，所以原版判定「缺失 alpha」的是 **α ∈ [0, 3] 整个区间**，不是只有 0。这四种值都会被强制补成 α=255（不透明）。

DefaultGunHud 里 `a = (int)(p * 0xFF) << 24`，开镜进度降到约 1.6% 以下时 α 正好落在 0..3 → 整行文字闪一帧不透明：

- `cgc$getRenderAimingProgress` 是逐帧连续插值，必然扫过这一段；
- `cgc$getAimingProgress` 是 tick 量化，也可能某一 tick 恰好停在 0..3 —— 这一 tick 里每一帧都闪，所以 1.21.1 上更明显。

而 [ColorUtils.java:94](core/src/main/java/dev/xcolorful/customgun/core/util/ColorUtils.java:94) 原来的 `transparent()` 只处理 α==0 → 补成 α=1，**1 仍在补全带内**，等于没防住；再经过 [ClientGuiUtils.java:154](core/src/main/java/dev/xcolorful/customgun/client/util/ClientGuiUtils.java:154) 的 `transparentable`（只改 α==0）原样进 `Font`，照样被补成不透明。

## 改动（只动 core1.20.1）

1. [ColorUtils.java:97](core/src/main/java/dev/xcolorful/customgun/core/util/ColorUtils.java:97)：`transparent()` 改为 **α < 4 → 4**，即 `(argb >>> 24) < 4 ? (argb & 0xFFFFFF) | 0x04000000 : argb`。全项目只有 DefaultGunHud 调用它，语义无冲突。
2. [DefaultGunHud.java:101](core/src/main/java/dev/xcolorful/customgun/client/gui/overlay/gunhud/DefaultGunHud.java:101)：恢复使用 `cgc$getRenderAimingProgress(event.getPartialTick())`，去掉 `true ?` 临时开关和「暂未排查」注释——闪的诱因已消除，平滑渐隐才是本来的行为。

`1.21.6` 起 `adjustColor` 已删除，没有补全问题，这条改动在那边也无害（α=4 已几乎完全看不见），所以其它分支同步同一份 `ColorUtils.java` 即可。

验证情况：`:core` 经 IDEA 编译通过（只有仓库原有的 deprecation 警告），**没有启动游戏实测**，需要你进游戏看一下归零提示的淡入淡出。相关记忆已更新。
