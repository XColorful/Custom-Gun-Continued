package dev.xcolorful.customgun.client.text.placeholder.attachment;

import dev.xcolorful.customgun.CustomGun;
import dev.xcolorful.customgun.client.api.event.IClientTickEvent;
import dev.xcolorful.customgun.client.util.ClientBallisticSimulation;
import dev.xcolorful.customgun.core.api.event.EventType;
import dev.xcolorful.customgun.core.api.event.IEvent;
import dev.xcolorful.customgun.core.api.event.IEventHandler;
import dev.xcolorful.customgun.core.api.item.IGun;
import dev.xcolorful.customgun.core.api.item.gun.IGunGetter;
import dev.xcolorful.customgun.core.api.resource.ResourceApi;
import dev.xcolorful.customgun.core.api.text.placeholder.IPlaceholderParser;
import dev.xcolorful.customgun.core.api.text.placeholder.attachment.LocalHitDistanceParserTag;
import dev.xcolorful.customgun.core.config.SyncConfig;
import dev.xcolorful.customgun.core.resource.data.data.gun._BulletData;
import dev.xcolorful.customgun.core.resource.instance.data.GunIndexInstance;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * 本地射击测距
 * <ul>
 *     <li>服务端禁用测距仪或无命中目标（如超出渲染区块）时返回 {@code N/A}</li>
 *     <li>开启时按刷新冷却按服务端弹道逐 tick 模拟，命中首个方块或实体时停止</li>
 *     <li>最大距离受本地渲染距离限制；输出为命中点到发射起点的三维距离，不补前导零</li>
 * </ul>
 */
public class LocalHitDistanceParser implements IPlaceholderParser, IEventHandler {
    public static final LocalHitDistanceParser INSTANCE = new LocalHitDistanceParser();
    public static final IPlaceholderParser INSTANCE_OLD1 = new IPlaceholderParser() {
        @Override public String getPlaceholderKey() {
            return LocalHitDistanceParserTag.PLACEHOLDER_KEY_OLD1;
        }
        @Override public @NotNull String parsePlaceholderKey(ItemStack gunItem) {
            return INSTANCE.parsePlaceholderKey(gunItem);
        }
    };

    protected LocalHitDistanceParser() {
    }

    public static void init() {
        CustomGun.getPlaceholderManager().register(INSTANCE);
        CustomGun.getPlaceholderManager().register(INSTANCE_OLD1);
    }

    // --------IPlaceholderParser--------

    @Override
    public String getPlaceholderKey() {
        return LocalHitDistanceParserTag.PLACEHOLDER_KEY;
    }

    @Override
    public @NotNull String parsePlaceholderKey(ItemStack gunItem) {
        if (this.cooldown <= 0) {
            double distance = this.measure(Minecraft.getInstance().player, gunItem);
            this.distanceCache = distance > 0 ? String.valueOf((int) distance) : LocalHitDistanceParserTag.NOT_AVAILABLE;
            this.cooldown = REFRESH_INTERVAL;
        }

        return this.distanceCache;
    }

    // --------IEventHandler--------

    @Override
    public String getEventHandlerName() {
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

    /**
     * 刷新间隔
     */
    public static int REFRESH_INTERVAL = 5;
    /**
     * 射击测距计算冷却，避免数字剧烈跳动以及节约开销
     */
    private int cooldown = 0;
    /**
     * 缓存的计算结果
     */
    private String distanceCache = LocalHitDistanceParserTag.NOT_AVAILABLE;

    private void onClientTick(IClientTickEvent event) {
        if (!SyncConfig.getEnableRangefinder()) {
            this.cooldown = 0;
            this.distanceCache = LocalHitDistanceParserTag.NOT_AVAILABLE;
            return;
        }

        if (this.cooldown > 0) {
            this.cooldown--;
        }
    }

    /**
     * @return 射击测距；未命中或超出渲染范围时返回 {@code 0}
     */
    private double measure(@Nullable LocalPlayer player, ItemStack gunItem) {
        if (player == null) return 0;

        double maxDistance = getMaxDistance();
        if (!(maxDistance > 0)) return 0;

        @Nullable IGun iGun = IGunGetter.fromItemStack(gunItem);
        if (iGun == null) return 0;
        @Nullable GunIndexInstance gunIndexInstance = ResourceApi.getGunIndexInstance(iGun.getGunLocation(gunItem));
        if (gunIndexInstance == null) return 0;
        _BulletData bulletData = gunIndexInstance.getGunData().getBulletData();

        @Nullable ClientBallisticSimulation.SimulationResult result = ClientBallisticSimulation.simulate(player, bulletData, maxDistance);
        return result != null ? result.distance() : 0;
    }

    private static double getMaxDistance() {
        return Minecraft.getInstance().options.getEffectiveRenderDistance() * 16.0;
    }
}
