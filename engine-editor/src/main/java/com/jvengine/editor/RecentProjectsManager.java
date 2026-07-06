package com.jvengine.editor;

import com.google.gson.*;
import com.google.gson.reflect.TypeToken;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.*;

public final class RecentProjectsManager {

    private static final int MAX_RECENT = 12;
    private static final Path STORE_DIR = Path.of(System.getProperty("user.home"), ".jvengine");
    private static final Path STORE_FILE = STORE_DIR.resolve("recent-projects.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public record RecentProject(String name, String path, String mode, long lastOpenedEpoch) {
        public String lastOpenedDisplay() {
            Instant then = Instant.ofEpochSecond(lastOpenedEpoch);
            Instant now = Instant.now();
            long seconds = now.getEpochSecond() - then.getEpochSecond();
            if (seconds < 60) return "Just now";
            long minutes = seconds / 60;
            if (minutes < 60) return minutes + " min ago";
            long hours = minutes / 60;
            if (hours < 24) return hours + "h ago";
            long days = hours / 24;
            if (days == 1) return "Yesterday";
            if (days < 30) return days + " days ago";
            long months = days / 30;
            if (months < 12) return months + " month" + (months > 1 ? "s" : "") + " ago";
            return (days / 365) + " year" + (days / 365 > 1 ? "s" : "") + " ago";
        }

        public String shortPath() {
            String home = System.getProperty("user.home");
            if (path.startsWith(home)) {
                return "~" + path.substring(home.length());
            }
            return path;
        }
    }

    private final List<RecentProject> projects = new ArrayList<>();

    public RecentProjectsManager() {
        load();
    }

    public List<RecentProject> projects() {
        projects.removeIf(rp -> {
            Path dir = Path.of(rp.path);
            return !Files.exists(dir.resolve("project.jvproj"))
                    && !Files.exists(dir.resolve("project.jvengine.json"));
        });
        return Collections.unmodifiableList(projects);
    }

    public void recordOpen(String name, Path projectDir, String mode) {
        String absPath = projectDir.toAbsolutePath().toString();
        projects.removeIf(rp -> rp.path.equals(absPath));
        projects.addFirst(new RecentProject(name, absPath, mode, Instant.now().getEpochSecond()));
        while (projects.size() > MAX_RECENT) {
            projects.removeLast();
        }
        save();
    }

    public void remove(String path) {
        projects.removeIf(rp -> rp.path.equals(path));
        save();
    }

    public void clear() {
        projects.clear();
        save();
    }

    private void load() {
        if (!Files.exists(STORE_FILE)) return;
        try {
            String json = Files.readString(STORE_FILE);
            List<RecentProject> loaded = GSON.fromJson(json,
                    new TypeToken<List<RecentProject>>() {}.getType());
            if (loaded != null) {
                projects.addAll(loaded);
            }
        } catch (Exception e) {
            // Corrupted file — start fresh
        }
    }

    private void save() {
        try {
            Files.createDirectories(STORE_DIR);
            Files.writeString(STORE_FILE, GSON.toJson(projects));
        } catch (IOException e) {
            // Best-effort persistence
        }
    }
}
