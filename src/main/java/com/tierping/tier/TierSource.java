package com.tierping.tier;

import java.util.Locale;

public enum TierSource {
    MCTIERS,
    SUBTIERS,
    BOTH;

    public static TierSource fromString(String value) {
        if (value == null) {
            return BOTH;
        }
        return switch (value.trim().toLowerCase(Locale.ROOT)) {
            case "mctiers", "mc" -> MCTIERS;
            case "subtiers", "sub" -> SUBTIERS;
            default -> BOTH;
        };
    }
}
