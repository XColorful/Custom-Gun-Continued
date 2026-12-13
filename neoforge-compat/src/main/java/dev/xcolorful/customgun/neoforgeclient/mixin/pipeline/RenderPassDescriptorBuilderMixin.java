package dev.xcolorful.customgun.neoforgeclient.mixin.pipeline;

import com.mojang.renderpearl.api.commands.RenderPassDescriptor;
import com.mojang.renderpearl.api.pipeline.RenderPassLayout;
import dev.xcolorful.customgun.neoforgeclient.minecraft.stencil.StencilRenderPassLayouts;
import org.jetbrains.annotations.ApiStatus;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * <ul>
 *     <li>26.4 的 {@link RenderPassDescriptor.Builder} 在添加附件时就校验格式，晚于这里的替换就会直接抛异常</li>
 *     <li>在真正添加前把 layout 换成与实际附件匹配的 stencil 变体，后续校验与 pass 创建都使用同一份格式</li>
 * </ul>
 */
@ApiStatus.AvailableSince("26.4")
@Mixin(RenderPassDescriptor.Builder.class)
public abstract class RenderPassDescriptorBuilderMixin {

    @Shadow
    @Final
    @Mutable
    private RenderPassLayout layout;

    @Shadow
    @Final
    private java.util.List<RenderPassDescriptor.Attachment> attachments;

    @Inject(
            method = "withAttachment(Lcom/mojang/renderpearl/api/commands/RenderPassDescriptor$Attachment;)V",
            at = @At("HEAD")
    )
    private void cgc$upgradeLayoutForStencil(RenderPassDescriptor.Attachment attachment, CallbackInfo ci) {
        this.layout = StencilRenderPassLayouts.forAttachment(
                this.layout,
                this.attachments.size(),
                attachment.textureView().texture().getFormat()
        );
    }
}
