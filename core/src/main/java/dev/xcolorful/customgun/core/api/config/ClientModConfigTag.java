package dev.xcolorful.customgun.core.api.config;

public class ClientModConfigTag {

    // KeyConfig
    public static final String key_path = "key";

    public static final String holdToAim_path = "HoldToAim";
    public static final String holdToAim_comment = "True if you want to hold the right mouse button to aim";

    public static final String aimSwitchToFirstPerson_path = "AimSwitchToFirstPerson";
    public static final String aimSwitchToFirstPerson_comment = "Whether to switch to first-person view while aiming";

    public static final String revertAimPerspective_path = "RevertAimPerspective";
    public static final String revertAimPerspective_comment = "Whether to revert the perspective upon canceling aim";

    public static final String holdToProne_path = "HoldToProne"; public static final String holdToProne_path_OLD1 = "HoldToCrawl";
    public static final String holdToProne_comment = "Whether to hold the prone key to remain prone";

    public static final String sneakInterruptProne_path = "SneakInterruptProne";
    public static final String sneakInterruptProne_comment = "Whether crouching is allowed while prone";

    public static final String holdShootPreventBolt_path = "HoldShootPreventBolt";
    public static final String holdShootPreventBolt_comment = "Whether to prevent auto-bolting while holding down the shoot key";

    public static final String autoBolt_path = "AutoBolt";
    public static final String autoBolt_comment = "Whether to bolt automatically";

    public static final String autoReload_path = "AutoReload";
    public static final String autoReload_comment = "Whether to reload automatically when the chamber is empty";

    public static final String shootToReload_path = "ShootToReload";
    public static final String shootToReload_comment = "Whether to trigger reloading when attempting to shoot with an empty chamber";


    // RenderConfig
    public static final String render_path = "render";

    public static final String gunLodRenderDistance_path = "GunLodRenderDistance";
    public static final String gunLodRenderDistance_comment = "How far to display the lod model, 0 means always display";

    public static final String disableGunTilting_path = "DisableGunTilting";
    public static final String disableGunTilting_comment = "Whether to disable gun tilting while crouching";

    public static final String enableFirstPersonBulletTracer_path = "EnableFirstPersonBulletTracer";
    public static final String enableFirstPersonBulletTracer_comment = "Whether to render the first-person bullet tracer";

    public static final String renderFirstPersonArmor_path = "RenderFirstPersonArmor";
    public static final String renderFirstPersonArmor_comment = "Whether to render first-person arm armor";

    public static final String renderFirstPersonInvisibleArm_path = "RenderFirstPersonInvisibleArm";
    public static final String renderFirstPersonInvisibleArm_comment = "Whether to render the first-person arm while invisible";

    public static final String replaceVanillaCrosshair_path = "ReplaceVanillaCrosshair";
    public static final String replaceVanillaCrosshair_comment = "Whether to replace the vanilla crosshair when holding a gun";

    public static final String crosshairType_path = "CrosshairType";
    public static final String crosshairType_comment = "The crosshair when holding a gun";

    public static final String enableGunHUD_path = "EnableGunHUD";
    public static final String enableGunHUD_comment = "Whether to display the gun's HUD";

    public static final String keepDisplayGunHUD_path = "KeepDisplayGunHUD";
    public static final String keepDisplayGunHUD_comment = "Whether to keep the gun's HUD displayed";

    public static final String forceDisplayGunHUD_path = "ForceDisplayGunHUD";
    public static final String forceDisplayGunHUD_comment = "Whether to force the gun's HUD to be displayed";

    public static final String enableShooterOperationHUD_path = "EnableShooterOperationHUD";
    public static final String enableShooterOperationHUD_comment = "Whether to display the shooter operation's HUD";

    public static final String gunDescriptionWidth_path = "GunDescriptionWidth";
    public static final String gunDescriptionWidth_comment = "The maximum width of each line of the gun description in the item tooltip";

    public static final String appendResourceLocationInTooltip_path = "AppendResourceLocationInTooltip";
    public static final String appendResourceLocationInTooltip_comment = "Whether to append resource location after gunpack information in tooltips";

    public static final String hideSurroundingGun_path = "HideSurroundingGun";
    public static final String hideSurroundingGun_comment = "Whether to hide offhand and hotbar guns";

    public static final String renderAimTrajectory_path = "RenderAimTrajectory";
    public static final String renderAimTrajectory_comment = "Whether to render player aim trajectory in spectator mode";

    public static final String alwaysRenderAimTrajectory_path = "AlwaysRenderAimTrajectory";
    public static final String alwaysRenderAimTrajectory_comment = "Whether to also render aim trajectory when the \"Highlight Players (Spectators)\" key is not held";

    public static final String enableLaserFadeOut_path = "EnableLaserFadeOut";
    public static final String enableLaserFadeOut_comment = "Whether or not apply fadeout effect on the laser beam. Close this may improve laser performance under some shaders";

    public static final String bulletHoleParticleLife_path = "BulletHoleParticleLife";
    public static final String bulletHoleParticleLife_comment = "The existence time of bullet hole particles, in tick";

    public static final String bulletHoleParticleFadeThreshold_path = "BulletHoleParticleFadeThreshold";
    public static final String bulletHoleParticleFadeThreshold_comment = "The threshold for fading out when rendering bullet hole particles";

    public static final String disableMovementAttributeFov_path = "DisableMovementAttributeFov";
    public static final String disableMovementAttributeFov_comment = "Disable the FOV effect from the movement speed attribute while holding a gun";

    public static final String hitMarkerStartPosition_path = "HitMarketStartPosition";
    public static final String hitMarkerStartPosition_comment = "The starting position of the hit marker";

    public static final String headShotDebugHitbox_path = "HeadshotDebugHitbox";
    public static final String headShotDebugHitbox_comment = "Whether or not to display the head shot's hitbox";

    public static final String killAmountEnable_path = "KillAmountEnable";
    public static final String killAmountEnable_comment = "Whether or not to display the kill amount";

    public static final String killAmountDurationSecond_path = "KillAmountDurationSecond";
    public static final String killAmountDurationSecond_comment = "The duration of the kill amount, in second";

    public static final String targetRenderDistance_path = "TargetRenderDistance";
    public static final String targetRenderDistance_comment = "The farthest render distance of the target, including minecarts type";

    public static final String autoSelectGunSmithTableFilter_path = "AutoSelectGunSmithTableFilter";
    public static final String autoSelectGunSmithTableFilter_comment = "Whether or not to automatically select the gun smith table's held item filter when opening it with a gun, attachment or ammo in main hand";

    public static final String damageCounterResetTime_path = "DamageCounterResetTime";
    public static final String damageCounterResetTime_comment = "Max time the damage counter will reset";

    public static final String blockEntityTranslucent_path = "EnableBlockEntityTranslucent";
    public static final String blockEntityTranslucent_comment = "Enable translucent while render block entity or not. Enable this option will result in ADDITIONAL PERFORMANCE OVERHEAD";


    // ResourceConfig
    public static final String resource_path = "resource";

    public static final String ignoreVanillaPackCompatibility_path = "IgnoreVanillaPackCompatibility";
    public static final String ignoreVanillaPackCompatibility_comment = "Whether to ignore vanilla resource pack incompatibility warnings for gun packs";

    public static final String enableLazyClientAssetLoad_path = "EnableLazyClientAssetLoad";
    public static final String[] enableLazyClientAssetLoad_comment = new String[]{
            "Build heavy TACZ client assets such as models and animation state machines on demand.",
            "Inventory items are pre-warmed in the background when possible.",
            "If a render needs an asset before warmup finishes, the render thread will wait for it once."
    };

    // SoundConfig
    public static final String sound_path = "sound";

    public static final String hitSoundConcurrencyLimit_path = "HitSoundConcurrencyLimit";
    public static final String hitSoundConcurrencyLimit_comment = "Max active hit marker sounds for the same entity and sound id. 0 disables this limit";

    public static final String defaultSoundConcurrencyLimit_path = "DefaultSoundConcurrencyLimit";
    public static final String defaultSoundConcurrencyLimit_comment = "Max active normal gun sounds for the same entity and sound id. 0 disables this limit";

    public static final String highFrequencySoundConcurrencyLimit_path = "HighFrequencySoundConcurrencyLimit";
    public static final String highFrequencySoundConcurrencyLimit_comment = "Max active high-frequency gun sounds, such as shooting and animation keyframe sounds, for the same entity and sound id. 0 disables this limit";

    public static final String firstPersonAnimationSoundTracking_path = "FirstPersonAnimationSoundTracking";
    public static final String firstPersonAnimationSoundTracking_comment = "Use a non-relative entity-tracking world sound source for first-person animation keyframe sounds. This can improve compatibility with physical sound mods, but may introduce slight stereo drift while moving";

    // TrainerConfig
    public static final String trainer_path = "trainer";

    public static final String enableZeroingZone_path = "EnableZeroingZone";
    public static final String enableZeroingZone_comment = "Whether to enable zeroing zone rendering";

    public static final String sphereZeroingZone_path = "SphereZeroingZone";
    public static final String[] sphereZeroingZone_comment = new String[] {
            "Render the zeroing zone as a sphere instead of a cylinder.",
            "The sphere's boundary is the exact zeroing distance, while the cylinder is a fixed horizontal distance."
    };

    public static final String zeroingZoneTransparency_path = "ZeroingZoneTransparency";
    public static final String zeroingZoneTransparency_comment = "Maximum opacity of the zeroing zone";

    public static final String enableHeadshotHitbox_path = "EnableHeadshotHitbox";
    public static final String enableHeadshotHitbox_comment = "Whether to enable headshot hitbox rendering";

    public static final String enableAllHeadshotHitbox_path = "EnableAllHeadshotHitbox";
    public static final String[] enableAllHeadshotHitbox_comment = new String[] {
            "Whether to render headshot hitboxes for all entities; when disabled, only players are rendered",
            "Without additional configuration, only players have headshot hitboxes by default; disabling is recommended"
    };

    public static final String headshotHitboxTransparency_path = "HeadshotHitboxTransparency";
    public static final String headshotHitboxTransparency_comment = "Maximum opacity of the headshot hitbox";

    // ZoomConfig
    public static final String zoom_path = "zoom";

    public static final String enableScrollingZoom_path = "EnableScrollingZoom";
    public static final String enableScrollingZoom_comment = "Whether to enable zoom switching with the mouse scroll wheel";

    public static final String scrollingZoomCycle_path = "ScrollingZoomCycle";
    public static final String scrollingZoomCycle_comment = "Whether mouse scroll wheel zooming cycles";

    public static final String invertScrollingZoom_path = "InvertScrollingZoom";
    public static final String invertScrollingZoom_comment = "Whether to invert the mouse scroll wheel zoom direction";

    public static final String screenDistanceCoefficient_path = "ScreenDistanceCoefficient";
    public static final String screenDistanceCoefficient_comment = "Screen distance coefficient for zoom, using MDV standard, default is MDV133";

    public static final String zoomSensitivityBaseMultiplier_path = "ZoomSensitivityBaseMultiplier";
    public static final String zoomSensitivityBaseMultiplier_comment = "Zoom sensitivity is multiplied by this factor";

    private ClientModConfigTag() {}
}
