package dev.xcolorful.customgun.client.mixin.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.xcolorful.customgun.client.compat.itemphysic.ItemPhysicCompatAddon;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.jetbrains.annotations.ApiStatus;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/*
为了跨版本提前知道 ItemPhysic 1.21.10+（render state 存 yRot）的移植方式，添加此类作为占位符
 */
/**
 * 提交阶段取回掉落物实体 id，[1.21.10, )
 * <ul>
 *     <li>实体渲染拆成「抽取 render state → 提交 state」两段后，抽取与提交不再紧邻</li>
 *     <li>在这里按 render state 取回抽取期记下的实体 id，保证 {@link ItemPhysicCompatAddon} 的朝向冻结按实体生效</li>
 *     <li>不注入 {@code ItemEntityRenderer.submit}：ItemPhysic 也注入在它的 HEAD，回调顺序不可依赖</li>
 * </ul>
 */
@ApiStatus.AvailableSince("1.21.10")
@Mixin(EntityRenderDispatcher.class)
public class EntityRenderDispatcherItemPhysicMixin {

    @Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;Lnet/minecraft/client/renderer/state/level/CameraRenderState;DDDLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;)V",
            at = @At("HEAD"))
    private void cgc$captureSubmittingItemEntity(EntityRenderState state,
                                                 CameraRenderState camera,
                                                 double x, double y, double z,
                                                 PoseStack poseStack,
                                                 SubmitNodeCollector collector,
                                                 CallbackInfo ci) {
        if (state instanceof ItemEntityRenderState itemState) {
            ItemPhysicCompatAddon.captureSubmitting(itemState);
        }
    }
}
