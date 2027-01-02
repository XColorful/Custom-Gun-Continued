package dev.xcolorful.customgun.forge.mixin.network;

import dev.xcolorful.customgun.core.network.ConnectionDiag;
import net.minecraft.network.Connection;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.IEventListener;
import net.minecraftforge.network.ICustomPacket;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkInstance;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * [CGC-CONN] 临时连接诊断：
 * <ul>
 *     <li>Forge 的 NetworkInstance.handleError 是空实现，事件监听器抛出的异常会被静默吞掉并导致握手包没有回复，这里补日志</li>
 *     <li>记录连接早期各网络事件的分发与 handled 结果</li>
 * </ul>
 * 排障后移除。
 */
@Mixin(value = NetworkInstance.class, remap = false)
public class NetworkInstanceMixin {

    @Shadow
    private ResourceLocation channelName;

    @Inject(method = "handleError", at = @At("HEAD"))
    private void cgc$diagHandleError(IEventBus bus, Event event, IEventListener[] listeners, int index, Throwable throwable, CallbackInfo ci) {
        try {
            ConnectionDiag.error(null, "NETWORK_EVENT_ERROR_SWALLOWED",
                    "channel=" + channelName + " event=" + (event == null ? "null" : event.getClass().getName())
                            + " listenerIndex=" + index, throwable);
        } catch (Throwable ignored) {
        }
    }

    @Inject(method = "dispatch", at = @At("HEAD"))
    private void cgc$diagDispatchHead(NetworkDirection side, ICustomPacket<?> packet, Connection manager, CallbackInfoReturnable<Boolean> cir) {
        try {
            if (ConnectionDiag.isYoung(manager, 60_000L)) {
                var data = packet == null ? null : packet.getInternalData();
                ConnectionDiag.info(manager, "NETWORK_EVENT_DISPATCH",
                        "channel=" + channelName + " side=" + side + " event=" + (packet == null ? "null" : packet.getDirection())
                                + " index=" + (packet == null ? -1 : packet.getIndex())
                                + " payloadBytes=" + (data == null ? "null" : data.readableBytes()));
            }
        } catch (Throwable ignored) {
        }
    }

    @Inject(method = "dispatch", at = @At("RETURN"))
    private void cgc$diagDispatchReturn(NetworkDirection side, ICustomPacket<?> packet, Connection manager, CallbackInfoReturnable<Boolean> cir) {
        try {
            if (ConnectionDiag.isYoung(manager, 60_000L)) {
                ConnectionDiag.info(manager, "NETWORK_EVENT_DISPATCH_RETURN",
                        "channel=" + channelName + " side=" + side + " index=" + (packet == null ? -1 : packet.getIndex())
                                + " handled=" + cir.getReturnValue());
            }
        } catch (Throwable ignored) {
        }
    }
}
