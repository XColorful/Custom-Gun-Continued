[English](#English)

# 代码风格规范
> wiki 版本：`26.12.43`.0

提高跨版本可读性的代码风格

在 Minecraft 跨版本模组中的代码风格规范
> 对应 SKILL `code-style-convention`

## 目的

- 降低跨版本开发时的移植成本
- 统一代码风格，提高外部可读性、内部可维护性

## 背景

- 当模组需要跨版本维护时，合适的代码结构有利于集中版本差异并降低外部观测复杂度
- 缺失统一的代码风格规范将导致反复制造相同的缺陷，难以维护

### 设计说明

隔离“顺序直读”与“关注内部细节”时的观测复杂度：
- 当多行代码属于同一类行为/同一阶段时，中间不留空格以形成整体；反之需要空格隔离两个流程
- 若多个临时变量只为读取某个值服务，引入一层缩进将中间步骤折叠，能够使关注业务逻辑时隔离初期取值的内部复杂度

使用花括号缩进显式提示`push`/`pop`，可用于：
- 强调中间步骤不能提前返回，以避免破坏调用栈
- 强调某些操作结束时必须补充的附加行为

在使用`@Nullable`区分返回值是否可空时：
- 避免链式调用`.getA().getB().getC().getD()`而未注意到`.getB()`可空，并导致 IDE 省略`.getD()`可空的黄波浪线提示
- 不混用`Optional`包装，并避免后续顺序流程因`Optional`链式调用缩进以及产生复杂内联 lambda

当`if`排列过多或层级过深时，需要进行可读性优化：
- 避免用`if`/`else if`/`else`覆盖所有枚举增加复杂度
- 当多个`if`守卫均直接返回时，集中至同一个`if`括号缩进内可隔离内外观测复杂度；若包含双端/多处可复用逻辑，则将相同判定部分提取公共函数
- 显然有多种方式来避免这个问题，而不是什么技术难题；前人一时的懒惰很可能导致后人浪费百倍精力来清理技术债

> Linux 内核官方编码规范在[缩进部分](https://github.com/torvalds/linux/blob/master/Documentation/process/coding-style.rst#1-indentation)写道：
> - Tabs are 8 characters, and thus indentations are also 8 characters. There are heretic movements that try to make indentations 4 (or even 2!) characters deep, and that is akin to trying to define the value of PI to be 3.
> - Rationale: The whole idea behind indentation is to clearly define where a block of control starts and ends. Especially when you've been looking at your screen for 20 straight hours, you'll find it a lot easier to see how the indentation works if you have large indentations.

（跨版本开发经验）版本差异容易出现在同一代码段内：
- 在各部分隔离内外观测复杂度时，有助于引入或复用花括号缩进来隔离并维护版本差异，空行本身充当 git diff 屏障

## 使用规范

1. 不同流程/代码段之间空一行，以下为经典的代码段：
	- 二行取值：取值+判空提前返回，与后续用空行分隔
	- 三行取值：取可空中间值+判空提前返回+取值，与后续用空行分隔
	- 多行取值：中间步骤包含多个取值结果，且后续需要使用多个
2. 使用花括号缩进：
	- 复杂取值：中间步骤包含多个取值结果（生命周期均截至取值结束），且后续仅使用最终取值
	- 显式`push`/`pop`场景、操作结束时需附加行为的场景
	- 代码中出现版本差异且达到[分段区间](https://github.com/XColorful/Custom-Gun-Continued/wiki/Version-range-comment-guide#分段区间)级别，则用花括号原地制造跨版本维护区间并隔离版本差异
	- 函数内包含多个顺序执行的代码段+中间不提前返回+中间不新增临时变量，则各代码段在空行分隔的基础上各加一层花括号缩进
3. 避免方法链式调用：
	- 每个取值结果均需单独一行临时变量，并根据接口按需添加`@Nullable`
	- 函数返回值可使用`return xxx.getA()`并把`@Nullable`提至函数签名
	- 同类型场景在全项目优先统一使用`@Nullable`，如有需要则统一使用`Optional`且不得混用
4. `if`可读性优化：
	-  `if`超过三层或每个`if`内都重复相同行为时，改用`boolean`标志位、封装函数+利用提前返回、多态枚举等任一方式来减少层级
	- 当需要使用`else if`处理两个及以上枚举时，必须改用`switch`
	- 当出现多个`if`守卫而无返回前操作时：
		- 集中至同一个`if`内，每条件使用一行注释+一行判定
		- 若包含双端/多处可复用逻辑，需将相同判定部分提取公共函数

### 标准写法示例

二行取值：
```java
@Nullable Object foo = IApi.get(input);
if (foo == null) return;
```

三行取值：
```java
@Nullable Object intermediate = IApi.get();
if (intermediate == null) return null;
Object data = intermediate.getData();
```

多行取值：
```java
public void attack(float multiplier) {
	@Nullable Object intermediate = IApi.get();
	if (intermediate == null) return null;
	Object data = intermediate.getData();
	float baseDamage = data.getDamage();
	boolean hasEffect = data.hasEffect();
	
	final float damage = baseDamage * multiplier;
	// ...
	
	if (hasEffect) {
		// ...
	}
	
	Logger.debug("{} {}", baseDamage, damage)
}
```

复杂取值：
```java
public void attack(float multiplier) {
	float baseDamage; {
		@Nullable Object intermediate = IApi.get();
		if (intermediate == null) return null;
		Object data = intermediate.getData();
		float baseDamage = data.getDamage();
	}
	
	// ...
	
	final damage = headshot ? baseDamage * multiplier : baseDamage;
	victim.hurt(damage);
}
```

显式`push`/`pop`：
- 中间不引入`return`
- 避免`Optional`内联 lamba 导致误判`return`，改用`if`或封装函数
```java
poseStack.pushPose(); {
	// ...
}
poseStack.popPose();
```

原地制造跨版本维护区间：
```java
// 修改前
public void render() {
	// ...
	
	arm.render();
	sleeve.render();
	
	// ...
}

// 修改后
public void render() {
	// ...
	
	{
		// [1.20.1, 1.21.4)
		arm.render();
		sleeve.render();
		
		// [1.21.4, )
//		arm.render();
	}
	
	// ...
}
```

额外花括号缩进：
```java
// 修改前
public void apply() {
	this.delegate.x = this.x;
	this.delegate.y = this.y;
	this.delegate.z = this.z;
	this.delegate.damage = this.damage;
	this.delegate.health = this.health;
	this.delegate.multiplier = this.multiplier;
	this.delegate.initState();
	this.delegate.invulnerable = this.invulnerable;
}

// 修改后
public void apply() {
	{
		this.delegate.x = this.x;
		this.delegate.y = this.y;
		this.delegate.z = this.z;
	}
	{
		this.delegate.damage = this.damage;
		this.delegate.health = this.health;
		this.delegate.multiplier = this.multiplier;
	}
	
	this.delegate.initState();
	
	this.delegate.invulnerable = this.invulnerable;
}
```

避免链式调用：
```java
// 修改前
public Object foo() {
	return IApi.getA().getB().getC().getResult();
}

// 修改后
public @Nullable Object foo() {
	@Nullable C c; {
		A a = IApi.get();
		@Nullable B b = a.getB();
		if (b == null) return null;
		C c = b.getC();
	}
	
	return c != null ? c.getResult() : null;
}
```

`if`可读性优化：
```java
// 修改前
public @Nullable Object foo() {
	Object result = null;
	A a = IApi.getA();
	if (a != null) {
		B b = a.getB();
		if (b != null) {
			C c = b.getC();
			if (c != null) {
				result = c.foo();
			}
		}
	}
	return result;
}

// 修改后
public @Nullable Object foo() {
	Object result = null;
	
	@Nullable C c = this.getC(IApi.getA());
	if (c != null) {
		result = c.foo();
	}
	
	return result;
}
public @Nullable C getC(@Nullable A a) {
	if (a == null) return null;
	
	@Nullable B b = a.getB();
	if (b == null) return null;
	
	return b.getC();
}
```
```java
// 修改前
ABC abc = IApi.get();
if (abc == ABC.A) {
}
else if (abc == ABC.B) {
}
else {
}

// 修改后
ABC abc = IApi.get();
switch (abc) {
	case A -> {
	}
	case B -> {
	}
	case C -> {
	}
}
```
```java
// 修改前
public void foo(int a, int b, int c) {
	if (a == 1) return;
	
	if (b == 1) return;
	
	Data d = IApi.getD();
	if (c == 1 || (d == null || d != null && !d.getEnable())) {
		reset();
		return;
	}
	
	// ...
}

// 修改后
public void foo(int a, int b, int c) {
	if (
		// 注释1
		a == 1
		// 注释2
		|| b == 1
	) return;
	@Nullable Data d = IApi.getD();
	if (
		// 注释3
		c == 1
		// 注释4
		|| (d == null || d != null && !d.getEnable())
	) {
		reset();
		return;
	}
	
	// ...
}
```

## 项目应用示例

`IGun`标准起手：
> `IGunGetter`已全项目统一`@Nullable`：
> - 搜索 "@Nullable IGun iGun = IGunGetter." 命中 100+
> - 搜索 "  IGun iGun = IGunGetter." 命中 0
```java
@Nullable IGun iGun = IGunGetter.fromItemStack(currentGunItem);
if (iGun == null) return;

var gunLocation = iGun.getGunLocation(gunItem);
@Nullable GunIndexInstance gunIndexInstance = ResourceApi.getGunIndexInstance(gunLocation);
if (gunIndexInstance == null) return;
GunData gunData = gunIndexInstance.getGunData();

// ...
```

`IGun`复杂取值：
```java
@Override
public void build(ClientGunTooltip.Context context, Font font) {
    @Nullable GunIndexInstance gunIndexInstance = context.gunIndexInstance;
    if (gunIndexInstance == null) return;

    List<FormattedCharSequence> desc; {
        GunIndex gunIndex = gunIndexInstance.getPojo();
        String tooltipLang = gunIndex.getTooltipLang();

        desc = font.split(Component.translatable(tooltipLang), getGunDescriptionLineWidth());
    }
    context.view.desc = desc;
    // ...
}
```

显式`push`/`pop`：
```java
private void _doZeroing(IGun iGun, ItemStack gunItem,
                        int fromScopeZeroingIndex, int toScopeZeroingIndex) {
    final var SCOPE = AttachmentCategory.SCOPE;
    @Nullable CompoundTag scopeCustomDataTag = iGun.getAttachmentCustomDataTag(gunItem, SCOPE);
    if (scopeCustomDataTag == null) return;

    // ...

    { // 写入操作需要保存
        AttachmentNBTAccessor.INSTANCE.setScopeZeroingIndex(scopeCustomDataTag, toScopeZeroingIndex);
    }
    iGun.setAttachmentCustomDataTag(gunItem, SCOPE, scopeCustomDataTag);

    return;
}
```

避免链式调用：
- 反面教材 TaCZ 1.2.0 [#831](https://github.com/MCModderAnchor/TACZ/issues/831)：
	- `IApi.getA().getB().getC().getD()`缺少`getA()`判空
	- 枪械逻辑在项目各处均被反复实现，可复用性严重不足
- Custom Gun Continued 全项目统一标准起手式：
	> ```java
	> @Nullable GunIndexInstance gunIndexInstance = ResourceApi.getGunIndexInstance(gunLocation);
	> if (gunIndexInstance == null) return;
	> GunData gunData = gunIndexInstance.getGunData();
	> ```
```java
// TaCZ 1.2.0
public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
	// ...

	var player = event.getEntity();
	player.getInventory().items.forEach(itemStack -> {
		// ...

		// 针对背包直读特殊处理
		var useInventoryAmmo = api.getGunIndex().getGunData().getReloadData().getType() == FeedType.INVENTORY;
		// 如果为背包直读则不进行换弹
		if (useInventoryAmmo) {
			return;
		}

		// ...
	});
}

// CGC 26.12.43
private void autoReload(Player player) {
    ItemStack gunItem = player.getMainHandItem();
    @Nullable IGun iGun = IGunGetter.fromItemStack(gunItem);
    if (iGun == null) return;

    ILivingShooter iLivingShooter = ILivingShooterGetter.cgc$fromLivingEntity(player);
    iLivingShooter.cgc$reload();
}
protected static boolean canReload(@NotNull IGun iGun, @NotNull ItemStack gunItem,
                                   ILivingShooter iLivingShooter, LivingEntity livingShooter) {
    // ...

    if (
            // 达到容量就不用装
            currentMagAmmoCount >= magAmmoLimit
            // 背包直读不需要换弹
            || iGun.useInventoryAmmo(gunItem)
    ) return false;

    // ...
}
```

`if`可读性优化：
- 反面教材 TaCZ 1.2.0 `com.tacz.guns.client.gameplay.LocalPlayerShoot#chargeShoot`
- Custom Gun Continued 26.12.43 `dev.xcolorful.customgun.client.entity.shooter.LocalShooterShoot#_isChargeEnough`多态枚举
```java
// TaCZ 1.2.0
public boolean chargeShoot(boolean isCharging) {
    // ...
    boolean canChargeDuringCooldown = chargeData.isChargeDuringCooldown() || getCoolDown(iGun, mainHandItem, gunData) < 50;
    boolean canCharge = canChargeDuringCooldown && preCheck(iGun, gunOperator, gunIndex, mainHandItem, display, gunData, isCharging) == null;
    float chargeProgress = data.chargeProgress;
    ChargeType type = chargeData.getChargeType();

    if (type == ChargeType.AUTO) {
        if (isCharging && canCharge) {
            data.isCharging = true;
            data.chargeProgress = Math.min(chargeProgress + chargeData.getIncreasePerTick(), chargeData.getMaxCharge());
            return data.chargeProgress >= chargeData.getMaxCharge();
        } else {
            data.isCharging = false;
            data.chargeProgress = Math.max(chargeProgress - chargeData.getDecreasePerTick(), 0f);
        }
    } else if (type == ChargeType.HOLD) {
        if (isCharging && canCharge) {
            data.isCharging = true;
            data.chargeProgress = Math.min(chargeProgress + chargeData.getIncreasePerTick(), chargeData.getMaxCharge());
        } else {
            if (canChargeDuringCooldown && chargeProgress >= chargeData.getFireThreshold()) {
                return true;
            }
            data.isCharging = false;
            data.chargeProgress = Math.max(chargeProgress - chargeData.getDecreasePerTick(), 0f);
        }
    } else if (type == ChargeType.DELAY) {
        if ((isCharging || chargeProgress > 0) && canCharge) {
            data.isCharging = true;
            data.chargeProgress = Math.min(chargeProgress + chargeData.getIncreasePerTick(), chargeData.getMaxCharge());
            return data.chargeProgress >= chargeData.getMaxCharge();
        } else {
            data.isCharging = false;
            data.chargeProgress = Math.max(chargeProgress - chargeData.getDecreasePerTick(), 0f);
        }
    }
    return false;
}

// CGC 26.12.43
public boolean doCharge_isChargeEnough(boolean doShoot) {
    // ...

    boolean isChargeEnabled = chargeData.getEnableChargeDuringCooldown() || _getShootCooldown(iGun, gunItem) < SHOOT_COOLDOWN_MS;
    final float maxCharge = chargeData.getMaxCharge();
    boolean isChargeEnough = _isChargeEnough(doShoot, isChargeEnabled, chargeData, maxCharge);
    this.localShooterProperty.chargeProgress = Mth.clamp(this.localShooterProperty.chargeProgress, 0, maxCharge);
    return isChargeEnough;
}
private boolean _isChargeEnough(boolean doShoot, boolean isChargeEnabled,
                                @NotNull _ChargingData chargeData, float maxCharge) {
    final float currentChargeProgress = this.localShooterProperty.chargeProgress;
    final ChargeType chargeType = chargeData.getChargeType();

    final boolean isCharging = (doShoot || (chargeType.unstoppableIfStarted() && currentChargeProgress > 0)) // 手动蓄力/自动蓄力
            && isChargeEnabled;
    // ...

    // ----按优先级次序----

    // 1. 不允许蓄力
    if (!isChargeEnabled) {
        this.localShooterProperty.chargeProgress = currentChargeProgress - alphaProgress;
        return false;
    }

    // 2. 在蓄力
    assert isChargeEnabled;
    if (isCharging) {
        this.localShooterProperty.chargeProgress = currentChargeProgress + alphaProgress;
        // 蓄满 且 蓄满自动开火 -> 充能足够
        return this.localShooterProperty.chargeProgress >= maxCharge && chargeType.autoShootIfCharged();
    }

    // 3. 不在蓄力
    assert !isCharging;
    this.localShooterProperty.chargeProgress = currentChargeProgress - alphaProgress;

    if (chargeType.partialShoot() && currentChargeProgress >= chargeData.getFireThreshold()) {
        // 不需要满充能，且达到阈值
        return true;
    }

    return false;
}
```

### 人枪合一

永恒经典的 TaCZ 极端屎山案例：
- `shoot`函数内 107 行（仅 1 空行）
- 一目了然，不言而喻
```java
// TaCZ 1.2.0
private ShootResult shoot(Supplier<Float> pitch, Supplier<Float> yaw, long timestamp, float chargeProgress, boolean hasChargeContext) {
    if (data.currentGunItem == null) {
        return ShootResult.NOT_DRAW;
    }
    ItemStack currentGunItem = data.currentGunItem.get();
    if (!(currentGunItem.getItem() instanceof IGun iGun)) {
        return ShootResult.NOT_GUN;
    }
    ResourceLocation gunId = iGun.getGunId(currentGunItem);
    Optional<CommonGunIndex> gunIndexOptional = TimelessAPI.getCommonGunIndex(gunId);
    if (gunIndexOptional.isEmpty()) {
        return ShootResult.ID_NOT_EXIST;
    }
    CommonGunIndex gunIndex = gunIndexOptional.get();
    if (SyncConfig.SERVER_SHOOT_COOLDOWN_V.get()) {
        // 判断射击是否正在冷却
        long coolDown = getShootCoolDown(timestamp);
        if (coolDown == -1) {
            // 一般来说不太可能为 -1，原因未知
            return ShootResult.UNKNOWN_FAIL;
        }
        if (coolDown > 0) {
            return ShootResult.COOL_DOWN;
        }
    }
    if (SyncConfig.SERVER_SHOOT_NETWORK_V.get()) {
        // 根据 tick time 和 允许的网络延迟波动 计算 时间戳的接受窗口
        MinecraftServer server = Objects.requireNonNull(shooter.getServer());
        double tickTime = Math.max(server.tickTimes[server.getTickCount() % 100] * 1.0E-6D, 50);
        long alpha = GunTime.nowMillis() - data.baseTimestamp - timestamp;
        if (alpha < -300 || alpha > 300 + tickTime * 2) { // 允许 +- 300ms 的网络波动、窗口下限再扩大 2 个 tick time 时间(最坏情况射击会延迟2个 tick)
            if (shooter instanceof ServerPlayer player) {
                NetworkHandler.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new ServerMessageSyncBaseTimestamp());
            }
            return ShootResult.NETWORK_FAIL;
        }
    }
    // 检查是否正在换弹
    if (data.reloadStateType.isReloading()) {
        return ShootResult.IS_RELOADING;
    }
    // 检查是否在切枪
    if (draw.getDrawCoolDown() != 0) {
        return ShootResult.IS_DRAWING;
    }
    // 检查是否在拉栓
    if (data.isBolting) {
        return ShootResult.IS_BOLTING;
    }
    // 检查是否在奔跑
    if (data.sprintTimeS > 0) {
        return ShootResult.IS_SPRINTING;
    }
    ChargeData chargeData = gunIndex.getGunData().getChargeData(iGun.getFireMode(currentGunItem));
    if (hasChargeContext && !isChargeProgressReasonable(chargeData, chargeProgress)) {
        return ShootResult.UNKNOWN_FAIL;
    }
    IGunOperator gunOperator = IGunOperator.fromLivingEntity(shooter);
    // 判断子弹数
    Bolt boltType = gunIndex.getGunData().getBolt();
    // 是否为背包直读
    boolean useInventoryAmmo = iGun.useInventoryAmmo(currentGunItem);
    // 膛内是否有子弹
    boolean hasAmmoInBarrel = iGun.hasBulletInBarrel(currentGunItem) && boltType != Bolt.OPEN_BOLT;
    // 是否还有子弹 (创造模式是否消耗背包备弹)
    boolean hasInventoryAmmo = iGun.hasInventoryAmmo(shooter, currentGunItem, gunOperator.needCheckAmmo()) || hasAmmoInBarrel;
    int ammoCount = iGun.getCurrentAmmoCount(currentGunItem) + (hasAmmoInBarrel ? 1 : 0);
    // 判断没有子弹的条件 (背包直读且包内没子弹 / 非背包直读且总子弹数 < 1)
    boolean noAmmo = useInventoryAmmo && !hasInventoryAmmo ||
            !useInventoryAmmo && ammoCount < 1;
    if (noAmmo) {
        return ShootResult.NO_AMMO;
    }
    //Handle Heat Data
    if(gunIndex.getGunData().hasHeatData()) {
        if(iGun.isOverheatLocked(currentGunItem)) {
            return ShootResult.OVERHEATED;
        }
    }
    // 检查膛内子弹
    if (boltType == Bolt.MANUAL_ACTION && !hasAmmoInBarrel) {
        return ShootResult.NEED_BOLT;
    }
    // 闭膛的膛内检查逻辑
    if (boltType == Bolt.CLOSED_BOLT && !hasAmmoInBarrel) {
        // 两种不同的上膛情况
        if (useInventoryAmmo) {
            consumeAmmoFromPlayer(1, currentGunItem, gunOperator.needCheckAmmo());
        } else {
            iGun.reduceCurrentAmmoCount(currentGunItem);
        }
        iGun.setBulletInBarrel(currentGunItem, true);
    }
    // 触发射击事件
    if (MinecraftForge.EVENT_BUS.post(new GunShootEvent(shooter, currentGunItem, LogicalSide.SERVER))) {
        return ShootResult.FORGE_EVENT_CANCEL;
    }

    NetworkHandler.sendToTrackingEntity(new ServerMessageGunShoot(shooter.getId(), currentGunItem), shooter);
    data.lastShootTimestamp = data.shootTimestamp;
    data.heatTimestamp = GunTime.nowMillis();
    data.shootTimestamp = timestamp;
    data.chargeProgress = validateChargeProgress(chargeData, chargeProgress, hasChargeContext);
    // 执行枪械射击逻辑
    if (iGun instanceof AbstractGunItem logicGun) {
        logicGun.shoot(data, currentGunItem, pitch, yaw, shooter);
    }
    return ShootResult.SUCCESS;
}
```

Custom Gun Continued 全面重构：
- `shoot`函数内 41 行
- 在模组架构级分离射手（`ILivingShooter`）与枪械（`IGun`）逻辑
- 集中`if`守卫，提取双端复用的`isIllegalShootState`，并使`LocalShooterShoot#_shouldForceDisableShoot`显式对照`LivingShooterShoot#_shouldForceDisableShoot`
- 提取全`LivingShooterAspect`/`LocalShooterAspect`复用的同构设计“用枪三步走”，3 空行分 4 段：
	- `1`手持枪械检查
	- `2.1`检查状态锁 / `2.2`检查状态
	- `3` IGunRuntime 操作结果 -> Shooter 状态
	- 每步骤均为单独代码段，各不超过 15 行，互相隔离
- 关注射手射击流程时，不引入枪械逻辑的观测复杂度；专注于枪械内部逻辑时，与射手自身状态解耦
```java
public ShootResult shoot(Supplier<Float> pitch, Supplier<Float> yaw,
                          long clientFromBaseToCurrentTimeMs,
                          float chargeProgress) {
    // 1. 手持枪械检查
    if (this.shooterProperty.currentGunItem == null) return ShootResult.NOT_DRAW;
    ItemStack gunItem = this.shooterProperty.currentGunItem.get();
    @Nullable IGun iGun = IGunGetter.fromItemStack(gunItem);
    if (iGun == null) return ShootResult.NOT_GUN;

    final long currentTimeMillis = System.currentTimeMillis();
    ILivingShooter iLivingShooter = ILivingShooterGetter.cgc$fromLivingEntity(this.livingShooter);
    if ( // 2.2 检查状态
            // 禁止射击的状态
            _shouldForceDisableShoot()
            // 近战冷却
            || iLivingShooter.cgc$_getMeleeCooldownMs(currentTimeMillis) > 0
            // 服务端射击冷却
            || SyncConfig.SERVER_SHOOT_COOLDOWN_V.get() && isInServerShootCooldown(currentTimeMillis, clientFromBaseToCurrentTimeMs)
    ) return ShootResult.PRE_STATE_CHECK;

    { // 3. IGunRuntime操作结果 -> Shooter状态
        /**
         * {@link IGunAttackRuntime#shooterFire}的默认实现为{@link GunAttackManager#shooterFire}
         */
        @NotNull IGunAttackRuntime.ShooterFireResult shooterFireResult = iGun.shooterFire(this.shooterProperty, iGun, gunItem, iLivingShooter, this.livingShooter, pitch, yaw, chargeProgress);
        if (!shooterFireResult.isSuccess()) {
            return ShootResult.SHOOTER_FIRE_FAILED;
        }
        this.shooterProperty.lastShootTimestamp = this.shooterProperty.shootTimestamp;
        this.shooterProperty.shootTimestamp = clientFromBaseToCurrentTimeMs;
        this.shooterProperty.heatTimestamp = currentTimeMillis;
        // 发包通知客户端
        SendUtils.sendMessageToNearbyPlayers(this.livingShooter,
                new S2CMessageShooterShoot(this.livingShooter.getId(), gunItem));
    }

    /**
     * {@link IGunAttackRuntime#gunFire}的默认实现为{@link IGunAttackRuntime#gunFire}
     */
    @NotNull IGunAttackRuntime.GunFireResult gunFireResult = iGun.gunFire(this.shooterProperty, iGun, gunItem, iLivingShooter, this.livingShooter, pitch, yaw);
    if (!gunFireResult.isSuccess()) {
        return ShootResult.GUN_FIRE_FAILED;
    }
    return ShootResult.SUCCESS;
}

@ApiStatus.Internal
public boolean _shouldForceDisableShoot() {
    if (isIllegalShootState(this.livingShooter)) return true;

    if ( // 2.2 检查状态
            // 正在换弹
            this.shooterProperty.reloadStateType.isReloading()
            // 正在切枪
            || draw.getDrawCooldown() > 0
            // 正在拉栓
            || this.shooterProperty.isBolting
            // 正在疾跑
            || (this.shooterProperty.sprintTimeS > 0 && !SyncConfig.ENABLE_SPRINT_WHILE_SHOOTING.get())
            // 倒地禁枪
            || PlayerReviveCompat.isBleeding(this.livingShooter) && PlayerReviveCompat.shouldDisableShoot()
    ) return true;

    return false;
}
```

# English
> wiki version: `26.12.43`.0

Code style that improves cross-version readability

Code style conventions for cross-version Minecraft mods.
> Corresponding skill: `code-style-convention`

## Purpose

- Reduce porting cost during cross-version development
- Unify code style to improve external readability and internal maintainability

## Background

- When a mod must be maintained across versions, a suitable code structure helps centralize version differences and reduce external observation complexity
- The lack of a unified code style convention leads to repeatedly creating the same defects, making maintenance difficult

### Design rationale

Isolate observation complexity between "sequential direct reading" and "focusing on internal details":
- When multiple lines of code belong to the same kind of behavior/same stage, leave no blank line between them to form a whole; otherwise, a blank line is needed to separate two flows
- If multiple temporary variables exist only to read one value, introducing one level of indentation folds the intermediate steps, isolating the internal complexity of initial value retrieval when focusing on business logic

Using brace indentation to explicitly indicate `push`/`pop` can be used to:
- Emphasize that intermediate steps must not return early, avoiding breaking the call stack
- Emphasize additional behavior that must be added when certain operations end

When using `@Nullable` to distinguish whether a return value is nullable:
- Avoid chaining `.getA().getB().getC().getD()` without noticing that `.getB()` is nullable, causing the IDE to omit the yellow squiggly warning that `.getD()` is nullable
- Do not mix `Optional` wrapping, and avoid subsequent sequential flows being indented by `Optional` chaining and producing complex inline lambdas

When there are too many `if` statements or the nesting is too deep, readability optimization is needed:
- Avoid using `if`/`else if`/`else` to cover all enums and increase complexity
- When multiple `if` guards all return directly, gather them into the parentheses of the same `if` with indentation to isolate internal and external observation complexity; if there is dual-side/multi-place reusable logic, extract the identical condition part into a shared function
- Clearly there are many ways to avoid this problem; it is not a technical challenge; a moment of laziness by predecessors is very likely to make successors waste a hundred times the effort cleaning up technical debt

> The official Linux kernel coding style writes in the [indentation section](https://github.com/torvalds/linux/blob/master/Documentation/process/coding-style.rst#1-indentation):
> - Tabs are 8 characters, and thus indentations are also 8 characters. There are heretic movements that try to make indentations 4 (or even 2!) characters deep, and that is akin to trying to define the value of PI to be 3.
> - Rationale: The whole idea behind indentation is to clearly define where a block of control starts and ends. Especially when you've been looking at your screen for 20 straight hours, you'll find it a lot easier to see how the indentation works if you have large indentations.

(Cross-version development experience) Version differences easily appear in the same code segment.
- When each part isolates internal and external observation complexity, it helps to introduce or reuse brace indentation to isolate and maintain version differences, with blank lines themselves acting as git diff barriers

## Usage conventions

1. Leave one blank line between different flows/code segments; the following are classic code segments:
	- Two-line retrieval: retrieval + null check early return, separated from what follows by a blank line
	- Three-line retrieval: get nullable intermediate value + null check early return + retrieval, separated from what follows by a blank line
	- Multi-line retrieval: intermediate steps contain multiple retrieval results, and what follows needs multiple of them
2. Use brace indentation:
	- Complex retrieval: intermediate steps contain multiple retrieval results (all lifetimes end when retrieval ends), and what follows uses only the final retrieval result
	- Explicit `push`/`pop` scenarios, and scenarios requiring additional behavior when an operation ends
	- When a version difference appears in the code and reaches the [Segmented range](https://github.com/XColorful/Custom-Gun-Continued/wiki/Version-range-comment-guide#Segmented-range) level, create a cross-version maintenance range in place with braces and isolate the version difference
	- When a function contains multiple sequentially executed code segments + no early return in between + no new temporary variables added in between, add one extra level of brace indentation to each code segment on top of blank-line separation
3. Avoid method chaining:
	- Each retrieval result needs a separate temporary variable on its own line, with `@Nullable` added as needed according to the interface
	- Function return values may use `return xxx.getA()` and lift `@Nullable` to the function signature
	- For the same type of scenario, prefer `@Nullable` uniformly across the project; if needed, use `Optional` uniformly and never mix the two
4. `if` readability optimization:
	- When `if` exceeds three levels or the same behavior is repeated inside every `if`, reduce the nesting using any of: a `boolean` flag, a wrapped function + early returns, polymorphic enums, etc.
	- When `else if` is needed to handle two or more enums, it must be changed to `switch`
	- When there are multiple `if` guards with no operation before returning:
		- Gather them into the same `if`, with one comment line + one condition line per condition
		- If there is dual-side/multi-place reusable logic, extract the identical condition part into a shared function

### Standard style examples

Two-line retrieval:
```java
@Nullable Object foo = IApi.get(input);
if (foo == null) return;
```

Three-line retrieval:
```java
@Nullable Object intermediate = IApi.get();
if (intermediate == null) return null;
Object data = intermediate.getData();
```

Multi-line retrieval:
```java
public void attack(float multiplier) {
	@Nullable Object intermediate = IApi.get();
	if (intermediate == null) return null;
	Object data = intermediate.getData();
	float baseDamage = data.getDamage();
	boolean hasEffect = data.hasEffect();
	
	final float damage = baseDamage * multiplier;
	// ...
	
	if (hasEffect) {
		// ...
	}
	
	Logger.debug("{} {}", baseDamage, damage)
}
```

Complex retrieval:
```java
public void attack(float multiplier) {
	float baseDamage; {
		@Nullable Object intermediate = IApi.get();
		if (intermediate == null) return null;
		Object data = intermediate.getData();
		float baseDamage = data.getDamage();
	}
	
	// ...
	
	final damage = headshot ? baseDamage * multiplier : baseDamage;
	victim.hurt(damage);
}
```

Explicit `push`/`pop`:
- Do not introduce `return` in the middle
- Avoid `Optional` inline lambdas leading to misjudging `return`; use `if` or a wrapped function instead
```java
poseStack.pushPose(); {
	// ...
}
poseStack.popPose();
```

Creating a cross-version maintenance range in place:
```java
// Before
public void render() {
	// ...
	
	arm.render();
	sleeve.render();
	
	// ...
}

// After
public void render() {
	// ...
	
	{
		// [1.20.1, 1.21.4)
		arm.render();
		sleeve.render();
		
		// [1.21.4, )
//		arm.render();
	}
	
	// ...
}
```

Extra brace indentation:
```java
// Before
public void apply() {
	this.delegate.x = this.x;
	this.delegate.y = this.y;
	this.delegate.z = this.z;
	this.delegate.damage = this.damage;
	this.delegate.health = this.health;
	this.delegate.multiplier = this.multiplier;
	this.delegate.initState();
	this.delegate.invulnerable = this.invulnerable;
}

// After
public void apply() {
	{
		this.delegate.x = this.x;
		this.delegate.y = this.y;
		this.delegate.z = this.z;
	}
	{
		this.delegate.damage = this.damage;
		this.delegate.health = this.health;
		this.delegate.multiplier = this.multiplier;
	}
	
	this.delegate.initState();
	
	this.delegate.invulnerable = this.invulnerable;
}
```

Avoiding chaining:
```java
// Before
public Object foo() {
	return IApi.getA().getB().getC().getResult();
}

// After
public @Nullable Object foo() {
	@Nullable C c; {
		A a = IApi.get();
		@Nullable B b = a.getB();
		if (b == null) return null;
		C c = b.getC();
	}
	
	return c != null ? c.getResult() : null;
}
```

`if` readability optimization:
```java
// Before
public @Nullable Object foo() {
	Object result = null;
	A a = IApi.getA();
	if (a != null) {
		B b = a.getB();
		if (b != null) {
			C c = b.getC();
			if (c != null) {
				result = c.foo();
			}
		}
	}
	return result;
}

// After
public @Nullable Object foo() {
	Object result = null;
	
	@Nullable C c = this.getC(IApi.getA());
	if (c != null) {
		result = c.foo();
	}
	
	return result;
}
public @Nullable C getC(@Nullable A a) {
	if (a == null) return null;
	
	@Nullable B b = a.getB();
	if (b == null) return null;
	
	return b.getC();
}
```
```java
// Before
ABC abc = IApi.get();
if (abc == ABC.A) {
}
else if (abc == ABC.B) {
}
else {
}

// After
ABC abc = IApi.get();
switch (abc) {
	case A -> {
	}
	case B -> {
	}
	case C -> {
	}
}
```
```java
// Before
public void foo(int a, int b, int c) {
	if (a == 1) return;
	
	if (b == 1) return;
	
	Data d = IApi.getD();
	if (c == 1 || (d == null || d != null && !d.getEnable())) {
		reset();
		return;
	}
	
	// ...
}

// After
public void foo(int a, int b, int c) {
	if (
		// Comment 1
		a == 1
		// Comment 2
		|| b == 1
	) return;
	@Nullable Data d = IApi.getD();
	if (
		// Comment 3
		c == 1
		// Comment 4
		|| (d == null || d != null && !d.getEnable())
	) {
		reset();
		return;
	}
	
	// ...
}
```

## Project application examples

`IGun` standard opening:
> `IGunGetter` is uniformly `@Nullable` across the whole project:
> - Searching "@Nullable IGun iGun = IGunGetter." hits 100+
> - Searching "  IGun iGun = IGunGetter." hits 0
```java
@Nullable IGun iGun = IGunGetter.fromItemStack(currentGunItem);
if (iGun == null) return;

var gunLocation = iGun.getGunLocation(gunItem);
@Nullable GunIndexInstance gunIndexInstance = ResourceApi.getGunIndexInstance(gunLocation);
if (gunIndexInstance == null) return;
GunData gunData = gunIndexInstance.getGunData();

// ...
```

`IGun` complex retrieval:
```java
@Override
public void build(ClientGunTooltip.Context context, Font font) {
    @Nullable GunIndexInstance gunIndexInstance = context.gunIndexInstance;
    if (gunIndexInstance == null) return;

    List<FormattedCharSequence> desc; {
        GunIndex gunIndex = gunIndexInstance.getPojo();
        String tooltipLang = gunIndex.getTooltipLang();

        desc = font.split(Component.translatable(tooltipLang), getGunDescriptionLineWidth());
    }
    context.view.desc = desc;
    // ...
}
```

Explicit `push`/`pop`:
```java
private void _doZeroing(IGun iGun, ItemStack gunItem,
                        int fromScopeZeroingIndex, int toScopeZeroingIndex) {
    final var SCOPE = AttachmentCategory.SCOPE;
    @Nullable CompoundTag scopeCustomDataTag = iGun.getAttachmentCustomDataTag(gunItem, SCOPE);
    if (scopeCustomDataTag == null) return;

    // ...

    { // Write operations need to be saved
        AttachmentNBTAccessor.INSTANCE.setScopeZeroingIndex(scopeCustomDataTag, toScopeZeroingIndex);
    }
    iGun.setAttachmentCustomDataTag(gunItem, SCOPE, scopeCustomDataTag);

    return;
}
```

Avoiding chaining:
- Negative example TaCZ 1.2.0 [#831](https://github.com/MCModderAnchor/TACZ/issues/831):
	- `IApi.getA().getB().getC().getD()` lacks a null check for `getA()`
	- Gun logic is repeatedly implemented throughout the project, with severely insufficient reusability
- Custom Gun Continued's project-wide unified standard opening:
	> ```java
	> @Nullable GunIndexInstance gunIndexInstance = ResourceApi.getGunIndexInstance(gunLocation);
	> if (gunIndexInstance == null) return;
	> GunData gunData = gunIndexInstance.getGunData();
	> ```
```java
// TaCZ 1.2.0
public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
	// ...

	var player = event.getEntity();
	player.getInventory().items.forEach(itemStack -> {
		// ...

		// Special handling for inventory-direct mode
		var useInventoryAmmo = api.getGunIndex().getGunData().getReloadData().getType() == FeedType.INVENTORY;
		// Do not reload in inventory-direct mode
		if (useInventoryAmmo) {
			return;
		}

		// ...
	});
}

// CGC 26.12.43
private void autoReload(Player player) {
    ItemStack gunItem = player.getMainHandItem();
    @Nullable IGun iGun = IGunGetter.fromItemStack(gunItem);
    if (iGun == null) return;

    ILivingShooter iLivingShooter = ILivingShooterGetter.cgc$fromLivingEntity(player);
    iLivingShooter.cgc$reload();
}
protected static boolean canReload(@NotNull IGun iGun, @NotNull ItemStack gunItem,
                                   ILivingShooter iLivingShooter, LivingEntity livingShooter) {
    // ...

    if (
            // No need to load when capacity is reached
            currentMagAmmoCount >= magAmmoLimit
            // Inventory-direct mode does not need reloading
            || iGun.useInventoryAmmo(gunItem)
    ) return false;

    // ...
}
```

`if` readability optimization:
- Negative example: TaCZ 1.2.0 `com.tacz.guns.client.gameplay.LocalPlayerShoot#chargeShoot`
- Custom Gun Continued 26.12.43 `dev.xcolorful.customgun.client.entity.shooter.LocalShooterShoot#_isChargeEnough` polymorphic enum
```java
// TaCZ 1.2.0
public boolean chargeShoot(boolean isCharging) {
    // ...
    boolean canChargeDuringCooldown = chargeData.isChargeDuringCooldown() || getCoolDown(iGun, mainHandItem, gunData) < 50;
    boolean canCharge = canChargeDuringCooldown && preCheck(iGun, gunOperator, gunIndex, mainHandItem, display, gunData, isCharging) == null;
    float chargeProgress = data.chargeProgress;
    ChargeType type = chargeData.getChargeType();

    if (type == ChargeType.AUTO) {
        if (isCharging && canCharge) {
            data.isCharging = true;
            data.chargeProgress = Math.min(chargeProgress + chargeData.getIncreasePerTick(), chargeData.getMaxCharge());
            return data.chargeProgress >= chargeData.getMaxCharge();
        } else {
            data.isCharging = false;
            data.chargeProgress = Math.max(chargeProgress - chargeData.getDecreasePerTick(), 0f);
        }
    } else if (type == ChargeType.HOLD) {
        if (isCharging && canCharge) {
            data.isCharging = true;
            data.chargeProgress = Math.min(chargeProgress + chargeData.getIncreasePerTick(), chargeData.getMaxCharge());
        } else {
            if (canChargeDuringCooldown && chargeProgress >= chargeData.getFireThreshold()) {
                return true;
            }
            data.isCharging = false;
            data.chargeProgress = Math.max(chargeProgress - chargeData.getDecreasePerTick(), 0f);
        }
    } else if (type == ChargeType.DELAY) {
        if ((isCharging || chargeProgress > 0) && canCharge) {
            data.isCharging = true;
            data.chargeProgress = Math.min(chargeProgress + chargeData.getIncreasePerTick(), chargeData.getMaxCharge());
            return data.chargeProgress >= chargeData.getMaxCharge();
        } else {
            data.isCharging = false;
            data.chargeProgress = Math.max(chargeProgress - chargeData.getDecreasePerTick(), 0f);
        }
    }
    return false;
}

// CGC 26.12.43
public boolean doCharge_isChargeEnough(boolean doShoot) {
    // ...

    boolean isChargeEnabled = chargeData.getEnableChargeDuringCooldown() || _getShootCooldown(iGun, gunItem) < SHOOT_COOLDOWN_MS;
    final float maxCharge = chargeData.getMaxCharge();
    boolean isChargeEnough = _isChargeEnough(doShoot, isChargeEnabled, chargeData, maxCharge);
    this.localShooterProperty.chargeProgress = Mth.clamp(this.localShooterProperty.chargeProgress, 0, maxCharge);
    return isChargeEnough;
}
private boolean _isChargeEnough(boolean doShoot, boolean isChargeEnabled,
                                @NotNull _ChargingData chargeData, float maxCharge) {
    final float currentChargeProgress = this.localShooterProperty.chargeProgress;
    final ChargeType chargeType = chargeData.getChargeType();

    final boolean isCharging = (doShoot || (chargeType.unstoppableIfStarted() && currentChargeProgress > 0)) // Manual charging / automatic charging
            && isChargeEnabled;
    // ...

    // ----By priority order----

    // 1. Charging is not allowed
    if (!isChargeEnabled) {
        this.localShooterProperty.chargeProgress = currentChargeProgress - alphaProgress;
        return false;
    }

    // 2. Charging
    assert isChargeEnabled;
    if (isCharging) {
        this.localShooterProperty.chargeProgress = currentChargeProgress + alphaProgress;
        // Fully charged and auto-shoot when full -> charge is enough
        return this.localShooterProperty.chargeProgress >= maxCharge && chargeType.autoShootIfCharged();
    }

    // 3. Not charging
    assert !isCharging;
    this.localShooterProperty.chargeProgress = currentChargeProgress - alphaProgress;

    if (chargeType.partialShoot() && currentChargeProgress >= chargeData.getFireThreshold()) {
        // Does not need full charge, and threshold is reached
        return true;
    }

    return false;
}
```

### ShooterGunEntanglement

The timeless and classic TaCZ extreme spaghetti-code case:
- 107 lines inside the `shoot` function (only 1 blank line)
- Clear at a glance; self-evident.
```java
// TaCZ 1.2.0
private ShootResult shoot(Supplier<Float> pitch, Supplier<Float> yaw, long timestamp, float chargeProgress, boolean hasChargeContext) {
    if (data.currentGunItem == null) {
        return ShootResult.NOT_DRAW;
    }
    ItemStack currentGunItem = data.currentGunItem.get();
    if (!(currentGunItem.getItem() instanceof IGun iGun)) {
        return ShootResult.NOT_GUN;
    }
    ResourceLocation gunId = iGun.getGunId(currentGunItem);
    Optional<CommonGunIndex> gunIndexOptional = TimelessAPI.getCommonGunIndex(gunId);
    if (gunIndexOptional.isEmpty()) {
        return ShootResult.ID_NOT_EXIST;
    }
    CommonGunIndex gunIndex = gunIndexOptional.get();
    if (SyncConfig.SERVER_SHOOT_COOLDOWN_V.get()) {
        // Check whether shooting is cooling down
        long coolDown = getShootCoolDown(timestamp);
        if (coolDown == -1) {
            // Generally unlikely to be -1; cause unknown
            return ShootResult.UNKNOWN_FAIL;
        }
        if (coolDown > 0) {
            return ShootResult.COOL_DOWN;
        }
    }
    if (SyncConfig.SERVER_SHOOT_NETWORK_V.get()) {
        // Calculate the acceptance window for the timestamp based on tick time and allowed network latency fluctuation
        MinecraftServer server = Objects.requireNonNull(shooter.getServer());
        double tickTime = Math.max(server.tickTimes[server.getTickCount() % 100] * 1.0E-6D, 50);
        long alpha = GunTime.nowMillis() - data.baseTimestamp - timestamp;
        if (alpha < -300 || alpha > 300 + tickTime * 2) { // Allow +- 300ms network fluctuation; the window lower bound is further expanded by 2 tick times (worst case shooting is delayed by 2 ticks)
            if (shooter instanceof ServerPlayer player) {
                NetworkHandler.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new ServerMessageSyncBaseTimestamp());
            }
            return ShootResult.NETWORK_FAIL;
        }
    }
    // Check whether reloading
    if (data.reloadStateType.isReloading()) {
        return ShootResult.IS_RELOADING;
    }
    // Check whether switching guns
    if (draw.getDrawCoolDown() != 0) {
        return ShootResult.IS_DRAWING;
    }
    // Check whether bolting
    if (data.isBolting) {
        return ShootResult.IS_BOLTING;
    }
    // Check whether sprinting
    if (data.sprintTimeS > 0) {
        return ShootResult.IS_SPRINTING;
    }
    ChargeData chargeData = gunIndex.getGunData().getChargeData(iGun.getFireMode(currentGunItem));
    if (hasChargeContext && !isChargeProgressReasonable(chargeData, chargeProgress)) {
        return ShootResult.UNKNOWN_FAIL;
    }
    IGunOperator gunOperator = IGunOperator.fromLivingEntity(shooter);
    // Check ammo count
    Bolt boltType = gunIndex.getGunData().getBolt();
    // Whether inventory-direct mode
    boolean useInventoryAmmo = iGun.useInventoryAmmo(currentGunItem);
    // Whether there is a bullet in the chamber
    boolean hasAmmoInBarrel = iGun.hasBulletInBarrel(currentGunItem) && boltType != Bolt.OPEN_BOLT;
    // Whether ammo remains (whether creative mode consumes reserve ammo from inventory)
    boolean hasInventoryAmmo = iGun.hasInventoryAmmo(shooter, currentGunItem, gunOperator.needCheckAmmo()) || hasAmmoInBarrel;
    int ammoCount = iGun.getCurrentAmmoCount(currentGunItem) + (hasAmmoInBarrel ? 1 : 0);
    // Condition for having no ammo (inventory-direct mode and no ammo in inventory / non-inventory-direct mode and total ammo count < 1)
    boolean noAmmo = useInventoryAmmo && !hasInventoryAmmo ||
            !useInventoryAmmo && ammoCount < 1;
    if (noAmmo) {
        return ShootResult.NO_AMMO;
    }
    //Handle Heat Data
    if(gunIndex.getGunData().hasHeatData()) {
        if(iGun.isOverheatLocked(currentGunItem)) {
            return ShootResult.OVERHEATED;
        }
    }
    // Check the bullet in the chamber
    if (boltType == Bolt.MANUAL_ACTION && !hasAmmoInBarrel) {
        return ShootResult.NEED_BOLT;
    }
    // Closed-bolt chamber check logic
    if (boltType == Bolt.CLOSED_BOLT && !hasAmmoInBarrel) {
        // Two different chambering cases
        if (useInventoryAmmo) {
            consumeAmmoFromPlayer(1, currentGunItem, gunOperator.needCheckAmmo());
        } else {
            iGun.reduceCurrentAmmoCount(currentGunItem);
        }
        iGun.setBulletInBarrel(currentGunItem, true);
    }
    // Fire the shoot event
    if (MinecraftForge.EVENT_BUS.post(new GunShootEvent(shooter, currentGunItem, LogicalSide.SERVER))) {
        return ShootResult.FORGE_EVENT_CANCEL;
    }

    NetworkHandler.sendToTrackingEntity(new ServerMessageGunShoot(shooter.getId(), currentGunItem), shooter);
    data.lastShootTimestamp = data.shootTimestamp;
    data.heatTimestamp = GunTime.nowMillis();
    data.shootTimestamp = timestamp;
    data.chargeProgress = validateChargeProgress(chargeData, chargeProgress, hasChargeContext);
    // Execute gun shooting logic
    if (iGun instanceof AbstractGunItem logicGun) {
        logicGun.shoot(data, currentGunItem, pitch, yaw, shooter);
    }
    return ShootResult.SUCCESS;
}
```

Custom Gun Continued comprehensive refactor:
- 41 lines inside the `shoot` function
- Separates shooter (`ILivingShooter`) and gun (`IGun`) logic at the mod architecture level
- Gathers `if` guards, extracts the client/server-shared `isIllegalShootState`, and makes `LocalShooterShoot#_shouldForceDisableShoot` explicitly mirror `LivingShooterShoot#_shouldForceDisableShoot`
- Extracts the isomorphic design "three steps of using a gun" reused by all `LivingShooterAspect`/`LocalShooterAspect`, with 3 blank lines splitting into 4 segments:
	- `1` Held gun check
	- `2.1` Check state locks / `2.2` Check state
	- `3` IGunRuntime operation result -> Shooter state
	- Each step is a separate code segment, each no more than 15 lines, isolated from one another
- When focusing on the shooter's shooting flow, no observation complexity of gun logic is introduced; when focusing on internal gun logic, it is decoupled from the shooter's own state
```java
public ShootResult shoot(Supplier<Float> pitch, Supplier<Float> yaw,
                          long clientFromBaseToCurrentTimeMs,
                          float chargeProgress) {
    // 1. Held gun check
    if (this.shooterProperty.currentGunItem == null) return ShootResult.NOT_DRAW;
    ItemStack gunItem = this.shooterProperty.currentGunItem.get();
    @Nullable IGun iGun = IGunGetter.fromItemStack(gunItem);
    if (iGun == null) return ShootResult.NOT_GUN;

    final long currentTimeMillis = System.currentTimeMillis();
    ILivingShooter iLivingShooter = ILivingShooterGetter.cgc$fromLivingEntity(this.livingShooter);
    if ( // 2.2 Check state
            // States where shooting is prohibited
            _shouldForceDisableShoot()
            // Melee cooldown
            || iLivingShooter.cgc$_getMeleeCooldownMs(currentTimeMillis) > 0
            // Server shoot cooldown
            || SyncConfig.SERVER_SHOOT_COOLDOWN_V.get() && isInServerShootCooldown(currentTimeMillis, clientFromBaseToCurrentTimeMs)
    ) return ShootResult.PRE_STATE_CHECK;

    { // 3. IGunRuntime operation result -> Shooter state
        /**
         * The default implementation of {@link IGunAttackRuntime#shooterFire} is {@link GunAttackManager#shooterFire}
         */
        @NotNull IGunAttackRuntime.ShooterFireResult shooterFireResult = iGun.shooterFire(this.shooterProperty, iGun, gunItem, iLivingShooter, this.livingShooter, pitch, yaw, chargeProgress);
        if (!shooterFireResult.isSuccess()) {
            return ShootResult.SHOOTER_FIRE_FAILED;
        }
        this.shooterProperty.lastShootTimestamp = this.shooterProperty.shootTimestamp;
        this.shooterProperty.shootTimestamp = clientFromBaseToCurrentTimeMs;
        this.shooterProperty.heatTimestamp = currentTimeMillis;
        // Send a packet to notify clients
        SendUtils.sendMessageToNearbyPlayers(this.livingShooter,
                new S2CMessageShooterShoot(this.livingShooter.getId(), gunItem));
    }

    /**
     * The default implementation of {@link IGunAttackRuntime#gunFire} is {@link IGunAttackRuntime#gunFire}
     */
    @NotNull IGunAttackRuntime.GunFireResult gunFireResult = iGun.gunFire(this.shooterProperty, iGun, gunItem, iLivingShooter, this.livingShooter, pitch, yaw);
    if (!gunFireResult.isSuccess()) {
        return ShootResult.GUN_FIRE_FAILED;
    }
    return ShootResult.SUCCESS;
}

@ApiStatus.Internal
public boolean _shouldForceDisableShoot() {
    if (isIllegalShootState(this.livingShooter)) return true;

    if ( // 2.2 Check state
            // Reloading
            this.shooterProperty.reloadStateType.isReloading()
            // Switching guns
            || draw.getDrawCooldown() > 0
            // Bolting
            || this.shooterProperty.isBolting
            // Sprinting
            || (this.shooterProperty.sprintTimeS > 0 && !SyncConfig.ENABLE_SPRINT_WHILE_SHOOTING.get())
            // Disable shooting while downed
            || PlayerReviveCompat.isBleeding(this.livingShooter) && PlayerReviveCompat.shouldDisableShoot()
    ) return true;

    return false;
}
```