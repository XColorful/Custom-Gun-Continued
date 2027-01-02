package dev.xcolorful.customgun.forgeclient.mixin.network;

import dev.xcolorful.customgun.core.network.ConnectionDiag;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.network.Connection;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * [CGC-CONN] 临时连接诊断，排障后移除。
 */
@Mixin(ReceivingLevelScreen.class)
public class ReceivingLevelScreenMixin {

    @Shadow
    private boolean loadingPacketsReceived;
    @Shadow
    private long createdAt;

    @Unique
    private long cgc$diagOpenStart;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void cgc$diagInit(CallbackInfo ci) {
        this.cgc$diagOpenStart = ConnectionDiag.mark(cgc$clientConnection(), "CLIENT_RECEIVING_LEVEL_SCREEN_OPEN", null);
    }

    @Inject(method = "loadingPacketsReceived", at = @At("HEAD"))
    private void cgc$diagLoadingPacketsReceived(CallbackInfo ci) {
        ConnectionDiag.info(cgc$clientConnection(), "CLIENT_RECEIVING_LEVEL_LOADING_PACKETS_RECEIVED", null);
    }

    @Inject(method = "onClose", at = @At("HEAD"))
    private void cgc$diagOnClose(CallbackInfo ci) {
        Connection connection = cgc$clientConnection();
        long elapsedMs = System.currentTimeMillis() - this.createdAt;
        ConnectionDiag.finish(connection, "CLIENT_RECEIVING_LEVEL_SCREEN_OPEN", this.cgc$diagOpenStart,
                "closedAfter_ms=" + elapsedMs + " loadingPacketsReceived=" + this.loadingPacketsReceived
                        + " (>=30000ms 表示 30s 超时关闭)");
    }

    @Unique
    private static Connection cgc$clientConnection() {
        try {
            var listener = Minecraft.getInstance().getConnection();
            return listener == null ? null : listener.getConnection();
        } catch (Throwable t) {
            return null;
        }
    }
}
