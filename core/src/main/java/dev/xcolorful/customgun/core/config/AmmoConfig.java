package dev.xcolorful.customgun.core.config;

import dev.xcolorful.customgun.core.api.config.IModConfigSpec;
import dev.xcolorful.customgun.core.api.config.IModConfigSpecBuilder;
import dev.xcolorful.customgun.core.api.config.ModConfigTag;
import dev.xcolorful.customgun.core.util.ClassUtils;

import java.util.Collections;
import java.util.List;

public class AmmoConfig {
    public static IModConfigSpec<List<String>> PASS_THROUGH_BLOCKS;
    public static IModConfigSpec<Boolean> DESTROY_GLASS;
    public static IModConfigSpec<Boolean> IGNITE_BLOCK;
    public static IModConfigSpec<Boolean> IGNITE_ENTITY;
    public static IModConfigSpec<Boolean> EXPLOSIVE_AMMO_DESTROYS_BLOCK;
    public static IModConfigSpec<Boolean> EXPLOSIVE_AMMO_FIRE;
    public static IModConfigSpec<Boolean> EXPLOSIVE_AMMO_KNOCK_BACK;
    public static IModConfigSpec<Integer> EXPLOSIVE_AMMO_VISIBLE_DISTANCE;

    public static void init(IModConfigSpecBuilder builder) {
        builder.startBuild(ModConfigTag.ammo_path);

        builder.addComment(ModConfigTag.passThroughBlocks_comment);
        PASS_THROUGH_BLOCKS = builder.addConfig(ModConfigTag.passThroughBlocks_path, Collections.emptyList());

        builder.addComment(ModConfigTag.destroyGlass_comment);
        DESTROY_GLASS = builder.addConfig(ModConfigTag.destroyGlass_path, true);

        builder.addComment(ModConfigTag.projectileSpeedMultiplier_comment);
        GLOBAL_BULLET_SPEED_MODIFIER = builder.addConfig(ModConfigTag.projectileSpeedMultiplier_path, 1.0, 0.01, 20.0);

        builder.addComment(ModConfigTag.igniteBlock_comment);
        IGNITE_BLOCK = builder.addConfig(ModConfigTag.igniteBlock_path, true);

        builder.addComment(ModConfigTag.igniteEntity_comment);
        IGNITE_ENTITY = builder.addConfig(ModConfigTag.igniteEntity_path, true);

        builder.addComment(ModConfigTag.explosiveAmmoDestroysBlock_comment);
        EXPLOSIVE_AMMO_DESTROYS_BLOCK = builder.addConfig(ModConfigTag.explosiveAmmoDestroysBlock_path, true);

        builder.addComment(ModConfigTag.explosiveAmmoFire_comment);
        EXPLOSIVE_AMMO_FIRE = builder.addConfig(ModConfigTag.explosiveAmmoFire_path, false);

        builder.addComment(ModConfigTag.explosiveAmmoKnockBack_comment);
        EXPLOSIVE_AMMO_KNOCK_BACK = builder.addConfig(ModConfigTag.explosiveAmmoKnockBack_path, true);

        builder.addComment(ModConfigTag.explosiveAmmoVisibleDistance_comment);
        EXPLOSIVE_AMMO_VISIBLE_DISTANCE = builder.addConfig(ModConfigTag.explosiveAmmoVisibleDistance_path, 192, 0, Integer.MAX_VALUE);

        builder.finishBuild();
    }

    // --------Cache--------

    public static volatile ClassUtils.ArraySet<String> passThroughBlocksCache = new ClassUtils.ArraySet<>();
    public static void reloadPassThroughBlocks() {
        // 先构建好再整体换引用：读方只会看到完整的一版，两个线程同时重建也各建各的、不会互相踩
        ClassUtils.ArraySet<String> rebuilt = new ClassUtils.ArraySet<>(); {
            rebuilt.addAll(PASS_THROUGH_BLOCKS.get());
        }
        passThroughBlocksCache = rebuilt;
    }

    // --------Deprecated--------

    @Deprecated(forRemoval = true) public static IModConfigSpec<Double> GLOBAL_BULLET_SPEED_MODIFIER;
}