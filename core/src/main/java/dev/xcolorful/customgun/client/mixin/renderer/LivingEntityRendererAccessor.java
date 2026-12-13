package dev.xcolorful.customgun.client.mixin.renderer;

import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

/**
 * <ul>
 *     <li>第一人称手臂盔甲要从渲染层里取 {@code HumanoidArmorLayer}</li>
 *     <li>复用它的 {@code getArmorResource}（含 Forge 纹理 hook）来解析盔甲贴图</li>
 *     <li>[1.21.4, ) 起改用 {@link EntityRenderDispatcherAccessor}</li>
 * </ul>
 */
//@Deprecated(since = "1.21.4")
@Mixin(LivingEntityRenderer.class)
public interface LivingEntityRendererAccessor {

    @Accessor("layers")
    List<RenderLayer<?, ?>> cgc$getLayers();
}
