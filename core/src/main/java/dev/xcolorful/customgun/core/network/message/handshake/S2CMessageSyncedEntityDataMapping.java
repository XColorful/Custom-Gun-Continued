package dev.xcolorful.customgun.core.network.message.handshake;

import dev.xcolorful.customgun.CustomGun;
import dev.xcolorful.customgun.core.api.network.message.IMessage;
import dev.xcolorful.customgun.core.entity.sync.SyncedDataKey;
import dev.xcolorful.customgun.core.entity.sync.SyncedEntityData;
import dev.xcolorful.customgun.core.network.ConnectionDiag;
import dev.xcolorful.customgun.core.network.LoginIndexHolder;
import dev.xcolorful.customgun.core.util.NetworkUtils;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.apache.commons.lang3.tuple.Pair;
import org.slf4j.Marker;
import org.slf4j.MarkerFactory;

import java.util.*;
import java.util.concurrent.CountDownLatch;
import java.util.function.Consumer;

public class S2CMessageSyncedEntityDataMapping extends LoginIndexHolder implements IMessage<S2CMessageSyncedEntityDataMapping> {
    public static final Marker HANDSHAKE = MarkerFactory.getMarker(CustomGun.MOD_ID_SHORT + "_handshake");
    public final Map<ResourceLocation, List<Pair<ResourceLocation, Integer>>> keyMap;

    // ↓这会被隐式调用
    public S2CMessageSyncedEntityDataMapping() {
        this.keyMap = new HashMap<>();
    }

    public S2CMessageSyncedEntityDataMapping(Map<ResourceLocation, List<Pair<ResourceLocation, Integer>>> keyMap) {
        this.keyMap = keyMap;
    }

    @Override
    public void encode(FriendlyByteBuf buffer) {
        Set<SyncedDataKey<?, ?>> keys = SyncedEntityData.instance().getKeys();
        ConnectionDiag.info(null, "HANDSHAKE_S2C_ENCODE", "keys=" + keys.size() + " loginIndex=" + getLoginIndex());
        buffer.writeInt(keys.size());
        keys.forEach(key -> {
            int id = SyncedEntityData.instance().getInternalId(key);
            NetworkUtils.writeResourceLocation(buffer, key.classKey().id());
            NetworkUtils.writeResourceLocation(buffer, key.id());
            buffer.writeVarInt(id);
        });
    }

    public static S2CMessageSyncedEntityDataMapping decode(FriendlyByteBuf buffer) {
        int size = buffer.readInt();
        Map<ResourceLocation, List<Pair<ResourceLocation, Integer>>> keyMap = new HashMap<>();
        for (int i = 0; i < size; i++) {
            var classId = NetworkUtils.readResourceLocation(buffer);
            var keyId = NetworkUtils.readResourceLocation(buffer);
            int id = buffer.readVarInt();
            keyMap.computeIfAbsent(classId, c -> new ArrayList<>()).add(Pair.of(keyId, id));
        }
        return new S2CMessageSyncedEntityDataMapping(keyMap);
    }

    @Override
    public void handle(Consumer<Runnable> handler, NetworkContext context) {
        var message = this;
        var connection = context.connection();
        ConnectionDiag.mark(connection, "CLIENT_HANDSHAKE_S2C_HANDLE_START", "keyMapClasses=" + message.keyMap.size() + " loginIndex=" + getLoginIndex() + " thread=" + Thread.currentThread().getName());
        CustomGun.LOGGER.debug(HANDSHAKE, "Received synced key mappings from server");
        CountDownLatch block = new CountDownLatch(1);
        handler.accept(() -> {
            long taskStart = ConnectionDiag.mark(connection, "CLIENT_HANDSHAKE_S2C_MAIN_TASK", "thread=" + Thread.currentThread().getName());
            try {
                boolean mappingsOk = SyncedEntityData.instance().updateMappings(message);
                ConnectionDiag.info(connection, "CLIENT_HANDSHAKE_S2C_MAPPINGS_UPDATED", "ok=" + mappingsOk);
                if (!mappingsOk) {
                    ConnectionDiag.info(connection, "CLIENT_HANDSHAKE_S2C_DISCONNECT_UNKNOWN_KEYS", "reason=Received unknown synced data keys");
                    context.connection().disconnect(Component.literal("Connection closed - Received unknown synced data keys."));
                }
            } catch (Throwable t) {
                ConnectionDiag.error(connection, "CLIENT_HANDSHAKE_S2C_MAIN_TASK_EXCEPTION", t);
                if (t instanceof RuntimeException re) throw re;
                if (t instanceof Error err) throw err;
                throw new RuntimeException(t);
            } finally {
                block.countDown();
                ConnectionDiag.finish(connection, "CLIENT_HANDSHAKE_S2C_MAIN_TASK", taskStart, null);
            }
        });
        long awaitStart = System.nanoTime();
        try {
            block.await();
        } catch (InterruptedException e) {
            ConnectionDiag.error(connection, "CLIENT_HANDSHAKE_S2C_AWAIT_INTERRUPTED", e);
            CustomGun.LOGGER.error("Interrupted while waiting for synced key mappings from server", e);
        }
        ConnectionDiag.info(connection, "CLIENT_HANDSHAKE_S2C_MAIN_TASK_DONE", "awaited_ms=" + (System.nanoTime() - awaitStart) / 1_000_000L);
        context.setHandled();
        ConnectionDiag.info(connection, "CLIENT_HANDSHAKE_S2C_REPLY_SENT", "reply=C2SMessageAcknowledge");
        context.reply(new C2SMessageAcknowledge());
    }

    public Map<ResourceLocation, List<Pair<ResourceLocation, Integer>>> getKeyMap() {
        return this.keyMap;
    }
}