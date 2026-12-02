package dev.xcolorful.customgun.core.config;

import dev.xcolorful.customgun.core.api.config.IModConfigSpec;
import dev.xcolorful.customgun.core.api.config.IModConfigSpecBuilder;
import dev.xcolorful.customgun.core.api.config.ModConfigTag;

public class GunConfig {
    public static IModConfigSpec<Integer> DEFAULT_GUN_FIRE_SOUND_DISTANCE;
    public static IModConfigSpec<Integer> DEFAULT_GUN_SILENCE_SOUND_DISTANCE;
    public static IModConfigSpec<Integer> DEFAULT_GUN_OTHER_SOUND_DISTANCE;
    public static IModConfigSpec<Boolean> BYPASS_GUN_FIRE_CONSUMPTION;
    public static IModConfigSpec<Boolean> AUTO_RELOAD_WHEN_RESPAWN;

    public static void init(IModConfigSpecBuilder builder) {
        builder.startBuild(ModConfigTag.gun_path);

        builder.addComment(ModConfigTag.defaultGunFireSoundDistance_comment);
        DEFAULT_GUN_FIRE_SOUND_DISTANCE = builder.addConfig(ModConfigTag.defaultGunFireSoundDistance_path, 320, 0, Integer.MAX_VALUE);

        builder.addComment(ModConfigTag.defaultGunSilenceSoundDistance_comment);
        DEFAULT_GUN_SILENCE_SOUND_DISTANCE = builder.addConfig(ModConfigTag.defaultGunSilenceSoundDistance_path, 256, 0, Integer.MAX_VALUE);

        builder.addComment(ModConfigTag.defaultGunOtherSoundDistance_comment);
        DEFAULT_GUN_OTHER_SOUND_DISTANCE = builder.addConfig(ModConfigTag.defaultGunOtherSoundDistance_path, 16, 0, Integer.MAX_VALUE);

        builder.addComment(ModConfigTag.bypassGunFireConsumption_comment);
        BYPASS_GUN_FIRE_CONSUMPTION = builder.addConfig(ModConfigTag.bypassGunFireConsumption_path, false);
        CREATIVE_PLAYER_CONSUME_AMMO = BYPASS_GUN_FIRE_CONSUMPTION;

        builder.addComment(ModConfigTag.autoReloadWhenRespawn_comment);
        AUTO_RELOAD_WHEN_RESPAWN = builder.addConfig(ModConfigTag.autoReloadWhenRespawn_path, false);

        builder.finishBuild();
    }

    // --------Deprecated--------

    @Deprecated(forRemoval = true) public static IModConfigSpec<Boolean> CREATIVE_PLAYER_CONSUME_AMMO;
}