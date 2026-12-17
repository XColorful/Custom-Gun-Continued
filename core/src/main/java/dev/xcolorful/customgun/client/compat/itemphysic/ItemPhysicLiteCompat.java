package dev.xcolorful.customgun.client.compat.itemphysic;

import dev.xcolorful.customgun.CustomGun;
import dev.xcolorful.customgun.client.compat.ClientModCompat;

/**
 * ItemPhysicLite 的兼容
 */
public class ItemPhysicLiteCompat {

    public static final String MOD_ID = "itemphysiclite";

    public static void init() {
        if (ItemPhysicCompat.available) return;

        if (!CustomGun.getMcRegistry().isModLoaded(ItemPhysicLiteCompat.MOD_ID)) return;

        try {
            ItemPhysicCompat.available = true;
            ClientModCompat.onBuiltinCompatLoaded(ItemPhysicLiteCompat.MOD_ID);
        } catch (Exception e) {
            throw new RuntimeException("Failed to initialize Item Physic compatibility", e);
        }
    }
}
