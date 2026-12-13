/*
 * Copyright (c) 2024-2026 MCModderAnchor (https://github.com/MCModderAnchor)
 * SPDX-License-Identifier: GPL-3.0-only
 *
 * Source: https://github.com/MCModderAnchor/TACZ
 */

package dev.xcolorful.customgun.client.model;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.xcolorful.customgun.client.api.resource.ClientResourceApi;
import dev.xcolorful.customgun.client.compat.ar.GunModelAR;
import dev.xcolorful.customgun.client.model.bedrock.BedrockPart;
import dev.xcolorful.customgun.client.renderer.model.AttachmentRender;
import dev.xcolorful.customgun.client.renderer.model.BeamRender;
import dev.xcolorful.customgun.client.renderer.model.HandRender;
import dev.xcolorful.customgun.client.resource.assets.display.AttachmentDisplay;
import dev.xcolorful.customgun.client.resource.instance.data.ClientAttachmentIndexInstance;
import dev.xcolorful.customgun.client.util.ClientRenderHelper;
import dev.xcolorful.customgun.client.util.ClientRenderProfiler;
import dev.xcolorful.customgun.client.util.ClientRenderUtils;
import dev.xcolorful.customgun.core.api.item.IAttachment;
import dev.xcolorful.customgun.core.api.item.IGun;
import dev.xcolorful.customgun.core.api.item.attachment.AttachmentCategory;
import dev.xcolorful.customgun.core.api.item.attachment.IAttachmentGetter;
import dev.xcolorful.customgun.core.api.item.attachment.MagazineCategory;
import dev.xcolorful.customgun.core.api.item.gun.IGunGetter;
import dev.xcolorful.customgun.core.developer.PlannedRefactor;
import dev.xcolorful.customgun.core.resource.data.data.AttachmentData;
import dev.xcolorful.customgun.core.resource.data.data.attachment._ScopeData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.opengl.GL11;

import java.util.List;

public class _GunModelRender {

    private static AttachmentCategory[] ATTACHMENT_CATEGORIES = AttachmentCategory.values();

    static {
        if (PlannedRefactor.CACHE_ITEM_STACK_FOR_RENDER) {}
    }

    /**
     * TODO 渲染时每帧都这么拼命地读NBT？1.21.1+读操作还有额外的copy开销怎么办？
     */
    protected static void render(GunModelObject _this,
                                 PoseStack matrixStack,
                                 ItemDisplayContext transformType,
                                 RenderType renderType,
                                 int light, int overlay,
                                 ItemStack gunItem) {
        @Nullable IGun iGun = IGunGetter.fromItemStack(gunItem);
        if (iGun == null) return;

        final long profData = ClientRenderProfiler.begin();
        { // 刷新状态
            _this.currentGunItem = gunItem;
            _this.currentMagazineCategory = MagazineCategory.NONE;
            _this.adapterToRender.clear();
        }

        // 更新配件物品的缓存，以供渲染使用
        for (int i = 0; i < ATTACHMENT_CATEGORIES.length; i++) {
            AttachmentCategory category = ATTACHMENT_CATEGORIES[i];
            if (category == AttachmentCategory.NONE) continue;

            @NotNull ItemStack attachmentItem = iGun.getAttachment(gunItem, category);
            if (attachmentItem.isEmpty()) {
                attachmentItem = iGun.getBuiltinAttachment(gunItem, category);
            }

            _this.currentAttachmentItem.put(category, attachmentItem);
            @Nullable IAttachment iAttachment = IAttachmentGetter.fromItemStack(attachmentItem);
            if (iAttachment == null) continue;

            var attachmentLocation = iAttachment.getAttachmentLocation(attachmentItem);
            @Nullable ClientAttachmentIndexInstance clientAttachmentIndexInstance = ClientResourceApi.getClientAttachmentIndexInstance(attachmentLocation);
            if (clientAttachmentIndexInstance == null) continue;

            // 添加需要渲染的转接口
            AttachmentDisplay attachmentDisplay = clientAttachmentIndexInstance.getAttachmentDisplay();
            @Nullable String adapterNodeName = attachmentDisplay.getAdapterNodeName();
            if (adapterNodeName != null) {
                _this.adapterToRender.add(adapterNodeName);
            }

            switch (category) {
                case MAGAZINE -> {
                    // 读取弹匣类别，为弹匣渲染做准备
                    AttachmentData attachmentData = clientAttachmentIndexInstance.getAttachmentData();
                    _this.currentMagazineCategory = attachmentData.getMagazineCategory();
                }
                case SCOPE -> {
                    // 读取瞄具 Mount 的渲染需求
                    _this.renderMount = attachmentDisplay.getShowMount();
                }
            }
        }
        ClientRenderProfiler.end(ClientRenderProfiler.DATA_REFRESH, profData);

        /*
        [1.20.1, 26.2) 即时模式下光束先于镜内遮罩绘制、由遮罩覆盖；移到遮罩之后改由模板测试剔除，结果一致
        [26.2, ) 光束必须在 _renderScope 开启模板测试之后提交，否则烘焙出的 RenderType 不带模板测试，瞄具镜内仍可见
         */
        { // 渲染激光
            // [1.20.1, 26.2)
            if (_this.laserBeamPaths != null) BeamRender.render(matrixStack, transformType, _this.laserBeamPaths, gunItem);

            // [26.2, )
        }

        if (GunModelAR.render(matrixStack, transformType, renderType, light, overlay, gunItem)) {
            { // 渲染激光
                // [1.20.1, 26.2)

                // [26.2, )
                // 被其他渲染器接管时没有瞄具模板可用，保持接管前的行为
//                if (_this.laserBeamPaths != null) BeamRender.render(matrixStack, transformType, _this.laserBeamPaths, gunItem);
            }
            return;
        }

        { // 渲染
            final long profScope = ClientRenderProfiler.begin();
            _renderScope(_this, matrixStack, transformType, renderType, light, overlay, gunItem);
            ClientRenderProfiler.end(ClientRenderProfiler.SCOPE, profScope);

            { // 渲染激光
                // [1.20.1, 26.2)

                // [26.2, )
//                if (_this.laserBeamPaths != null) BeamRender.render(matrixStack, transformType, _this.laserBeamPaths, gunItem);
            }

            /*
            模板状态只服务第一人称的瞄具窗口：静态展示（展示框 / 掉落物 / 第三人称）既不写模板值、也不开启测试，
            因此连同「每实例关闭测试 + 清空模板缓冲」一起跳过（每次清空约 4 µs，9 个展示框约 0.04 ms/帧）
             */
            if (transformType.firstPerson()) {
                ClientRenderHelper.GL._stencilOp(GL11.GL_KEEP, GL11.GL_KEEP, GL11.GL_KEEP);
            }
            _this.super_render(matrixStack, transformType, renderType, light, overlay);

            _renderHand(_this, matrixStack, transformType, renderType, light, overlay, gunItem);

            if (transformType.firstPerson()) {
                ClientRenderHelper.disableItemEntityStencilTest();
                final long profStencil = ClientRenderProfiler.begin();
                _GunModelRender._clearStencilBuffer();
                ClientRenderProfiler.end(ClientRenderProfiler.STENCIL_CLEAR, profStencil);
            }
        }
    }

    private static void _renderScope(GunModelObject _this,
                                     PoseStack matrixStack,
                                     ItemDisplayContext transformType,
                                     RenderType renderType,
                                     int light, int overlay,
                                     ItemStack gunItem) {
        ItemStack attachmentItem = _this.currentAttachmentItem.get(AttachmentCategory.SCOPE);
        @Nullable IAttachment iAttachment = IAttachmentGetter.fromItemStack(attachmentItem);
        if (_this.scopePosPath == null || iAttachment == null || attachmentItem.isEmpty()) return;

        matrixStack.pushPose(); {
            for (int i = 0; i < _this.scopePosPath.size(); i++) {
                BedrockPart bedrockPart = _this.scopePosPath.get(i);
                bedrockPart.translate_rotate_scale(matrixStack);
            }
            AttachmentRender.renderAttachment(matrixStack, transformType, light, overlay, gunItem, iAttachment, attachmentItem);
        }
        matrixStack.popPose();

        var attachmentLocation = iAttachment.getAttachmentLocation(attachmentItem);
        @Nullable ClientAttachmentIndexInstance clientAttachmentIndexInstance = ClientResourceApi.getClientAttachmentIndexInstance(attachmentLocation);
        if (clientAttachmentIndexInstance == null) return;

        AttachmentData attachmentData = clientAttachmentIndexInstance.getAttachmentData();
        @Nullable _ScopeData scopeData = attachmentData.getScopeData();
        if (scopeData == null) return;
        boolean enableScope = scopeData.getEnableScope();
        if (!enableScope) return;
        /*
        模板窗口只在第一人称有意义：静态展示（展示框 / 掉落物 / 第三人称）不写模板值，
        开启测试只会读到别处残留的模板值
         */
        if (!transformType.firstPerson()) return;
        ClientRenderProfiler.countStencilWindow();

        // 开启模板测试，因为镜内不渲染枪体
        if (enableScope & scopeData.getEnableSight()) {
            // 组合镜
            ClientRenderHelper.enableItemEntityStencilTest();
            ClientRenderHelper.GL._stencilFunc(GL11.GL_GREATER, 127, 0xFF);
        } else {
            // 长筒镜
            ClientRenderHelper.enableItemEntityStencilTest();
            ClientRenderHelper.GL._stencilFunc(GL11.GL_EQUAL, 0, 0xFF);
        }
    }

    /**
     * <ul>
     *     26.2 延迟渲染下
     *     <li>手臂与非瞄具配件必须在 submit 阶段提交（flush 阶段 collector 已被清空）</li>
     *     <li>这里与 {@link #_renderScope} 一样，在 submit 阶段沿定位组路径计算位姿并提交</li>
     * </ul>
     */
    @ApiStatus.AvailableSince("26.2")
    private static void _renderHand(GunModelObject _this,
                                    PoseStack matrixStack,
                                    ItemDisplayContext transformType,
                                    RenderType renderType,
                                    int light, int overlay,
                                    ItemStack gunItem) {
        // [26.2, )
        if (true) return; // 让IDE保留下面的引用关系
        _renderAttachments(_this, matrixStack, transformType, light, overlay, gunItem);
        if (transformType.firstPerson() && _this.getRenderHand()) {
            _renderHandInternal(_this, matrixStack, light, HumanoidArm.LEFT);
            _renderHandInternal(_this, matrixStack, light, HumanoidArm.RIGHT);
        }
    }
    /**
     * 在 submit 阶段渲染非瞄具配件（laser/grip/muzzle/magazine 等），沿各自的定位组路径提交。
     */
    @ApiStatus.AvailableSince("26.2")
    private static void _renderAttachments(GunModelObject _this,
                                           PoseStack matrixStack,
                                           ItemDisplayContext transformType,
                                           int light, int overlay,
                                           ItemStack gunItem) {
        for (int i = 0; i < ATTACHMENT_CATEGORIES.length; i++) {
            AttachmentCategory category = ATTACHMENT_CATEGORIES[i];
            if (category == AttachmentCategory.NONE || category == AttachmentCategory.SCOPE) continue;

            ItemStack attachmentItem = _this.currentAttachmentItem.get(category);
            @Nullable IAttachment iAttachment = IAttachmentGetter.fromItemStack(attachmentItem);
            if (iAttachment == null || attachmentItem.isEmpty()) continue;

            @Nullable List<BedrockPart> posPath = _this.getAttachmentPosPath(category);
            if (posPath == null) continue;

            matrixStack.pushPose(); {
                for (int j = 0; j < posPath.size(); j++) {
                    posPath.get(j).translate_rotate_scale(matrixStack);
                }
                AttachmentRender.renderAttachment(matrixStack, transformType, light, overlay, gunItem, iAttachment, attachmentItem);
            }
            matrixStack.popPose();
        }
    }
    /**
     * 在 submit 阶段渲染第一人称手臂，沿手部定位组路径提交。
     */
    @ApiStatus.AvailableSince("26.2")
    private static void _renderHandInternal(GunModelObject _this,
                                            PoseStack matrixStack,
                                            int light,
                                            HumanoidArm hand) {
        @Nullable List<BedrockPart> handPath = hand == HumanoidArm.LEFT ? _this.getLeftHandPosPath() : _this.getRightHandPosPath();
        HandRender.renderFirstPersonArm(matrixStack, handPath, hand, light);
    }

    // --------Compat--------
    // 跨版本适配层

    private static void _clearStencilBuffer() {
        // [1.20.1, 1.21.6)
        ClientRenderHelper.GL._clear(GL11.GL_STENCIL_BUFFER_BIT);

        // [1.21.6, 1.21.10)
        RenderTarget target = ClientRenderUtils.getMainRenderTarget(Minecraft.getInstance());
        if (target.useStencil && target.getDepthTexture() != null) {
            RenderSystem.getDevice().createCommandEncoder().clearStencilTexture(target.getDepthTexture(), 0);
        }

        // [1.21.10, )
        // 第一人称手臂盔甲经 SubmitNodeCollector 延迟绘制，模板值必须保留到 flush 之后
        // 模板测试只按当前窗口烘焙进 RenderType，窗口外的残留值没有读取者

        // [26.2, )
    }
}
