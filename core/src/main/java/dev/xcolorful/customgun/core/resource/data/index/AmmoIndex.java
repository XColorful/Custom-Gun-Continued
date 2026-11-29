package dev.xcolorful.customgun.core.resource.data.index;

import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;
import dev.xcolorful.customgun.core.api.item.ammo.AmmoCategory;
import dev.xcolorful.customgun.core.api.resource.data.index.AmmoIndexTag;
import dev.xcolorful.customgun.core.util.JsonUtils;

import java.io.IOException;

public final class AmmoIndex extends _DataIndex<AmmoIndex> {

    private AmmoCategory ammoCategory;

    /**
     * 物品堆叠数量
     */
    private int maxStackSize = 1;

    private static final AmmoIndex PARSER = new AmmoIndex();
    public static AmmoIndex fromJson(JsonReader reader) throws IOException {
        return PARSER.fromJsonReader(reader);
    }
    @Override
    protected AmmoIndex fromJsonReader(JsonReader reader) throws IOException {
        AmmoIndex pojo = new AmmoIndex();
        reader.beginObject(); {
            while (reader.hasNext()) {
                String key = reader.nextName();
                switch (key) {
                    case AmmoIndexTag.NAME_LANG, AmmoIndexTag.NAME_LANG_OLD1 -> pojo.setNameLang(JsonUtils.readString(reader));
                    case AmmoIndexTag.TOOLTIP_LANG, AmmoIndexTag.TOOLTIP_LANG_OLD1 -> pojo.setTooltipLang(JsonUtils.readString(reader));
                    case AmmoIndexTag.DISPLAY_INDEX_LOCATION, AmmoIndexTag.DISPLAY_INDEX_LOCATION_OLD1 -> pojo.setDisplayIndexLocation(JsonUtils.readResourceLocation(reader));
                    case AmmoIndexTag.SLOT_SORT, AmmoIndexTag.SLOT_SORT_OLD1 -> pojo.setSlotSort(JsonUtils.readInt(reader));
                    case AmmoIndexTag.HIDE_IN_GAME, AmmoIndexTag.HIDE_IN_GAME_OLD1 -> pojo.setHideInGame(JsonUtils.readBoolean(reader));

                    case AmmoIndexTag.AMMO_CATEGORY -> pojo.ammoCategory = JsonUtils.readFromString(reader, AmmoCategory::fromString);

                    case AmmoIndexTag.MAX_STACK_SIZE, AmmoIndexTag.MAX_STACK_SIZE_OLD1 -> pojo.maxStackSize = JsonUtils.readInt(reader);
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

    public static void toJson(JsonWriter writer, AmmoIndex pojo) throws IOException {
        if (pojo != null) pojo.toJson(writer);
        else writer.nullValue();
    }
    @Override
    public void toJson(JsonWriter writer) throws IOException {
        writer.beginObject(); {
            JsonUtils.writeString(writer, AmmoIndexTag.NAME_LANG, this.getNameLang());
            JsonUtils.writeString(writer, AmmoIndexTag.TOOLTIP_LANG, this.getTooltipLang());
            JsonUtils.writeResourceLocation(writer, AmmoIndexTag.DISPLAY_INDEX_LOCATION, this.getDisplayIndexLocation());
            JsonUtils.writeInt(writer, AmmoIndexTag.SLOT_SORT, this.getSlotSort());
            JsonUtils.writeBoolean(writer, AmmoIndexTag.HIDE_IN_GAME, this.getHideInGame());

            JsonUtils.writeToString(writer, AmmoIndexTag.AMMO_CATEGORY, this.ammoCategory);

            JsonUtils.writeInt(writer, AmmoIndexTag.MAX_STACK_SIZE, this.maxStackSize);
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

        if (this.ammoCategory == null) this.ammoCategory = AmmoCategory.AMMO;

        if (this.maxStackSize < 1) this.maxStackSize = 1;
        this.setValid(true);
    }

    @Override
    protected AmmoIndex copyTo(final AmmoIndex pojo) {
        super.copyTo(pojo);

        pojo.setAmmoCategory(this.ammoCategory);

        pojo.setMaxStackSize(this.maxStackSize);
        return pojo;
    }

    @Override
    public AmmoIndex copy() {
        AmmoIndex pojo = copyTo(new AmmoIndex());
        pojo.setValid(this.isValid());
        return pojo;
    }

    // --------Getter & Setter--------

    public AmmoCategory getAmmoCategory() {
        return ammoCategory;
    }
    public int getMaxStackSize() {
        return maxStackSize;
    }

    public void setAmmoCategory(AmmoCategory ammoCategory) {
        this.ammoCategory = ammoCategory;
    }
    public void setMaxStackSize(int maxStackSize) {
        this.maxStackSize = maxStackSize;
    }

    // --------Back compatibility--------

    @Override
    public AmmoIndex applyBackCompatibility() {
        super.applyBackCompatibility();
        return this;
    }
}