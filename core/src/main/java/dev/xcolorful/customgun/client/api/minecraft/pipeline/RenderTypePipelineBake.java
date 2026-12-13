package dev.xcolorful.customgun.client.api.minecraft.pipeline;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import dev.xcolorful.customgun.CustomGun;
import dev.xcolorful.customgun.client.CustomGunClient;
import dev.xcolorful.customgun.client.api.minecraft.access.IClientAccessTransformer;
import dev.xcolorful.customgun.client.model.bake.StaticBakeCache;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.jetbrains.annotations.ApiStatus;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@ApiStatus.AvailableSince("1.21.10")
public class RenderTypePipelineBake {

    @ApiStatus.Internal
    public static final String RENDER_TYPE_NAME = "cgc_pipeline_state";

    /**
     * 包装后的 RenderType 缓存：基础 RenderType → 修饰后管线 → 包装
     * <ul>
     *     [1.21.10, ) 提交 + 延迟渲染
     *     <li>缓存键以 RenderType 实例为身份，烘焙缓存（{@link StaticBakeCache}）同样按实例建键</li>
     *     <li>每次调用都新建包装会让烘焙键每帧翻新，把共享缓存撑满并触发淘汰，静态几何整片消失</li>
     *     <li>管线修饰器本身已按「基础管线 + 模板状态」缓存，这里只需保证包装实例稳定</li>
     * </ul>
     */
    private static final Map<RenderType, Map<RenderPipeline, RenderType>> BAKED_TYPES = new IdentityHashMap<>();

    /**
     * 包装种类是有限的（基础 RenderType × 模板状态），超过这个数只可能是资源重载后换了实例
     */
    private static final int MAX_CACHED_TYPES = 64;

    /**
     * <ul>
     *     [1.21.10, ) 提交 + 延迟渲染
     *     <li>把当前累积的模板测试与管线修饰器（颜色/深度写入等）烘焙进 {@link RenderType}</li>
     *     <li>使几何体在 flush 阶段绘制时仍使用正确的管线</li>
     *     <li>无任何状态时原样返回</li>
     * </ul>
     */
    public static RenderType bakePipelineState(RenderType base) {
        IClientAccessTransformer accessTransformer = CustomGunClient.getAccessTransformer();

        // [1.20.1, 1.21.10)
//        return base;

//        /* [1.21.10, )
        // [1.21.10, 26.2)
//        RenderPipeline modified = RenderSystem.applyPipelineModifiers(accessTransformer.getRenderPipeline(base));

        // [26.2, 26.3)
//        RenderPipeline modified = RenderSystem.applyPipelineModifiers(base.pipeline());
        // [26.3, 26.4)
        // 26.3去掉了 RenderSystem#applyPipelineModifiers，改从私有修饰器栈取被修饰后的管线
//        RenderPipeline modified = accessTransformer.RenderSystem_getPIPELINE_MODIFIERS_apply(base.pipeline());
        // [26.4, ) RenderType 不再暴露 pipeline()，改从 RenderSetup 的 provider 取非 OIT 管线
        RenderPipeline modified = accessTransformer.RenderSystem_getPIPELINE_MODIFIERS_apply(accessTransformer.getRenderPipeline(base));
        return wrap(base, modified);

//         */
    }

    private static RenderType wrap(RenderType base, RenderPipeline modified) {
        IClientAccessTransformer accessTransformer = CustomGunClient.getAccessTransformer();

        Map<RenderPipeline, RenderType> perBase = BAKED_TYPES.get(base);
        if (perBase == null) {
            if (BAKED_TYPES.size() >= MAX_CACHED_TYPES) {
                BAKED_TYPES.clear();
                MASK_PIPELINES.clear();
            }
            perBase = new IdentityHashMap<>();
            BAKED_TYPES.put(base, perBase);
        }
        RenderType baked = perBase.get(modified);
        if (baked == null) {
            // [1.21.10, 1.21.11)
//            baked = RenderType.create(RENDER_TYPE_NAME, base.bufferSize(), base.affectsCrumbling(), base.sortOnUpload(),
//                    modified, accessTransformer.getState(base));

            // [1.21.11, )
            RenderSetup state = accessTransformer.getState(base);
            RenderSetup newState = accessTransformer.new_RenderSetup(modified, state);
            baked = RenderType.create(RENDER_TYPE_NAME, newState);
            perBase.put(modified, baked);
        }
        return baked;
    }

    // --------26.4--------

    /**
     * 同一份修饰后管线只转换一次；否则每次 bake 都新建管线，{@link #BAKED_TYPES} 的二级键每帧翻新
     */
    @ApiStatus.AvailableSince("26.4")
    private static final Map<RenderPipeline, RenderPipeline> MASK_PIPELINES = new IdentityHashMap<>();

    /**
     * [26.4, ) 目镜模板的 INVERT 三角扇只写模板、不写颜色。
     * <p>
     * 26.4 的 {@code SubmitNodeCollection#submitCustomGeometry} 按 {@code RenderType#hasBlending()} 分派阶段：
     * 带混合的进 {@code translucentCustomGeometry}，执行晚于 solid 阶段的黑色遮罩/准心，模板孔挖不出来。
     * 这里强制去掉混合（顺带固定颜色写入为 NONE），让模板扇与模板写入/测试处于同一 solid 阶段。
     */
    @ApiStatus.AvailableSince("26.4")
    public static RenderType bakeStencilMaskState(RenderType base) {
        IClientAccessTransformer accessTransformer = CustomGunClient.getAccessTransformer();

        RenderPipeline modified = accessTransformer.RenderSystem_getPIPELINE_MODIFIERS_apply(accessTransformer.getRenderPipeline(base));
        return wrap(base, toMaskPipeline(modified));
    }
    private static RenderPipeline toMaskPipeline(RenderPipeline pipeline) {
        return MASK_PIPELINES.computeIfAbsent(pipeline, p -> {
            RenderPipeline.Builder builder = p.toBuilder();
            List<ColorTargetState> colorTargets = p.getColorTargetStates();
            for (int i = 0; i < colorTargets.size(); i++) {
                ColorTargetState colorTarget = colorTargets.get(i);
                // 保留其余状态，只去掉混合；遮罩几何永远不写颜色
                builder.withColorTargetState(i, new ColorTargetState(Optional.empty(), ColorTargetState.WRITE_NONE));
            }
            CustomGun.LOGGER.info("CGC stencil mask pipeline: depth={}", p.getDepthStencilState());
            return builder.withLocation(p.getLocation().withSuffix("/cgc_stencil_mask")).build();
        });
    }
}
