package dev.xcolorful.customgun.core.api.config;

import dev.xcolorful.customgun.core.developer.bug.Herobrine;

public class ModConfigTag {

    // GunConfig
    public static final String gun_path = "gun";

    public static final String defaultGunFireSoundDistance_path = "DefaultGunFireSoundDistance";
    public static final String defaultGunFireSoundDistance_comment = "The default fire sound range (block)";

    public static final String defaultGunSilenceSoundDistance_path = "DefaultGunSilenceSoundDistance";
    public static final String defaultGunSilenceSoundDistance_comment = "The silencer default fire sound range (block)";

    public static final String defaultGunOtherSoundDistance_path = "DefaultGunOtherSoundDistance";
    public static final String defaultGunOtherSoundDistance_comment = "The range (block) of other gun sound, reloading sound etc.";

    public static final String bypassGunFireConsumption_path = "BypassGunFireConsumption";
    public static final String bypassGunFireConsumption_comment = "Whether the gun fire will consume ammo in Creative Mode";

    public static final String autoReloadWhenRespawn_path = "AutoReloadWhenRespawn";
    public static final String autoReloadWhenRespawn_comment = "Auto reload all the guns in player inventory, useful for pvp servers";

    // AmmoConfig
    public static final String ammo_path = "ammo";

    public static final String passThroughBlocks_path = "PassThroughBlocks";
    public static final String passThroughBlocks_comment = "Those blocks that the ammo can pass through";

    public static final String destroyGlass_path = "DestroyGlass";
    public static final String destroyGlass_comment = "Whether a ammo can break the glass";

    public static final String igniteBlock_path = "IgniteBlock";
    public static final String igniteBlock_comment = "Whether a ammo can ignite the block";

    public static final String igniteEntity_path = "IgniteEntity";
    public static final String igniteEntity_comment = "Whether a ammo can ignite the entity";

    public static final String explosiveAmmoDestroysBlock_path = "ExplosiveAmmoDestroysBlock";
    public static final String explosiveAmmoDestroysBlock_comment = "Warning: Ammo with explosive properties can break blocks";

    public static final String explosiveAmmoFire_path = "ExplosiveAmmoFire";
    public static final String explosiveAmmoFire_comment = "Warning: Ammo with explosive properties can set the surroundings on fire";

    public static final String explosiveAmmoKnockBack_path = "ExplosiveAmmoKnockBack";
    public static final String explosiveAmmoKnockBack_comment = "Ammo with explosive properties can add knockback effect";

    public static final String explosiveAmmoVisibleDistance_path = "ExplosiveAmmoVisibleDistance";
    public static final String explosiveAmmoVisibleDistance_comment = "The distance at which the explosion effect can be seen";

    // OtherConfig
    public static final String other_path = "other";

    public static final String targetSoundDistance_path = "TargetSoundDistance";
    public static final String targetSoundDistance_comment = "The farthest sound distance of the target, including minecarts type";

    public static final String serverHitboxOffset_path = "ServerHitboxOffset";
    public static final String serverHitboxOffset_comment = "DEV: Server hitbox offset (If the hitbox is ahead, fill in a negative number)";

    public static final String serverHitboxLatencyFix_path = "ServerHitboxLatencyFix";
    public static final String serverHitboxLatencyFix_comment = "Server hitbox latency fix";

    public static final String serverHitboxLatencyMaxSaveMs_path = "ServerHitboxLatencyMaxSaveMs";
    public static final String serverHitboxLatencyMaxSaveMs_comment = "The maximum latency (in milliseconds) for the server hitbox latency fix saved";

    public static final String tryLegacyPackTransformation_path = "TryLegacyPackTransformation";
    public static final String tryLegacyPackTransformation_comment = "Whether to try automatically transforming legacy gun packs";

    public static final String enableScopeZeroingInference_path = "EnableScopeZeroingInference";
    public static final String enableScopeZeroingInference_comment = "Whether to automatically infer Attachment data scope zeroing";

    // ShooterConfig
    public static final String shooter_path = "shooter";

    public static final String creativeModeInfiniteFeed_path = "CreativeModeInfiniteFeed";
    public static final String creativeModeInfiniteFeed_comment = "Whether to enable infinite ammo supply in Creative Mode";

    public static final String enableWeightModifier_path = "EnableWeightModifier";
    public static final String enableWeightModifier_comment = "Whether to enable the weight modifier; when disabled, gun weight does not affect movement speed";

    // SyncConfig

    // interact_key
    public static final String interactKey_path = "interact_key";

    public static final String interactKeyWhitelistBlocks_path = "InteractKeyWhitelistBlocks";
    public static final String interactKeyWhitelistBlocks_comment = "These whitelist blocks can be interacted with when the interact key is pressed";

    public static final String interactKeyWhitelistEntities_path = "InteractKeyWhitelistEntities";
    public static final String interactKeyWhitelistEntities_comment = "These whitelist entities can be interacted with when the interact key is pressed";

    public static final String interactKeyBlacklistBlocks_path = "InteractKeyBlacklistBlocks";
    public static final String interactKeyBlacklistBlocks_comment = "These blacklist blocks can be interacted with when the interact key is pressed";

    public static final String interactKeyBlacklistEntities_path = "InteractKeyBlacklistEntities";
    public static final String interactKeyBlacklistEntities_comment = "These blacklist entities can be interacted with when the interact key is pressed";

    // base_multiplier
    public static final String baseMultiplier_path = "base_multiplier";

    public static final String projectileSpeedMultiplier_path = "ProjectileSpeedMultiplier";
    public static final String projectileSpeedMultiplier_comment = "All gun projectile speed are multiplied by this factor";

    public static final String damageBaseMultiplier_path = "DamageBaseMultiplier";
    public static final String damageBaseMultiplier_comment = "All base damage number is multiplied by this factor";

    public static final String armorIgnoreBaseMultiplier_path = "ArmorIgnoreBaseMultiplier";
    public static final String armorIgnoreBaseMultiplier_comment = "All armor ignore damage number is multiplied by this factor";

    public static final String headShotBaseMultiplier_path = "HeadshotBaseMultiplier";
    public static final String headShotBaseMultiplier_comment = "All head shot damage number is multiplied by this factor";

    public static final String weightSpeedMultiplier_path = "WeightSpeedMultiplier";
    public static final String weightSpeedMultiplier_comment = "The movement speed will decrease per kg of weight. 0.015 means 1.5% speed decrease per kg.";

    // misc
    public static final String misc_path = "misc";

    public static final String headShotAABB_path = "HeadshotAABB";
    public static final String[] headShotAABB_comment = new String[]{
            "The entity's head hitbox during the headshot",
            "Format: minecraft:" + Herobrine.herobrine + " [-0.301, -0.271, -0.301, 0.301, 0.181, 0.301]"
    };

    public static final String hideEntityHitbox_path = "hideEntityHitbox";
    public static final String hideEntityHitbox_comment = "Whether to hide the collision box of entities with hitbox history";

    public static final String ammoBoxStackSize_path = "AmmoBoxStackSize";
    public static final String ammoBoxStackSize_comment = "The maximum stack size of ammo that the ammo box can hold";

    public static final String clientGunPackDownloadUrls_path = "ClientGunPackDownloadUrls";
    public static final String clientGunPackDownloadUrls_comment = "Deprecated. Use vanilla server resource pack";

    public static final String enableProne_path = "EnableProne"; public static final String enableProne_path_OLD1 = "EnableCrawl";
    public static final String enableProne_comment = "Whether or not players are allowed to use the prone feature";

    public static final String enablePronePitch_path = "EnablePronePitch";
    public static final String enablePronePitch_comment = "Whether to enable pitch angle limits while prone";

    public static final String maxPronePitch_path = "MaxPronePitch";
    public static final String maxPronePitch_comment = "The maximum allowed pitch angle while prone";

    public static final String minPronePitch_path = "MinPronePitch";
    public static final String minPronePitch_comment = "The minimum allowed pitch angle while prone";

    public static final String enableSprintWhileShooting_path = "EnableSprintWhileShooting";
    public static final String enableSprintWhileShooting_comment = "Whether to allow sprinting while shooting";

    public static final String enableSprintWhileAiming_path = "EnableSprintWhileAiming";
    public static final String enableSprintWhileAiming_comment = "Whether to allow sprinting while aiming";

    public static final String enableSprintWhileReloading_path = "EnableSprintWhileReloading";
    public static final String enableSprintWhileReloading_comment = "Whether to allow sprinting while reloading";

    public static final String enableRangefinder_path = "EnableRangefinder";
    public static final String enableRangefinder_comment = "Whether to allow local shooting distance measurement";

    public static final String enableHeadshotTrainer_path = "EnableHeadshotTrainer";
    public static final String enableHeadshotTrainer_comment = "Whether to allow the headshot trainer feature";

    public static final String enableAimTrajectory_path = "EnableAimTrajectory";
    public static final String enableAimTrajectory_comment = "Whether to allow local aim trajectory rendering";

    public static final String enableTableFilter_path = "EnableDefaultGunSmithTableFilter";
    public static final String enableTableFilter_comment = "Enable the recipe limit of default gunsmith table or not";

    public static final String serverShootNetworkV_path = "ServerShootNetworkCheck";
    public static final String serverShootNetworkV_comment = "[Debug Option] Do server-side network check while shooting or not";

    public static final String serverShootCooldownV_path = "ServerShootCooldownCheck";
    public static final String[] serverShootCooldownV_comment = new String[]{
            "[Debug Option] Do server-side shoot cooldown check or not.",
            "WARNING: Close this will disable the shoot cooldown check in server-side at all,",
            "which may lead to potential for cheating.",
            "Only consider to close this when you can't shoot at all sometimes."
    };

    private ModConfigTag() {}
}
