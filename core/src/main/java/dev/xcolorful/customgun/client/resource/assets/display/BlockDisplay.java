package dev.xcolorful.customgun.client.resource.assets.display;

import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;
import dev.xcolorful.customgun.client.api.minecraft.model._ItemTransforms;
import dev.xcolorful.customgun.core.api.resource.assets.display.BlockDisplayTag;
import dev.xcolorful.customgun.core.util.JsonUtils;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;

public final class BlockDisplay extends _AssetsDisplay<BlockDisplay> {

    private @Nullable _ItemTransforms itemTransforms;

    private static final BlockDisplay PARSER = new BlockDisplay();
    public static BlockDisplay fromJson(JsonReader reader) throws IOException {
        return PARSER.fromJsonReader(reader);
    }
    @Override
    protected BlockDisplay fromJsonReader(JsonReader reader) throws IOException {
        BlockDisplay pojo = new BlockDisplay();
        reader.beginObject(); {
            while (reader.hasNext()) {
                String key = reader.nextName();
                switch (key) {
                    case BlockDisplayTag.MODEL_LOCATION, BlockDisplayTag.MODEL_LOCATION_OLD1 -> pojo.setModelLocation(JsonUtils.readResourceLocation(reader));
                    case BlockDisplayTag.TEXTURE_LOCATION, BlockDisplayTag.TEXTURE_LOCATION_OLD1 -> pojo.setTextureLocation(JsonUtils.readResourceLocation(reader));

                    case BlockDisplayTag.ITEM_TRANSFORMS, BlockDisplayTag.ITEM_TRANSFORMS_OLD1 -> pojo.itemTransforms = JsonUtils.read(reader, _ItemTransforms::fromJson);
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

    public static void toJson(JsonWriter writer, BlockDisplay pojo) throws IOException {
        if (pojo != null) pojo.toJson(writer);
    }
    @Override
    public void toJson(JsonWriter writer) throws IOException {
        writer.beginObject(); {
            JsonUtils.writeResourceLocation(writer, BlockDisplayTag.MODEL_LOCATION, this.getModelLocation());
            JsonUtils.writeResourceLocation(writer, BlockDisplayTag.TEXTURE_LOCATION, this.getTextureLocation());

            JsonUtils.write(writer, BlockDisplayTag.ITEM_TRANSFORMS, this.itemTransforms, _ItemTransforms::toJson);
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
        super.validatePojo();
        if (!this.isValid()) return;

        boolean n1 = (this.itemTransforms == null);
        if (n1) {
            this.setValid(false);
            return;
        }

        this.itemTransforms.validate();
        if (!this.itemTransforms.isValid()) {
            this.setValid(false);
            return;
        }

        this.setValid(true);
    }

    @Override
    protected BlockDisplay copyTo(final BlockDisplay pojo) {
        super.copyTo(pojo);

        @Nullable _ItemTransforms itemTransforms = null; {
            if (this.itemTransforms != null) itemTransforms = this.itemTransforms.copy();
        } pojo.setItemTransforms(itemTransforms);
        return pojo;
    }

    @Override
    public BlockDisplay copy() {
        BlockDisplay pojo = copyTo(new BlockDisplay());
        pojo.setValid(this.isValid());
        return pojo;
    }

    // --------Getter & Setter--------

    public @Nullable _ItemTransforms getItemTransforms() {
        return itemTransforms;
    }

    public void setItemTransforms(_ItemTransforms itemTransforms) {
        this.itemTransforms = itemTransforms;
    }

    // --------Back compatibility--------
}