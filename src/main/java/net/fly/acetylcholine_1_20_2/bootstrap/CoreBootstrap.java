package net.fly.acetylcholine_1_20_2.bootstrap;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import cpw.mods.modlauncher.api.ITransformationService;
import org.spongepowered.asm.mixin.connect.IMixinConnector;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

final class CoreBootstrap {

    private static final String TARGET_VERSION = "1.20.2";
    private static final String LAYER_FILE = "acetylcholine-layer.json";
    private static final String JARJAR_METADATA = "META-INF/jarjar/metadata.json";

    private static volatile Boolean active;
    private static volatile URLClassLoader coreLoader;
    private static volatile ITransformationService transformationService;
    private static volatile IMixinConnector mixinConnector;

    private CoreBootstrap() {
    }

    static ITransformationService transformationService() {
        if (!isActive()) {
            return null;
        }
        ITransformationService current = transformationService;
        if (current != null) {
            return current;
        }
        synchronized (CoreBootstrap.class) {
            if (transformationService == null) {
                transformationService = instantiate(ITransformationService.class,
                        "net.fly.acetylcholine.core.loader.AcetylcholineTransformationService");
            }
            return transformationService;
        }
    }

    static IMixinConnector mixinConnector() {
        if (!isActive()) {
            return null;
        }
        IMixinConnector current = mixinConnector;
        if (current != null) {
            return current;
        }
        synchronized (CoreBootstrap.class) {
            if (mixinConnector == null) {
                mixinConnector = instantiate(IMixinConnector.class,
                        "net.fly.acetylcholine.core.loader.AcetylcholineMixinConnector");
            }
            return mixinConnector;
        }
    }

    static boolean isActive() {
        Boolean current = active;
        if (current != null) {
            return current;
        }
        synchronized (CoreBootstrap.class) {
            if (active == null) {
                active = isHighestInstalledLayer(TARGET_VERSION);
            }
            return active;
        }
    }

    private static <T> T instantiate(Class<T> type, String className) {
        try {
            Class<?> loadedClass = Class.forName(className, true, coreLoader());
            return type.cast(loadedClass.getDeclaredConstructor().newInstance());
        } catch (Exception e) {
            throw new IllegalStateException("Failed to load " + className, e);
        }
    }

    static URLClassLoader coreLoader() {
        URLClassLoader current = coreLoader;
        if (current != null) {
            return current;
        }
        synchronized (CoreBootstrap.class) {
            if (coreLoader == null) {
                coreLoader = createCoreLoader();
            }
            return coreLoader;
        }
    }

    private static URLClassLoader createCoreLoader() {
        try {
            String corePath = readBundledCorePath();
            Path extracted = Files.createTempFile("acetylcholine_core-", ".jar");
            extracted.toFile().deleteOnExit();
            try (InputStream inputStream = CoreBootstrap.class.getClassLoader().getResourceAsStream(corePath)) {
                if (inputStream == null) {
                    throw new IllegalStateException("Missing jarjar core resource " + corePath);
                }
                Files.copy(inputStream, extracted, StandardCopyOption.REPLACE_EXISTING);
            }
            return new URLClassLoader(new URL[]{extracted.toUri().toURL()}, CoreBootstrap.class.getClassLoader());
        } catch (Exception e) {
            throw new IllegalStateException("Failed to create acetylcholine core loader", e);
        }
    }

    private static String readBundledCorePath() {
        try (InputStream inputStream = CoreBootstrap.class.getClassLoader().getResourceAsStream(JARJAR_METADATA)) {
            if (inputStream == null) {
                throw new IllegalStateException("Missing jarjar metadata");
            }
            JsonObject root = JsonParser.parseReader(new InputStreamReader(inputStream)).getAsJsonObject();
            JsonArray jars = root.getAsJsonArray("jars");
            if (jars == null || jars.isEmpty()) {
                throw new IllegalStateException("Jarjar metadata has no bundled jars");
            }
            return jars.get(0).getAsJsonObject().get("path").getAsString();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to read jarjar metadata", e);
        }
    }

    private static boolean isHighestInstalledLayer(String ownTargetVersion) {
        int ownVersion = parseVersion(ownTargetVersion);
        int highestVersion = ownVersion;
        for (Path modsDir : List.of(Path.of("run", "mods"), Path.of("mods"))) {
            if (!Files.isDirectory(modsDir)) {
                continue;
            }
            try (DirectoryStream<Path> stream = Files.newDirectoryStream(modsDir, "*.jar")) {
                for (Path jarPath : stream) {
                    String targetVersion = readTargetVersion(jarPath);
                    if (targetVersion != null) {
                        highestVersion = Math.max(highestVersion, parseVersion(targetVersion));
                    }
                }
            } catch (Exception e) {
                throw new IllegalStateException("Failed to scan layer jars in " + modsDir, e);
            }
        }
        return ownVersion == highestVersion;
    }

    private static String readTargetVersion(Path jarPath) {
        try (JarFile jarFile = new JarFile(jarPath.toFile())) {
            JarEntry layerEntry = jarFile.getJarEntry(LAYER_FILE);
            if (layerEntry == null) {
                return null;
            }
            try (InputStream inputStream = jarFile.getInputStream(layerEntry);
                 InputStreamReader reader = new InputStreamReader(inputStream)) {
                JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
                return root.get("targetVersion").getAsString();
            }
        } catch (Exception e) {
            return null;
        }
    }

    private static int parseVersion(String version) {
        String[] parts = version.split("\\.");
        int major = parts.length > 0 ? Integer.parseInt(parts[0]) : 0;
        int minor = parts.length > 1 ? Integer.parseInt(parts[1]) : 0;
        int patch = parts.length > 2 ? Integer.parseInt(parts[2]) : 0;
        return major * 10000 + minor * 100 + patch;
    }
}
