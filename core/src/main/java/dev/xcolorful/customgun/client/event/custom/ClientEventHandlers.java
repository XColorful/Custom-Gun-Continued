package dev.xcolorful.customgun.client.event.custom;

import dev.xcolorful.customgun.client.api.event._CustomEventType;
import dev.xcolorful.customgun.client.entity.shooter.player._LocalAnimHandler;
import dev.xcolorful.customgun.client.entity.shooter.player._LocalHitHandler;
import dev.xcolorful.customgun.client.entity.shooter.player._LocalMessageHandler;
import dev.xcolorful.customgun.client.entity.shooter.player._LocalPerspectiveHandler;
import dev.xcolorful.customgun.client.renderer.entity.AimTrajectoryRenderer;
import dev.xcolorful.customgun.client.renderer.item.gun.GunCameraHelper;
import dev.xcolorful.customgun.client.renderer.item.gun.GunRendererAddon;
import dev.xcolorful.customgun.client.renderer.item.gun.GunZeroingAddon;
import dev.xcolorful.customgun.client.renderer.trainer.HeadshotTrainerRenderer;
import dev.xcolorful.customgun.client.renderer.trainer.ZeroingTrainerRenderer;
import dev.xcolorful.customgun.client.text.placeholder.attachment.LocalHitDistanceParser;
import dev.xcolorful.customgun.client.renderer.shooter.FirstPersonRender;
import dev.xcolorful.customgun.client.renderer.victim.GunHurtBobTweak;
import dev.xcolorful.customgun.client.resource._AllAssetsManager;
import dev.xcolorful.customgun.client.sound.SoundPlayManager;
import dev.xcolorful.customgun.client.util.ClientRenderProfiler;
import dev.xcolorful.customgun.core.api.event.CustomEventType;
import dev.xcolorful.customgun.core.api.event.EventPriority;
import dev.xcolorful.customgun.core.api.event.EventType;
import dev.xcolorful.customgun.core.api.event.ICustomEventRegister;
import dev.xcolorful.customgun.core.event.custom.CoreEventHandlers;

public class ClientEventHandlers {

    public static void registerAll(ICustomEventRegister customEventRegister) {
        // 优先注入客户端事件类
        _CustomEventType.mixinClientEventClass();

        CoreEventHandlers.register(customEventRegister, SoundPlayManager.get(), EventType.CLIENT_TICK_EVENT, EventPriority.NORMAL, false);
        CoreEventHandlers.register(customEventRegister, _AllAssetsManager.INSTANCE, EventType.ADD_CLIENT_RELOAD_LISTENER_EVENT, EventPriority.NORMAL, false);
        CoreEventHandlers.register(customEventRegister, GunCameraHelper.get(), EventType.COMPUTE_CAMERA_ANGLES_EVENT, EventPriority.NORMAL, false);
        CoreEventHandlers.register(customEventRegister, GunCameraHelper.get(), EventType.COMPUTE_FOV_EVENT, EventPriority.NORMAL, false);
        CoreEventHandlers.register(customEventRegister, GunCameraHelper.get(), EventType.COMPUTE_FOV_MODIFIER_EVENT, EventPriority.LOW, false);
        CoreEventHandlers.register(customEventRegister, _LocalAnimHandler.get(), EventType.CLIENT_TICK_EVENT, EventPriority.NORMAL, false);
        CoreEventHandlers.register(customEventRegister, _LocalAnimHandler.get(), EventType.RENDER_FRAME_EVENT, EventPriority.NORMAL, false);
        CoreEventHandlers.register(customEventRegister, ClientRenderProfiler.get(), EventType.RENDER_FRAME_EVENT, EventPriority.LOW, false);
        CoreEventHandlers.register(customEventRegister, FirstPersonRender.get(), EventType.RENDER_HAND_EVENT, EventPriority.NORMAL, false);
        CoreEventHandlers.register(customEventRegister, _LocalPerspectiveHandler.Helper.get(), EventType.PREPARE_CLIENT_TICK_EVENT, EventPriority.LOWEST, false);
        CoreEventHandlers.register(customEventRegister, GunZeroingAddon.get(), EventType.CLIENT_TICK_EVENT, EventPriority.LOWEST, false);
        CoreEventHandlers.register(customEventRegister, GunZeroingAddon.get(), EventType.COMPUTE_CAMERA_ANGLES_EVENT, EventPriority.LOWEST, false);
        CoreEventHandlers.register(customEventRegister, ZeroingTrainerRenderer.get(),
                EventType.RENDER_TRANSLUCENT_EVENT, // EventType.SUBMIT_CUSTOM_GEOMETRY_EVENT,
                EventPriority.NORMAL, false);
        CoreEventHandlers.register(customEventRegister, LocalHitDistanceParser.INSTANCE, EventType.CLIENT_TICK_EVENT, EventPriority.NORMAL, false);
        CoreEventHandlers.register(customEventRegister, HeadshotTrainerRenderer.get(), EventType.CLIENT_TICK_EVENT, EventPriority.NORMAL, false);
        CoreEventHandlers.register(customEventRegister, HeadshotTrainerRenderer.get(),
                EventType.RENDER_TRANSLUCENT_EVENT, // EventType.SUBMIT_CUSTOM_GEOMETRY_EVENT,
                EventPriority.NORMAL, false);
        CoreEventHandlers.register(customEventRegister, AimTrajectoryRenderer.get(), EventType.CLIENT_TICK_EVENT, EventPriority.NORMAL, false);
        CoreEventHandlers.register(customEventRegister, AimTrajectoryRenderer.get(),
                EventType.RENDER_TRANSLUCENT_EVENT, // EventType.SUBMIT_CUSTOM_GEOMETRY_EVENT,
                EventPriority.NORMAL, false);

        // ----custom event type----
        CoreEventHandlers.register(customEventRegister, _LocalMessageHandler.get(), CustomEventType.SWAP_ITEM_WITH_OFFHAND_EVENT, EventPriority.NORMAL, false);
        CoreEventHandlers.register(customEventRegister, GunHurtBobTweak.get(), CustomEventType.PROJECTILE_HIT_ENTITY_EVENT, EventPriority.NORMAL, false);
        CoreEventHandlers.register(customEventRegister, GunRendererAddon.get(), CustomEventType.GUN_FIRE_EVENT, EventPriority.NORMAL, false);
        CoreEventHandlers.register(customEventRegister, GunRendererAddon.get(), CustomEventType.ITEM_IN_HAND_BOB_VIEW_EVENT, EventPriority.NORMAL, false);
        CoreEventHandlers.register(customEventRegister, GunRendererAddon.get(), CustomEventType.LEVEL_BOB_VIEW_EVENT, EventPriority.NORMAL, false);
        CoreEventHandlers.register(customEventRegister, GunCameraHelper.Addon.get(), CustomEventType.GUN_FIRE_EVENT, EventPriority.NORMAL, false);
        CoreEventHandlers.register(customEventRegister, GunCameraHelper.Addon.get(), CustomEventType.BEFORE_RENDER_HAND_EVENT, EventPriority.NORMAL, false);
        CoreEventHandlers.register(customEventRegister, _LocalHitHandler.get(), CustomEventType.PROJECTILE_HIT_ENTITY_FINISH_EVENT, EventPriority.NORMAL, false);
        CoreEventHandlers.register(customEventRegister, _LocalHitHandler.get(), CustomEventType.PROJECTILE_KILL_ENTITY_EVENT, EventPriority.NORMAL, false);
        CoreEventHandlers.register(customEventRegister, _LocalPerspectiveHandler.get(), CustomEventType.SHOOTER_SWITCH_AIM_EVENT, EventPriority.LOWEST, true);
        CoreEventHandlers.register(customEventRegister, GunZeroingAddon.Notifier.get(), CustomEventType.SHOOTER_SWITCH_AIM_EVENT,  EventPriority.LOW, false);
    }
}
