package dev.xcolorful.customgun.forge.mixin.network;

import dev.xcolorful.customgun.core.network.ConnectionDiag;
import net.minecraft.network.Connection;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * [CGC-CONN] 临时连接诊断，排障后移除。
 */
@Mixin(PlayerList.class)
public class PlayerListMixin {

    @Unique
    private long cgc$diagPlaceStart;

    @Inject(method = "placeNewPlayer", at = @At("HEAD"))
    private void cgc$diagPlaceNewPlayerHead(Connection connection, ServerPlayer player, CallbackInfo ci) {
        ConnectionDiag.attach(connection, player.getGameProfile().getName());
        this.cgc$diagPlaceStart = ConnectionDiag.mark(connection, "SERVER_PLACE_NEW_PLAYER_START",
                "player=" + player.getName().getString() + " uuid=" + player.getUUID());
    }

    @Inject(method = "placeNewPlayer", at = @At("RETURN"))
    private void cgc$diagPlaceNewPlayerReturn(Connection connection, ServerPlayer player, CallbackInfo ci) {
        ConnectionDiag.finish(connection, "SERVER_PLACE_NEW_PLAYER_START", this.cgc$diagPlaceStart,
                "player=" + player.getName().getString());
    }

    @Inject(method = "remove", at = @At("HEAD"))
    private void cgc$diagRemove(ServerPlayer player, CallbackInfo ci) {
        Connection connection = player.connection != null ? player.connection.connection : null;
        ConnectionDiag.info(connection, "SERVER_PLAYER_LIST_REMOVE", "player=" + player.getName().getString());
    }
}
