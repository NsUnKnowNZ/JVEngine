package com.jvengine.core.profiler;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class CrashReporterTest {

    @Test
    void writeCrashReport_createsFileAndPrintsToStderr(@TempDir Path tempDir) throws Exception {
        Path crashDir = tempDir.resolve("crashes");
        CrashReporter.install(crashDir);

        RuntimeException ex = new RuntimeException("test crash");
        Thread current = Thread.currentThread();

        PrintStream originalErr = System.err;
        ByteArrayOutputStream captured = new ByteArrayOutputStream();
        System.setErr(new PrintStream(captured));
        try {
            Path report = CrashReporter.writeCrashReport(current, ex);

            assertNotNull(report, "Report file should be returned");
            assertTrue(Files.exists(report), "Report file should exist on disk");

            String content = Files.readString(report);
            assertTrue(content.contains("JVEngine Crash Report"), "Should contain header");
            assertTrue(content.contains("test crash"), "Should contain exception message");
            assertTrue(content.contains("RuntimeException"), "Should contain exception type");

            String stderrOutput = captured.toString();
            assertTrue(stderrOutput.contains("JVEngine crashed"), "stderr should mention crash");
            assertTrue(stderrOutput.contains(report.toAbsolutePath().toString()),
                    "stderr should contain report path");
        } finally {
            System.setErr(originalErr);
        }
    }

    @Test
    void writeCrashReport_includesSystemInfo(@TempDir Path tempDir) {
        CrashReporter.install(tempDir);

        Path report = CrashReporter.writeCrashReport(
                Thread.currentThread(), new IllegalStateException("bad state"));

        assertNotNull(report);
        String content = assertDoesNotThrow(() -> Files.readString(report));
        assertTrue(content.contains("System Info"), "Should contain system info section");
        assertTrue(content.contains("Java:"), "Should contain Java version");
        assertTrue(content.contains("OS:"), "Should contain OS info");
        assertTrue(content.contains("IllegalStateException"), "Should contain exception type");
    }
}
