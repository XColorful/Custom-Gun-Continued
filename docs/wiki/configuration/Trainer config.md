[English](#English)

# 训练配置
> wiki 版本：`26.12.43.2`.2

路径：`trainer`
- `EnableZeroingZone`（bool）：是否启用归零圈渲染
- `SphereZeroingZone`（bool）：用球代替圆柱渲染归零圈。球边界为精确的归零距离，而圆柱则固定水平距离。
- `ZeroingZoneTransparency`（浮点，0.0~1.0）：归零圈最大不透明度
- `EnableHeadshotHitbox`（bool）：是否启用爆头框渲染
- `EnableAllHeadshotHitbox`（bool）：是否渲染全部实体的爆头框，禁用时仅渲染玩家。在没有额外配置的情况下，默认仅玩家有爆头框，推荐关闭。
- `HeadshotHitboxTransparency`（浮点，0.0~1.0）：爆头框最大不透明度
```toml
[trainer]
	EnableZeroingZone = true
	SphereZeroingZone = false
	ZeroingZoneTransparency = 0.25
	EnableHeadshotHitbox = false
	EnableAllHeadshotHitbox = false
	HeadshotHitboxTransparency = 0.25
```

# English
> wiki version: `26.12.43.2`.2

Path: `trainer`
- `EnableZeroingZone` (bool): Whether to enable zeroing zone rendering
- `SphereZeroingZone` (bool): Render the zeroing zone as a sphere instead of a cylinder. The sphere's boundary is the exact zeroing distance, while the cylinder is a fixed horizontal distance.
- `ZeroingZoneTransparency` (float, 0.0~1.0): Maximum opacity of the zeroing zone
- `EnableHeadshotHitbox` (bool): Whether to enable headshot hitbox rendering
- `EnableAllHeadshotHitbox` (bool): Whether to render headshot hitboxes for all entities; when disabled, only players are rendered. Without additional configuration, only players have headshot hitboxes by default; disabling is recommended
- `HeadshotHitboxTransparency` (float, 0.0~1.0): Maximum opacity of the headshot hitbox
```toml
[trainer]
	EnableZeroingZone = true
	SphereZeroingZone = false
	ZeroingZoneTransparency = 0.25
	EnableHeadshotHitbox = false
	EnableAllHeadshotHitbox = false
	HeadshotHitboxTransparency = 0.25
```
