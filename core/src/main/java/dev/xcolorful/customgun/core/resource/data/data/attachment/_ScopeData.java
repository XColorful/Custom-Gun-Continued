package dev.xcolorful.customgun.core.resource.data.data.attachment;

import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;
import dev.xcolorful.customgun.core.api.resource.data.data.attachment._ScopeDataTag;
import dev.xcolorful.customgun.core.developer.PlannedRefactor;
import dev.xcolorful.customgun.core.resource.ResourcePojo;
import dev.xcolorful.customgun.core.util.JsonUtils;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;

/**
 * TODO {@link PlannedRefactor#MOVE_SCOPE_VIEW_INDEX_TO_CORE}
 */
public class _ScopeData extends ResourcePojo<_ScopeData> {

    private boolean enableSight = false;
    private boolean enableScope = false;
    private float @Nullable [] scopeZoomScale;
    private int @Nullable [] scopeViewIndex;
    private float @Nullable [] scopeViewFov;
    private int @Nullable [] scopeZeroing;

    private static final _ScopeData PARSER = new _ScopeData();
    public static _ScopeData fromJson(JsonReader reader) throws IOException {
        return PARSER.fromJsonReader(reader);
    }
    @Override
    protected _ScopeData fromJsonReader(JsonReader reader) throws IOException {
        _ScopeData pojo = new _ScopeData();
        reader.beginObject(); {
            while (reader.hasNext()) {
                String key = reader.nextName();
                switch (key) {
                    case _ScopeDataTag.ENABLE_SIGHT -> pojo.enableSight = JsonUtils.readBoolean(reader);
                    case _ScopeDataTag.ENABLE_SCOPE -> pojo.enableScope = JsonUtils.readBoolean(reader);
                    case _ScopeDataTag.SCOPE_ZOOM_SCALE -> pojo.scopeZoomScale = JsonUtils.readFloatArray(reader);
                    case _ScopeDataTag.SCOPE_VIEW_INDEX -> pojo.scopeViewIndex = JsonUtils.readIntArray(reader);
                    case _ScopeDataTag.SCOPE_VIEW_FOV -> pojo.scopeViewFov = JsonUtils.readFloatArray(reader);
                    case _ScopeDataTag.SCOPE_ZEROING -> pojo.scopeZeroing = JsonUtils.readIntArray(reader);
                    default -> this.readCustomKey(reader, key);
                }
            }
        }
        reader.endObject();
        return pojo;
    }
    @Override
    protected boolean readCustomKey(JsonReader reader, String key) throws IOException {
        return super.readCustomKey(reader, key);
    }

    public static void toJson(JsonWriter writer, _ScopeData pojo) throws IOException {
        if (pojo != null) pojo.toJson(writer);
    }
    @Override
    public void toJson(JsonWriter writer) throws IOException {
        writer.beginObject(); {
            JsonUtils.writeBoolean(writer, _ScopeDataTag.ENABLE_SIGHT, this.enableSight);
            JsonUtils.writeBoolean(writer, _ScopeDataTag.ENABLE_SCOPE, this.enableScope);
            JsonUtils.writeFloatArray(writer, _ScopeDataTag.SCOPE_ZOOM_SCALE, this.scopeZoomScale);
            JsonUtils.writeIntArray(writer, _ScopeDataTag.SCOPE_VIEW_INDEX, this.scopeViewIndex);
            JsonUtils.writeFloatArray(writer, _ScopeDataTag.SCOPE_VIEW_FOV, this.scopeViewFov);
            JsonUtils.writeIntArray(writer, _ScopeDataTag.SCOPE_ZEROING, this.scopeZeroing);
            writeCustomValue(writer);
        }
        writer.endObject();
    }
    @Override
    protected void writeCustomValue(JsonWriter writer) {
        super.writeCustomValue(writer);
    }

    @Override
    protected void validatePojo() {
        if (ENABLE_BACK_COMPATIBILITY) this.applyBackCompatibility();

        this.setValid(true);
    }

    @Override
    protected _ScopeData copyTo(final _ScopeData pojo) {
        pojo.setEnableSight(this.enableSight);
        pojo.setEnableScope(this.enableScope);
        float @Nullable [] scopeZoomScale; {
            scopeZoomScale = this.scopeZoomScale != null ? this.scopeZoomScale.clone() : null;
        } pojo.setScopeZoomScale(scopeZoomScale);
        int @Nullable [] scopeViewIndex; {
            scopeViewIndex = this.scopeViewIndex != null ? this.scopeViewIndex.clone() : null;
        } pojo.setScopeViewIndex(scopeViewIndex);
        float @Nullable [] scopeViewFov; {
            scopeViewFov = this.scopeViewFov != null ? this.scopeViewFov.clone() : null;
        } pojo.setScopeViewFov(scopeViewFov);
        int @Nullable [] scopeZeroing; {
            scopeZeroing = this.scopeZeroing != null ? this.scopeZeroing.clone() : null;
        } pojo.setScopeZeroing(scopeZeroing);
        return pojo;
    }

    @Override
    public _ScopeData copy() {
        _ScopeData pojo = copyTo(new _ScopeData());
        pojo.setValid(this.isValid());
        return pojo;
    }

    // --------Getter & Setter--------

    public boolean getEnableSight() {
        return enableSight;
    }
    public boolean getEnableScope() {
        return enableScope;
    }
    public float @Nullable [] getScopeZoomScale() {
        return scopeZoomScale;
    }
    public int @Nullable [] getScopeViewIndex() {
        return scopeViewIndex;
    }
    public float @Nullable [] getScopeViewFov() {
        return scopeViewFov;
    }
    public int @Nullable [] getScopeZeroing() {
        return scopeZeroing;
    }

    public void setEnableSight(boolean enableSight) {
        this.enableSight = enableSight;
    }
    public void setEnableScope(boolean enableScope) {
        this.enableScope = enableScope;
    }
    public void setScopeZoomScale(float @Nullable [] scopeZoomScale) {
        this.scopeZoomScale = scopeZoomScale;
    }
    public void setScopeViewIndex(int @Nullable [] scopeViewIndex) {
        this.scopeViewIndex = scopeViewIndex;
    }
    public void setScopeViewFov(float @Nullable [] scopeViewFov) {
        this.scopeViewFov = scopeViewFov;
    }
    public void setScopeZeroing(int @Nullable [] scopeZeroing) {
        this.scopeZeroing = scopeZeroing;
    }

    // --------Back compatibility--------

    @Override
    public _ScopeData applyBackCompatibility() {
        super.applyBackCompatibility();

        this.applyScopeBackCompatibility();
        return this;
    }
    /**
     * 不自动补 {@link #scopeZeroing}
     */
    public void applyScopeBackCompatibility() {
        if (this.scopeZoomScale == null) return;
        int scopeViews = this.scopeZoomScale.length;

        // 填补省略的view index (通常只有1个)
        if (this.scopeViewIndex == null) {
            this.scopeViewIndex = new int[scopeViews];
            for (int i = 0; i < scopeViews; i++) {
                this.scopeViewIndex[i] = i + 1;
            }
        }

        if (this.scopeViewFov == null || this.scopeViewFov.length == 0) {
            this.scopeViewFov = new float[]{70.0F}; // 旧默认值
        }

        // scope view fov 长度不足则自循环展开
        if (this.scopeViewFov.length != scopeViews) {
            float[] expanded = new float[scopeViews];
            for (int i = 0; i < scopeViews; i++) {
                expanded[i] = this.scopeViewFov[i % this.scopeViewFov.length];
            }
            this.scopeViewFov = expanded;
        }
    }
}
