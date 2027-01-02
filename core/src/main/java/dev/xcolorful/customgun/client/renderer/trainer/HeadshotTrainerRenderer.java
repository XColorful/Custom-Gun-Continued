package dev.xcolorful.customgun.client.renderer.trainer;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.xcolorful.customgun.client.api.event.IClientTickEvent;
import dev.xcolorful.customgun.client.api.event.IRenderLevelStageEvent;
import dev.xcolorful.customgun.client.api.event.ISubmitCustomGeometryEvent;
import dev.xcolorful.customgun.client.config.TrainerConfig;
import dev.xcolorful.customgun.client.init.registry.ClientRenderRegistry;
import dev.xcolorful.customgun.client.renderer.level.Shape3D;
import dev.xcolorful.customgun.client.util.ClientRenderUtils;
import dev.xcolorful.customgun.client.util.ClientWorldUtils;
import dev.xcolorful.customgun.core.api.entity.IBulletVictimEntity;
import dev.xcolorful.customgun.core.api.entity.victim.IBulletVictimEntityGetter;
import dev.xcolorful.customgun.core.api.event.EventType;
import dev.xcolorful.customgun.core.api.event.IEvent;
import dev.xcolorful.customgun.core.api.event.IEventHandler;
import dev.xcolorful.customgun.core.api.item.IGun;
import dev.xcolorful.customgun.core.api.item.gun.IGunGetter;
import dev.xcolorful.customgun.core.api.minecraft.Color64;
import dev.xcolorful.customgun.core.config.SyncConfig;
import dev.xcolorful.customgun.core.util.ClassUtils;
import dev.xcolorful.customgun.core.util.Mth;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

/**
 * 爆头训练渲染器
 * <ul>
 *     <li>启用条件：{@link SyncConfig#ENABLE_HEADSHOT_TRAINER}+{@link TrainerConfig#ENABLE_HEADSHOT_HITBOX}+本地玩家手持枪械</li>
 *     <li>每 tick 扫描玩家或全部实体</li>
 *     <li>{@link IBulletVictimEntity#cgc$getHeadAABB} 返回非 {@code null} 为过滤条件，记录实体 id</li>
 *     <li>渲染阶段按 id 取实体并渲染爆头碰撞箱；取不到实体时跳过，不删除 id</li>
 * </ul>
 */
public class HeadshotTrainerRenderer implements IEventHandler {
    private static class HeadshotTrainerRendererHolder {
        private static final HeadshotTrainerRenderer INSTANCE = new HeadshotTrainerRenderer();
    }
    public static HeadshotTrainerRenderer get() {
        return HeadshotTrainerRendererHolder.INSTANCE;
    }
    protected HeadshotTrainerRenderer() {}

    private @Nullable Matrix4f currentZoneMatrix;
    private @Nullable VertexConsumer consumer;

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

    private final ClassUtils.ArraySet<Integer> headshotEntityIds = new ClassUtils.ArraySet<>();

    private void onClientTick(IClientTickEvent event) {
        if (SyncConfig.getEnableHeadshotTrainer() && TrainerConfig.ENABLE_HEADSHOT_HITBOX.get()) {
            this.updateHeadshotEntity();
        } else if (!this.headshotEntityIds.isEmpty()) {
            this.headshotEntityIds.clear();
        }
    }

    /**
     * 刷新待渲染爆头框的实体
     */
    private void updateHeadshotEntity() {
        if (!this.headshotEntityIds.isEmpty()) this.headshotEntityIds.clear();

        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) return;

        // 手持枪械检查
        ItemStack gunItem = player.getMainHandItem();
        @Nullable IGun iGun = IGunGetter.fromItemStack(gunItem);
        if (iGun == null) return;

        Iterable<? extends Entity> entities = TrainerConfig.ENABLE_ALL_HEADSHOT_HITBOX.get() ? mc.level.entitiesForRendering() : mc.level.players();
        for (Entity entity : entities) {
            if (player.equals(entity)) continue; // 跳过玩家自身

            @Nullable AABB headAABB; {
                @Nullable IBulletVictimEntity victimEntity = IBulletVictimEntityGetter.fromEntity(entity);
                if (victimEntity == null) continue;
                headAABB = victimEntity.cgc$getHeadAABB(entity);
            }
            if (headAABB == null) continue;

            this.headshotEntityIds.add(entity.getId());
        }
    }

    private void onAfterTranslucent(IRenderLevelStageEvent event) {
        // [1.20.1, 26.2)
        this.renderHeadshots(event);
        // [26.2, )
//        onReceiveWrongEvent(event.getType());
    }
    private void onSubmitCustomGeometry(ISubmitCustomGeometryEvent event) {
        // [1.20.1, 26.2)
        onReceiveWrongEvent(event.getType());
        // [26.2, )
//        this.renderHeadshots(event);
    }

    private void renderHeadshots(IRenderLevelStageEvent event) { // [26.2, ) ISubmitCustomGeometryEvent event
        if (this.headshotEntityIds.isEmpty()) return;

        Minecraft mc = Minecraft.getInstance();
        ClientLevel clientLevel = mc.level;
        if (clientLevel == null) return;

        float partialTick = event.getPartialTick();
        float a = (float) Mth.clamp(TrainerConfig.HEADSHOT_HITBOX_TRANSPARENCY.get(), 0f, 1f);
        if (a <= 0) return;

        Color64 color = Color64._FF5500;
        float r = (float) color.r / 255;
        float g = (float) color.g / 255;
        float b = (float) color.b / 255;
        Vec3 cameraPos = event.getCamera_getPosition();

        MultiBufferSource.BufferSource bufferSource = mc.renderBuffers().bufferSource();
        VertexConsumer currentConsumer = bufferSource.getBuffer(
                a < 0.999F
                        ? ClientRenderRegistry.CustomRenderType.SolidTranslucentColor
                        : ClientRenderRegistry.CustomRenderType.SolidOpaqueColor
        ); {

            // 对光影没用，对原版云有用
            consumer = currentConsumer;

            for (int entityId : this.headshotEntityIds) {
                @Nullable Entity entity = ClientWorldUtils.getEntityById(clientLevel, entityId);
                if (entity == null) continue;

                @Nullable AABB headAABB; {
                    @Nullable IBulletVictimEntity victimEntity = IBulletVictimEntityGetter.fromEntity(entity);
                    if (victimEntity == null) continue;
                    headAABB = victimEntity.cgc$getHeadAABB(entity);
                }
                if (headAABB == null) continue;

                AABB worldBox = headAABB.move(entity.getEyePosition(partialTick));
                double centerX = (worldBox.minX + worldBox.maxX) / 2.0D;
                double centerY = (worldBox.minY + worldBox.maxY) / 2.0D;
                double centerZ = (worldBox.minZ + worldBox.maxZ) / 2.0D;
                double dimX = (worldBox.maxX - worldBox.minX) / 2.0D;
                double dimY = (worldBox.maxY - worldBox.minY) / 2.0D;
                double dimZ = (worldBox.maxZ - worldBox.minZ) / 2.0D;

                currentZoneMatrix = ClientRenderUtils.createCenterOffsetMatrix(event, centerX, centerY, centerZ, cameraPos);
                Shape3D.drawFilledCuboid(currentZoneMatrix, consumer, r, g, b, a,
                        (float) dimX, (float) dimY, (float) dimZ);
            }
        }
    }
}
