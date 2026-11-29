package dev.xcolorful.customgun.client.mixin.model;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * {@code getParentModel()} 声明在 {@link RenderLayer}，继承类上不能直接 {@code @Shadow}，
 * 这里用 accessor 把它暴露给 {@code ItemInHandLayerMixin}。
 */
@Mixin(RenderLayer.class)
public interface RenderLayerAccessor {

    @Invoker("getParentModel")
    EntityModel<?> cgc$getParentModel();
}
