package net.fly.acetylcholine_1_20_2.bootstrap;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class VersionBypassHelper {

    private static final String LAYER_FILE = "acetylcholine-layer.json";
    private static final Pattern VERSION_PATTERN = Pattern.compile("(\\d+\\.\\d+\\.\\d+)");

    private static volatile Map<String, String> promotedVersionsByModId;

    private VersionBypassHelper() {
    }

    static boolean shouldBypassDependency(String ownerModId, String dependencyModId, String requestedRange, Object actualVersion) {
        if (!"minecraft".equals(dependencyModId) || ownerModId == null || actualVersion == null) {
            return false;
        }
        String promotedVersion = promotedVersionsByModId().get(ownerModId);
        return promotedVersion != null && promotedVersion.equals(actualVersion.toString());
    }

    static boolean shouldBypassRange(String dependencyModId, String requestedRange, String actualVersion) {
        if (!"minecraft".equals(dependencyModId) || requestedRange == null || actualVersion == null) {
            return false;
        }
        String sourceVersion = detectVersion(requestedRange);
        if (sourceVersion == null) {
            return false;
        }
        return actualVersion.equals(promoteVersion(sourceVersion, nextVersionBySource()));
    }

    private static Map<String, String> promotedVersionsByModId() {
        Map<String, String> current = promotedVersionsByModId;
        if (current != null) {
            return current;
        }
        synchronized (VersionBypassHelper.class) {
            if (promotedVersionsByModId == null) {
                promotedVersionsByModId = buildPromotedVersionsByModId();
            }
            return promotedVersionsByModId;
        }
    }

    private static Map<String, String> buildPromotedVersionsByModId() {
        Map<String, String> nextVersionBySource = nextVersionBySource();
        Map<String, String> promoted = new HashMap<>();
        for (Path modsDir : List.of(Path.of("run", "mods"), Path.of("mods"))) {
            if (!Files.isDirectory(modsDir)) {
                continue;
            }
            try (DirectoryStream<Path> stream = Files.newDirectoryStream(modsDir, "*.jar")) {
                for (Path jarPath : stream) {
                    readJarPromotion(jarPath, nextVersionBySource, promoted);
                }
            } catch (Exception ignored) {
            }
        }
        return promoted;
    }

    private static Map<String, String> nextVersionBySource() {
        Map<String, String> nextBySource = new HashMap<>();
        for (Path modsDir : List.of(Path.of("run", "mods"), Path.of("mods"))) {
            if (!Files.isDirectory(modsDir)) {
                continue;
            }
            try (DirectoryStream<Path> stream = Files.newDirectoryStream(modsDir, "*.jar")) {
                for (Path jarPath : stream) {
                    try (JarFile jar = new JarFile(jarPath.toFile())) {
                        JarEntry layerEntry = jar.getJarEntry(LAYER_FILE);
                        if (layerEntry == null) {
                            continue;
                        }
                        try (InputStream inputStream = jar.getInputStream(layerEntry);
                             InputStreamReader reader = new InputStreamReader(inputStream, StandardCharsets.UTF_8)) {
                            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
                            nextBySource.put(root.get("sourceVersion").getAsString(), root.get("targetVersion").getAsString());
                        }
                    }
                }
            } catch (Exception ignored) {
            }
        }
        return nextBySource;
    }

    private static void readJarPromotion(Path jarPath, Map<String, String> nextVersionBySource, Map<String, String> promoted) {
        try (JarFile jar = new JarFile(jarPath.toFile())) {
            JarEntry modsTomlEntry = jar.getJarEntry("META-INF/mods.toml");
            if (modsTomlEntry == null) {
                return;
            }
            String modId;
            String sourceVersion;
            try (InputStream inputStream = jar.getInputStream(modsTomlEntry)) {
                String toml = new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
                modId = extractModId(toml);
                sourceVersion = detectVersion(toml);
            }
            JarEntry layerEntry = jar.getJarEntry(LAYER_FILE);
            if (layerEntry != null) {
                try (InputStream inputStream = jar.getInputStream(layerEntry);
                     InputStreamReader reader = new InputStreamReader(inputStream, StandardCharsets.UTF_8)) {
                    JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
                    sourceVersion = root.get("targetVersion").getAsString();
                }
            }
            if (modId == null || sourceVersion == null) {
                return;
            }
            promoted.put(modId, promoteVersion(sourceVersion, nextVersionBySource));
        } catch (Exception ignored) {
        }
    }

    private static String extractModId(String toml) {
        int idx = toml.indexOf("modId=\"");
        if (idx < 0) {
            return null;
        }
        int start = idx + 7;
        int end = toml.indexOf('"', start);
        if (end < 0) {
            return null;
        }
        return toml.substring(start, end);
    }

    private static String detectVersion(String text) {
        Matcher matcher = VERSION_PATTERN.matcher(text);
        if (!matcher.find()) {
            return null;
        }
        return matcher.group(1);
    }

    private static String promoteVersion(String sourceVersion, Map<String, String> nextVersionBySource) {
        String current = sourceVersion;
        while (true) {
            String next = nextVersionBySource.get(current);
            if (next == null) {
                return current;
            }
            current = next;
        }
    }
}
