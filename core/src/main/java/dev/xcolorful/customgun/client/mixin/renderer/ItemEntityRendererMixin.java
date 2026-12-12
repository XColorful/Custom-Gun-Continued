package dev.xcolorful.customgun.client.mixin.renderer;

import dev.xcolorful.customgun.client.compat.itemphysic.ItemPhysicLegacyCompat;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.world.entity.item.ItemEntity;
import org.jetbrains.annotations.ApiStatus;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/*
为了跨版本提前知道ItemPhysic [1.21.4, 1.21.10) 特定旧版本的移植方式，添加此类作为占位符
 */
/**
 * 记录当前正在渲染的掉落物实体，供 {@link ItemPhysicLegacyCompat} 按实体冻结地面朝向
 * <ul>
 *     <li>1.21.4 起实体渲染拆成「抽取 render state → 渲染 state」两步</li>
 *     <li>抽取与随后的渲染在同一帧、同一线程内紧邻执行，所以这里记下的实体就是下一步要渲染的那一个</li>
 * </ul>
 */
//@Deprecated(since = "1.21.10")
@ApiStatus.AvailableSince("1.21.4")
@Mixin(ItemEntityRenderer.class)
public class ItemEntityRendererMixin {

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/item/ItemEntity;Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;F)V",
            at = @At("TAIL"))
    private void cgc$captureItemEntity(ItemEntity entity,
                                       ItemEntityRenderState state,
                                       float partialTick,
                                       CallbackInfo ci) {
        ItemPhysicLegacyCompat.captureItemEntity(entity);
    }
}
