package dev.xcolorful.customgun.client.util;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.renderpearl.api.vertex.VertexFormatElement;
import dev.xcolorful.customgun.client.api.event.IRenderLevelStageEvent;
import dev.xcolorful.customgun.client.api.event.ISubmitCustomGeometryEvent;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

public class ClientRenderUtils {

    public static @NotNull Identifier getMissingTextureLocation() {
        return MissingTextureAtlasSprite.getLocation();
    }

    public static Identifier getSkinTextureLocation(LocalPlayer clientPlayer) {
        return clientPlayer.getSkin().body().texturePath();
    }

    public static boolean getShowDebugScreen() {
        // [1.20.1, 1.20.2)
//        return Minecraft.getInstance()
//                .options
//                .renderDebug;

        // [1.20.2, )
        return Minecraft.getInstance()
                .getDebugOverlay()
                .showDebugScreen();
    }

    /**
     * @return partialTick
     */
    public static float getRenderFrameTime() {
        // 1.20.1-1.20.4
//      return Minecraft.getInstance().getFrameTime();

        // 1.21.1
//      return Minecraft.getInstance()
//              .getTimer()
//              .getGameTimeDeltaPartialTick(false);

        // 1.21.4
        return Minecraft.getInstance()
                .getDeltaTracker()
                .getGameTimeDeltaPartialTick(false);
    }

    public static float getCameraXRot(Camera camera) {
        return camera.xRot();
    }
    public static float getCameraYRot(Camera camera) {
        return camera.yRot();
    }
    public static Entity getEntity(Camera camera) {
        return camera.entity();
    }

    public static Camera getMainCamera(Minecraft minecraft) {
        return minecraft.gameRenderer.mainCamera();
    }
    public static RenderTarget getMainRenderTarget(Minecraft minecraft) {
        return minecraft.gameRenderer.mainRenderTarget();
    }

    /**
     * 创建一个新的模型视图矩阵
     * 该矩阵基于 baseModelView, 并应用了平移到指定世界中心点的变换 (同时抵消了相机偏移)
     */
    @Deprecated(forRemoval = false)
    public static Matrix4f createCenterOffsetMatrix(Matrix4f baseModelView, Vec3 worldCenter, Vec3 cameraPos) {
        return createCenterOffsetMatrix(baseModelView, worldCenter.x, worldCenter.y, worldCenter.z, cameraPos);
    }
    public static Matrix4f createCenterOffsetMatrix(Matrix4f baseModelView, double centerX, double centerY, double centerZ, Vec3 cameraPos) {
        Matrix4f matrix = baseModelView != null ? new Matrix4f(baseModelView) : new Matrix4f();
        // 平移到目标中心点，并抵消相机位置
        matrix.translate(
                (float) (centerX - cameraPos.x()),
                (float) (centerY - cameraPos.y()),
                (float) (centerZ - cameraPos.z()));
        return matrix;
    }

    /**
     * MC各版本通用
     */
    @Deprecated(forRemoval = false)
    public static Matrix4f createCenterOffsetMatrix(IRenderLevelStageEvent event, Vec3 worldCenter, Vec3 cameraPos) {
        return createCenterOffsetMatrix(new Matrix4f(), worldCenter.x, worldCenter.y, worldCenter.z, cameraPos);
    }
    public static Matrix4f createCenterOffsetMatrix(IRenderLevelStageEvent event, double centerX, double centerY, double centerZ, Vec3 cameraPos) {
        return createCenterOffsetMatrix(new Matrix4f(), centerX, centerY, centerZ, cameraPos);
    }
    public static Matrix4f createCenterOffsetMatrix(ISubmitCustomGeometryEvent event, Vec3 worldCenter, Vec3 cameraPos) {
        return createCenterOffsetMatrix(new Matrix4f(), worldCenter.x, worldCenter.y, worldCenter.z, cameraPos);
    }
    public static Matrix4f createCenterOffsetMatrix(ISubmitCustomGeometryEvent event, double centerX, double centerY, double centerZ, Vec3 cameraPos) {
        return createCenterOffsetMatrix(new Matrix4f(), centerX, centerY, centerZ, cameraPos);
    }

    /**
     * 应用原版 {@code ItemTransform} 到 {@link PoseStack} 顶部
     * <ul>
     *     <li>[1.20.1, 1.21.6) {@code apply(boolean, PoseStack)}，直接传入 {@link PoseStack}</li>
     *     <li>[1.21.6, 26.1.x) {@code apply(boolean, PoseStack.Pose)}，传入 {@code poseStack.last()}，且自带 (-0.5,-0.5,-0.5) 平移</li>
     *     <li>[26.1.x, ) {@code ItemTransform} 包路径移到 cuboid，{@code apply} 签名与语义同上</li>
     * </ul>
     * 如需保留 1.21.6 原版 (-0.5,-0.5,-0.5) 平移，改用 {@link #applyItemTransform_1_21_6}
     */
    public static void applyItemTransform(@Nullable ItemTransform transform,
                                          boolean leftHand,
                                          PoseStack poseStack) {
        if (transform == null) return;

        // [1.20.1, 1.21.6)
//        transform.apply(leftHand, poseStack);

        // [1.21.6, )
        transform.apply(leftHand, poseStack.last());
        poseStack.translate(0.5F, 0.5F, 0.5F);
    }
    /**
     * 含 (-0.5,-0.5,-0.5) 平移
     * <li>没有什么特殊需求一般就用 {@link #applyItemTransform}</li>
     */
    public static void applyItemTransform_1_21_6(@Nullable ItemTransform transform,
                                                 boolean leftHand,
                                                 PoseStack poseStack) {
        if (transform == null) return;

        // [1.20.1, 1.21.6)
//        transform.apply(leftHand, poseStack);
//        poseStack.translate(-0.5F, -0.5F, -0.5F);

        // [1.21.6, )
        transform.apply(leftHand, poseStack.last());
    }

    /**
     * [26.1.x, ) 移除了 {@code VertexFormatElement.Usage} 与 {@code usage()}，元素改为具名常量（UV0/UV1/UV2）
     */
    @Deprecated(since = "26.1.x")
    public static Object getUsage(VertexFormatElement element) {
        // [1.20.1, 1.21.1)
//        return element.getUsage();
        // [1.21.1, 26.1.x)
//        return element.usage();
        // [26.1.x, )
        return null;
    }
    public static int getByteSize(VertexFormatElement element) {
        // [1.20.1, 1.21.1)
//        return element.getByteSize();
        // [1.21.1, 26.2)
//        return element.byteSize();
        // [26.2, )
        return element.format().blockSize();
    }
    @Deprecated(since = "26.2")
    public static int getIndex(VertexFormatElement element) {
        // [1.20.1, 1.21.1)
//        return element.getIndex();
        // [1.21.1, 26.2)
//        return element.index();
        // [26.2, )
        // 元素改为 (名字, 偏移, GpuFormat)
        return 0;
    }

    public static class LightTexture_ {

        public static int pack(int blockLight, int skyLight) {
            return blockLight << 4 | skyLight << 20;
        }
    }

    public static class RenderType_ {

        public static RenderType energySwirl(Identifier textureLocation,
                                             float offsetX, float offsetY) {
            // [1.20.1, 1.21.11)
//            return RenderType.energySwirl(textureLocation, offsetX, offsetY);

            // [1.21.11, )
            return RenderTypes.energySwirl(textureLocation, offsetX, offsetY);
        }
        public static RenderType entityCutout(Identifier textureLocation) {
            /*
            在1.20.1
            entityCutout -> ENTITY_CUTOUT (面剔除)
            entityCutoutNoCull -> ENTITY_CUTOUT_NO_CULL
             */
            // [1.20.1, 1.21.11)
//            return RenderType.entityCutout(textureLocation);

            /*
            在1.21.11
            entityCutout -> ENTITY_CUTOUT (面剔除)
            entityCutoutNoCull -> ENTITY_CUTOUT_NO_CULL
             */
            // [1.21.11, 26.1)
//            return RenderTypes.entityCutout(textureLocation);

            /*
            在26.1
            entityCutoutCull -> ENTITY_CUTOUT_CULL (面剔除)
            entityCutout -> ENTITY_CUTOUT
             */
            // [26.1, )
            return RenderTypes.entityCutoutCull(textureLocation);
        }
        public static RenderType entitySolid(Identifier textureLocation) {
            // [1.20.1, 1.21.11)
//            return RenderType.entitySolid(textureLocation);

            // [1.21.11, )
            return RenderTypes.entitySolid(textureLocation);
        }
        public static RenderType entityTranslucent(Identifier textureLocation) {
            // [1.20.1, 1.21.11)
//            return RenderType.entityTranslucent(textureLocation);

            // [1.21.11, )
            return RenderTypes.entityTranslucent(textureLocation);
        }
        public static RenderType entityTranslucentCull(Identifier textureLocation) {
            // [1.20.1, 1.21.4)
//            return RenderType.entityTranslucentCull(textureLocation);

            // [1.21.4, 1.21.11)
//            return RenderType.itemEntityTranslucentCull(textureLocation);

            // [1.21.11, 26.1.x)
//            return RenderTypes.itemEntityTranslucentCull(textureLocation);

            // [26.1.x, 26.3)
//            return RenderTypes.entityTranslucentCullItemTarget(textureLocation);

            // [26.3, )
            return RenderTypes.entityTranslucentCull(textureLocation);
        }
        public static RenderType itemEntityTranslucentCull(Identifier textureLocation) {
            // [1.20.1, 1.21.11)
//            return RenderType.itemEntityTranslucentCull(textureLocation);

            // [1.21.11, 26.1.x)
//            return RenderTypes.itemEntityTranslucentCull(textureLocation);

            // [26.1.x, 26.3)
//            return RenderTypes.entityTranslucentCullItemTarget(textureLocation);

            // [26.3, )
            return RenderTypes.entityTranslucentCull(textureLocation);
        }
    }

    @ApiStatus.AvailableSince("1.21.4")
    public static class RenderState {

        public static @Nullable LivingEntity getLivingEntity(EntityRenderState renderState) {
            // 1.21.4只在 PlayerRenderState 和 SheepRenderState 搜到了"public int id"
            // 1.21.10只在 AvatarRenderState 搜到了"public int id"
            if (!(renderState instanceof AvatarRenderState playerRenderState)) return null;

            ClientLevel level = Minecraft.getInstance().level;
            if (level == null) return null;

            // TODO 这么搞会CME吗？貌似没办法了
            return ClientWorldUtils.getLivingEntityById(level, playerRenderState.id);
        }
    }
}
