/*
 * Copyright (c) 2024-2026 MCModderAnchor (https://github.com/MCModderAnchor)
 * SPDX-License-Identifier: GPL-3.0-only
 *
 * Source: https://github.com/MCModderAnchor/TACZ
 */

package dev.xcolorful.customgun.client.renderer.shooter;

import dev.xcolorful.customgun.client.api.animation.statemachine.AnimStateMachine;
import dev.xcolorful.customgun.client.api.event.IRenderHandEvent;
import dev.xcolorful.customgun.client.api.item.IAnimateGeoItem;
import dev.xcolorful.customgun.client.api.renderer.KeepingItemRenderer;
import dev.xcolorful.customgun.client.api.renderer.item.IAnimateGeoItemRenderer;
import dev.xcolorful.customgun.client.api.resource.ClientResourceApi;
import dev.xcolorful.customgun.client.api.sound.gun.GunSoundType;
import dev.xcolorful.customgun.client.compat.iris.IrisCompat;
import dev.xcolorful.customgun.client.config.SoundConfig;
import dev.xcolorful.customgun.client.mixin.renderer.FirstPersonHandsAndItemsMixin;
import dev.xcolorful.customgun.client.mixin.renderer.ItemInHandRendererMixin;
import dev.xcolorful.customgun.client.resource.instance.assets.GunDisplayInstance;
import dev.xcolorful.customgun.client.sound.SoundPlayManager;
import dev.xcolorful.customgun.client.util.ClientRenderHelper;
import dev.xcolorful.customgun.client.util.ClientRenderProfiler;
import dev.xcolorful.customgun.core.api.event.EventType;
import dev.xcolorful.customgun.core.api.event.IEvent;
import dev.xcolorful.customgun.core.api.event.IEventHandler;
import dev.xcolorful.customgun.core.api.item.IAnimationItem;
import dev.xcolorful.customgun.core.api.item.IGun;
import dev.xcolorful.customgun.core.api.item.animation.IAnimationItemGetter;
import dev.xcolorful.customgun.core.config.GunConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * 原模组把逻辑移到了前置模组，从而绑架了移植
 * <ul>
 *     <li>一个跨版本的模组不能引入跨版本能力更弱的模组作为依赖</li>
 * </ul>
 */
public class FirstPersonRender implements IEventHandler {
    private static class FirstPersonRenderHolder {
        private static final FirstPersonRender INSTANCE = new FirstPersonRender();
    }
    public static FirstPersonRender get() {
        return FirstPersonRenderHolder.INSTANCE;
    }
    protected FirstPersonRender() {}

    @Override public String getEventHandlerName() {
        return this.getClass().getName();
    }
    @Override
    public void handleEvent(EventType eventType, IEvent event) {
        if (eventType == EventType.RENDER_HAND_EVENT) {
            final long profEntry = ClientRenderProfiler.begin();
            onRenderHand((IRenderHandEvent) event);
            ClientRenderProfiler.end(ClientRenderProfiler.ENTRY, profEntry);
        } else {
            onReceiveWrongEvent(eventType);
        }
    }

    private AnimStateMachine<?> lastStateMachine = null;

    private void onRenderHand(IRenderHandEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;

        if (IrisCompat.isTranslucentHandPass()) return;

        if (event.getHand() == InteractionHand.OFF_HAND) {
            // 渲染副手的分支
            ItemStack animationItem = KeepingItemRenderer.cgc$getRenderer().cgc$getCurrentItem();
            if (IAnimationItemGetter.fromItemStack(animationItem) != null) {
                /*
                当主手有动画物品时，取消副手渲染
                 */
                event.setCanceled(true);
            }
            return;
        }

        /**
         * 事件给的是被延长渲染修改过后的物品，不是玩家实际手持的
         * <ul>
         *     <li>[1.20.1, 26.3) {@link ItemInHandRendererMixin#cgc$cancelEquippedProgress} 把 keepItem 设置到 mainHandItem </li>
         *     <li>[26.3, ) {@link FirstPersonHandsAndItemsMixin#cgc$cancelEquippedProgress} 同理</li>
         *     <li>因此事件里预期拿到的是改写后的物品</li>
         * </ul>
         */
        ItemStack animationItem = event.getItemStack();

        /**
         * 原模组移除了对{@link IGun}的限制，见 #62 Arm-render-fix.md
         * <br>
         * 目前默认有{@link IAnimateGeoItemRenderer}的物品一定实现IAnimationItem，也就是下面用到的{@link IAnimationItem#switchItemNeedReset}不写在{@link IAnimateGeoItemRenderer}
         * <br>
         * 是否真的能渲染由下面的{@link IAnimateGeoItem#cgc$getCustomRenderer(ItemStack)}把关
         */
        @Nullable IAnimationItem iAnimationItem = IAnimationItemGetter.fromItemStack(animationItem);
        if (iAnimationItem == null) return;

        // 获取 TransformType
        ItemDisplayContext transformType = event.getHand() == InteractionHand.MAIN_HAND ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND : ItemDisplayContext.FIRST_PERSON_LEFT_HAND;

        // 渲染相关内容整理到物品的IClientItemExtensions了，这个接口有待进一步抽象
        @Nullable IAnimateGeoItemRenderer<?, ?> renderer = IAnimateGeoItem.cgc$getCustomRenderer(animationItem);
        if (renderer == null) return;

        // 如果旧的状态机已经不再使用且未正常退出，使其静默退出
        AnimStateMachine<?> stateMachine = renderer.getStateMachine(animationItem);
        if (stateMachine != this.lastStateMachine) {
            if (this.lastStateMachine != null && this.lastStateMachine.isInitialized()) {
                this.lastStateMachine.exit();
            }

            this.lastStateMachine = stateMachine;
        }

        // 物品处于后台时，阻止状态机初始化
        if (!iAnimationItem.switchItemNeedReset(player.getMainHandItem(), animationItem) && renderer.needReInit(animationItem)) {
            renderer.tryInit(animationItem, player, event.getPartialTick());

            @Nullable GunDisplayInstance gunDisplayInstance = ClientResourceApi.getGunDisplayInstance(animationItem);
            if (gunDisplayInstance != null) {
                SoundPlayManager.get().stopMainTrackSound();
                SoundPlayManager.get().playClientSound(gunDisplayInstance.getGunSound(GunSoundType.DRAW_SOUND),
                        1.0f, 1.0f,
                        player, false,
                        GunConfig.DEFAULT_GUN_OTHER_SOUND_DISTANCE.get(),
                        true, SoundConfig.DEFAULT_SOUND_CONCURRENCY_LIMIT.get(),
                        true);
            }
        }

        // 防止内存泄漏
        // 26.2 MultiBufferSource 已移除，endBatch 机制不复存在，由 SubmitNodeCollector 统一提交
//        IrisCompat.endBatch(mc.renderBuffers().bufferSource());

        renderer.renderFirstPerson(event.getPoseStack(),
                event,
                transformType,
                event.getPackedLight(),
                event.getPartialTick(),
                player, animationItem);
        event.setCanceled(true);
    }
}
