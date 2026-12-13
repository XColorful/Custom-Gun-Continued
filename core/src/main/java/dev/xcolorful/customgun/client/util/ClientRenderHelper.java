package dev.xcolorful.customgun.client.util;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.backend.opengl.GlStateManager;
import dev.xcolorful.customgun.client.CustomGunClient;
import dev.xcolorful.customgun.client.api.minecraft.pipeline.PipelineModifier;
import dev.xcolorful.customgun.client.api.minecraft.pipeline.RenderTypePipelineBake;
import dev.xcolorful.customgun.client.api.minecraft.stencil.IStencilOperator;
import dev.xcolorful.customgun.client.api.minecraft.stencil.StencilFunction;
import dev.xcolorful.customgun.client.api.minecraft.stencil.StencilOperation;
import dev.xcolorful.customgun.client.api.minecraft.stencil.StencilState;
import dev.xcolorful.customgun.client.compat.ar.ARCompat;
import dev.xcolorful.customgun.client.compat.emf.EntityModelFeaturesCompat;
import dev.xcolorful.customgun.client.compat.minecraft.BakedSubmitNodeCollector;
import dev.xcolorful.customgun.client.compat.optifine.OptifineCompat;
import dev.xcolorful.customgun.client.config.RenderConfig;
import dev.xcolorful.customgun.client.mixin.renderer.EntityRenderDispatcherAccessor;
import dev.xcolorful.customgun.client.mixin.renderer.LivingEntityRendererAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.EquipmentAsset;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.lwjgl.opengl.GL11;

public class ClientRenderHelper {

    public static void blit(PoseStack poseStack, float x, float y, float uOffset, float vOffset, float pWidth, float height, float textureWidth, float textureHeight) {
        blit(poseStack, x, y, pWidth, height, uOffset, vOffset, pWidth, height, textureWidth, textureHeight);
    }

    private static void blit(PoseStack poseStack, float x, float y, float pWidth, float height, float uOffset, float vOffset, float uWidth, float vHeight, float textureWidth, float textureHeight) {
        innerBlit(poseStack, x, x + pWidth, y, y + height, 0, uWidth, vHeight, uOffset, vOffset, textureWidth, textureHeight);
    }

    private static void innerBlit(PoseStack poseStack, float x1, float x2, float y1, float y2, float blitOffset, float uWidth, float vHeight, float uOffset, float vOffset, float textureWidth, float textureHeight) {
        innerBlit(poseStack.last().pose(), x1, x2, y1, y2, blitOffset, (uOffset + 0.0F) / textureWidth, (uOffset + uWidth) / textureWidth, (vOffset + 0.0F) / textureHeight, (vOffset + vHeight) / textureHeight);
    }

    private static void innerBlit(Matrix4f matrix, float x1, float x2, float y1, float y2, float blitOffset, float minU, float maxU, float minV, float maxV) {
//        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        BufferBuilder bufferbuilder = new BufferBuilder(new ByteBufferBuilder(1536), PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION_TEX);
        bufferbuilder.addVertex(matrix, x1, y2, blitOffset).setUv(minU, maxV);
        bufferbuilder.addVertex(matrix, x2, y2, blitOffset).setUv(maxU, maxV);
        bufferbuilder.addVertex(matrix, x2, y1, blitOffset).setUv(maxU, minV);
        bufferbuilder.addVertex(matrix, x1, y1, blitOffset).setUv(minU, minV);
        bufferbuilder.buildOrThrow();
//        BufferUploader.draw();
    }

    public static void enableItemEntityStencilTest() {
        RenderSystem.assertOnRenderThread();
        GL.stencilEnabled = true;

        boolean handled = OptifineCompat.onEnableItemEntityStencilTest();
        if (!handled) {
            Minecraft mc = Minecraft.getInstance();
//            ClientRenderUtils.getMainRenderTarget(mc).enableStencil(); // 1.21.4移除

            GL.stencilOperator.applyStencil(GL.stencilState); // 1.21.6
        }

        // [1.20.1, 1.21.6)
//        GL11.glEnable(GL11.GL_STENCIL_TEST);
    }

    public static void disableItemEntityStencilTest() {
        RenderSystem.assertOnRenderThread();
        {
            // [1.20.1, 1.21.10)
            // 模板窗口内使用独立即时源，窗口关闭前把残留几何体（枪口火焰等不会自行 flush 的委托渲染）绘制掉
//            GL._flushStencilBufferSource();

            // [1.21.10, )
        }
        GL.stencilEnabled = false;
        // [1.20.1, 1.21.6)
//        GL11.glDisable(GL11.GL_STENCIL_TEST);

        // [1.21.6, 1.21.10)
//        RenderSystem.disableStencil();

        // [1.21.10, )
        GL.stencilOperator.disableStencil();
    }

    public static void rotate(PoseStack poseStack, Quaternionf by) {
        // [1.20.1, 26.3)
//        poseStack.mulPose(by);

        // [26.3, )
        poseStack.rotate(by);
    }

    public static void queueFencedTask(Runnable task) {
        // [1.20.1, 1.21.6)
//        RenderSystem.recordRenderCall(task);

        // [1.21.6, )
        RenderSystem.queueFencedTask(task);
    }

    /**
     * 提交 + 延迟渲染：把当前模板/颜色写入等管线状态烘焙进 RenderType，使 flush 阶段绘制仍用正确管线
     */
    @ApiStatus.AvailableSince("1.21.10")
    public static RenderType bakePipelineState(RenderType renderType) {
        return RenderTypePipelineBake.bakePipelineState(renderType);
    }

    /**
     * 只服务于目镜模板的 INVERT 三角扇：强制去掉混合，使其留在 solid 阶段
     */
    @ApiStatus.AvailableSince("26.4")
    public static RenderType bakeStencilMaskState(RenderType renderType) {
        return RenderTypePipelineBake.bakeStencilMaskState(renderType);
    }

    public static void renderFirstPersonArm(LocalPlayer player, HumanoidArm hand, PoseStack matrixStack, int combinedLight) {
        @Nullable SubmitNodeCollector collector = FirstPersonArmHelper.FIRST_PERSON_ARM_COLLECTOR.get();
        if (collector == null) return;

        if (player == null) return;
        /**
         * MC原版隐身玩家不渲染第一人称手臂
         * 判断逻辑同 {@link ItemInHandRenderer#renderArmWithItem}和{@link ItemInHandRenderer#renderOneHandedMap}的{@link LocalPlayer#isInvisible()}
         */
        if (player.isInvisible() && !RenderConfig.RENDER_FIRST_PERSON_INVISIBLE_ARM.get()) return;

        Minecraft mc = Minecraft.getInstance();
        EntityRenderDispatcher renderManager = mc.getEntityRenderDispatcher();
        /*
        26.3 移除了 EntityRenderDispatcher#getPlayerRenderer(AbstractClientPlayer)
        玩家渲染器统一从 getRenderer(entity) 取
         */
        AvatarRenderer<?> renderer = (AvatarRenderer<?>) renderManager.getRenderer(player);
        // int oldId = RenderSystem.getShaderTexture(0);
        // RenderSystem.setShaderTexture(0, ClientRenderUtils.getSkinTextureLocation(player));

        var skinLocation = ClientRenderUtils.getSkinTextureLocation(player);
        boolean isSleeveVisible;
        var model = renderer.getModel();
        ModelPart arm;
        ModelPart sleeve;
        if (hand == HumanoidArm.RIGHT) {
            isSleeveVisible = player.isModelPartShown(PlayerModelPart.RIGHT_SLEEVE);
            arm = model.rightArm;
            sleeve = model.rightSleeve;
        } else {
            isSleeveVisible = player.isModelPartShown(PlayerModelPart.LEFT_SLEEVE);
            arm = model.leftArm;
            sleeve = model.leftSleeve;
        }

        RenderType bakedRenderType = bakePipelineState(ClientRenderUtils.RenderType_.entityTranslucent(skinLocation)); // [26.2, )

        /**
         * <ul>
         *     1.21.10起
         *     <li>AvatarRenderer#renderHand 改成通过 SubmitNodeCollector 延迟提交</li>
         *     <li>手会在模板测试关闭后才渲染，导致开镜时手穿透镜片</li>
         *     <li>这里按 1.20.1-1.21.6 的即时模式直接渲染手臂，使手的渲染仍处于模板测试期间</li>
         * </ul>
         */
        collector.submitCustomGeometry(matrixStack, bakedRenderType, (pose, vertexConsumer) -> {
            PoseStack _poseStack = new PoseStack();
            _poseStack.last().set(pose);

            ARCompat.setRenderingLevel();
            if (EntityModelFeaturesCompat.isAvailable()) {
                // [26.2, )
                // 见下方 EMF 说明
                arm.visible = false;
                arm.render(_poseStack, vertexConsumer, combinedLight, OverlayTexture.NO_OVERLAY);
            }
            arm.resetPose();
            arm.visible = true;
            model.leftSleeve.visible = isSleeveVisible;
            model.rightSleeve.visible = isSleeveVisible;
            /*
            MC原版有加 -0.1 rad ≈ 5.7° 手臂旋转
            但是BlockBench里动画是不叠加原版旋转的，所以去掉
             */
//            model.leftArm.zRot = -0.1F;
//            model.rightArm.zRot = 0.1F;
            {
                // EMF 在部件 render 内会重跑 CEM 动画，这里暂停它，保住下面 resetPose 的清零
                EntityModelFeaturesCompat.beginFirstPersonArmRender(); {
                /**
                 * 袖子跟随手臂：对应原版 PlayerModel#setupAnim 末尾的 copyFrom，以及 {@link PlayerRenderer#renderHand} 的两段式渲染
                 */
                // [1.20.1, 1.21.4)
//                sleeve.copyFrom(arm);
//                arm.render(matrixStack,
//                        buffer.getBuffer(ClientRenderUtils.RenderType_.entitySolid(skinLocation)),
//                        combinedLight,
//                        OverlayTexture.NO_OVERLAY);
//                sleeve.render(matrixStack,
//                        buffer.getBuffer(ClientRenderUtils.RenderType_.entityTranslucent(skinLocation)),
//                        combinedLight,
//                        OverlayTexture.NO_OVERLAY);
//                if (RenderConfig.RENDER_FIRST_PERSON_ARMOR.get()) {
//                    FirstPersonArmorHelper.renderFirstPersonArmArmor(matrixStack, buffer,
//                            renderer, // 1.21.1移除
//                            player, hand, combinedLight);
//                }

                /**
                 * <ul>
                 *     1.21.4起
                 *     <li>袖子变成手臂的子节点（{@code PlayerModel} 用 {@code leftArm.getChild("left_sleeve")} 取，PartPose.ZERO）</li>
                 *     <li>子节点已继承父节点变换</li>
                 *     <li>原版 {@code renderHand} 只剩一次 {@code arm.render}，且整只手臂（含袖子）统一用 entityTranslucent</li>
                 * </ul>
                 */
                // [1.21.4, 26.2)
//                arm.render(matrixStack,
//                        buffer.getBuffer(ClientRenderUtils.RenderType_.entityTranslucent(skinLocation)),
//                        combinedLight,
//                        OverlayTexture.NO_OVERLAY);
                // [1.21.4, 1.21.10)
//                if (RenderConfig.RENDER_FIRST_PERSON_ARMOR.get()) {
//                    FirstPersonArmorHelper.renderFirstPersonArmArmor(matrixStack, buffer, player, hand, combinedLight);
//                }

                // [26.2, )
                arm.render(_poseStack,
                        vertexConsumer,
                        combinedLight,
                        OverlayTexture.NO_OVERLAY);

                /*
                [26.2, ) 此包裹在 26.2 无效（已核对 EMF 3.3.13 / ETF 7.2.8 源码）
                26.2 走 SubmitNodeCollector.submitCustomGeometry，lambda 在 flush 阶段才执行；
                EMF 的 submitHandsWithItems 包装在返回时就 unMount 了玩家状态，
                flush 时 EMFState.state() 为 null → shouldAnimationsPause 直接返回 false，暂停监听不会被调用
                实际生效的是 lambda 开头的不可见预渲染：先 arm.visible = false 渲染一次，触发并消耗 EMF 的“每实体每帧一次”动画守卫；
                两次渲染同处一个 lambda，entityRenderCount 不变，于是下面 arm.render 内部的 animate() 变成 no-op，resetPose 的清零得以保持
                 */
                /**
                 * [26.2, ) 第一人称手臂与 26.1.2 的实测差异（原因未查，用上面双渲染方案可以解决）
                 * <ul>
                 *     <li>手臂位置与 26.1.2 略有偏差</li>
                 *     <li>刚进游戏时手臂有轻微抖动</li>
                 *     <li>26.1.2 按暂停（Esc）手臂位置不变；26.2 按暂停会偏移一点</li>
                 * </ul>
                 */
                } EntityModelFeaturesCompat.endFirstPersonArmRender();
            }

            ARCompat.resetRenderingLevel();
        }
        );

        { // [1.21.10, )
            if (RenderConfig.RENDER_FIRST_PERSON_ARMOR.get()) {
                // [1.21.10, 26.2) 1.21.10 起盔甲经 SubmitNodeCollector 提交，位于即时手臂渲染之外
//                FirstPersonArmorHelper.renderFirstPersonArmArmor1_21_10(collector, matrixStack, combinedLight, player, hand);

                // [26.2, ) 26.2 为提交阶段调用，位于 submitCustomGeometry 之外
                FirstPersonArmorHelper.renderFirstPersonArmArmor26_2(collector, matrixStack, combinedLight, player, hand);
            }
        }

        // RenderSystem.setShaderTexture(0, oldId);
    }

    public static class GL {

        /**
         * 当前后端是否为 OpenGL
         * <ul>
         *     <li>[26.2, ) 同一份代码也会跑在 Vulkan 后端</li>
         *     <li>Vulkan 下没有 GL 上下文，{@code GlStateManager} / {@code GL11} 的调用会让 JVM 原生中止（Issue #99）</li>
         * </ul>
         */
        @ApiStatus.AvailableSince("26.2")
        public static boolean _isOpenGlBackend() {
            // [1.20.1, 26.2)
//            return true;

            // [26.2, )
            var device = RenderSystem.tryGetDevice();
            return device != null && "OpenGL".equals(device.getDeviceInfo().backendName());
        }

        /**
         * 1.21.6 即时模式的模板状态被渲染管线覆盖
         * 改为累积状态并写回 RenderSystem.STENCIL_TEST
         */
        @ApiStatus.AvailableSince("1.21.6")
        @ApiStatus.Internal
        private static final StencilState stencilState = new StencilState();
        private static final IStencilOperator stencilOperator = CustomGunClient.getStencilOperator();

        /**
         * 模板测试当前是否启用
         * <ul>
         *     [1.20.1, 1.21.6)
         *     <li>即时模式的模板状态由 glEnable/glDisable 门控，没有这个问题</li>
         *     <li>三个 setter 的 [1.21.6, ) 分支在此区间是死代码，所以本字段在 [1.20.1, 1.21.6) 上不带来任何行为差异</li>
         * </ul>
         * <ul>
         *     [1.21.6, )
         *     <li>「启用/停用模板测试」被表示为「有没有把模板测试写回管线」</li>
         *     <li>{@link #_stencilFunc}/{@link #_stencilOp}/{@link #_stencilMask} 会把累积状态无条件写回</li>
         *     <li>于是停用之后随便一次 setter 都能把测试重新启用，读到的还是上一帧瞄具留下的状态 (表现为卸下瞄具后枪体在残留的圆形区域被裁掉)</li>
         *     <li>这里按 GL 语义补开关：只在启用期间才写回，未启用时仅记录状态、等 enable 时统一生效</li>
         * </ul>
         * <ul>
         *     [26.2, )
         *     <li>26.2 的延迟渲染框架不会自动清理模板缓冲区（{@link GameRenderer} 开头只清颜色与深度），目镜写下的模板值会一直残留</li>
         *     <li>[1.21.6, 26.2) 靠「每次枪械渲染结束时清空整个模板缓冲区」掩盖了同一问题，26.2 移植时漏掉了这一步</li>
         *     <li>本改动让没有瞄具的帧不再继承上一次瞄具的模板测试，残留值失去读取者</li>
         *     <li>因此 26.2 不需要那一步清空也能正常工作，该清空在 [1.21.6, 26.2) 上也随之变为冗余</li>
         * </ul>
         */
        @ApiStatus.AvailableSince("1.21.6")
        private static boolean stencilEnabled = false;

        @ApiStatus.AvailableSince("1.21.6")
        private static Object stencilBufferSource;
        /**
         * 取当前该用的模型顶点缓冲源
         * <ul>
         *     [1.20.1, 1.21.10)
         *     模板测试启用期间必须绕开 {@code RenderBuffers.bufferSource()}
         *     <li>1.21.6 上 NeoForge 的模板测试（{@code RenderSystem.STENCIL_TEST}）只有 {@code RenderType#draw} 会读它</li>
         *     <li>而装了 Iris 后bufferSource 被换成全缓冲源，其 flush 是自己建 {@code RenderPass} 再 {@code drawIndexed}，模板测试被整个丢掉（目镜遮罩、镜身、准心的 {@code GL_EQUAL} 一律退化成恒真）</li>
         *     <li>模板测试关闭时优先使用 RenderHandEvent 传入的缓冲源，没有时才回退共享源</li>
         * </ul>
         * <ul>
         *     [1.21.10, )
         *     <li>事件改为只提供 {@code SubmitNodeCollector}，且 Iris 1.9.7 起删除批处理，共享源即普通 {@code BufferSource}</li>
         *     <li>模板测试随 {@code RenderPipeline} 在 {@code RenderType#draw} 时应用，直接使用共享源即可</li>
         * </ul>
         * 注意 [1.20.1, 1.21.10) 的模板修复只解决「不开光影」那一种
         * <ul>
         *     <li>开光影时 Iris 会把命中材质映射的几何体重定向到它自己的framebuffer（实测无 stencil 附件），圆形模板孔又留在主 target，两边不在同一缓冲——那种情况</li>
         *     <li>换缓冲源救不了，得从 Iris 侧或改掉依赖 stencil 的遮罩实现</li>
         * </ul>
         */
//        @Deprecated(since = "26.2")
        @ApiStatus.AvailableSince("1.21.6")
        public static Object getModelBufferSource() {
            /*
            1.21.6 模板/缓冲源问题的完整背景见 ./docs/deprecated/prompt/single/60 Shader-compat-fork1.md
             */
            // [1.20.1, 1.21.10)
            /*
            模板窗口内必须立即绘制
            1.20.1 的模板是裸 GL 状态，而 RenderHandEvent 传入的源在光影下是 Iris/Oculus 的 UnflushableWrapper，
            会延迟到 HandRenderer#renderSolid 结束才 flush；那时模板窗口已关闭、模板缓冲也已清空，ocular/准心遮罩会失效
            同时也不使用 RenderBuffers#bufferSource()，避免其 getBuffer 丢弃 separate entity draws 已挂起的 segment（TaCZ #755）
             */
//            if (stencilEnabled) {
//                if (stencilBufferSource == null) {
//                    // 尺寸与 vanilla RenderBuffers 的共享源一致
//                    stencilBufferSource = MultiBufferSource.immediate(
//                            new ByteBufferBuilder(
//                                    786432
//                            ));
//                }
//                return stencilBufferSource;
//            }

            /*
            非模板窗口：优先使用 RenderHandEvent 传入的缓冲源
            光影下它是 Iris/Oculus 的 UnflushableWrapper：顶点写进 HandRenderer 的私有全缓冲源，由 Iris 在 renderSolid 结束时代为 flush
            这样 CGC 不再在渲染枪械时触碰 RenderBuffers#bufferSource()，避免其 getBuffer 丢弃 separate entity draws 已挂起的 segment（TaCZ #755）
            非第一人称渲染没有传入源，保持共享源
             */
//            MultiBufferSource firstPersonBufferSource = FirstPersonArmHelper.getFirstPersonArmBufferSource();
//            if (firstPersonBufferSource instanceof MultiBufferSource.BufferSource bufferSource) {
//                return bufferSource;
//            }
//            if (true) return Minecraft.getInstance().renderBuffers().bufferSource(); // 让IDE保留下面的引用关系

            // [1.21.10, 26.2)
            // 1.21.10 起 RenderHandEvent 只提供 SubmitNodeCollector，且 Iris 1.9.7 已删除批处理，共享源重新变成即时提交
//            return Minecraft.getInstance().renderBuffers().bufferSource(); // 让IDE保留下面的引用关系

            // [1.21.6, 1.21.10) 旧方案（已被上方取代，保留供参考/revert）
//            if (!stencilEnabled) {
//                return Minecraft.getInstance().renderBuffers().bufferSource();
//            }
//            if (stencilBufferSource == null) {
//                // 尺寸与 vanilla RenderBuffers 的共享源一致；ByteBufferBuilder 会按需扩容
//                stencilBufferSource = MultiBufferSource.immediate(new ByteBufferBuilder(786432));
//            }
//            return stencilBufferSource;

            // [26.2, )
            return null;
        }

        /**
         * 在模板窗口关闭前提交独立即时源里残留的几何体
         */
        @Deprecated(since = "1.21.10")
        private static void _flushStencilBufferSource() {
            // [1.20.1, 1.21.10)
//            if (stencilBufferSource != null) {
//                stencilBufferSource.endBatch();
//            }

            // [1.21.10, )
        }

        public static void _stencilFunc(int func, int ref, int readMask) {
            // [1.20.1, 1.21.6)
//            RenderSystem.stencilFunc(func, ref, readMask);

            // [1.21.6, )
            stencilState.sFrontFunc = StencilFunction.of(func);
            stencilState.sBackFunc = StencilFunction.of(func);
            stencilState.sRef = ref;
            stencilState.sReadMask = readMask;
            if (stencilEnabled) {
                stencilOperator.applyStencil(stencilState);
            }
        }
        public static void _stencilOp(int stencilFail, int depthFail, int pass) {
            // [1.20.1, 1.21.6)
//            RenderSystem.stencilOp(stencilFail, depthFail, pass);

            // [1.21.6, )
            stencilState.sFrontFail = StencilOperation.of(stencilFail);
            stencilState.sFrontDepthFail = StencilOperation.of(depthFail);
            stencilState.sFrontPass = StencilOperation.of(pass);
            stencilState.sBackFail = StencilOperation.of(stencilFail);
            stencilState.sBackDepthFail = StencilOperation.of(depthFail);
            stencilState.sBackPass = StencilOperation.of(pass);
            if (stencilEnabled) {
                stencilOperator.applyStencil(stencilState);
            }
        }

        public static void _colorMask(boolean red, boolean green, boolean blue, boolean alpha) {
            // [1.20.1, 1.21.6)
//            RenderSystem.colorMask(red, green, blue, alpha);

            // [1.21.6, )
            boolean off = !(red | green | blue | alpha);
            if (off != stencilState.sColorWriteOff) {
                if (off) {
                    stencilOperator.pushPipelineModifier(PipelineModifier.NO_COLOR_WRITE);
                } else {
                    stencilOperator.popPipelineModifier();
                }
                stencilState.sColorWriteOff = off;
            }
        }
        public static void _depthMask(boolean flag) {
            // [1.20.1, 1.21.6)
//            RenderSystem.depthMask(flag);

            // [1.21.6, )
            boolean off = !flag;
            if (off != stencilState.sDepthWriteOff) {
                if (off) {
                    stencilOperator.pushPipelineModifier(PipelineModifier.NO_DEPTH_WRITE);
                } else {
                    stencilOperator.popPipelineModifier();
                }
                stencilState.sDepthWriteOff = off;
            }
        }
        public static void _stencilMask(int mask) {
            // [1.20.1, 1.21.6)
//            RenderSystem.stencilMask(mask);

            // [1.21.6, )
            stencilState.sWriteMask = mask;
            if (stencilEnabled) {
                stencilOperator.applyStencil(stencilState);
            }
        }

        public static void _clear(int mask) {
            // 1.20.1-1.21.1
//          RenderSystem.clear(mask, Minecraft.ON_OSX);

            // 1.21.4
//          RenderSystem.clear(GL11.GL_STENCIL_BUFFER_BIT);

            // 1.21.6
            GlStateManager._clear(mask);
        }
        public static void glClearStencil(int s) {
            // [1.20.1, 1.21.6)
//            RenderSystem.clearStencil(s);

            // [1.21.6, )
            GL11.glClearStencil(s);
        }

        public static void _disableDepthTest() {
            // [1.20.1, 1.21.6)
//            RenderSystem.disableDepthTest();

            // [1.21.6, )
            if (!stencilState.sDepthTestOff) {
                stencilOperator.pushPipelineModifier(PipelineModifier.NO_DEPTH_TEST);
                stencilState.sDepthTestOff = true;
            }
        }
        public static void _enableDepthTest() {
            // [1.20.1, 1.21.6)
//            RenderSystem.enableDepthTest();

            // [1.21.6, )
            if (stencilState.sDepthTestOff) {
                stencilOperator.popPipelineModifier();
                stencilState.sDepthTestOff = false;
            }
        }

        public static void _enableBlend() {
            // [1.20.1, 1.21.6)
//            RenderSystem.enableBlend();

            // [1.21.6, 26.2)
//            GlStateManager._enableBlend();

            // [26.2, 26.4)
//            if (_isOpenGlBackend()) GlStateManager._enableBlend(0);

            // [26.4, ) 混合函数由管线携带，不再有全局开关
        }
        public static void _disableBlend() {
            // [1.20.1, 1.21.6)
//            RenderSystem.disableBlend();

            // [1.21.6, 26.2)
//            GlStateManager._disableBlend();

            // [26.2, 26.4)
//            if (_isOpenGlBackend()) GlStateManager._disableBlend(0);

            // [26.4, ) 混合函数由管线携带，不再有全局开关
        }

        /**
         * 原版准心的反色效果，使在各种画面上都可见
         * @see net.minecraft.client.gui.Hud#extractCrosshair
         */
        public static void _enableCrosshair() {
            // [1.20.1, 1.21.4)
//            RenderSystem.enableBlend();
//            RenderSystem.blendFuncSeparate(
//                    GlStateManager.SourceFactor.ONE_MINUS_DST_COLOR,
//                    GlStateManager.DestFactor.ONE_MINUS_SRC_COLOR,
//                    GlStateManager.SourceFactor.ONE,
//                    GlStateManager.DestFactor.ZERO
//            );
            // [1.21.4, 1.21.6)
            // 改成RenderType管理
            // [1.21.6, )
            // 改成RenderPipeline管理
        }
        public static void _disableCrosshair() {
            // [1.20.1, 1.21.4)
//            RenderSystem.defaultBlendFunc();
//            RenderSystem.disableBlend();
            // [1.21.4, 1.21.6)
            // 改成RenderType管理
            // [1.21.6, )
            // 改成RenderPipeline管理
        }

        /**
         * 仅{@link dev.xcolorful.customgun.client.model._AttachmentModelRender#getBedrockPartCenter}
         */
        @ApiStatus.Internal
        public static Matrix4f _getModelViewMatrix() {
            return RenderSystem.getModelViewMatrixCopy();
        }
    }

    /**
     * 第一人称盔甲渲染辅助
     */
    public static class FirstPersonArmorHelper {

        /**
         * [1.20.1, 1.21.4) 第一人称手臂盔甲
         * <ul>
         *     <li>1.20.1 没有装备资产：纹理由 ArmorItem/ArmorMaterial 决定</li>
         *     <li>复用原版 {@code HumanoidArmorLayer#getArmorResource}（含 Forge 纹理 hook）</li>
         *     <li>自己只渲染手臂对应的 ModelPart</li>
         *     <li>染色、纹饰、附魔光效按原版 HumanoidArmorLayer#renderArmorPiece 的顺序补齐</li>
         *     <li>1.20.2/1.20.4 和 1.21.1 适配仍归到该区间</li>
         * </ul>
         * [1.21.4, 1.21.10) 第一人称手臂盔甲（即时渲染）
         * <ul>
         *     <li>装备贴图 / 染色 / 盔甲纹饰都由装备资产（{@code EquipmentAsset}）描述，直接复用原版 {@code EquipmentLayerRenderer}</li>
         *     <li>只画胸甲对应的那只手臂：把烘出来的手臂 {@link ModelPart} 包成 {@code Model.Simple}，
         *     避免原版 {@code PlayerModel#setupAnim} 在绘制阶段重新打开身体和另一只手臂</li>
         * </ul>
         * [1.21.10, 26.2) 第一人称手臂盔甲（提交 + 延迟渲染）
         * <ul>
         *     <li>装备层改经 {@code SubmitNodeCollector} 提交；模板测试随 {@code RenderType} 的管线生效，
         *     需要经 {@link BakedSubmitNodeCollector} 在提交时把管线状态烘焙进去</li>
         *     <li>手臂几何烘在私有模型里并包成 {@code Model.Simple}（状态用 {@link Unit}），避免绘制阶段 {@code PlayerModel#setupAnim} 重开身体和另一只手臂</li>
         *     <li>1.21.11 起 {@code PlayerModel} 移到 {@code net.minecraft.client.model.player}，
         *     RenderType 工厂方法移到 {@code net.minecraft.client.renderer.rendertype.RenderTypes}</li>
         * </ul>
         * [26.2, ) 第一人称手臂盔甲（提交 + 延迟渲染）
         * <ul>
         *     <li>装备贴图 / 染色 / 盔甲纹饰都由装备资产（{@code EquipmentAsset}）描述，直接复用原版 {@code EquipmentLayerRenderer}</li>
         *     <li>只画胸甲对应的那只手臂：把烘出来的手臂 {@link ModelPart} 包成 {@code Model.Simple}（状态用 {@link Unit}），
         *     否则绘制阶段 {@code PlayerModel#setupAnim} 会把身体和另一只手臂重新设为可见</li>
         *     <li>手臂几何烘在私有模型里：共享的原版盔甲模型会在提交与绘制之间被其它玩家改写可见性 / 姿态</li>
         *     <li>盔甲层的 {@code RenderType} 由 {@code EquipmentLayerRenderer} 自己构造，没有烘焙入口；
         *     经 {@link BakedSubmitNodeCollector} 在提交时把模板等管线状态烘焙进去，否则开镜时盔甲会穿过镜片</li>
         * </ul>
         */
        private static EntityModelSet firstPersonArmorModelSet;
        private static Model.Simple firstPersonArmorRightArm;
        private static Model.Simple firstPersonArmorLeftArm;

        @ApiStatus.AvailableSince("1.21.4")
        private static EquipmentLayerRenderer firstPersonArmorEquipmentRenderer;

        @Deprecated(since = "1.21.10")
        private static void renderFirstPersonArmArmor(PoseStack poseStack,
                                                      Object buffer,
//                                                      PlayerRenderer renderer, // 1.21.1移除
                                                      LocalPlayer player, HumanoidArm hand,
                                                      int combinedLight) {
            /* [1.20.1, 1.21.4)
            ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
            if (!(chest.getItem() instanceof ArmorItem armorItem)) return;
            if (armorItem.getEquipmentSlot() != EquipmentSlot.CHEST) return;

//            HumanoidArmorLayer<?, ?, ?> armorLayer; { // 1.21.1移除
//                armorLayer = findFirstPersonArmorLayer(renderer);
//                if (armorLayer == null) return;
//            }

            ensureFirstPersonArmorModel();
            ModelPart arm = hand == HumanoidArm.RIGHT ? firstPersonArmorRightArm : firstPersonArmorLeftArm;
            */

            /* [1.20.1, 1.21.1)
            if (armorItem instanceof DyeableLeatherItem dyeable) {
                int color = dyeable.getColor(chest);
                renderArmorModel(arm, poseStack, buffer, combinedLight,
                        (color >> 16 & 255) / 255.0F, (color >> 8 & 255) / 255.0F, (color & 255) / 255.0F,
                        armorLayer.getArmorResource(player, chest, EquipmentSlot.CHEST, null));
                renderArmorModel(arm, poseStack, buffer, combinedLight, 1.0F, 1.0F, 1.0F,
                        armorLayer.getArmorResource(player, chest, EquipmentSlot.CHEST, "overlay"));
            } else {
                renderArmorModel(arm, poseStack, buffer, combinedLight, 1.0F, 1.0F, 1.0F,
                        armorLayer.getArmorResource(player, chest, EquipmentSlot.CHEST, null));
            }
            */
            /* [1.21.1, 1.21.4)
            int dyeColor = chest.is(ItemTags.DYEABLE)
                    ? FastColor.ARGB32.opaque(DyedItemColor.getOrDefault(chest, DyedItemColor.LEATHER_COLOR))
                    : -1;
            for (ArmorMaterial.Layer layer : armorItem.getMaterial().value().layers()) {
                int tint = layer.dyeable() ? dyeColor : -1;
                renderArmorModel(arm, poseStack, buffer, combinedLight, tint,
                        CustomGunClient.getAccessTransformer().getArmorTexture(
                                player, chest, layer, false, EquipmentSlot.CHEST));
            }
            */

            /* [1.20.1, 1.21.4)
            @Nullable ArmorTrim trim =
//                    ArmorTrim.getTrim(player.level().registryAccess(),
//                            chest
//                            , true
//                    ).orElse(null);
                    chest.get(DataComponents.TRIM); // 1.21.1
            if (trim != null) {
                VertexConsumer vertexConsumer = Minecraft.getInstance().getModelManager()
                        .getAtlas(Sheets.ARMOR_TRIMS_SHEET)
                        .getSprite(trim.outerTexture(armorItem.getMaterial()))
                        .wrap(buffer.getBuffer(Sheets.armorTrimsSheet(
                                        trim.pattern().value().decal()
                        )));
                arm.render(poseStack, vertexConsumer, combinedLight, OverlayTexture.NO_OVERLAY
//                        , 1.0F, 1.0F, 1.0F, 1.0F // 1.21.1移除
                );
            }

            if (chest.hasFoil()) {
                arm.render(poseStack, buffer.getBuffer(RenderType.armorEntityGlint()),
                        combinedLight, OverlayTexture.NO_OVERLAY
//                        , 1.0F, 1.0F, 1.0F, 1.0F // 1.21.1移除
                );
            }
             */

            /* [1.21.4, 1.21.10)
            ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
            if (!HumanoidArmorLayer.shouldRender(chest, EquipmentSlot.CHEST)) return;

            ensureFirstPersonArmorModel();
            ResourceKey<EquipmentAsset> assetId = chest.get(DataComponents.EQUIPPABLE).assetId().orElseThrow();
            firstPersonArmorEquipmentRenderer.renderLayers(
                    EquipmentClientInfo.LayerType.HUMANOID,
                    assetId,
                    hand == HumanoidArm.RIGHT ? firstPersonArmorRightArm : firstPersonArmorLeftArm,
                    chest, poseStack, buffer, combinedLight);
             */
        }

        @Deprecated(since = "1.21.10")
        private static void ensureFirstPersonArmorModel() {
            /* [1.20.1, 1.21.4)
            EntityModelSet modelSet = Minecraft.getInstance().getEntityModels();
            if (modelSet == firstPersonArmorModelSet) return;

            ModelPart root = modelSet.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR);
            firstPersonArmorRightArm = root.getChild("right_arm");
            firstPersonArmorLeftArm = root.getChild("left_arm");
            firstPersonArmorModelSet = modelSet;
             */

            /* [1.21.4, 1.21.10)
            EntityModelSet modelSet = Minecraft.getInstance().getEntityModels();
            if (modelSet == firstPersonArmorModelSet) return;

            // 窄臂与宽臂的玩家盔甲共用同一份手臂几何（LayerDefinitions 里 PLAYER_SLIM_OUTER_ARMOR 与 PLAYER_OUTER_ARMOR 是同一个定义）
            HumanoidArmorModel<HumanoidRenderState> armorModel = new HumanoidArmorModel<>(
                    modelSet.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR));
            firstPersonArmorRightArm = new Model.Simple(armorModel.rightArm, RenderType::entityTranslucent);
            firstPersonArmorLeftArm = new Model.Simple(armorModel.leftArm, RenderType::entityTranslucent);
            firstPersonArmorEquipmentRenderer = new EquipmentLayerRenderer(
                    ((EntityRenderDispatcherAccessor) Minecraft.getInstance().getEntityRenderDispatcher()).cgc$getEquipmentAssets(),
                    Minecraft.getInstance().getModelManager().getAtlas(Sheets.ARMOR_TRIMS_SHEET));
            firstPersonArmorModelSet = modelSet;
             */
        }

        @Deprecated(since = "1.21.1")
        private static HumanoidArmorLayer<?, ?, ?> findFirstPersonArmorLayer(Object renderer) {
            for (RenderLayer<?, ?> layer : ((LivingEntityRendererAccessor) renderer).cgc$getLayers()) {
                if (layer instanceof HumanoidArmorLayer<?, ?, ?> armorLayer) return armorLayer;
            }
            return null;
        }
        @Deprecated(since = "1.21.4")
        private static void renderArmorModel(ModelPart arm,
                                             PoseStack poseStack,
                                             Object buffer,
                                             int combinedLight,
                                             int argb32,
                                             Identifier texture) {
//            arm.render(poseStack, buffer.getBuffer(RenderType.armorCutoutNoCull(texture)),
//                    combinedLight, OverlayTexture.NO_OVERLAY,
//                    red, green, blue, 1.0F
//                    argb32
//            );
        }

        // --------1.21.10--------

        @ApiStatus.AvailableSince("1.21.10")
        private static void renderFirstPersonArmArmor1_21_10(SubmitNodeCollector collector,
                                                             PoseStack poseStack, int combinedLight,
                                                             LocalPlayer player, HumanoidArm hand) {
            /* [1.21.10, 26.2)
            ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
            if (!HumanoidArmorLayer.shouldRender(chest, EquipmentSlot.CHEST)) return;

            ensureFirstPersonArmorModel1_21_10();
            ResourceKey<EquipmentAsset> assetId = chest.get(DataComponents.EQUIPPABLE).assetId().orElseThrow();
            firstPersonArmorEquipmentRenderer.renderLayers(
                    EquipmentClientInfo.LayerType.HUMANOID,
                    assetId,
                    hand == HumanoidArm.RIGHT ? firstPersonArmorRightArm : firstPersonArmorLeftArm,
                    Unit.INSTANCE,
                    chest, poseStack, BakedSubmitNodeCollector.wrap(collector), combinedLight, 0);
             */
        }

        @ApiStatus.AvailableSince("1.21.10")
        private static void ensureFirstPersonArmorModel1_21_10() {
            /* [1.21.10, 26.2)
            EntityModelSet modelSet = Minecraft.getInstance().getEntityModels();
            if (modelSet == firstPersonArmorModelSet) return;

            // 窄臂与宽臂的玩家盔甲共用同一份手臂几何（LayerDefinitions 里 PLAYER_SLIM_ARMOR 与 PLAYER_ARMOR 是同一组定义）
            PlayerModel armorModel = new PlayerModel(modelSet.bakeLayer(ModelLayers.PLAYER_ARMOR.chest()), false);
            firstPersonArmorRightArm = new Model.Simple(armorModel.rightArm,
                    ClientRenderUtils.RenderType_::entityTranslucent
            );
            firstPersonArmorLeftArm = new Model.Simple(armorModel.leftArm,
                    ClientRenderUtils.RenderType_::entityTranslucent
            );
            firstPersonArmorEquipmentRenderer = new EquipmentLayerRenderer(
                    ((EntityRenderDispatcherAccessor) Minecraft.getInstance().getEntityRenderDispatcher()).cgc$getEquipmentAssets(),
                    Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.ARMOR_TRIMS));
            firstPersonArmorModelSet = modelSet;
             */
        }

        // --------26.2--------

        @ApiStatus.AvailableSince("26.2")
        private static void renderFirstPersonArmArmor26_2(SubmitNodeCollector collector,
                                                          PoseStack poseStack, int combinedLight,
                                                          LocalPlayer player, HumanoidArm hand) {
//            /* [26.2, )
            ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
            if (!HumanoidArmorLayer.shouldRender(chest, EquipmentSlot.CHEST)) return;

            ensureFirstPersonArmorModel26_2();
            ResourceKey<EquipmentAsset> assetId = chest.get(DataComponents.EQUIPPABLE).assetId().orElseThrow();
            firstPersonArmorEquipmentRenderer.renderLayers(
                    EquipmentClientInfo.LayerType.HUMANOID,
                    assetId,
                    hand == HumanoidArm.RIGHT ? firstPersonArmorRightArm : firstPersonArmorLeftArm,
                    Unit.INSTANCE,
                    chest, poseStack, BakedSubmitNodeCollector.wrap(collector), combinedLight, 0);
//             */
        }

        @ApiStatus.AvailableSince("26.2")
        private static void ensureFirstPersonArmorModel26_2() {
//            /* [26.2, )
            EntityModelSet modelSet = Minecraft.getInstance().getEntityModels();
            if (modelSet == firstPersonArmorModelSet) return;

            // 窄臂与宽臂的玩家盔甲共用同一份手臂几何（LayerDefinitions 里 PLAYER_SLIM_ARMOR 与 PLAYER_ARMOR 是同一组定义）
            PlayerModel armorModel = new PlayerModel(modelSet.bakeLayer(ModelLayers.PLAYER_ARMOR.chest()), false);
            firstPersonArmorRightArm = new Model.Simple(armorModel.rightArm, RenderTypes::entityTranslucent);
            firstPersonArmorLeftArm = new Model.Simple(armorModel.leftArm, RenderTypes::entityTranslucent);
            firstPersonArmorEquipmentRenderer = new EquipmentLayerRenderer(
                    ((EntityRenderDispatcherAccessor) Minecraft.getInstance().getEntityRenderDispatcher()).cgc$getEquipmentAssets(),
                    Minecraft.getInstance().getPalettedTextureManager());
            firstPersonArmorModelSet = modelSet;
//             */
        }
    }

    @ApiStatus.AvailableSince("1.21.10")
    public static class FirstPersonArmHelper {

        private static final ThreadLocal<SubmitNodeCollector> FIRST_PERSON_ARM_COLLECTOR = new ThreadLocal<>();

        public static void setFirstPersonArmCollector(SubmitNodeCollector collector) {
            if (collector == null) {
                FIRST_PERSON_ARM_COLLECTOR.remove();
            } else {
                FIRST_PERSON_ARM_COLLECTOR.set(collector);
            }
        }

        /**
         * 第一人称渲染入口经 {@code IRenderHandEvent#getMultiBufferSource_SubmitNodeCollector()} 传入的缓冲源
         * <ul>
         *     <li>[1.20.1, 1.21.10)：事件给 {@code MultiBufferSource}，光影下是 Iris/Oculus 的 {@code UnflushableWrapper}</li>
         *     <li>[1.21.10, )：事件改成 {@code SubmitNodeCollector}，本方法返回 {@code null}</li>
         * </ul>
         * 未处于第一人称渲染时为 {@code null}
         */
        @Deprecated(since = "1.21.10")
        public static @Nullable Object getFirstPersonArmBufferSource() {
            // [1.20.1, 1.21.10)
//            Object collector = FIRST_PERSON_ARM_COLLECTOR.get();
//            return collector instanceof MultiBufferSource bufferSource ? bufferSource : null;

            // [1.21.10, )
            return null;
        }

        /**
         * 获取当前渲染使用的{@code SubmitNodeCollector}，未设置时返回{@code null}
         * <br>
         * {@code MultiBufferSource}在26.2被移除，模型渲染统一经由该收集器提交
         * <br>
         * 在26.2以前的版本用于占位，如果低版本渲染异常可使其始终返回非null来规避
         */
        @ApiStatus.AvailableSince("26.2")
        public static @Nullable SubmitNodeCollector getFirstPersonArmCollector() {
            return FIRST_PERSON_ARM_COLLECTOR.get();
        }

        @Deprecated(since = "26.2")
        public static boolean disableCollectorCheck = true; // 26.2起不再使用
        @Deprecated(since = "26.2")
        private static final @NotNull Object _dummy = new Object();
        @Deprecated(since = "26.2")
        private static final ThreadLocal<Object> dummyCollector = new ThreadLocal<>();
        /**
         * 该重载用于[1.21.10, 26.2)占位用
         */
        @Deprecated(since = "26.2")
        public static void setFirstPersonArmCollector_(Object collector) {
            if (collector == null) {
                dummyCollector.remove();
            } else {
                dummyCollector.set(collector);
            }
        }
    }
}
