package dev.xcolorful.customgun.neoforgeclient.mixin.renderer;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.renderpearl.backend.opengl.GlStateManager;
import org.jetbrains.annotations.ApiStatus;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL33C;
import org.spongepowered.asm.mixin.Mixin;

/**
 * [26.4, )
 * 修正 OpenGL Emulated 路径的 combined depth-stencil 附件绑定
 * <ul>
 *     <li>逻辑与 {@link GlDirectStateAccessCoreDepthStencilMixin} 相同</li>
 *     <li>用于没有 {@code GL_ARB_direct_state_access} 的环境</li>
 * </ul>
 */
@ApiStatus.AvailableSince("26.4")
@Mixin(targets = "com.mojang.renderpearl.backend.opengl.DirectStateAccess$Emulated", remap = false)
public abstract class GlDirectStateAccessEmulatedDepthStencilMixin {

    @WrapMethod(method = "bindFrameBufferTextures", remap = false)
    private void cgc$bindCombinedDepthStencil(int fbo, int[] color, int[] colorMipLevels,
                                              int depth, int depthMipLevel, int stencil, int stencilMipLevel,
                                              int bindSlot, Operation<Void> original) {
        if (depth == 0 || depth != stencil) {
            original.call(fbo, color, colorMipLevels, depth, depthMipLevel, stencil, stencilMipLevel, bindSlot);
            return;
        }

        GlStateManager stateManager = ((GlDirectStateAccessAccessor) this).cgc$stateManager();
        int tempBindSlot = bindSlot == 0 ? 36009 : bindSlot;
        int oldFbo = stateManager.getFrameBuffer(tempBindSlot);
        stateManager._glBindFramebuffer(tempBindSlot, fbo);
        for (int i = 0; i < color.length; i++) {
            GL33C.glFramebufferTexture2D(tempBindSlot, 36064 + i, 3553, color[i], colorMipLevels[i]);
        }
        GL33C.glFramebufferTexture2D(tempBindSlot, GL30.GL_DEPTH_STENCIL_ATTACHMENT, 3553, depth, depthMipLevel);
        if (bindSlot == 0) {
            stateManager._glBindFramebuffer(tempBindSlot, oldFbo);
        }
    }
}
