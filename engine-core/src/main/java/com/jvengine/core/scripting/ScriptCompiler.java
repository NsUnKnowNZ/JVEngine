package com.jvengine.core.scripting;

import com.jvengine.core.Logger;

import javax.tools.*;
import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.List;

public final class ScriptCompiler {

    private static final Logger LOG = Logger.create(ScriptCompiler.class);

    public record CompileResult(ClassLoader classLoader, List<String> errors, int compiledCount) {
        public boolean success() { return errors.isEmpty(); }
    }

    public static CompileResult compile(Path scriptsDir, Path outputDir) {
        List<String> errors = new ArrayList<>();

        if (!Files.isDirectory(scriptsDir)) {
            return new CompileResult(parentLoader(), errors, 0);
        }

        List<File> sourceFiles = findJavaFiles(scriptsDir);
        if (sourceFiles.isEmpty()) {
            return new CompileResult(parentLoader(), errors, 0);
        }

        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        if (compiler == null) {
            errors.add("Java compiler not available. Ensure you are using a JDK, not a JRE.");
            return new CompileResult(null, errors, 0);
        }

        try {
            Files.createDirectories(outputDir);
        } catch (IOException e) {
            errors.add("Failed to create output directory (" + e.getClass().getSimpleName() + "): " + e.getMessage());
            return new CompileResult(null, errors, 0);
        }

        String classpath = System.getProperty("java.class.path");

        DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
        try (StandardJavaFileManager fileManager = compiler.getStandardFileManager(diagnostics, null, null)) {
            Iterable<? extends JavaFileObject> units = fileManager.getJavaFileObjectsFromFiles(sourceFiles);

            List<String> options = new ArrayList<>();
            options.add("-d");
            options.add(outputDir.toString());
            options.add("-cp");
            options.add(classpath);
            options.add("--release");
            options.add("21");

            boolean success = compiler.getTask(null, fileManager, diagnostics, options, null, units).call();

            if (!success) {
                for (Diagnostic<? extends JavaFileObject> d : diagnostics.getDiagnostics()) {
                    if (d.getKind() == Diagnostic.Kind.ERROR) {
                        String src = d.getSource() != null
                                ? Path.of(d.getSource().toUri()).getFileName().toString()
                                : "unknown";
                        errors.add(src + ":" + d.getLineNumber() + " — " + d.getMessage(null));
                    }
                }
                return new CompileResult(null, errors, 0);
            }
        } catch (IOException e) {
            errors.add("Compilation I/O error (" + e.getClass().getSimpleName() + "): " + e.getMessage());
            return new CompileResult(null, errors, 0);
        }

        try {
            URLClassLoader loader = new URLClassLoader(
                    new URL[]{outputDir.toUri().toURL()},
                    ScriptCompiler.class.getClassLoader()
            );
            LOG.info("Compiled {} script(s) from {}", sourceFiles.size(), scriptsDir);
            return new CompileResult(loader, errors, sourceFiles.size());
        } catch (Exception e) {
            errors.add("Failed to create class loader (" + e.getClass().getSimpleName() + "): " + e.getMessage());
            return new CompileResult(null, errors, 0);
        }
    }

    private static List<File> findJavaFiles(Path dir) {
        List<File> files = new ArrayList<>();
        try {
            Files.walkFileTree(dir, new SimpleFileVisitor<>() {
                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                    if (file.toString().endsWith(".java")) {
                        files.add(file.toFile());
                    }
                    return FileVisitResult.CONTINUE;
                }
            });
        } catch (IOException e) {
            LOG.warn("Failed to scan scripts directory: {}", e.getMessage());
        }
        return files;
    }

    private static ClassLoader parentLoader() {
        return ScriptCompiler.class.getClassLoader();
    }
}
