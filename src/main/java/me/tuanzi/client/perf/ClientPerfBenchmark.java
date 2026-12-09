package me.tuanzi.client.perf;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import me.tuanzi.util.ModLog;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.util.Arrays;
import java.util.Locale;

/**
 * 零侵入被动帧率采样器：
 * 仅在主动触发基准测试时按纳秒级记录每帧真实间隔，并在静置结束后输出 Avg FPS、1% Low、0.1% Low 与 P50/P95/P99 耗时。
 */
@Environment(EnvType.CLIENT)
public final class ClientPerfBenchmark {

    public enum Phase {
        IDLE,
        SETTLING,
        SAMPLING
    }

    public record Stats(
            String label,
            int frames,
            double totalSec,
            double avgFps,
            double onePercentLowFps,
            double pointOnePercentLowFps,
            double avgMs,
            double p50Ms,
            double p95Ms,
            double p99Ms,
            double maxMs
    ) {
        public String formatLogLine() {
            return String.format(
                    Locale.ROOT,
                    "[PerfBench] RESULT label=%s frames=%d totalSec=%.2f avgFps=%.2f onePercentLow=%.2f pointOnePercentLow=%.2f avgMs=%.3f p50Ms=%.3f p95Ms=%.3f p99Ms=%.3f maxMs=%.3f",
                    label, frames, totalSec, avgFps, onePercentLowFps, pointOnePercentLowFps,
                    avgMs, p50Ms, p95Ms, p99Ms, maxMs
            );
        }
    }

    private static final int INITIAL_CAP = 4096;
    private static volatile boolean active = false;
    private static Phase phase = Phase.IDLE;
    private static String currentLabel = "";
    private static long settleDurationNs = 0L;
    private static long sampleDurationNs = 0L;
    private static long phaseStartNs = 0L;
    private static long lastFrameNs = 0L;
    private static long[] frameNanos = new long[INITIAL_CAP];
    private static int frameCount = 0;
    private static volatile Stats lastResult = null;

    private ClientPerfBenchmark() {
    }

    public static void registerCommands() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(ClientCommands.literal("tuanzi_bench")
                        .then(ClientCommands.literal("start")
                                .then(ClientCommands.argument("label", StringArgumentType.word())
                                        .executes(ctx -> startCommand(
                                                ctx.getSource(),
                                                StringArgumentType.getString(ctx, "label"),
                                                30,
                                                20
                                        ))
                                        .then(ClientCommands.argument("settleSec", IntegerArgumentType.integer(0, 600))
                                                .executes(ctx -> startCommand(
                                                        ctx.getSource(),
                                                        StringArgumentType.getString(ctx, "label"),
                                                        IntegerArgumentType.getInteger(ctx, "settleSec"),
                                                        20
                                                ))
                                                .then(ClientCommands.argument("sampleSec", IntegerArgumentType.integer(1, 600))
                                                        .executes(ctx -> startCommand(
                                                                ctx.getSource(),
                                                                StringArgumentType.getString(ctx, "label"),
                                                                IntegerArgumentType.getInteger(ctx, "settleSec"),
                                                                IntegerArgumentType.getInteger(ctx, "sampleSec")
                                                        ))))))
                        .then(ClientCommands.literal("status")
                                .executes(ctx -> {
                                    ctx.getSource().sendFeedback(Component.literal(getStatusSummary()));
                                    return 1;
                                }))
                        .then(ClientCommands.literal("stop")
                                .executes(ctx -> {
                                    stop();
                                    ctx.getSource().sendFeedback(Component.literal("[PerfBench] Stopped."));
                                    return 1;
                                }))));
    }

    private static int startCommand(
            net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource source,
            String label,
            int settleSec,
            int sampleSec
    ) {
        start(label, settleSec, sampleSec);
        source.sendFeedback(Component.literal(String.format(
                Locale.ROOT,
                "[PerfBench] Started label=%s (settle=%ds, sample=%ds)",
                label, settleSec, sampleSec
        )));
        return 1;
    }

    public static synchronized void start(String label, int settleSec, int sampleSec) {
        long now = System.nanoTime();
        currentLabel = label != null && !label.isBlank() ? label : "bench";
        settleDurationNs = Math.max(0L, settleSec) * 1_000_000_000L;
        sampleDurationNs = Math.max(1L, sampleSec) * 1_000_000_000L;
        phaseStartNs = now;
        lastFrameNs = now;
        frameCount = 0;
        phase = settleDurationNs > 0L ? Phase.SETTLING : Phase.SAMPLING;
        active = true;
        ModLog.info(String.format(
                Locale.ROOT,
                "[PerfBench] START label=%s settleSec=%d sampleSec=%d",
                currentLabel, settleSec, sampleSec
        ));
    }

    public static synchronized void stop() {
        active = false;
        phase = Phase.IDLE;
        frameCount = 0;
    }

    public static String getStatusSummary() {
        if (!active) {
            Stats last = lastResult;
            return last != null ? last.formatLogLine() : "[PerfBench] IDLE (no result yet)";
        }
        long elapsedSec = (System.nanoTime() - phaseStartNs) / 1_000_000_000L;
        return String.format(
                Locale.ROOT,
                "[PerfBench] label=%s phase=%s elapsedSec=%d frames=%d",
                currentLabel, phase, elapsedSec, frameCount
        );
    }

    public static void onFrameEnd() {
        if (!active) {
            return;
        }
        Stats completed = stepFrame(System.nanoTime());
        if (completed != null) {
            String line = completed.formatLogLine();
            ModLog.info(line);
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null) {
                mc.player.sendSystemMessage(Component.literal(line));
            }
        }
    }

    private static synchronized Stats stepFrame(long now) {
        if (!active) {
            return null;
        }
        if (phase == Phase.SETTLING) {
            if (now - phaseStartNs >= settleDurationNs) {
                phase = Phase.SAMPLING;
                phaseStartNs = now;
                lastFrameNs = now;
                frameCount = 0;
                ModLog.info("[PerfBench] SAMPLING_BEGIN label=" + currentLabel);
            }
            return null;
        }
        if (phase == Phase.SAMPLING) {
            long dt = now - lastFrameNs;
            lastFrameNs = now;
            if (dt > 0L) {
                if (frameCount >= frameNanos.length) {
                    frameNanos = Arrays.copyOf(frameNanos, frameNanos.length * 2);
                }
                frameNanos[frameCount++] = dt;
            }
            if (now - phaseStartNs >= sampleDurationNs && frameCount > 0) {
                Stats stats = computeStats(currentLabel, frameNanos, frameCount);
                lastResult = stats;
                active = false;
                phase = Phase.IDLE;
                return stats;
            }
        }
        return null;
    }

    public static Stats computeStats(String label, long[] samples, int count) {
        if (count <= 0) {
            return new Stats(label, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0);
        }
        long[] sorted = Arrays.copyOf(samples, count);
        long totalNs = 0L;
        for (int i = 0; i < count; i++) {
            totalNs += sorted[i];
        }
        Arrays.sort(sorted);

        double totalSec = totalNs / 1_000_000_000.0;
        double avgFps = totalSec > 0.0 ? count / totalSec : 0.0;
        double avgMs = (totalNs / (double) count) / 1_000_000.0;

        int onePctCount = Math.max(1, count / 100);
        long onePctSum = 0L;
        for (int i = count - onePctCount; i < count; i++) {
            onePctSum += sorted[i];
        }
        double onePctLowFps = onePctSum > 0L ? (onePctCount * 1_000_000_000.0) / onePctSum : 0.0;

        int pointOnePctCount = Math.max(1, count / 1000);
        long pointOnePctSum = 0L;
        for (int i = count - pointOnePctCount; i < count; i++) {
            pointOnePctSum += sorted[i];
        }
        double pointOnePctLowFps = pointOnePctSum > 0L ? (pointOnePctCount * 1_000_000_000.0) / pointOnePctSum : 0.0;

        double p50Ms = sorted[(int) Math.min(count - 1, Math.floor(count * 0.50))] / 1_000_000.0;
        double p95Ms = sorted[(int) Math.min(count - 1, Math.floor(count * 0.95))] / 1_000_000.0;
        double p99Ms = sorted[(int) Math.min(count - 1, Math.floor(count * 0.99))] / 1_000_000.0;
        double maxMs = sorted[count - 1] / 1_000_000.0;

        return new Stats(label, count, totalSec, avgFps, onePctLowFps, pointOnePctLowFps, avgMs, p50Ms, p95Ms, p99Ms, maxMs);
    }
}
