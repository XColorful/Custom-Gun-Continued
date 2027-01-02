package dev.xcolorful.customgun.forge.mixin.network;

import dev.xcolorful.customgun.core.network.ConnectionDiag;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelHandlerContext;
import net.minecraft.network.Connection;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.PacketListener;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import javax.annotation.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

/**
 * [CGC-CONN] 临时连接诊断，排障后移除。
 */
@Mixin(Connection.class)
public abstract class ConnectionMixin {

    @Shadow
    private PacketListener packetListener;
    @Shadow
    @Nullable
    private Channel channel;

    @Unique
    private Connection cgc$self() {
        return (Connection) (Object) this;
    }

    @Unique
    private static boolean cgc$isLoginPacket(Packet<?> packet) {
        if (packet == null) return false;
        String name = packet.getClass().getName();
        return name.startsWith("net.minecraft.network.protocol.login.") || name.startsWith("net.minecraft.network.protocol.handshake.");
    }

    @Inject(method = "sendPacket", at = @At("HEAD"))
    private void cgc$diagSendPacket(Packet<?> packet, net.minecraft.network.PacketSendListener listener, CallbackInfo ci) {
        if (!cgc$isLoginPacket(packet)) return;
        Connection conn = cgc$self();
        ConnectionDiag.info(conn, "OUTBOUND_SEND_PACKET",
                "packet=" + packet.getClass().getSimpleName()
                        + " listener=" + (packetListener == null ? "null" : packetListener.getClass().getSimpleName())
                        + " connected=" + conn.isConnected()
                        + " channel=" + (channel == null ? "null" : ("open=" + channel.isOpen() + " active=" + channel.isActive()
                        + " writable=" + channel.isWritable() + " autoRead=" + channel.config().isAutoRead()))
                        + " thread=" + Thread.currentThread().getName());
    }

    @Inject(method = "doSendPacket", at = @At("HEAD"))
    private void cgc$diagDoSendPacket(Packet<?> packet, net.minecraft.network.PacketSendListener listener,
                                      ConnectionProtocol packetProtocol, ConnectionProtocol currentProtocol, CallbackInfo ci) {
        if (!cgc$isLoginPacket(packet)) return;
        ConnectionDiag.info(cgc$self(), "OUTBOUND_WRITE_PACKET",
                "packet=" + packet.getClass().getSimpleName() + " packetProtocol=" + packetProtocol
                        + " currentProtocol=" + currentProtocol
                        + " inEventLoop=" + (channel != null && channel.eventLoop().inEventLoop())
                        + " active=" + (channel != null && channel.isActive())
                        + " thread=" + Thread.currentThread().getName());
    }

    @WrapOperation(method = "doSendPacket",
            at = @At(value = "INVOKE", target = "Lio/netty/channel/Channel;writeAndFlush(Ljava/lang/Object;)Lio/netty/channel/ChannelFuture;"))
    private ChannelFuture cgc$diagWriteAndFlush(Channel channel, Object msg, Operation<ChannelFuture> original) {
        ChannelFuture future = original.call(channel, msg);
        if (msg instanceof Packet<?> packet && cgc$isLoginPacket(packet)) {
            Connection conn = cgc$self();
            String desc = "packet=" + packet.getClass().getSimpleName() + " done=" + future.isDone() + " success=" + future.isSuccess();
            ConnectionDiag.info(conn, "OUTBOUND_WRITE_SUBMITTED", desc);
            future.addListener(f -> {
                if (f.isSuccess()) {
                    ConnectionDiag.info(conn, "OUTBOUND_WRITE_OK", desc);
                } else {
                    ConnectionDiag.error(conn, "OUTBOUND_WRITE_FAILED", desc + " cause=" + f.cause(), f.cause());
                }
            });
        }
        return future;
    }

    @Inject(method = "channelRead0", at = @At("HEAD"))
    private void cgc$diagChannelRead0(ChannelHandlerContext ctx, Packet<?> packet, CallbackInfo ci) {
        if (!cgc$isLoginPacket(packet)) return;
        ConnectionDiag.info(cgc$self(), "INBOUND_PACKET",
                "packet=" + packet.getClass().getSimpleName()
                        + " listener=" + (packetListener == null ? "null" : packetListener.getClass().getSimpleName())
                        + " thread=" + Thread.currentThread().getName());
    }

    @Inject(method = "channelActive", at = @At("RETURN"))
    private void cgc$diagChannelActive(ChannelHandlerContext ctx, CallbackInfo ci) {
        Connection conn = cgc$self();
        ConnectionDiag.mark(conn, "NETTY_CHANNEL_ACTIVE",
                "channel=" + ctx.channel().getClass().getName() + " remoteAddress=" + ctx.channel().remoteAddress()
                        + " memoryConnection=" + conn.isMemoryConnection() + " autoRead=" + ctx.channel().config().isAutoRead()
                        + " active=" + ctx.channel().isActive());
    }

    @Inject(method = "channelInactive", at = @At("HEAD"))
    private void cgc$diagChannelInactive(ChannelHandlerContext ctx, CallbackInfo ci) {
        ConnectionDiag.info(cgc$self(), "NETTY_CHANNEL_INACTIVE", null);
    }

    @Inject(method = "disconnect", at = @At("HEAD"))
    private void cgc$diagDisconnect(Component reason, CallbackInfo ci) {
        Connection conn = cgc$self();
        ConnectionDiag.info(conn, "DISCONNECT_REQUESTED",
                "reason=" + (reason == null ? "null" : reason.getString()) + " connected=" + conn.isConnected());
    }

    @Inject(method = "setListener", at = @At("HEAD"))
    private void cgc$diagSetListener(PacketListener listener, CallbackInfo ci) {
        String from = packetListener == null ? "null" : packetListener.getClass().getName();
        ConnectionDiag.mark(cgc$self(), "LISTENER_SET", "from=" + from + " to=" + (listener == null ? "null" : listener.getClass().getName()));
    }

    @Inject(method = "exceptionCaught", at = @At("HEAD"))
    private void cgc$diagExceptionCaught(ChannelHandlerContext ctx, Throwable throwable, CallbackInfo ci) {
        ConnectionDiag.error(cgc$self(), "NETTY_EXCEPTION_CAUGHT", throwable);
    }

    @Inject(method = "handleDisconnection", at = @At("HEAD"))
    private void cgc$diagHandleDisconnectionHead(CallbackInfo ci) {
        Connection conn = cgc$self();
        ConnectionDiag.info(conn, "HANDLE_DISCONNECTION", "reason=" + conn.getDisconnectedReason());
    }

    @Inject(method = "handleDisconnection", at = @At("RETURN"))
    private void cgc$diagHandleDisconnectionReturn(CallbackInfo ci) {
        Connection conn = cgc$self();
        ConnectionDiag.close(conn, "handleDisconnection reason=" + conn.getDisconnectedReason());
    }

    @Inject(method = "setupCompression", at = @At("HEAD"))
    private void cgc$diagSetupCompression(int threshold, boolean validateDecompressed, CallbackInfo ci) {
        ConnectionDiag.info(cgc$self(), "COMPRESSION_SETUP", "threshold=" + threshold + " validate=" + validateDecompressed);
    }
}
