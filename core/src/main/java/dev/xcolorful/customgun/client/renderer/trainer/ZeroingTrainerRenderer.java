package dev.xcolorful.customgun.client.renderer.trainer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.xcolorful.customgun.client.api.entity.ILocalShooter;
import dev.xcolorful.customgun.client.api.entity.shooter.ILocalShooterGetter;
import dev.xcolorful.customgun.client.api.event.IRenderLevelStageEvent;
import dev.xcolorful.customgun.client.api.event.ISubmitCustomGeometryEvent;
import dev.xcolorful.customgun.client.config.TrainerConfig;
import dev.xcolorful.customgun.client.init.registry.ClientRenderRegistry;
import dev.xcolorful.customgun.client.renderer.item.gun.GunZeroingAddon;
import dev.xcolorful.customgun.client.renderer.level.Shape2D;
import dev.xcolorful.customgun.client.renderer.level.Shape3D;
import dev.xcolorful.customgun.client.util.ClientRenderUtils;
import dev.xcolorful.customgun.core.api.entity.shooter.ILivingShooterGetter;
import dev.xcolorful.customgun.core.api.event.EventType;
import dev.xcolorful.customgun.core.api.event.IEvent;
import dev.xcolorful.customgun.core.api.event.IEventHandler;
import dev.xcolorful.customgun.core.api.minecraft.Color64;
import dev.xcolorful.customgun.core.util.Mth;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

/**
 * 归零训练渲染器
 * <ul>
 *     <li>归零圈渲染</li>
 * </ul>
 */
public class ZeroingTrainerRenderer implements IEventHandler {
    private static class ZeroingTrainerRendererHolder {
        private static final ZeroingTrainerRenderer INSTANCE = new ZeroingTrainerRenderer();
    }
    public static ZeroingTrainerRenderer get() {
        return ZeroingTrainerRendererHolder.INSTANCE;
    }
    protected ZeroingTrainerRenderer() {}

    private int CIRCLE_SEGMENTS = 64;
    private int SPHERE_SEGMENTS = 64;
    private @Nullable Matrix4f currentZoneMatrix;
    private @Nullable VertexConsumer consumer;

    @Override public String getEventHandlerName() {
        return this.getClass().getName();
    }
    @Override
    public void handleEvent(EventType eventType, IEvent event) {
        switch (eventType) {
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

    private void onAfterTranslucent(IRenderLevelStageEvent event) {
        // [1.20.1, 26.2)
//        if (TrainerConfig.ENABLE_ZEROING_ZONE.get()) this.renderZeroingZone(event);
        // [26.2, )
        onReceiveWrongEvent(event.getType());
    }
    private void onSubmitCustomGeometry(ISubmitCustomGeometryEvent event) {
        // [1.20.1, 26.2)
//        onReceiveWrongEvent(event.getType());
        // [26.2, )
        if (TrainerConfig.ENABLE_ZEROING_ZONE.get()) this.renderZeroingZone(event);
    }

    public static int zeroingZoneHeight = 384; // [1.20.1, ) 主世界高度
    public static int zeroingZoneBottom = -64; // [1.20.1, ) 主世界最低点
    /**
     * 渲染归零圈
     */
    private void renderZeroingZone(ISubmitCustomGeometryEvent event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer localPlayer = mc.player;
        if (localPlayer == null) return;

        float smoothZeroing = GunZeroingAddon.get().getSmoothZeroing();
        if (!(smoothZeroing > GunZeroingAddon.MIN_ZEROING_DISTANCE)) return;

        float partialTick = event.getPartialTick();
        float alphaProgress; {
            // 渲染透明度取开镜进度
            ILocalShooter iLocalShooter = ILocalShooterGetter.fromLocalPlayer(localPlayer);
            alphaProgress = iLocalShooter.cgc$getRenderAimingProgress(partialTick);
        }
        if (alphaProgress <= 0) return;
        float maxAlpha = (float) Math.clamp(TrainerConfig.ZEROING_ZONE_TRANSPARENCY.get(), 0f, 1f);

        boolean isSphereZone = TrainerConfig.SPHERE_ZEROING_ZONE.get();
        /*
        解算以发射起点为基准，训练用归零圈用同一中心
        服务端生成子弹时读的也是这个眼位
         */
        Vec3 eyePos = ILivingShooterGetter.cgc$fromLivingEntity(localPlayer).cgc$getShooterEyePos(localPlayer, true);
        final double centerX = eyePos.x();
        final double centerY = isSphereZone ? eyePos.y() : zeroingZoneBottom;
        final double centerZ = eyePos.z();
        Color64 color = Color64._FF5500;
        float r = (float) color.r / 255;
        float g = (float) color.g / 255;
        float b = (float) color.b / 255;
        float a = alphaProgress * maxAlpha;
        float dimX = smoothZeroing;
        float dimY = zeroingZoneHeight;
        Vec3 cameraPos = event.getCamera_getPosition();

        SubmitNodeCollector collector = event.getSubmitNodeCollector();
        PoseStack poseStack = event.getPoseStack();
        collector.submitCustomGeometry(poseStack,
                a < 0.999F
                        ? ClientRenderRegistry.CustomRenderType.SolidTranslucentColor
                        : ClientRenderRegistry.CustomRenderType.SolidOpaqueColor
                , (pose, currentConsumer) -> {

            // 对光影没用，对原版云有用
            consumer = currentConsumer;
            if (!isSphereZone) {
                // 圆柱
                currentZoneMatrix = ClientRenderUtils.createCenterOffsetMatrix(event, centerX, centerY, centerZ, cameraPos);
                Shape2D.drawFilledPolygonCylinder(currentZoneMatrix, consumer, r, g, b, a,
                        (float) dimX, (float) dimY, CIRCLE_SEGMENTS, 0);
            } else {
                // 球
                currentZoneMatrix = ClientRenderUtils.createCenterOffsetMatrix(event, centerX, centerY, centerZ, cameraPos);
                Shape3D.drawFilledSphere(currentZoneMatrix, consumer, r, g, b, a,
                        (float) dimX, SPHERE_SEGMENTS);
            }
        }
        );
    }
}
