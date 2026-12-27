package com.zurrtum.create.foundation.pack;

import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.URLConnection;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;
import java.util.Properties;
import java.util.TreeMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/**
 * Create's assets are All Rights Reserved, so the jar doesn't have them. The client downloads them from the repositories of
 * Create Fly and Create before the game starts, and keeps them in the game folder. In a development run they're on the
 * classpath and there's no create-assets.properties, so nothing is downloaded.
 */
public class CreateAssets implements PreLaunchEntrypoint {
    private static final Logger LOGGER = LoggerFactory.getLogger("Create Onward");
    private static final String SOURCE = "create-assets.properties";
    private static final String HASH_ENTRY = "sha256";
    private static final int TIMEOUT = 30_000;

    private static @Nullable Path root;

    /** The root of the downloaded assets, or null if the mod has them itself. */
    public static @Nullable Path root() {
        return root;
    }

    @Override
    public void onPreLaunch() {
        FabricLoader loader = FabricLoader.getInstance();
        if (loader.getEnvironmentType() != EnvType.CLIENT) {
            return;
        }
        Properties source = new Properties();
        try (InputStream input = CreateAssets.class.getClassLoader().getResourceAsStream(SOURCE)) {
            if (input == null) {
                return;
            }
            source.load(input);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }

        Path zip = loader.getGameDir().resolve("create-onward").resolve("assets.zip").toAbsolutePath();
        String hash = source.getProperty("sha256");
        root = open(zip, hash);
        if (root != null) {
            return;
        }
        try {
            LOGGER.info("Downloading Create's assets from GitHub, about 35 MB. This is only done once.");
            download(zip, hash, source);
        } catch (IOException e) {
            throw new UncheckedIOException(
                "Create Onward couldn't download Create's textures, models and sounds from github.com. "
                    + "Check the internet connection and start the game again.", e
            );
        }
        root = open(zip, hash);
        if (root == null) {
            throw new IllegalStateException("Create Onward can't read " + zip);
        }
        LOGGER.info("Saved Create's assets in {}", zip);
    }

    private static @Nullable Path open(Path zip, String hash) {
        if (!Files.isRegularFile(zip)) {
            return null;
        }
        FileSystem files = null;
        try {
            files = FileSystems.newFileSystem(zip);
            if (Files.readString(files.getPath(HASH_ENTRY)).equals(hash)) {
                return files.getPath("/");
            }
            files.close();
        } catch (IOException e) {
            LOGGER.warn("Can't use {}, so it's downloaded again", zip, e);
            if (files != null) {
                try {
                    files.close();
                } catch (IOException ignored) {
                }
            }
        }
        return null;
    }

    private static void download(Path zip, String hash, Properties source) throws IOException {
        Map<String, String> fromCreate = new TreeMap<>();
        for (String key : source.stringPropertyNames()) {
            if (key.startsWith("create:")) {
                fromCreate.put(key.substring("create:".length()), source.getProperty(key));
            }
        }

        Files.createDirectories(zip.getParent());
        Path temp = Files.createTempFile(zip.getParent(), "assets", ".tmp");
        try {
            Map<String, String> hashes = new TreeMap<>();
            try (ZipOutputStream output = new ZipOutputStream(Files.newOutputStream(temp))) {
                copy(
                    "ZurrTum/Create-Fly", source.getProperty("createFlyCommit"), output, hashes, path -> {
                        String prefix = "src/client/resources/";
                        if (!path.startsWith(prefix)) {
                            return null;
                        }
                        String name = path.substring(prefix.length());
                        boolean wanted = name.startsWith("assets/create/") || name.startsWith("assets/minecraft/")
                            || name.equals("assets/pack.png") || name.startsWith("holdmyitems/")
                            || name.startsWith("legacy_copper/");
                        return wanted && fromCreate.values().stream().noneMatch(replaced -> matches(name, replaced)) ? name : null;
                    }
                );
                copy(
                    "Creators-of-Create/Create", source.getProperty("createCommit"), output, hashes, path -> {
                        for (Map.Entry<String, String> entry : fromCreate.entrySet()) {
                            if (matches(path, entry.getKey())) {
                                return entry.getValue() + path.substring(entry.getKey().length());
                            }
                        }
                        return null;
                    }
                );
                String actual = hashAll(hashes);
                if (!actual.equals(hash)) {
                    throw new IOException("The downloaded assets have the hash " + actual + " instead of " + hash);
                }
                output.putNextEntry(new ZipEntry(HASH_ENTRY));
                output.write(hash.getBytes(StandardCharsets.UTF_8));
                output.closeEntry();
            }
            Files.move(temp, zip, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    // A path that ends with a slash is a folder
    private static boolean matches(String path, String source) {
        return source.endsWith("/") ? path.startsWith(source) : path.equals(source);
    }

    private interface Selector {
        /** Where to put the file, or null to leave it out. */
        @Nullable String select(String path);
    }

    private static void copy(
        String repository,
        String commit,
        ZipOutputStream output,
        Map<String, String> hashes,
        Selector selector
    ) throws IOException {
        URLConnection connection = URI.create("https://github.com/" + repository + "/archive/" + commit + ".zip").toURL()
            .openConnection();
        connection.setConnectTimeout(TIMEOUT);
        connection.setReadTimeout(TIMEOUT);
        try (ZipInputStream input = new ZipInputStream(new BufferedInputStream(connection.getInputStream(), 1 << 16))) {
            for (ZipEntry entry = input.getNextEntry(); entry != null; entry = input.getNextEntry()) {
                String path = entry.getName().substring(entry.getName().indexOf('/') + 1);
                String name = entry.isDirectory() ? null : selector.select(path);
                if (name == null) {
                    continue;
                }
                byte[] bytes = input.readAllBytes();
                hashes.put(name, HexFormat.of().formatHex(sha256().digest(bytes)));
                output.putNextEntry(new ZipEntry(name));
                output.write(bytes);
                output.closeEntry();
            }
        }
    }

    // The build makes the same hash of create-assets/ in build.gradle
    private static String hashAll(Map<String, String> hashes) {
        MessageDigest digest = sha256();
        hashes.forEach((name, hash) -> digest.update((hash + " " + name + "\n").getBytes(StandardCharsets.UTF_8)));
        return HexFormat.of().formatHex(digest.digest());
    }

    private static MessageDigest sha256() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
