package com.tierping.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.tierping.TierPingClient;
import com.tierping.config.ModConfig;
import com.tierping.tier.PlayerProfile;
import com.tierping.tier.TierRank;
import com.tierping.tier.TierSource;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.Map;

public final class TierPingCommands {
    private static final int ACCENT = 0x55FFFF;
    private static final int MUTED = 0xAAAAAA;
    private static final int OK = 0x55FF55;
    private static final int WARN = 0xFF5555;

    private TierPingCommands() {
    }

    public static void register(CommandDispatcher<FabricClientCommandSource> dispatcher) {
        dispatcher.register(buildRoot("tierping"));
        dispatcher.register(buildRoot("tpn"));
    }

    private static LiteralArgumentBuilder<FabricClientCommandSource> buildRoot(String name) {
        return ClientCommands.literal(name)
                .executes(ctx -> {
                    ModConfig c = TierPingClient.config();
                    ctx.getSource().sendFeedback(prefix().append(Component.literal(
                            "enabled=" + c.enabled
                                    + " | mode=" + c.gamemode
                                    + " | source=" + c.source.name().toLowerCase()
                                    + " | tier=" + c.showTier
                                    + " | ping=" + c.showPing
                                    + " | tab=" + c.showInTab
                    ).withColor(MUTED)));
                    return 1;
                })
                .then(ClientCommands.literal("toggle").executes(ctx -> {
                    ModConfig c = TierPingClient.config();
                    c.enabled = !c.enabled;
                    c.save();
                    ctx.getSource().sendFeedback(prefix().append(
                            Component.literal("Nametag display " + (c.enabled ? "enabled" : "disabled"))
                                    .withColor(c.enabled ? OK : WARN)));
                    return 1;
                }))
                .then(ClientCommands.literal("tier").executes(ctx -> {
                    ModConfig c = TierPingClient.config();
                    c.showTier = !c.showTier;
                    c.save();
                    ctx.getSource().sendFeedback(prefix().append(
                            Component.literal("Tier badges " + (c.showTier ? "shown" : "hidden"))
                                    .withColor(c.showTier ? OK : WARN)));
                    return 1;
                }))
                .then(ClientCommands.literal("ping").executes(ctx -> {
                    ModConfig c = TierPingClient.config();
                    c.showPing = !c.showPing;
                    c.save();
                    ctx.getSource().sendFeedback(prefix().append(
                            Component.literal("Ping display " + (c.showPing ? "shown" : "hidden"))
                                    .withColor(c.showPing ? OK : WARN)));
                    return 1;
                }))
                .then(ClientCommands.literal("tab").executes(ctx -> {
                    ModConfig c = TierPingClient.config();
                    c.showInTab = !c.showInTab;
                    c.save();
                    ctx.getSource().sendFeedback(prefix().append(
                            Component.literal("Tab list tags " + (c.showInTab ? "enabled" : "disabled"))
                                    .withColor(c.showInTab ? OK : WARN)));
                    return 1;
                }))
                .then(ClientCommands.literal("mode")
                        .then(ClientCommands.argument("gamemode", StringArgumentType.word())
                                .executes(ctx -> {
                                    String mode = PlayerProfile.normalizeMode(StringArgumentType.getString(ctx, "gamemode"));
                                    ModConfig c = TierPingClient.config();
                                    c.gamemode = mode;
                                    c.save();
                                    ctx.getSource().sendFeedback(prefix().append(
                                            Component.literal("Gamemode set to " + mode).withColor(OK)));
                                    return 1;
                                })))
                .then(ClientCommands.literal("source")
                        .then(ClientCommands.argument("provider", StringArgumentType.word())
                                .executes(ctx -> {
                                    TierSource src = TierSource.fromString(StringArgumentType.getString(ctx, "provider"));
                                    ModConfig c = TierPingClient.config();
                                    c.source = src;
                                    c.save();
                                    TierPingClient.cache().clear();
                                    ctx.getSource().sendFeedback(prefix().append(
                                            Component.literal("Source set to " + src.name().toLowerCase()).withColor(OK)));
                                    return 1;
                                })))
                .then(ClientCommands.literal("format")
                        .then(ClientCommands.literal("before").executes(ctx -> {
                            ModConfig c = TierPingClient.config();
                            c.tierBeforeName = true;
                            c.save();
                            ctx.getSource().sendFeedback(prefix().append(
                                    Component.literal("Format: HT1 | Player [42ms]").withColor(OK)));
                            return 1;
                        }))
                        .then(ClientCommands.literal("after").executes(ctx -> {
                            ModConfig c = TierPingClient.config();
                            c.tierBeforeName = false;
                            c.save();
                            ctx.getSource().sendFeedback(prefix().append(
                                    Component.literal("Format: Player [HT1] [42ms]").withColor(OK)));
                            return 1;
                        })))
                .then(ClientCommands.literal("lookup")
                        .then(ClientCommands.argument("player", StringArgumentType.word())
                                .executes(ctx -> {
                                    String target = StringArgumentType.getString(ctx, "player");
                                    FabricClientCommandSource source = ctx.getSource();
                                    source.sendFeedback(prefix().append(
                                            Component.literal("Looking up " + target + "...").withColor(MUTED)));
                                    TierPingClient.cache().lookupByName(target, TierPingClient.config())
                                            .thenAccept(profile -> Minecraft.getInstance().execute(() -> {
                                                if (profile == null || profile.isEmpty()) {
                                                    source.sendFeedback(prefix().append(
                                                            Component.literal("No tiers found for " + target).withColor(WARN)));
                                                    return;
                                                }
                                                MutableComponent line = prefix()
                                                        .append(Component.literal(profile.name()).withColor(0xFFFFFF));
                                                if (!profile.region().isEmpty()) {
                                                    line.append(Component.literal(" (" + profile.region() + ")").withColor(MUTED));
                                                }
                                                for (Map.Entry<String, TierRank> e : profile.rankings().entrySet()) {
                                                    TierRank r = e.getValue();
                                                    line.append(Component.literal("  " + e.getKey() + ": ").withColor(MUTED))
                                                            .append(Component.literal(r.label(true, false)).withColor(r.colorRgb(false)));
                                                }
                                                source.sendFeedback(line);
                                            }));
                                    return 1;
                                })))
                .then(ClientCommands.literal("clear").executes(ctx -> {
                    TierPingClient.cache().clear();
                    ctx.getSource().sendFeedback(prefix().append(
                            Component.literal("Tier cache cleared").withColor(OK)));
                    return 1;
                }))
                .then(ClientCommands.literal("reload").executes(ctx -> {
                    TierPingClient.reloadConfig();
                    TierPingClient.cache().clear();
                    ctx.getSource().sendFeedback(prefix().append(
                            Component.literal("Reloaded config/tierping.json").withColor(OK)));
                    return 1;
                }));
    }

    private static MutableComponent prefix() {
        return Component.literal("[TierPing] ").withColor(ACCENT);
    }
}
