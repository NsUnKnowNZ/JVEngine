package com.jvengine.core.vcs;

import com.jvengine.core.Logger;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

public final class VcsStatus {

    private static final Logger LOG = Logger.create(VcsStatus.class);

    public enum FileState { MODIFIED, ADDED, DELETED, UNTRACKED, RENAMED, STAGED }

    public record FileEntry(String path, FileState state) {}

    public record StatusResult(
            boolean isRepo,
            String branch,
            List<FileEntry> files,
            int aheadCount,
            int behindCount
    ) {
        public static StatusResult notARepo() {
            return new StatusResult(false, "", List.of(), 0, 0);
        }
    }

    public static boolean isGitRepo(Path directory) {
        Path current = directory;
        while (current != null) {
            if (Files.isDirectory(current.resolve(".git"))) return true;
            current = current.getParent();
        }
        return false;
    }

    public static StatusResult getStatus(Path directory) {
        if (!isGitRepo(directory)) return StatusResult.notARepo();

        try {
            List<String> lines = runGit(directory, "status", "--porcelain=v1", "-b");
            if (lines == null) return StatusResult.notARepo();

            String branch = "";
            int ahead = 0, behind = 0;
            List<FileEntry> files = new ArrayList<>();

            for (String line : lines) {
                if (line.startsWith("##")) {
                    branch = parseBranch(line);
                    ahead = parseAhead(line);
                    behind = parseBehind(line);
                    continue;
                }
                if (line.length() < 4) continue;

                char index = line.charAt(0);
                char work = line.charAt(1);
                String filePath = line.substring(3).trim();
                if (filePath.contains(" -> ")) {
                    filePath = filePath.substring(filePath.indexOf(" -> ") + 4);
                }

                if (index == '?' && work == '?') {
                    files.add(new FileEntry(filePath, FileState.UNTRACKED));
                } else if (index == 'A') {
                    files.add(new FileEntry(filePath, FileState.STAGED));
                } else if (index == 'R') {
                    files.add(new FileEntry(filePath, FileState.RENAMED));
                } else if (index == 'D' || work == 'D') {
                    files.add(new FileEntry(filePath, FileState.DELETED));
                } else if (index == 'M' || work == 'M') {
                    files.add(new FileEntry(filePath, index == 'M' ? FileState.STAGED : FileState.MODIFIED));
                } else if (index != ' ' || work != ' ') {
                    files.add(new FileEntry(filePath, FileState.MODIFIED));
                }
            }

            return new StatusResult(true, branch, files, ahead, behind);
        } catch (Exception e) {
            LOG.warn("Failed to get git status: {}", e.getMessage());
            return StatusResult.notARepo();
        }
    }

    private static String parseBranch(String line) {
        String rest = line.substring(3);
        int dotdot = rest.indexOf("...");
        if (dotdot > 0) return rest.substring(0, dotdot);
        int space = rest.indexOf(' ');
        return space > 0 ? rest.substring(0, space) : rest;
    }

    private static int parseAhead(String line) {
        int idx = line.indexOf("ahead ");
        if (idx < 0) return 0;
        String rest = line.substring(idx + 6);
        StringBuilder sb = new StringBuilder();
        for (char c : rest.toCharArray()) {
            if (Character.isDigit(c)) sb.append(c); else break;
        }
        return sb.length() > 0 ? Integer.parseInt(sb.toString()) : 0;
    }

    private static int parseBehind(String line) {
        int idx = line.indexOf("behind ");
        if (idx < 0) return 0;
        String rest = line.substring(idx + 7);
        StringBuilder sb = new StringBuilder();
        for (char c : rest.toCharArray()) {
            if (Character.isDigit(c)) sb.append(c); else break;
        }
        return sb.length() > 0 ? Integer.parseInt(sb.toString()) : 0;
    }

    private static List<String> runGit(Path directory, String... args) {
        try {
            List<String> command = new ArrayList<>();
            command.add("git");
            Collections.addAll(command, args);

            ProcessBuilder pb = new ProcessBuilder(command);
            pb.directory(directory.toFile());
            pb.redirectErrorStream(true);

            Process process = pb.start();
            List<String> lines = new ArrayList<>();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    lines.add(line);
                }
            }
            process.waitFor();
            return lines;
        } catch (Exception e) {
            return null;
        }
    }
}
