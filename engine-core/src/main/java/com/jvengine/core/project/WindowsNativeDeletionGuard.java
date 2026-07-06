package com.jvengine.core.project;

import com.jvengine.core.Logger;
import com.sun.jna.Native;
import com.sun.jna.Pointer;
import com.sun.jna.WString;
import com.sun.jna.win32.StdCallLibrary;

import java.io.Closeable;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

final class WindowsNativeDeletionGuard implements Closeable {

    private static final Logger LOG = Logger.create(WindowsNativeDeletionGuard.class);

    private static final int GENERIC_READ = 0x80000000;
    private static final int FILE_SHARE_READ = 0x00000001;
    private static final int FILE_SHARE_WRITE = 0x00000002;
    private static final int SHARE_NO_DELETE = FILE_SHARE_READ | FILE_SHARE_WRITE;
    private static final int OPEN_EXISTING = 3;
    private static final int FILE_FLAG_BACKUP_SEMANTICS = 0x02000000;
    private static final int FILE_ATTRIBUTE_NORMAL = 0x00000080;

    private interface Kernel32 extends StdCallLibrary {
        Pointer CreateFileW(WString lpFileName, int dwDesiredAccess, int dwShareMode,
                            Pointer lpSecurityAttributes, int dwCreationDisposition,
                            int dwFlagsAndAttributes, Pointer hTemplateFile);

        boolean CloseHandle(Pointer hObject);

        int GetLastError();
    }

    private static final Kernel32 K32;
    static {
        Kernel32 loaded;
        try {
            loaded = Native.load("kernel32", Kernel32.class);
        } catch (UnsatisfiedLinkError e) {
            loaded = null;
        }
        K32 = loaded;
    }

    private final Map<Path, Pointer> handles = new ConcurrentHashMap<>();
    private final AtomicBoolean closed = new AtomicBoolean(false);

    static boolean isAvailable() {
        return K32 != null;
    }

    private static boolean isValidHandle(Pointer handle) {
        return handle != null
                && Pointer.nativeValue(handle) != -1L
                && Pointer.nativeValue(handle) != 0L;
    }

    private static Path normalizeKey(Path path) {
        return path.toAbsolutePath().normalize();
    }

    private static String extendedPath(Path normalizedPath) {
        String abs = normalizedPath.toString();
        if (abs.startsWith("\\\\?\\")) return abs;
        return "\\\\?\\" + abs;
    }

    boolean guardDirectory(Path dir) {
        if (closed.get() || K32 == null) return false;
        Path key = normalizeKey(dir);
        Pointer handle = K32.CreateFileW(
                new WString(extendedPath(key)),
                GENERIC_READ,
                SHARE_NO_DELETE,
                null,
                OPEN_EXISTING,
                FILE_FLAG_BACKUP_SEMANTICS,
                null);
        if (!isValidHandle(handle)) {
            LOG.warn("Failed to guard directory {}: error {}", key, K32.GetLastError());
            return false;
        }
        Pointer existing = handles.putIfAbsent(key, handle);
        if (existing != null) {
            K32.CloseHandle(handle);
        }
        return true;
    }

    boolean guardFile(Path file) {
        if (closed.get() || K32 == null) return false;
        Path key = normalizeKey(file);
        Pointer handle = K32.CreateFileW(
                new WString(extendedPath(key)),
                GENERIC_READ,
                SHARE_NO_DELETE,
                null,
                OPEN_EXISTING,
                FILE_ATTRIBUTE_NORMAL,
                null);
        if (!isValidHandle(handle)) {
            LOG.warn("Failed to guard file {}: error {}", key, K32.GetLastError());
            return false;
        }
        Pointer existing = handles.putIfAbsent(key, handle);
        if (existing != null) {
            K32.CloseHandle(handle);
        }
        return true;
    }

    boolean releaseGuard(Path path) {
        Pointer handle = handles.remove(normalizeKey(path));
        if (handle == null) return false;
        K32.CloseHandle(handle);
        return true;
    }

    void releaseAll(Path underDir) {
        Path normalizedDir = normalizeKey(underDir);
        var it = handles.entrySet().iterator();
        while (it.hasNext()) {
            var entry = it.next();
            if (entry.getKey().startsWith(normalizedDir)) {
                K32.CloseHandle(entry.getValue());
                it.remove();
            }
        }
    }

    int handleCount() {
        return handles.size();
    }

    Set<Path> guardedPaths() {
        return Collections.unmodifiableSet(handles.keySet());
    }

    boolean isGuarded(Path path) {
        return handles.containsKey(normalizeKey(path));
    }

    @Override
    public void close() {
        closed.set(true);
        for (Pointer handle : handles.values()) {
            if (K32 != null) K32.CloseHandle(handle);
        }
        handles.clear();
    }
}
