package com.jvengine.core.profiler;

import java.util.*;

public final class Profiler {

    private static final Profiler INSTANCE = new Profiler();
    private static final int HISTORY_SIZE = 120;

    private final Map<String, Long> startTimes = new HashMap<>();
    private final Map<String, Double> currentTimings = new LinkedHashMap<>();
    private final Map<String, double[]> history = new LinkedHashMap<>();
    private final Map<String, Integer> historyIndex = new HashMap<>();

    private long frameStartNanos;
    private double frameTimeMs;
    private final double[] frameTimeHistory = new double[HISTORY_SIZE];
    private int frameHistoryIdx;
    private int frameCount;
    private long fpsCounterStart;
    private int fpsFrameCount;
    private double fps;
    private boolean enabled = true;

    private int drawCalls;
    private int triangleCount;

    private Profiler() {
        fpsCounterStart = System.nanoTime();
    }

    public static Profiler get() { return INSTANCE; }

    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public boolean isEnabled() { return enabled; }

    public void beginFrame() {
        if (!enabled) return;
        frameStartNanos = System.nanoTime();
        drawCalls = 0;
        triangleCount = 0;
    }

    public void begin(String name) {
        if (!enabled) return;
        startTimes.put(name, System.nanoTime());
    }

    public void end(String name) {
        if (!enabled) return;
        Long start = startTimes.remove(name);
        if (start == null) return;
        double ms = (System.nanoTime() - start) / 1_000_000.0;
        currentTimings.put(name, ms);

        double[] hist = history.computeIfAbsent(name, k -> new double[HISTORY_SIZE]);
        int idx = historyIndex.merge(name, 1, Integer::sum) % HISTORY_SIZE;
        historyIndex.put(name, idx);
        hist[idx] = ms;
    }

    public void endFrame() {
        if (!enabled) return;
        frameTimeMs = (System.nanoTime() - frameStartNanos) / 1_000_000.0;
        frameTimeHistory[frameHistoryIdx] = frameTimeMs;
        frameHistoryIdx = (frameHistoryIdx + 1) % HISTORY_SIZE;
        frameCount++;

        fpsFrameCount++;
        long now = System.nanoTime();
        double elapsed = (now - fpsCounterStart) / 1_000_000_000.0;
        if (elapsed >= 0.5) {
            fps = fpsFrameCount / elapsed;
            fpsFrameCount = 0;
            fpsCounterStart = now;
        }
    }

    public void recordDrawCall(int triangles) {
        drawCalls++;
        triangleCount += triangles;
    }

    public double frameTimeMs() { return frameTimeMs; }
    public double fps() { return fps; }
    public int drawCalls() { return drawCalls; }
    public int triangleCount() { return triangleCount; }
    public int frameCount() { return frameCount; }

    public Map<String, Double> currentTimings() {
        return Collections.unmodifiableMap(currentTimings);
    }

    public double[] frameTimeHistory() {
        return Arrays.copyOf(frameTimeHistory, HISTORY_SIZE);
    }

    public int frameHistoryIndex() { return frameHistoryIdx; }

    public ProfileSnapshot snapshot() {
        return new ProfileSnapshot(
                fps, frameTimeMs, drawCalls, triangleCount,
                new LinkedHashMap<>(currentTimings),
                Runtime.getRuntime().totalMemory(),
                Runtime.getRuntime().freeMemory(),
                Runtime.getRuntime().maxMemory(),
                frameCount
        );
    }
}
