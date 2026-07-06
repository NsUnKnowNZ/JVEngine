package com.jvengine.core.profiler;

import java.util.Map;

public record ProfileSnapshot(
        double fps,
        double frameTimeMs,
        int drawCalls,
        int triangleCount,
        Map<String, Double> systemTimings,
        long heapUsed,
        long heapFree,
        long heapMax,
        int frameNumber
) {
    public ProfileSnapshot {
        heapUsed = heapUsed - heapFree;
    }

    public double heapUsedMB() { return heapUsed / (1024.0 * 1024.0); }
    public double heapMaxMB() { return heapMax / (1024.0 * 1024.0); }
    public double heapPercent() { return heapMax > 0 ? (100.0 * heapUsed / heapMax) : 0; }
}
