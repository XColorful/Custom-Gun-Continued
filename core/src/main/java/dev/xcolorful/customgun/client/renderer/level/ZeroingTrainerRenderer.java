package dev.xcolorful.customgun.client.renderer.level;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.xcolorful.customgun.client.api.entity.ILocalShooter;
import dev.xcolorful.customgun.client.api.entity.shooter.ILocalShooterGetter;
import dev.xcolorful.customgun.client.api.event.IRenderLevelStageEvent;
import dev.xcolorful.customgun.client.init.registry.ClientRenderRegistry;
import dev.xcolorful.customgun.client.renderer.item.gun.GunZeroingAddon;
import dev.xcolorful.customgun.client.util.ClientRenderUtils;
import dev.xcolorful.customgun.core.api.event.EventType;
import dev.xcolorful.customgun.core.api.event.IEvent;
import dev.xcolorful.customgun.core.api.event.IEventHandler;
import dev.xcolorful.customgun.core.api.minecraft.Color64;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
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
        if (eventType == EventType.RENDER_TRANSLUCENT_EVENT) {
            onAfterTranslucent((IRenderLevelStageEvent) event);
        } else {
            onReceiveWrongEvent(eventType);
        }
    }

    private void onAfterTranslucent(IRenderLevelStageEvent event) {
        this.renderZeroingZone(event);
    }

    public static int zeroingZoneHeight = 384; // [1.20.1, ) 主世界高度
    public static int zeroingZoneBottom = -64; // [1.20.1, ) 主世界最低点
    /**
     * 渲染归零圈
     */
    private void renderZeroingZone(IRenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer localPlayer = mc.player;
        if (localPlayer == null) return;

        int localZeroing = GunZeroingAddon.get().getZeroing();
        if (localZeroing <= 0) return;

        float alphaProgress; {
            // 渲染透明度取开镜进度
            ILocalShooter iLocalShooter = ILocalShooterGetter.fromLocalPlayer(localPlayer);
            alphaProgress = iLocalShooter.cgc$getRenderAimingProgress(event.getPartialTick());
        }
        if (alphaProgress <= 0) return;

        float partialTick = event.getPartialTick();
        Vec3 centerPosition = localPlayer.getPosition(partialTick);
        Color64 color = Color64._55FFFF; // aqua
        float r = (float) color.r / 256;
        float g = (float) color.g / 256;
        float b = (float) color.b / 256;
        float a = alphaProgress / 2; // 半透明
        float dimX = localZeroing;
        float dimY = zeroingZoneHeight;
        Vec3 cameraPos = event.getCamera_getPosition();

        MultiBufferSource.BufferSource bufferSource = mc.renderBuffers().bufferSource();
        // 对光影没用，对原版云有用
        consumer = bufferSource.getBuffer(alphaProgress < 0.999F ? ClientRenderRegistry.CustomRenderType.SolidTranslucentColor : ClientRenderRegistry.CustomRenderType.SolidOpaqueColor);

        if (true) {
            // 圆柱
            currentZoneMatrix = ClientRenderUtils.createCenterOffsetMatrix(event, centerPosition.x(), zeroingZoneBottom, centerPosition.z(), cameraPos);
            Shape2D.drawFilledPolygonCylinder(currentZoneMatrix, consumer, r, g, b, a,
                    (float) dimX, (float) dimY, CIRCLE_SEGMENTS, 0);
        } else {
            // 球
            currentZoneMatrix = ClientRenderUtils.createCenterOffsetMatrix(event, centerPosition.x(), centerPosition.y(), centerPosition.z(), cameraPos);
            Shape3D.drawFilledSphere(currentZoneMatrix, consumer, r, g, b, a,
                    (float) dimX, SPHERE_SEGMENTS);
        }
    }
}
