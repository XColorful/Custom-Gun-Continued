package dev.xcolorful.customgun.client.renderer.item.gun;

import dev.xcolorful.customgun.CustomGun;
import dev.xcolorful.customgun.client.api.event.IClientTickEvent;
import dev.xcolorful.customgun.core.api.event.*;
import dev.xcolorful.customgun.core.api.event.projectile.ProjectileHitBlockEvent;
import dev.xcolorful.customgun.core.api.event.shooter.ShooterSwitchAimEvent;
import dev.xcolorful.customgun.core.resource.data.data.attachment._SimpleModifierData;
import dev.xcolorful.customgun.core.resource.data.data.gun._InaccuracyData;
import dev.xcolorful.customgun.core.util.ChatUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * 负责第一人称的归零视角矫正
 * <ul>
 *     <li>不改玩家朝向 (服务端信息)</li>
 *     <li>只修改渲染朝向</li>
 *     <li>每 client tick 和 {@link ShooterSwitchAimEvent} 更新一次归零信息</li>
 *     <li>渲染时直接读字段计算 (避免引入NBT开销)</li>
 * </ul>
 */
public class GunZeroingAddon implements IEventHandler {
    private static class GunZeroingAddonHolder {
        private static final GunZeroingAddon INSTANCE = new GunZeroingAddon();
    }
    public static GunZeroingAddon get() {
        return GunZeroingAddonHolder.INSTANCE;
    }
    protected GunZeroingAddon() {}
    @Override public String getEventHandlerName() {
        return this.getClass().getName();
    }
    @Override
    public void handleEvent(EventType eventType, IEvent event) {
        if (eventType == EventType.CLIENT_TICK_EVENT) {
            onClientTick((IClientTickEvent) event);
        } else {
            onReceiveWrongEvent(eventType);
        }
    }

    private void onClientTick(IClientTickEvent event) {
    }
    private void checkAndUpdate() {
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
        return 0;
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
        public static final float bulletSpeed = 840; // 不取整
        public static final float gravity = 0.0245f;
        public static final float friction = 0.03322f;
        public static final float[] recoilRange = new float[]{0, 0};
        public static final _InaccuracyData inaccuracyData = new _InaccuracyData();
        public static final @Nullable _SimpleModifierData nullModifier = null;
        static {
            inaccuracyData.setStand(0);
            inaccuracyData.setMove(0);
            inaccuracyData.setRide(0);
            inaccuracyData.setSneak(0);
            inaccuracyData.setProne(0);
            inaccuracyData.setAim(0);
            inaccuracyData.setLevitate(0);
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
