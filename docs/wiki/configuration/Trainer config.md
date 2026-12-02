[English](#English)

# 训练配置
> wiki 版本：`26.11.39`.1

路径：`trainer`
- `EnableZeroingZone`（bool）：是否启用归零圈渲染
- `SphereZeroingZone`（bool）：用球代替圆柱渲染归零圈。球边界为精确的归零距离，而圆柱则固定水平距离。
- `ZeroingZoneTransparency`（浮点，0.0~1.0）：归零圈最大不透明度
```toml
[trainer]
	EnableZeroingZone = true
	SphereZeroingZone = false
	ZeroingZoneTransparency = 0.25
```

# English
> wiki version: `26.11.39`.1

Path: `trainer`
- `EnableZeroingZone` (bool): Whether to enable zeroing zone rendering
- `SphereZeroingZone` (bool): Render the zeroing zone as a sphere instead of a cylinder. The sphere's boundary is the exact zeroing distance, while the cylinder is a fixed horizontal distance.
- `ZeroingZoneTransparency` (float, 0.0~1.0): Maximum opacity of the zeroing zone
```toml
[trainer]
	EnableZeroingZone = true
	SphereZeroingZone = false
	ZeroingZoneTransparency = 0.25
```
