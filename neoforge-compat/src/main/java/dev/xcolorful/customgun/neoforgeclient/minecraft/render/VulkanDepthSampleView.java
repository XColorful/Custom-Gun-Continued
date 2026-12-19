package dev.xcolorful.customgun.neoforgeclient.minecraft.render;

import org.jetbrains.annotations.ApiStatus;

/**
 * [26.4, )
 * 标记接下来创建的 Vulkan 纹理视图只暴露深度 aspect
 * <ul>
 *     <li>CGC 开启主目标模板后，主深度纹理为 combined depth-stencil（{@code D32_FLOAT_S8_UINT}）</li>
 *     <li>渲染通道附件视图需要同时带 DEPTH 与 STENCIL aspect，sampler 采样要求单 aspect</li>
 *     <li>采样视图沿用双 aspect 时读不到正确深度</li>
 *     <li>标记置位期间创建的视图把 aspectMask 收窄为 DEPTH</li>
 *     <li>标记由上层在创建采样侧深度视图期间设置</li>
 * </ul>
 */
@ApiStatus.AvailableSince("26.4")
public final class VulkanDepthSampleView {

    private static final ThreadLocal<Boolean> DEPTH_ONLY = ThreadLocal.withInitial(() -> false);

    public static void beginDepthOnlyView() {
        DEPTH_ONLY.set(true);
    }

    public static void endDepthOnlyView() {
        DEPTH_ONLY.set(false);
    }

    public static boolean isDepthOnlyView() {
        return DEPTH_ONLY.get();
    }

    private VulkanDepthSampleView() {
    }
}
