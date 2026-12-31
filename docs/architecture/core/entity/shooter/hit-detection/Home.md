# 受弹与爆头判定

> 本文是「受弹与爆头判定」的入口，回答一颗枪射物从出膛到命中实体，命中窗口如何确定、爆头如何判定。延迟补偿如何把射手眼位与目标碰撞箱对齐到同一时刻见 [延迟补偿](./latency-compensation.md)，判定箱细节见 [爆头判定](./headshot.md)。代码主线为 `ProjectilePhysicsManager` → `RayTraceUtils.EntityTrace` → `EntityUtils.Hitbox` → `IBulletVictimEntityHitbox` / `PlayerMixin`。

## 子文档

|文档|内容|
|---|---|
|[延迟补偿](./latency-compensation.md)|历史快照记录、`latencyMs` 换算与位置插值、射手眼位与目标盒的时间对齐、候选收集与去重|
|[爆头判定](./headshot.md)|判定顺序、默认判定（`HeadShotAABB` 配置 / ±0.231 眼高带）、玩家姿势爆头盒与水平偏移|
|[玩家视角：命中与瞄准](./player-guide.md)|面向玩家：无限弹速下的延迟补偿直觉、有限弹速下的提前量、爆头区实战说明、与 TaCZ 的判定/瞄准差异|

## 体系总览

```mermaid
graph TB
    subgraph L1["历史数据层 — mixin / api.entity.hitbox"]
        SPM["ServerPlayerMixin<br/>IEntityHitboxHistory / IShooterLatency<br/>ServerPlayer.tick RETURN 记录快照"]
        SNAP["HitboxHistorySnapshot<br/>box / eyeHeight / yRot / pose"]
        HIST["IEntityHitboxAccess<br/>cgc$getHistorySnapshot(tickBefore)"]
        SPM -->|"每 tick 写入"| SNAP
        SNAP --> HIST
    end

    subgraph L2["插值与追踪 — util.EntityUtils.Hitbox"]
        INTERP["interpolateHistory<br/>位置插值 + 较新帧 t2 姿态"]
        TRACE["trace(entity, owner) → TracedHitbox<br/>box / eyePos / yRot / pose"]
        EYEPOS["getHistoryEyePos(history, latencyMs)"]
        HIST --> INTERP
        INTERP --> TRACE
        INTERP --> EYEPOS
    end

    subgraph L3["射击与射线 — shooter / projectile"]
        SHOOT["IShooterState.getShooterEyePos(true)<br/>IGunProjectile.getProjectileSpawnPos"]
        PPM["ProjectilePhysicsManager.physicTick<br/>方块射线 + 实体射线"]
        RAY["RayTraceUtils.EntityTrace<br/>候选收集 → clip → HitFactory"]
        SHOOT --> EYEPOS
        PPM --> RAY
        RAY -->|"逐候选"| TRACE
    end

    subgraph L4["爆头判定 — victim"]
        ISH["IBulletVictimEntity.isHeadshot<br/>IBulletVictimEntityHitbox.cgc$isHeadshot"]
        DEF["默认实现<br/>HeadShotAABB 配置 / ±0.231 眼高带"]
        PM["PlayerMixin<br/>按 traced pose / yRot / eyePos 选盒"]
        ISH --> DEF
        ISH --> PM
    end

    RAY -->|"hitFactory(entity, hitPos, tracedHitbox)"| ISH
    PPM -->|"EntityHitResult(entity, hitPos, headshot)"| OUT["命中结果实体 List<EntityHitResult>"]
    TRACE -.->|"上下文"| ISH
```

## 一、从出膛到命中的主线

1. **出生眼位**：`IGunProjectile.getProjectileSpawnPos` 调 `IShooterState.cgc$getShooterEyePos(livingShooter, true)`，按射手延迟取历史眼位（规则见 [延迟补偿](./latency-compensation.md)）。
2. **每 tick 射线**：`ProjectilePhysicsManager.physicTick` 只在逻辑服务端执行。`startPos = position`，`endPos = startPos + deltaMovement`；先用 `ClipContext(Block.COLLIDER, Fluid.NONE)` 做方块射线，命中方块时把 `endPos` 截断到方块命中点。
3. **实体射线**：`RayTraceUtils.EntityTrace.rayTraceEntities(gunProjectile, owner, startPos, endPos, 1.0, targetPredicate, hitFactory)`，搜索范围是 `枪射物当前 bbox.expandTowards(endPos - startPos).inflate(1.0)`。
4. **候选收集**：先 `level.getEntities(contextEntity, searchBox, targetPredicate)`，再补查服务端玩家（见 [候选收集与去重](./latency-compensation.md#候选收集与去重)）。
5. **逐候选裁剪**：对每个候选 `EntityUtils.Hitbox.trace(entity, owner)` 得到 `TracedHitbox`，再用 `tracedHitbox.box().clip(startPos, endPos)` 求交点。
6. **命中包装**：命中后调 `HitFactory.create(entity, hitPos, tracedHitbox)`，由 `ProjectilePhysicsManager` 判定爆头并过滤掉射手、载具、同车乘客，产出 `EntityHitResult(entity, hitPos, headshot)`；最后按 `hitPos` 到 `startPos` 的距离升序排序。爆头分类见 [爆头判定](./headshot.md)。

```mermaid
flowchart TD
    A["枪射物出生<br/>getProjectileSpawnPos"] --> B["射手延迟眼位<br/>cgc$getShooterEyePos(livingShooter, true)"]
    C["physicTick（逻辑服务端）<br/>startPos → endPos = start + deltaMovement"] --> D["方块射线 ClipContext.Block.COLLIDER<br/>命中方块则截断 endPos"]
    D --> E["实体候选收集<br/>RayTraceUtils.EntityTrace"]
    E --> E1["范围查询<br/>level.getEntities(searchBox)"]
    E --> E2["补查有碰撞箱史的 ServerPlayer"]
    E1 --> F["IdentityHashMap 去重 → candidates"]
    E2 --> F
    F --> G["EntityUtils.Hitbox.trace(entity, owner)<br/>→ TracedHitbox"]
    G --> H["tracedHitbox.box().clip(startPos, endPos)"]
    H -->|"未命中"| X["丢弃"]
    H -->|"命中"| I["HitFactory.create(entity, hitPos, tracedHitbox)"]
    I --> J["IBulletVictimEntity.isHeadshot(victim, hitPos, tracedHitbox)"]
    I --> K["createWithFilter<br/>排除射手 / 载具 / 同车乘客"]
    J --> L["EntityHitResult(entity, hitPos, headshot)"]
    K --> L
    L --> M["按到 startPos 的距离排序"]
```

## 边界与已知限制

- 历史记录只有 `ServerPlayer` 有；其他实体无延迟补偿，`trace` 直接取当前状态。非玩家的 `HeadShotAABB` 配置相对 `tracedHitbox.eyePos()`，无历史时就是当前眼位。
- 候选粗筛对普通实体仍基于**当前**碰撞箱与 `inflate(1.0)` 搜索盒；只有带历史的 `ServerPlayer` 会绕过该限制被补查。
- 插值只对位置做线性插值，两帧之间姿势切换时使用 `base`（较新一帧 `t2`）的尺寸/姿势/朝向；tick 内非线性运动（加速下落、击退衰减）的误差量级小于 1 tick。
- 睡眠偏移读取当前床方块朝向；睡着期间床方块不会变化，窗口内醒来/起床属于未覆盖的边界。
- 玩家爆头盒不处理实体缩放模组；添加其他 `IEntityHitboxHistory` 实现者时需实现 `cgc$getHistorySnapshot`（默认返回 `null`，会退回当前状态），候选补查目前只遍历 `ServerLevel.players()`。

## 相关配置

|配置|位置|默认|作用|
|---|---|---|---|
|`ServerHitboxLatencyFix`|`OtherConfig`|`true`|关闭后每 tick 清空历史有效长度，`trace`/射手眼位全部退回当前状态|
|`ServerHitboxLatencyMaxSaveMs`|`OtherConfig`|`1000.0`（≥250）|最大保存延迟；换算成 tick 后 +2 截断到 22 槽|
|`HeadShotAABB`|`SyncConfig`|空列表|按实体类型配置的爆头盒，相对眼睛位置|

配置键说明见 [Other config](/docs/wiki/configuration/Other%20config.md) 与 [Sync config](/docs/wiki/configuration/Sync%20config.md)。

## 代码索引

|职责|类 / 文件|
|---|---|
|历史记录与射手延迟|`core/mixin/entity/ServerPlayerMixin.java`、`core/api/entity/hitbox/HitboxHistorySnapshot.java`、`core/api/entity/hitbox/IEntityHitboxAccess.java`、`core/api/entity/shooter/IShooterLatency.java`|
|延迟换算、插值与追踪上下文|`core/util/EntityUtils.java`（`EntityUtils.Hitbox`）、`core/api/entity/hitbox/TracedHitbox.java`|
|射手出生眼位|`core/api/entity/shooter/IShooterState.java`、`core/api/entity/IGunProjectile.java`|
|实体射线与候选收集|`core/util/RayTraceUtils.java`（`EntityTrace`）|
|射线主循环与命中结果|`core/projectile/physics/ProjectilePhysicsManager.java`|
|爆头判定接口|`core/api/entity/IBulletVictimEntity.java`、`core/api/entity/victim/IBulletVictimEntityHitbox.java`|
|玩家姿势爆头盒|`core/mixin/entity/PlayerMixin.java`|
|配置解析|`core/config/sync/HeadAABBData.java`、`core/config/OtherConfig.java`|
