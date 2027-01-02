package dev.xcolorful.customgun.forgeclient.mixin.network;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.xcolorful.customgun.core.network.ConnectionDiag;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.game.ClientboundDisconnectPacket;
import net.minecraft.network.protocol.game.ClientboundLoginPacket;
import net.minecraft.network.protocol.game.ClientboundSetDefaultSpawnPositionPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateRecipesPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateTagsPacket;
import net.minecraftforge.network.ICustomPacket;
import net.minecraftforge.network.NetworkHooks;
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
@Mixin(ClientPacketListener.class)
public class ClientPacketListenerMixin {

    @Shadow
    private Connection connection;
    @Shadow
    private Minecraft minecraft;

    @Unique
    private long cgc$diagLoginStart;
    @Unique
    private long cgc$diagRecipesStart;
    @Unique
    private long cgc$diagTagsStart;

    @Inject(method = "handleLogin", at = @At("HEAD"))
    private void cgc$diagHandleLoginHead(ClientboundLoginPacket packet, CallbackInfo ci) {
        this.cgc$diagLoginStart = ConnectionDiag.mark(this.connection, "CLIENT_PLAY_HANDLE_LOGIN_START",
                "dimension=" + packet.dimension() + " playerId=" + packet.playerId()
                        + " thread=" + Thread.currentThread().getName()
                        + " screen=" + (this.minecraft.screen == null ? "null" : this.minecraft.screen.getClass().getSimpleName()));
    }

    @Inject(method = "handleLogin", at = @At("RETURN"))
    private void cgc$diagHandleLoginReturn(ClientboundLoginPacket packet, CallbackInfo ci) {
        ConnectionDiag.finish(this.connection, "CLIENT_PLAY_HANDLE_LOGIN_START", this.cgc$diagLoginStart,
                "screen=" + (this.minecraft.screen == null ? "null" : this.minecraft.screen.getClass().getSimpleName())
                        + " level=" + (this.minecraft.level == null ? "null" : "set")
                        + " player=" + (this.minecraft.player == null ? "null" : "set"));
    }

    @Inject(method = "handleSetSpawn", at = @At("HEAD"))
    private void cgc$diagHandleSetSpawn(ClientboundSetDefaultSpawnPositionPacket packet, CallbackInfo ci) {
        ConnectionDiag.info(this.connection, "CLIENT_PLAY_SET_SPAWN_RECEIVED", "pos=" + packet.getPos());
    }

    @Inject(method = "handleUpdateRecipes", at = @At("HEAD"))
    private void cgc$diagHandleUpdateRecipesHead(ClientboundUpdateRecipesPacket packet, CallbackInfo ci) {
        this.cgc$diagRecipesStart = ConnectionDiag.mark(this.connection, "CLIENT_PLAY_UPDATE_RECIPES_START", null);
    }

    @Inject(method = "handleUpdateRecipes", at = @At("RETURN"))
    private void cgc$diagHandleUpdateRecipesReturn(ClientboundUpdateRecipesPacket packet, CallbackInfo ci) {
        ConnectionDiag.finish(this.connection, "CLIENT_PLAY_UPDATE_RECIPES_START", this.cgc$diagRecipesStart, null);
    }

    @Inject(method = "handleUpdateTags", at = @At("HEAD"))
    private void cgc$diagHandleUpdateTagsHead(ClientboundUpdateTagsPacket packet, CallbackInfo ci) {
        this.cgc$diagTagsStart = ConnectionDiag.mark(this.connection, "CLIENT_PLAY_UPDATE_TAGS_START", null);
    }

    @Inject(method = "handleUpdateTags", at = @At("RETURN"))
    private void cgc$diagHandleUpdateTagsReturn(ClientboundUpdateTagsPacket packet, CallbackInfo ci) {
        ConnectionDiag.finish(this.connection, "CLIENT_PLAY_UPDATE_TAGS_START", this.cgc$diagTagsStart, null);
    }

    @Inject(method = "handleCustomPayload", at = @At("HEAD"))
    private void cgc$diagHandleCustomPayloadHead(ClientboundCustomPayloadPacket packet, CallbackInfo ci) {
        if (ConnectionDiag.isYoung(this.connection, 60_000L)) {
            ConnectionDiag.info(this.connection, "CLIENT_PLAY_CUSTOM_PAYLOAD_RECEIVED",
                    "channel=" + packet.getIdentifier()
                            + " payloadBytes=" + (packet.getData() == null ? "null" : packet.getData().readableBytes()));
        }
    }

    @WrapOperation(method = "handleCustomPayload",
            at = @At(value = "INVOKE", target = "Lnet/minecraftforge/network/NetworkHooks;onCustomPayload(Lnet/minecraftforge/network/ICustomPacket;Lnet/minecraft/network/Connection;)Z"))
    private boolean cgc$diagHandleCustomPayloadResult(ICustomPacket<?> packet, Connection connection, Operation<Boolean> original) {
        boolean handled = original.call(packet, connection);
        if (ConnectionDiag.isYoung(connection, 60_000L)) {
            ConnectionDiag.info(connection, "CLIENT_PLAY_CUSTOM_PAYLOAD_RESULT",
                    "channel=" + (packet instanceof ClientboundCustomPayloadPacket p ? p.getIdentifier() : "?")
                            + " handledByForge=" + handled);
        }
        return handled;
    }

    @Inject(method = "handleDisconnect", at = @At("HEAD"))
    private void cgc$diagHandleDisconnect(ClientboundDisconnectPacket packet, CallbackInfo ci) {
        ConnectionDiag.info(this.connection, "CLIENT_PLAY_DISCONNECT_PACKET",
                "reason=" + (packet.getReason() == null ? "null" : packet.getReason().getString()));
    }

    @Inject(method = "onDisconnect", at = @At("HEAD"))
    private void cgc$diagOnDisconnect(Component reason, CallbackInfo ci) {
        ConnectionDiag.info(this.connection, "CLIENT_PLAY_ON_DISCONNECT",
                "reason=" + (reason == null ? "null" : reason.getString()));
    }
}
