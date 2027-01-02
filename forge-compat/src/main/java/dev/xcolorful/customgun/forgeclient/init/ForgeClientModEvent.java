package dev.xcolorful.customgun.forgeclient.init;

import dev.xcolorful.customgun.CustomGun;
import dev.xcolorful.customgun.client.init.ClientModEvent;
import dev.xcolorful.customgun.core.network.ConnectionDiag;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(value = Dist.CLIENT, modid = CustomGun.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ForgeClientModEvent {

    public static ClientModEvent CLIENT_MOD_EVENT = ClientModEvent.get();

    @SubscribeEvent
    public static void onClientLoggingIn(ClientPlayerNetworkEvent.LoggingIn event) {
        var conn = event.getConnection();
        if (event.getPlayer() != null) ConnectionDiag.attach(conn, event.getPlayer().getGameProfile().getName());
        long start = ConnectionDiag.mark(conn, "CLIENT_LOGGING_IN_EVENT", "player=" + (event.getPlayer() == null ? "null" : event.getPlayer().getGameProfile().getName()));
        CLIENT_MOD_EVENT.onClientLoggingIn(event.getPlayer(), conn);
        ConnectionDiag.finish(conn, "CLIENT_LOGGING_IN_EVENT", start, null);
    }
    @SubscribeEvent
    public static void onClientLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        ConnectionDiag.info(event.getConnection(), "CLIENT_LOGGING_OUT_EVENT", "player=" + event.getPlayer());
        CLIENT_MOD_EVENT.onClientLoggingOut(event.getPlayer(), event.getConnection());
    }
    @SubscribeEvent
    public static void onClientPlayerClone(ClientPlayerNetworkEvent.Clone event) {
        CLIENT_MOD_EVENT.onClientPlayerClone(event.getOldPlayer(), event.getNewPlayer());
    }
}
