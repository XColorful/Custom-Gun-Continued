package dev.xcolorful.customgun.neoforgeclient.mixin.renderer;

import com.mojang.renderpearl.backend.vulkan.VulkanRenderPipeline;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * <ul>
 *     <li>{@code StencilTest.PerFace} 的 reference/compareMask/writeMask 都是 byte</li>
 *     <li>传到 Vulkan 时 0xFE/0xFF 会符号扩展成 0xFFFFFFFE/0xFFFFFFFF</li>
 *     <li>模板值只有 8 位，reference 不做截断会让 EQUAL 254 永远失败（目镜模板的准心正好用 254）</li>
 *     <li>三个字段统一还原成无符号 8 位</li>
 * </ul>
 */
@Mixin(VulkanRenderPipeline.class)
public abstract class VulkanRenderPipelineMixin {

    @ModifyArg(
            method = "setupStencilState",
            at = @At(value = "INVOKE", target = "Lorg/lwjgl/vulkan/VkStencilOpState;compareMask(I)Lorg/lwjgl/vulkan/VkStencilOpState;"),
            index = 0
    )
    private static int cgc$unsignedCompareMask(int mask) {
        return mask & 0xFF;
    }

    @ModifyArg(
            method = "setupStencilState",
            at = @At(value = "INVOKE", target = "Lorg/lwjgl/vulkan/VkStencilOpState;writeMask(I)Lorg/lwjgl/vulkan/VkStencilOpState;"),
            index = 0
    )
    private static int cgc$unsignedWriteMask(int mask) {
        return mask & 0xFF;
    }

    @ModifyArg(
            method = "setupStencilState",
            at = @At(value = "INVOKE", target = "Lorg/lwjgl/vulkan/VkStencilOpState;reference(I)Lorg/lwjgl/vulkan/VkStencilOpState;"),
            index = 0
    )
    private static int cgc$unsignedReference(int reference) {
        return reference & 0xFF;
    }
}
