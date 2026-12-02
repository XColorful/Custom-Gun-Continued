package dev.xcolorful.customgun.client.resource.instance.data;

import dev.xcolorful.customgun.CustomGun;
import dev.xcolorful.customgun.client.api.resource.ClientResourceApi;
import dev.xcolorful.customgun.client.api.sound.attachment.AttachmentSoundType;
import dev.xcolorful.customgun.client.model.AttachmentModelObject;
import dev.xcolorful.customgun.client.resource.assets.display.AttachmentDisplay;
import dev.xcolorful.customgun.client.resource.assets.display._LaserDisplay;
import dev.xcolorful.customgun.client.resource.assets.display._LodDisplay;
import dev.xcolorful.customgun.client.resource.assets.model.BedrockModel;
import dev.xcolorful.customgun.client.resource.instance.assets.GunDisplayInstance;
import dev.xcolorful.customgun.core.api.resource.ResourceApi;
import dev.xcolorful.customgun.core.resource.ResourcePojo;
import dev.xcolorful.customgun.core.resource.data.data.AttachmentData;
import dev.xcolorful.customgun.core.resource.data.data.attachment._ScopeData;
import dev.xcolorful.customgun.core.resource.data.index.AttachmentIndex;
import dev.xcolorful.customgun.core.resource.instance.PojoInstance;
import dev.xcolorful.customgun.core.resource.instance.data.AttachmentIndexInstance;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 *
 * <ul>
 *     <li>与 {@link ClientGunIndexInstance} 不同的是，刚需 {@link #getAttachmentData()} 不为空</li>
 *     <li>类比：相当于内置 {@link GunDisplayInstance} 的 {@link ClientGunIndexInstance}</li>
 *     <li>为了向后兼容旧格式（瞄具参数写在资源包），创建本类时会在从服务端同步的 {@link _ScopeData} 为空时，尝试取资源包的 {@link AttachmentDisplay} 进行覆盖</li>
 *     <li>在确定纯客户端执行的环境下，用 {@link ClientResourceApi#getClientAttachmentIndexInstance} 比 {@link ResourceApi#getAttachmentIndexInstance} 要快一点，但不保证有 {@link AttachmentIndexInstance}</li>
 * </ul>
 */
public final class ClientAttachmentIndexInstance extends PojoInstance<AttachmentIndex> {

    private @Nullable AttachmentModelObject attachmentModel;
    private @Nullable AttachmentModelObject attachmentModelLod;

    private AttachmentData attachmentDataCache;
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

        this.attachmentDataCache = ResourceApi.getAttachmentData(pojo.getDataLocation());
        if (this.attachmentDataCache == null) {
            CustomGun.LOGGER.debug("ClientAttachmentIndexInstance: AttachmentData {} not found", pojo.getDataLocation());
            return false;
        } else if (!this.attachmentDataCache.isValid()) {
            CustomGun.LOGGER.debug("ClientAttachmentIndexInstance: AttachmentData {} not valid", pojo.getDataLocation());
            return false;
        }

        this.attachmentDisplayCache = ClientResourceApi.getAttachmentDisplay(pojo.getDisplayIndexLocation());
        if (this.attachmentDisplayCache == null) {
            CustomGun.LOGGER.debug("ClientAttachmentIndexInstance: AttachmentDisplay {} not found", pojo.getDisplayIndexLocation());
            return false;
        } else if (!this.attachmentDisplayCache.isValid()) {
            CustomGun.LOGGER.debug("ClientAttachmentIndexInstance: AttachmentDisplay {} not valid", pojo.getDisplayIndexLocation());
            return false;
        }

        this._moveScopeDataToAttachmentData(this.attachmentDataCache, this.attachmentDisplayCache);

        @Nullable var modelLocation = this.attachmentDisplayCache.getModelLocation();
        if (modelLocation != null) {
            @Nullable BedrockModel bedrockModel = ClientResourceApi.getBedrockModel(modelLocation);
            if (bedrockModel != null) {
                this.attachmentModel = AttachmentModelObject.fromPojo(bedrockModel);
                if (this.attachmentModel != null) {
                    @Nullable _ScopeData scopeData = this.attachmentDataCache.getScopeData();
                    if (scopeData != null) {
                    // 把 display 里的 scope/sight 标记同步到模型，否则倍镜不会走模板渲染，ocular 会显示成黑色
                    this.attachmentModel.setEnableScope(scopeData.getEnableScope());
                    this.attachmentModel.setEnableSight(scopeData.getEnableSight());
                    this.attachmentModel.setTextShowList(this.attachmentDisplayCache.getModelNodeTextDisplay());
                    this._correctScopeViewIndex(this.attachmentModel); // 向后兼容
                    }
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
     * 向后兼容：把 display 里瞄具数据移到 {@link AttachmentData}
     * <ul>
     *     <li>没有反向复制：新枪包要么数据包/资源包都写（兼容旧代码），要么只写数据包</li>
     *     <li>只根据 {@link AttachmentDisplay} 判断，服务端可能有自动补数据（{@link AttachmentData#autoInferScopeZeroing}）</li>
     *     <li>可能会出现 {@link _ScopeData#getEnableSight()} 和 {@link _ScopeData#getEnableScope()} 不一致</li>
     *     <li>只对 {@link _ScopeData} 自身做 {@link ResourcePojo#isValid()} 保证，不保证影响原 {@link AttachmentData#isValid()}，目前由 {@link AttachmentData#scopeData} 声明</li>
     * </ul>
     */
    @SuppressWarnings("all")
    private void _moveScopeDataToAttachmentData(@NotNull AttachmentData attachmentData,
                                                @NotNull AttachmentDisplay attachmentDisplay) {
        if ( // 检查是否为瞄具
                !attachmentDisplay.getEnableSight() | !attachmentDisplay.getEnableScope() // 没启用sight/scope
                && attachmentDisplay.getScopeViewIndex() == null // 没有开镜view位置
        ) return;

        @Nullable _ScopeData scopeData = attachmentData.getScopeData(); {
            if (scopeData == null) scopeData = new _ScopeData();
            scopeData.setEnableSight(attachmentDisplay.getEnableSight());
            scopeData.setEnableScope(attachmentDisplay.getEnableScope());
            scopeData.setScopeZoomScale(attachmentDisplay.getScopeZoomScale());
            scopeData.setScopeViewIndex(attachmentDisplay.getScopeViewIndex());
            scopeData.setScopeViewFov(attachmentDisplay.getScopeViewFov());
        }
        scopeData.validate();
        if (scopeData.isValid()) {
            attachmentData.setScopeData(scopeData);
        }
    }

    /**
     * 执行本方法前确保已做 {@link #_moveScopeDataToAttachmentData}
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
        @Nullable _ScopeData scopeData = this.attachmentDataCache.getScopeData();
        if (scopeData == null) return;
        int @Nullable [] scopeViewIndex = scopeData.getScopeViewIndex();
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
        @Nullable _ScopeData scopeData = this.attachmentDataCache.getScopeData();
        if (scopeData != null) {
            // super.isPojoValid 已经调了 this.resetCache -> this._moveScopeDataToAttachmentData
        errorMask |= checkScopeViewFov(scopeData) ? ERR_SCOPE_VIEW_FOV : 0;
        errorMask |= checkScopeZoomScale(scopeData) ? ERR_SCOPE_ZOOM_SCALE : 0;
        errorMask |= checkScopeViewIndex(scopeData) ? ERR_SCOPE_VIEW_INDEX : 0;
        errorMask |= checkScopeLengthMatch(scopeData) ? ERR_SCOPE_LENGTH_MATCH : 0;
        }
        if (errorMask != 0) {
            this.logAllErrors(errorMask);
            return false;
        }

        return true;
    }
    @Override protected void logAllErrors(int errorMask) {
        StringBuilder sb = new StringBuilder("ClientAttachmentIndexInstance: AttachmentData ").append(this.getPojo().getDataLocation()).append(" is invalid because:");
        if ((errorMask & ERR_SCOPE_VIEW_FOV) != 0) sb.append("\n\t- scopeViewFov <= 0");
        if ((errorMask & ERR_SCOPE_ZOOM_SCALE) != 0) sb.append("\n\t- scopeZoomScale < 1");
        if ((errorMask & ERR_SCOPE_VIEW_INDEX) != 0) sb.append("\n\t- scopeViewIndex < 1");
        if ((errorMask & ERR_SCOPE_LENGTH_MATCH) != 0) sb.append("\n\t- scopeViewFov, scopeZoomScale, scopeViewIndex length not match");
        CustomGun.LOGGER.debug(sb.toString());
    }
    public static boolean checkScopeViewFov(@NotNull _ScopeData scopeData) {
        return AttachmentIndexInstance.checkScopeViewFov(scopeData);
    }
    public static boolean checkScopeZoomScale(@NotNull _ScopeData scopeData) {
        return AttachmentIndexInstance.checkScopeZoomScale(scopeData);
    }
    public static boolean checkScopeViewIndex(@NotNull _ScopeData scopeData) {
        return AttachmentIndexInstance.checkScopeViewIndex(scopeData);
    }
    public static boolean checkScopeLengthMatch(@NotNull _ScopeData scopeData) {
        return AttachmentIndexInstance.checkScopeLengthMatch(scopeData);
    }

    // --------Getter--------

    public @Nullable AttachmentModelObject getAttachmentModel() {
        return this.attachmentModel;
    }
    public @Nullable AttachmentModelObject getAttachmentModelLod() {
        return this.attachmentModelLod;
    }

    public AttachmentData getAttachmentData() {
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
        @Nullable _ScopeData scopeData = this.attachmentDataCache.getScopeData();
        return scopeData != null && scopeData.getEnableSight();
    }
    @Deprecated public boolean isScope() {
        @Nullable _ScopeData scopeData = this.attachmentDataCache.getScopeData();
        return scopeData != null && scopeData.getEnableScope();
    }
    @Deprecated public String getAdapterNodeName() {
        return this.attachmentDisplayCache.getAdapterNodeName();
    }
    @Deprecated public float[] getViewsFov() {
        @Nullable _ScopeData scopeData = this.attachmentDataCache.getScopeData();
        return scopeData != null ? scopeData.getScopeViewFov() : null;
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
