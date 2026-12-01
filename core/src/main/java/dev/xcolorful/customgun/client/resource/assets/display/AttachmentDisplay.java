package dev.xcolorful.customgun.client.resource.assets.display;

import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;
import dev.xcolorful.customgun.client.api.sound.attachment.AttachmentSoundType;
import dev.xcolorful.customgun.client.resource.instance.data.ClientAttachmentIndexInstance;
import dev.xcolorful.customgun.core.api.resource.ResourceTag;
import dev.xcolorful.customgun.core.api.resource.assets.display.AttachmentDisplayTag;
import dev.xcolorful.customgun.core.resource.data.data.attachment._ScopeData;
import dev.xcolorful.customgun.core.util.JsonUtils;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

public final class AttachmentDisplay extends _AssetsDisplay<AttachmentDisplay> {

    // 模型
    private @Nullable _LodDisplay lodDisplay;
    private @Nullable String adapterNodeName;

    // 显示
    private boolean enableSight = false;
    private boolean enableScope = false;
    private float @Nullable [] scopeZoomScale;
    private int @Nullable [] scopeViewIndex;
    private float @Nullable [] scopeViewFov;
    private boolean showMuzzle = false;
    private boolean showMount = true;
    private Map<String, _ModelNodeTextDisplay> modelNodeTextDisplay;
    private @Nullable _LaserDisplay laserDisplay;
    private Map<AttachmentSoundType, ResourceLocation> attachmentSounds;

    private static final AttachmentDisplay PARSER = new AttachmentDisplay();
    public static AttachmentDisplay fromJson(JsonReader reader) throws IOException {
        return PARSER.fromJsonReader(reader);
    }
    @Override
    protected AttachmentDisplay fromJsonReader(JsonReader reader) throws IOException {
        AttachmentDisplay pojo = new AttachmentDisplay();
        reader.beginObject(); {
            while (reader.hasNext()) {
                String key = reader.nextName();
                switch (key) {
                    case AttachmentDisplayTag.MODEL_LOCATION, AttachmentDisplayTag.MODEL_LOCATION_OLD1 -> pojo.setModelLocation(JsonUtils.readResourceLocation(reader));
                    case AttachmentDisplayTag.TEXTURE_LOCATION, AttachmentDisplayTag.TEXTURE_LOCATION_OLD1 -> pojo.setTextureLocation(JsonUtils.readResourceLocation(reader));
                    case AttachmentDisplayTag.SLOT_TEXTURE_LOCATION, AttachmentDisplayTag.SLOT_TEXTURE_LOCATION_OLD1 -> pojo.setSlotTextureLocation(JsonUtils.readResourceLocation(reader));

                    case AttachmentDisplayTag.LOD_DISPLAY, AttachmentDisplayTag.LOD_DISPLAY_OLD1 -> pojo.lodDisplay = JsonUtils.read(reader, _LodDisplay::fromJson);
                    case AttachmentDisplayTag.ADAPTER_NODE_NAME, AttachmentDisplayTag.ADAPTER_NODE_NAME_OLD1 -> pojo.adapterNodeName = JsonUtils.readString(reader);

                    case AttachmentDisplayTag.ENABLE_SIGHT, AttachmentDisplayTag.ENABLE_SIGHT_OLD1 -> pojo.enableSight = JsonUtils.readBoolean(reader);
                    case AttachmentDisplayTag.ENABLE_SCOPE, AttachmentDisplayTag.ENABLE_SCOPE_OLD1 -> pojo.enableScope = JsonUtils.readBoolean(reader);
                    case AttachmentDisplayTag.SCOPE_ZOOM_SCALE, AttachmentDisplayTag.SCOPE_ZOOM_SCALE_OLD1 -> pojo.scopeZoomScale = JsonUtils.readFloatArray(reader);
                    case AttachmentDisplayTag.SCOPE_VIEW_INDEX, AttachmentDisplayTag.SCOPE_VIEW_INDEX_OLD1 -> pojo.scopeViewIndex = JsonUtils.readIntArray(reader);
                    case AttachmentDisplayTag.SCOPE_VIEW_FOV, AttachmentDisplayTag.SCOPE_VIEW_FOV_OLD2 -> pojo.scopeViewFov = JsonUtils.readFloatArray(reader); case AttachmentDisplayTag.SCOPE_VIEW_FOV_OLD1 -> pojo.scopeViewFov = new float[]{JsonUtils.readFloat(reader)};
                    case AttachmentDisplayTag.SHOW_MUZZLE -> pojo.showMuzzle = JsonUtils.readBoolean(reader);
                    case AttachmentDisplayTag.SHOW_MOUNT -> pojo.showMount = JsonUtils.readBoolean(reader);
                    case AttachmentDisplayTag.MODEL_NODE_TEXT_DISPLAY, AttachmentDisplayTag.MODEL_NODE_TEXT_DISPLAY_OLD1 -> pojo.modelNodeTextDisplay = JsonUtils.readString2ObjectMap(reader, _ModelNodeTextDisplay::fromJson);
                    case AttachmentDisplayTag.LASER_DISPLAY, AttachmentDisplayTag.LASER_DISPLAY_OLD1 -> pojo.laserDisplay = JsonUtils.read(reader, _LaserDisplay::fromJson);
                    case AttachmentDisplayTag.ATTACHMENT_SOUNDS, AttachmentDisplayTag.ATTACHMENT_SOUNDS_OLD1 -> pojo.attachmentSounds = JsonUtils.readObject2ObjectMap(reader, AttachmentSoundType::fromString, JsonUtils::readResourceLocation);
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

    public static void toJson(JsonWriter writer, AttachmentDisplay pojo) throws IOException {
        if (pojo != null) pojo.toJson(writer);
    }
    @Override
    public void toJson(JsonWriter writer) throws IOException {
        writer.beginObject(); {
            JsonUtils.writeResourceLocation(writer, AttachmentDisplayTag.MODEL_LOCATION, this.getModelLocation());
            JsonUtils.writeResourceLocation(writer, AttachmentDisplayTag.TEXTURE_LOCATION, this.getTextureLocation());
            JsonUtils.writeResourceLocation(writer, AttachmentDisplayTag.SLOT_TEXTURE_LOCATION, this.getSlotTextureLocation());

            JsonUtils.write(writer, AttachmentDisplayTag.LOD_DISPLAY, this.lodDisplay, _LodDisplay::toJson);
            JsonUtils.writeString(writer, AttachmentDisplayTag.ADAPTER_NODE_NAME, this.adapterNodeName);

            JsonUtils.writeBoolean(writer, AttachmentDisplayTag.ENABLE_SIGHT, this.enableSight);
            JsonUtils.writeBoolean(writer, AttachmentDisplayTag.ENABLE_SCOPE, this.enableScope);
            JsonUtils.writeFloatArray(writer, AttachmentDisplayTag.SCOPE_ZOOM_SCALE, this.scopeZoomScale);
            JsonUtils.writeIntArray(writer, AttachmentDisplayTag.SCOPE_VIEW_INDEX, this.scopeViewIndex);
            JsonUtils.writeFloatArray(writer, AttachmentDisplayTag.SCOPE_VIEW_FOV, this.scopeViewFov);
            JsonUtils.writeBoolean(writer, AttachmentDisplayTag.SHOW_MUZZLE, this.showMuzzle);
            JsonUtils.writeBoolean(writer, AttachmentDisplayTag.SHOW_MOUNT, this.showMount);
            JsonUtils.writeString2ObjectMap(writer, AttachmentDisplayTag.MODEL_NODE_TEXT_DISPLAY, this.modelNodeTextDisplay, _ModelNodeTextDisplay::toJson);
            JsonUtils.write(writer, AttachmentDisplayTag.LASER_DISPLAY, this.laserDisplay, _LaserDisplay::toJson);
            JsonUtils.writeObject2ObjectMap(writer, AttachmentDisplayTag.ATTACHMENT_SOUNDS, this.attachmentSounds, AttachmentSoundType::toString, JsonUtils::writeResourceLocationValue);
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

        super.validatePojo();
        if (!this.isValid()) return;

        boolean n1 = (this.getSlotTextureLocation() == null | this.modelNodeTextDisplay == null | this.attachmentSounds == null);
        if (n1) {
            this.setValid(false);
            return;
        }
        if (this.lodDisplay != null) this.lodDisplay.validate();
        if (this.laserDisplay != null) this.laserDisplay.validate();
        boolean v1 = ((this.lodDisplay == null || this.lodDisplay.isValid()) & (this.laserDisplay == null || this.laserDisplay.isValid()));
        if (!v1) {
            this.setValid(false);
            return;
        }

        for (_ModelNodeTextDisplay data : this.modelNodeTextDisplay.values()) {
            data.validate();
            if (!data.isValid()) {
                this.setValid(false);
                return;
            }
        }

        this.setValid(true);
    }

    @Override
    protected AttachmentDisplay copyTo(final AttachmentDisplay pojo) {
        super.copyTo(pojo);

        @Nullable _LodDisplay lodDisplay = null; {
            if (this.lodDisplay != null) lodDisplay = this.lodDisplay.copy();
        } pojo.setLodDisplay(lodDisplay);
        pojo.setAdapterNodeName(this.adapterNodeName);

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
        pojo.setShowMuzzle(this.showMuzzle);
        pojo.setShowMount(this.showMount);
        Map<String, _ModelNodeTextDisplay> modelNodeTextDisplay = new HashMap<>(); {
            for (var entry : this.modelNodeTextDisplay.entrySet()) {
                modelNodeTextDisplay.put(entry.getKey(), entry.getValue().copy());
            }
        } pojo.setModelNodeTextDisplay(modelNodeTextDisplay);
        @Nullable _LaserDisplay laserDisplay = null; {
            if (this.laserDisplay != null) laserDisplay = this.laserDisplay.copy();
        } pojo.setLaserDisplay(laserDisplay);
        Map<AttachmentSoundType, ResourceLocation> attachmentSounds = new HashMap<>(); {
            for (var entry : this.attachmentSounds.entrySet()) {
                attachmentSounds.put(entry.getKey(), entry.getValue());
            }
        } pojo.setAttachmentSounds(attachmentSounds);
        return pojo;
    }

    @Override
    public AttachmentDisplay copy() {
        AttachmentDisplay pojo = copyTo(new AttachmentDisplay());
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
    public @Nullable _LodDisplay getLodDisplay() {
        return lodDisplay;
    }
    public @Nullable String getAdapterNodeName() {
        return adapterNodeName;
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
    public boolean getShowMuzzle() {
        return showMuzzle;
    }
    public boolean getShowMount() {
        return showMount;
    }
    public Map<String, _ModelNodeTextDisplay> getModelNodeTextDisplay() {
        return modelNodeTextDisplay;
    }
    public @Nullable _LaserDisplay getLaserDisplay() {
        return laserDisplay;
    }
    public Map<AttachmentSoundType, ResourceLocation> getAttachmentSounds() {
        return attachmentSounds;
    }

    public void setEnableSight(boolean enableSight) {
        this.enableSight = enableSight;
    }
    public void setEnableScope(boolean enableScope) {
        this.enableScope = enableScope;
    }
    public void setLodDisplay(_LodDisplay lodDisplay) {
        this.lodDisplay = lodDisplay;
    }
    public void setAdapterNodeName(String adapterNodeName) {
        this.adapterNodeName = adapterNodeName;
    }
    public void setScopeZoomScale(float[] scopeZoomScale) {
        this.scopeZoomScale = scopeZoomScale;
    }
    public void setScopeViewIndex(int[] scopeViewIndex) {
        this.scopeViewIndex = scopeViewIndex;
    }
    public void setScopeViewFov(float[] scopeViewFov) {
        this.scopeViewFov = scopeViewFov;
    }
    public void setShowMuzzle(boolean showMuzzle) {
        this.showMuzzle = showMuzzle;
    }
    public void setShowMount(boolean showMount) {
        this.showMount = showMount;
    }
    public void setModelNodeTextDisplay(Map<String, _ModelNodeTextDisplay> modelNodeTextDisplay) {
        this.modelNodeTextDisplay = modelNodeTextDisplay;
    }
    public void setLaserDisplay(_LaserDisplay laserDisplay) {
        this.laserDisplay = laserDisplay;
    }
    public void setAttachmentSounds(Map<AttachmentSoundType, ResourceLocation> attachmentSounds) {
        this.attachmentSounds = attachmentSounds;
    }

    // --------Back compatibility--------

    @Override
    public AttachmentDisplay applyBackCompatibility() {
        super.applyBackCompatibility();
        this.setSlotTextureLocation(this.getSlotTextureLocation() == null ? ResourceTag.NULL_LOCATION : this.getSlotTextureLocation());

        if (this.lodDisplay != null) this.lodDisplay.applyBackCompatibility();
        this.adapterNodeName = this.adapterNodeName == null ? "" : this.adapterNodeName;

        if (this.modelNodeTextDisplay == null) this.modelNodeTextDisplay = new HashMap<>();
        else this.modelNodeTextDisplay.values().forEach(_ModelNodeTextDisplay::applyBackCompatibility);

        this.attachmentSounds = this.attachmentSounds == null ? new HashMap<>() : this.attachmentSounds;

        this.applyScopeBackCompatibility();
        return this;
    }
    /**
     * 对齐 {@link _ScopeData#applyScopeBackCompatibility()}
     * {@link ClientAttachmentIndexInstance#checkScopeLengthMatch}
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