package com.tierping.tier;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.tierping.config.ModConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicLong;

public final class TierApiClient {
    private static final Logger LOG = LoggerFactory.getLogger("tierping");
    private static final String USER_AGENT = "TierPing/1.0 (+Fabric)";

    private final HttpClient http;
    private final AtomicLong mctiersBackoffUntil = new AtomicLong(0);
    private final AtomicLong subtiersBackoffUntil = new AtomicLong(0);

    public TierApiClient() {
        this.http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    public CompletableFuture<PlayerProfile> fetchByUuid(UUID uuid, String name, ModConfig config) {
        String compactUuid = uuid.toString().replace("-", "");
        return switch (config.source) {
            case MCTIERS -> queryEndpoint(config.mctiersApiBase, "/profile/" + compactUuid, uuid, name, mctiersBackoffUntil);
            case SUBTIERS -> queryEndpoint(config.subtiersApiBase, "/profile/" + compactUuid, uuid, name, subtiersBackoffUntil);
            case BOTH -> queryEndpoint(config.mctiersApiBase, "/profile/" + compactUuid, uuid, name, mctiersBackoffUntil)
                    .thenCompose(primary -> {
                        if (!primary.isEmpty()) {
                            return CompletableFuture.completedFuture(primary);
                        }
                        return queryEndpoint(config.subtiersApiBase, "/profile/" + compactUuid, uuid, name, subtiersBackoffUntil);
                    });
        };
    }

    public CompletableFuture<PlayerProfile> fetchByName(String name, ModConfig config) {
        String encoded = URLEncoder.encode(name, StandardCharsets.UTF_8);
        return switch (config.source) {
            case MCTIERS -> queryEndpoint(config.mctiersApiBase, "/profile/by-name/" + encoded, null, name, mctiersBackoffUntil);
            case SUBTIERS -> queryEndpoint(config.subtiersApiBase, "/profile/by-name/" + encoded, null, name, subtiersBackoffUntil);
            case BOTH -> queryEndpoint(config.mctiersApiBase, "/profile/by-name/" + encoded, null, name, mctiersBackoffUntil)
                    .thenCompose(primary -> {
                        if (!primary.isEmpty()) {
                            return CompletableFuture.completedFuture(primary);
                        }
                        return queryEndpoint(config.subtiersApiBase, "/profile/by-name/" + encoded, null, name, subtiersBackoffUntil);
                    });
        };
    }

    private CompletableFuture<PlayerProfile> queryEndpoint(
            String baseUrl,
            String path,
            UUID fallbackUuid,
            String fallbackName,
            AtomicLong backoffUntil
    ) {
        long now = System.currentTimeMillis();
        if (now < backoffUntil.get()) {
            return CompletableFuture.completedFuture(PlayerProfile.empty(fallbackUuid, fallbackName));
        }

        String trimmedBase = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        URI uri;
        try {
            uri = URI.create(trimmedBase + path);
        } catch (IllegalArgumentException e) {
            return CompletableFuture.completedFuture(PlayerProfile.empty(fallbackUuid, fallbackName));
        }

        HttpRequest req = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofSeconds(6))
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json")
                .GET()
                .build();

        return http.sendAsync(req, HttpResponse.BodyHandlers.ofString())
                .thenApply(res -> {
                    int status = res.statusCode();
                    if (status == 429 || status >= 500) {
                        backoffUntil.set(System.currentTimeMillis() + 30_000L);
                        return PlayerProfile.empty(fallbackUuid, fallbackName);
                    }
                    if (status != 200 || res.body() == null || res.body().isBlank()) {
                        return PlayerProfile.empty(fallbackUuid, fallbackName);
                    }
                    return parseProfile(res.body(), fallbackUuid, fallbackName);
                })
                .exceptionally(ex -> {
                    LOG.debug("Tier lookup failed for {}: {}", uri, ex.getMessage());
                    return PlayerProfile.empty(fallbackUuid, fallbackName);
                });
    }

    private static PlayerProfile parseProfile(String json, UUID fallbackUuid, String fallbackName) {
        try {
            JsonElement rootEl = JsonParser.parseString(json);
            if (!rootEl.isJsonObject()) {
                return PlayerProfile.empty(fallbackUuid, fallbackName);
            }
            JsonObject root = rootEl.getAsJsonObject();

            UUID uuid = parseUuid(getString(root, "uuid"), fallbackUuid);
            String name = getString(root, "name");
            if (name.isEmpty()) {
                name = fallbackName != null ? fallbackName : "";
            }
            String region = getString(root, "region");
            int points = getInt(root, "points", 0);

            Map<String, TierRank> rankings = new LinkedHashMap<>();
            if (root.has("rankings") && root.get("rankings").isJsonObject()) {
                JsonObject rankObj = root.getAsJsonObject("rankings");
                for (Map.Entry<String, JsonElement> entry : rankObj.entrySet()) {
                    if (!entry.getValue().isJsonObject()) {
                        continue;
                    }
                    JsonObject r = entry.getValue().getAsJsonObject();
                    int tier = getInt(r, "tier", 0);
                    if (tier <= 0) {
                        continue;
                    }
                    int pos = getInt(r, "pos", 1);
                    int peakTier = getInt(r, "peak_tier", tier);
                    int peakPos = getInt(r, "peak_pos", pos);
                    boolean retired = r.has("retired") && r.get("retired").isJsonPrimitive() && r.get("retired").getAsBoolean();

                    String modeKey = PlayerProfile.normalizeMode(entry.getKey());
                    rankings.put(modeKey, new TierRank(modeKey, tier, pos, peakTier, peakPos, retired));
                }
            }

            return new PlayerProfile(uuid, name, region, points, Map.copyOf(rankings), System.currentTimeMillis());
        } catch (Exception e) {
            return PlayerProfile.empty(fallbackUuid, fallbackName);
        }
    }

    private static UUID parseUuid(String raw, UUID fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        try {
            if (raw.length() == 32 && !raw.contains("-")) {
                String dashed = raw.substring(0, 8) + "-"
                        + raw.substring(8, 12) + "-"
                        + raw.substring(12, 16) + "-"
                        + raw.substring(16, 20) + "-"
                        + raw.substring(20);
                return UUID.fromString(dashed);
            }
            return UUID.fromString(raw);
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }

    private static String getString(JsonObject obj, String key) {
        if (obj.has(key) && obj.get(key).isJsonPrimitive()) {
            return obj.get(key).getAsString();
        }
        return "";
    }

    private static int getInt(JsonObject obj, String key, int def) {
        if (obj.has(key) && obj.get(key).isJsonPrimitive()) {
            try {
                return obj.get(key).getAsInt();
            } catch (NumberFormatException ignored) {
                return def;
            }
        }
        return def;
    }
}
