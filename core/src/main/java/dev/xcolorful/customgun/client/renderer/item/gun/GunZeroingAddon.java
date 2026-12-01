package dev.xcolorful.customgun.client.renderer.item.gun;

import dev.xcolorful.customgun.client.api.event.IClientTickEvent;
import dev.xcolorful.customgun.core.api.event.*;
import dev.xcolorful.customgun.core.api.event.shooter.ShooterSwitchAimEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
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
}
