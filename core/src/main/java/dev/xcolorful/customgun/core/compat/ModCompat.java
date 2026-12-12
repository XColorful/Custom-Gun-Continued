package dev.xcolorful.customgun.core.compat;

import dev.xcolorful.customgun.CustomGun;
import org.jetbrains.annotations.ApiStatus;

/**
 * 命名暂时不确定，但需要一个集中调用点
 */
@ApiStatus.Internal
public class ModCompat {

    public static void onBuiltinCompatLoaded(String modid) {
        CustomGun.LOGGER.debug("Add built-in compatibility for {}", modid);
    }
}
