package dev.xcolorful.customgun.core.resource.instance.data;

import dev.xcolorful.customgun.CustomGun;
import dev.xcolorful.customgun.core.api.item.attachment.AttachmentCategory;
import dev.xcolorful.customgun.core.api.resource.ResourceApi;
import dev.xcolorful.customgun.core.resource.data.data.AttachmentData;
import dev.xcolorful.customgun.core.resource.data.data.attachment._ScopeData;
import dev.xcolorful.customgun.core.resource.data.index.AttachmentIndex;
import dev.xcolorful.customgun.core.resource.instance.PojoInstance;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class AttachmentIndexInstance extends PojoInstance<AttachmentIndex> {

    private AttachmentData attachmentDataCache;

    private AttachmentIndexInstance(@NotNull AttachmentIndex pojo) {
        super(pojo);
    }

    public static @Nullable AttachmentIndexInstance fromPojo(AttachmentIndex pojo) {
        if (pojo == null) return null;
        AttachmentIndexInstance instance = new AttachmentIndexInstance(pojo);
        if (!instance.isPojoValid()) return null;
        else return instance;
    }

    @Override public boolean resetCache() {
        var pojo = this.getPojo();

        this.attachmentDataCache = ResourceApi.getAttachmentData(pojo.getDataLocation());
        if (this.attachmentDataCache == null) {
            CustomGun.LOGGER.debug("AttachmentIndexInstance: AttachmentData {} not found", pojo.getDataLocation());
            return false;
        } else if (!this.attachmentDataCache.isValid()) {
            CustomGun.LOGGER.debug("AttachmentIndexInstance: AttachmentData {} not valid", pojo.getDataLocation());
            return false;
        }

        @Nullable _ScopeData scopeData = this.attachmentDataCache.getScopeData();
        if (scopeData != null) {
            this._correctScopeViewIndex(scopeData);
        }

        return true;
    }

    /**
     * 向后兼容：修正 display 里错位的 views 索引
     * <ul>
     *     旧资源包（以TaCZ为例）
     *     <li>{@code tacz:scope_elcan_4x} 存在 {@code views: [2]} 但模型只有一个{@code scope_view} 的情况</li>
     *     <li>原模组越界时会回退到第一个定位组，服务端没有资源包模型信息</li>
     *     <li>只做基本检查，即从 1 开始计数，对于旧资源包（以TaCZ为例）通常能修复</li>
     *     <li>只修改内存中的 pojo，不主动写入资源包文件</li>
     *     <li>实际上服务端侧修复覆盖不到任何旧枪包，但防止枪包作者还残留错误的写法</li>
     * </ul>
     */
    private void _correctScopeViewIndex(_ScopeData scopeData) {
        int @Nullable [] scopeViewIndex = scopeData.getScopeViewIndex();
        if (scopeViewIndex == null) return;

        if (scopeViewIndex.length == 0) return;
        int minScopeViewIndex = Integer.MAX_VALUE;
        for (int i = 0; i < scopeViewIndex.length; i++) {
            if (scopeViewIndex[i] == 1) return;
            else if (scopeViewIndex[i] < 1) {
                // 只处理越界偏大的情况，<= 0 是资源包本身非法，留给 checkScopeViewIndex 拒绝
                return;
            }
            else minScopeViewIndex = Math.min(minScopeViewIndex, scopeViewIndex[i]);
        }

        // 修正
        int correctionOffset = 1 - minScopeViewIndex; // 比1往上多少，就往下偏移多少
        for (int i = 0; i < scopeViewIndex.length; i++) {
            scopeViewIndex[i] += correctionOffset;
        }
    }

    private static final int ERR_SCOPE_VIEW_FOV = 1;
    private static final int ERR_SCOPE_ZOOM_SCALE = 1 << 1;
    private static final int ERR_SCOPE_VIEW_INDEX = 1 << 2;
    private static final int ERR_SCOPE_LENGTH_MATCH = 1 << 3;
    private static final int ERR_SCOPE_ZEROING = 1 << 4;
    @Override protected boolean isPojoValid() {
        if (!super.isPojoValid()) return false;

        var pojo = this.getPojo();

        // AttachmentIndex
        if (pojo.getSlotSort() > 65536) CustomGun.LOGGER.warn("AttachmentIndexInstance: AttachmentIndex slotSort {} > 65536", pojo.getSlotSort());

        int errorMask = 0;
        // AttachmentData
        @Nullable _ScopeData scopeData = this.getAttachmentData().getScopeData();
        if (scopeData != null) {
            errorMask |= checkScopeViewFov(scopeData) ? ERR_SCOPE_VIEW_FOV : 0;
            errorMask |= checkScopeZoomScale(scopeData) ? ERR_SCOPE_ZOOM_SCALE : 0;
            errorMask |= checkScopeViewIndex(scopeData) ? ERR_SCOPE_VIEW_INDEX : 0;
            errorMask |= checkScopeLengthMatch(scopeData) ? ERR_SCOPE_LENGTH_MATCH : 0;
            errorMask |= checkScopeZeroing(scopeData) ? ERR_SCOPE_ZEROING : 0;
        }
        if (errorMask != 0) {
            this.logAllErrors(errorMask);
            return false;
        }

        return true;
    }
    @Override protected void logAllErrors(int errorMask) {
        StringBuilder sb = new StringBuilder("AttachmentIndexInstance: AttachmentData ").append(this.getPojo().getDataLocation()).append(" is invalid because:");
        if ((errorMask & ERR_SCOPE_VIEW_FOV) != 0) sb.append("\n\t- scopeViewFov <= 0");
        if ((errorMask & ERR_SCOPE_ZOOM_SCALE) != 0) sb.append("\n\t- scopeZoomScale < 1");
        if ((errorMask & ERR_SCOPE_VIEW_INDEX) != 0) sb.append("\n\t- scopeViewIndex < 1");
        if ((errorMask & ERR_SCOPE_LENGTH_MATCH) != 0) sb.append("\n\t- scopeViewFov, scopeZoomScale, scopeViewIndex length not match");
        if ((errorMask & ERR_SCOPE_ZEROING) != 0) sb.append("\n\t- scopeZeroing < 0");
        CustomGun.LOGGER.debug(sb.toString());
    }
    public static boolean checkScopeViewFov(@NotNull _ScopeData scopeData) {
        float @Nullable [] scopeViewFov = scopeData.getScopeViewFov();
        if (scopeViewFov == null || scopeViewFov.length == 0) return false;
        for (int i = 0; i < scopeViewFov.length; i++) {
            if (scopeViewFov[i] <= 0) return true;
        }
        return false;
    }
    public static boolean checkScopeZoomScale(@NotNull _ScopeData scopeData) {
        float @Nullable [] scopeZoomScale = scopeData.getScopeZoomScale();
        if (scopeZoomScale == null || scopeZoomScale.length == 0) return false;
        for (int i = 0; i < scopeZoomScale.length; i++) {
            if (scopeZoomScale[i] < 1) return true;
        }
        return false;
    }
    public static boolean checkScopeViewIndex(@NotNull _ScopeData scopeData) {
        int @Nullable [] scopeViewIndex = scopeData.getScopeViewIndex();
        if (scopeViewIndex == null || scopeViewIndex.length == 0) return false;
        for (int i = 0; i < scopeViewIndex.length; i++) {
            if (scopeViewIndex[i] < 1) return true;
        }
        return false;
    }
    public static boolean checkScopeLengthMatch(@NotNull _ScopeData scopeData) {
        float @Nullable [] scopeViewFov = scopeData.getScopeViewFov();
        int length = scopeViewFov != null ? scopeViewFov.length : 0;
        float @Nullable [] scopeZoomScale = scopeData.getScopeZoomScale();
        if (length != (scopeZoomScale != null ? scopeZoomScale.length : 0)) return true;
        int @Nullable [] scopeViewIndex = scopeData.getScopeViewIndex();
        if (length != (scopeViewIndex != null ? scopeViewIndex.length : 0)) return true;
        return false;
    }
    public static boolean checkScopeZeroing(@NotNull _ScopeData scopeData) {
        int @Nullable [] scopeZeroing = scopeData.getScopeZeroing();
        if (scopeZeroing == null || scopeZeroing.length == 0) return false;
        for (int i = 0; i < scopeZeroing.length; i++) {
            if (scopeZeroing[i] < 0) return true;
        }
        return false;
    }

    // --------Getter--------

    public AttachmentData getAttachmentData() {
        return this.attachmentDataCache;
    }

    // --------Deprecated--------

    @Deprecated public int getSort() {
        return this.getPojo().getSlotSort();
    }
    @Deprecated public AttachmentCategory getType() {
        return this.getPojo().getAttachmentCategory();
    }
}