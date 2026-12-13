package dev.xcolorful.customgun.client.compat.minecraft;

import net.minecraft.client.renderer.RenderType;
import org.jetbrains.annotations.ApiStatus;

/**
 * 提交时把当前管线状态（模板测试、颜色/深度写入等）烘焙进 {@link RenderType} 的提交器包装。
 * <ul>
 *     <li>26.2 的模板测试随 {@link RenderType} 的管线生效，延迟绘制阶段不会再读取提交时的状态</li>
 *     <li>原版 {@code EquipmentLayerRenderer} 自己构造 RenderType，没有烘焙入口；这里包住它用到的
 *     {@code order(...).submitModel(...)}，其余提交接口只做转发</li>
 *     <li>仅用于第一人称手臂盔甲这一次提交；NeoForge 的两个扩展方法保持接口默认空实现</li>
 * </ul>
 */
@ApiStatus.AvailableSince("26.2")
public final class BakedSubmitNodeCollector {

    private BakedSubmitNodeCollector() {
    }

    public static Object wrap(Object delegate) {
        return new BakedOuter(delegate);
    }

    private abstract static class Baked {

        protected final Object delegate;

        private Baked(Object delegate) {
            this.delegate = delegate;
        }

        /* [26.2, )
        @Override
        public void submitShadow(PoseStack poseStack, float radius, List<EntityRenderState.ShadowPiece> pieces) {
            this.delegate.submitShadow(poseStack, radius, pieces);
        }

        @Override
        public void submitNameTag(PoseStack poseStack, Vec3 nameTagAttachment, int offset, Component name,
                                  boolean seeThrough, int lightCoords, CameraRenderState camera) {
            this.delegate.submitNameTag(poseStack, nameTagAttachment, offset, name, seeThrough, lightCoords, camera);
        }

        @Override
        public void submitText(PoseStack poseStack, float x, float y, FormattedCharSequence string, boolean dropShadow,
                               Font.DisplayMode displayMode, int lightCoords, int color, int backgroundColor, int outlineColor) {
            this.delegate.submitText(poseStack, x, y, string, dropShadow, displayMode, lightCoords, color, backgroundColor, outlineColor);
        }

        @Override
        public void submitFlame(PoseStack poseStack, EntityRenderState renderState, Quaternionf rotation) {
            this.delegate.submitFlame(poseStack, renderState, rotation);
        }

        @Override
        public void submitLeash(PoseStack poseStack, EntityRenderState.LeashState leashState) {
            this.delegate.submitLeash(poseStack, leashState);
        }

        @Override
        public <S> void submitModel(Model<? super S> model, S state, PoseStack poseStack, RenderType renderType,
                                    int lightCoords, int overlayCoords, int tintedColor, TextureAtlasSprite sprite,
                                    int outlineColor, ModelFeatureRenderer.CrumblingOverlay crumblingOverlay) {
            this.delegate.submitModel(model, state, poseStack, renderType, lightCoords, overlayCoords, tintedColor,
                    sprite, outlineColor, crumblingOverlay);
        }

        @Override
        public void submitMovingBlock(PoseStack poseStack, MovingBlockRenderState movingBlockRenderState, int outlineColor) {
            this.delegate.submitMovingBlock(poseStack, movingBlockRenderState, outlineColor);
        }

        @Override
        public void submitBlockModel(PoseStack poseStack, RenderType renderType, List<BlockStateModelPart> parts,
                                     int[] tintLayers, int lightCoords, int overlayCoords, int outlineColor) {
            this.delegate.submitBlockModel(poseStack, renderType, parts, tintLayers, lightCoords, overlayCoords, outlineColor);
        }

        @Override
        public void submitBreakingBlockModel(PoseStack poseStack, List<BlockStateModelPart> parts, int progress) {
            this.delegate.submitBreakingBlockModel(poseStack, parts, progress);
        }

        @Override
        public void submitShapeOutline(PoseStack poseStack, VoxelShape shape, RenderType renderType, int color,
                                       float width, boolean afterTerrain) {
            this.delegate.submitShapeOutline(poseStack, shape, renderType, color, width, afterTerrain);
        }

        @Override
        public void submitItem(PoseStack poseStack, ItemDisplayContext displayContext, int lightCoords, int overlayCoords,
                               int outlineColor, int[] tintLayers, List<BakedQuad> quads, ItemStackRenderState.FoilType foilType) {
            this.delegate.submitItem(poseStack, displayContext, lightCoords, overlayCoords, outlineColor, tintLayers, quads, foilType);
        }

        @Override
        public void submitCustomGeometry(PoseStack poseStack, RenderType renderType,
                                         SubmitNodeCollector.CustomGeometryRenderer customGeometryRenderer) {
            this.delegate.submitCustomGeometry(poseStack, renderType, customGeometryRenderer);
        }

        @Override
        public void submitQuadParticleGroup(QuadParticleRenderState particles) {
            this.delegate.submitQuadParticleGroup(particles);
        }

        @Override
        public void submitGizmoPrimitives(DrawableGizmoPrimitives.Group group, CameraRenderState camera, boolean onTop) {
            this.delegate.submitGizmoPrimitives(group, camera, onTop);
        }
         */
    }

    private static final class BakedOuter extends Baked {

        private final Object submitDelegate;

        private BakedOuter(Object delegate) {
            super(delegate);
            this.submitDelegate = delegate;
        }

        /* [26.2, )
        @Override
        public OrderedSubmitNodeCollector order(int order) {
            return new BakedOrdered(this.submitDelegate.order(order));
        }
         */
    }

    private static final class BakedOrdered extends Baked {

        private BakedOrdered(Object delegate) {
            super(delegate);
        }

        /* [26.2, )
        @Override
        public <S> void submitModel(Model<? super S> model, S state, PoseStack poseStack, RenderType renderType,
                                    int lightCoords, int overlayCoords, int tintedColor, TextureAtlasSprite sprite,
                                    int outlineColor, ModelFeatureRenderer.CrumblingOverlay crumblingOverlay) {
            this.delegate.submitModel(model, state, poseStack, ClientRenderHelper.bakePipelineState(renderType),
                    lightCoords, overlayCoords, tintedColor, sprite, outlineColor, crumblingOverlay);
        }
         */
    }
}
