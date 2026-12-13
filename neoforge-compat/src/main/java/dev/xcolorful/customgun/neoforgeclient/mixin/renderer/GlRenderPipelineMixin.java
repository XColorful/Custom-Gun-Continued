package dev.xcolorful.customgun.neoforgeclient.mixin.renderer;

import com.mojang.renderpearl.api.pipeline.StencilTest;
import com.mojang.renderpearl.backend.opengl.GlRenderPipeline;
import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.Nullable;
import org.lwjgl.opengl.GL33C;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * [26.4, )
 * <ul>
 *     <li>OpenGL 后端只设置了 glStencilFunc/Op/Mask，从未开启 GL_STENCIL_TEST，模板测试在 GL 下等于完全关闭</li>
 *     <li>这里按管线是否带模板测试同步开关，开关只影响模板管线（原版没有管线使用模板）</li>
 * </ul>
 */
@ApiStatus.AvailableSince("26.4")
@Mixin(GlRenderPipeline.class)
public abstract class GlRenderPipelineMixin {

    @Shadow
    @Final
    private @Nullable StencilTest stencilTest;

    @Inject(method = "bind", at = @At("HEAD"))
    private void cgc$setStencilTestEnabled(CallbackInfo ci) {
        if (this.stencilTest != null) {
            GL33C.glEnable(GL33C.GL_STENCIL_TEST);
        } else {
            GL33C.glDisable(GL33C.GL_STENCIL_TEST);
        }
    }

    /**
     * <ul>
     *     <li>{@code StencilTest.PerFace#reference} 是 byte</li>
     *     <li>GL 会把 glStencilFuncSeparate 的 ref 钳到 [0, 2^s-1]</li>
     *     <li>直接传 -2（0xFE）会被钳成 0，EQUAL 0 于是在整个模板缓冲上通过</li>
     *     <li>Vulkan 取低 8 位，没有这个问题</li>
     *     <li>这里只把 GL 的参考值还原成无符号 8 位</li>
     * </ul>
     */
    @ModifyArg(
            method = "setupStencilState",
            at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL33C;glStencilFuncSeparate(IIII)V"),
            index = 2
    )
    private static int cgc$unsignedStencilReference(int reference) {
        return reference & 0xFF;
    }
}
