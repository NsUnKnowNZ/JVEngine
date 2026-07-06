package com.jvengine.core.profiler;

import com.jvengine.core.Logger;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public final class CrashReporter {

    private static final Logger LOG = Logger.create(CrashReporter.class);
    private static final DateTimeFormatter FILE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss");
    private static final DateTimeFormatter LOG_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private static Path crashDir = Path.of("crash-reports");

    private CrashReporter() {}

    public static void install() {
        install(crashDir);
    }

    public static void install(Path directory) {
        crashDir = directory;
        Thread.setDefaultUncaughtExceptionHandler((thread, throwable) -> {
            LOG.error("Uncaught exception in thread {}: {}", thread.getName(), throwable.getMessage());
            writeCrashReport(thread, throwable);
        });
        LOG.info("Crash reporter installed (reports go to {})", crashDir);
    }

    public static Path writeCrashReport(Thread thread, Throwable throwable) {
        LocalDateTime now = LocalDateTime.now();
        String filename = "crash-" + now.format(FILE_FMT) + ".txt";

        StringBuilder sb = new StringBuilder();
        sb.append("=== JVEngine Crash Report ===\n");
        sb.append("Time: ").append(now.format(LOG_FMT)).append('\n');
        sb.append("Thread: ").append(thread.getName()).append('\n');
        sb.append('\n');

        sb.append("--- System Info ---\n");
        sb.append("OS: ").append(System.getProperty("os.name")).append(' ')
                .append(System.getProperty("os.version")).append(' ')
                .append(System.getProperty("os.arch")).append('\n');
        sb.append("Java: ").append(System.getProperty("java.version")).append(" (")
                .append(System.getProperty("java.vendor")).append(")\n");
        sb.append("JVM: ").append(System.getProperty("java.vm.name")).append(' ')
                .append(System.getProperty("java.vm.version")).append('\n');

        Runtime rt = Runtime.getRuntime();
        sb.append("Memory: ").append(mb(rt.totalMemory() - rt.freeMemory())).append(" MB used / ")
                .append(mb(rt.maxMemory())).append(" MB max\n");
        sb.append("Processors: ").append(rt.availableProcessors()).append('\n');
        sb.append('\n');

        ProfileSnapshot snapshot = Profiler.get().snapshot();
        sb.append("--- Engine State ---\n");
        sb.append("FPS: ").append(String.format("%.1f", snapshot.fps())).append('\n');
        sb.append("Frame time: ").append(String.format("%.2f", snapshot.frameTimeMs())).append(" ms\n");
        sb.append("Draw calls: ").append(snapshot.drawCalls()).append('\n');
        sb.append("Triangles: ").append(snapshot.triangleCount()).append('\n');
        sb.append("Frame: ").append(snapshot.frameNumber()).append('\n');
        sb.append('\n');

        sb.append("--- Exception ---\n");
        sb.append(throwable.getClass().getName()).append(": ").append(throwable.getMessage()).append('\n');
        StringWriter sw = new StringWriter();
        throwable.printStackTrace(new PrintWriter(sw));
        sb.append(sw);

        try {
            Files.createDirectories(crashDir);
            Path reportFile = crashDir.resolve(filename);
            Files.writeString(reportFile, sb.toString());
            LOG.error("Crash report saved to {}", reportFile.toAbsolutePath());
            System.err.println();
            System.err.println("=== JVEngine crashed ===");
            System.err.println("Report saved to: " + reportFile.toAbsolutePath());
            System.err.println("Exception: " + throwable.getClass().getName() + ": " + throwable.getMessage());
            return reportFile;
        } catch (IOException e) {
            LOG.error("Failed to write crash report: {}", e.getMessage());
            System.err.println();
            System.err.println("=== JVEngine crashed ===");
            System.err.println("Failed to write crash report: " + e.getMessage());
            System.err.println("Exception: " + throwable.getClass().getName() + ": " + throwable.getMessage());
            return null;
        }
    }

    private static long mb(long bytes) {
        return bytes / (1024 * 1024);
    }
}
