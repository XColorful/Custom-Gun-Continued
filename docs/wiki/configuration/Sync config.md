[English](#English)

# 同步配置
> wiki 版本：`26.12.43.2`.19

## 交互键

路径：`interact_key`
- `InteractKeyWhitelistBlocks`（字符串列表）：按下交互键时允许交互的白名单方块
- `InteractKeyWhitelistEntities`（字符串列表）：按下交互键时允许交互的白名单实体
- `InteractKeyBlacklistBlocks`（字符串列表）：按下交互键时阻止交互的黑名单方块
- `InteractKeyBlacklistEntities`（字符串列表）：按下交互键时阻止交互的黑名单实体
```toml
[interact_key]
	InteractKeyWhitelistBlocks = []
	InteractKeyWhitelistEntities = []
	InteractKeyBlacklistBlocks = []
	InteractKeyBlacklistEntities = []
```

## 基础系数

路径：`base_multiplier`
- `ProjectileSpeedMultiplier`（浮点，0.01~20.0）：所有枪射物速度数值乘以该系数
- `DamageBaseMultiplier`（浮点，≥0.0）：所有基础伤害数值乘以该系数
- `ArmorIgnoreBaseMultiplier`（浮点，≥0.0）：所有穿甲伤害数值乘以该系数
- `HeadshotBaseMultiplier`（浮点，≥0.0）：所有爆头伤害数值乘以该系数
- `WeightSpeedMultiplier`（浮点，≥0.0）：每公斤重量减少的速度百分比
```toml
[base_multiplier]
	ProjectileSpeedMultiplier = 1.0
	DamageBaseMultiplier = 1.0
	ArmorIgnoreBaseMultiplier = 1.0
	HeadShotBaseMultiplier = 1.0
	WeightSpeedMultiplier = 0.015
```

## 杂项

路径：`misc`
- `HeadshotAABB`（字符串列表）：实体爆头判定碰撞箱。格式：`minecraft:herobrine [-0.301, -0.271, -0.301, 0.301, 0.181, 0.301]`。
- `HideEntityHitbox`（bool）：是否隐藏有碰撞箱历史的实体的碰撞箱
- `AmmoBoxStackSize`（整数，≥1）：子弹盒可容纳的子弹最大堆叠数
- `EnableProne`（bool）：是否允许玩家使用趴下功能
- `EnablePronePitch`（bool）：是否启用趴姿俯仰角限制
- `MaxPronePitch`（浮点，≤90.0）：趴姿时允许的最大俯仰角
- `MinPronePitch`（浮点，≥-90.0）：趴姿时允许的最小俯仰角
- `EnableSprintWhileShooting`（bool）：是否允许射击时冲刺
- `EnableSprintWhileAiming`（bool）：是否允许瞄准时冲刺
- `EnableSprintWhileReloading`（bool）：是否允许装弹时冲刺
- `EnableRangefinder`（bool）：是否允许本地射击测距
- `EnableHeadshotTrainer`（bool）：是否允许爆头训练
- `EnableAimTrajectory`（bool）：是否允许本地渲染瞄准弹道
- `ServerShootNetworkCheck`（bool）：[调试] 是否在服务端执行射击时的网络校验
- `ServerShootCooldownCheck`（bool）：[调试] 是否在服务端执行射击冷却校验
```toml
[misc]
	HeadShotAABB = []
    HideEntityHitbox = false
	AmmoBoxStackSize = 3
	EnableProne = true
	EnablePronePitch = true
	MaxPronePitch = 25.0
	MinPronePitch = -20.0
	EnableSprintWhileShooting = true
	EnableSprintWhileAiming = false
	EnableSprintWhileReloading = false
	EnableRangefinder = true
	EnableHeadshotTrainer = true
	EnableAimTrajectory = true
	ServerShootNetworkCheck = true
	ServerShootCooldownCheck = true
```

# English
> wiki version: `26.12.43.2`.19

## Interact Key

Path: `interact_key`
- `InteractKeyWhitelistBlocks` (string list): Whitelist blocks that can be interacted with when the interact key is pressed
- `InteractKeyWhitelistEntities` (string list): Whitelist entities that can be interacted with when the interact key is pressed
- `InteractKeyBlacklistBlocks` (string list): Blacklist blocks that cannot be interacted with when the interact key is pressed
- `InteractKeyBlacklistEntities` (string list): Blacklist entities that cannot be interacted with when the interact key is pressed
```toml
[interact_key]
	InteractKeyWhitelistBlocks = []
	InteractKeyWhitelistEntities = []
	InteractKeyBlacklistBlocks = []
	InteractKeyBlacklistEntities = []
```

## Base Multiplier

Path: `base_multiplier`
- `ProjectileSpeedMultiplier` (float, 0.01~20.0): All gun projectile speed are multiplied by this factor
- `DamageBaseMultiplier` (float, ≥0.0): All base damage numbers are multiplied by this factor
- `ArmorIgnoreBaseMultiplier` (float, ≥0.0): All armor ignore damage numbers are multiplied by this factor
- `HeadshotBaseMultiplier` (float, ≥0.0): All head shot damage numbers are multiplied by this factor
- `WeightSpeedMultiplier` (float, ≥0.0): The movement speed will decrease per kg of weight
```toml
[base_multiplier]
	ProjectileSpeedMultiplier = 1.0
	DamageBaseMultiplier = 1.0
	ArmorIgnoreBaseMultiplier = 1.0
	HeadShotBaseMultiplier = 1.0
	WeightSpeedMultiplier = 0.015
```

## Misc

Path: `misc`
- `HeadshotAABB` (string list): The entity's head hitbox during the headshot. Format: `minecraft:herobrine  [-0.301, -0.271, -0.301, 0.301, 0.181, 0.301]`.
- `HideEntityHitbox` (bool): Whether to hide the collision box of entities with hitbox history
- `AmmoBoxStackSize` (integer, ≥1): The maximum stack size of ammo that the ammo box can hold
- `EnableProne` (bool): Whether players are allowed to use the prone feature
- `EnablePronePitch` (bool): Whether to enable pitch angle limits while prone
- `MaxPronePitch` (float, ≤90.0): The maximum allowed pitch angle while prone
- `MinPronePitch` (float, ≥-90.0): The minimum allowed pitch angle while prone
- `EnableSprintWhileShooting` (bool): Whether to allow sprinting while shooting
- `EnableSprintWhileAiming` (bool): Whether to allow sprinting while aiming
- `EnableSprintWhileReloading` (bool): Whether to allow sprinting while reloading
- `EnableRangefinder` (bool): Whether to allow local shooting distance measurement
- `EnableHeadshotTrainer` (bool): Whether to allow the headshot trainer feature
- `EnableAimTrajectory` (bool): Whether to allow local aim trajectory rendering
- `ServerShootNetworkCheck` (bool): [Debug] Do server-side network check while shooting
- `ServerShootCooldownCheck` (bool): [Debug] Do server-side shoot cooldown check
```toml
[misc]
	HeadShotAABB = []
    HideEntityHitbox = false
	AmmoBoxStackSize = 3
	EnableProne = true
	EnablePronePitch = true
	MaxPronePitch = 25.0
	MinPronePitch = -20.0
	EnableSprintWhileShooting = true
	EnableSprintWhileAiming = false
	EnableSprintWhileReloading = false
	EnableRangefinder = true
	EnableHeadshotTrainer = true
	EnableAimTrajectory = true
	ServerShootNetworkCheck = true
	ServerShootCooldownCheck = true
```
