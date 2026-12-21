package dev.xcolorful.customgun.client.api.minecraft.model;

import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;
import dev.xcolorful.customgun.core.api.minecraft.model.ItemTransformContext;
import dev.xcolorful.customgun.core.api.minecraft.model.ItemTransformContextTag;
import dev.xcolorful.customgun.core.resource.ResourcePojo;
import dev.xcolorful.customgun.core.util.JsonUtils;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import net.minecraft.world.item.ItemDisplayContext;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;

/**
 * 原版 {@code ItemTransforms} 的跨版本包装
 * <ul>
 *     <li>[1.20.1, 26.1.x) {@code net.minecraft.client.renderer.block.model.ItemTransforms}</li>
 *     <li>[26.1.x, ) {@code net.minecraft.client.resources.model.cuboid.ItemTransforms}</li>
 *     <li>8 个上下文字段保留可空以区分“未配置”；缺省上下文的缓存值填充为原版 {@code NO_TRANSFORM}，左手缺省时沿用原版反序列化语义回退到右手</li>
 *     <li>{@code _transforms} 在 validate 后按枚举序号构建一次，元素为对应版本的原版 {@code ItemTransform}，调用方请使用 {@code var} 接收</li>
 * </ul>
 */
public final class _ItemTransforms extends ResourcePojo<_ItemTransforms> {

    private @Nullable _ItemTransform thirdPersonLeftHand;
    private @Nullable _ItemTransform thirdPersonRightHand;
    private @Nullable _ItemTransform firstPersonLeftHand;
    private @Nullable _ItemTransform firstPersonRightHand;
    private @Nullable _ItemTransform head;
    private @Nullable _ItemTransform gui;
    private @Nullable _ItemTransform ground;
    private @Nullable _ItemTransform fixed;

    private ItemTransform[] _transformsCache;

    private static final _ItemTransforms PARSER = new _ItemTransforms();
    public static _ItemTransforms fromJson(JsonReader reader) throws IOException {
        return PARSER.fromJsonReader(reader);
    }
    @Override
    protected _ItemTransforms fromJsonReader(JsonReader reader) throws IOException {
        _ItemTransforms pojo = new _ItemTransforms();
        reader.beginObject(); {
            while (reader.hasNext()) {
                String key = reader.nextName();
                switch (key) {
                    case ItemTransformContextTag.THIRD_PERSON_LEFT_HAND -> pojo.thirdPersonLeftHand = JsonUtils.read(reader, _ItemTransform::fromJson);
                    case ItemTransformContextTag.THIRD_PERSON_RIGHT_HAND -> pojo.thirdPersonRightHand = JsonUtils.read(reader, _ItemTransform::fromJson);
                    case ItemTransformContextTag.FIRST_PERSON_LEFT_HAND -> pojo.firstPersonLeftHand = JsonUtils.read(reader, _ItemTransform::fromJson);
                    case ItemTransformContextTag.FIRST_PERSON_RIGHT_HAND -> pojo.firstPersonRightHand = JsonUtils.read(reader, _ItemTransform::fromJson);
                    case ItemTransformContextTag.HEAD -> pojo.head = JsonUtils.read(reader, _ItemTransform::fromJson);
                    case ItemTransformContextTag.GUI -> pojo.gui = JsonUtils.read(reader, _ItemTransform::fromJson);
                    case ItemTransformContextTag.GROUND -> pojo.ground = JsonUtils.read(reader, _ItemTransform::fromJson);
                    case ItemTransformContextTag.FIXED -> pojo.fixed = JsonUtils.read(reader, _ItemTransform::fromJson);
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

    public static void toJson(JsonWriter writer, _ItemTransforms pojo) throws IOException {
        if (pojo != null) pojo.toJson(writer);
    }
    @Override
    public void toJson(JsonWriter writer) throws IOException {
        writer.beginObject(); {
            for (ItemTransformContext context : ItemTransformContext.values()) {
                _ItemTransform transform = context.getTransform(this);
                JsonUtils.write(writer, context.getTagName(), transform, _ItemTransform::toJson);
            }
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

        if (this.thirdPersonLeftHand != null) this.thirdPersonLeftHand.validate();
        if (this.thirdPersonRightHand != null) this.thirdPersonRightHand.validate();
        if (this.firstPersonLeftHand != null) this.firstPersonLeftHand.validate();
        if (this.firstPersonRightHand != null) this.firstPersonRightHand.validate();
        if (this.head != null) this.head.validate();
        if (this.gui != null) this.gui.validate();
        if (this.ground != null) this.ground.validate();
        if (this.fixed != null) this.fixed.validate();
        boolean v1 = (this.thirdPersonLeftHand == null || this.thirdPersonLeftHand.isValid())
                & (this.thirdPersonRightHand == null || this.thirdPersonRightHand.isValid())
                & (this.firstPersonLeftHand == null || this.firstPersonLeftHand.isValid())
                & (this.firstPersonRightHand == null || this.firstPersonRightHand.isValid());
        boolean v2 = (this.head == null || this.head.isValid())
                & (this.gui == null || this.gui.isValid())
                & (this.ground == null || this.ground.isValid())
                & (this.fixed == null || this.fixed.isValid());
        if (!(v1 & v2)) {
            this.setValid(false);
            return;
        }

        this._transformsCache = buildTransforms();
        this.setValid(true);
    }
    private static final ItemTransformContext[] ITEM_TRANSFORM_CONTEXTS = ItemTransformContext.values();
    private ItemTransform[] buildTransforms() {
        ItemTransform[] transforms = new ItemTransform[ItemDisplayContext.values().length];
        for (ItemTransformContext context : ITEM_TRANSFORM_CONTEXTS) {
            @Nullable _ItemTransform transform = context.getTransform(this);
            if (transform == null) continue;
            @Nullable ItemTransform cached = transform.getTransformation();
            transforms[context.displayContext.ordinal()] = cached != null ? cached : ItemTransform.NO_TRANSFORM;
        }

        // 左手缺省时沿用原版反序列化语义回退到右手
        if (this.thirdPersonLeftHand == null) {
            transforms[ItemTransformContext.THIRD_PERSON_LEFT_HAND.displayContext.ordinal()] =
                    transforms[ItemTransformContext.THIRD_PERSON_RIGHT_HAND.displayContext.ordinal()];
        }
        if (this.firstPersonLeftHand == null) {
            transforms[ItemTransformContext.FIRST_PERSON_LEFT_HAND.displayContext.ordinal()] =
                    transforms[ItemTransformContext.FIRST_PERSON_RIGHT_HAND.displayContext.ordinal()];
        }
        return transforms;
    }

    @Override
    protected _ItemTransforms copyTo(final _ItemTransforms pojo) {
        pojo.setThirdPersonLeftHand(copyTransform(this.thirdPersonLeftHand));
        pojo.setThirdPersonRightHand(copyTransform(this.thirdPersonRightHand));
        pojo.setFirstPersonLeftHand(copyTransform(this.firstPersonLeftHand));
        pojo.setFirstPersonRightHand(copyTransform(this.firstPersonRightHand));
        pojo.setHead(copyTransform(this.head));
        pojo.setGui(copyTransform(this.gui));
        pojo.setGround(copyTransform(this.ground));
        pojo.setFixed(copyTransform(this.fixed));

        ItemTransform[] transforms = null; {
            if (this._transformsCache != null) {
                transforms = this._transformsCache.clone();
            }
        } pojo.setTransforms(transforms);
        return pojo;
    }

    @Override
    public _ItemTransforms copy() {
        _ItemTransforms pojo = copyTo(new _ItemTransforms());
        pojo.setValid(this.isValid());
        return pojo;
    }

    // --------Getter & Setter--------

    public @Nullable _ItemTransform getThirdPersonLeftHand() {
        return thirdPersonLeftHand;
    }
    public @Nullable _ItemTransform getThirdPersonRightHand() {
        return thirdPersonRightHand;
    }
    public @Nullable _ItemTransform getFirstPersonLeftHand() {
        return firstPersonLeftHand;
    }
    public @Nullable _ItemTransform getFirstPersonRightHand() {
        return firstPersonRightHand;
    }
    public @Nullable _ItemTransform getHead() {
        return head;
    }
    public @Nullable _ItemTransform getGui() {
        return gui;
    }
    public @Nullable _ItemTransform getGround() {
        return ground;
    }
    public @Nullable _ItemTransform getFixed() {
        return fixed;
    }
    public ItemTransform[] getTransforms() {
        return _transformsCache;
    }

    public void setThirdPersonLeftHand(_ItemTransform thirdPersonLeftHand) {
        this.thirdPersonLeftHand = thirdPersonLeftHand;
    }
    public void setThirdPersonRightHand(_ItemTransform thirdPersonRightHand) {
        this.thirdPersonRightHand = thirdPersonRightHand;
    }
    public void setFirstPersonLeftHand(_ItemTransform firstPersonLeftHand) {
        this.firstPersonLeftHand = firstPersonLeftHand;
    }
    public void setFirstPersonRightHand(_ItemTransform firstPersonRightHand) {
        this.firstPersonRightHand = firstPersonRightHand;
    }
    public void setHead(_ItemTransform head) {
        this.head = head;
    }
    public void setGui(_ItemTransform gui) {
        this.gui = gui;
    }
    public void setGround(_ItemTransform ground) {
        this.ground = ground;
    }
    public void setFixed(_ItemTransform fixed) {
        this.fixed = fixed;
    }
    public void setTransforms(ItemTransform[] _transforms) {
        this._transformsCache = _transforms;
    }

    // --------Special--------

    /**
     * 返回类型随版本分支变化，调用方请使用 {@code var}
     * <ul>
     *     <li>[1.20.1, 26.1.x) {@code net.minecraft.client.renderer.block.model.ItemTransform}</li>
     *     <li>[26.1.x, ) {@code net.minecraft.client.resources.model.cuboid.ItemTransform}</li>
     * </ul>
     * @return 指定显示上下文的原版 {@code ItemTransform} 缓存，未配置或未映射的上下文返回原版 {@link ItemTransform#NO_TRANSFORM}
     */
    public @Nullable ItemTransform getTransform(ItemDisplayContext context) {
        int ordinal = context.ordinal();
        if (this._transformsCache == null
                || ordinal >= this._transformsCache.length
        ) return null;
        return this._transformsCache[ordinal];
    }

    // --------Back compatibility--------

    @Override
    public _ItemTransforms applyBackCompatibility() {
        return this;
    }

    private static @Nullable _ItemTransform copyTransform(@Nullable _ItemTransform transform) {
        return transform != null ? transform.copy() : null;
    }
}
