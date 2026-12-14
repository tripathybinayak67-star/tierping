package com.tierping.tier;

import java.util.Comparator;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public record PlayerProfile(
        UUID uuid,
        String name,
        String region,
        int points,
        Map<String, TierRank> rankings,
        long fetchedAtMillis
) {
    public static PlayerProfile empty(UUID uuid, String name) {
        return new PlayerProfile(uuid, name, "", 0, Map.of(), System.currentTimeMillis());
    }

    public boolean isEmpty() {
        return rankings == null || rankings.isEmpty();
    }

    public Optional<TierRank> rankFor(String mode, boolean fallbackHighest, boolean allowRetired) {
        if (rankings == null || rankings.isEmpty()) {
            return Optional.empty();
        }

        String key = normalizeMode(mode);
        if (!key.equals("highest") && !key.equals("auto")) {
            TierRank direct = rankings.get(key);
            if (direct != null && (allowRetired || !direct.retired())) {
                return Optional.of(direct);
            }
            if (!fallbackHighest) {
                return Optional.empty();
            }
        }

        return rankings.values().stream()
                .filter(r -> allowRetired || !r.retired())
                .min(Comparator.comparingInt(TierRank::score));
    }

    public static String normalizeMode(String raw) {
        if (raw == null || raw.isBlank()) {
            return "vanilla";
        }
        return switch (raw.trim().toLowerCase(Locale.ROOT)) {
            case "crystal", "cpvp" -> "vanilla";
            case "neth_pot", "netherite", "netheritepot", "neth" -> "nethop";
            case "dpot", "diamondpot" -> "pot";
            case "cart" -> "minecart";
            default -> raw.trim().toLowerCase(Locale.ROOT);
        };
    }
}
