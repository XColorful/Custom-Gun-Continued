[English](#English)

# 杂项配置
> wiki 版本：`26.11.39`.3

路径：`other`
- `ServerHitboxOffset`（浮点）：服务端碰撞箱偏移（如果碰撞箱靠前则填入负数）
- `ServerHitboxLatencyFix`（bool）：服务端碰撞箱延迟修复
- `ServerHitboxLatencyMaxSaveMs`（浮点，≥250.0）：服务端碰撞箱延迟修复保存的最大延迟（毫秒）
- `TryLegacyPackTransformation`：是否尝试自动变换旧枪包
- `EnableScopeZeroingInference`：是否自动推断[配件数据](https://github.com/XColorful/Custom-Gun-Continued/wiki/Attachment-data)瞄具归零
```toml
[other]
	ServerHitboxOffset = 3.0
	ServerHitboxLatencyFix = true
	ServerHitboxLatencyMaxSaveMs = 1000.0
	TryLegacyPackTransformation = true
	EnableScopeZeroingInference = true
```

# English
> wiki version: `26.11.39`.3

Path: `other`
- `ServerHitboxOffset` (float): Server hitbox offset (If the hitbox is ahead, fill in a negative number)
- `ServerHitboxLatencyFix` (bool): Server hitbox latency fix
- `ServerHitboxLatencyMaxSaveMs` (float, ≥250.0): The maximum latency (in milliseconds) for the server hitbox latency fix saved
- `TryLegacyPackTransformation`: Whether to try automatically transforming legacy gun packs
- `EnableScopeZeroingInference`: Whether to automatically infer [Attachment data](https://github.com/XColorful/Custom-Gun-Continued/wiki/Attachment-data#English) scope zeroing
```toml
[other]
	ServerHitboxOffset = 3.0
	ServerHitboxLatencyFix = true
	ServerHitboxLatencyMaxSaveMs = 1000.0
	TryLegacyPackTransformation = true
	EnableScopeZeroingInference = true
```
