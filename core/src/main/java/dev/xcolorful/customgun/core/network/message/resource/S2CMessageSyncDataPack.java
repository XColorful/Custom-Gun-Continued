package dev.xcolorful.customgun.core.network.message.resource;

import dev.xcolorful.customgun.CustomGun;
import dev.xcolorful.customgun.client.network.message.resource._S2CMessageSyncDataPack;
import dev.xcolorful.customgun.core.api.network.MessageDirection;
import dev.xcolorful.customgun.core.api.network.message.IMessage;
import dev.xcolorful.customgun.core.network.ConnectionDiag;
import dev.xcolorful.customgun.core.resource.network.SyncDataType;
import dev.xcolorful.customgun.core.util.NetworkUtils;
import net.minecraft.network.Connection;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import java.util.Map;
import java.util.function.Consumer;

public record S2CMessageSyncDataPack(Map<SyncDataType, Map<ResourceLocation, String>> cache)
        implements IMessage<S2CMessageSyncDataPack> {

    @Override
    public void encode(FriendlyByteBuf buffer) {
        var message = this;
        int before = buffer.readableBytes();
        ConnectionDiag.info(null, "SYNC_DATAPACK_ENCODE_START", describeCache(message.cache()));
        NetworkUtils.writeEnumMap(buffer, message.cache(), NetworkUtils::writeResourceLocationMap);
        ConnectionDiag.info(null, "SYNC_DATAPACK_ENCODE_DONE", "writtenBytes=" + (buffer.readableBytes() - before));
    }

    public static S2CMessageSyncDataPack decode(FriendlyByteBuf buffer) {
        long t0 = System.nanoTime();
        var map = NetworkUtils.readEnumMap(buffer, SyncDataType.class, NetworkUtils::readResourceLocationMap);
        ConnectionDiag.info(null, "SYNC_DATAPACK_DECODE_DONE", "elapsed_ms=" + (System.nanoTime() - t0) / 1_000_000L + " " + describeCache(map));
        return new S2CMessageSyncDataPack(map);
    }

    private static String describeCache(Map<SyncDataType, Map<ResourceLocation, String>> cache) {
        int types = cache.size();
        int entries = 0;
        long chars = 0;
        for (Map<ResourceLocation, String> value : cache.values()) {
            entries += value.size();
            for (String json : value.values()) {
                if (json != null) chars += json.length();
            }
        }
        return "types=" + types + " entries=" + entries + " chars=" + chars;
    }

    @Override
    public void handle(Consumer<Runnable> handler, NetworkContext context) {
        var message = this;
        if (context.direction() == MessageDirection.SERVER_TO_CLIENT) {
            Connection connection = context.connection();
            boolean remoteConnection = connection != null && !connection.isMemoryConnection();
            ConnectionDiag.mark(connection, "CLIENT_SYNC_DATAPACK_RECEIVED",
                    describeCache(message.cache()) + " remoteConnection=" + remoteConnection + " direction=" + context.direction());
            CustomGun.LOGGER.debug("ServerMessageSyncGunPack: Received sync pack message from server");
            // 客户端侧可以异步解析Pojo，把enqueue的handler传过去
            _S2CMessageSyncDataPack.doSync(message, handler, remoteConnection, connection);
        }
    }
}