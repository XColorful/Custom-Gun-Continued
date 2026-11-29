[English](#English)

# 调试指令
> wiki 版本：`26.11.39`.8

## 服务端指令

### 设置调试模式
> _/customgun debug [enable]_

开启或关闭调试模式
- `enable`（bool）：调试模式开关

### 测试IO
> _/customgun debug testIO [lenient]_

测试JSON输入/输出序列化
- `lenient`（bool）：是否宽松模式

### 测试枪械数据
> _/customgun debug testGunData [rl]_

测试读取指定枪械数据并输出到文件
- `rl`（字符串）：枪械数据的ResourceLocation

### 导出全部数据
> _/customgun debug testAllData [indent] [path]_

将所有已加载的数据包导出到指定路径
- `indent`（整数）：JSON缩进空格数
- `path`（字符串）：导出目录路径

### 测试Mixin
> _/customgun debug mixinTest [target]_

验证Mixin是否正确应用
- `target`（字面量）：测试目标，可选值为`ILivingShooter`、`GunProjectile`、`IEntityHitboxHistory`

### 测试配方
> _/customgun debug testAllRecipes_

测试已加载的自定义配方的合成物品

### 展示弹匣子弹
> _/customgun debug showMagAmmo_

查看当前手持枪械子弹

### 设置弹匣子弹
> _/customgun debug setMagAmmo [ammo]_

设置当前手持枪械子弹

## 客户端指令

### 测试声音文件
> _/customgun debug testGetSound [rl]_

测试指定声音文件是否可被资源管理器加载
- `rl`（字符串）：声音文件的ResourceLocation

### 测试客户端Mixin
> _/customgun debug clientMixinTest [target]_

验证客户端Mixin是否正确应用
- `target`（字面量）：测试目标，可选值为`IAnimateGeoItem`

### 启用静态烘焙
> _/customgun debug enableStaticBake [bool]_

若画面异常，可以关闭该功能
- `bool`（bool）：是否启用静态烘焙

### 启用装弹动画调试测试
> _/customgun debug enableReloadAnimationDebugTest [bool]_

- `bool`（bool）：是否为调试键启用装弹动画测试

### 启用枪械物品姿势修正
> _/customgun debug enableGunItemPoseCorrection [bool]_

- `bool`（bool）：是否在第三人称渲染启用手持枪械物品朝向修正

# English
> wiki version: `26.11.39`.8

## Server command

### Set debug mode
> _/customgun debug [enable]_

Enable or disable debug mode
- `enable` (bool): Debug mode toggle

### Test IO
> _/customgun debug testIO [lenient]_

Test JSON input/output serialization
- `lenient` (bool): Lenient mode

### Test gun data
> _/customgun debug testGunData [rl]_

Read specified gun data and output to file
- `rl` (string): ResourceLocation of the gun data

### Export all data
> _/customgun debug testAllData [indent] [path]_

Export all loaded data packs to the specified path
- `indent` (integer): Number of JSON indent spaces
- `path` (string): Export directory path

### Test Mixin
> _/customgun debug mixinTest [target]_

Verify that Mixin is correctly applied
- `target` (literal): Test target, options are `ILivingShooter`, `GunProjectile`, `IEntityHitboxHistory`

### Test recipes
> _/customgun debug testAllRecipes_

Test the crafted items from loaded custom recipes.

### Show magazine ammo
> _/customgun debug showMagAmmo_

View the ammo of the currently held gun.

### Set magazine ammo
> _/customgun debug setMagAmmo [ammo]_

Set the ammo of the currently held gun.

## Client command

### Test sound file
> _/customgun debug testGetSound [rl]_

Test whether the specified sound file can be loaded by the resource manager
- `rl` (string): ResourceLocation of the sound file

### Test client Mixin
> _/customgun debug clientMixinTest [target]_

Verify that client Mixin is correctly applied
- `target` (literal): Test target, options are `IAnimateGeoItem`

### Enable static bake
> _/customgun debug enableStaticBake [bool]_

Disable this feature if rendering is abnormal
- `bool` (bool): Whether to enable static bake

### Enable reload animation debug test
> _/customgun debug enableReloadAnimationDebugTest [bool]_

- `bool` (bool): Whether to enable reload animation test for debug key

### Enable gun item pose correction
> _/customgun debug enableGunItemPoseCorrection [bool]_

- `bool` (bool): Whether to enable held gun item orientation correction in third-person rendering
