package dev.xcolorful.customgun.neoforgeclient.minecraft.stencil;

import com.mojang.blaze3d.pipeline.PipelineCache;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.pipeline.RenderPassLayout;
import dev.xcolorful.customgun.CustomGun;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPassLayouts;
import org.jetbrains.annotations.ApiStatus;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

/**
 * [26.4, )
 * <ul>
 *     <li>NeoForge 的 {@code ConfigureMainRenderTargetEvent#enableStencil()} 会把主目标深度换成 {@code D32_FLOAT_S8_UINT}</li>
 *     <li>但原版 {@link RenderPassLayouts#COLOR_DEPTH}/{@link RenderPassLayouts#DEPTH_ONLY}/{@link RenderPassLayouts#OIT} 仍固定声明 {@code D32_FLOAT}</li>
 *     <li>而 {@code RenderPassDescriptor.Builder} 会在建 pass 前做严格格式相等校验，主通道直接抛异常</li>
 * </ul>
 * 这里按实际附件格式生成同结构的 stencil 变体 layout：
 * <ul>
 *     <li>只有 depth-only 变成 depth+stencil 的差异会被替换</li>
 *     <li>颜色格式、附件顺序与 subpass 索引都保持不变</li>
 *     <li>仍在使用 {@code D32_FLOAT} 的 PIP/UI/云层等目标不受影响</li>
 * </ul>
 */
@ApiStatus.AvailableSince("26.4")
public final class StencilRenderPassLayouts {

    private static final Map<VariantKey, RenderPassLayout> VARIANTS = new ConcurrentHashMap<>();

    /**
     * 在 {@code RenderPassDescriptor.Builder} 添加附件前调用：若该位置的声明格式是 depth-only、实际附件带模板位，
     * 返回替换后的 layout；否则原样返回。
     */
    @ApiStatus.Internal
    public static RenderPassLayout forAttachment(RenderPassLayout layout, int index, GpuFormat actualFormat) {
        List<GpuFormat> formats = layout.attachmentFormats();
        if (index < 0 || index >= formats.size()) return layout;

        GpuFormat declaredFormat = formats.get(index);
        if (!isStencilUpgrade(declaredFormat, actualFormat)) return layout;

        List<GpuFormat> upgraded = new ArrayList<>(formats);
        upgraded.set(index, actualFormat);
        return variant(layout, upgraded);
    }

    /**
     * 为预编译管线补上 stencil 变体：只处理会直接挂主目标深度的三个原版 layout，
     * 其余 layout 仍按原样预编译。
     */
    @ApiStatus.Internal
    public static Stream<PipelineCache.Key> precompileVariants(Stream<PipelineCache.Key> pipelines) {
        GpuFormat stencilFormat = mainStencilFormat();
        if (stencilFormat == null) return pipelines;

        return pipelines.flatMap(key -> {
            RenderPassLayout layout = key.subpass().renderPassLayout();
            if (layout != RenderPassLayouts.COLOR_DEPTH
                    && layout != RenderPassLayouts.DEPTH_ONLY
                    && layout != RenderPassLayouts.OIT) {
                return Stream.of(key);
            }

            List<GpuFormat> upgraded = upgradeDepthFormats(layout.attachmentFormats(), stencilFormat);
            if (upgraded == null) return Stream.of(key);

            RenderPassLayout variant = variant(layout, upgraded);
            return Stream.of(key, new PipelineCache.Key(key.pipeline(), variant.subpass(key.subpass().index())));
        });
    }

    private static boolean isStencilUpgrade(GpuFormat declaredFormat, GpuFormat actualFormat) {
        return declaredFormat.hasDepthAspect()
                && !declaredFormat.hasStencilAspect()
                && actualFormat.hasDepthAspect()
                && actualFormat.hasStencilAspect();
    }

    private static List<GpuFormat> upgradeDepthFormats(List<GpuFormat> formats, GpuFormat stencilFormat) {
        List<GpuFormat> upgraded = new ArrayList<>(formats.size());
        boolean changed = false;

        for (GpuFormat format : formats) {
            if (format.hasDepthAspect() && !format.hasStencilAspect()) {
                upgraded.add(stencilFormat);
                changed = true;
            } else {
                upgraded.add(format);
            }
        }

        return changed ? upgraded : null;
    }

    private static RenderPassLayout variant(RenderPassLayout base, List<GpuFormat> formats) {
        return VARIANTS.computeIfAbsent(
                new VariantKey(base, List.copyOf(formats)),
                key -> {
                    RenderPassLayout rebuilt = rebuild(key.base(), key.formats());
                    CustomGun.LOGGER.info("CGC stencil: {} -> {}", key.base().name(), key.formats());
                    return rebuilt;
                }
        );
    }

    private static RenderPassLayout rebuild(RenderPassLayout base, List<GpuFormat> formats) {
        RenderPassLayout.Builder builder = RenderPassLayout.builder(base.name() + " [CGC Stencil]");
        List<RenderPassLayout.Builder.Attachment> attachments = new ArrayList<>(formats.size());

        for (GpuFormat format : formats) {
            attachments.add(builder.withAttachment(format));
        }

        for (RenderPassLayout.Subpass subpass : base.subpasses()) {
            RenderPassLayout.Builder.Subpass rebuilt = builder.withSubpass(subpass.name());

            for (int i = 0; i < subpass.inputAttachments().size(); i++) {
                int attachmentIndex = subpass.inputAttachments().getByte(i);
                rebuilt.withInputAttachment(attachmentIndex < 0 ? null : attachments.get(attachmentIndex));
            }

            for (int i = 0; i < subpass.colorAttachments().size(); i++) {
                int attachmentIndex = subpass.colorAttachments().getByte(i);
                rebuilt.withColorAttachment(attachmentIndex < 0 ? null : attachments.get(attachmentIndex));
            }

            int depthAttachmentIndex = subpass.depthStencilAttachment();
            if (depthAttachmentIndex >= 0) {
                rebuilt.withDepthAttachment(attachments.get(depthAttachmentIndex));
            }
        }

        return builder.build();
    }

    private static GpuFormat mainStencilFormat() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null || minecraft.gameRenderer == null) return null;

        RenderTarget mainTarget = minecraft.gameRenderer.mainRenderTarget();
        if (mainTarget == null || mainTarget.getDepthTexture() == null) return null;

        GpuFormat format = mainTarget.getDepthTexture().getFormat();
        return format.hasStencilAspect() ? format : null;
    }

    private record VariantKey(RenderPassLayout base, List<GpuFormat> formats) {
    }

    private StencilRenderPassLayouts() {
    }
}
