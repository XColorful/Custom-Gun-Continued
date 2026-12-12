package dev.xcolorful.customgun.client.mixin.renderer;

import dev.xcolorful.customgun.client.compat.itemphysic.ItemPhysicCompatAddon;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.world.entity.item.ItemEntity;
import org.jetbrains.annotations.ApiStatus;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/*
为了跨版本提前知道 ItemPhysic 1.21.4+（render state 存 yRot）的移植方式，添加此类作为占位符
 */
/**
 * 抽取阶段记录「render state → 掉落物实体 id」，供 {@link ItemPhysicCompatAddon} 按实体冻结地面朝向
 * <ul>
 *     <li>实体渲染拆成「抽取 render state → 渲染/提交 state」两步，这里在抽取末尾记录 state 与实体 id 的对应</li>
 *     <li>[1.21.4, 1.21.10) 抽取与渲染紧邻，直接写 {@link ItemPhysicCompatAddon#captureItemEntity(ItemEntity)}</li>
 *     <li>[1.21.10, ) 抽取与提交分离，只记录 state → 实体 id，提交阶段由 {@link EntityRenderDispatcherItemPhysicMixin} 取回</li>
 * </ul>
 */
@ApiStatus.AvailableSince("1.21.4")
@Mixin(ItemEntityRenderer.class)
public class ItemEntityRendererMixin {

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/item/ItemEntity;Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;F)V",
            at = @At("TAIL"))
    private void cgc$captureItemEntity(ItemEntity entity,
                                       ItemEntityRenderState state,
                                       float partialTick,
                                       CallbackInfo ci) {
        // [1.21.4, 1.21.10)
        ItemPhysicCompatAddon.captureItemEntity(entity);

        // [1.21.10, )
//        ItemPhysicCompatAddon.captureExtracted(state, entity);
    }
}
