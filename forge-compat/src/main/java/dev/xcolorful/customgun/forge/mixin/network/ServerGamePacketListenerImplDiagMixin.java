package dev.xcolorful.customgun.forge.mixin.network;

import dev.xcolorful.customgun.core.network.ConnectionDiag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundCustomPayloadPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * [CGC-CONN] 临时连接诊断，排障后移除。
 */
@Mixin(ServerGamePacketListenerImpl.class)
public class ServerGamePacketListenerImplDiagMixin {

    @Shadow
    public ServerPlayer player;
    @Shadow
    public Connection connection;

    @Unique
    private boolean cgc$diagFirstTick;
    @Unique
    private boolean cgc$diagFirstMove;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void cgc$diagInit(MinecraftServer server, Connection connection, ServerPlayer player, CallbackInfo ci) {
        ConnectionDiag.attach(connection, player.getGameProfile().getName());
        ConnectionDiag.mark(connection, "SERVER_PLAY_LISTENER_CREATED",
                "player=" + player.getName().getString() + " uuid=" + player.getUUID());
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void cgc$diagTick(CallbackInfo ci) {
        if (!this.cgc$diagFirstTick) {
            this.cgc$diagFirstTick = true;
            ConnectionDiag.info(this.connection, "SERVER_PLAY_FIRST_TICK", "player=" + this.player.getName().getString());
        }
    }

    @Inject(method = "handleMovePlayer", at = @At("HEAD"))
    private void cgc$diagHandleMovePlayer(ServerboundMovePlayerPacket packet, CallbackInfo ci) {
        if (!this.cgc$diagFirstMove) {
            this.cgc$diagFirstMove = true;
            ConnectionDiag.info(this.connection, "SERVER_PLAY_FIRST_MOVE_PACKET", "player=" + this.player.getName().getString());
        }
    }

    @Inject(method = "handleCustomPayload", at = @At("HEAD"))
    private void cgc$diagHandleCustomPayload(ServerboundCustomPayloadPacket packet, CallbackInfo ci) {
        if (ConnectionDiag.isYoung(this.connection, 60_000L)) {
            var data = packet.getData();
            ConnectionDiag.info(this.connection, "SERVER_PLAY_CUSTOM_PAYLOAD_RECEIVED",
                    "channel=" + packet.getIdentifier() + " bytes=" + (data == null ? "null" : data.readableBytes()));
        }
    }

    @Inject(method = "disconnect", at = @At("HEAD"))
    private void cgc$diagDisconnect(Component reason, CallbackInfo ci) {
        ConnectionDiag.info(this.connection, "SERVER_PLAY_DISCONNECT_REQUESTED",
                "player=" + this.player.getName().getString() + " reason=" + (reason == null ? "null" : reason.getString()));
    }

    @Inject(method = "onDisconnect", at = @At("HEAD"))
    private void cgc$diagOnDisconnect(Component reason, CallbackInfo ci) {
        ConnectionDiag.info(this.connection, "SERVER_PLAY_ON_DISCONNECT",
                "player=" + this.player.getName().getString() + " reason=" + (reason == null ? "null" : reason.getString()));
    }
}
