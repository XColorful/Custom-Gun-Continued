package dev.xcolorful.customgun.core.network;

import dev.xcolorful.customgun.CustomGun;
import net.minecraft.network.Connection;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * [CGC-CONN] 临时连接诊断工具，用于定位“首次连接卡住、第二次正常”的遗留问题；问题定位后连同相关日志/混入一并移除。
 * <p>
 * 所有日志均带 {@code [CGC-CONN]} 前缀，可直接 grep。每个连接会记录当前所处阶段，
 * 看门狗线程在阶段超过 {@link #WATCHDOG_STUCK_MS} 无进展时打印相关线程堆栈。
 */
public final class ConnectionDiag {
    public static final String PREFIX = "[CGC-CONN]";
    private static final long WATCHDOG_PERIOD_MS = 5_000L;
    private static final long WATCHDOG_STUCK_MS = 15_000L;

    private static final Map<Connection, State> STATES = new IdentityHashMap<>();
    private static int nextId = 0;

    static {
        Thread watchdog = new Thread(ConnectionDiag::watchdogLoop, "CGC-ConnDiag-Watchdog");
        watchdog.setDaemon(true);
        watchdog.start();
    }

    private static final class State {
        final int id;
        final Connection conn;
        final long firstNanos = System.nanoTime();
        long lastLogNanos = firstNanos;
        String label = "";
        String stage;
        long stageStartNanos;
        Thread stageThread;
        int stageSeq;
        int warnedSeq = -1;

        State(int id, Connection conn) {
            this.id = id;
            this.conn = conn;
        }
    }

    private ConnectionDiag() {}

    /**
     * 进入一个阶段：记录为当前活跃阶段并输出 ENTER 日志，返回值用于后续 {@link #finish}。
     */
    public static long mark(@Nullable Connection conn, String stage, String detail) {
        long start = System.nanoTime();
        State state = state(conn);
        if (state != null) {
            synchronized (state) {
                state.stage = stage;
                state.stageStartNanos = start;
                state.stageThread = Thread.currentThread();
                state.stageSeq++;
                state.warnedSeq = -1;
            }
        }
        emit(conn, state, "ENTER", stage, detail, null);
        return start;
    }

    /**
     * 只输出一条日志，不改变“当前活跃阶段”与看门狗计时。
     */
    public static void info(@Nullable Connection conn, String stage, String detail) {
        emit(conn, state(conn), "INFO", stage, detail, null);
    }

    /**
     * 结束 {@link #mark} 开启的阶段，输出耗时并清除活跃阶段。
     */
    public static void finish(@Nullable Connection conn, String stage, long startNanos, @Nullable String detail) {
        long elapsedMs = (System.nanoTime() - startNanos) / 1_000_000L;
        State state = state(conn);
        if (state != null) {
            synchronized (state) {
                if (stage.equals(state.stage)) {
                    state.stage = null;
                }
            }
        }
        emit(conn, state, "DONE", stage, "elapsed_ms=" + elapsedMs + (detail == null || detail.isEmpty() ? "" : " | " + detail), null);
    }

    public static void clearStage(@Nullable Connection conn) {
        State state = state(conn);
        if (state != null) {
            synchronized (state) {
                state.stage = null;
            }
        }
    }

    public static void attach(@Nullable Connection conn, String label) {
        if (conn == null || label == null) return;
        State state = state(conn);
        if (state != null) {
            synchronized (state) {
                state.label = label;
            }
        }
    }

    public static boolean isYoung(@Nullable Connection conn, long maxAgeMs) {
        if (conn == null) return false;
        State state = state(conn);
        if (state == null) return false;
        synchronized (state) {
            return (System.nanoTime() - state.firstNanos) / 1_000_000L <= maxAgeMs;
        }
    }

    public static void close(@Nullable Connection conn, String reason) {
        if (conn == null) return;
        State state;
        synchronized (STATES) {
            state = STATES.remove(conn);
        }
        if (state != null) {
            synchronized (state) {
                state.stage = null;
            }
            emit(conn, state, "CLOSE", "connection", reason, null);
        } else {
            emit(conn, null, "CLOSE", "connection", reason, null);
        }
    }

    public static void error(@Nullable Connection conn, String stage, Throwable throwable) {
        error(conn, stage, null, throwable);
    }

    public static void error(@Nullable Connection conn, String stage, @Nullable String detail, Throwable throwable) {
        State state = state(conn);
        String throwableText = throwable == null ? "null" : (throwable.getClass().getName() + ": " + throwable.getMessage());
        String fullDetail = detail == null || detail.isEmpty() ? throwableText : (detail + " | " + throwableText);
        emit(conn, state, "ERROR", stage, fullDetail, throwable);
    }

    /**
     * 供跨线程共享列表（如 Forge HandshakeHandler.sentMessages）安全输出快照，避免诊断代码自身抛异常。
     */
    public static String safeList(@Nullable List<?> list) {
        try {
            if (list == null) return "null";
            synchronized (list) {
                return new ArrayList<>(list).toString();
            }
        } catch (Throwable t) {
            try {
                return "[snapshot failed: " + t + ", size~" + (list == null ? -1 : list.size()) + "]";
            } catch (Throwable ignored) {
                return "[snapshot failed]";
            }
        }
    }

    private static State state(@Nullable Connection conn) {
        if (conn == null) return null;
        synchronized (STATES) {
            State state = STATES.get(conn);
            if (state == null) {
                state = new State(++nextId, conn);
                STATES.put(conn, state);
            }
            return state;
        }
    }

    private static void emit(@Nullable Connection conn, @Nullable State state, String kind, String stage, @Nullable String detail, @Nullable Throwable throwable) {
        try {
            long now = System.nanoTime();
            StringBuilder sb = new StringBuilder(192);
            sb.append(PREFIX).append(' ').append(kind).append(" stage=").append(stage);
            if (state != null) {
                sb.append(" conn=#").append(state.id);
            } else if (conn != null) {
                sb.append(" conn=@").append(Integer.toHexString(System.identityHashCode(conn)));
            } else {
                sb.append(" conn=none");
            }
            if (conn != null) {
                sb.append(" remote=").append(safeRemote(conn));
            }
            if (state != null) {
                synchronized (state) {
                    if (!state.label.isEmpty()) {
                        sb.append(" player=").append(state.label);
                    }
                    sb.append(" thread=").append(Thread.currentThread().getName());
                    sb.append(" t=").append(System.currentTimeMillis());
                    sb.append(" age_ms=").append((now - state.firstNanos) / 1_000_000L);
                    sb.append(" since_ms=").append((now - state.lastLogNanos) / 1_000_000L);
                    state.lastLogNanos = now;
                }
            } else {
                sb.append(" thread=").append(Thread.currentThread().getName());
                sb.append(" t=").append(System.currentTimeMillis());
            }
            if (detail != null && !detail.isEmpty()) {
                sb.append(" | ").append(detail);
            }
            if (throwable != null || "ERROR".equals(kind) || "WATCHDOG".equals(kind)) {
                CustomGun.LOGGER.warn(sb.toString(), throwable);
            } else {
                CustomGun.LOGGER.info(sb.toString());
            }
        } catch (Throwable ignored) {
        }
    }

    private static String safeRemote(Connection conn) {
        try {
            return String.valueOf(conn.getRemoteAddress());
        } catch (Throwable t) {
            return "?";
        }
    }

    private static void watchdogLoop() {
        while (true) {
            try {
                Thread.sleep(WATCHDOG_PERIOD_MS);
            } catch (InterruptedException e) {
                return;
            }
            try {
                List<State> snapshot;
                synchronized (STATES) {
                    snapshot = new ArrayList<>(STATES.values());
                }
                if (snapshot.isEmpty()) continue;
                long now = System.nanoTime();
                for (State state : snapshot) {
                    String stage;
                    long stageStart;
                    Thread stageThread;
                    int stageSeq;
                    int warnedSeq;
                    synchronized (state) {
                        stage = state.stage;
                        stageStart = state.stageStartNanos;
                        stageThread = state.stageThread;
                        stageSeq = state.stageSeq;
                        warnedSeq = state.warnedSeq;
                    }
                    if (stage == null || warnedSeq == stageSeq) continue;
                    long stuckMs = (now - stageStart) / 1_000_000L;
                    if (stuckMs < WATCHDOG_STUCK_MS) continue;
                    if (!state.conn.isConnected()) continue; // 连接已关闭，不再误报卡住
                    synchronized (state) {
                        if (state.warnedSeq == state.stageSeq) continue;
                        state.warnedSeq = state.stageSeq;
                    }
                    StringBuilder sb = new StringBuilder(2048);
                    sb.append(PREFIX).append(" WATCHDOG stage=").append(stage)
                            .append(" conn=#").append(state.id)
                            .append(" remote=").append(safeRemote(state.conn))
                            .append(" stuck_ms=").append(stuckMs)
                            .append(" thread=").append(stageThread == null ? "null" : stageThread.getName());
                    appendThreadDump(sb, "stage_thread", stageThread);
                    appendGameThreadDump(sb, stageThread);
                    CustomGun.LOGGER.warn(sb.toString());
                }
            } catch (Throwable ignored) {
            }
        }
    }

    private static void appendGameThreadDump(StringBuilder sb, @Nullable Thread exclude) {
        Map<Thread, StackTraceElement[]> all;
        try {
            all = Thread.getAllStackTraces();
        } catch (Throwable t) {
            return;
        }
        int nettyDumped = 0;
        for (Thread thread : all.keySet()) {
            if (thread == exclude || !thread.isAlive()) continue;
            String name = thread.getName();
            if ("Render thread".equals(name) || "Server thread".equals(name) || "main".equals(name)) {
                appendThreadDump(sb, name, thread);
            } else if (name.startsWith("Netty ") && nettyDumped < 6) {
                nettyDumped++;
                appendThreadDump(sb, "netty", thread);
            }
        }
    }

    private static void appendThreadDump(StringBuilder sb, String label, @Nullable Thread thread) {
        if (thread == null || !thread.isAlive()) return;
        sb.append("\n  [").append(label).append("] '").append(thread.getName()).append("' state=").append(thread.getState()).append(" daemon=").append(thread.isDaemon());
        StackTraceElement[] stack;
        try {
            stack = thread.getStackTrace();
        } catch (Throwable t) {
            sb.append("\n    <stack unavailable: ").append(t).append(">");
            return;
        }
        int limit = Math.min(stack.length, 60);
        for (int i = 0; i < limit; i++) {
            sb.append("\n    at ").append(stack[i]);
        }
        if (stack.length > limit) {
            sb.append("\n    ... ").append(stack.length - limit).append(" more");
        }
    }
}
