package dev.xcolorful.customgun.core.config;

import dev.xcolorful.customgun.core.api.config.IModConfigSpec;
import dev.xcolorful.customgun.core.api.config.IModConfigSpecBuilder;
import dev.xcolorful.customgun.core.api.config.ModConfigTag;

import java.util.Collections;
import java.util.List;

public class SyncConfig {

    public static void init(IModConfigSpecBuilder builder) {
        interactKey(builder);
        base_multiplier(builder);
        misc(builder);
    }

    // 交互键的判断是在客户端执行的，但是需要服务端来控制
    public static IModConfigSpec<List<String>> INTERACT_KEY_WHITELIST_BLOCKS;
    public static IModConfigSpec<List<String>> INTERACT_KEY_WHITELIST_ENTITIES;
    public static IModConfigSpec<List<String>> INTERACT_KEY_BLACKLIST_BLOCKS;
    public static IModConfigSpec<List<String>> INTERACT_KEY_BLACKLIST_ENTITIES;

    private static void interactKey(IModConfigSpecBuilder builder) {
        builder.startBuild(ModConfigTag.interactKey_path);

        builder.addComment(ModConfigTag.interactKeyWhitelistBlocks_comment);
        INTERACT_KEY_WHITELIST_BLOCKS = builder.addConfig(ModConfigTag.interactKeyWhitelistBlocks_path, Collections.emptyList());

        builder.addComment(ModConfigTag.interactKeyWhitelistEntities_comment);
        INTERACT_KEY_WHITELIST_ENTITIES = builder.addConfig(ModConfigTag.interactKeyWhitelistEntities_path, Collections.emptyList());

        builder.addComment(ModConfigTag.interactKeyBlacklistBlocks_comment);
        INTERACT_KEY_BLACKLIST_BLOCKS = builder.addConfig(ModConfigTag.interactKeyBlacklistBlocks_path, Collections.emptyList());

        builder.addComment(ModConfigTag.interactKeyBlacklistEntities_comment);
        INTERACT_KEY_BLACKLIST_ENTITIES = builder.addConfig(ModConfigTag.interactKeyBlacklistEntities_path, Collections.emptyList());

        builder.finishBuild();
    }

    // 全局系数
    public static IModConfigSpec<Double> PROJECTILE_SPEED_MULTIPLIER;
    public static IModConfigSpec<Double> DAMAGE_BASE_MULTIPLIER;
    public static IModConfigSpec<Double> ARMOR_IGNORE_BASE_MULTIPLIER;
    public static IModConfigSpec<Double> HEADSHOT_BASE_MULTIPLIER;
    public static IModConfigSpec<Double> WEIGHT_SPEED_MULTIPLIER;

    private static void base_multiplier(IModConfigSpecBuilder builder) {
        builder.startBuild(ModConfigTag.baseMultiplier_path);

        builder.addComment(ModConfigTag.projectileSpeedMultiplier_comment);
        PROJECTILE_SPEED_MULTIPLIER = builder.addConfig(ModConfigTag.projectileSpeedMultiplier_path, 1.0, 0.01, 20.0);

        builder.addComment(ModConfigTag.damageBaseMultiplier_comment);
        DAMAGE_BASE_MULTIPLIER = builder.addConfig(ModConfigTag.damageBaseMultiplier_path, 1.0, 0.0, Double.MAX_VALUE);

        builder.addComment(ModConfigTag.armorIgnoreBaseMultiplier_comment);
        ARMOR_IGNORE_BASE_MULTIPLIER = builder.addConfig(ModConfigTag.armorIgnoreBaseMultiplier_path, 1.0, 0.0, Double.MAX_VALUE);

        builder.addComment(ModConfigTag.headShotBaseMultiplier_comment);
        HEADSHOT_BASE_MULTIPLIER = builder.addConfig(ModConfigTag.headShotBaseMultiplier_path, 1.0, 0.0, Double.MAX_VALUE);
        HEAD_SHOT_BASE_MULTIPLIER = HEADSHOT_BASE_MULTIPLIER;

        builder.addComment(ModConfigTag.weightSpeedMultiplier_comment);
        WEIGHT_SPEED_MULTIPLIER = builder.addConfig(ModConfigTag.weightSpeedMultiplier_path, 0.015, 0, Double.MAX_VALUE);

        builder.finishBuild();
    }

    public static IModConfigSpec<List<String>> HEADSHOT_AABB; // 需要同步到客户端，方便客户端 debug 显示碰撞箱
    public static IModConfigSpec<Boolean> HIDE_ENTITY_HITBOX;
    public static IModConfigSpec<Integer> AMMO_BOX_STACK_SIZE; // 子弹盒存储上限需要客户端显示支持
    public static IModConfigSpec<Boolean> ENABLE_PRONE; // 禁用趴下战术动作
    public static IModConfigSpec<Boolean> ENABLE_PRONE_PITCH_LIMIT;
    public static IModConfigSpec<Double> MAX_PRONE_PITCH;
    public static IModConfigSpec<Double> MIN_PRONE_PITCH;
    public static IModConfigSpec<Boolean> ENABLE_SPRINT_WHILE_SHOOTING;
    public static IModConfigSpec<Boolean> ENABLE_SPRINT_WHILE_AIMING;
    public static IModConfigSpec<Boolean> ENABLE_SPRINT_WHILE_RELOADING;
    public static IModConfigSpec<Boolean> ENABLE_RANGEFINDER;
    public static IModConfigSpec<Boolean> ENABLE_HEADSHOT_TRAINER;
    public static IModConfigSpec<Boolean> ENABLE_AIM_TRAJECTORY;
    public static IModConfigSpec<Boolean> SERVER_SHOOT_NETWORK_V;
    public static IModConfigSpec<Boolean> SERVER_SHOOT_COOLDOWN_V;

    private static void misc(IModConfigSpecBuilder builder) {
        builder.startBuild(ModConfigTag.misc_path);

        builder.addComments(ModConfigTag.headShotAABB_comment);
        HEADSHOT_AABB = builder.addConfig(ModConfigTag.headShotAABB_path, Collections.emptyList());
        HEAD_SHOT_AABB = HEADSHOT_AABB;

        builder.addComment(ModConfigTag.hideEntityHitbox_comment);
        HIDE_ENTITY_HITBOX = builder.addConfig(ModConfigTag.hideEntityHitbox_path, false);

        builder.addComment(ModConfigTag.ammoBoxStackSize_comment);
        AMMO_BOX_STACK_SIZE = builder.addConfig(ModConfigTag.ammoBoxStackSize_path, 3, 1, Integer.MAX_VALUE);

        builder.addComment(ModConfigTag.clientGunPackDownloadUrls_comment);
        CLIENT_GUN_PACK_DOWNLOAD_URLS = builder.addConfig(ModConfigTag.clientGunPackDownloadUrls_path, Collections.emptyList());

        builder.addComment(ModConfigTag.enableProne_comment);
        ENABLE_PRONE = builder.addConfig(ModConfigTag.enableProne_path, true);

        builder.addComment(ModConfigTag.enablePronePitch_comment);
        ENABLE_PRONE_PITCH_LIMIT = builder.addConfig(ModConfigTag.enablePronePitch_path, true);

        builder.addComment(ModConfigTag.maxPronePitch_comment);
        MAX_PRONE_PITCH = builder.addConfig(ModConfigTag.maxPronePitch_path, 25.0f, 0f, 90);

        builder.addComment(ModConfigTag.minPronePitch_comment);
        MIN_PRONE_PITCH = builder.addConfig(ModConfigTag.minPronePitch_path, -20.0f, -90, 0);

        builder.addComment(ModConfigTag.enableSprintWhileShooting_comment);
        ENABLE_SPRINT_WHILE_SHOOTING = builder.addConfig(ModConfigTag.enableSprintWhileShooting_path, true);

        builder.addComment(ModConfigTag.enableSprintWhileAiming_comment);
        ENABLE_SPRINT_WHILE_AIMING = builder.addConfig(ModConfigTag.enableSprintWhileAiming_path, false);

        builder.addComment(ModConfigTag.enableSprintWhileReloading_comment);
        ENABLE_SPRINT_WHILE_RELOADING = builder.addConfig(ModConfigTag.enableSprintWhileReloading_path, false);

        builder.addComment(ModConfigTag.enableRangefinder_comment);
        ENABLE_RANGEFINDER = builder.addConfig(ModConfigTag.enableRangefinder_path, true);

        builder.addComment(ModConfigTag.enableHeadshotTrainer_comment);
        ENABLE_HEADSHOT_TRAINER = builder.addConfig(ModConfigTag.enableHeadshotTrainer_path, true);

        builder.addComment(ModConfigTag.enableAimTrajectory_comment);
        ENABLE_AIM_TRAJECTORY = builder.addConfig(ModConfigTag.enableAimTrajectory_path, true);

        builder.addComment(ModConfigTag.enableTableFilter_comment);
        ENABLE_TABLE_FILTER = builder.addConfig(ModConfigTag.enableTableFilter_path, true);

        builder.addComment(ModConfigTag.serverShootNetworkV_comment);
        SERVER_SHOOT_NETWORK_V = builder.addConfig(ModConfigTag.serverShootNetworkV_path, true);

        builder.addComments(ModConfigTag.serverShootCooldownV_comment);
        SERVER_SHOOT_COOLDOWN_V = builder.addConfig(ModConfigTag.serverShootCooldownV_path, true);

        builder.finishBuild();
    }

    // --------Cache--------

    private static double projectileSpeedMultiplier = 1.0;
    private static boolean hideEntityHitbox = false;
    private static double maxPronePitch = 25.0f;
    private static double minPronePitch = -20.0f;
    private static boolean enableSprintWhileReloading = false;
    private static boolean enableRangefinder = true;
    private static boolean enableHeadshotTrainer = true;
    private static boolean enableAimTrajectory = true;

    public static void reloadClientConfigCache() {
        projectileSpeedMultiplier = PROJECTILE_SPEED_MULTIPLIER.get();
        hideEntityHitbox = HIDE_ENTITY_HITBOX.get();
        maxPronePitch = MAX_PRONE_PITCH.get();
        minPronePitch = MIN_PRONE_PITCH.get();
        enableSprintWhileReloading = ENABLE_SPRINT_WHILE_RELOADING.get();
        enableRangefinder = ENABLE_RANGEFINDER.get();
        enableHeadshotTrainer = ENABLE_HEADSHOT_TRAINER.get();
        enableAimTrajectory = ENABLE_AIM_TRAJECTORY.get();
    }

    public static double getProjectileSpeedMultiplier() {
        return projectileSpeedMultiplier;
    }
    public static boolean getHideEntityHitbox() {
        return hideEntityHitbox;
    }
    public static double getMaxPronePitch() {
        return maxPronePitch;
    }
    public static double getMinPronePitch() {
        return minPronePitch;
    }
    public static boolean getEnableSprintWhileReloading() {
        return enableSprintWhileReloading;
    }
    public static boolean getEnableRangefinder() {
        return enableRangefinder;
    }
    public static boolean getEnableHeadshotTrainer() {
        return enableHeadshotTrainer;
    }
    public static boolean getEnableAimTrajectory() {
        return enableAimTrajectory;
    }

    // --------Deprecated--------

    @Deprecated(forRemoval = true) public static IModConfigSpec<List<List<String>>> CLIENT_GUN_PACK_DOWNLOAD_URLS; // 客户端需要下载的枪械包
    @Deprecated(forRemoval = true) public static IModConfigSpec<Boolean> ENABLE_TABLE_FILTER;
    @Deprecated(forRemoval = true) public static IModConfigSpec<Double> HEAD_SHOT_BASE_MULTIPLIER;
    @Deprecated(forRemoval = true) public static IModConfigSpec<List<String>> HEAD_SHOT_AABB;
}