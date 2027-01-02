package dev.xcolorful.customgun.core.network.message.projectile;

import dev.xcolorful.customgun.client.network.message.projectile._S2CMessageProjectileKill;
import dev.xcolorful.customgun.core.api.network.MessageDirection;
import dev.xcolorful.customgun.core.api.network.message.IMessage;
import dev.xcolorful.customgun.core.util.NetworkUtils;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Consumer;

public record S2CMessageProjectileKill(int bulletId, int victimEntityId, int shooterId,
                                       ResourceLocation gunLocation, ResourceLocation gunDisplayLocation,// 细节：Identifier 放同一行
                                       float baseDamage, boolean isHeadshot, float headshotMultiplier)
        implements IMessage<S2CMessageProjectileKill> {

    @Override
    public void encode(FriendlyByteBuf buffer) {
        var message = this;
        buffer.writeInt(message.bulletId);
        buffer.writeInt(message.victimEntityId);
        buffer.writeInt(message.shooterId);
        NetworkUtils.writeResourceLocation(buffer, message.gunLocation);
        NetworkUtils.writeResourceLocation(buffer, message.gunDisplayLocation);
        buffer.writeFloat(message.baseDamage);
        buffer.writeBoolean(message.isHeadshot);
        buffer.writeFloat(message.headshotMultiplier);
    }

    public static S2CMessageProjectileKill decode(FriendlyByteBuf buffer) {
        int bulletId = buffer.readInt();
        int victimEntityId = buffer.readInt();
        int shooterId = buffer.readInt();
        var gunLocation = NetworkUtils.readResourceLocation(buffer);
        var gunDisplayLocation = NetworkUtils.readResourceLocation(buffer);
        float baseDamage = buffer.readFloat();
        boolean isHeadshot = buffer.readBoolean();
        float headshotMultiplier = buffer.readFloat();
        return new S2CMessageProjectileKill(bulletId, victimEntityId, shooterId, gunLocation, gunDisplayLocation, baseDamage, isHeadshot, headshotMultiplier);
    }

    @Override
    public void handle(Consumer<Runnable> handler, NetworkContext context) {
        var message = this;
        if (context.direction() == MessageDirection.SERVER_TO_CLIENT) {
            handler.accept(() -> _S2CMessageProjectileKill.onKill(message));
        }
    }

    // --------Deprecated--------

    @Deprecated(forRemoval = true) public boolean isHeadShot() {
        return isHeadshot;
    }
}