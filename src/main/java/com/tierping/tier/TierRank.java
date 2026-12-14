package com.tierping.tier;

public record TierRank(
        String mode,
        int tier,
        int pos,
        int peakTier,
        int peakPos,
        boolean retired
) {
    // API convention: pos == 0 is High Tier (HT), pos == 1 is Low Tier (LT)
    public boolean isHigh() {
        return pos == 0;
    }

    public int score() {
        return tier * 2 + (pos == 0 ? 0 : 1);
    }

    public String label(boolean includeRetiredPrefix, boolean usePeak) {
        int t = (usePeak && peakTier > 0) ? peakTier : tier;
        int p = (usePeak && peakTier > 0) ? peakPos : pos;
        String base = (p == 0 ? "HT" : "LT") + t;
        if (retired && includeRetiredPrefix && !usePeak) {
            return "R" + base;
        }
        return base;
    }

    public int colorRgb(boolean usePeak) {
        int t = (usePeak && peakTier > 0) ? peakTier : tier;
        int p = (usePeak && peakTier > 0) ? peakPos : pos;
        if (retired && !usePeak) {
            return 0x8A8A8A;
        }
        return switch (t) {
            case 1 -> p == 0 ? 0xE8BA3A : 0xD5B355;
            case 2 -> p == 0 ? 0xC4D3E7 : 0xA0A7B2;
            case 3 -> p == 0 ? 0xF89F5A : 0xC67B42;
            case 4 -> p == 0 ? 0x81749A : 0x655B79;
            case 5 -> p == 0 ? 0x8F82A8 : 0x6E6E6E;
            default -> 0xD0D0D0;
        };
    }
}
