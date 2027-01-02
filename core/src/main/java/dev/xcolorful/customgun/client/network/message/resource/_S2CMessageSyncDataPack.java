package dev.xcolorful.customgun.client.network.message.resource;

import dev.xcolorful.customgun.CustomGun;
import dev.xcolorful.customgun.client.resource._AssetsInstanceManager;
import dev.xcolorful.customgun.client.resource.network.SyncDataCache;
import dev.xcolorful.customgun.core.network.ConnectionDiag;
import dev.xcolorful.customgun.core.network.message.resource.S2CMessageSyncDataPack;
import dev.xcolorful.customgun.core.resource._AllDataManager;
import net.minecraft.network.Connection;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

@ApiStatus.Internal
public class _S2CMessageSyncDataPack {
    private static final AtomicLong TICKET_COUNTER = new AtomicLong(0);
    private static volatile long lastActiveTicket = -1;
    private static volatile long lastCompletedTicket = -1;

    public static void doSync(S2CMessageSyncDataPack message, Consumer<Runnable> handler, boolean remoteConnection, @Nullable Connection connection) {
        if (remoteConnection) {
            ConnectionDiag.info(connection, "CLIENT_SYNC_DATAPACK_CLEAR_SERVER_INSTANCE", null);
            _AllDataManager.clearInstance();
        }

        final long currentTicket = TICKET_COUNTER.incrementAndGet();
        lastActiveTicket = currentTicket;
        ConnectionDiag.info(connection, "CLIENT_SYNC_DATAPACK_SCHEDULE", "ticket=" + currentTicket + " lastCompleted=" + lastCompletedTicket + " remoteConnection=" + remoteConnection);
        // 扔到后台线程池去解析
        CompletableFuture.supplyAsync(() -> {
            long parseStart = ConnectionDiag.mark(connection, "CLIENT_SYNC_DATAPACK_ASYNC_PARSE", "ticket=" + currentTicket + " thread=" + Thread.currentThread().getName());
            if (currentTicket < lastActiveTicket) {
                ConnectionDiag.finish(connection, "CLIENT_SYNC_DATAPACK_ASYNC_PARSE", parseStart, "ticket=" + currentTicket + " result=discarded-newer-ticket");
                return null; // 有新包送达，老包直接提前放弃
            }

            // 纯Pojo解析可以放网络线程异步处理
            long t0 = System.nanoTime();
            var parsed = SyncDataCache.INSTANCE.rebuildFromNetworkAsync(message.cache());
            long t1 = System.nanoTime();
            CustomGun.LOGGER.debug("ServerMessageSyncGunPack: rebuildFromNetworkAsync: {} ms", (t1 - t0) / 1_000_000.0);
            ConnectionDiag.finish(connection, "CLIENT_SYNC_DATAPACK_ASYNC_PARSE", parseStart, "ticket=" + currentTicket + " parsedTypes=" + parsed.size() + " parse_ms=" + (t1 - t0) / 1_000_000L);
            return parsed;
        }, ForkJoinPool.commonPool()).thenAcceptAsync((parsedResult) -> {
            // 此时已由handler::accept切回主线程排队队列中

            if (parsedResult == null
                    || currentTicket < lastActiveTicket
                    || currentTicket <= lastCompletedTicket) {
                ConnectionDiag.info(connection, "CLIENT_SYNC_DATAPACK_APPLY_SKIPPED",
                        "ticket=" + currentTicket + " lastActive=" + lastActiveTicket + " lastCompleted=" + lastCompletedTicket + " parsedNull=" + (parsedResult == null));
                return; // 过时校验不通过，拒绝合流与刷新
            }

            long applyStart = ConnectionDiag.mark(connection, "CLIENT_SYNC_DATAPACK_APPLY_MAIN_THREAD", "ticket=" + currentTicket + " thread=" + Thread.currentThread().getName());
            // 在主线程完成全套字段引用的替换
            long t2 = System.nanoTime();
            SyncDataCache.INSTANCE.setParseResult(parsedResult);
            long t3 = System.nanoTime();
            CustomGun.LOGGER.debug("ServerMessageSyncGunPack: setParseResult: {} ms", (t3 - t2) / 1_000_000.0);

            // 通知客户端重新构建PojoInstance (主线程)
            lastCompletedTicket = currentTicket;
            long t4 = System.nanoTime();
            ConnectionDiag.info(connection, "CLIENT_SYNC_DATAPACK_RELOAD_ASSETS_START", "ticket=" + currentTicket);
            _AssetsInstanceManager.reload();
            long t5 = System.nanoTime();
            CustomGun.LOGGER.debug("ServerMessageSyncGunPack: reload AssetsInstanceManager: {} ms", (t5 - t4) / 1_000_000.0);
            ConnectionDiag.finish(connection, "CLIENT_SYNC_DATAPACK_APPLY_MAIN_THREAD", applyStart,
                    "ticket=" + currentTicket + " setParseResult_ms=" + (t3 - t2) / 1_000_000L + " reloadAssets_ms=" + (t5 - t4) / 1_000_000L);
        }, handler::accept).whenComplete((ignored, throwable) -> {
            if (throwable != null) {
                ConnectionDiag.error(connection, "CLIENT_SYNC_DATAPACK_ASYNC_EXCEPTION", throwable);
            }
            ConnectionDiag.info(connection, "CLIENT_SYNC_DATAPACK_CHAIN_COMPLETE", "ticket=" + currentTicket + " throwable=" + throwable);
        });
    }
}
