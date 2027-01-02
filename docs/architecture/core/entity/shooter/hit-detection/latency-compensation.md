# 延迟补偿

> 本节回答两个问题：历史碰撞箱如何记录与回退，以及实体射线候选如何避免漏掉被回退到历史位置的玩家、又不重复产出命中。上游主线见 [受弹与爆头判定](./Home.md)；这里产出的 `TracedHitbox` 被 [爆头判定](./headshot.md) 消费。

## 历史快照

只有 `ServerPlayer` 有碰撞箱历史：`ServerPlayerMixin` 实现 `IEntityHitboxHistory`（碰撞箱史）与 `IShooterLatency`（射手延迟），在 `ServerPlayer.tick` 的 `RETURN` 处每 tick 记录一份 `HitboxHistorySnapshot`。

|字段|来源|用途|
|---|---|---|
|`box`|`player.getBoundingBox()`|该 tick 的碰撞箱（含当时姿势尺寸）；插值后的射线裁剪盒以它为基准重建|
|`eyeHeight`|`player.getEyeHeight()`|延迟时刻的眼高，用于算 `eyePos`|
|`yRot`|`player.getYRot()`|延迟时刻朝向，用于趴/鞘翅/旋转攻击盒的水平偏移|
|`pose`|`player.getPose()`|延迟时刻姿势，用于选择爆头盒|

存储是一个 22 槽的环形数组：`history(0)` 为最近一 tick，`history(tickBefore)` 往前数 `tickBefore` 跳。22 = 配置上限 1000ms 对应的 20 tick + 2 个槽位（留给取整后的延迟刻 `tickBefore` 与其插值邻居 `tickBefore + 1`）。每 tick 有效长度：

```text
maxSaveTicks = floor(SERVER_HITBOX_LATENCY_MAX_SAVE_MS / 1000 * 20 + 0.5)   // 默认 1000ms → 20
maxSave      = clamp(maxSaveTicks + 2, 0, 22)
```

- `OtherConfig.SERVER_HITBOX_LATENCY_FIX` 关闭时，每 tick 把有效长度清零（数组不重置，读取直接视为无历史）；重新打开不会读到旧数据。
- 旁观者模式调用 `cgc$resetHistoryHitbox()` 清空。
- `IEntityHitboxAccess.cgc$getHistorySnapshot(tickBefore)` 越界或未记录时返回 `null`；`cgc$getHistoryHitbox` 只是取快照里的 `box`。
- 目前只有 `ServerPlayer` 实现 `IEntityHitboxHistory`；其他实体走「无历史 → 当前状态」分支。

## 时间对齐与插值

延迟取自射手：`ILivingShooter.cgc$getShooterLatencyMs()`，`ServerPlayerMixin` 返回 `ServerPlayer.latency`，`IShooterLatency` 默认为 `0`。换算与插值统一在 `EntityUtils.Hitbox.interpolateHistory` 里。

按时间顺序 `t1（更早）→ t2（较新）→ 当前` 记两帧：

```text
t2 = history(tickBefore)      // base：较新一帧，pose / yRot / eyeHeight / 尺寸取它
t1 = history(tickBefore + 1)  // older：更早一帧，仅提供插值位置

latencyTicks = latencyMs / 50.0
tickBefore   = (int) latencyTicks
partialTick  = latencyTicks - tickBefore

目标时刻 = t2 - partialTick           // 落在 t1 与 t2 之间，partialTick 是离 t2 的距离
位置     = lerp(partialTick, t2位置, t1位置)
         = (1 - partialTick) * t2位置 + partialTick * t1位置
```

```mermaid
flowchart TD
    L["latencyMs（射手 IShooterLatency）"] --> LT["latencyTicks = latencyMs / 50.0"]
    LT --> TB["tickBefore = (int) latencyTicks"]
    LT --> PT["partialTick = latencyTicks - tickBefore"]
    TB --> BASE["base = history(tickBefore)<br/>t2 较新一帧"]
    TB --> OLD["older = history(tickBefore + 1)<br/>t1 更早一帧"]
    BASE --> POS["脚底位置插值<br/>(中心 x, minY, 中心 z)<br/>lerp(partialTick, t2, t1)"]
    OLD --> POS
    BASE --> DIM["尺寸 / pose / eyeHeight / yRot<br/>全部取 t2（base）"]
    POS --> BOX["按 base 的半宽/高度重建 box"]
    DIM --> BOX
    POS --> EYE["eyePos = (x, y + base.eyeHeight, z)"]
    BOX --> OUT["TracedHitbox(box, eyePos, base.yRot, base.pose)"]
    EYE --> OUT
```

插值规则（`base` 即 `t2`，`older` 即 `t1`）：

|情况|行为|
|---|---|
|`base`(t2) 存在，`older`(t1) 存在|只插值脚底位置 `(盒中心 x, minY, 盒中心 z)`，按 `partialTick` 从 `base`(t2) 向 `older`(t1) 靠拢；尺寸、`pose`、`eyeHeight`、`yRot` 取 `base`(t2)，按 base 的半宽/高度在插值位置重建 AABB|
|`base`(t2) 存在，`older`(t1) 不存在|用 `base` 的位置不插值（等价 `partialTick = 0`），其余取 `base`；不回退到当前状态|
|`base`(t2) 不存在|`trace` 回退到实体当前 `getBoundingBox()` / `getEyePosition()` / `getYRot()` / `getPose()`；射手眼位回退到 `xOld/x` 的 0.5 插值（加当前 `getEyeHeight()`）|

只插值位置、不插尺寸与姿态的原因：两帧之间切换姿势时（如 1.5→1.8 高）尺寸线性插值会得到不存在的中间盒，且睡眠/死亡的 0.2 高碰撞箱无法区分；采用较新一帧 `t2` 的姿态更稳定（即使 `partialTick` 接近 1、位置更靠近 `t1`，姿态也不跨到 `t1`）。

射手和目标是同一套算法：`EntityUtils.Hitbox.getHistoryEyePos`（射手眼位）与 `EntityUtils.Hitbox.trace`（目标 `TracedHitbox`）都调用 `interpolateHistory`，所以 `latencyLerp = true` 时射线起点（出生眼位）与目标碰撞箱处在同一个被回退 `latency` 的时间点上。射手侧入口是 `IGunProjectile.getProjectileSpawnPos` → `cgc$getShooterEyePos(livingShooter, true)`；`latencyLerp = false` 时直接返回当前位置加当前眼高。

## 候选收集与去重

范围查询 `level.getEntities(contextEntity, searchBox, targetPredicate)` 使用的是实体**当前**碰撞箱与搜索盒求交。延迟补偿可能把玩家的碰撞箱回退到搜索盒之外的历史位置，因此 `RayTraceUtils.EntityTrace.rayTraceEntities` 在 `level instanceof ServerLevel` 时额外遍历 `serverLevel.players()`：

1. 跳过 `contextEntity` 本身与不满足 `targetPredicate` 的玩家；
2. 要求 `IEntityHitboxHistoryGetter.cgc$fromEntity(player) != null`；
3. 用 `Collections.newSetFromMap(new IdentityHashMap<>())` 装入原候选实体，只有 `candidateSet.add(player)` 返回 `true` 才追加到候选列表，避免同一玩家被裁剪两次、产出重复命中。

原候选保持原有顺序，补查玩家追加在末尾；最终顺序仍由 `ProjectilePhysicsManager.sortHitResults` 按距离排序。所有候选随后统一走 `EntityUtils.Hitbox.trace` → `tracedHitbox.box().clip(...)`，补查的玩家自然使用插值后的历史盒。
