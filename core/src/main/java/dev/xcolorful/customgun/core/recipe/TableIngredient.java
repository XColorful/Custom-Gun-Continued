package dev.xcolorful.customgun.core.recipe;

import dev.xcolorful.customgun.CustomGun;
import dev.xcolorful.customgun.core.api.resource.ResourceTag;
import dev.xcolorful.customgun.core.resource.data.recipe.recipe._TableIngredientData;
import dev.xcolorful.customgun.core.resource.data.recipe.recipe.ingredient._IngredientFilterData;
import dev.xcolorful.customgun.core.util.IngredientUtils;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.ArrayList;
import java.util.List;

public record TableIngredient(Ingredient ingredient, int count) {

    public static List<TableIngredient> fromPojo(List<_TableIngredientData> pojos) {
        List<TableIngredient> tableIngredients = new ArrayList<>();
        for (_TableIngredientData pojo : pojos) {
            tableIngredients.add(new TableIngredient(
                    TableIngredient.fromPojo(pojo.getIngredientFilter()),
                    pojo.getIngredientCount())
            );
        }
        return tableIngredients;
    }

    /**
     * <ul>
     *     <li>26.4 起 {@code Ingredient.of()} 与空 {@link Ingredient} 都被移除（构造器拒绝空 HolderSet）</li>
     *     <li>若既没有 item 也没有 tag，则抛错 {@link IllegalStateException}，由 {@link TableRecipeSerializer#_fromJson} 记录并跳过该配方，不再静默生成不可合成的空材料</li>
     * </ul>
     */
    public static Ingredient fromPojo(_IngredientFilterData pojo) {
        var itemFilterLocation = pojo.getItemFilterLocation();
        var tagFilterLocation = pojo.getTagFilterLocation();

        // item优先
        if (itemFilterLocation != null && !ResourceTag.NULL_LOCATION.equals(itemFilterLocation)) {
            Item item = CustomGun.getMcRegistry().getItem(itemFilterLocation);
            if (item != null) return Ingredient.of(item);
            CustomGun.LOGGER.warn("TableIngredient: Item {} not found", itemFilterLocation);
        }
        // 其次tag
        if (tagFilterLocation != null) {
            return IngredientUtils.of(TagKey.create(Registries.ITEM, tagFilterLocation));
        }

        throw new IllegalStateException("TableIngredient: ingredient filter has neither item nor tag");
    }
}
