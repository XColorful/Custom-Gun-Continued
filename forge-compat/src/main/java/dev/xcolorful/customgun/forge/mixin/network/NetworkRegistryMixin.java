package dev.xcolorful.customgun.forge.mixin.network;

import dev.xcolorful.customgun.core.network.ConnectionDiag;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/**
 * [CGC-CONN] 临时连接诊断：记录 Forge 登录握手包汇总顺序，排障后移除。
 */
@Mixin(value = NetworkRegistry.class, remap = false)
public class NetworkRegistryMixin {

    @Inject(method = "gatherLoginPayloads", at = @At("RETURN"))
    private static void cgc$diagGatherLoginPayloads(NetworkDirection direction, boolean isLocal, CallbackInfoReturnable<List<NetworkRegistry.LoginPayload>> cir) {
        try {
            List<NetworkRegistry.LoginPayload> payloads = cir.getReturnValue();
            StringBuilder sb = new StringBuilder();
            sb.append("direction=").append(direction).append(" isLocal=").append(isLocal)
                    .append(" count=").append(payloads == null ? -1 : payloads.size()).append(" order=[");
            if (payloads != null) {
                int limit = Math.min(payloads.size(), 64);
                for (int i = 0; i < limit; i++) {
                    if (i > 0) sb.append(", ");
                    NetworkRegistry.LoginPayload p = payloads.get(i);
                    sb.append(i).append(":{channel=").append(p == null ? "null" : p.getChannelName())
                            .append(", context=").append(p == null ? "null" : p.getMessageContext())
                            .append(", needsResponse=").append(p != null && p.needsResponse())
                            .append(", bytes=").append(p == null || p.getData() == null ? "null" : p.getData().readableBytes())
                            .append('}');
                }
                if (payloads.size() > limit) sb.append(", ... ").append(payloads.size() - limit).append(" more");
            }
            sb.append(']');
            ConnectionDiag.info(null, "LOGIN_PAYLOAD_GATHER", sb.toString());
        } catch (Throwable t) {
            ConnectionDiag.error(null, "LOGIN_PAYLOAD_GATHER_DIAG_ERROR", t);
        }
    }
}
