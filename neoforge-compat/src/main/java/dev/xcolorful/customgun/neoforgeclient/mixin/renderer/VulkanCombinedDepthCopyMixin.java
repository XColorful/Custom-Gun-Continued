package dev.xcolorful.customgun.neoforgeclient.mixin.renderer;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.backend.vulkan.VulkanCommandEncoder;
import com.mojang.renderpearl.backend.vulkan.VulkanGpuTexture;
import org.jetbrains.annotations.ApiStatus;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.VK10;
import org.lwjgl.vulkan.VK12;
import org.lwjgl.vulkan.VkCommandBuffer;
import org.lwjgl.vulkan.VkImageCopy;
import org.lwjgl.vulkan.VkImageSubresourceLayers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/**
 * [26.4, )
 * 按 aspect 拆分 Vulkan combined depth-stencil 纹理拷贝
 * <ul>
 *     <li>{@code renderpearl} 直接把 aspectMask 填进 {@code vkCmdCopyImage}</li>
 *     <li>主目标开模板后，深度纹理为 {@code D32_FLOAT_S8_UINT}，该格式的 aspectMask 是 DEPTH 与 STENCIL 的组合</li>
 *     <li>Vulkan 的单次拷贝只允许一个 aspect</li>
 *     <li>这里对同格式组合纹理分别拷贝 DEPTH 与 STENCIL</li>
 *     <li>其余格式保持原路径</li>
 * </ul>
 */
@ApiStatus.AvailableSince("26.4")
@Mixin(VulkanCommandEncoder.class)
public abstract class VulkanCombinedDepthCopyMixin {

    @Shadow
    protected abstract VkCommandBuffer commandBuffer();

    @Shadow
    protected abstract void memoryBarrier(MemoryStack stack);

    @WrapMethod(method = "copyTextureToTexture")
    private void cgc$copyCombinedDepthByAspect(GpuTexture source, GpuTexture destination, int mipLevel,
                                               int dstX, int dstY, int srcX, int srcY, int width, int height,
                                               Operation<Void> original) {
        if (!(source instanceof VulkanGpuTexture src) || !(destination instanceof VulkanGpuTexture dst)
                || source.getFormat() != destination.getFormat()
                || !source.getFormat().hasDepthAspect() || !source.getFormat().hasStencilAspect()) {
            original.call(source, destination, mipLevel, dstX, dstY, srcX, srcY, width, height);
            return;
        }

        VkCommandBuffer command = this.commandBuffer();
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkImageCopy.Buffer region = VkImageCopy.calloc(1, stack);
            region.srcOffset().set(srcX, srcY, 0);
            region.dstOffset().set(dstX, dstY, 0);
            region.extent().set(width, height, 1);
            VkImageSubresourceLayers srcSubresource = region.srcSubresource();
            VkImageSubresourceLayers dstSubresource = region.dstSubresource();
            srcSubresource.mipLevel(mipLevel).baseArrayLayer(0).layerCount(1);
            dstSubresource.mipLevel(mipLevel).baseArrayLayer(0).layerCount(1);

            srcSubresource.aspectMask(VK10.VK_IMAGE_ASPECT_DEPTH_BIT);
            dstSubresource.aspectMask(VK10.VK_IMAGE_ASPECT_DEPTH_BIT);
            VK12.vkCmdCopyImage(command, src.vkImage(), VK10.VK_IMAGE_LAYOUT_GENERAL,
                    dst.vkImage(), VK10.VK_IMAGE_LAYOUT_GENERAL, region);
            srcSubresource.aspectMask(VK10.VK_IMAGE_ASPECT_STENCIL_BIT);
            dstSubresource.aspectMask(VK10.VK_IMAGE_ASPECT_STENCIL_BIT);
            VK12.vkCmdCopyImage(command, src.vkImage(), VK10.VK_IMAGE_LAYOUT_GENERAL,
                    dst.vkImage(), VK10.VK_IMAGE_LAYOUT_GENERAL, region);

            this.memoryBarrier(stack);
        }
    }
}
