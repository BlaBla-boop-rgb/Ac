package dev.actest;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.fabricmc.loader.api.FabricLoader;

public final class ActestConfig {
    public List<String> allowedServers = new ArrayList<>(List.of("localhost", "127.0.0.1"));
    public int hitRangeTenths = 30;
    public int hitInterval = 10;
    public int maxTargets = 3;
    public int bhopSpeedTenths = 15;
    public int flySpeedTenths = 10;
    public int scaffoldPerTick = 2;
    public int scaffoldAhead = 2;
    public int reachTenths = 40;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static ActestConfig instance;

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("actest.json");
    }

    public static ActestConfig get() {
        if (instance == null) {
            load();
        }

        return instance;
    }

    public static void load() {
        ActestConfig loaded = null;

        try {
            if (Files.exists(path())) {
                loaded = GSON.fromJson(Files.readString(path(), StandardCharsets.UTF_8), ActestConfig.class);
            }
        } catch (Exception e) {
            System.err.println("[ACTest] Konfiguration konnte nicht gelesen werden: " + e);
        }

        if (loaded == null) {
            loaded = new ActestConfig();
        }

        if (loaded.allowedServers == null) {
            loaded.allowedServers = new ArrayList<>();
        }

        List<String> clean = new ArrayList<>();

        for (String s : loaded.allowedServers) {
            if (s != null && !s.isBlank()) {
                clean.add(hostOnly(s));
            }
        }

        loaded.allowedServers = clean;
        loaded.hitRangeTenths = Math.max(10, Math.min(80, loaded.hitRangeTenths));
        loaded.hitInterval = Math.max(1, Math.min(20, loaded.hitInterval));
        loaded.maxTargets = Math.max(1, Math.min(10, loaded.maxTargets));
        loaded.bhopSpeedTenths = Math.max(10, Math.min(40, loaded.bhopSpeedTenths));
        loaded.flySpeedTenths = Math.max(5, Math.min(50, loaded.flySpeedTenths));
        loaded.scaffoldPerTick = Math.max(1, Math.min(4, loaded.scaffoldPerTick));
        loaded.scaffoldAhead = Math.max(0, Math.min(3, loaded.scaffoldAhead));
        loaded.reachTenths = Math.max(30, Math.min(60, loaded.reachTenths));
        instance = loaded;
        save();
    }

    public static void save() {
        if (instance != null) {
            try {
                Files.createDirectories(path().getParent());
                Files.writeString(path(), GSON.toJson(instance), StandardCharsets.UTF_8);
            } catch (IOException e) {
                System.err.println("[ACTest] Konfiguration konnte nicht gespeichert werden: " + e);
            }
        }
    }

    public static String hostOnly(String address) {
        String h = address.trim().toLowerCase(Locale.ROOT);
        int first = h.indexOf(':');
        if (first > 0 && first == h.lastIndexOf(':')) {
            h = h.substring(0, first);
        }

        return h;
    }
}
