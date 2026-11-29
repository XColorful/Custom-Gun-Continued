package dev.xcolorful.customgun.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.xcolorful.customgun.client.animation.listener.model.ModelAdditionalMagazineListener;
import dev.xcolorful.customgun.client.api.animation.AnimationChannelType;
import dev.xcolorful.customgun.client.api.animation.listener.IAnimationListener;
import dev.xcolorful.customgun.client.api.model.IGunModelObjectRenderer;
import dev.xcolorful.customgun.client.api.model.IModelTextConsumer;
import dev.xcolorful.customgun.client.api.model.bedrock.IBedrockRenderer;
import dev.xcolorful.customgun.client.api.model.gun.GunModelType;
import dev.xcolorful.customgun.client.api.renderer.model.IModelComponentRenderer;
import dev.xcolorful.customgun.client.model.bake.BakeDirtyTracker;
import dev.xcolorful.customgun.client.model.bedrock.BedrockPart;
import dev.xcolorful.customgun.client.renderer.model.MuzzleFlashRender;
import dev.xcolorful.customgun.client.renderer.model.ShellRender;
import dev.xcolorful.customgun.client.renderer.model.TextRender;
import dev.xcolorful.customgun.client.resource.assets.display._ModelNodeTextDisplay;
import dev.xcolorful.customgun.client.resource.assets.model.BedrockModel;
import dev.xcolorful.customgun.core.api.item.IGun;
import dev.xcolorful.customgun.core.api.item.attachment.AttachmentCategory;
import dev.xcolorful.customgun.core.api.item.attachment.MagazineCategory;
import dev.xcolorful.customgun.core.api.resource.assets.model.bedrock.geometry.NodeName;
import dev.xcolorful.customgun.core.api.resource.assets.model.bedrock.geometry._BoneTag;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

import java.util.*;
import java.util.function.Predicate;

public class GunModelObject extends AnimatedModelObject implements IGunModelObjectRenderer, IModelTextConsumer {

    /**
     * 在改装界面，点击各个配件时的摄像机视角
     */
    final EnumMap<AttachmentCategory, List<BedrockPart>> refitAttachmentViewPath = new EnumMap<>(AttachmentCategory.class);
    /**
     * 当前安装的配件物品
     */
    final EnumMap<AttachmentCategory, ItemStack> currentAttachmentItem = new EnumMap<>(AttachmentCategory.class);
    /**
     * 需要渲染的适配器
     */
    final HashSet<String> adapterToRender = new HashSet<>();
    /**
     * 抛壳渲染
     */
    final ArrayList<ShellRender> shellRenders = new ArrayList<>();

    /**
     * 第一人称机瞄摄像机定位组的路径
     */
    @Nullable List<BedrockPart> ironSightPath;
    /*
     * 第一人称idle状态摄像机定位组的路径
     * @deprecated 跟父类重复了
     */
//    private @Nullable List<BedrockPart> idleSightPath;
    /**
     * 第三人称手部物品渲染原点定位组的路径
     */
    @Nullable List<BedrockPart> thirdPersonHandOriginPath;
    /**
     * 展示框渲染原点定位组的路径
     */
    @Nullable List<BedrockPart> fixedOriginPath;
    /**
     * 地面实体渲染原点定位组的路径
     */
    @Nullable List<BedrockPart> groundOriginPath;
    /**
     * 瞄具配件定位组的路径。其他配件不需要存路径，只需要替换渲染。但是瞄具定位组需要用来辅助第一人称瞄准的摄像机定位。
     */
    @Nullable List<BedrockPart> scopePosPath;
    /**
     * 左手定位组路径（26.2 延迟渲染下手臂在 submit 阶段渲染）
     */
    @ApiStatus.AvailableSince("26.2")
    @Nullable List<BedrockPart> leftHandPosPath;
    /**
     * 右手定位组路径
     */
    @ApiStatus.AvailableSince("26.2")
    @Nullable List<BedrockPart> rightHandPosPath;
    /**
     * 非瞄具配件定位组路径（laser/grip/muzzle/magazine 等），26.2 延迟渲染下在 submit 阶段渲染
     */
    @ApiStatus.AvailableSince("26.2")
    final EnumMap<AttachmentCategory, List<BedrockPart>> attachmentPosPaths = new EnumMap<>(AttachmentCategory.class);
    /**
     * 枪口火焰定位组
     */
    @Nullable List<BedrockPart> muzzleFlashPosPath;
    /**
     * LOD 模型的枪口火焰位置修正（模型空间）
     * <ul>
     *     <li>默认枪包多把枪的 LOD 模型 {@link _BoneTag.Node#MUZZLE_FLASH_ORIGIN} 骨骼与高模不齐（见 docs 的「枪口火焰」已知问题）</li>
     *     <li>记录「LOD 骨骼 → 高模骨骼」的模型空间修正矩阵，渲染火焰时补上</li>
     *     <li>高模模型为 null</li>
     * </ul>
     */
    private @Nullable Matrix4f muzzleFlashCorrection;
    /**
     * 模型是否真的有 {@link _BoneTag.Node#MUZZLE_FLASH_ORIGIN} 骨骼
     * <li>{@link #muzzleFlashPosPath} 可能指向注册回调时补出来的孤儿节点，不能用来判断</li>
     */
    boolean hasMuzzleFlashNode;
    /**
     * 枪口火焰实际挂载的定位组：
     * <ul>
     *     <li>有 {@link _BoneTag.Node#MUZZLE_FLASH_ORIGIN} 用它</li>
     *     <li>没有则退回 {@link _BoneTag.Node#THIRD_PERSON_HAND_ORIGIN}/{@link _BoneTag.Node#FIXED_ORIGIN}/{@link _BoneTag.Node#GROUND_ORIGIN}，供 LOD 缺失节点时接高模位置</li>
     * </ul>
     */
    @Nullable List<BedrockPart> muzzleFlashAnchorPath;
    /*
     * 根组
     * @deprecated 跟父类重复了
     */
//    private @Nullable BedrockPart root;
    /**
     * 弹匣定位组
     */
    @Nullable BedrockPart magazineNode;
    /**
     * 换弹时第二个弹匣定位组
     */
    @Nullable BedrockPart additionalMagazineNode;
    /**
     * 激光
     */
    @Nullable List<BedrockPart> laserBeamPaths;

    private boolean renderHand = true;
    boolean renderMount; // 瞄具导轨/机枪脚架?
    ItemStack currentGunItem;
    MagazineCategory currentMagazineCategory = MagazineCategory.NONE;

    /**
     * {@link GunModelType}需要开放继承
     */
    protected
    GunModelObject(@NotNull BedrockModel pojo) {
        super(pojo);
    }

    public static @Nullable GunModelObject fromPojo(BedrockModel pojo) {
        if (pojo == null) return null;
        GunModelObject instance = new GunModelObject(pojo);
        if (!instance.isPojoValid()) return null;
        else return instance;
    }

    @Override public boolean resetCache() {
        if (!super.resetCache()) return false;

        // 弹匣
        _GunLoader.constructMagazineNode(this);

        // functional
        _GunLoader.constructFunctionalRenderer(this);

        // 缓存其他定位组
        _GunLoader.constructOtherPath(this);

        // 缓存改装 UI 下各个配件的特写视角定位组
        _GunLoader.constructRefitAttachmentViewPath(this);

        // 缓存抛壳窗
        _GunLoader.constructShellOriginNodes(this);

        // 准备各个配件的渲染
        _GunLoader.constructAllAttachmentRender(this);

        // 配件转接口渲染
        _GunLoader.constructAttachmentAdapterNodeRender(this);

        return true;
    }

    @Override
    public void cleanAnimationTransform() {
        super.cleanAnimationTransform();
        if (this.additionalMagazineNode != null) {
            this.additionalMagazineNode.visible = false;
        }
    }

    /**
     * 附加弹匣的即时块会把真弹匣再画一遍，两份几何在同一位置重合
     * <li>真弹匣留在烘焙块里时两条绘制链的浮点结合顺序不同，重合面的深度只差最后一位，随视角来回压过 → 闪烁</li>
     * <li>让它一起走即时块，两份就落在同一条链路上，与关掉烘焙时的表现一致</li>
     */
    @Override
    protected void cgc$collectImmediate(BakeDirtyTracker tracker) {
        if (this.additionalMagazineNode == null || !this.additionalMagazineNode.visible) return;
        if (this.magazineNode == null || !this.magazineNode.visible) return;
        tracker.markImmediate(this.magazineNode);
    }

    // --------IModelObjectRender--------

    void super_render(PoseStack matrixStack,
                      ItemDisplayContext transformType,
                      RenderType renderType,
                      int light, int overlay) {
        super.render(matrixStack,
                transformType,
                renderType,
                light, overlay);
    }

    // --------IAnimationListenerSupplier--------

    @Override
    public @Nullable IAnimationListener supplyListeners(String nodeName, AnimationChannelType type) {
        @Nullable IAnimationListener listener = super.supplyListeners(nodeName, type);
        if (listener == null) return null;

        if (NodeName.MAG_ADDITIONAL.matches(nodeName)) {
            // 额外弹匣只有当动画中有它的关键帧的时候才渲染
            return new ModelAdditionalMagazineListener(listener, this);
        }
        return listener;
    }

    // --------IGunModelObjectRenderer--------

    // ----Getter & Setter----

    @Override public EnumMap<AttachmentCategory, ItemStack> getCurrentAttachmentItem() {
        return this.currentAttachmentItem;
    }
    @Override public ItemStack getCurrentGunItem() {
        return this.currentGunItem;
    }
    @Override public @Nullable BedrockPart getAdditionalMagazineNode() {
        return this.additionalMagazineNode;
    }
    @Override public @Nullable List<BedrockPart> getIronSightPath() {
        return this.ironSightPath;
    }
    @Override public @Nullable List<BedrockPart> getIdleSightPath() {
        return this.idleSightPath;
    }
    @Override public @Nullable List<BedrockPart> getThirdPersonHandOriginPath() {
        return this.thirdPersonHandOriginPath;
    }
    @Override public @Nullable List<BedrockPart> getFixedOriginPath() {
        return this.fixedOriginPath;
    }
    @Override public @Nullable List<BedrockPart> getGroundOriginPath() {
        return this.groundOriginPath;
    }
    @Override public @Nullable List<BedrockPart> getMuzzleFlashPosPath() {
        return this.muzzleFlashPosPath;
    }
    @Override public @Nullable Matrix4f getMuzzleFlashCorrection() {
        return this.muzzleFlashCorrection;
    }
    @Override public boolean hasMuzzleFlashNode() {
        return this.hasMuzzleFlashNode;
    }
    @Override public @Nullable List<BedrockPart> getMuzzleFlashAnchorPath() {
        return this.muzzleFlashAnchorPath;
    }
    @Override public @Nullable List<BedrockPart> getScopePosPath() {
        return this.scopePosPath;
    }
    @ApiStatus.AvailableSince("26.2")
    public @Nullable List<BedrockPart> getLeftHandPosPath() {
        return this.leftHandPosPath;
    }
    @ApiStatus.AvailableSince("26.2")
    public @Nullable List<BedrockPart> getRightHandPosPath() {
        return this.rightHandPosPath;
    }
    @ApiStatus.AvailableSince("26.2")
    public @Nullable List<BedrockPart> getAttachmentPosPath(AttachmentCategory category) {
        return this.attachmentPosPaths.get(category);
    }
    @Override public @Nullable List<BedrockPart> getRefitAttachmentViewPath(AttachmentCategory type) {
        return this.refitAttachmentViewPath.get(type);
    }
    @Override public @Nullable ShellRender getShellRender(int index) {
        if (index < 0 || index >= this.shellRenders.size()) {
            return null;
        }
        return this.shellRenders.get(index);
    }
    @Override public @Nullable BedrockPart getRootNode() {
        return this.root;
    }
    @Override public boolean getRenderHand() {
        return this.renderHand;
    }

    @Override public void setMuzzleFlashCorrection(@Nullable Matrix4f correction) {
        this.muzzleFlashCorrection = correction;
    }
    @Override public void setRenderHand(boolean renderHand) {
        this.renderHand = renderHand;
    }

    /**
     * 计算 LOD 枪口火焰的模型空间修正：LOD 的 {@link _BoneTag.Node#MUZZLE_FLASH_ORIGIN} 骨骼 → 高模骨骼
     * <ul>
     *     <li>两模型的定位组（{@link _BoneTag.Node#THIRD_PERSON_HAND_ORIGIN} 等）在模型空间重合，直接按骨骼路径求差即可</li>
     *     <li>任一模型缺 {@link _BoneTag.Node#MUZZLE_FLASH_ORIGIN} 时返回 {@code null}</li>
     * </ul>
     */
    public static @Nullable Matrix4f computeMuzzleFlashCorrection(@NotNull GunModelObject highPoly, @NotNull GunModelObject lod) {
        // 高模没有真实骨骼时没有参照（muzzleFlashPosPath 可能是回调补出来的孤儿）
        if (!highPoly.hasMuzzleFlashNode()) return null;

        @Nullable Matrix4f high = modelSpaceMatrix(highPoly.getMuzzleFlashPosPath());
        // LOD 可能没有 muzzle_flash：用实际挂载的锚点求差，挂载后位置就是高模枪口
        @Nullable Matrix4f lodMatrix = modelSpaceMatrix(lod.getMuzzleFlashAnchorPath());
        if (high == null || lodMatrix == null) return null;

        return new Matrix4f(lodMatrix).invert().mul(high);
    }
    private static @Nullable Matrix4f modelSpaceMatrix(@Nullable List<BedrockPart> path) {
        if (path == null) return null;

        PoseStack poseStack = new PoseStack();
        for (int i = 0; i < path.size(); i++) {
            path.get(i).translate_rotate_scale(poseStack);
        }
        return new Matrix4f(poseStack.last().pose());
    }
    /**
     * LOD 缺失 {@code muzzle_flash} 时，把火焰挂到 {@link #muzzleFlashAnchorPath} 的末端节点上
     * <ul>
     *     <li>修正矩阵为「锚点 → 高模 muzzle_flash」，挂了之后渲染位置就是高模枪口</li>
     *     <li>锚点都是无几何、无子节点的定位组，替换为 functional 节点不会少画东西</li>
     *     <li>没有高模参照（{@link #muzzleFlashCorrection} 为 null）时不挂</li>
     * </ul>
     */
    @ApiStatus.Internal
    public void bindMuzzleFlashFallback() {
        if (this.hasMuzzleFlashNode || this.muzzleFlashCorrection == null) return;

        @Nullable List<BedrockPart> anchorPath = this.muzzleFlashAnchorPath;
        if (anchorPath == null || anchorPath.isEmpty()) return;

        this.setFunctionalRenderer(anchorPath.get(anchorPath.size() - 1).name,
                ignored -> new MuzzleFlashRender(this));
    }

    // --------IGunModelObjectRender--------

    @Override
    public void render(PoseStack matrixStack,
                       ItemDisplayContext transformType,
                       RenderType renderType,
                       int light, int overlay,
                       ItemStack gunItem) {
        _GunModelRender.render(this,
                matrixStack,
                transformType,
                renderType,
                light, overlay,
                gunItem);
    }

    // --------IModelTextConsumer--------

    @Override
    public void setTextShowList(Map<String, _ModelNodeTextDisplay> modelNodeTextDisplay) {
        modelNodeTextDisplay.forEach((name, _pojo) -> {
            this.setFunctionalRenderer(name, bedrockPart -> new TextRender(this, _pojo, () -> this.currentGunItem));
        });
    }

    // --------Deprecated--------

    @Deprecated(forRemoval = true) private @Nullable IModelComponentRenderer ammoHiddenRender(BedrockPart bedrockPart, Predicate<IGun> predicate) {
        return null;
    }
    @Deprecated(forRemoval = true) private @Nullable IModelComponentRenderer scopeHiddenRender(BedrockPart bedrockPart, Predicate<ItemStack> predicate) {
        return null;
    }
    @Deprecated(forRemoval = true) private @Nullable IModelComponentRenderer extendedMagHiddenRender(BedrockPart bedrockPart, int level) {
        MagazineCategory magazineCategory = MagazineCategory.fromIndex(level);
        return null;
    }
    @Deprecated(forRemoval = true) private @Nullable IModelComponentRenderer renderAdditionalMagazine(BedrockPart bedrockPart) {
        return null;
    }
    @Deprecated(forRemoval = true) private @Nullable IModelComponentRenderer handguardTacticalRender(BedrockPart bedrockPart) {
        return null;
    }
    @Deprecated(forRemoval = true) private @Nullable IModelComponentRenderer handguardDefaultRender(BedrockPart bedrockPart) {
        return null;
    }
    @Deprecated(forRemoval = true) private void cacheOtherPath() {
        _GunLoader.constructOtherPath(this);
    }
    @Deprecated(forRemoval = true) private void cacheRefitAttachmentViewPath() {
        _GunLoader.constructRefitAttachmentViewPath(this);
    }
    @Deprecated(forRemoval = true) private void cacheShellOriginNodes() {
        _GunLoader.constructShellOriginNodes(this);
    }
    @Deprecated(forRemoval = true) private void allAttachmentRender() {
        _GunLoader.constructAllAttachmentRender(this);
    }
    @Deprecated(forRemoval = true) private boolean checkShowMuzzle(BedrockPart bedrockPart, ItemStack attachmentItem) {
        return false;
    }
    @Deprecated(forRemoval = true) private @Nullable IModelComponentRenderer attachmentAdapterNodeRender(BedrockPart bedrockPart) {
        return null;
    }
}
