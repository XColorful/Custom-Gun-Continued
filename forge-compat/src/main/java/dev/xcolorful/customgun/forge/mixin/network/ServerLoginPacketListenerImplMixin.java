package dev.xcolorful.customgun.forge.mixin.network;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.xcolorful.customgun.core.network.ConnectionDiag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.login.ServerboundCustomQueryPacket;
import net.minecraft.network.protocol.login.ServerboundHelloPacket;
import net.minecraft.network.protocol.login.ServerboundKeyPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerLoginPacketListenerImpl;
import net.minecraftforge.network.ICustomPacket;
import net.minecraftforge.network.NetworkHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * [CGC-CONN] 临时连接诊断，排障后移除。
 */
@Mixin(ServerLoginPacketListenerImpl.class)
public class ServerLoginPacketListenerImplMixin {

    @Unique
    private Connection cgc$connection;
    @Unique
    private int cgc$ticks;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void cgc$diagInit(MinecraftServer server, Connection connection, CallbackInfo ci) {
        this.cgc$connection = connection;
        ConnectionDiag.mark(connection, "SERVER_LOGIN_LISTENER_CREATED", null);
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void cgc$diagTick(CallbackInfo ci) {
        this.cgc$ticks++;
        if (this.cgc$ticks == 1 || this.cgc$ticks <= 5 || this.cgc$ticks % 20 == 0) {
            ConnectionDiag.info(this.cgc$connection, "SERVER_LOGIN_TICK", "ticks=" + this.cgc$ticks);
        }
    }

    @WrapOperation(method = "tick",
            at = @At(value = "INVOKE", target = "Lnet/minecraftforge/network/NetworkHooks;tickNegotiation(Lnet/minecraft/server/network/ServerLoginPacketListenerImpl;Lnet/minecraft/network/Connection;Lnet/minecraft/server/level/ServerPlayer;)Z"))
    private boolean cgc$diagTickNegotiation(ServerLoginPacketListenerImpl listener, Connection connection,
                                            ServerPlayer player, Operation<Boolean> original) {
        ConnectionDiag.info(connection, "SERVER_LOGIN_TICK_NEGOTIATION_CALL", "ticks=" + this.cgc$ticks);
        boolean complete = original.call(listener, connection, player);
        ConnectionDiag.info(connection, "SERVER_LOGIN_TICK_NEGOTIATION_RETURN", "complete=" + complete);
        return complete;
    }

    @Inject(method = "handleHello", at = @At("HEAD"))
    private void cgc$diagHandleHello(ServerboundHelloPacket packet, CallbackInfo ci) {
        ConnectionDiag.mark(this.cgc$connection, "SERVER_LOGIN_HELLO",
                "name=" + packet.name() + " profileId=" + packet.profileId());
    }

    @Inject(method = "handleHello", at = @At("RETURN"))
    private void cgc$diagHandleHelloReturn(ServerboundHelloPacket packet, CallbackInfo ci) {
        ConnectionDiag.info(this.cgc$connection, "SERVER_LOGIN_HELLO_RETURN", null);
    }

    @WrapOperation(method = "handleHello",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/network/Connection;send(Lnet/minecraft/network/protocol/Packet;)V"))
    private void cgc$diagHandleHelloSend(Connection connection, net.minecraft.network.protocol.Packet<?> packet, Operation<Void> original) {
        ConnectionDiag.info(connection, "SERVER_LOGIN_SEND_HELLO_CALL", "packet=" + packet.getClass().getSimpleName());
        original.call(connection, packet);
        ConnectionDiag.info(connection, "SERVER_LOGIN_SEND_HELLO_RETURN", null);
    }

    @Inject(method = "handleKey", at = @At("HEAD"))
    private void cgc$diagHandleKey(ServerboundKeyPacket packet, CallbackInfo ci) {
        ConnectionDiag.mark(this.cgc$connection, "SERVER_LOGIN_KEY_AUTHENTICATING", null);
    }

    @Inject(method = "handleCustomQueryPacket", at = @At("HEAD"))
    private void cgc$diagCustomQuery(ServerboundCustomQueryPacket packet, CallbackInfo ci) {
        var data = packet.getData();
        ConnectionDiag.info(this.cgc$connection, "SERVER_LOGIN_CUSTOM_QUERY_REPLY_RECEIVED",
                "txId=" + packet.getTransactionId() + " payloadBytes=" + (data == null ? "null" : data.readableBytes()));
    }

    @WrapOperation(method = "handleCustomQueryPacket",
            at = @At(value = "INVOKE", target = "Lnet/minecraftforge/network/NetworkHooks;onCustomPayload(Lnet/minecraftforge/network/ICustomPacket;Lnet/minecraft/network/Connection;)Z"))
    private boolean cgc$diagCustomQueryResult(ICustomPacket<?> packet, Connection connection, Operation<Boolean> original) {
        boolean handled = original.call(packet, connection);
        ConnectionDiag.info(connection, "SERVER_LOGIN_CUSTOM_QUERY_REPLY_RESULT",
                "handledByForge=" + handled + (handled ? "" : " -> vanilla disconnect(unexpected_query_response)"));
        return handled;
    }

    @Inject(method = "handleAcceptedLogin", at = @At("HEAD"))
    private void cgc$diagAcceptedLoginHead(CallbackInfo ci) {
        ConnectionDiag.mark(this.cgc$connection, "SERVER_LOGIN_ACCEPTED_LOGIN_START", null);
    }

    @Inject(method = "handleAcceptedLogin", at = @At("RETURN"))
    private void cgc$diagAcceptedLoginReturn(CallbackInfo ci) {
        ConnectionDiag.info(this.cgc$connection, "SERVER_LOGIN_ACCEPTED_LOGIN_RETURN", null);
    }

    @Inject(method = "placeNewPlayer", at = @At("HEAD"))
    private void cgc$diagPlaceNewPlayerHead(ServerPlayer player, CallbackInfo ci) {
        ConnectionDiag.attach(this.cgc$connection, player.getGameProfile().getName());
        ConnectionDiag.mark(this.cgc$connection, "SERVER_LOGIN_PLACE_NEW_PLAYER_START", "player=" + player.getName().getString());
    }

    @Inject(method = "placeNewPlayer", at = @At("RETURN"))
    private void cgc$diagPlaceNewPlayerReturn(ServerPlayer player, CallbackInfo ci) {
        ConnectionDiag.info(this.cgc$connection, "SERVER_LOGIN_PLACE_NEW_PLAYER_RETURN", "player=" + player.getName().getString());
    }

    @Inject(method = "disconnect", at = @At("HEAD"))
    private void cgc$diagDisconnect(Component reason, CallbackInfo ci) {
        ConnectionDiag.info(this.cgc$connection, "SERVER_LOGIN_DISCONNECT",
                "reason=" + (reason == null ? "null" : reason.getString()));
    }

    @Inject(method = "onDisconnect", at = @At("HEAD"))
    private void cgc$diagOnDisconnect(Component reason, CallbackInfo ci) {
        ConnectionDiag.info(this.cgc$connection, "SERVER_LOGIN_ON_DISCONNECT",
                "reason=" + (reason == null ? "null" : reason.getString()));
    }
}
