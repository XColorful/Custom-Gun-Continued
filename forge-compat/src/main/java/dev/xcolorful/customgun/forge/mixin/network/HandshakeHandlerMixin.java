package dev.xcolorful.customgun.forge.mixin.network;

import dev.xcolorful.customgun.core.network.ConnectionDiag;
import net.minecraft.network.Connection;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.HandshakeHandler;
import net.minecraftforge.network.HandshakeMessages;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.Set;
import java.util.concurrent.Future;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/**
 * [CGC-CONN] 临时连接诊断：记录 Forge 登录握手每个包的发送、回复与等待状态，排障后移除。
 */
@Mixin(value = HandshakeHandler.class, remap = false)
public abstract class HandshakeHandlerMixin {

    @Shadow
    private List<NetworkRegistry.LoginPayload> messageList;
    @Shadow
    private List<Integer> sentMessages;
    @Shadow
    private int packetPosition;
    @Shadow
    private Connection manager;
    @Shadow
    @Final
    private NetworkDirection direction;
    @Shadow
    private Set<ResourceLocation> registriesToReceive;
    @Shadow
    private List<Future<Void>> pendingFutures;

    @Unique
    private int cgc$diagTick;
    @Unique
    private int cgc$diagLastPos;
    @Unique
    private int cgc$diagLastSent;
    @Unique
    private int cgc$diagLastPending;
    @Unique
    private boolean cgc$diagWaiting;
    @Unique
    private long cgc$diagWaitStart;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void cgc$diagInit(Connection manager, NetworkDirection side, CallbackInfo ci) {
        try {
            this.cgc$diagLastPos = this.packetPosition;
            this.cgc$diagLastSent = this.sentMessages == null ? -1 : this.sentMessages.size();
            this.cgc$diagLastPending = this.pendingFutures == null ? -1 : this.pendingFutures.size();
            ConnectionDiag.mark(this.manager, "HANDSHAKE_HANDLER_CREATED",
                    "direction=" + this.direction + " memoryConnection=" + this.manager.isMemoryConnection()
                            + " messageCount=" + (this.messageList == null ? -1 : this.messageList.size())
                            + " order=" + cgc$describePayloads(this.messageList));
        } catch (Throwable t) {
            ConnectionDiag.error(manager, "HANDSHAKE_DIAG_INIT_ERROR", t);
        }
    }

    @Inject(method = "tickServer", at = @At("HEAD"))
    private void cgc$diagTickServerHead(CallbackInfoReturnable<Boolean> cir) {
        try {
            this.cgc$diagTick++;
            boolean sending = this.packetPosition < this.messageList.size();
            int sentSize = this.sentMessages.size();
            int pendingSize = this.pendingFutures.size();
            boolean changed = this.packetPosition != this.cgc$diagLastPos
                    || sentSize != this.cgc$diagLastSent
                    || pendingSize != this.cgc$diagLastPending;
            if (sending) {
                NetworkRegistry.LoginPayload next = this.messageList.get(this.packetPosition);
                ConnectionDiag.mark(this.manager, "HANDSHAKE_TICK_SEND",
                        "packetPosition=" + this.packetPosition + "/" + this.messageList.size()
                                + " next=" + cgc$describePayload(next)
                                + " sent=" + ConnectionDiag.safeList(this.sentMessages)
                                + " pendingFutures=" + pendingSize);
            } else if (changed || this.cgc$diagTick % 20 == 0) {
                ConnectionDiag.info(this.manager, "HANDSHAKE_TICK_WAIT",
                        "packetPosition=" + this.packetPosition + "/" + this.messageList.size()
                                + " sent=" + ConnectionDiag.safeList(this.sentMessages)
                                + " pendingFutures=" + pendingSize);
            }
            if (!sending && !this.cgc$diagWaiting) {
                this.cgc$diagWaiting = true;
                this.cgc$diagWaitStart = ConnectionDiag.mark(this.manager, "HANDSHAKE_WAIT_REPLIES",
                        "sent=" + ConnectionDiag.safeList(this.sentMessages) + " pendingFutures=" + pendingSize);
            } else if (sending && this.cgc$diagWaiting) {
                this.cgc$diagWaiting = false;
                ConnectionDiag.finish(this.manager, "HANDSHAKE_WAIT_REPLIES", this.cgc$diagWaitStart, "next packet to send");
            }
            this.cgc$diagLastPos = this.packetPosition;
            this.cgc$diagLastSent = sentSize;
            this.cgc$diagLastPending = pendingSize;
        } catch (Throwable t) {
            ConnectionDiag.error(this.manager, "HANDSHAKE_TICK_DIAG_ERROR", t);
        }
    }

    @Inject(method = "tickServer", at = @At("RETURN"))
    private void cgc$diagTickServerReturn(CallbackInfoReturnable<Boolean> cir) {
        try {
            if (Boolean.TRUE.equals(cir.getReturnValue())) {
                if (this.cgc$diagWaiting) {
                    this.cgc$diagWaiting = false;
                    ConnectionDiag.finish(this.manager, "HANDSHAKE_WAIT_REPLIES", this.cgc$diagWaitStart, "handshake complete");
                }
                ConnectionDiag.info(this.manager, "HANDSHAKE_COMPLETE",
                        "packetPosition=" + this.packetPosition + "/" + this.messageList.size()
                                + " sent=" + ConnectionDiag.safeList(this.sentMessages));
                ConnectionDiag.clearStage(this.manager);
            }
        } catch (Throwable t) {
            ConnectionDiag.error(this.manager, "HANDSHAKE_TICK_DIAG_ERROR", t);
        }
    }

    @Inject(method = "handleIndexedMessage", at = @At("HEAD"))
    private void cgc$diagHandleIndexedHead(IntSupplier message, Supplier<NetworkEvent.Context> contextSupplier, CallbackInfo ci) {
        try {
            ConnectionDiag.info(this.manager, "HANDSHAKE_REPLY_RECEIVED",
                    "index=" + message.getAsInt() + " msg=" + message.getClass().getSimpleName()
                            + " sentBefore=" + ConnectionDiag.safeList(this.sentMessages));
        } catch (Throwable t) {
            ConnectionDiag.error(this.manager, "HANDSHAKE_REPLY_DIAG_ERROR", t);
        }
    }

    @Inject(method = "handleIndexedMessage", at = @At("RETURN"))
    private void cgc$diagHandleIndexedReturn(IntSupplier message, Supplier<NetworkEvent.Context> contextSupplier, CallbackInfo ci) {
        try {
            ConnectionDiag.info(this.manager, "HANDSHAKE_REPLY_PROCESSED",
                    "index=" + message.getAsInt() + " sentAfter=" + ConnectionDiag.safeList(this.sentMessages));
        } catch (Throwable t) {
            ConnectionDiag.error(this.manager, "HANDSHAKE_REPLY_DIAG_ERROR", t);
        }
    }

    @Inject(method = "handleServerModListOnClient", at = @At("HEAD"))
    private void cgc$diagServerModListOnClient(HandshakeMessages.S2CModList message, Supplier<NetworkEvent.Context> contextSupplier, CallbackInfo ci) {
        ConnectionDiag.info(this.manager, "HANDSHAKE_S2C_MOD_LIST_HANDLE", "thread=" + Thread.currentThread().getName());
    }

    @Inject(method = "handleClientModListOnServer", at = @At("HEAD"))
    private void cgc$diagClientModListOnServer(HandshakeMessages.C2SModListReply message, Supplier<NetworkEvent.Context> contextSupplier, CallbackInfo ci) {
        ConnectionDiag.info(this.manager, "HANDSHAKE_C2S_MOD_LIST_REPLY_HANDLE", "thread=" + Thread.currentThread().getName());
    }

    @Inject(method = "handleRegistryMessage", at = @At("HEAD"))
    private void cgc$diagRegistryMessage(HandshakeMessages.S2CRegistry message, Supplier<NetworkEvent.Context> contextSupplier, CallbackInfo ci) {
        try {
            ConnectionDiag.info(this.manager, "HANDSHAKE_S2C_REGISTRY_HANDLE",
                    "registry=" + message.getRegistryName()
                            + " remaining=" + (this.registriesToReceive == null ? -1 : this.registriesToReceive.size()));
        } catch (Throwable t) {
            ConnectionDiag.error(this.manager, "HANDSHAKE_REGISTRY_DIAG_ERROR", t);
        }
    }

    @Inject(method = "handleRegistryLoading", at = @At("HEAD"))
    private void cgc$diagRegistryLoadingHead(Supplier<NetworkEvent.Context> contextSupplier, CallbackInfoReturnable<Boolean> cir) {
        ConnectionDiag.mark(this.manager, "HANDSHAKE_REGISTRY_INJECT_WAIT_MAIN_THREAD",
                "remaining=" + (this.registriesToReceive == null ? -1 : this.registriesToReceive.size()));
    }

    @Inject(method = "handleRegistryLoading", at = @At("RETURN"))
    private void cgc$diagRegistryLoadingReturn(Supplier<NetworkEvent.Context> contextSupplier, CallbackInfoReturnable<Boolean> cir) {
        boolean success = Boolean.TRUE.equals(cir.getReturnValue());
        ConnectionDiag.info(this.manager, "HANDSHAKE_REGISTRY_INJECT_RETURN", "success=" + success);
        if (success) {
            ConnectionDiag.clearStage(this.manager);
        } else {
            ConnectionDiag.mark(this.manager, "HANDSHAKE_REGISTRY_INJECT_FAILED", null);
        }
    }

    @Inject(method = "handleConfigSync", at = @At("HEAD"))
    private void cgc$diagConfigSync(HandshakeMessages.S2CConfigData message, Supplier<NetworkEvent.Context> contextSupplier, CallbackInfo ci) {
        ConnectionDiag.info(this.manager, "HANDSHAKE_S2C_CONFIG_SYNC_HANDLE_START",
                "file=" + message.getFileName() + " bytes=" + (message.getBytes() == null ? -1 : message.getBytes().length)
                        + " thread=" + Thread.currentThread().getName());
    }

    @Inject(method = "handleConfigSync", at = @At("RETURN"))
    private void cgc$diagConfigSyncReturn(HandshakeMessages.S2CConfigData message, Supplier<NetworkEvent.Context> contextSupplier, CallbackInfo ci) {
        ConnectionDiag.info(this.manager, "HANDSHAKE_S2C_CONFIG_SYNC_HANDLE_RETURN", "file=" + message.getFileName());
    }

    @Inject(method = "handleClientAck", at = @At("HEAD"))
    private void cgc$diagClientAck(HandshakeMessages.C2SAcknowledge message, Supplier<NetworkEvent.Context> contextSupplier, CallbackInfo ci) {
        ConnectionDiag.info(this.manager, "HANDSHAKE_CLIENT_ACK_HANDLE_BEGIN", null);
    }

    @Unique
    private static String cgc$describePayloads(List<NetworkRegistry.LoginPayload> payloads) {
        if (payloads == null || payloads.isEmpty()) return "[]";
        StringBuilder sb = new StringBuilder("[");
        int limit = Math.min(payloads.size(), 64);
        for (int i = 0; i < limit; i++) {
            if (i > 0) sb.append(", ");
            sb.append(i).append(':').append(cgc$describePayload(payloads.get(i)));
        }
        if (payloads.size() > limit) sb.append(", ... ").append(payloads.size() - limit).append(" more");
        return sb.append(']').toString();
    }

    @Unique
    private static String cgc$describePayload(NetworkRegistry.LoginPayload payload) {
        if (payload == null) return "null";
        return "{channel=" + payload.getChannelName()
                + ", context=" + payload.getMessageContext()
                + ", needsResponse=" + payload.needsResponse()
                + ", bytes=" + (payload.getData() == null ? "null" : payload.getData().readableBytes()) + "}";
    }
}
