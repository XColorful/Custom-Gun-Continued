/*
 * Copyright (c) 2024-2026 MCModderAnchor (https://github.com/MCModderAnchor)
 * SPDX-License-Identifier: GPL-3.0-only
 *
 * Source: https://github.com/MCModderAnchor/TACZ
 */

package dev.xcolorful.customgun.client.model;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import dev.xcolorful.customgun.client.api.entity.shooter.ILocalShooterGetter;
import dev.xcolorful.customgun.client.compat.ar.AttachmentModelAR;
import dev.xcolorful.customgun.client.compat.iris.IrisCompat;
import dev.xcolorful.customgun.client.model.bake.DiscardVertexConsumer;
import dev.xcolorful.customgun.client.model.bake.StaticBake;
import dev.xcolorful.customgun.client.model.bedrock.BedrockPart;
import dev.xcolorful.customgun.client.model.bedrock.NodeTransform;
import dev.xcolorful.customgun.client.renderer.model.BeamRender;
import dev.xcolorful.customgun.client.util.ClientRenderHelper;
import dev.xcolorful.customgun.client.util.ClientRenderProfiler;
import dev.xcolorful.customgun.client.util.ClientRenderUtils;
import dev.xcolorful.customgun.core.util.Mth;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;

import java.util.List;

/**
 * 专门把{@link AttachmentModelObject}渲染实现抽到单独的类，避免影响阅读视野
 */
public class _AttachmentModelRender {

    protected static void render(AttachmentModelObject _this,
                                 PoseStack matrixStack,
                                 ItemDisplayContext transformType,
                                 RenderType renderType,
                                 int light, int overlay,
                                 @Nullable ItemStack gunItem, @Nullable ItemStack attachmentItem) {
        _this.currentGunItem = gunItem;
        _this.attachmentItem = attachmentItem;

        { // 渲染倍镜
            if (transformType.firstPerson()) {
                // 第一人称渲染
                if (_this.enableScope & _this.enableSight) {
                    renderBoth(_this, matrixStack, transformType, renderType, light, overlay); // 参数不写成多行是因为 函数签名已经能体现diff & 方便直接看全貌
                } else if (_this.enableScope) {
                    renderScope(_this, matrixStack, transformType, renderType, light, overlay);
                } else if (_this.enableSight) {
                    renderSight(_this, matrixStack, transformType, renderType, light, overlay);
                }
            } else {
                // 渲染镜身
                renderModelPart(_this, matrixStack, transformType, renderType, light, overlay, _this.scopeBodyPath);
                // 渲染目镜上的环
                renderModelPart(_this, matrixStack, transformType, renderType, light, overlay, _this.ocularRingPath);
            }
        }


        { // 渲染模型和激光
            boolean renderModelBeforeBeam = _this.enableScope | _this.enableSight; // 瞄准镜 -> 先渲染模型，再渲染激光
            if (renderModelBeforeBeam) {
                _this.super_render(matrixStack, transformType, renderType, light, overlay);
            }

            // 渲染激光
            for (int i = 0; i < _this.laserBeamPaths.size(); i++) {
                List<BedrockPart> laserBeamPath = _this.laserBeamPaths.get(i);
                BeamRender.render(matrixStack, transformType, laserBeamPath, attachmentItem);
            }

            if (!renderModelBeforeBeam) {
                _this.super_render(matrixStack, transformType, renderType, light, overlay);
            }
        }
    }

    /**
     * 同时渲染scope和sight遮罩
     */
    private static void renderBoth(AttachmentModelObject _this,
                                   PoseStack matrixStack,
                                   ItemDisplayContext transformType,
                                   RenderType renderType,
                                   int light, int overlay) {
        if (AttachmentModelAR.renderBoth(_this, matrixStack, transformType, renderType, light, overlay)) return;

        ClientRenderHelper.enableItemEntityStencilTest();

        // 清空模板缓冲区、准备绘制模板缓冲
        _AttachmentModelRender._clearStencilBuffer(matrixStack);
        if (_this.ocularRingPath != null) {
            ClientRenderHelper.GL._stencilFunc(GL11.GL_ALWAYS, 0, 0xFF);
            ClientRenderHelper.GL._stencilOp(GL11.GL_KEEP, GL11.GL_KEEP, GL11.GL_KEEP);

            // 渲染目镜外环
            renderModelPart(_this, matrixStack, transformType, renderType, light, overlay, _this.ocularRingPath);
        }

        // 渲染目镜以写入模板桓冲值 (暂时只渲染 ocular_scope)
        renderOcularStencil(_this, matrixStack, transformType, renderType, light, overlay, true);

        // 渲染镜身
        if (_this.scopeBodyPath != null) {
            ClientRenderHelper.GL._stencilFunc(GL11.GL_EQUAL, 0, 0xFF);
            renderModelPart(_this, matrixStack, transformType, renderType, light, overlay, _this.scopeBodyPath);
        }

        // 渲染目镜以写入模板桓冲值 (渲染其他的目镜)
        renderOcularStencil(_this, matrixStack, transformType, renderType, light, overlay, false);

        // 渲染目镜遮罩和划分
        renderOcularAndDivision(_this, matrixStack, transformType, renderType, light, overlay, true);

        // 关闭模板缓冲
        ClientRenderHelper.GL._stencilFunc(GL11.GL_ALWAYS, 0, 0xFF);
        ClientRenderHelper.disableItemEntityStencilTest();

        // 渲染其他部分
        /**
         * 其他部分统一由 {@link _AttachmentModelRender#render} 的「先渲染模型，再渲染激光」处理，这里不要再 super_render 一次
         */
//        _this.super_render(matrixStack, transformType, renderType, light, overlay);
    }
    /**
     * 只渲染scope遮罩
     */
    private static void renderScope(AttachmentModelObject _this,
                                    PoseStack matrixStack,
                                    ItemDisplayContext transformType,
                                    RenderType renderType,
                                    int light, int overlay) {
        if (AttachmentModelAR.renderScope(_this, matrixStack, transformType, renderType, light, overlay)) return;

        ClientRenderHelper.enableItemEntityStencilTest();

        // 清空模板缓冲区、准备绘制模板缓冲
        _AttachmentModelRender._clearStencilBuffer(matrixStack);

        // 渲染目镜外环
        if (_this.ocularRingPath != null) {
            ClientRenderHelper.GL._stencilFunc(GL11.GL_ALWAYS, 0, 0xFF);
            ClientRenderHelper.GL._stencilOp(GL11.GL_KEEP, GL11.GL_KEEP, GL11.GL_KEEP);
            renderModelPart(_this, matrixStack, transformType, renderType, light, overlay, _this.ocularRingPath);
        }

        // 渲染目镜以写入模板桓冲值
        renderOcularStencil(_this, matrixStack, transformType, renderType, light, overlay, false);

        // 渲染镜身
        if (_this.scopeBodyPath != null) {
            ClientRenderHelper.GL._stencilFunc(GL11.GL_EQUAL, 0, 0xFF);
            renderModelPart(_this, matrixStack, transformType, renderType, light, overlay, _this.scopeBodyPath);
        }

        // 渲染目镜遮罩和划分
        renderOcularAndDivision(_this, matrixStack, transformType, renderType, light, overlay, false);

        // 关闭模板缓冲
        ClientRenderHelper.GL._stencilFunc(GL11.GL_ALWAYS, 0, 0xFF);
        ClientRenderHelper.disableItemEntityStencilTest();

        // 渲染其他部分
        /**
         * 其他部分统一由 {@link _AttachmentModelRender#render} 的「先渲染模型，再渲染激光」处理，这里不要再 super_render 一次
         */
//        _this.super_render(matrixStack, transformType, renderType, light, overlay);
    }
    /**
     * 只渲染sight遮罩
     */
    private static void renderSight(AttachmentModelObject _this,
                                    PoseStack matrixStack,
                                    ItemDisplayContext transformType,
                                    RenderType renderType,
                                    int light, int overlay) {
        if (AttachmentModelAR.renderSight(_this, matrixStack, transformType, renderType, light, overlay)) return;

        ClientRenderHelper.enableItemEntityStencilTest();

        // 清空模板缓冲区、准备绘制模板缓冲
        _AttachmentModelRender._clearStencilBuffer(matrixStack);

        // 渲染目镜以写入模板桓冲值
        renderOcularStencil(_this, matrixStack, transformType, renderType, light, overlay, false);

        // 渲染准心 (划分?)
        renderDivisionOnly(_this, matrixStack, transformType, renderType, light, overlay);

        // 关闭模板缓冲
        ClientRenderHelper.GL._stencilFunc(GL11.GL_ALWAYS, 0, 0xFF);
        ClientRenderHelper.disableItemEntityStencilTest();

        // 渲染其他部分
        if (_this.scopeBodyPath != null) {
            renderModelPart(_this, matrixStack, transformType, renderType, light, overlay, _this.scopeBodyPath);
        }
        /**
         * 其他部分统一由 {@link _AttachmentModelRender#render} 的「先渲染模型，再渲染激光」处理，这里不要再 super_render 一次
         */
//        _this.super_render(matrixStack, transformType, renderType, light, overlay);
    }

    /**
     * 单独渲染模型的一部分
     */
    private static void renderModelPart(AttachmentModelObject _this,
                                        PoseStack poseStack,
                                        ItemDisplayContext transformType,
                                        RenderType renderType,
                                        int light, int overlay,
                                        @Nullable List<BedrockPart> path) {
        if (path == null) return;

        @Nullable Object collector = ClientRenderHelper.FirstPersonArmHelper.getFirstPersonArmCollector();
        if (collector == null) return;

        poseStack.pushPose(); {
            // 只对最后一个节点之前的节点施加变换；最后一个节点的变换由下面的 part.render() 内部施加，
            // 否则末端节点（scope_body/ocular/ocular_ring 等）的平移旋转会被应用两次
            for (int i = 0; i < path.size() - 1; i++) {
                path.get(i).translate_rotate_scale(poseStack);
            }
            BedrockPart part = path.get(path.size() - 1);
            // 路径前缀的变换提升为绘制矩阵（B1-b）：枪身骨骼每帧被动画驱动时，瞄具网格仍然可以复用
            Matrix4f partPose; {
                // [1.20.1, 26.2)
                partPose = new Matrix4f(poseStack.last().pose());

                // [26.2, )
                // 上面的 pushPose 已经把前缀写进 poseStack，回放与即时绘制都直接取栈顶
            }

            RenderType bakedRenderType = ClientRenderHelper.bakePipelineState(renderType); // [26.2, )

            {
                part.visible = true;
                try {
                    List<NodeTransform> animatedTransforms; {
                        // [26.2, )
                        // 延迟渲染：绘制回调在 prepare 阶段执行，那时动画已把节点状态清空
                        // 先快照这棵子树（含刚设的 visible），回调里写回，画完还原成清空后的状态
//                        animatedTransforms = NodeTransform.captureSubtree(part);
                    }

                    boolean baked = false;
                    if (StaticBake.eligible()) { // 用烘焙网格替代逐顶点遍历（渲染重构B1-a/B1-b）
                        int delegateMark = _this.delegateMark();
                        DiscardVertexConsumer discard = DiscardVertexConsumer.INSTANCE;
                        long vertexMark = discard.writtenVertices();

                        long fingerprint = part.renderStatus(poseStack, transformType, light, overlay, discard, null);

                        if (discard.writtenVertices() == vertexMark) {
                            baked = StaticBake.drawOrBakePatchable(_this, path,
                                    partPose,
                                    bakedRenderType, light, overlay,
                                    1, 1, 1, 1, fingerprint,
                                    consumer -> part.renderGeometry(new PoseStack(), transformType, consumer,
                                            light, overlay, 1, 1, 1, 1));
                            if (!baked) {
                                // 没有可用着色器：丢弃状态段登记的委托后走即时管线
                                _this.trimDelegates(delegateMark);
                            }
                        } else {
                            // 回调直接发射了几何，无法烘焙：丢弃状态段登记的委托后走即时管线
                            _this.trimDelegates(delegateMark);
                        }
                    }
                    if (!baked) {
                        MultiBufferSource.BufferSource bufferSource;
                        VertexConsumer vertexConsumer;
                        {
                            // [1.20.1, 26.2)
                            bufferSource = ClientRenderHelper.GL.getModelBufferSource();
                            vertexConsumer = bufferSource.getBuffer(bakedRenderType);

                            // [26.2, )
                        }

                        ClientRenderProfiler.countBatch();
                        ClientRenderProfiler.countRenderType(bakedRenderType);

                        { // collector.submitCustomGeometry(poseStack, bakedRenderType, (pose, vertexConsumer) -> {
                            List<NodeTransform> cleanedTransforms;
                            PoseStack _poseStack;
                            {
                                // [26.2, )
//                                cleanedTransforms = NodeTransform.captureSubtree(part);
//                                _poseStack = new PoseStack();
//                                _poseStack.last().set(pose);
//                                // 与烘焙回放同口径：法线从位置矩阵现算
//                                _poseStack.last().normal().set(_poseStack.last().pose()).invert().transpose();
//                                NodeTransform.applyAll(animatedTransforms);
                            }

                            try {
                                part.render(poseStack,
                                        transformType,
                                        vertexConsumer,
                                        light, overlay);

                                final long profFlush = ClientRenderProfiler.begin();
                                ClientRenderProfiler.countFlush();
                                if (!IrisCompat.endBatch(bufferSource)) {
                                    bufferSource.endBatch();
                                }
                                ClientRenderProfiler.end(ClientRenderProfiler.FLUSH, profFlush);
                            } finally {
                                // [26.2, )
//                                NodeTransform.applyAll(cleanedTransforms);
                            }
                        }
                    }
                } finally {
                    part.visible = false;
                }
            }
        }
        poseStack.popPose();
    }

    private static void renderOcularStencil(AttachmentModelObject _this,
                                            PoseStack matrixStack,
                                            ItemDisplayContext transformType,
                                            RenderType renderType,
                                            int light, int overlay,
                                            boolean enableScope) {
        if (_this.divisionOcularEntries.isEmpty()) return;

        ClientRenderHelper.GL._colorMask(false, false, false, false);
        ClientRenderHelper.GL._depthMask(false);
        ClientRenderHelper.GL._stencilMask(0xFF);
        ClientRenderHelper.GL._stencilOp(GL11.GL_KEEP, GL11.GL_KEEP, GL11.GL_REPLACE);

        // 绘制目镜
        for (int i = _this.divisionOcularEntries.size() - 1; i >= 0; i--) {
            AttachmentModelObject._Division_Ocular_Entry entry = _this.divisionOcularEntries.get(i);
            @Nullable List<BedrockPart> ocularNodePath = entry.getOcularNodePath();
            if (ocularNodePath == null) continue; // 倒序，所以不break

            if (enableScope == entry.getEnableScope()) {
                ClientRenderHelper.GL._stencilFunc(GL11.GL_GREATER, i + 1, 0xFF);
                renderModelPart(_this, matrixStack, transformType, renderType, light, overlay, ocularNodePath);
            }
        }

        // 恢复渲染状态
        ClientRenderHelper.GL._stencilOp(GL11.GL_KEEP, GL11.GL_KEEP, GL11.GL_KEEP);
        ClientRenderHelper.GL._depthMask(true);
        ClientRenderHelper.GL._colorMask(true, true, true, true);
    }

    private static void renderOcularAndDivision(AttachmentModelObject _this,
                                                PoseStack matrixStack,
                                                ItemDisplayContext transformType,
                                                RenderType renderType,
                                                int light, int overlay,
                                                boolean selective) {
        if (_this.divisionOcularEntries.isEmpty() || _this.divisionOcularEntries.get(0).getOcularNodePath() == null) return;

        @Nullable Object collector = ClientRenderHelper.FirstPersonArmHelper.getFirstPersonArmCollector();
        if (collector == null) return;

        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder builder;

        // 准备渲染圆形模板层
        ClientRenderHelper.GL._stencilOp(GL11.GL_KEEP, GL11.GL_KEEP, GL11.GL_INVERT);
        ClientRenderHelper.GL._colorMask(false, false, false, false);
        ClientRenderHelper.GL._depthMask(false);
        float rad = 80 * _this.getScopeViewRadiusModifier(); // 80是一个随便找的大小合适的数值
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            float partialTick = ClientRenderUtils.getRenderFrameTime();
            rad *= ILocalShooterGetter.fromLocalPlayer(player).cgc$getRenderAimingProgress(partialTick);
        }
        final float finalRad = rad;

        // 遍历 divisionOcularEntries
        for (int i = 0; i < _this.divisionOcularEntries.size(); i++) {
            AttachmentModelObject._Division_Ocular_Entry entry = _this.divisionOcularEntries.get(i);
            @Nullable List<BedrockPart> ocularNodePath = entry.getOcularNodePath();
            if (ocularNodePath == null) break; // 正序遍历，所以直接结束

            if (selective && !entry.getEnableScope()) {
                continue;
            }

            ClientRenderHelper.GL._stencilFunc(GL11.GL_EQUAL, i + 1, 0xFF);
            Vector3f ocularCenter = getBedrockPartCenter(matrixStack, ocularNodePath);
            float centerX = ocularCenter.x() * 16 * 90;
            float centerY = ocularCenter.y() * 16 * 90;

//            RenderType bakedRenderType = ClientRenderHelper.bakePipelineState(RenderTypes.debugTriangleFan()); // [26.2, )

            {
                builder = tesselator.begin(VertexFormat.Mode.TRIANGLE_FAN, DefaultVertexFormat.POSITION_COLOR);
                builder.addVertex(matrixStack.last(),
                        centerX, centerY, -90.0f)
                        .setColor(255, 255, 255, 255);
                for (int j = 0; j <= 90; j++) {
                    float angle = (float) j * ((float) Math.PI * 2F) / 90.0F;
                    float sin = Mth.sin(angle);
                    float cos = Mth.cos(angle);
                    builder.addVertex(matrixStack.last(),
                            centerX + cos * finalRad, centerY + sin * finalRad, -90.0f)
                            .setColor(255, 255, 255, 255);
                }
                // [1.20.1, 1.21.1)
//                BufferUploader.drawWithShader(builder.end());

                // [1.21.1, 1.21.6)
//                BufferUploader.drawWithShader(builder.buildOrThrow());

                // [1.21.6, 1.21.11)
                /*
                1.21.6 起 RenderType#draw 会按该 RenderType 的顶点格式（POSITION_COLOR_TEX）解析网格
                这里画的是 POSITION_COLOR 三角形扇，要改用 debugTriangleFan（POSITION_COLOR + TRIANGLE_FAN）
                否则顶点数据被错误解析，圆形模板孔（GL_INVERT）画歪
                 */
//                RenderType.debugTriangleFan().draw(builder.buildOrThrow());

                // [1.21.11, 26.2)
                RenderTypes.debugTriangleFan().draw(builder.buildOrThrow());
            }
        }

        ClientRenderHelper.GL._depthMask(true);
        ClientRenderHelper.GL._colorMask(true, true, true, true);
        ClientRenderHelper.GL._stencilOp(GL11.GL_KEEP, GL11.GL_KEEP, GL11.GL_KEEP);

        // 遍历 divisionOcularEntries
        for (int i = 0; i < _this.divisionOcularEntries.size(); i++) {
            AttachmentModelObject._Division_Ocular_Entry entry = _this.divisionOcularEntries.get(i);
            @Nullable List<BedrockPart> ocularNodePath = entry.getOcularNodePath();
            @Nullable List<BedrockPart> divisionNodePath = entry.getDivisionNodePath();
            if (ocularNodePath == null || divisionNodePath == null) break; // 正序遍历，等价于 i < ocularNodePaths.size() && i < divisionNodePaths.size()

            if (i > Byte.MAX_VALUE) {
                throw new IllegalArgumentException("Index of oculus is out of range for 127");
            }
            if (selective && !entry.getEnableScope()) {
                ClientRenderHelper.GL._stencilFunc(GL11.GL_EQUAL, i + 1, 0xFF);
                renderModelPart(_this, matrixStack, transformType, renderType, light, overlay, divisionNodePath);
            } else {
                // 渲染目镜黑色遮罩
                ClientRenderHelper.GL._stencilFunc(GL11.GL_EQUAL, i + 1, 0xFF);
                renderModelPart(_this, matrixStack, transformType, renderType, light, overlay, ocularNodePath);
                // 渲染准心 (划分?)
                int b = ~(i+1) & 0xFF;
                ClientRenderHelper.GL._stencilFunc(GL11.GL_EQUAL, b, 0xFF);
                /*
                准心是光学元件，绘制时一律关闭深度测试（与下面 renderDivisionOnly 的 sight 路径保持一致）

                为什么需要：
                光影下 Iris 会把第一人称几何重放到不透明地形之后（1.20.1-26.1.x 是 HandRenderer#renderSolid 里对私有缓冲的
                flush，26.2 起是 SubmitNodeCollector 提交后由 Iris 在 beginTranslucents 重放，同样是 renderAllFeatures），
                此时深度缓冲里已经有世界几何。而倍镜准心在模型里位于 z≈-180（约 11 格远），会被近处地面/墙体按深度剔除，
                表现为准心、尤其 _illuminated 的发光点不显示，或只在视角晃动时从准心边缘露出一部分；
                sight 准心只有约 1.75 格，所以一直不受影响。

                版本差异：
                [1.20.1, 26.2) 即时绘制，直接关闭深度测试即可
                [26.2, 26.3) 模板测试被烘焙进运行时新建的 RenderPipeline，不影响这里的深度语义
                [26.3, ) 模板测试挪进了 DepthStencilState：NO_DEPTH_TEST 是 withDepthStencilState(Optional.empty())，会连模板一起移除，
                          但 NeoStencilOperator#applyStencilToPipeline 会给「没有深度状态」的管线补
                          DepthStencilState(ALWAYS_PASS, writeDepth=false, …, stencil)，模板因此仍然保留。
                          不要为此去改 NO_DEPTH_TEST 本身：GUI（AttachmentCategorySlot / RefitTurnPageButton）也在用它，
                          而 26.3 的 GUI 渲染通道没有深度附件，带深度状态的管线会被 FrontendRenderPass 抛 IllegalStateException
                 */
                renderDivision(_this, matrixStack, transformType, renderType, light, overlay, divisionNodePath);
            }
        }
    }
    private static void renderDivisionOnly(AttachmentModelObject _this,
                                           PoseStack matrixStack,
                                           ItemDisplayContext transformType,
                                           RenderType renderType,
                                           int light, int overlay) {
        if (_this.divisionOcularEntries.isEmpty() || _this.divisionOcularEntries.get(0).getDivisionNodePath() == null) return;

        for (int i = 0; i < _this.divisionOcularEntries.size(); i++) {
            AttachmentModelObject._Division_Ocular_Entry entry = _this.divisionOcularEntries.get(i);
            @Nullable List<BedrockPart> divisionNodePath = entry.getDivisionNodePath();
            if (divisionNodePath == null) break; // 正序遍历，所以直接结束

            ClientRenderHelper.GL._stencilFunc(GL11.GL_EQUAL, i + 1, 0xFF);
            renderDivision(_this, matrixStack, transformType, renderType, light, overlay, divisionNodePath);
        }
    }

    /**
     * 画准心：先关深度测试画颜色，再只写深度重画一遍
     * <ul>
     *     <li>GL 关闭深度测试时深度写入也一并停止，准心像素因此没有自己的深度</li>
     *     <li>光影下云和雾都在手部之后处理，且都吃这张深度图</li>
     * </ul>
     *
     * 1.21.6起
     * <ul>
     *     <li>云在准心之后混合上来，准心没深度就挡不住，被云冲淡</li>
     *     <li>延迟雾按 {@code depthtex0} 重建距离，准心像素拿到的是身后世界的深度，远处雾浓时准心被雾色整块吃掉</li>
     *     <li>26.3 起地形雾提前，更明显</li>
     *     <li>补一遍「开深度测试、关颜色写入」把准心自己的深度写回去即可挡住两者</li>
     *     <li>颜色那一遍仍关深度测试，保证准心不被近处地面/墙体按深度裁掉</li>
     * </ul>
     */
    private static void renderDivision(AttachmentModelObject _this,
                                       PoseStack matrixStack,
                                       ItemDisplayContext transformType,
                                       RenderType renderType,
                                       int light, int overlay,
                                       @Nullable List<BedrockPart> divisionNodePath) {
        // [1.20.1, )
        ClientRenderHelper.GL._disableDepthTest(); {
            renderModelPart(_this, matrixStack, transformType, renderType, light, overlay, divisionNodePath);
        }
        ClientRenderHelper.GL._enableDepthTest();

        // [1.21.6, )
        ClientRenderHelper.GL._colorMask(false, false, false, false); {
            renderModelPart(_this, matrixStack, transformType, renderType, light, overlay, divisionNodePath);
        }
        ClientRenderHelper.GL._colorMask(true, true, true, true);
    }

    // public仅用于链接
    @ApiStatus.Internal
    public static Vector3f getBedrockPartCenter(PoseStack poseStack, @NotNull List<BedrockPart> path) {
        Vector3f result;
        poseStack.pushPose(); {
            /*
            把模型空间换算到视图空间，与三角形扇（圆形目镜孔）保持同一坐标系
            1.21.1及以前用的是过时的，乘了也没效果
            1.21.4起是刚需
             */
            poseStack.last().pose().mulLocal(ClientRenderHelper.GL._getModelViewMatrix());

            for (int i = 0; i < path.size(); i++) {
                BedrockPart part = path.get(i);
                part.translate_rotate_scale(poseStack);
            }
            Matrix4f matrix = poseStack.last().pose();
            result = new Vector3f(matrix.m30(), matrix.m31(), matrix.m32());
        }
        poseStack.popPose();
        return result;
    }

    // --------Compat--------
    // 跨版本适配层

    private static void _clearStencilBuffer(PoseStack matrixStack) {
        // [1.20.1, 1.21.6)
//        ClientRenderHelper.GL.glClearStencil(0);
//        ClientRenderHelper.GL._clear(GL11.GL_STENCIL_BUFFER_BIT);

        // [1.21.6, 26.2)
        RenderTarget target = ClientRenderUtils.getMainRenderTarget(Minecraft.getInstance());
        if (target.useStencil && target.getDepthTexture() != null) {
            RenderSystem.getDevice().createCommandEncoder().clearStencilTexture(target.getDepthTexture(), 0);
        }

        /*
        26.2 的延迟渲染框架不会清模板，而之前的 deferred 三角扇只在当前瞄具附近覆盖
        上一把枪的 ocular 模板残留会持续到下一把枪
        这里改用立即执行的 clearStencilTexture
        清空整个模板缓冲区：它在 submit 阶段清空，scope 几何在 flush 阶段写入，顺序为 清空→写入
         */
        // [26.2, 26.3)
//        RenderTarget target = ClientRenderUtils.getMainRenderTarget(Minecraft.getInstance());
//        if (target.useStencil && target.getDepthTexture() != null) {
//            RenderSystem.getDevice().createCommandEncoder().clearStencilTexture(target.getDepthTexture(), 0);
//        }

        /*
        26.3 移除了 RenderTarget#useStencil
        模板是否生效改由管线自身的 DepthStencilState 决定
         */
        // [26.3, )
//        RenderTarget target = ClientRenderUtils.getMainRenderTarget(Minecraft.getInstance());
//        if (target.getDepthTexture() != null) {
//            RenderSystem.getDevice().createCommandEncoder().clearStencilTexture(target.getDepthTexture(), 0);
//        }
    }
}
