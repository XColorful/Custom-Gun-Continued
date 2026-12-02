[English](#English)

# 子弹配置
> wiki 版本：`26.11.39`.7

路径：`ammo`
- `PassThroughBlocks`（字符串列表）：子弹可穿透的方块
- `DestroyGlass`（bool）：子弹是否能破坏[玻璃](https://github.com/XColorful/Custom-Gun-Continued/wiki/Glass-block)
- `IgniteBlock`（bool）：子弹是否能点燃方块
- `IgniteEntity`（bool）：子弹是否能点燃实体
- `ExplosiveAmmoDestroysBlock`（bool）：具有爆炸属性的子弹是否能破坏方块
- `ExplosiveAmmoFire`（bool）：具有爆炸属性的子弹是否能点燃周围
- `ExplosiveAmmoKnockBack`（bool）：具有爆炸属性的子弹是否能造成击退
- `ExplosiveAmmoVisibleDistance`（整数）：爆炸效果可视距离
```toml
[ammo]
	PassThroughBlocks = []
	DestroyGlass = true
	IgniteBlock = true
	IgniteEntity = true
	ExplosiveAmmoDestroysBlock = true
	ExplosiveAmmoFire = false
	ExplosiveAmmoKnockBack = true
	ExplosiveAmmoVisibleDistance = 192
```

# English
> wiki version: `26.11.39`.7

Path: `ammo`
- `PassThroughBlocks` (string list): Blocks that the ammo can pass through
- `DestroyGlass` (bool): Whether ammo can break [glass](https://github.com/XColorful/Custom-Gun-Continued/wiki/Glass-block#English)
- `IgniteBlock` (bool): Whether ammo can ignite blocks
- `IgniteEntity` (bool): Whether ammo can ignite entities
- `ExplosiveAmmoDestroysBlock` (bool): Whether ammo with explosive properties can break blocks
- `ExplosiveAmmoFire` (bool): Whether ammo with explosive properties can set the surroundings on fire
- `ExplosiveAmmoKnockBack` (bool): Whether ammo with explosive properties can add knockback effect
- `ExplosiveAmmoVisibleDistance` (integer): The distance at which the explosion effect can be seen
```toml
[ammo]
	PassThroughBlocks = []
	DestroyGlass = true
	IgniteBlock = true
	IgniteEntity = true
	ExplosiveAmmoDestroysBlock = true
	ExplosiveAmmoFire = false
	ExplosiveAmmoKnockBack = true
	ExplosiveAmmoVisibleDistance = 192
```
