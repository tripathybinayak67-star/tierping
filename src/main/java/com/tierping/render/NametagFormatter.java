package com.tierping.render;

import com.tierping.TierPingClient;
import com.tierping.config.ModConfig;
import com.tierping.tier.PlayerProfile;
import com.tierping.tier.TierRank;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Player;

import java.util.Optional;
import java.util.UUID;

public final class NametagFormatter {
    private static final int SEPARATOR_COLOR = 0x7F7F7F;
    private static final int BRACKET_COLOR = 0xAAAAAA;

    private NametagFormatter() {
    }

    public static Component decoratePlayerNametag(Player player, Component original) {
        ModConfig config = TierPingClient.config();
        if (!config.enabled || original == null) {
            return original;
        }

        UUID uuid = player.getUUID();
        String name = player.getScoreboardName();
        int ping = resolvePing(uuid);

        return buildDecorated(uuid, name, original, ping, config);
    }

    public static Component decorateTabEntry(PlayerInfo info, Component original) {
        ModConfig config = TierPingClient.config();
        if (!config.enabled || !config.showInTab || info == null || original == null) {
            return original;
        }

        UUID uuid = info.getProfile().id();
        String name = info.getProfile().name();
        return buildDecorated(uuid, name, original, info.getLatency(), config);
    }

    private static Component buildDecorated(UUID uuid, String name, Component original, int ping, ModConfig config) {
        Component tierTag = null;
        if (config.showTier) {
            PlayerProfile profile = TierPingClient.cache().getCachedOrFetch(uuid, name, config);
            if (profile != null) {
                Optional<TierRank> rankOpt = profile.rankFor(config.gamemode, config.fallbackToHighest, config.showRetired);
                if (rankOpt.isPresent()) {
                    TierRank rank = rankOpt.get();
                    String text = rank.label(config.showRetired, config.showPeakTier);
                    tierTag = Component.literal(text).withColor(rank.colorRgb(config.showPeakTier));
                }
            }
        }

        Component pingTag = null;
        // Skip latency <= 0 so singleplayer or uninitialized tab entries don't show "0ms"
        if (config.showPing && ping > 0) {
            pingTag = Component.literal("[")
                    .withColor(BRACKET_COLOR)
                    .append(Component.literal(ping + "ms").withColor(pingColor(ping)))
                    .append(Component.literal("]").withColor(BRACKET_COLOR));
        }

        if (tierTag == null && pingTag == null) {
            return original;
        }

        MutableComponent out = Component.empty();
        if (tierTag != null && config.tierBeforeName) {
            out.append(tierTag)
                    .append(Component.literal(" | ").withColor(SEPARATOR_COLOR));
        }

        out.append(original);

        if (tierTag != null && !config.tierBeforeName) {
            out.append(Component.literal(" [").withColor(BRACKET_COLOR))
                    .append(tierTag)
                    .append(Component.literal("]").withColor(BRACKET_COLOR));
        }

        if (pingTag != null) {
            out.append(Component.literal(" ")).append(pingTag);
        }

        return out;
    }

    private static int resolvePing(UUID uuid) {
        Minecraft mc = Minecraft.getInstance();
        ClientPacketListener connection = mc.getConnection();
        if (connection == null) {
            return -1;
        }
        PlayerInfo info = connection.getPlayerInfo(uuid);
        return info != null ? info.getLatency() : -1;
    }

    public static int pingColor(int ping) {
        if (ping <= 50) {
            return 0x55FF55;
        }
        if (ping <= 100) {
            return 0xAAFF55;
        }
        if (ping <= 160) {
            return 0xFFAA00;
        }
        if (ping <= 240) {
            return 0xFF5555;
        }
        return 0xAA0000;
    }
}
