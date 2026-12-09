package dev.xcolorful.customgun.client.init.registry;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.pipeline.*;
import dev.xcolorful.customgun.CustomGun;
import dev.xcolorful.customgun.client.CustomGunClient;
import dev.xcolorful.customgun.client.api.minecraft.access.IClientAccessTransformer;
import dev.xcolorful.customgun.client.api.minecraft.texture.CustomTexture;
import dev.xcolorful.customgun.client.compat.iris.IrisCompat;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.pipeline.variant.EntityRenderPipelineVariant;
import net.minecraft.client.renderer.pipeline.variant.ParticleRenderPipelineVariant;
import net.minecraft.client.renderer.rendertype.LayeringTransform;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.Consumer;

public class ClientRenderRegistry {

    /**
     * 静态烘焙网格用的 core shader（渲染重构B1-a）
     * <br>
     * 无光影：
     * <ul>
     *     <li>原版实体着色器用原始 {@code Normal} 做光照、用 {@code IViewRotMat * Position} 算雾，两者都假设顶点已经是视图空间</li>
     *     <li>烘焙网格是模型空间 + 实例矩阵，必须换成会把 {@code ModelViewMat} 一起算进法线与雾坐标的着色器，见 {@code assets/customgun/shaders/core/cgc_baked_entity.*}</li>
     * </ul>
     * 开光影包：
     * <ul>
     *     <li>改由 Oculus/Iris 在 {@code GameRenderer.getRendertype*Shader()} 换成的光影包 program 绘制</li>
     * </ul>
     */
    public static class BakedEntityRenderState {

        /**
         * <ul>
         *     <li>[1.20.1, 1.21.4) 程序 id 无需自带文件夹</li>
         *     <li>[1.21.4, ) 程序 id 由 {@code shaders/core/<path>.json} 的路径推出，必须带 {@code core/} 前缀</li>
         *     <li>[1.21.6, ) 不再是程序 json 的 id，而是管线引用的着色器资源 id（{@code shaders/core/<path>.vsh/.fsh}）</li>
         * </ul>
         */
        public static final @NotNull Identifier BAKED_ENTITY_SHADER =
                CustomGun.getMcRegistry().createResourceLocation(CustomGun.MOD_ID +
                        // [1.20.1, 1.21.4)
//                        ":cgc_baked_entity"
                        // [1.21.4, )
                        ":core/cgc_baked_entity"
                );

        @Deprecated(since = "1.21.4")
        private static volatile @Nullable Object bakedEntityShader;

        @Deprecated(since = "1.21.6")
        @ApiStatus.AvailableSince("1.21.4")
        private static final @Nullable Object bakedEntityProgram =
                        // [1.20.1, 1.21.4)
//                        new Object();
                        // [1.21.4, )
//                        new ShaderProgram(BAKED_ENTITY_SHADER, DefaultVertexFormat.NEW_ENTITY, ShaderDefines.EMPTY);
                        new Object();

        /**
         * 着色器声明的 {@code CgcBaked} 法线矩阵块
         * <li>26.2 起 uniform 由 {@code BindGroupLayout} 声明，管线不声明时该块没人绑定</li>
         */
        @ApiStatus.AvailableSince("26.2")
        private static final @NotNull BindGroupLayout CGC_BAKED_BIND_GROUP =
                BindGroupLayout.builder()
                        .withUniform("CgcBaked", UniformType.UNIFORM_BUFFER)
                        .build();

        @ApiStatus.AvailableSince("1.21.6")
        private static final @NotNull RenderPipeline bakedEntityPipeline =
                        // [1.20.1, 1.21.6)
//                        new Object();
                        // [1.21.6, )
                RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
                        // 26.4 移除了 MATRICES_FOG_LIGHT_DIR_SNIPPET，等价于 MATRICES_FOG + LIGHTING
                        .withBindGroupLayout(BindGroupLayouts.LIGHTING)
                        .withLocation(BAKED_ENTITY_SHADER)
                        .withVertexShader(BAKED_ENTITY_SHADER)
                        .withFragmentShader(BAKED_ENTITY_SHADER)
                        .withCull(false)
                        // [1.21.6, 26.1.x)
//                        .withBlend(BlendFunction.TRANSLUCENT)
//                        .withVertexFormat(DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS)
                        // [1.21.6, 26.2)
//                        .withSampler("Sampler0")
//                        .withSampler("Sampler1")
//                        .withSampler("Sampler2")
                        // [1.21.11, 26.2) 着色器声明了 CgcBaked；管线不声明时 GlProgram 会告警，且该块没人绑定
//                        .withUniform("CgcBaked", UniformType.UNIFORM_BUFFER)
                        // [26.1.x, )
                        .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                        // [26.1.x, 26.2)
//                        .withVertexFormat(DefaultVertexFormat.ENTITY, VertexFormat.Mode.QUADS)
                        // [26.2, )
                        // 26.2 起法线矩阵走 DynamicTransforms 的 TextureMat（见 cgc_baked_entity.vsh），不再单独声明 CgcBaked
//                        .withBindGroupLayout(CGC_BAKED_BIND_GROUP) // uniform 改由 BindGroupLayout 声明
                        .withBindGroupLayout(BindGroupLayouts.SAMPLER0_SAMPLER1_SAMPLER2)
                        .withVertexBinding(0, DefaultVertexFormat.ENTITY)
                        .withPrimitiveTopology(PrimitiveTopology.QUADS)
                        .build();

        public static @Nullable Object getBakedEntityShader() {
            // [1.20.1, 1.21.4)
//            return bakedEntityShader;

            // [1.21.4, 1.21.6)
//            return Minecraft.getInstance().getShaderManager().getProgram(bakedEntityProgram);
            return null;
        }
        public static @Nullable Object getBakedEntityPipeline() {
            return bakedEntityPipeline;
        }

        /**
         * 按调用方的 {@link RenderType} 派生烘焙管线：保留它的混合 / 剔除 / 深度等状态，只把着色器换成烘焙用的
         * <ul>
         *     <li>烘焙网格是模型空间顶点，vanilla 实体着色器算不对法线与雾，必须换成自己的</li>
         *     <li>但状态不能换：枪体走不透明 {@link RenderType}、镜片走半透明</li>
         *     <li>Iris 正是按这些状态把管线派到对应 program，统一成半透明管线会让不透明几何落进 alpha program，表现为整体透明</li>
         *     <li>{@code toBuilder()} 每调用一次都是新实例，按基础管线缓存，避免每帧重编译</li>
         * </ul>
         */
        @ApiStatus.AvailableSince("1.21.6")
        public static @Nullable RenderPipeline bakedPipelineFor(RenderType renderType) {
            RenderPipeline base = CustomGunClient.getAccessTransformer().getRenderPipeline(renderType);
            // [1.20.1, 1.21.6)
//            return null;

            // [1.21.6, 26.2)
            /*
            CgcBaked：自用的法线矩阵块
            烘焙网格存模型空间法线
            而 DynamicTransforms 的 ModelViewMat 是 mv × 姿态
            逆转置与即时块 CPU 写的 IT(姿态) 差一次摄像机旋转，见 BakedMesh#draw
             */
//            return BAKED_PIPELINES.computeIfAbsent(base, pipeline -> pipeline.toBuilder()
//                    .withVertexShader(BAKED_ENTITY_SHADER)
//                    .withFragmentShader(BAKED_ENTITY_SHADER)
//                    .withUniform("CgcBaked", UniformType.UNIFORM_BUFFER) // 派生自调用方管线（不是 bakedEntityPipeline），必须自己声明，否则该块无人绑定
//                    .build());

            // [26.2, )
            /*
            26.2 的实体着色器直接用顶点里的 Normal 点乘世界空间光照方向，烘焙网格是模型空间法线
            （关光影时整枪偏暗、转动不变化就是这一条），必须换成会把姿态算进法线的着色器
            实例姿态走 DynamicTransforms 的 TextureMat（雾与法线都由它还原），不需要额外 UBO，
            因此可以只换着色器、保留调用方管线的状态与 Iris 的 program 映射
            （26.2 的 toBuilder() 会丢颜色目标数量，当时需逐个重放；26.3 已修复，见 b1a 的 26.2 API 差异）
             */
            return BAKED_PIPELINES.computeIfAbsent(base, pipeline -> pipeline.toBuilder()
                    .withVertexShader(BAKED_ENTITY_SHADER)
                    .withFragmentShader(BAKED_ENTITY_SHADER)
                    .build());
        }

        private static final Map<RenderPipeline, RenderPipeline> BAKED_PIPELINES = new IdentityHashMap<>();
    }

    @FunctionalInterface
    public interface IShaderRegistrar {
        /**
//         * @param location 形如 {@code customgun:cgc_baked_entity}，对应 {@code assets/<ns>/shaders/core/<path>.json}
//         * @param onLoaded 加载成功后的回调（每次资源重载都会调用）
         * @param program 对应 {@code assets/<ns>/shaders/core/<path>.json}；编译产物由平台的着色器管理器持有
         */
        void registerShader(
                // [1.20.1, 1.21.4)
//                @NotNull ResourceLocation location,
//                @NotNull VertexFormat format,
//                @NotNull Consumer<ShaderInstance> onLoaded

                // [1.21.4, )
                @NotNull Object program
        );
    }

    /**
     * <ul>
     *     [1.20.1, 1.21.4)
     *     <li>资源重载会重新创建 {@code ShaderInstance}，所以每次都要重新回调并覆盖引用</li>
     * </ul>
     * <ul>
     *     [1.21.4, )
     *     <li>着色器以「定义」注册，编译产物由 {@code ShaderManager} 每次重载重建/li>
     *     <li>资源重载后编译产物会被重建，因此这里只登记定义，取用时再到管理器里查</li>
     * </ul>
     */
    @Deprecated(since = "1.21.6")
    public static void onRegisterShaders(IShaderRegistrar registrar) {
        // [1.20.1, 1.21.4)
//        @Nullable var location = BakedEntityRenderState.BAKED_ENTITY_SHADER;
//        if (location == null) return;
//
//        registrar.registerShader(location,
//                DefaultVertexFormat.NEW_ENTITY,
//                shader -> BakedEntityRenderState.bakedEntityShader = shader);

        // [1.21.4, )
        @Nullable var program = BakedEntityRenderState.bakedEntityProgram;
        if (program == null) return;

        registrar.registerShader(program);
    }

    public static class LaserBeamRenderState {

        public static final @NotNull Identifier LASER_BEAM_TEXTURE = CustomTexture.WHITE_8x8.getLocation();

        public LaserBeamRenderState(String pName, Runnable pSetupState, Runnable pClearState) {
        }

        public static final RenderPipeline LASER_BEAM_PIPELINE = RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
                .withLocation(CustomGun.getMcRegistry().createResourceLocation(String.format("%s:laser_beam", CustomGun.MOD_ID)))
                .withVertexShader("core/particle")
                .withFragmentShader("core/particle")
                .withBindGroupLayout(BindGroupLayouts.SAMPLER0_SAMPLER2)
                .withColorTargetState(new ColorTargetState(BlendFunction.LIGHTNING))
                /*
                [26.1.x, ) 不写这条时管线没有 depthStencilState (26.1 起 Builder 的默认值从「LEQUAL + 写深度」变成 null)
                而 null 在 applyPipelineState 里等价于关闭深度测试
                于是光束无视枪体直接画在最上层；1.21.11 及以前靠 Builder 默认值自带深度测试
                 */
                .withDepthStencilState(DepthStencilState.DEFAULT)
                .withCull(false)
                .withVertexBinding(0, DefaultVertexFormat.PARTICLE)
                .withPrimitiveTopology(PrimitiveTopology.QUADS)
                .build();

        public static final RenderPipeline LASER_BEAM_ENTITY_PIPELINE =
                // 26.4 移除了 ENTITY_EMISSIVE_SNIPPET，按原定义手动展开（MATRICES_FOG + LIGHTING + core/entity + EMISSIVE）
                RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
                .withBindGroupLayout(BindGroupLayouts.LIGHTING)
                .withVertexShader("core/entity")
                .withFragmentShader("core/entity")
                .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
                .withVertexBinding(0, DefaultVertexFormat.ENTITY)
                .withPrimitiveTopology(PrimitiveTopology.QUADS)
                .withShaderDefine("EMISSIVE")
                .withDepthStencilState(DepthStencilState.DEFAULT)
                .withLocation(CustomGun.getMcRegistry().createResourceLocation(String.format("%s:laser_beam_entity", CustomGun.MOD_ID)))
                /*
                26.2
                    entity 着色器里 Sampler1（overlay）只被 #ifndef NO_OVERLAY 守卫，这里没定义 NO_OVERLAY
                    GL 后端缺 bind group 只告警；Vulkan 会抛 ShaderCompileException（vanilla 的 ENTITY_TRANSLUCENT_EMISSIVE 同样补了 SAMPLER1）
                26.3
                    core/entity.vsh 里 overlayColor = texelFetch(Sampler1, UV1, 0) 不受 EMISSIVE 守卫
                    管线没声明 SAMPLER1 就会在预编译时抛 "Unable to find shader defined uniform (Sampler1)" 启动黑屏
                    (vanilla 的 ENTITY_TRANSLUCENT_EMISSIVE 同样补了这个 layout)
                 */
                .withBindGroupLayout(BindGroupLayouts.SAMPLER1)
                .withColorTargetState(new ColorTargetState(BlendFunction.LIGHTNING))
                .withCull(false)
                .build();

        protected static final RenderType LASER_BEAM = RenderType.create("laser_beam",
                // 26.4 移除了 setOitPipelines，OIT 阶段改用 vanilla 的粒子 OIT 管线（同一套 core/particle）
                RenderSetup.builder(stage -> stage == null
                                ? LASER_BEAM_PIPELINE
                                : RenderPipelines.particle(new RenderPipelines.ParticleParameters(
                                        ParticleRenderPipelineVariant.TRANSLUCENT, stage)))
                        .setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING)
                        .useLightmap()
                        .withTexture("Sampler0", LASER_BEAM_TEXTURE)
                        .sortOnUpload()
                        .createRenderSetup());

        protected static final RenderType LASER_BEAM_ENTITY = RenderType.create("laser_beam_entity",
                // 26.4 移除了 setOitPipelines，OIT 阶段改用 vanilla 的实体 OIT 管线（同一套 core/entity + EMISSIVE）
                RenderSetup.builder(stage -> stage == null
                                ? LASER_BEAM_ENTITY_PIPELINE
                                : RenderPipelines.entity(new RenderPipelines.EntityParameters(
                                        EntityRenderPipelineVariant.TRANSLUCENT_EMISSIVE, stage)))
                        .setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING)
                        .useOverlay()
                        .withTexture("Sampler0", LASER_BEAM_TEXTURE)
                        .sortOnUpload()
                        .createRenderSetup());

        public static RenderType getLaserBeam() {
            return LASER_BEAM;
        }

        public static RenderType getLaserBeamEntity() {
            return LASER_BEAM_ENTITY;
        }
    }

    /**
     * {@code xiao.battleroyale.client.renderer.CustomRenderType} 同款纯色渲染类型
     */
    public static class CustomRenderType {

        private static final Identifier WHITE_TEXTURE = CustomTexture.WHITE_256x256.getLocation();

        // 先加载
        // 26.3: MATRICES_PROJECTION_SNIPPET 不再存在，手动构建: GLOBALS + PROJECTION + DYNAMIC_TRANSFORMS + FOG
        public static final RenderPipeline SOLID_OPAQUE_COLOR_PIPELINE = RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
                .withBindGroupLayout(BindGroupLayouts.PROJECTION)
                .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
                .withBindGroupLayout(BindGroupLayouts.FOG)
                .withLocation(CustomGun.getMcRegistry().createResourceLocation(String.format("%s:solid_opaque", CustomGun.MOD_ID)))
                .withVertexShader("core/position_color")
                .withFragmentShader("core/position_color")
                .withColorTargetState(ColorTargetState.DEFAULT)
                .withDepthStencilState(DepthStencilState.DEFAULT)
                .withCull(false)
                .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
                .withPrimitiveTopology(PrimitiveTopology.QUADS)
                .build();
        public static final RenderPipeline SOLID_TRANSLUCENT_COLOR_PIPELINE = RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
                .withBindGroupLayout(BindGroupLayouts.PROJECTION)
                .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
                .withBindGroupLayout(BindGroupLayouts.FOG)
                .withLocation(CustomGun.getMcRegistry().createResourceLocation(String.format("%s:solid_translucent", CustomGun.MOD_ID)))
                .withVertexShader("core/position_color")
                .withFragmentShader("core/position_color")
                .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
                .withCull(false)
                .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
                .withPrimitiveTopology(PrimitiveTopology.QUADS)
                .build();
        // 后加载
        public static RenderType SolidTranslucentColor;
        public static RenderType SolidOpaqueColor;


        private static RenderType createSolidTranslucent() {
            RenderSetup builder = RenderSetup.nonOitBuilder(SOLID_TRANSLUCENT_COLOR_PIPELINE)
                    // .useLightmap() // 默认为false
                    // .useOverlay() // 默认为false
                    .setOutline(RenderSetup.OutlineProperty.NONE) // 默认值 (无描边)
                    // .sortOnUpload() // 默认为false
                    .createRenderSetup();

            return RenderType.create(
                    "cgc_solid_translucent_color",
                    builder
            );
        }

        private static RenderType createSolidOpaque() {
            RenderSetup builder = RenderSetup.nonOitBuilder(SOLID_OPAQUE_COLOR_PIPELINE)
                    // .useLightmap() // 默认为false
                    // .useOverlay() // 默认为false
                    .setOutline(RenderSetup.OutlineProperty.NONE) // 默认值 (无描边)
                    .sortOnUpload()
                    .createRenderSetup();

            return RenderType.create(
                    "cgc_solid_opaque_color",
                    builder
            );
        }
    }

    /**
     * 模型文字用的管线与 RenderType
     * <ul>
     *     <li>配方与 vanilla 的 {@code pipeline/text} 逐字相同，只换 location</li>
     *     <li>于是 Iris 不会把它当成手部程序的一条，光影下由我们自己的着色器执行</li>
     *     <li>RenderType 由 vanilla 的文字 RenderType 换管线烘焙而来：字体图集页、lightmap 这些绑定原样保留，只把管线替成 {@code ClientRenderRegistry.MODEL_TEXT_PIPELINE}</li>
     * </ul>
     */
    @ApiStatus.AvailableSince("26.2")
    public static class ModelTextRenderState {

        /**
         * [26.2, ) 文字管线刻意不交给 IrisCompat.registerRenderPipelines 去 assign
         */
        @ApiStatus.Internal
        public static final RenderPipeline MODEL_TEXT_PIPELINE =
                // 26.4 移除了 WORLD_TEXT_SNIPPET，按原定义手动展开（文字 + 雾 + lightmap）
                RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
                .withBindGroupLayout(BindGroupLayouts.PROJECTION)
                .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
                .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
                .withVertexShader("core/text")
                .withFragmentShader("core/text")
                .withPrimitiveTopology(PrimitiveTopology.QUADS)
                .withBindGroupLayout(BindGroupLayouts.FOG)
                .withBindGroupLayout(BindGroupLayouts.SAMPLER2)
                .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_LIGHTMAP_COLOR)
                // 26.4 的 core/text 用这个宏守卫 UV2 采样与雾，世界文字必须定义
                .withShaderDefine("AFFECTED_BY_FOG_AND_LIGHT")
                .withDepthStencilState(DepthStencilState.DEFAULT)
                .withLocation(CustomGun.getMcRegistry().createResourceLocation(String.format("%s:model_text", CustomGun.MOD_ID)))
                .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                .build();

        /**
         * 按 vanilla 文字 RenderType（每个字体图集页一条）缓存烘焙结果
         */
        private static final Map<RenderType, RenderType> CACHE = new HashMap<>();

        public static RenderType getModelText(RenderType vanillaTextRenderType) {
            return CACHE.computeIfAbsent(vanillaTextRenderType, renderType -> {
                IClientAccessTransformer accessTransformer = CustomGunClient.getAccessTransformer();
                return RenderType.create("cgc_model_text",
                        accessTransformer.new_RenderSetup(MODEL_TEXT_PIPELINE, accessTransformer.getState(renderType)));
            });
        }
    }

    /**
     * <ul>
     *     <li>[1.20.1, 1.21.6) 手动调用注册，且需要避免 {@code RenderStateShard.<clinit>} 以防止模组加载时死锁</li>
     *     <li>[1.21.6, ) 由 {@link #onRegisterRenderPipelines} 调用方控制注册时机</li>
     * </ul>
     */
    @SuppressWarnings("DeprecatedIsStillUsed")
    @Deprecated(since = "1.21.6")
    @ApiStatus.Internal
    public static void _registerRenderPipelines() {
        // [1.20.1, 1.21.6)
//        onRegisterRenderPipelines(null);

        // [1.21.6, )
    }

    /**
     * <ul>
     *     需要进游戏实测的测试项：
     *     <li>1.21.6+：激光是否渲染</li>
     *     <li>1.21.10+：启动是否黑屏 (取消注册可以临时解决)</li>
     * </ul>
     */
    @ApiStatus.AvailableSince("1.21.6")
    public static void onRegisterRenderPipelines(Consumer<RenderPipeline> registrar) {
        CustomRenderType.SolidTranslucentColor = CustomRenderType.createSolidTranslucent();
        CustomRenderType.SolidOpaqueColor = CustomRenderType.createSolidOpaque();

        registrar.accept(BakedEntityRenderState.bakedEntityPipeline);
        registrar.accept(LaserBeamRenderState.LASER_BEAM_PIPELINE);
        registrar.accept(LaserBeamRenderState.LASER_BEAM_ENTITY_PIPELINE);
        registrar.accept(CustomRenderType.SOLID_OPAQUE_COLOR_PIPELINE);
        registrar.accept(CustomRenderType.SOLID_TRANSLUCENT_COLOR_PIPELINE);

        // [26.2)
        registrar.accept(ModelTextRenderState.MODEL_TEXT_PIPELINE);

        IrisCompat.registerRenderPipelines(registrar);
    }
}
