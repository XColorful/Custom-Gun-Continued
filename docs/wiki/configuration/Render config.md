[English](#English)

# 渲染配置
> wiki 版本：`26.12.43.2`.20

路径：`render`
- `GunLodRenderDistance`（整数）：远距离模型显示距离，设为0则始终显示
- `DisableGunTilting`（bool）：是否禁止蹲下时倾斜枪械
- `EnableFirstPersonBulletTracer`（bool）：是否渲染第一人称曳光弹轨迹
- `RenderFirstPersonArmor`（bool）：是否渲染第一人称手臂盔甲
- `RenderFirstPersonInvisibleArm`（bool）：是否在隐身状态下渲染第一人称手臂
- `ReplaceVanillaCrosshair`（bool）：持枪时是否替换原版准心
- `CrosshairType`（枚举）：持枪时的准星样式
	- `DEFAULT`
	- `BLANK`
	- `EMPTY`
	- `DOT_1`
	- `CIRCLE_1`、`CIRCLE_2`、`CIRCLE_3`
	- `CROSS_1`、`CROSS_2`、`CROSS_3`、`CROSS_4`、`CROSS_5`、`CROSS_6`
	- `LINE_1`、`LINE_2`、`LINE_3`
	- `SQUARE_1`、`SQUARE_2`、`SQUARE_3`、`SQUARE_4`、`SQUARE_5`、`SQUARE_6`
	- `TRIDENT_1`、`TRIDENT_2`
- `EnableGunHUD`（bool）：是否显示枪械HUD
- `KeepDisplayGunHUD`（bool）：是否持续显示枪械HUD
- `ForceDisplayGunHUD`（bool）：是否强制显示枪械HUD
- `EnableShooterOperationHUD`（bool）：是否显示射手操作HUD
- `GunDescriptionWidth`（int）：物品提示框中每行枪械描述的最大宽度
- `AppendResourceLocationInTooltip`（bool）：是否在提示框枪包信息后附加显示资源位置
- `HideSurroundingGun`（bool）：是否隐藏副手及快捷栏枪械
- `RenderAimTrajectory`（bool）：是否在旁观模式渲染玩家瞄准弹道
- `AlwaysRenderAimTrajectory`（bool）：是否在未按住“高亮玩家（旁观者）”按键时也渲染瞄准弹道
- `EnableLaserFadeOut`（bool）：是否对激光应用淡出效果
- `BulletHoleParticleLife`（整数）：弹孔粒子存在时间（tick）
- `BulletHoleParticleFadeThreshold`（浮点，0.0~1.0）：弹孔粒子渲染淡出阈值
- `DisableMovementAttributeFov`（bool）：持枪时禁用移动速度属性对FOV的影响
```toml
[render]
	GunLodRenderDistance = 0
	DisableGunTilting = true
	EnableFirstPersonBulletTracer = true
	RenderFirstPersonArmor = true
	RenderFirstPersonInvisibleArm = false
	ReplaceVanillaCrosshair = true
	CrosshairType = "DEFAULT"
	EnableGunHUD = true
	KeepDisplayGunHUD = false
	ForceDisplayGunHUD = true
	EnableShooterOperationHUD = true
	GunDescriptionWidth = 180
	AppendResourceLocationInTooltip = true
	HideSurroundingGun = true
	RenderAimTrajectory = true
	AlwaysRenderAimTrajectory = false
	EnableLaserFadeOut = true
	BulletHoleParticleLife = 400
	BulletHoleParticleFadeThreshold = 0.98
	DisableMovementAttributeFov = true
```

# English
> wiki version: `26.12.43.2`.20

Path: `render`
- `GunLodRenderDistance` (integer): How far to display the LOD model, 0 means always display
- `DisableGunTilting` (bool): Whether to disable gun tilting while crouching
- `EnableFirstPersonBulletTracer` (bool): Whether to render the first-person bullet tracer
- `RenderFirstPersonArmor` (bool): Whether to render first-person arm armor
- `RenderFirstPersonInvisibleArm` (bool): Whether to render the first-person arm while invisible
- `ReplaceVanillaCrosshair` (bool): Whether to replace the vanilla crosshair when holding a gun
- `CrosshairType` (enum): The crosshair when holding a gun
	- `DEFAULT`
	- `BLANK`
	- `EMPTY`
	- `DOT_1`
	- `CIRCLE_1`, `CIRCLE_2`, `CIRCLE_3`
	- `CROSS_1`, `CROSS_2`, `CROSS_3`, `CROSS_4`, `CROSS_5`, `CROSS_6`
	- `LINE_1`, `LINE_2`, `LINE_3`
	- `SQUARE_1`, `SQUARE_2`, `SQUARE_3`, `SQUARE_4`, `SQUARE_5`, `SQUARE_6`
	- `TRIDENT_1`, `TRIDENT_2`
- `EnableGunHUD` (bool): Whether to display the gun's HUD
- `KeepDisplayGunHUD` (bool): Whether to keep the gun's HUD displayed
- `ForceDisplayGunHUD` (bool): Whether to force the gun's HUD to be displayed
- `EnableShooterOperationHUD` (bool): Whether to display the shooter operation's HUD
- `GunDescriptionWidth` (int): The maximum width of each line of the gun description in the item tooltip
- `AppendResourceLocationInTooltip` (bool): Whether to append resource location after gunpack information in tooltips
- `HideSurroundingGun` (bool): Whether to hide offhand and hotbar guns
- `RenderAimTrajectory` (bool): Whether to render player aim trajectory in spectator mode
- `AlwaysRenderAimTrajectory` (bool): Whether to also render aim trajectory when the "Highlight Players (Spectators)" key is not held
- `EnableLaserFadeOut` (bool): Whether to apply fadeout effect on the laser beam
- `BulletHoleParticleLife` (integer): The existence time of bullet hole particles, in ticks
- `BulletHoleParticleFadeThreshold` (float, 0.0~1.0): The threshold for fading out when rendering bullet hole particles
- `DisableMovementAttributeFov` (bool): Disable the FOV effect from the movement speed attribute while holding a gun
```toml
[render]
	GunLodRenderDistance = 0
	DisableGunTilting = true
	EnableFirstPersonBulletTracer = true
	RenderFirstPersonArmor = true
	RenderFirstPersonInvisibleArm = false
	ReplaceVanillaCrosshair = true
	CrosshairType = "DEFAULT"
	EnableGunHUD = true
	KeepDisplayGunHUD = false
	ForceDisplayGunHUD = true
	EnableShooterOperationHUD = true
	GunDescriptionWidth = 180
	AppendResourceLocationInTooltip = true
	HideSurroundingGun = true
	RenderAimTrajectory = true
	AlwaysRenderAimTrajectory = false
	EnableLaserFadeOut = true
	BulletHoleParticleLife = 400
	BulletHoleParticleFadeThreshold = 0.98
	DisableMovementAttributeFov = true
```
