package dev.xcolorful.customgun.client.config;

import dev.xcolorful.customgun.core.api.config.ClientModConfigTag;
import dev.xcolorful.customgun.core.api.config.IModConfigSpec;
import dev.xcolorful.customgun.core.api.config.IModConfigSpecBuilder;

public class TrainerConfig {
    public static IModConfigSpec<Boolean> ENABLE_ZEROING_ZONE;
    public static IModConfigSpec<Boolean> SPHERE_ZEROING_ZONE;
    public static IModConfigSpec<Double> ZEROING_ZONE_TRANSPARENCY;

    public static void init(IModConfigSpecBuilder builder) {
        builder.startBuild(ClientModConfigTag.trainer_path);

        builder.addComment(ClientModConfigTag.enableZeroingZone_comment);
        ENABLE_ZEROING_ZONE = builder.addConfig(ClientModConfigTag.enableZeroingZone_path, true);

        builder.addComments(ClientModConfigTag.sphereZeroingZone_comment);
        SPHERE_ZEROING_ZONE = builder.addConfig(ClientModConfigTag.sphereZeroingZone_path, false);

        builder.addComment(ClientModConfigTag.zeroingZoneTransparency_comment);
        ZEROING_ZONE_TRANSPARENCY = builder.addConfig(ClientModConfigTag.zeroingZoneTransparency_path, 0.25);

        builder.finishBuild();
    }
}
