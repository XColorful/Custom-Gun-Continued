package dev.xcolorful.customgun.client.compat.minecraft;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.xcolorful.customgun.client.util.ClientRenderHelper;
import net.minecraft.client.gui.Font;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.gizmos.DrawableGizmoPrimitives;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.client.renderer.texture.UvMapping;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.ApiStatus;
import org.joml.Quaternionf;

import java.util.List;

/**
 * 提交时把当前管线状态（模板测试、颜色/深度写入等）烘焙进 {@link RenderType} 的提交器包装。
 * <ul>
 *     <li>[1.21.10, ) 模板测试随 {@link RenderType} 的管线生效，延迟绘制阶段不会再读取提交时的状态</li>
 *     <li>原版 {@code EquipmentLayerRenderer} 自己构造 RenderType，没有烘焙入口；这里包住它用到的
 *     {@code order(...).submitModel(...)}，其余提交接口只做转发</li>
 *     <li>仅用于第一人称手臂盔甲这一次提交；接口新增方法按版本区间分别实现</li>
 * </ul>
 */
@ApiStatus.AvailableSince("1.21.10")
public final class BakedSubmitNodeCollector {

    private BakedSubmitNodeCollector() {
    }

    /*
    public static Object wrap(Object delegate) {
        return new BakedOuter(delegate);
    }

    private abstract static class Baked {

        protected final Object delegate;

        private Baked(Object delegate) {
            this.delegate = delegate;
        }
    }

    private static final class BakedOuter extends Baked {

        private final Object submitDelegate;

        private BakedOuter(Object delegate) {
            super(delegate);
            this.submitDelegate = delegate;
        }
    }

    private static final class BakedOrdered extends Baked {

        private BakedOrdered(Object delegate) {
            super(delegate);
        }
    }
     */

    /* [1.21.10, 26.2) SubmitNodeCollector / OrderedSubmitNodeCollector
    public static SubmitNodeCollector wrap(SubmitNodeCollector delegate) {
        return new BakedOuter(delegate);
    }

    private abstract static class Baked implements OrderedSubmitNodeCollector {
        protected final OrderedSubmitNodeCollector delegate;

        private Baked(OrderedSubmitNodeCollector delegate) {
            this.delegate = delegate;
        }

        @Deprecated(since = "1.21.11")
//        @Override
        public void submitHitbox(PoseStack poseStack, EntityRenderState entityRenderState, Object hitboxesRenderState) {
//            this.delegate.submitHitbox(poseStack, entityRenderState, hitboxesRenderState);
        }

        @Override
        public void submitShadow(PoseStack poseStack, float radius, List<EntityRenderState.ShadowPiece> pieces) {
            this.delegate.submitShadow(poseStack, radius, pieces);
        }

        @Override
        public void submitNameTag(PoseStack poseStack, Vec3 pos, int yOffset, Component text, boolean seethrough,
                                  int packedLight, double distanceToCameraSq, CameraRenderState cameraRenderState) {
            this.delegate.submitNameTag(poseStack, pos, yOffset, text, seethrough, packedLight, distanceToCameraSq, cameraRenderState);
        }

        @Override
        public void submitText(PoseStack poseStack, float x, float y, FormattedCharSequence string, boolean dropShadow,
                               Font.DisplayMode displayMode, int packedLight, int color, int backgroundColor, int outlineColor) {
            this.delegate.submitText(poseStack, x, y, string, dropShadow, displayMode, packedLight, color, backgroundColor, outlineColor);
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
        public <S> void submitModel(Model<? super S> model, S renderState, PoseStack poseStack, RenderType renderType,
                                    int packedLight, int packedOverlay, int tintColor, TextureAtlasSprite sprite,
                                    int outlineColor, ModelFeatureRenderer.CrumblingOverlay crumblingOverlay) {
            this.delegate.submitModel(model, renderState, poseStack, renderType, packedLight, packedOverlay, tintColor,
                    sprite, outlineColor, crumblingOverlay);
        }

        @Override
        public void submitModelPart(ModelPart modelPart, PoseStack poseStack, RenderType renderType, int packedLight,
                                    int packedOverlay, TextureAtlasSprite sprite, boolean sheeted, boolean hasFoil,
                                    int tintColor, ModelFeatureRenderer.CrumblingOverlay crumblingOverlay, int outlineColor) {
            this.delegate.submitModelPart(modelPart, poseStack, renderType, packedLight, packedOverlay, sprite, sheeted, hasFoil,
                    tintColor, crumblingOverlay, outlineColor);
        }

        @Deprecated(since = "26.1.x")
//        @Override
        public void submitBlock(PoseStack poseStack, BlockState blockState, int packedLight, int packedOverlay, int outlineColor) {
//            this.delegate.submitBlock(poseStack, blockState, packedLight, packedOverlay, outlineColor);
        }

        @Override
        public void submitMovingBlock(PoseStack poseStack, MovingBlockRenderState renderState) {
            this.delegate.submitMovingBlock(poseStack, renderState);
        }

        @Override
        public void submitBlockModel(PoseStack poseStack, RenderType renderType,
                                     List<BlockStateModelPart> parts,
                                     int[] tintLayers,
                                     int packedLight, int packedOverlay, int outlineColor) {
            this.delegate.submitBlockModel(poseStack, renderType,
                    parts,
                    tintLayers,
                    packedLight, packedOverlay, outlineColor);
        }

        @ApiStatus.AvailableSince("26.1.x")
        @Override
        public void submitBreakingBlockModel(PoseStack poseStack, BlockStateModel model, long seed, int progress) {
            this.delegate.submitBreakingBlockModel(poseStack, model, seed, progress);
        }

        @Override
        public void submitItem(PoseStack poseStack, ItemDisplayContext displayContext,
                               int packedLight, int packedOverlay,
                               int outlineColor, int[] tintLayers,
                               List<BakedQuad> quads,
                               ItemStackRenderState.FoilType foilType) {
            this.delegate.submitItem(poseStack, displayContext,
                    packedLight, packedOverlay,
                    outlineColor, tintLayers,
                    quads,
                    foilType);
        }

        @Override
        public void submitCustomGeometry(PoseStack poseStack, RenderType renderType,
                                         SubmitNodeCollector.CustomGeometryRenderer renderer) {
            this.delegate.submitCustomGeometry(poseStack, renderType, renderer);
        }

        @Override
        public void submitParticleGroup(SubmitNodeCollector.ParticleGroupRenderer renderer) {
            this.delegate.submitParticleGroup(renderer);
        }
    }

    private static final class BakedOuter extends Baked implements SubmitNodeCollector {
        private final SubmitNodeCollector submitDelegate;

        private BakedOuter(SubmitNodeCollector delegate) {
            super(delegate);
            this.submitDelegate = delegate;
        }

        @Override
        public OrderedSubmitNodeCollector order(int index) {
            return new BakedOrdered(this.submitDelegate.order(index));
        }
    }

    private static final class BakedOrdered extends Baked {
        private BakedOrdered(OrderedSubmitNodeCollector delegate) {
            super(delegate);
        }

        @Override
        public <S> void submitModel(Model<? super S> model, S renderState, PoseStack poseStack, RenderType renderType,
                                    int packedLight, int packedOverlay, int tintColor, TextureAtlasSprite sprite,
                                    int outlineColor, ModelFeatureRenderer.CrumblingOverlay crumblingOverlay) {
            this.delegate.submitModel(model, renderState, poseStack, ClientRenderHelper.bakePipelineState(renderType),
                    packedLight, packedOverlay, tintColor, sprite, outlineColor, crumblingOverlay);
        }
    }
     */

//    /* [26.2, )
    public static SubmitNodeCollector wrap(SubmitNodeCollector delegate) {
        return new BakedOuter(delegate);
    }

    private abstract static class Baked implements OrderedSubmitNodeCollector {
        protected final OrderedSubmitNodeCollector delegate;

        private Baked(OrderedSubmitNodeCollector delegate) {
            this.delegate = delegate;
        }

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
        public void submitTextBackground(PoseStack poseStack, float x0, float y0, float x1, float y1, int color,
                                         Font.DisplayMode displayMode, int lightCoords) {
            this.delegate.submitTextBackground(poseStack, x0, y0, x1, y1, color, displayMode, lightCoords);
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
                                    int lightCoords, int overlayCoords, int tintedColor, UvMapping uvMapping,
                                    int outlineColor) {
            this.delegate.submitModel(model, state, poseStack, renderType, lightCoords, overlayCoords, tintedColor,
                    uvMapping, outlineColor);
        }

        @Override
        public <S> void submitCrumblingOverlay(Model<? super S> model, S state, PoseStack poseStack, RenderType renderType,
                                               int lightCoords, int overlayCoords, int tintedColor,
                                               ModelFeatureRenderer.CrumblingOverlay crumblingOverlay) {
            this.delegate.submitCrumblingOverlay(model, state, poseStack, renderType, lightCoords, overlayCoords,
                    tintedColor, crumblingOverlay);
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
        public void submitBreakingBlockModel(PoseStack poseStack, List<BlockStateModelPart> parts, int progress,
                                             boolean isBlockTranslucent) {
            this.delegate.submitBreakingBlockModel(poseStack, parts, progress, isBlockTranslucent);
        }

        @Override
        public void submitShapeOutline(PoseStack poseStack, VoxelShape shape, RenderType renderType, int color,
                                       float width, boolean afterTerrain) {
            this.delegate.submitShapeOutline(poseStack, shape, renderType, color, width, afterTerrain);
        }

        @Override
        public void submitItem(PoseStack poseStack, ItemDisplayContext displayContext, int lightCoords, int overlayCoords,
                               int outlineColor, int[] tintLayers, ItemQuads quads, ItemStackRenderState.FoilType foilType) {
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
    }

    private static final class BakedOuter extends Baked implements SubmitNodeCollector {
        private final SubmitNodeCollector submitDelegate;

        private BakedOuter(SubmitNodeCollector delegate) {
            super(delegate);
            this.submitDelegate = delegate;
        }

        @Override
        public OrderedSubmitNodeCollector order(int order) {
            return new BakedOrdered(this.submitDelegate.order(order));
        }
    }

    private static final class BakedOrdered extends Baked {
        private BakedOrdered(OrderedSubmitNodeCollector delegate) {
            super(delegate);
        }

        @Override
        public <S> void submitModel(Model<? super S> model, S state, PoseStack poseStack, RenderType renderType,
                                    int lightCoords, int overlayCoords, int tintedColor, UvMapping uvMapping,
                                    int outlineColor) {
            this.delegate.submitModel(model, state, poseStack, ClientRenderHelper.bakePipelineState(renderType),
                    lightCoords, overlayCoords, tintedColor, uvMapping, outlineColor);
        }
    }
//     */
}
