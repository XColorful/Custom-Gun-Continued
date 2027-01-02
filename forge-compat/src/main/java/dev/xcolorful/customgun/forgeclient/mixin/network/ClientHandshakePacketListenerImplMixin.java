package dev.xcolorful.customgun.forgeclient.mixin.network;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.xcolorful.customgun.core.network.ConnectionDiag;
import net.minecraft.client.multiplayer.ClientHandshakePacketListenerImpl;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.login.ClientboundCustomQueryPacket;
import net.minecraft.network.protocol.login.ClientboundGameProfilePacket;
import net.minecraft.network.protocol.login.ClientboundHelloPacket;
import net.minecraft.network.protocol.login.ClientboundLoginCompressionPacket;
import net.minecraft.network.protocol.login.ClientboundLoginDisconnectPacket;
import net.minecraftforge.network.ICustomPacket;
import net.minecraftforge.network.NetworkHooks;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * [CGC-CONN] 临时连接诊断，排障后移除。
 */
@Mixin(ClientHandshakePacketListenerImpl.class)
public class ClientHandshakePacketListenerImplMixin {

    @Shadow
    private Connection connection;

    @Inject(method = "handleHello", at = @At("HEAD"))
    private void cgc$diagHandleHello(ClientboundHelloPacket packet, CallbackInfo ci) {
        ConnectionDiag.mark(this.connection, "CLIENT_LOGIN_HELLO_RECEIVED", "auth/encrypt start");
    }

    @Inject(method = "handleCompression", at = @At("HEAD"))
    private void cgc$diagHandleCompression(ClientboundLoginCompressionPacket packet, CallbackInfo ci) {
        ConnectionDiag.info(this.connection, "CLIENT_LOGIN_COMPRESSION_SET", "threshold=" + packet.getCompressionThreshold());
    }

    @Inject(method = "handleCustomQuery", at = @At("HEAD"))
    private void cgc$diagHandleCustomQueryHead(ClientboundCustomQueryPacket packet, CallbackInfo ci) {
        ConnectionDiag.mark(this.connection, "CLIENT_LOGIN_CUSTOM_QUERY_RECEIVED",
                "txId=" + packet.getTransactionId() + " identifier=" + packet.getIdentifier()
                        + " payloadBytes=" + (packet.getData() == null ? "null" : packet.getData().readableBytes()));
    }

    @WrapOperation(method = "handleCustomQuery",
            at = @At(value = "INVOKE", target = "Lnet/minecraftforge/network/NetworkHooks;onCustomPayload(Lnet/minecraftforge/network/ICustomPacket;Lnet/minecraft/network/Connection;)Z"))
    private boolean cgc$diagCustomQueryResult(ICustomPacket<?> packet, Connection connection, Operation<Boolean> original) {
        boolean handled = original.call(packet, connection);
        ConnectionDiag.info(connection, "CLIENT_LOGIN_CUSTOM_QUERY_RESULT",
                "handledByForge=" + handled + (handled ? "" : " -> vanilla fallback: reply null payload and status=connect.negotiating"));
        if (handled) {
            ConnectionDiag.mark(connection, "CLIENT_LOGIN_WAIT_NEXT_LOGIN_PACKET",
                    "after customQuery txId=" + (packet == null ? -1 : packet.getIndex()));
        }
        return handled;
    }

    @Inject(method = "handleGameProfile", at = @At("HEAD"))
    private void cgc$diagHandleGameProfileHead(ClientboundGameProfilePacket packet, CallbackInfo ci) {
        ConnectionDiag.mark(this.connection, "CLIENT_GAME_PROFILE_RECEIVED_SWITCH_TO_PLAY",
                "profile=" + (packet.getGameProfile() == null ? "null" : packet.getGameProfile().getName()));
    }

    @Inject(method = "handleGameProfile", at = @At("RETURN"))
    private void cgc$diagHandleGameProfileReturn(ClientboundGameProfilePacket packet, CallbackInfo ci) {
        ConnectionDiag.info(this.connection, "CLIENT_GAME_PROFILE_HANDLED", null);
    }

    @Inject(method = "handleDisconnect", at = @At("HEAD"))
    private void cgc$diagHandleDisconnect(ClientboundLoginDisconnectPacket packet, CallbackInfo ci) {
        ConnectionDiag.info(this.connection, "CLIENT_LOGIN_LOGIN_DISCONNECT_PACKET",
                "reason=" + (packet.getReason() == null ? "null" : packet.getReason().getString()));
    }

    @Inject(method = "onDisconnect", at = @At("HEAD"))
    private void cgc$diagOnDisconnect(Component reason, CallbackInfo ci) {
        ConnectionDiag.info(this.connection, "CLIENT_LOGIN_ON_DISCONNECT",
                "reason=" + (reason == null ? "null" : reason.getString()));
    }
}
