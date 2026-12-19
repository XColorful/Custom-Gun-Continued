package dev.xcolorful.customgun.neoforgeclient.mixin.renderer;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.renderpearl.backend.opengl.GlStateManager;
import org.jetbrains.annotations.ApiStatus;
import org.lwjgl.opengl.ARBDirectStateAccess;
import org.lwjgl.opengl.GL30;
import org.spongepowered.asm.mixin.Mixin;

/**
 * [26.4, )
 * 修正 OpenGL DSA 路径的 combined depth-stencil 附件绑定
 * <ul>
 *     <li>combined depth-stencil 纹理只能挂到 {@code GL_DEPTH_STENCIL_ATTACHMENT}</li>
 *     <li>{@code renderpearl} 把同一张纹理分别挂到深度与模板附件点，这样创建的 FBO 不完整</li>
 *     <li>Iris 的 {@code copyPreHandDepth} 与 {@code copyPreTranslucentDepth} 会因 FBO 不完整崩溃</li>
 *     <li>这里仅在深度与模板指向同一张纹理时改挂组合附件点</li>
 *     <li>depth-only 与 stencil-only 保持原逻辑</li>
 * </ul>
 */
@ApiStatus.AvailableSince("26.4")
@Mixin(targets = "com.mojang.renderpearl.backend.opengl.DirectStateAccess$Core", remap = false)
public abstract class GlDirectStateAccessCoreDepthStencilMixin {

    @WrapMethod(method = "bindFrameBufferTextures", remap = false)
    private void cgc$bindCombinedDepthStencil(int fbo, int[] color, int[] colorMipLevels,
                                              int depth, int depthMipLevel, int stencil, int stencilMipLevel,
                                              int bindSlot, Operation<Void> original) {
        if (depth == 0 || depth != stencil) {
            original.call(fbo, color, colorMipLevels, depth, depthMipLevel, stencil, stencilMipLevel, bindSlot);
            return;
        }

        for (int i = 0; i < color.length; i++) {
            ARBDirectStateAccess.glNamedFramebufferTexture(fbo, 36064 + i, color[i], colorMipLevels[i]);
        }
        ARBDirectStateAccess.glNamedFramebufferTexture(fbo, GL30.GL_DEPTH_STENCIL_ATTACHMENT, depth, depthMipLevel);
        if (bindSlot != 0) {
            GlStateManager stateManager = ((GlDirectStateAccessAccessor) this).cgc$stateManager();
            stateManager._glBindFramebuffer(bindSlot, fbo);
        }
    }
}
