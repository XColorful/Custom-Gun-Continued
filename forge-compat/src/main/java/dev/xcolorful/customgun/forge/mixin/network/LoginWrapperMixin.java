package dev.xcolorful.customgun.forge.mixin.network;

import dev.xcolorful.customgun.core.network.ConnectionDiag;
import net.minecraft.network.Connection;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.LoginWrapper;
import net.minecraftforge.network.NetworkEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * [CGC-CONN] 临时连接诊断：记录 Forge loginwrapper 收发，排障后移除。
 */
@Mixin(value = LoginWrapper.class, remap = false)
public class LoginWrapperMixin {

    @Inject(method = "wrapperReceived", at = @At("HEAD"))
    private void cgc$diagWrapperReceived(NetworkEvent packet, CallbackInfo ci) {
        try {
            FriendlyByteBuf payload = packet.getPayload();
            ConnectionDiag.info(null, "LOGIN_WRAPPER_RECEIVED",
                    "loginIndex=" + packet.getLoginIndex() + " payloadBytes=" + (payload == null ? "null" : payload.readableBytes())
                            + " event=" + packet.getClass().getSimpleName());
        } catch (Throwable t) {
            ConnectionDiag.error(null, "LOGIN_WRAPPER_DIAG_ERROR", t);
        }
    }

    @Inject(method = "sendServerToClientLoginPacket", at = @At("HEAD"))
    private void cgc$diagSendLoginPacket(ResourceLocation channel, FriendlyByteBuf buffer, int index, Connection manager, CallbackInfo ci) {
        try {
            ConnectionDiag.info(manager, "LOGIN_PACKET_SENT",
                    "channel=" + channel + " loginIndex=" + index + " payloadBytes=" + (buffer == null ? "null" : buffer.readableBytes()));
        } catch (Throwable t) {
            ConnectionDiag.error(manager, "LOGIN_PACKET_DIAG_ERROR", t);
        }
    }
}
