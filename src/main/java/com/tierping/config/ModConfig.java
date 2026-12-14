package com.tierping.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.tierping.tier.TierSource;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class ModConfig {
    private static final Logger LOG = LoggerFactory.getLogger("tierping");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FabricLoader.getInstance()
            .getConfigDir()
            .resolve("tierping.json");

    public boolean enabled = true;
    public boolean showTier = true;
    public boolean showPing = true;
    public boolean showInTab = false;
    public boolean showRetired = true;
    public boolean showPeakTier = false;
    public boolean fallbackToHighest = true;
    public boolean tierBeforeName = true;
    public String gamemode = "vanilla";
    public TierSource source = TierSource.BOTH;
    public int cacheTtlSeconds = 600;
    public String mctiersApiBase = "https://mctiers.com/api/v2";
    public String subtiersApiBase = "https://subtiers.net/api/v2";

    public static ModConfig load() {
        if (Files.exists(CONFIG_PATH)) {
            try {
                String raw = Files.readString(CONFIG_PATH);
                ModConfig loaded = GSON.fromJson(raw, ModConfig.class);
                if (loaded != null) {
                    loaded.sanitize();
                    return loaded;
                }
            } catch (Exception e) {
                LOG.warn("Failed to read tierping.json, falling back to defaults", e);
            }
        }
        ModConfig defaults = new ModConfig();
        defaults.save();
        return defaults;
    }

    public void save() {
        sanitize();
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            Files.writeString(CONFIG_PATH, GSON.toJson(this));
        } catch (IOException e) {
            LOG.warn("Could not write tierping.json", e);
        }
    }

    private void sanitize() {
        if (gamemode == null || gamemode.isBlank()) {
            gamemode = "vanilla";
        }
        if (source == null) {
            source = TierSource.BOTH;
        }
        if (cacheTtlSeconds < 30) {
            cacheTtlSeconds = 30;
        }
        if (mctiersApiBase == null || mctiersApiBase.isBlank()) {
            mctiersApiBase = "https://mctiers.com/api/v2";
        }
        if (subtiersApiBase == null || subtiersApiBase.isBlank()) {
            subtiersApiBase = "https://subtiers.net/api/v2";
        }
    }
}
