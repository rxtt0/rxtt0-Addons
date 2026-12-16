package cgtools;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Einstellungen, gespeichert in .minecraft/config/cgtools.json */
public class CgConfig {
    public static final int HOTKEY_COUNT = 9;

    /** Befehl je Hotkey (Index 0 = Hotkey 1). Leer/null = nicht belegt. */
    public List<String> hotkeys = new ArrayList<>();

    /** Aktuelle Hunts: Pokemon + verlangter Ball. */
    public List<HuntEntry> hunts = new ArrayList<>();

    public boolean alertEnabled = true;
    public boolean alertSound = true;
    public int alertRadius = 64;

    public static class HuntEntry {
        public String pokemon;
        public String ball;

        public HuntEntry() {}

        public HuntEntry(String pokemon, String ball) {
            this.pokemon = pokemon;
            this.ball = ball;
        }
    }

    // ------------------------------------------------------------------

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static CgConfig instance;

    public static CgConfig get() {
        if (instance == null) load();
        return instance;
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("cgtools.json");
    }

    public static void load() {
        CgConfig cfg = null;
        Path f = file();
        if (Files.exists(f)) {
            try (Reader r = Files.newBufferedReader(f)) {
                cfg = GSON.fromJson(r, CgConfig.class);
            } catch (Exception e) {
                CgToolsClient.LOGGER.warn("cgtools.json konnte nicht gelesen werden, nutze Standardwerte", e);
            }
        }
        if (cfg == null) cfg = new CgConfig();
        if (cfg.hotkeys == null) cfg.hotkeys = new ArrayList<>();
        if (cfg.hunts == null) cfg.hunts = new ArrayList<>();
        while (cfg.hotkeys.size() < HOTKEY_COUNT) cfg.hotkeys.add("");
        instance = cfg;
        save();
    }

    public static void save() {
        try {
            Files.createDirectories(file().getParent());
            try (Writer w = Files.newBufferedWriter(file())) {
                GSON.toJson(instance, w);
            }
        } catch (Exception e) {
            CgToolsClient.LOGGER.warn("cgtools.json konnte nicht gespeichert werden", e);
        }
    }
}
