package dev.xcolorful.customgun.neoforgeclient.mixin.renderer;

import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.backend.vulkan.VulkanConst;
import com.mojang.renderpearl.backend.vulkan.VulkanGpuTextureView;
import dev.xcolorful.customgun.neoforgeclient.minecraft.render.VulkanDepthSampleView;
import org.jetbrains.annotations.ApiStatus;
import org.lwjgl.vulkan.VK10;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * [26.4, )
 * 按采样标记收窄 Vulkan 纹理视图的 aspectMask
 * <ul>
 *     <li>渲染通道附件视图需要 combined depth-stencil 的 DEPTH 与 STENCIL aspect</li>
 *     <li>sampler 采样要求单 aspect</li>
 *     <li>采样视图沿用双 aspect 时，光影包读不到正确深度</li>
 *     <li>{@link VulkanDepthSampleView} 标记置位时只把 aspectMask 收窄为 DEPTH</li>
 *     <li>标记由上层在创建采样侧深度视图期间设置</li>
 * </ul>
 */
@ApiStatus.AvailableSince("26.4")
@Mixin(VulkanGpuTextureView.class)
public abstract class VulkanGpuTextureViewAspectMixin {

    @Redirect(
            method = "<init>",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/mojang/renderpearl/backend/vulkan/VulkanConst;formatAspectMask(Lcom/mojang/renderpearl/api/GpuFormat;)I"
            )
    )
    private static int cgc$depthOnlySampleAspect(GpuFormat format) {
        int mask = VulkanConst.formatAspectMask(format);
        if (VulkanDepthSampleView.isDepthOnlyView() && format.hasDepthAspect() && format.hasStencilAspect()) {
            return VK10.VK_IMAGE_ASPECT_DEPTH_BIT;
        }
        return mask;
    }
}
