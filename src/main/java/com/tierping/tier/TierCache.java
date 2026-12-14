package com.tierping.tier;

import com.tierping.config.ModConfig;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

public final class TierCache {
    private static final long NEGATIVE_TTL_MS = 120_000L;

    private final TierApiClient client;
    private final Map<UUID, PlayerProfile> profiles = new ConcurrentHashMap<>();
    private final Set<UUID> inFlight = ConcurrentHashMap.newKeySet();

    public TierCache(TierApiClient client) {
        this.client = client;
    }

    public PlayerProfile getCachedOrFetch(UUID uuid, String name, ModConfig config) {
        if (uuid == null) {
            return null;
        }

        PlayerProfile cached = profiles.get(uuid);
        long now = System.currentTimeMillis();
        if (cached != null) {
            long ttl = cached.isEmpty() ? NEGATIVE_TTL_MS : config.cacheTtlSeconds * 1000L;
            if (now - cached.fetchedAtMillis() < ttl) {
                return cached;
            }
        }

        if (inFlight.add(uuid)) {
            client.fetchByUuid(uuid, name, config)
                    .whenComplete((profile, err) -> {
                        if (profile != null && err == null) {
                            profiles.put(uuid, profile);
                        } else {
                            profiles.put(uuid, PlayerProfile.empty(uuid, name));
                        }
                        inFlight.remove(uuid);
                    });
        }

        return cached;
    }

    public CompletableFuture<PlayerProfile> lookupByName(String name, ModConfig config) {
        return client.fetchByName(name, config).thenApply(profile -> {
            if (profile != null && profile.uuid() != null) {
                profiles.put(profile.uuid(), profile);
            }
            return profile;
        });
    }

    public void clear() {
        profiles.clear();
        inFlight.clear();
    }
}
