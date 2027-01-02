package dev.xcolorful.customgun.client.config;

import dev.xcolorful.customgun.core.api.config.ClientModConfigTag;
import dev.xcolorful.customgun.client.api.gui.GuiSize;
import dev.xcolorful.customgun.client.api.textures.crosshair.CrosshairType;
import dev.xcolorful.customgun.core.api.config.IModConfigSpec;
import dev.xcolorful.customgun.core.api.config.IModConfigSpecBuilder;

public class RenderConfig {
    public static IModConfigSpec<Integer> GUN_LOD_RENDER_DISTANCE;
    public static IModConfigSpec<Boolean> DISABLE_GUN_TILTING;
    public static IModConfigSpec<Boolean> ENABLE_FIRST_PERSON_BULLET_TRACER;
    public static IModConfigSpec<Boolean> RENDER_FIRST_PERSON_ARMOR;
    public static IModConfigSpec<Boolean> RENDER_FIRST_PERSON_INVISIBLE_ARM;
    public static IModConfigSpec<Boolean> REPLACE_VANILLA_CROSSHAIR;
    public static IModConfigSpec<CrosshairType> CROSSHAIR_TYPE;
    public static IModConfigSpec<Boolean> ENABLE_GUN_HUD;
    public static IModConfigSpec<Boolean> KEEP_DISPLAY_GUN_HUD;
    public static IModConfigSpec<Boolean> FORCE_DISPLAY_GUN_HUD;
    public static IModConfigSpec<Boolean> ENABLE_SHOOTER_OPERATION_HUD;
    public static IModConfigSpec<Integer> GUN_DESCRIPTION_WIDTH;
    public static IModConfigSpec<Boolean> APPEND_RESOURCE_LOCATION_IN_TOOLTIP;

    public static IModConfigSpec<Boolean> HIDE_SURROUNDING_GUN;
    public static IModConfigSpec<Boolean> RENDER_AIM_TRAJECTORY;
    public static IModConfigSpec<Boolean> ALWAYS_RENDER_AIM_TRAJECTORY;
    public static IModConfigSpec<Boolean> ENABLE_LASER_FADE_OUT;
    public static IModConfigSpec<Integer> BULLET_HOLE_PARTICLE_LIFE;
    public static IModConfigSpec<Double> BULLET_HOLE_PARTICLE_FADE_THRESHOLD;
    public static IModConfigSpec<Boolean> DISABLE_MOVEMENT_ATTRIBUTE_FOV;

    public static void init(IModConfigSpecBuilder builder) {
        builder.startBuild(ClientModConfigTag.render_path);

        builder.addComment(ClientModConfigTag.gunLodRenderDistance_comment);
        GUN_LOD_RENDER_DISTANCE = builder.addConfig(ClientModConfigTag.gunLodRenderDistance_path, 0, 0, Integer.MAX_VALUE);

        builder.addComment(ClientModConfigTag.disableGunTilting_comment);
        DISABLE_GUN_TILTING = builder.addConfig(ClientModConfigTag.disableGunTilting_path, true);

        builder.addComment(ClientModConfigTag.enableFirstPersonBulletTracer_comment);
        ENABLE_FIRST_PERSON_BULLET_TRACER = builder.addConfig(ClientModConfigTag.enableFirstPersonBulletTracer_path, true);
        FIRST_PERSON_BULLET_TRACER_ENABLE = ENABLE_FIRST_PERSON_BULLET_TRACER;

        builder.addComment(ClientModConfigTag.renderFirstPersonArmor_comment);
        RENDER_FIRST_PERSON_ARMOR = builder.addConfig(ClientModConfigTag.renderFirstPersonArmor_path, true);

        builder.addComment(ClientModConfigTag.renderFirstPersonInvisibleArm_comment);
        RENDER_FIRST_PERSON_INVISIBLE_ARM = builder.addConfig(ClientModConfigTag.renderFirstPersonInvisibleArm_path, false);

        builder.addComment(ClientModConfigTag.replaceVanillaCrosshair_comment);
        REPLACE_VANILLA_CROSSHAIR = builder.addConfig(ClientModConfigTag.replaceVanillaCrosshair_path, true);

        builder.addComment(ClientModConfigTag.crosshairType_comment);
        CROSSHAIR_TYPE = builder.addConfig(ClientModConfigTag.crosshairType_path, CrosshairType.DEFAULT);

        builder.addComment(ClientModConfigTag.enableGunHUD_comment);
        ENABLE_GUN_HUD = builder.addConfig(ClientModConfigTag.enableGunHUD_path, true);
        GUN_HUD_ENABLE = ENABLE_GUN_HUD;

        builder.addComment(ClientModConfigTag.keepDisplayGunHUD_comment);
        KEEP_DISPLAY_GUN_HUD = builder.addConfig(ClientModConfigTag.keepDisplayGunHUD_path, false);

        builder.addComment(ClientModConfigTag.forceDisplayGunHUD_comment);
        FORCE_DISPLAY_GUN_HUD = builder.addConfig(ClientModConfigTag.forceDisplayGunHUD_path, true);

        builder.addComment(ClientModConfigTag.enableShooterOperationHUD_comment);
        ENABLE_SHOOTER_OPERATION_HUD = builder.addConfig(ClientModConfigTag.enableShooterOperationHUD_path, true);
        DISABLE_INTERACT_HUD_TEXT = ENABLE_SHOOTER_OPERATION_HUD;

        builder.addComment(ClientModConfigTag.gunDescriptionWidth_comment);
        GUN_DESCRIPTION_WIDTH = builder.addConfig(ClientModConfigTag.gunDescriptionWidth_path, GuiSize.Text.CHINESE_CHAR_WIDTH * 20, GuiSize.Text.CHINESE_CHAR_WIDTH * 10, GuiSize.Text.CHINESE_CHAR_WIDTH * 30);

        builder.addComment(ClientModConfigTag.appendResourceLocationInTooltip_comment);
        APPEND_RESOURCE_LOCATION_IN_TOOLTIP = builder.addConfig(ClientModConfigTag.appendResourceLocationInTooltip_path, true);
        ENABLE_RESOURCE_LOCATION_IN_TOOLTIP = APPEND_RESOURCE_LOCATION_IN_TOOLTIP;

        builder.addComment(ClientModConfigTag.hideSurroundingGun_comment);
        HIDE_SURROUNDING_GUN = builder.addConfig(ClientModConfigTag.hideSurroundingGun_path, true);

        builder.addComment(ClientModConfigTag.renderAimTrajectory_comment);
        RENDER_AIM_TRAJECTORY = builder.addConfig(ClientModConfigTag.renderAimTrajectory_path, true);

        builder.addComment(ClientModConfigTag.alwaysRenderAimTrajectory_comment);
        ALWAYS_RENDER_AIM_TRAJECTORY = builder.addConfig(ClientModConfigTag.alwaysRenderAimTrajectory_path, false);

        builder.addComment(ClientModConfigTag.enableLaserFadeOut_comment);
        ENABLE_LASER_FADE_OUT = builder.addConfig(ClientModConfigTag.enableLaserFadeOut_path, true);

        builder.addComment(ClientModConfigTag.bulletHoleParticleLife_comment);
        BULLET_HOLE_PARTICLE_LIFE = builder.addConfig(ClientModConfigTag.bulletHoleParticleLife_path, 400, 0, Integer.MAX_VALUE);

        builder.addComment(ClientModConfigTag.bulletHoleParticleFadeThreshold_comment);
        BULLET_HOLE_PARTICLE_FADE_THRESHOLD = builder.addConfig(ClientModConfigTag.bulletHoleParticleFadeThreshold_path, 0.98, 0.0, 1.0);

        builder.addComment(ClientModConfigTag.hitMarkerStartPosition_comment);
        HIT_MARKET_START_POSITION = builder.addConfig(ClientModConfigTag.hitMarkerStartPosition_path, 4.0, -1024.0, 1024.0);

        builder.addComment(ClientModConfigTag.headShotDebugHitbox_comment);
        HEAD_SHOT_DEBUG_HITBOX = builder.addConfig(ClientModConfigTag.headShotDebugHitbox_path, false);

        builder.addComment(ClientModConfigTag.killAmountEnable_comment);
        KILL_AMOUNT_ENABLE = builder.addConfig(ClientModConfigTag.killAmountEnable_path, true);

        builder.addComment(ClientModConfigTag.killAmountDurationSecond_comment);
        KILL_AMOUNT_DURATION_SECOND = builder.addConfig(ClientModConfigTag.killAmountDurationSecond_path, 3.0, 0.0, Double.MAX_VALUE);

        builder.addComment(ClientModConfigTag.targetRenderDistance_comment);
        TARGET_RENDER_DISTANCE = builder.addConfig(ClientModConfigTag.targetRenderDistance_path, 128, 0, Integer.MAX_VALUE);

        builder.addComment(ClientModConfigTag.autoSelectGunSmithTableFilter_comment);
        AUTO_SELECT_GUN_SMITH_TABLE_FILTER = builder.addConfig(ClientModConfigTag.autoSelectGunSmithTableFilter_path, true);

        builder.addComment(ClientModConfigTag.damageCounterResetTime_comment);
        DAMAGE_COUNTER_RESET_TIME = builder.addConfig(ClientModConfigTag.damageCounterResetTime_path, 2000, 10, Integer.MAX_VALUE);

        builder.addComment(ClientModConfigTag.disableMovementAttributeFov_comment);
        DISABLE_MOVEMENT_ATTRIBUTE_FOV = builder.addConfig(ClientModConfigTag.disableMovementAttributeFov_path, true);

        builder.addComment(ClientModConfigTag.blockEntityTranslucent_comment);
        BLOCK_ENTITY_TRANSLUCENT = builder.addConfig(ClientModConfigTag.blockEntityTranslucent_path, false);

        builder.finishBuild();
    }

    // --------Deprecated--------

    @Deprecated(forRemoval = true) public static IModConfigSpec<Boolean> FIRST_PERSON_BULLET_TRACER_ENABLE;
    @Deprecated(forRemoval = true) public static IModConfigSpec<Boolean> ENABLE_RESOURCE_LOCATION_IN_TOOLTIP;
    @Deprecated(forRemoval = true) public static IModConfigSpec<Boolean> GUN_HUD_ENABLE;
    @Deprecated(forRemoval = true) public static IModConfigSpec<Boolean> DISABLE_INTERACT_HUD_TEXT;
    @Deprecated(forRemoval = true) public static IModConfigSpec<Double> HIT_MARKET_START_POSITION;
    @Deprecated(forRemoval = true) public static IModConfigSpec<Boolean> HEAD_SHOT_DEBUG_HITBOX;
    @Deprecated(forRemoval = true) public static IModConfigSpec<Boolean> KILL_AMOUNT_ENABLE;
    @Deprecated(forRemoval = true) public static IModConfigSpec<Double> KILL_AMOUNT_DURATION_SECOND;
    @Deprecated(forRemoval = true) public static IModConfigSpec<Integer> TARGET_RENDER_DISTANCE;
    @Deprecated(forRemoval = true) public static IModConfigSpec<Boolean> AUTO_SELECT_GUN_SMITH_TABLE_FILTER;
    @Deprecated(forRemoval = true) public static IModConfigSpec<Integer> DAMAGE_COUNTER_RESET_TIME;
    @Deprecated(forRemoval = true) public static IModConfigSpec<Boolean> BLOCK_ENTITY_TRANSLUCENT;
}