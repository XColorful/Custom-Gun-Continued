package dev.xcolorful.customgun.client.resource.instance.data;

import dev.xcolorful.customgun.CustomGun;
import dev.xcolorful.customgun.client.api.resource.ClientResourceApi;
import dev.xcolorful.customgun.client.api.sound.attachment.AttachmentSoundType;
import dev.xcolorful.customgun.client.model.AttachmentModelObject;
import dev.xcolorful.customgun.client.resource.assets.display.AttachmentDisplay;
import dev.xcolorful.customgun.client.resource.assets.display._LaserDisplay;
import dev.xcolorful.customgun.client.resource.assets.display._LodDisplay;
import dev.xcolorful.customgun.client.resource.assets.model.BedrockModel;
import dev.xcolorful.customgun.core.api.resource.ResourceApi;
import dev.xcolorful.customgun.core.resource.data.data.AttachmentData;
import dev.xcolorful.customgun.core.resource.data.data.attachment._ScopeData;
import dev.xcolorful.customgun.core.resource.data.index.AttachmentIndex;
import dev.xcolorful.customgun.core.resource.instance.PojoInstance;
import dev.xcolorful.customgun.core.resource.instance.data.AttachmentIndexInstance;
import dev.xcolorful.customgun.core.util.ComponentUtils;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

public final class ClientAttachmentIndexInstance extends PojoInstance<AttachmentIndex> {

    private @Nullable AttachmentModelObject attachmentModel;
    private @Nullable AttachmentModelObject attachmentModelLod;

    private @Nullable AttachmentData attachmentDataCache;
    private AttachmentDisplay attachmentDisplayCache;

    private ClientAttachmentIndexInstance(@NotNull AttachmentIndex pojo) {
        super(pojo);
    }

    public static @Nullable ClientAttachmentIndexInstance fromPojo(AttachmentIndex pojo) {
        if (pojo == null) return null;
        ClientAttachmentIndexInstance instance = new ClientAttachmentIndexInstance(pojo);
        if (!instance.isPojoValid()) return null;
        else return instance;
    }

    @Override public boolean resetCache() {
        var pojo = this.getPojo();

        this.attachmentDisplayCache = ClientResourceApi.getAttachmentDisplay(pojo.getDisplayIndexLocation());
        if (this.attachmentDisplayCache == null) {
            CustomGun.LOGGER.debug("ClientAttachmentIndexInstance: AttachmentDisplay {} not found", pojo.getDisplayIndexLocation());
            return false;
        } else if (!this.attachmentDisplayCache.isValid()) {
            CustomGun.LOGGER.debug("ClientAttachmentIndexInstance: AttachmentDisplay {} not valid", pojo.getDisplayIndexLocation());
            return false;
        }

        @Nullable var modelLocation = this.attachmentDisplayCache.getModelLocation();
        if (modelLocation != null) {
            @Nullable BedrockModel bedrockModel = ClientResourceApi.getBedrockModel(modelLocation);
            if (bedrockModel != null) {
                this.attachmentModel = AttachmentModelObject.fromPojo(bedrockModel);
                if (this.attachmentModel != null) {
                    // 把 display 里的 scope/sight 标记同步到模型，否则倍镜不会走模板渲染，ocular 会显示成黑色
                    this.attachmentModel.setEnableScope(this.attachmentDisplayCache.getEnableScope());
                    this.attachmentModel.setEnableSight(this.attachmentDisplayCache.getEnableSight());
                    this.attachmentModel.setTextShowList(this.attachmentDisplayCache.getModelNodeTextDisplay());
                    this._correctScopeViewIndex(this.attachmentModel); // 向后兼容
                } else {
                    CustomGun.LOGGER.debug("ClientAttachmentIndexInstance: Failed to create AttachmentModelObject {}", modelLocation);
                }
            } else {
                CustomGun.LOGGER.debug("ClientAttachmentIndexInstance: BedrockModel {} not found", modelLocation);
            }
        }
        @Nullable _LodDisplay lodDisplay = this.attachmentDisplayCache.getLodDisplay();
        if (lodDisplay != null) {
            @Nullable var lodModelLocation = lodDisplay.getModelLocation();
            @Nullable BedrockModel bedrockModel = ClientResourceApi.getBedrockModel(lodModelLocation);
            if (bedrockModel != null) {
                this.attachmentModelLod = AttachmentModelObject.fromPojo(bedrockModel);
                if (this.attachmentModelLod == null) CustomGun.LOGGER.debug("ClientAttachmentIndexInstance: Failed to create AttachmentModelObject (for lod) {}", lodModelLocation);
            } else {
                CustomGun.LOGGER.debug("ClientAttachmentIndexInstance: BedrockModel (for lod) {} not found", lodModelLocation);
            }
        }

        return true;
    }

    /**
     * 向后兼容：修正 display 里越界的 views 索引
     * <ul>
     *     旧资源包（以TaCZ为例）
     *     <li>{@code tacz:scope_elcan_4x} 存在 {@code views: [2]} 但模型只有一个{@code scope_view} 的情况</li>
     *     <li>原模组越界时会回退到第一个定位组，这里把越界的索引改成1（views是1-based）</li>
     *     <li>只修改内存中的 pojo，不主动写入资源包文件</li>
     * </ul>
     * 服务端侧见 {@link AttachmentIndexInstance#_correctScopeViewIndex}
     */
    private void _correctScopeViewIndex(@NotNull AttachmentModelObject attachmentModel) {
        int @Nullable [] scopeViewIndex = this.attachmentDisplayCache.getScopeViewIndex();
        if (scopeViewIndex == null) return;

        // 模型没有 scope_view 时不存在可映射的定位组，保持原值让校验按原样处理
        int viewCount = attachmentModel.getScopeViewCount();
        if (viewCount <= 0) return;

        for (int i = 0; i < scopeViewIndex.length; i++) {
            // 只处理越界偏大的情况，<= 0 是资源包本身非法，留给 checkScopeViewIndex 拒绝
            if (scopeViewIndex[i] <= viewCount) continue;

            CustomGun.LOGGER.debug("ClientAttachmentIndexInstance: scopeViewIndex[{}] = {} exceeds the {} scope_view node(s) of {}, corrected to 1",
                    i, scopeViewIndex[i], viewCount, this.attachmentDisplayCache.getModelLocation());
            scopeViewIndex[i] = 1;
        }
    }

    private static final int ERR_SCOPE_VIEW_FOV = 1;
    private static final int ERR_SCOPE_ZOOM_SCALE = 1 << 1;
    private static final int ERR_SCOPE_VIEW_INDEX = 1 << 2;
    private static final int ERR_SCOPE_LENGTH_MATCH = 1 << 3;
    @Override protected boolean isPojoValid() {
        if (!super.isPojoValid()) return false;

        int errorMask = 0;
        // AttachmentDisplay
        errorMask |= checkScopeViewFov(this.attachmentDisplayCache) ? ERR_SCOPE_VIEW_FOV : 0;
        errorMask |= checkScopeZoomScale(this.attachmentDisplayCache) ? ERR_SCOPE_ZOOM_SCALE : 0;
        errorMask |= checkScopeViewIndex(this.attachmentDisplayCache) ? ERR_SCOPE_VIEW_INDEX : 0;
        errorMask |= checkScopeLengthMatch(this.attachmentDisplayCache) ? ERR_SCOPE_LENGTH_MATCH : 0;
        if (errorMask != 0) {
            this.logAllErrors(errorMask);
            return false;
        }

        return true;
    }
    @Override protected void logAllErrors(int errorMask) {
        StringBuilder sb = new StringBuilder("ClientAttachmentIndexInstance: AttachmentDisplay ").append(this.getPojo().getDisplayIndexLocation()).append(" is invalid because:");
        if ((errorMask & ERR_SCOPE_VIEW_FOV) != 0) sb.append("\n\t- scopeViewFov <= 0");
        if ((errorMask & ERR_SCOPE_ZOOM_SCALE) != 0) sb.append("\n\t- scopeZoomScale < 1");
        if ((errorMask & ERR_SCOPE_VIEW_INDEX) != 0) sb.append("\n\t- scopeViewIndex < 1");
        if ((errorMask & ERR_SCOPE_LENGTH_MATCH) != 0) sb.append("\n\t- scopeViewFov, scopeZoomScale, scopeViewIndex length not match");
        CustomGun.LOGGER.debug(sb.toString());
    }
    public static boolean checkScopeViewFov(@NotNull AttachmentDisplay pojo) {
        float @Nullable [] scopeViewFov = pojo.getScopeViewFov();
        if (scopeViewFov == null || scopeViewFov.length == 0) return false;
        for (int i = 0; i < scopeViewFov.length; i++) {
            if (scopeViewFov[i] <= 0) return true;
        }
        return false;
    }
    public static boolean checkScopeZoomScale(@NotNull AttachmentDisplay pojo) {
        float @Nullable [] scopeZoomScale = pojo.getScopeZoomScale();
        if (scopeZoomScale == null || scopeZoomScale.length == 0) return false;
        for (int i = 0; i < scopeZoomScale.length; i++) {
            if (scopeZoomScale[i] < 1) return true;
        }
        return false;
    }
    public static boolean checkScopeViewIndex(@NotNull AttachmentDisplay pojo) {
        int @Nullable [] scopeViewIndex = pojo.getScopeViewIndex();
        if (scopeViewIndex == null || scopeViewIndex.length == 0) return false;
        for (int i = 0; i < scopeViewIndex.length; i++) {
            if (scopeViewIndex[i] < 1) return true;
        }
        return false;
    }
    public static boolean checkScopeLengthMatch(@NotNull AttachmentDisplay pojo) {
        float @Nullable [] scopeViewFov = pojo.getScopeViewFov();
        int length = scopeViewFov != null ? scopeViewFov.length : 0;
        float @Nullable [] scopeZoomScale = pojo.getScopeZoomScale();
        if (length != (scopeZoomScale != null ? scopeZoomScale.length : 0)) return true;
        int @Nullable [] scopeViewIndex = pojo.getScopeViewIndex();
        if (length != (scopeViewIndex != null ? scopeViewIndex.length : 0)) return true;
        return false;
    }

    // --------Getter--------

    public @Nullable AttachmentModelObject getAttachmentModel() {
        return this.attachmentModel;
    }
    public @Nullable AttachmentModelObject getAttachmentModelLod() {
        return this.attachmentModelLod;
    }

    public @Nullable AttachmentData getAttachmentData() {
        if (this.attachmentDataCache == null) {
            AttachmentData attachmentData = ResourceApi.getAttachmentData(this.getPojo().getDataLocation());
            if (attachmentData != null && attachmentData.isValid()) this.attachmentDataCache = attachmentData;
        }
        return this.attachmentDataCache;
    }
    public AttachmentDisplay getAttachmentDisplay() {
        return this.attachmentDisplayCache;
    }

    // --------Deprecated--------

    @Deprecated public String getName() {
        return this.getPojo().getNameLang();
    }
    @Deprecated public String getTooltipKey() {
        return this.getPojo().getTooltipLang();
    }
    @Deprecated public boolean isSight() {
        return this.attachmentDisplayCache.getEnableSight();
    }
    @Deprecated public boolean isScope() {
        return this.attachmentDisplayCache.getEnableScope();
    }
    @Deprecated public String getAdapterNodeName() {
        return this.attachmentDisplayCache.getAdapterNodeName();
    }
    @Deprecated public float[] getViewsFov() {
        return this.attachmentDisplayCache.getScopeViewFov();
    }
    @Deprecated public boolean isShowMuzzle() {
        return this.attachmentDisplayCache.getShowMuzzle();
    }
    @Deprecated public boolean isShowMount() {
        return this.attachmentDisplayCache.getShowMount();
    }
    @Deprecated public @Nullable _LaserDisplay getLaserConfig() {
        return this.attachmentDisplayCache.getLaserDisplay();
    }
    @Deprecated public Map<AttachmentSoundType, ResourceLocation> getSounds() {
        return this.attachmentDisplayCache.getAttachmentSounds();
    }
}
