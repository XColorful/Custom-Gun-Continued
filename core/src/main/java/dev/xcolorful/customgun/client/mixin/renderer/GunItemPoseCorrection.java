package dev.xcolorful.customgun.client.mixin.renderer;

import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.xcolorful.customgun.client.input.player.DebugKey;
import dev.xcolorful.customgun.client.mixin.model.RenderLayerAccessor;
import dev.xcolorful.customgun.client.util.ClientRenderHelper;
import dev.xcolorful.customgun.client.util.ClientRenderUtils;
import dev.xcolorful.customgun.core.api.item.gun.IGunGetter;
import dev.xcolorful.customgun.core.item.gun.GunItem;
import dev.xcolorful.customgun.core.util.EntityUtils;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandLayer.class)
public class GunItemPoseCorrection {

    /**
     * 抵消原版应用 {@link GunItem#getArmPose} 后给持械手加的偏移
     * <ul>
     *     <li>原版弩靠 {@code crossbow.json} 的 {@code display.thirdperson_righthand} 把这段常量转回来</li>
     *     <li>枪械模型没有这一层，常量会原样变成枪口的左右/上下偏差</li>
     *     <li>手臂姿态已由 {@link ItemInHandLayer} 在 {@code ItemStackRenderState#submit} 之前写进 {@link PoseStack}</li>
     *     <li>所以在 {@code ItemStackRenderState#submit} 调用点按当前手臂的 x/y/z 补一个反向旋转；用实时值计算，任意视角俯仰下都精确</li>
     *     <li>条件只看「这只手是否处于 CROSSBOW_HOLD」，不限定实体类型</li>
     *     <li>任何实体的持械手只要被原版摆成该姿态，修正都成立；非该姿态的实体不会被误转</li>
     * </ul>
     * <ul>
     *     用 {@link Inject} 而不是 {@link Redirect}
     *     <li>只读参数、只改 {@link PoseStack}，不替换渲染调用</li>
     *     <li>可以和其它 mod 的 {@link Redirect} / {@link WrapOperation} 共存</li>
     * </ul>
     * 仅修正 {@link HumanoidModel.ArmPose#CROSSBOW_HOLD}，同 {@link GunItem#getArmPose}
     * <ul>
     *     1.21.4 起 render state 化
     *     1.21.10 起改为提交阶段
     *     <li>{@code renderArmWithItem} 改为 {@code submitArmWithItem}，不再收到 {@link LivingEntity} / {@link ItemStack}，改为 {@link ArmedEntityRenderState} + {@link ItemStackRenderState}</li>
     *     <li>{@link ItemStackRenderState} 不暴露原始 {@link ItemStack}，这里按实体 id 找回实体再查手持物品</li>
     *     <li>手臂姿态改从 {@link ArmedEntityRenderState#leftArmPose} / {@link ArmedEntityRenderState#rightArmPose} 读取</li>
     *     <li>{@link SubmitNodeCollector} 在 {@code submit} 时复制当时的 {@link PoseStack}，所以注入点改到 {@code ItemStackRenderState#submit}</li>
     * </ul>
     */
    @Inject(method = "submitArmWithItem(Lnet/minecraft/client/renderer/entity/state/ArmedEntityRenderState;Lnet/minecraft/client/renderer/item/ItemStackRenderState;Lnet/minecraft/world/entity/HumanoidArm;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;I)V",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V"))
    private void cgc$renderItemWithGunItemPoseCorrection(ArmedEntityRenderState renderState,
                                                         ItemStackRenderState itemStackRenderState,
                                                         HumanoidArm arm,
                                                         PoseStack poseStack,
                                                         SubmitNodeCollector nodeCollector,
                                                         int packedLight,
                                                         CallbackInfo ci) {
        @Nullable LivingEntity livingEntity = ClientRenderUtils.RenderState.getLivingEntity(renderState);
        if (livingEntity == null) return;

        ItemStack itemStack = EntityUtils.getItemHeldByArm(livingEntity, arm);
        if ( // 手持枪械检查
                itemStack.isEmpty()
                || IGunGetter.fromItemStack(itemStack) == null
                || !DebugKey.enableGunItemPoseCorrection
        ) return;

        EntityModel<?> parentModel = ((RenderLayerAccessor) (Object) this).cgc$getParentModel();
        if (!(parentModel instanceof HumanoidModel<?> humanoidModel)) return;

        boolean leftHand = arm == HumanoidArm.LEFT;
        HumanoidModel.ArmPose armPose = leftHand ?
                renderState.leftArmPose : renderState.rightArmPose;

        if (armPose == HumanoidModel.ArmPose.CROSSBOW_HOLD) {
            cgc$applyCrossbowHoldCorrection(poseStack,
                    leftHand ? humanoidModel.leftArm : humanoidModel.rightArm,
                    leftHand);
        }
    }

    private static final float cgc$CROSSBOW_HOLD_YAW = 0.3F;
    private static final float cgc$CROSSBOW_HOLD_PITCH = 0.1F;

    /**
     * 抵消原版 {@code CROSSBOW_HOLD} 给持械手加的常量（yRot ∓0.3，xRot +0.1）
     */
    private static void cgc$applyCrossbowHoldCorrection(PoseStack poseStack,
                                                        ModelPart arm,
                                                        boolean leftHand) {
        // 右主手 yRot = -0.3 + head.yRot，左主手 +0.3 + head.yRot；两者 xRot 都含 +0.1
        float yaw = leftHand ? -cgc$CROSSBOW_HOLD_YAW : cgc$CROSSBOW_HOLD_YAW;

        Quaternionf armRotation = new Quaternionf().rotationZYX(arm.zRot, arm.yRot, arm.xRot);
        Quaternionf correctedArm = new Quaternionf().rotationZYX(arm.zRot, arm.yRot + yaw, arm.xRot - cgc$CROSSBOW_HOLD_PITCH);
        Quaternionf correction = new Quaternionf(armRotation).invert().mul(correctedArm);

        // 此时 PoseStack 已含 ItemInHandLayer 的 Rx(-90°)·Ry(180°)，把修正换算到该坐标系
        Quaternionf handToItem = new Quaternionf()
                .rotationX(-(float) Math.PI / 2F)
                .rotateY((float) Math.PI);
        correction = new Quaternionf(handToItem).invert().mul(correction).mul(handToItem);

        ClientRenderHelper.rotate(poseStack, correction);
    }
}
