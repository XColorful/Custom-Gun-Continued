package dev.xcolorful.customgun.forge.mixin.network;

import dev.xcolorful.customgun.core.network.ConnectionDiag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.handshake.ClientIntentionPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerHandshakePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * [CGC-CONN] 临时连接诊断，排障后移除。
 */
@Mixin(ServerHandshakePacketListenerImpl.class)
public class ServerHandshakePacketListenerImplMixin {

    @Unique
    private Connection cgc$connection;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void cgc$diagInit(MinecraftServer server, Connection connection, CallbackInfo ci) {
        this.cgc$connection = connection;
    }

    @Inject(method = "handleIntention", at = @At("HEAD"))
    private void cgc$diagHandleIntention(ClientIntentionPacket packet, CallbackInfo ci) {
        ConnectionDiag.mark(this.cgc$connection, "SERVER_HANDSHAKE_INTENTION",
                "intention=" + packet.getIntention() + " protocol=" + packet.getProtocolVersion()
                        + " host=" + packet.getHostName() + ":" + packet.getPort() + " fmlVersion=" + packet.getFMLVersion());
    }
}
