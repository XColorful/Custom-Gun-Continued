package dev.xcolorful.customgun.client.renderer.item.gun;

import dev.xcolorful.customgun.CustomGun;
import dev.xcolorful.customgun.client.api.entity.shooter.ILocalShooterGetter;
import dev.xcolorful.customgun.client.api.event.IClientTickEvent;
import dev.xcolorful.customgun.client.api.event.IComputeCameraAnglesEvent;
import dev.xcolorful.customgun.core.api.entity.shooter.ILivingShooterGetter;
import dev.xcolorful.customgun.core.api.entity.shooter.modifier.ShooterGunModifierCache;
import dev.xcolorful.customgun.core.api.event.*;
import dev.xcolorful.customgun.core.api.event.projectile.ProjectileHitBlockEvent;
import dev.xcolorful.customgun.core.api.event.shooter.ShooterSwitchAimEvent;
import dev.xcolorful.customgun.core.api.item.IGun;
import dev.xcolorful.customgun.core.api.item.attachment.AttachmentCategory;
import dev.xcolorful.customgun.core.api.item.attachment.AttachmentNBTAccessor;
import dev.xcolorful.customgun.core.api.item.attachment.modifier.AttachmentModifierType;
import dev.xcolorful.customgun.core.api.item.gun.IGunGetter;
import dev.xcolorful.customgun.core.api.item.gun.modifier.IBulletSpeedModifier;
import dev.xcolorful.customgun.core.api.resource.ResourceApi;
import dev.xcolorful.customgun.core.config.SyncConfig;
import dev.xcolorful.customgun.core.projectile.physics.ProjectilePhysicsManager;
import dev.xcolorful.customgun.core.resource.data.data.AttachmentData;
import dev.xcolorful.customgun.core.resource.data.data.attachment._ScopeData;
import dev.xcolorful.customgun.core.resource.data.data.gun._BulletData;
import dev.xcolorful.customgun.core.resource.instance.data.AttachmentIndexInstance;
import dev.xcolorful.customgun.core.resource.instance.data.GunIndexInstance;
import dev.xcolorful.customgun.core.util.ChatUtils;
import dev.xcolorful.customgun.core.util.MathUtil;
import dev.xcolorful.customgun.core.util.Mth;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

/**
 * 负责第一人称的归零视角矫正
 * <ul>
 *     <li>不改玩家朝向 (服务端信息)</li>
 *     <li>只修改渲染朝向</li>
 *     <li>每 client tick 和 {@link ShooterSwitchAimEvent} 更新一次归零信息</li>
 *     <li>渲染时直接读字段计算 (避免引入NBT开销)</li>
 *     <li>每帧在 {@link EventType#COMPUTE_CAMERA_ANGLES_EVENT} 取归零信息精确计算</li>
 * </ul>
 * 计算方式见 {@link ProjectilePhysicsManager#zeroingCalculation}；
 * 修正角度按开镜进度从 0 过渡到 100%，第三视角不生效。
 */
public class GunZeroingAddon implements IEventHandler {
    private static class GunZeroingAddonHolder {
        private static final GunZeroingAddon INSTANCE = new GunZeroingAddon();
    }
    public static GunZeroingAddon get() {
        return GunZeroingAddonHolder.INSTANCE;
    }
    protected GunZeroingAddon() {}

    /**
     * 归零距离低于该值时视为不生效（修正量可忽略）
     */
    public static final float MIN_ZEROING_DISTANCE = 0.5F;

    /**
     * 换挡时归零距离的平滑过渡
     */
    private static final MathUtil.SecondOrderDynamics SMOOTH_ZEROING = new MathUtil.SecondOrderDynamics(1.2f, 1.2f, 0.5f, 0);

    @Override public String getEventHandlerName() {
        return this.getClass().getName();
    }
    @Override
    public void handleEvent(EventType eventType, IEvent event) {
        switch (eventType) {
            case CLIENT_TICK_EVENT -> onClientTick((IClientTickEvent) event);
            case COMPUTE_CAMERA_ANGLES_EVENT -> onComputeCameraAngles((IComputeCameraAnglesEvent) event);
            default -> onReceiveWrongEvent(eventType);
        }
    }

    private void onClientTick(IClientTickEvent event) {
        if (!checkAndUpdate()) {
            this.zeroing = 0;
        }
    }

    /**
     * 从手持枪械的瞄具 NBT 读取归零档位，换算成归零距离
     * @return 是否更新了状态，返回 {@code false} 即停止归零
     */
    private boolean checkAndUpdate() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return false;

        ItemStack gunItem = player.getMainHandItem();
        @Nullable IGun iGun = IGunGetter.fromItemStack(gunItem);
        if (iGun == null) return false;

        final var SCOPE = AttachmentCategory.SCOPE;
        @Nullable CompoundTag scopeCustomDataTag = iGun.getAttachmentCustomDataTag(gunItem, SCOPE);
        if (scopeCustomDataTag == null) return false;

        var scopeLocation = iGun.getAttachmentLocation(gunItem, SCOPE);
        @Nullable AttachmentIndexInstance attachmentIndexInstance = ResourceApi.getAttachmentIndexInstance(scopeLocation);
        if (attachmentIndexInstance == null) return false;

        AttachmentData attachmentData = attachmentIndexInstance.getAttachmentData();
        @Nullable _ScopeData scopeData = attachmentData.getScopeData();
        if (scopeData == null) return false;
        int @Nullable [] scopeZeroing = scopeData.getScopeZeroing();
        if (scopeZeroing == null || scopeZeroing.length == 0) return false;

        int scopeZeroingIndex = AttachmentNBTAccessor.INSTANCE.getScopeZeroingIndex(scopeCustomDataTag);
        int zeroingIndex = Mth.clamp(scopeZeroingIndex, 0, scopeZeroing.length - 1);
        this.zeroing = scopeZeroing[zeroingIndex];
        return true;
    }

    private int zeroing = 0;

    /**
     * @return 归零距离（用于GUI显示固定数字）
     */
    public int getZeroing() {
        return this.zeroing;
    }

    /**
     * @return 平滑归零距离（用于渲染视角修正）
     */
    public float getSmoothZeroing() {
        return SMOOTH_ZEROING.get();
    }

    /**
     * 按归零解算结果偏转第一人称摄像机朝向
     * <ul>
     *     <li>只改摄像机角度，不改玩家朝向（服务端仍按玩家朝向发射）</li>
     *     <li>偏转量按开镜进度生效，因此非开镜与第三视角都不会有归零效果</li>
     *     <li>{@link GunCameraHelper} 会在同一事件里按后坐力样条改写玩家朝向</li>
     *     <li>归零必须读到改写后的朝向（即服务端能读到的值），因此要在它之后执行</li>
     *     <li>因此事件监听需注册在 {@link GunCameraHelper} 之后</li>
     * </ul>
     */
    private void onComputeCameraAngles(IComputeCameraAnglesEvent event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) return;

        // 归零距离的换挡平滑与开镜进度、视角无关，先推进以保持独立
        float zeroingDistance = SMOOTH_ZEROING.update_tick_get(this.zeroing);
        if (!(zeroingDistance > MIN_ZEROING_DISTANCE)) return;

        if (!mc.options.getCameraType().isFirstPerson()) return;

        float partialTicks = (float) event.getPartialTick();
        float aimingProgress = ILocalShooterGetter.fromLocalPlayer(player).cgc$getRenderAimingProgress(partialTicks);
        if (!(aimingProgress > 0.0F)) return;

        ItemStack gunItem = player.getMainHandItem();
        @Nullable IGun iGun = IGunGetter.fromItemStack(gunItem);
        if (iGun == null) return;

        @Nullable GunIndexInstance gunIndexInstance = ResourceApi.getGunIndexInstance(iGun.getGunLocation(gunItem));
        if (gunIndexInstance == null) return;
        _BulletData bulletData = gunIndexInstance.getGunData().getBulletData();

        float bulletSpeedPerTick = _getBulletSpeedPerTick(player, bulletData);
        if (!(bulletSpeedPerTick > 0.0F)) return;

        // 实际发射朝向 = 玩家朝向，与服务端读到的发射方向一致；屏幕上看到的朝向将在此基础上偏转
        @Nullable Vec3 aimDirection = ProjectilePhysicsManager.zeroingCalculation(
                player.getXRot(), player.getYRot(),
                bulletSpeedPerTick,
                player.getDeltaMovement(), player.onGround(),
                bulletData.getGravity(), bulletData.getFriction(),
                zeroingDistance,
                (int) (bulletData.getLifetimeSeconds() * 20.0F));
        if (aimDirection == null) return;

        // 与 Entity#getViewVector 一致的朝向约定
        float screenPitch = (float) -Math.toDegrees(Math.asin(Mth.clamp(aimDirection.y, -1.0D, 1.0D)));
        float screenYaw = (float) Math.toDegrees(Math.atan2(-aimDirection.x, aimDirection.z));

        float deltaPitch = screenPitch - player.getXRot();
        float deltaYaw = Mth.wrapDegrees(screenYaw - player.getYRot());

        event.setPitch(Mth.clamp(event.getPitch() + deltaPitch * aimingProgress, -90.0F, 90.0F));
        event.setYaw(event.getYaw() + deltaYaw * aimingProgress);
    }

    /**
     * 与服务端 {@code _DefaultGunFire} 的子弹速度计算保持一致
     */
    @ApiStatus.Internal
    public static float _getBulletSpeedPerTick(LocalPlayer player, _BulletData bulletData) {
        @Nullable ShooterGunModifierCache shooterGunModifierCache = ILivingShooterGetter.cgc$fromLivingEntity(player).cgc$getGunModifierCache();
        @Nullable Float modifiedSpeed = shooterGunModifierCache != null
                ? IBulletSpeedModifier.getValue(shooterGunModifierCache, AttachmentModifierType.BULLET_SPEED)
                : null;
        float speed = modifiedSpeed != null ? modifiedSpeed : bulletData.getBulletSpeed();
        speed = (float) (speed * SyncConfig.getProjectileSpeedMultiplier());
        return Mth.clamp(speed / 20.0F, 0.0F, Float.MAX_VALUE);
    }

    public static class Notifier implements ICustomEventHandler {
        private static class NotifierHolder {
            private static final Notifier INSTANCE = new Notifier();
        }
        public static Notifier get() {
            return NotifierHolder.INSTANCE;
        }
        protected Notifier() {}
        @Override public String getEventHandlerName() {
            return this.getClass().getName();
        }
        @Override
        public void handleEvent(CustomEventType eventType, ICustomEvent event) {
            if (eventType == CustomEventType.SHOOTER_SWITCH_AIM_EVENT) {
                onSwitchAim((ShooterSwitchAimEvent) event);
            } else {
                onReceiveWrongEvent(eventType);
            }
        }

        private void onSwitchAim(ShooterSwitchAimEvent event) {
            if (event.getLogicalSide().isServer()) return;

            if (event.getIsAiming()) {
                checkUpdate(event.getLivingShooter());
            }
        }
        /**
         * 检查是否是当前本地玩家触发
         */
        private void checkUpdate(@Nullable LivingEntity livingShooter) {
            if (livingShooter == null) return;

            LocalPlayer localPlayer = Minecraft.getInstance().player;
            if (!livingShooter.equals(localPlayer)) return;

            GunZeroingAddon.get().checkAndUpdate();
        }
    }

    /**
     * 测试用日志
     */
    @Deprecated(forRemoval = true)
    public static class Debugger implements ICustomEventHandler {
        private static class DebuggerHolder {
            private static final Debugger INSTANCE = new Debugger();
        }
        public static Debugger get() {
            return DebuggerHolder.INSTANCE;
        }
        protected Debugger() {}
        @Override public String getEventHandlerName() {
            return this.getClass().getName();
        }
        @Override
        public void handleEvent(CustomEventType eventType, ICustomEvent event) {
            switch (eventType) {
                case PROJECTILE_HIT_BLOCK_EVENT -> {
                    onProjectileHitBlock((ProjectileHitBlockEvent) event);
                }
                default -> {
                    onReceiveWrongEvent(eventType);
                }
            }
        }
        public static void onGunFire(Level level, Vec3 spawnPos) {
            if (level instanceof ServerLevel serverLevel) {
                ChatUtils.sendMessageToAllPlayers(serverLevel, String.format("Gun Projectile %s", spawnPos));
            } else {
                CustomGun.LOGGER.debug("(Non ServerLevel) Gun Projectile spawn position: {}", spawnPos);
            }
        }
        private void onProjectileHitBlock(ProjectileHitBlockEvent event) {
            // 纯服务端事件
            // 发送落点信息
            ServerLevel serverLevel = (ServerLevel) event.getGunProjectile().level();
            Vec3 pos = event.getBlockHitResult().getLocation();
            ChatUtils.sendMessageToAllPlayers(serverLevel, String.format("Hit %s", pos));
        }
    }
}
