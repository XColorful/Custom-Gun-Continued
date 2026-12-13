package dev.xcolorful.customgun.neoforgeclient.mixin.pipeline;

import com.mojang.blaze3d.pipeline.PipelineCache;
import dev.xcolorful.customgun.neoforgeclient.minecraft.stencil.StencilRenderPassLayouts;
import net.minecraft.client.renderer.ShaderManager;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import org.jetbrains.annotations.ApiStatus;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.stream.Stream;

/**
 * <ul>
 *     <li>主目标开模板后，主通道会用 stencil 变体 layout</li>
 *     <li>这里在原有的静态/动态预编译列表上追加对应的变体管线</li>
 *     <li>从而避免进入世界后的第一帧现场编译大量管线造成卡顿</li>
 * </ul>
 */
@ApiStatus.AvailableSince("26.4")
@Mixin(RenderPipelines.class)
public abstract class RenderPipelinesMixin {

    @Inject(method = "staticPipelinesToPrecompile", at = @At("RETURN"), cancellable = true)
    private static void cgc$addStencilVariants(CallbackInfoReturnable<Stream<PipelineCache.Key>> cir) {
        cir.setReturnValue(StencilRenderPassLayouts.precompileVariants(cir.getReturnValue()));
    }

    @Inject(method = "dynamicPipelinesToPrecompile", at = @At("RETURN"), cancellable = true)
    private static void cgc$addDynamicStencilVariants(
            ShaderManager.PipelineCompilationContext context,
            CallbackInfoReturnable<Stream<PipelineCache.Key>> cir
    ) {
        cir.setReturnValue(StencilRenderPassLayouts.precompileVariants(cir.getReturnValue()));
    }
}
