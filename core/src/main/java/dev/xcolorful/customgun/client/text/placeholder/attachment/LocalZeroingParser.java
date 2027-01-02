package dev.xcolorful.customgun.client.text.placeholder.attachment;

import dev.xcolorful.customgun.CustomGun;
import dev.xcolorful.customgun.client.renderer.item.gun.GunZeroingAddon;
import dev.xcolorful.customgun.core.api.text.placeholder.IPlaceholderParser;
import dev.xcolorful.customgun.core.api.text.placeholder.attachment.LocalZeroingParserTag;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

public class LocalZeroingParser implements IPlaceholderParser {
    public static final LocalZeroingParser INSTANCE = new LocalZeroingParser();

    public static void init() {
        CustomGun.getPlaceholderManager().register(INSTANCE);
    }

    // --------IPlaceholderParser--------

    @Override
    public String getPlaceholderKey() {
        return LocalZeroingParserTag.PLACEHOLDER_KEY;
    }

    @Override
    public @NotNull String parsePlaceholderKey(ItemStack gunItem) {
        int zeroing = GunZeroingAddon.get().getZeroing();
        return String.valueOf(zeroing);
    }
}
