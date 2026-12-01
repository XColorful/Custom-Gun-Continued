package dev.xcolorful.customgun.client.renderer.item.gun;

import dev.xcolorful.customgun.client.api.event.IClientTickEvent;
import dev.xcolorful.customgun.core.api.event.EventType;
import dev.xcolorful.customgun.core.api.event.IEvent;
import dev.xcolorful.customgun.core.api.event.IEventHandler;

/**
 * 负责第一人称的归零视角矫正
 * <ul>
 *     <li>不改玩家朝向 (服务端信息)</li>
 *     <li>只修改渲染朝向</li>
 *     <li>每 client tick 更新一次归零信息，渲染时直接读字段计算 (避免引入NBT开销)</li>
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
}
