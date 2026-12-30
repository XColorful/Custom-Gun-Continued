# 爆头判定

> 本节回答命中点如何被分类为爆头。上游射线主线见 [受弹与爆头判定](./Home.md)，`TracedHitbox` 的快照与插值规则见 [延迟补偿](./latency-compensation.md)。

**判定顺序固定：先命中碰撞箱，再判爆头。** 射线必须先与 `tracedHitbox.box()` 求交成功，才会调用 `HitFactory.create(entity, hitPos, tracedHitbox)` 里的 `IBulletVictimEntity.isHeadshot`；爆头 AABB 只是对已经落在碰撞箱上的命中点做二次分类，不会扩大命中体积。

`IBulletVictimEntity.isHeadshot(victimEntity, hitPos, tracedHitbox)` 先取 `IBulletVictimEntityGetter.fromEntity(victimEntity)`，非受弹实体（如载具）直接 `false`；否则转调 `IBulletVictimEntityHitbox.cgc$isHeadshot(victimEntity, hitPos, tracedHitbox)`。

## 默认实现（非玩家 / 未重写者）

```text
hitBoxPos = hitPos - tracedHitbox.eyePos()
headAABB  = cgc$getHeadAABB(victimEntity)   // 默认按实体类型读 HeadAABBData
若 headAABB != null → headAABB.contains(hitBoxPos)
否则                → -0.231 < hitBoxPos.y < 0.231
```

- 默认 `cgc$getHeadAABB` 按实体类型 id 查 `SyncConfig.HEAD_SHOT_AABB` 解析出的 `HeadAABBData`；坐标是**相对眼睛位置**（不是相对脚底），格式如 `minecraft:herobrine [-0.301, -0.271, -0.301, 0.301, 0.181, 0.301]`。
- 没有配置时退回眼睛上下各 0.231 的 Y 带，x/z 不做额外限制（命中点已被追踪盒裁剪在碰撞箱表面/内部）。

## 玩家（PlayerMixin）

`PlayerMixin` 的两个入口共用同一份姿势选盒逻辑 `cgc$getHeadAABB(Player, Pose, float yRot)`：

- `cgc$getHeadAABB(Entity)`：使用玩家**当前** `getPose()` / `getYRot()`，供当前状态与渲染侧使用。
- `cgc$isHeadshot(Entity, Vec3, TracedHitbox)`：使用 `tracedHitbox.pose()` 选盒、`tracedHitbox.yRot()` 做水平偏移、`hitPos - tracedHitbox.eyePos()` 得到相对眼位的命中点，再用选出的盒 `contains` 判定。目标在延迟窗口内跳落或换姿势时，判定使用的是延迟时刻的快照姿态与眼高。

```mermaid
flowchart TD
    P["tracedHitbox.pose()"] --> SW{"姿势分支"}
    SW -->|"STANDING / 其他未列出姿势"| S1["STAND_HEAD<br/>0.6×1.8，眼高 1.62"]
    SW -->|"CROUCHING"| S2["SNEAK_HEAD<br/>0.6×1.5，眼高 1.27"]
    SW -->|"SWIMMING / FALL_FLYING / SPIN_ATTACK"| S3["PRONE_HEAD + 0.3 × 朝向水平偏移<br/>0.6×0.6，眼高 0.4"]
    SW -->|"SLEEPING"| S4["SLEEPING + 0.12 × 床 FACING 偏移<br/>0.2×0.2，眼高 0.2"]
    SW -->|"SITTING"| S5["STAND_HEAD<br/>26.3+ 坐垫是骑乘，仍为 STANDING"]
    SW -->|"DYING"| S6["零体积盒 → 永不爆头"]
```

|姿势|原版碰撞箱|眼高|相对眼睛的爆头盒|水平偏移|说明|
|---|---|---|---|---|---|
|`STANDING`|0.6×1.8|1.62|`[-0.301, -0.271, -0.301] ~ [0.301, 0.181, 0.301]`|无|头高定为 0.45 = 0.27 + 0.18|
|`CROUCHING`|0.6×1.5|1.27|`[-0.301, -0.221, -0.301] ~ [0.301, 0.231, 0.301]`|无|头高定为 0.45 = 0.23 + 0.22|
|`SWIMMING` / `FALL_FLYING` / `SPIN_ATTACK`|0.6×0.6|0.4|`[-0.301, -0.251, -0.301] ~ [0.301, 0.201, 0.301]`|沿 `directionFromRotation(0, yRot)` 水平移动 0.3|CGC 趴姿使用 `Pose.SWIMMING`（`setForcedPose`）；三者共用同一盒，让后部命中不算爆头|
|`SLEEPING`|0.2×0.2（床 HEAD 方块中心）|0.2|`[-0.235, -0.435, -0.235] ~ [0.235, 0.035, 0.235]`|沿床 `getBedOrientation()` 的 FACING 水平移动 0.12；方向为 `null` 或竖直时不移动|眼睛在碰撞箱顶面；躺姿头部为 8px 头立方 ×0.9375 ≈ 0.469 的立方体，中心在眼睛下方 0.2；渲染往脚方向平移 1.52，头沿床 FACING 约 +0.12|
|`SITTING`|回退 STANDING（0.6×1.8）|1.62|同 `STAND_HEAD`|无|[26.3, ) 坐垫（Cushion）是骑乘：`Entity#startRiding` 设为 STANDING，位置被乘员/载具挂点下沉 0.35（0.6 − 0.25），头顶在坐垫上方约 1.45（模型约 1.53），相对眼睛与站立一致；强行设为 SITTING 时原版尺寸和眼高也回退站姿|
|`DYING`|0.2×0.2|1.62|零体积 `AABB(0,0,0,0,0,0)`|无|眼睛仍在站立高度，但盒不含任何点，死亡姿势无爆头|
|其余（`LONG_JUMPING` 等未列出）|—|—|同 `STAND_HEAD`|无|玩家不会进入这些姿势，回退站立|

> 玩家爆头盒是玩法设计值而非视觉头模型：
> - 整体 32px 高里取头 8px ≈ 25%，以站立 1.8 × 25% ≈ 0.45 作为头高
> - 趴/鞘翅/旋转攻击把盒朝 `yRot` 前移 0.3 让后部攻击不爆头
> - 不处理实体缩放模组。
