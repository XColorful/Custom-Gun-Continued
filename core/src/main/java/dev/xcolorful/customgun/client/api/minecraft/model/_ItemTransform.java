package dev.xcolorful.customgun.client.api.minecraft.model;

import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;
import dev.xcolorful.customgun.core.api.minecraft.model._ItemTransformTag;
import dev.xcolorful.customgun.core.resource.ResourcePojo;
import dev.xcolorful.customgun.core.util.JsonUtils;
import dev.xcolorful.customgun.core.util.Mth;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.io.IOException;

/**
 * 等价于原版 {@code ItemTransform}
 * <ul>
 *     <li>[1.20.1, 26.1.x) {@code net.minecraft.client.renderer.block.model.ItemTransform}</li>
 *     <li>[26.1.x, ) {@code net.minecraft.client.resources.model.cuboid.ItemTransform}</li>
 *     <li>[1.20.1, 1.21.6) 普通类，字段为 {@code Vector3f}，{@code apply(boolean, PoseStack)} 不含居中平移</li>
 *     <li>[1.21.6, 26.1.x) 改为 record，{@code apply(boolean, PoseStack.Pose)}，自带 (-0.5,-0.5,-0.5) 平移</li>
 *     <li>[26.1.x, ) record 包路径移到 cuboid，{@code apply} 语义同上</li>
 *     <li>解析语义与原版 {@code ItemTransform.Deserializer} 一致：{@code translation} 乘 1/16 并限制到 ±5，{@code scale} 限制到 ±4</li>
 *     <li>原始字段保存 JSON 值；{@code _transformation} 在 validate 后构建一次，类型随分支为对应版本的原版类型，调用方请使用 {@code var} 接收</li>
 * </ul>
 */
public final class _ItemTransform extends ResourcePojo<_ItemTransform> {

    private static final float MAX_TRANSLATION = 5.0f;
    private static final float MAX_SCALE = 4.0f;
    private static final float TRANSLATION_SCALE = 0.0625f;

    private float[] rotation;
    private float[] translation;
    private float[] scale;
    private float[] rightRotation;
    private @Nullable ItemTransform _transformationCache;

    private static final _ItemTransform PARSER = new _ItemTransform();
    public static _ItemTransform fromJson(JsonReader reader) throws IOException {
        return PARSER.fromJsonReader(reader);
    }
    @Override
    protected _ItemTransform fromJsonReader(JsonReader reader) throws IOException {
        _ItemTransform pojo = new _ItemTransform();
        pojo.rotation = new float[]{0f, 0f, 0f};
        pojo.translation = new float[]{0f, 0f, 0f};
        pojo.scale = new float[]{1f, 1f, 1f};
        pojo.rightRotation = new float[]{0f, 0f, 0f};
        reader.beginObject(); {
            while (reader.hasNext()) {
                String key = reader.nextName();
                switch (key) {
                    case _ItemTransformTag.ROTATION -> pojo.rotation = JsonUtils.readFloatArrayFast(reader, 3);
                    case _ItemTransformTag.TRANSLATION -> pojo.translation = JsonUtils.readFloatArrayFast(reader, 3);
                    case _ItemTransformTag.SCALE -> pojo.scale = JsonUtils.readFloatArrayFast(reader, 3);
                    case _ItemTransformTag.RIGHT_ROTATION -> pojo.rightRotation = JsonUtils.readFloatArrayFast(reader, 3);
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

    public static void toJson(JsonWriter writer, _ItemTransform pojo) throws IOException {
        if (pojo != null) pojo.toJson(writer);
    }
    @Override
    public void toJson(JsonWriter writer) throws IOException {
        writer.beginObject(); {
            JsonUtils.writeFloatArray(writer, _ItemTransformTag.ROTATION, this.rotation);
            JsonUtils.writeFloatArray(writer, _ItemTransformTag.TRANSLATION, this.translation);
            JsonUtils.writeFloatArray(writer, _ItemTransformTag.SCALE, this.scale);
            JsonUtils.writeFloatArray(writer, _ItemTransformTag.RIGHT_ROTATION, this.rightRotation);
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

        boolean n1 = (this.rotation == null | this.translation == null | this.scale == null | this.rightRotation == null);
        if (n1) {
            this.setValid(false);
            return;
        }

        boolean n2 = (this.rotation.length != 3 | this.translation.length != 3 | this.scale.length != 3 | this.rightRotation.length != 3);
        if (n2) {
            this.setValid(false);
            return;
        }

        this._transformationCache = buildTransformation();
        this.setValid(true);
    }
    private ItemTransform buildTransformation() {
        Vector3f rotation = new Vector3f(this.rotation[0], this.rotation[1], this.rotation[2]);
        Vector3f translation = new Vector3f(
                clampTranslation(this.translation[0]),
                clampTranslation(this.translation[1]),
                clampTranslation(this.translation[2]));
        Vector3f scale = new Vector3f(
                Mth.clamp(this.scale[0], -MAX_SCALE, MAX_SCALE),
                Mth.clamp(this.scale[1], -MAX_SCALE, MAX_SCALE),
                Mth.clamp(this.scale[2], -MAX_SCALE, MAX_SCALE));
        Vector3f rightRotation = new Vector3f(this.rightRotation[0], this.rightRotation[1], this.rightRotation[2]);
        return new ItemTransform(rotation, translation, scale, rightRotation);
    }
    private static float clampTranslation(float value) {
        return Mth.clamp(value * TRANSLATION_SCALE, -MAX_TRANSLATION, MAX_TRANSLATION);
    }

    @Override
    protected _ItemTransform copyTo(final _ItemTransform pojo) {
        float[] rotation; {
            rotation = this.rotation != null ? this.rotation.clone() : null;
        } pojo.setRotation(rotation);
        float[] translation; {
            translation = this.translation != null ? this.translation.clone() : null;
        } pojo.setTranslation(translation);
        float[] scale; {
            scale = this.scale != null ? this.scale.clone() : null;
        } pojo.setScale(scale);
        float[] rightRotation; {
            rightRotation = this.rightRotation != null ? this.rightRotation.clone() : null;
        } pojo.setRightRotation(rightRotation);
        pojo.setTransformation(this._transformationCache);
        return pojo;
    }

    @Override
    public _ItemTransform copy() {
        _ItemTransform pojo = copyTo(new _ItemTransform());
        pojo.setValid(this.isValid());
        return pojo;
    }

    // --------Getter & Setter--------

    public float[] getRotation() {
        return rotation;
    }
    public float[] getTranslation() {
        return translation;
    }
    public float[] getScale() {
        return scale;
    }
    public float[] getRightRotation() {
        return rightRotation;
    }
    /**
     * 返回类型随版本分支变化，调用方请使用 {@code var}
     * <ul>
     *     <li>[1.20.1, 26.1.x) {@code net.minecraft.client.renderer.block.model.ItemTransform}</li>
     *     <li>[26.1.x, ) {@code net.minecraft.client.resources.model.cuboid.ItemTransform}</li>
     * </ul>
     * @return {@link #validate} 后构建的原版 {@code ItemTransform} 缓存
     */
    public @Nullable ItemTransform getTransformation() {
        return _transformationCache;
    }

    public void setRotation(float[] rotation) {
        this.rotation = rotation;
    }
    public void setTranslation(float[] translation) {
        this.translation = translation;
    }
    public void setScale(float[] scale) {
        this.scale = scale;
    }
    public void setRightRotation(float[] rightRotation) {
        this.rightRotation = rightRotation;
    }
    public void setTransformation(ItemTransform _transformation) {
        this._transformationCache = _transformation;
    }
}
