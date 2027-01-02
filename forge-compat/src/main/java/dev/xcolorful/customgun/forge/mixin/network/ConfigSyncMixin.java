package dev.xcolorful.customgun.forge.mixin.network;

import dev.xcolorful.customgun.core.network.ConnectionDiag;
import net.minecraft.network.Connection;
import net.minecraftforge.network.ConfigSync;
import net.minecraftforge.network.HandshakeMessages;
import net.minecraftforge.network.NetworkEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Supplier;

/**
 * [CGC-CONN] 临时连接诊断：记录登录阶段 Forge 服务端配置同步（客户端网络线程上执行），排障后移除。
 */
@Mixin(value = ConfigSync.class, remap = false)
public class ConfigSyncMixin {

    @Inject(method = "receiveSyncedConfig", at = @At("HEAD"))
    private void cgc$diagReceiveSyncedConfigHead(HandshakeMessages.S2CConfigData data, Supplier<NetworkEvent.Context> contextSupplier, CallbackInfo ci) {
        try {
            Connection connection = cgc$connection(contextSupplier);
            ConnectionDiag.mark(connection, "CLIENT_CONFIG_SYNC_RECEIVE_START",
                    "file=" + data.getFileName() + " bytes=" + (data.getBytes() == null ? -1 : data.getBytes().length));
        } catch (Throwable t) {
            ConnectionDiag.error(null, "CONFIG_SYNC_DIAG_ERROR", t);
        }
    }

    @Inject(method = "receiveSyncedConfig", at = @At("RETURN"))
    private void cgc$diagReceiveSyncedConfigReturn(HandshakeMessages.S2CConfigData data, Supplier<NetworkEvent.Context> contextSupplier, CallbackInfo ci) {
        try {
            Connection connection = cgc$connection(contextSupplier);
            ConnectionDiag.info(connection, "CLIENT_CONFIG_SYNC_RECEIVE_RETURN", "file=" + data.getFileName());
            ConnectionDiag.clearStage(connection);
        } catch (Throwable t) {
            ConnectionDiag.error(null, "CONFIG_SYNC_DIAG_ERROR", t);
        }
    }

    private static Connection cgc$connection(Supplier<NetworkEvent.Context> contextSupplier) {
        try {
            NetworkEvent.Context context = contextSupplier == null ? null : contextSupplier.get();
            return context == null ? null : context.getNetworkManager();
        } catch (Throwable t) {
            return null;
        }
    }
}
