### 26.12

#### 26.12.43.2
美术：
- 修复配方过滤数据旧目录名
- 枪械显示、子弹显示中子弹粒子支持粒子参数
- `particle_location`新字段名为`particle_option`

开发者：
- 修复`ColorUtils.ARGB32#toAlpha`

#### 26.12.43.1
开发者：
- 添加跨版本统一的`ItemTransform`解析

#### 26.12.43
- 修复内置 ItemPhysic 兼容未识别 [ItemPhysicLite](https://github.com/CreativeMD/ItemPhysicLite)

26.4neoforge：
- 更新非内置 Iris Shader 兼容

#### 26.12.42
- 修复模组加载时异常或进行资源包兼容性检查时的提前崩溃
- 添加渲染配置`RenderFirstPersonArmor`
- 默认渲染第一人称手臂盔甲

添加内置 [ItemPhysic](https://github.com/CreativeMD/ItemPhysic) 兼容：
- 枪械、配件、子弹物品掉落物实体始终修正为正常平放姿态

添加非内置 [First-person Model](https://github.com/tr7zw/FirstPersonModel) 兼容：
- 需单独安装 [CGC Compat: FpModel](https://github.com/XColorful/CGC-Compat-FpModel) 或自行实现

26.4neoforge：
- 更新至 NeoForge 26.4.0.25-beta
- 修复在 OpenGL/Vulkan 下瞄具渲染异常

美术：
- 模组内置 ItemPhysic 兼容统一取模型`0 0 0`为原点，不使用模型`ground`组定位

开发者：
- 添加内置兼容成功加载的日志
- 可以通过`ItemPhysicCompat#setAvailable`关闭内置 ItemPhysic 兼容并自行实现，注意源码中对各版本实现差异的 Javadoc

#### 26.12.41.3
- 将许可证文件一并打包到构建生成的 JAR 文件中

开发者：
- 添加非内置 First-person Model 兼容

#### 26.12.41.2
26.4neoforge：
- 更新至 NeoForge 26.4.0.16-beta

#### 26.12.41.1
26.4neoforge：
- 26.4渲染改动较大，瞄具遮罩准心暂时不可用

#### 26.12.41
26.2neoforge+：
- 在模组列表侧边栏添加模组图标（常青土豆枪）

#### 26.12.40
- 手持枪械时使用原版弩手臂姿势
- 添加调试指令禁用枪械物品姿势修正
- 添加渲染配置`HideSurroundingGun`
- 默认隐藏副手及快捷栏枪械
- 子弹配置`GlobalBulletSpeedModifier`移至同步配置`ProjectileSpeedMultiplier`

添加瞄具归零：
- 添加客户端按键绑定`增加归零距离`/`减少归零距离`
- 内置枪械HUD添加归零距离
- 添加杂项配置`TryLegacyPackTransformation`、`EnableScopeZeroingInference`
- 默认自动推断配件数据的瞄具归零
- 添加[训练配置](https://github.com/XColorful/Custom-Gun-Continued/wiki/Trainer-config)`EnableZeroingZone`、`SphereZeroingZone`、`ZeroingZoneTransparency`
- 默认启用归零圈渲染

添加内置[Entity Model Features](https://github.com/Traben-0/Entity_Model_Features)兼容：
- 在第一人称取消 Entity Model Features 手臂动画
- 副手枪械判定为未手持物品
- 26.2+ 额外渲染一次不可见手臂

美术：
- 添加占位符`%local_zeroing%`、`%zeroing%`
- 瞄具数据已从[配件显示](https://github.com/XColorful/Custom-Gun-Continued/wiki/Attachment-display)移至[配件数据](https://github.com/XColorful/Custom-Gun-Continued/wiki/Attachment-data)，客户端优先使用[配件显示](https://github.com/XColorful/Custom-Gun-Continued/wiki/Attachment-display)
- [配件数据](https://github.com/XColorful/Custom-Gun-Continued/wiki/Attachment-data)添加`scope_zeroing`
- wiki 添加[瞄具取景说明](https://github.com/XColorful/Custom-Gun-Continued/wiki/Scope-framing-introduction)

1.20.4neoforge：
- 修复装弹时与服务器断开连接

26.2+：
- 修复枪口火焰、抛壳渲染不可见

网络：
- 更新网络协议版本至`40`，与旧版本无法进行网络连接

开发者：
- 已弃用内置射手动画器`DefaultShooterAnimator`
- 使用`AttachmentData#getScopeData()`代替`AttachmentDisplay#`
- 添加`AttachmentProperty#SCOPE_ZEROING_INDEX`，使用`AttachmentProperty`的代码可能需要重新编译

### 26.11

#### 26.11.39
- 修复`26.11.37`引入的配件修饰`unique_multiplier`计算问题
- 添加配件数据`weight_modifier`的向后兼容
- 添加配件数据`ads`的向后兼容
- 添加配件数据`recoil_data`的向后兼容
- 修复配件数据`effective_range`读取

#### 26.11.38
- 瞄准、射击、装弹时禁用装配
- 修复内置射手动画器在越肩视角自由视角下手臂仍转向
- 修复瞄准、射击、装弹时叠加疾跑动画
- 添加枪械显示`surround_display_by_hotbar`默认值的向后兼容
- 本地射手操作添加充能锁检查
- 添加资源配置`IgnoreVanillaPackCompatibility`
- 默认对枪包忽略原版资源包兼容性警告

美术：
- 瞄准、射击、装弹时将动画状态机冲刺信号降级为移动信号

1.21.11+：
- 修复对空配方的日志警告

26.1.x+：
- 加载配方异常不再导致数据包加载失败

26.3：
- 修复多个空配方导致数据包加载失败

网络：
- 更新网络协议版本至`38`，与旧版本无法进行网络连接

#### 26.11.37
- 修复半自动射击模式射击后点击左键误触发按键配置`ShootToReload`
- 添加射手配置`EnableWeightModifier`，默认不启用枪械重量对移速的影响
- 同步配置`WeightSpeedMultiplier`最小值提高至0
- 添加配件数据`weight`的向后兼容
- 添加配件显示`scopeViewFov`的额外向后兼容

修复重载数据包/资源包时错误地读取客户端侧缓存（已知潜在问题 #40）：
- 修复单人游戏配件修饰缓存未参与服务端侧计算
- 修复单人游戏枪械排序缓存为空
- 修复单人游戏配件可装性缓存取到空枪械排序缓存

数据包：
- 独立乘算操作对齐原版语义，涉及所有`unique_multiplier`/`multiplier`字段
- 现在`unique_multiplier`为0时对应乘算1（之前为0），因此修复了数值偏小的问题
- 未对此专门更改过的旧枪包不受影响

开发者：
- `GunItem`不再重载`IForgeItem#onEntitySwing`为`true`
- 第一人称完全接管动画，第三人称由`InteractKey`取消摆手
- 不影响原行为

#### 26.11.36.1
26.2+：
- 修复启用Vulkan时打开装配界面会崩溃（#99）

#### 26.11.36
引入静态烘焙和脏子树优化：
- 静态展示与第一人称改用烘焙网格，只在动画改动时重新生成对应部分
- 测试枪械渲染帧时间减少约 74.5%，渲染性能提升约 3.92 倍
- 添加调试键记录渲染测试，在游戏目录生成`customgun-render-profile.txt`
- 添加调试指令`/customgun debug enableStaticBake [bool]`
- 添加调试指令`/customgun debug enableReloadAnimationDebugTest [bool]`

美术：
- 性能主要取决于会动的组带着多少 cube 一起动：跟着动的那部分每帧都要重新生成，越少越省
- 整枪动画务必写在根节点`root`上：根节点的状态特殊处理，不会使整枪重新渲染
- 不同动画尽量复用同一个组：每让一个组动起来，模型就会多分出一部分单独绘制（之后不会合并回去）

1.21.4+：
- 修复内置实体交互过滤标签

1.21.10+：
- 修复内置枪射物穿透方块标签

开发者：
- 修复在 Windows 编译时的中文编码问题

#### 26.11.35.1
如果游戏能正常启动，则不在影响范围内：
- 修复剩余的扩展模组在Forge并行加载机制下触发空指针异常

开发者：
- 统一`GunTooltip`、`AttachmentTooltip`、`AmmoTooltip`、`AmmoBoxTooltip`参数顺序
- 交互键过滤物品从`IGun`放宽为`IAnimationItem`
- `LocalShooterDraw`从`IGun`放宽为`IAnimationItem`
- `ModelObject`、`AnimatedModelObject`开放继承
- 26.2 第一人称手部渲染改用`HandRender#renderFirstPersonArm`

#### 26.11.35
- 枪射物伤害冷却改用原版标签`bypasses_cooldown`实现
- 开镜配置"Zoom"更名为"zoom"
- 对非多倍镜禁用鼠标滚轮缩放
- 在客户端缓存部分同步配置
- 添加重载指令翻译键

配置：
- 添加按键配置`AimSwitchToFirstPerson`、`RevertAimPerspective`、`HoldShootPreventBolt`、`ShootToReload`
- 默认在瞄准时切换到第一人称视角
- 默认在取消瞄准时恢复视角
- 默认按住射击键时不自动拉栓
- 默认在空仓状态下射击时触发换弹

1.21.6+：
- 修复开光影时瞄准镜准心跟雾重叠
- 修复 26.3 开光影时瞄准镜准心被雾遮挡

26.2+：
- 修复开光影时枪械模型文字渲染为黑色（Issue #84）

网络：
- 更新网络协议版本至`35`，与旧版本无法进行网络连接

开发者：
- 添加`ShooterSwitchAimEvent`，使用`CustomEventType`的代码可能需要重新编译

### 26.10

#### 26.10.34.1
26.3：
- 修复枪射物对生物的伤害冷却

#### 26.10.34
- 修复非滚轮切换物品时未刷新配件修饰缓存

26.2+：
- 添加非内置的Mixin注入点以修复第一人称材质和阴影渲染问题

#### 26.10.33
26.2+：
- 修复枪射物对吸收了方块的硫磺立方怪造成伤害

#### 26.10.32
- 枪械类别添加精确射手步枪
- 添加创造栏物品，使用资源位置`customguntab:{创造栏类别}_icon`（如`customguntab:ar_icon`）
- 枪械索引、子弹索引添加`hide_in_game`字段

修复：
- 修复物品在物品展示框渲染为物品栏贴图时水平镜像

开发者：
- 使用`GunCategory`的代码需要重新编译

#### 26.10.31
性能：
- 修复配件模型被渲染两遍

26.2+：
- 修复枪械模型文字未渲染
- 已知问题：开光影时枪械模型文字渲染为黑色（Issue #84）

#### 26.10.30
- 添加[射手配置](https://github.com/XColorful/Custom-Gun-Continued/wiki/Shooter-config)`CreativeModeInfiniteFeed`
- 添加同步配置`EnableSprintWhileShooting`、`EnableSprintWhileAiming`、`EnableSprintWhileReloading`
- 默认启用冲刺时射击
- 修复瞄准镜准心亮度被地形降低

1.21.6+：
- 修复枪械模型文本不再自动填充透明度

26.2+：
- 修复瞄准镜内激光未剔除
- 修复瞄准镜准心未照亮

开发者：
- 实现`ResourcePojo#copy`并替代手动复制

#### 26.10.29
1.21.4+：
- 修复`bypass_bullet`标签未生效

#### 26.10.28.2
如果游戏能正常启动，则不在影响范围内：
- 修复扩展模组在Forge并行加载机制下触发空指针异常

开发者：
- 直接使用`CustomGun#getXXX`而不需要自行传递平台兼容层接口

#### 26.10.28.1
开发者：
- 添加`INetworkCacheManager`
- 网络消息用`NetworkContext.direction()`代替`IMcLogicalSide`判断

#### 26.10.28
机制更新：
- 枪射物默认仅能破坏原版玻璃方块
- 枪射物默认穿透树叶、锁链、铁栏杆、梯子、红树根、脚手架
- 枪射物默认无法破坏物品展示框、画
- 第一人称隐藏自身背后枪械
- 客户端按键绑定支持修饰键
- 添加开镜配置`EnableScrollingZoom`、`ScrollingZoomCycle`、`InvertScrollingZoom`
- 瞄准时默认启用鼠标滚轮缩放
- 添加同步配置`EnablePronePitch`、`MaxPronePitch`、`MinPronePitch`

优化：
- 移除非玩家实体不必要的射手tick开销

修复：
- 修复跟部分光影使用时枪械实体引发的内存泄漏问题
- 修复开镜速度受帧率影响
- 修复持枪时仍然能右键交互

资源文件：
- 添加方块标签`glass_block.json`
- 添加`bypass_bullet`、`raytrace`标签

网络：
- 更新网络协议版本至`28`，与旧版本无法进行网络连接

开发者：
- 更新`ILivingShooter#zoom`
- `InputKey`无需手动检查修饰键，`InputKeyManager`已经代为检查
- 服务端`GunFireEvent`语义对齐客户端

#### 26.10.27
- 旁观模式禁用枪械HUD触发器
- 修复将左手设为主手时第三人称枪械渲染问题
- 修复手持非枪械物品冲刺时骑乘导致镜头FOV抖动问题
- 修复本地重建玩家后无法射击
- 修复切换到第三人称时未恢复镜头倾斜
- 添加渲染配置`GunDescriptionWidth`
- 减少物品提示框中枪械描述默认宽度
- 移除内置BCEL库

开发者：
- 更新`IMessage`接口

#### 26.10.26
添加内置[玩家救援](https://github.com/CreativeMD/PlayerRevive)兼容：
- 倒地状态禁用射击、近战、装弹、切换开火模式

1.20.4neoforge：
- 修复玩家重生时崩溃

26.3neoforge：
- 更新至 NeoForge 26.3.0.83

#### 26.10.25
- 修复枪械模型未渲染文本
- 添加内置占位符键`gun_ammo`、`local_shooter_name`
- 添加旧占位符键`ammo_count`、`player_name`

26.3neoforge：
- 更新至 NeoForge 26.3.0.58-beta
- 修复默认按键绑定问题

#### 26.10.24
- 数据包读取模组标签时按原版方式合并
- 修复[配件数据](https://github.com/XColorful/Custom-Gun-Continued/wiki/Attachment-data)潜在的RCE风险 #65

网络：
- 更新网络协议版本至`24`，与旧版本无法进行网络连接

#### 26.10.23
- 修复枪射物未对实体造成伤害
- 弃用内置的PlayerAnimator资源管理器（未使用）

### 26.9

#### 26.9.22
- 修复潜在的因配置导致的崩溃问题
- 修复列表类型配置项未保存
- 修复第一人称手臂旋转偏移5.7°
- 修复隐身时渲染第一人称手臂
- 添加渲染配置`RenderFirstPersonInvisibleArm`

1.20.1-1.21.1：
- 修复第一人称未渲染射手袖子

1.21.1forge：
- 修复修改配置时的崩溃问题

1.21.11+：
- 修复渲染激光的崩溃问题

#### 26.9.21
- 物品NBT缺失配件类型时，回退至配件索引所定义的

#### 26.9.20
26.2+：
- 修复Shoulder Surfing Reloaded兼容问题

#### 26.9.19.1
26.3neoforge：
- 更新至 NeoForge 26.3.0.16-beta

#### 26.9.19
- 首个正式发布版本
- 添加枪械显示默认动画向后兼容

1.21.10+：
- 修复生存模式换弹问题

### 0.0.x

#### 0.0.18
- 添加背包供弹类型
- 重做虚拟备弹机制
- 临时添加旧爆弹机制
- 限制枪射物最小穿透数为1
- 添加枪械配置`bypassGunFireConsumption`

客户端：
- 枪械HUD显示虚拟备弹
- 枪械HUD在背包供弹类型强制显示备弹
- 添加弹孔粒子

#### 0.0.17
- 添加内置第三人称射手生物动画
- 修复趴下时的俯仰角限制
- 修复视角摇晃对后坐力的影响
- 添加对不正确的配件显示`scopeViewIndex`的向后兼容

模组兼容：
- 对越肩视角应用后坐力
- 对越肩视角应用内置准心

网络：
- 更新网络协议版本至`17`，与旧版本无法进行网络连接

#### 0.0.16
- 移除部分配置项
- 调整默认配置值
- 添加同步配置`hideEntityHitbox`
- 修复渲染配置`GunLodRenderDistance`距离计算问题

1.20.2+neoforge：
- 修复Mixin配置导致的子弹堆叠和枪射物问题

1.21.1+：
- 修复开镜射击时枪械模型和枪射物渲染偏移

1.21.10+：
- 更正背部枪械渲染位置

26.2neoforge：
- 更新至 NeoForge 26.2.0.88

#### 0.0.15
- 修复专用服务器子弹堆叠数

1.21.1+
- 修复内置交互键过滤未生效

#### 0.0.14
- 添加原版伤害类型标签
- 修复其他玩家枪声的距离问题

1.21.1+
- 修复第一人称下枪射物渲染偏移

#### 0.0.13
- 枪射物最大渲染距离增加至 20 区块（320格）

修复：
- 修复安装扩容弹匣时的装弹数量
- 修复资源包脚本无限拉栓问题
- 修复资源包脚本递归射击问题
- 修复枪射物未渲染

向后兼容：
- 调整`枪械数据`对分裂子弹的伤害格式

#### 0.0.12
- 添加内置枪械HUD
- 添加内置射手操作HUD
- 添加内置交互键过滤

网络：
- 更新网络协议版本至`12`，与旧版本无法进行网络连接

修复：
- 防止鼠标点击关闭屏幕时走火
- 修复开火时切枪导致无法射击

#### 0.0.11
- 添加本地枪械操作的状态锁日志

1.20.2+
- 修复 Mixin 注入问题及1.21.4+无法使用 _/tp_

1.21.1+neoforge
- 修复配置修改后未保存

#### 0.0.10
- 添加枪械装弹、射击、过热机制
- 添加配件后坐力修饰
- 结合射手延迟计算枪射物位置
- 添加子弹物品最大堆叠数
- 修复资源包声音未播放
- 修复首次射击时间戳偏移问题
- 优化实体碰撞箱史存储

#### 0.0.9
- 修复登陆专用服务器时配方序列化导致断开连接
- 修复模组数据包配方未加载

向后兼容：
- 修复数据包脚本 API `getAttachment`未返回配件资源位置
- 资源包脚本 API 添加`isAiming`、`isOverHeat`
- 资源包脚本动画状态添加`INPUT_FIRE_SELECT`

#### 0.0.8
- 按装配键退出装配界面
- 内置原版渲染风格的准心
- 添加渲染配置`ReplaceVanillaCrosshair`
- 在装配界面隐藏内置准心
- 添加资源包脚本向后兼容性
- 添加`配件显示` scopeViewIndex 向后兼容
- 添加资源包材质资源位置向后兼容
- 同步配件修饰数据

枪械模组一定要渲染枪械：
- 在第一人称/第三人称渲染枪械
- 在GUI渲染枪械、配件、子弹物品

修复：
- 更正`枪械显示`子弹粒子校验
- 修复`配件显示`没读取 enableScope、enableSight
- 在装配界面时，枪械不再闪烁1-2帧

1.21.1+：
- 修复游戏启动时资源包加载失败

#### 0.0.7
- 添加渲染配置`DisableGunTilting`（禁用枪械侧倾）

资源包：
- 添加动画状态机脚本向后兼容性

#### 0.0.6
- 添加枪械、配件、子弹、子弹盒物品提示框
- 创造模式物品栏添加搜索栏，并隐藏提示框中的原版创造栏分类
- 添加`枪械显示`向后兼容检查
- 修复`配件索引`缓存校验

添加枪械装配界面：
- 添加更大的“翻页”按钮
- 扩展背包配件槽至 9 个
- 对齐背包配件槽跟配件类别槽
- 配件锁不再阻止打开枪械装配界面
- 添加配件锁材质

调整：
- 反转枪械提示框掩码
- 移除创造模式物品栏中枪械物品默认的枪管子弹
- 将物品资源位置移至提示框详细信息部分
- 资产许可证调整为`CC-BY-SA-4.0`

#### 0.0.5
- 添加模组logo
- 高倍镜不再降低后坐力
- 渲染配置`FirstPersonBulletTracerEnable`更名为`EnableFirstPersonBulletTracer`
- 修复准心类型资源位置

1.20.x：
- 修复客户端没收到完整的物品NBT

#### 0.0.4
- 重命名包名`xiao.customgun`为`dev.xcolorful.customgun`

#### 0.0.3
- 移除客户端配置按键

#### 0.0.2
`射手生物`：
- 添加`射手生物`切面（拉栓、近战、瞄准、趴姿等）
- 添加射手枪械修饰
- 添加射手延迟补偿
- 玩家重生自动换弹
- 添加射击状态判定
- 从1格高下落不会取消趴姿

枪械脚本：
- 添加配件修饰工具
- 添加运行时枪械脚本执行

客户端：
- 添加客户端按键功能
- 在高级提示框显示资源位置
- 同步服务端配置

#### 0.0.1
- 公开预览版
- 文档同步至 Github Wiki