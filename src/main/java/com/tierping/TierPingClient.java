package com.tierping;

import com.tierping.command.TierPingCommands;
import com.tierping.config.ModConfig;
import com.tierping.tier.TierApiClient;
import com.tierping.tier.TierCache;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;

public final class TierPingClient implements ClientModInitializer {
    private static ModConfig config;
    private static TierCache cache;

    @Override
    public void onInitializeClient() {
        config = ModConfig.load();
        cache = new TierCache(new TierApiClient());

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                TierPingCommands.register(dispatcher));
    }

    public static ModConfig config() {
        if (config == null) {
            config = ModConfig.load();
        }
        return config;
    }

    public static void reloadConfig() {
        config = ModConfig.load();
    }

    public static TierCache cache() {
        return cache;
    }
}
