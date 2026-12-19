package dev.xcolorful.customgun.neoforgeclient.mixin.renderer;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.renderpearl.backend.opengl.DirectStateAccess;
import org.jetbrains.annotations.ApiStatus;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * [26.4, )
 * 修正 OpenGL {@code copyTextureToTexture} 的 FBO 绑定参数错位
 * <ul>
 *     <li>{@code renderpearl} 误用了 6 参 {@code bindFrameBufferTextures} 重载，包含 {@code fbo}、{@code color}、{@code depth}、{@code stencil}</li>
 *     <li>随后是 {@code mipLevel} 与 {@code bindSlot}</li>
 *     <li>第 4 参本应是 {@code stencil}，调用处传了 {@code depthMipLevel=0}</li>
 *     <li>第 5 参本应是 {@code mipLevel}，调用处传了 stencil 纹理 ID</li>
 *     <li>depth-only 纹理没有 stencil 时第 5 参为 0，问题被掩盖</li>
 *     <li>combined 格式下纹理 ID 被当作 mip level</li>
 *     <li>这会产生 {@code GL_INVALID_VALUE <level> is invalid}</li>
 *     <li>FBO 不完整后，blit 抛错并导致崩溃</li>
 *     <li>这里改调 8 参重载，depth 与 stencil 使用正确 ID 和 level 0</li>
 * </ul>
 */
@ApiStatus.AvailableSince("26.4")
@Mixin(targets = "com.mojang.renderpearl.backend.opengl.GlCommandEncoder", remap = false)
public abstract class GlCopyTextureDepthStencilMixin {

    @WrapOperation(
            method = "copyTextureToTexture",
            remap = false,
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/mojang/renderpearl/backend/opengl/DirectStateAccess;bindFrameBufferTextures(IIIIII)V"
            )
    )
    private static void cgc$bindCopyTextures(DirectStateAccess dsa, int fbo, int color, int depth,
                                             int misplacedStencil, int misplacedStencilMipLevel, int bindSlot,
                                             Operation<Void> original) {
        // 6 参重载的第 5 参在原调用里实际承载的是 stencil ID
        dsa.bindFrameBufferTextures(fbo, new int[]{color}, new int[]{0}, depth, 0,
                misplacedStencilMipLevel, 0, bindSlot);
    }
}
