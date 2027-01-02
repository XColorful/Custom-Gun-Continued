package dev.xcolorful.customgun.client.renderer.entity;

import dev.xcolorful.customgun.client.api.event.IClientTickEvent;
import dev.xcolorful.customgun.client.api.event.IRenderLevelStageEvent;
import dev.xcolorful.customgun.client.api.event.ISubmitCustomGeometryEvent;
import dev.xcolorful.customgun.client.config.RenderConfig;
import dev.xcolorful.customgun.client.util.ClientWorldUtils;
import dev.xcolorful.customgun.core.api.event.EventType;
import dev.xcolorful.customgun.core.api.event.IEvent;
import dev.xcolorful.customgun.core.api.event.IEventHandler;
import dev.xcolorful.customgun.core.api.item.IGun;
import dev.xcolorful.customgun.core.api.item.gun.IGunGetter;
import dev.xcolorful.customgun.core.config.SyncConfig;
import dev.xcolorful.customgun.core.util.ClassUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * 瞄准弹道渲染器
 * <ul>
 *     <li>启用条件：{@link SyncConfig#ENABLE_AIM_TRAJECTORY}+{@link RenderConfig#RENDER_AIM_TRAJECTORY}+本地玩家旁观模式+目标玩家手持枪械</li>
 *     <li>每tick扫描玩家</li>
 *     <li>记录实体id、朝向、枪射物射击轨迹</li>
 *     <li>渲染阶段按 id 取实体，获取插值后的朝向，将枪射物轨迹对齐后渲染；取不到实体时跳过，不删除 id</li>
 * </ul>
 */
public class AimTrajectoryRenderer implements IEventHandler {
    private static class AimTrajectoryRendererHolder {
        private static final AimTrajectoryRenderer INSTANCE = new AimTrajectoryRenderer();
    }
    public static AimTrajectoryRenderer get() {
        return AimTrajectoryRendererHolder.INSTANCE;
    }
    protected AimTrajectoryRenderer() {}

    @Override public String getEventHandlerName() {
        return this.getClass().getName();
    }
    @Override
    public void handleEvent(EventType eventType, IEvent event) {
        switch (eventType) {
            case CLIENT_TICK_EVENT -> {
                onClientTick((IClientTickEvent) event);
            }
            case RENDER_TRANSLUCENT_EVENT -> {
                onAfterTranslucent((IRenderLevelStageEvent) event);
            }
            case SUBMIT_CUSTOM_GEOMETRY_EVENT -> {
                onSubmitCustomGeometry((ISubmitCustomGeometryEvent) event);
            }
            default -> {
                onReceiveWrongEvent(eventType);
            }
        }
    }

    /**
     * 单个玩家的瞄准弹道
     * @param entityId 目标玩家实体 id
     * @param yaw 计算弹道时的偏航角
     * @param pitch 计算弹道时的俯仰角
     * @param trajectory 枪射物射击轨迹
     */
    private record _AimTrajectory(int entityId, float yaw, float pitch, List<Vec3> trajectory) {}

    private final ClassUtils.ArrayMap<Integer, _AimTrajectory> aimTrajectories = new ClassUtils.ArrayMap<>(_AimTrajectory::entityId);

    private void onClientTick(IClientTickEvent event) {
        if (SyncConfig.getEnableAimTrajectory() && RenderConfig.RENDER_AIM_TRAJECTORY.get()) {
            this.updateAimTrajectories();
        } else if (!this.aimTrajectories.isEmpty()) {
            this.aimTrajectories.clear();
        }
    }

    /**
     * 刷新待渲染瞄准弹道的玩家
     */
    private void updateAimTrajectories() {
        if (!this.aimTrajectories.isEmpty()) this.aimTrajectories.clear();

        Minecraft mc = Minecraft.getInstance();
        LocalPlayer localPlayer = mc.player;
        if (localPlayer == null || mc.level == null) return;

        // 旁观模式才渲染
        if (!localPlayer.isSpectator()) return;

        // 高亮玩家
        if (!RenderConfig.ALWAYS_RENDER_AIM_TRAJECTORY.get() && !mc.options.keySpectatorOutlines.isDown()) return;

        for (LivingEntity livingShooter : mc.level.players()) {
            if (localPlayer.equals(livingShooter)) continue; // 跳过玩家自身

            // 手持枪械检查
            ItemStack gunItem = livingShooter.getMainHandItem();
            @Nullable IGun iGun = IGunGetter.fromItemStack(gunItem);
            if (iGun == null) continue;

            float yaw = livingShooter.getYRot();
            float pitch = livingShooter.getXRot();

            @Nullable List<Vec3> trajectory = this.computeTrajectory(livingShooter, yaw, pitch);
            if (trajectory == null) continue;

            this.aimTrajectories.put(livingShooter.getId(), new _AimTrajectory(livingShooter.getId(), yaw, pitch, trajectory));
        }
    }

    /**
     * @return 枪射物射击轨迹；无法计算时返回 {@code null}
     */
    private @Nullable List<Vec3> computeTrajectory(LivingEntity livingShooter,
                                                   float yaw, float pitch) {
        // TODO 计算枪射物射击轨迹
        return null;
    }

    private void onAfterTranslucent(IRenderLevelStageEvent event) {
        // [1.20.1, 26.2)
        this.renderAimTrajectories(event);
        // [26.2, )
//        onReceiveWrongEvent(event.getType());
    }
    private void onSubmitCustomGeometry(ISubmitCustomGeometryEvent event) {
        // [1.20.1, 26.2)
        onReceiveWrongEvent(event.getType());
        // [26.2, )
//        this.renderAimTrajectories(event);
    }

    private void renderAimTrajectories(IRenderLevelStageEvent event) { // [26.2, ) ISubmitCustomGeometryEvent event
        if (this.aimTrajectories.isEmpty()) return;

        Minecraft mc = Minecraft.getInstance();
        ClientLevel clientLevel = mc.level;
        if (clientLevel == null) return;

        float partialTick = event.getPartialTick();
        for (_AimTrajectory aimTrajectory : this.aimTrajectories) {
            @Nullable Entity entity = ClientWorldUtils.getEntityById(clientLevel, aimTrajectory.entityId);
            if (entity == null) continue;

            // TODO 获取实体插值后的朝向，将枪射物轨迹对齐后渲染
        }
    }
}
