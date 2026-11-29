package dev.xcolorful.customgun.client.mixin.compat;

import dev.xcolorful.customgun.CustomGun;
import dev.xcolorful.customgun.core.api.item.gun.IGunGetter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.lang.reflect.Method;

/**
 * Entity Model Features 兼容：让 FA 玩家包把挂着副手枪械的手臂当作空手
 * <ul>
 *     <li>FA 判断「手里有东西」只用 {@code is_holding_item_left/right}，即 {@code getItemInHand(hand)} 非空，与 {@code HumanoidModel.ArmPose} 无关</li>
 *     <li>副手枪械由 {@code HumanoidOffhandRender} 挂在背后，并不在手上；原版姿态改成 EMPTY 只影响原版模型，压不住 FA 的持物抬臂</li>
 *     <li>这里对副手返回 false，FA 的 {@code var.lequip} 归零，该手臂保留普通摆动</li>
 * </ul>
 * 目标类来自可选的 EMF，未安装时该 mixin 不会被应用
 * <ul>
 *     1.20.2 / 1.20.4 的 EMF 停在 3.0.x
 *     <li>{@code isHoldingItem} 在 {@code EMFAnimationEntityContext}，而不是 1.20.1 的 {@code EMFMath}</li>
 *     <li>当前实体用公开的 {@code getEMFEntity()} 取，其实现直接转调私有 {@code emfEntity()}，与 {@code isHoldingItem} 内部取值一致</li>
 * </ul>
 */
@Pseudo
@Mixin(targets = "traben.entity_model_features.models.animation.EMFAnimationEntityContext", remap = false)
public class EMFMathMixin {

    @Unique
    private static Method cgc$emfEntityAccessor;
    @Unique
    private static boolean cgc$emfEntityAccessorMissing;

    @Inject(method = "isHoldingItem", at = @At("HEAD"), cancellable = true, remap = false)
    private static void cgc$stowedGunCountsAsEmptyHand(boolean right, CallbackInfoReturnable<Boolean> cir) {
        LivingEntity livingEntity = cgc$currentLivingEntity();
        if (livingEntity == null) return;

        // 与 EMFAnimationEntityContext#isHoldingItem 一致：right 表示右手臂，而不是主手
        boolean rightHanded = livingEntity.getMainArm() == HumanoidArm.RIGHT;
        InteractionHand hand = right == rightHanded ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        if (hand != InteractionHand.OFF_HAND) return;
        if (IGunGetter.fromItemStack(livingEntity.getItemInHand(hand)) == null) return;

        cir.setReturnValue(false);
    }

    private static LivingEntity cgc$currentLivingEntity() {
        if (cgc$emfEntityAccessorMissing) return null;
        try {
            Method accessor = cgc$emfEntityAccessor;
            if (accessor == null) {
                accessor = Class.forName("traben.entity_model_features.models.animation.EMFAnimationEntityContext", false,
                        EMFMathMixin.class.getClassLoader()).getMethod("getEMFEntity");
                cgc$emfEntityAccessor = accessor;
            }
            return accessor.invoke(null) instanceof LivingEntity livingEntity ? livingEntity : null;
        } catch (ReflectiveOperationException e) {
            // mixin 能应用就说明 EMF 在，走到这里通常意味着 EMF 挪了 getEMFEntity
            cgc$emfEntityAccessorMissing = true;
            CustomGun.LOGGER.warn("EMF offhand gun compat disabled: EMFAnimationEntityContext#getEMFEntity is unavailable", e);
            return null;
        }
    }
}
