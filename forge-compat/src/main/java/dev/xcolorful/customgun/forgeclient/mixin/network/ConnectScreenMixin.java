package dev.xcolorful.customgun.forgeclient.mixin.network;

import dev.xcolorful.customgun.core.network.ConnectionDiag;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * [CGC-CONN] 临时连接诊断，排障后移除。
 */
@Mixin(ConnectScreen.class)
public class ConnectScreenMixin {

    @Shadow
    volatile Connection connection;

    @Inject(method = "startConnecting", at = @At("HEAD"))
    private static void cgc$diagStartConnecting(Screen parent, Minecraft minecraft, ServerAddress address, ServerData serverData, boolean quickPlay, CallbackInfo ci) {
        ConnectionDiag.info(null, "CLIENT_CONNECT_START",
                "target=" + address.getHost() + ":" + address.getPort() + " quickPlay=" + quickPlay);
    }

    @Inject(method = "connect", at = @At("HEAD"))
    private void cgc$diagConnect(Minecraft minecraft, ServerAddress address, ServerData serverData, CallbackInfo ci) {
        ConnectionDiag.info(null, "CLIENT_CONNECT_THREAD_START", "target=" + address.getHost() + ":" + address.getPort());
    }

    @Inject(method = "updateStatus", at = @At("HEAD"))
    private void cgc$diagUpdateStatus(Component status, CallbackInfo ci) {
        ConnectionDiag.info(this.connection, "CLIENT_CONNECT_STATUS", "status=" + (status == null ? "null" : status.getString()));
    }
}
