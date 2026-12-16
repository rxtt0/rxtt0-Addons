package cgtools;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;

/**
 * Client-Befehle (laufen nur bei dir, gehen nicht an den Server):
 *
 * /cgt key <1-9> <befehl>      Hotkey belegen, z. B. /cgt key 1 /pc
 * /cgt key <1-9> clear         Hotkey leeren
 * /cgt keys                    Belegung anzeigen
 * /cgt hunt add <pokemon> <ball>
 * /cgt hunt remove <pokemon>
 * /cgt hunt list | clear
 * /cgt alert <on|off> | radius <8-256> | sound <true|false>
 */
public final class Commands {
    private Commands() {}

    public static void register(CommandDispatcher<FabricClientCommandSource> d) {
        d.register(literal("cgt")
                .executes(Commands::help)

                // ---------------- Hotkeys
                .then(literal("keys").executes(Commands::listKeys))
                .then(literal("key")
                        .then(argument("nr", IntegerArgumentType.integer(1, CgConfig.HOTKEY_COUNT))
                                .then(literal("clear").executes(ctx -> {
                                    int nr = IntegerArgumentType.getInteger(ctx, "nr");
                                    CgConfig.get().hotkeys.set(nr - 1, "");
                                    CgConfig.save();
                                    ok(ctx, "Hotkey " + nr + " geleert.");
                                    return 1;
                                }))
                                .then(argument("befehl", StringArgumentType.greedyString()).executes(ctx -> {
                                    int nr = IntegerArgumentType.getInteger(ctx, "nr");
                                    String cmd = StringArgumentType.getString(ctx, "befehl").trim();
                                    CgConfig.get().hotkeys.set(nr - 1, cmd);
                                    CgConfig.save();
                                    ok(ctx, "Hotkey " + nr + " [" + Hotkeys.keyName(nr - 1) + "] → " + cmd);
                                    return 1;
                                }))))

                // ---------------- Hunts
                .then(literal("hunt")
                        .then(literal("list").executes(Commands::listHunts))
                        .then(literal("clear").executes(ctx -> {
                            CgConfig.get().hunts.clear();
                            CgConfig.save();
                            ok(ctx, "Alle Hunts entfernt.");
                            return 1;
                        }))
                        .then(literal("add")
                                .then(argument("pokemon", StringArgumentType.string())
                                        .then(argument("ball", StringArgumentType.greedyString())
                                                .suggests((ctx, b) -> SharedSuggestionProvider.suggest(
                                                        HuntManager.allBallIds(), b))
                                                .executes(Commands::addHunt))))
                        .then(literal("remove")
                                .then(argument("pokemon", StringArgumentType.greedyString())
                                        .suggests((ctx, b) -> SharedSuggestionProvider.suggest(
                                                CgConfig.get().hunts.stream().map(h -> h.pokemon), b))
                                        .executes(ctx -> {
                                            String p = HuntManager.norm(StringArgumentType.getString(ctx, "pokemon"));
                                            boolean removed = CgConfig.get().hunts
                                                    .removeIf(h -> HuntManager.norm(h.pokemon).equals(p));
                                            CgConfig.save();
                                            if (removed) ok(ctx, "Hunt entfernt.");
                                            else err(ctx, "Kein Hunt mit diesem Pokemon gefunden.");
                                            return 1;
                                        }))))

                // ---------------- Alarm
                .then(literal("alert")
                        .then(literal("on").executes(ctx -> setAlert(ctx, true)))
                        .then(literal("off").executes(ctx -> setAlert(ctx, false)))
                        .then(literal("radius")
                                .then(argument("bloecke", IntegerArgumentType.integer(8, 256)).executes(ctx -> {
                                    CgConfig.get().alertRadius = IntegerArgumentType.getInteger(ctx, "bloecke");
                                    CgConfig.save();
                                    ok(ctx, "Alarm-Radius: " + CgConfig.get().alertRadius + " Blöcke");
                                    return 1;
                                })))
                        .then(literal("sound")
                                .then(argument("an", BoolArgumentType.bool()).executes(ctx -> {
                                    CgConfig.get().alertSound = BoolArgumentType.getBool(ctx, "an");
                                    CgConfig.save();
                                    ok(ctx, "Alarm-Sound: " + (CgConfig.get().alertSound ? "an" : "aus"));
                                    return 1;
                                }))))
        );
    }

    private static int addHunt(CommandContext<FabricClientCommandSource> ctx) {
        String pokemon = StringArgumentType.getString(ctx, "pokemon").trim();
        String ball = StringArgumentType.getString(ctx, "ball").trim();
        if (!HuntManager.isAnyBall(ball) && HuntManager.resolveBall(ball) == null) {
            err(ctx, "Unbekannter Ball: \"" + ball + "\". Tipp: Tab drücken für Vorschläge, oder 'any'.");
            return 0;
        }
        String p = HuntManager.norm(pokemon);
        CgConfig.get().hunts.removeIf(h -> HuntManager.norm(h.pokemon).equals(p));
        CgConfig.get().hunts.add(new CgConfig.HuntEntry(pokemon, ball));
        CgConfig.save();
        ok(ctx, "Hunt hinzugefügt: " + pokemon + " → " + HuntManager.ballLabel(ball));
        return 1;
    }

    private static int setAlert(CommandContext<FabricClientCommandSource> ctx, boolean on) {
        CgConfig.get().alertEnabled = on;
        CgConfig.save();
        ok(ctx, "Hunt-Alarm " + (on ? "an" : "aus"));
        return 1;
    }

    private static int listHunts(CommandContext<FabricClientCommandSource> ctx) {
        var hunts = CgConfig.get().hunts;
        if (hunts.isEmpty()) {
            ok(ctx, "Keine Hunts eingetragen. /cgt hunt add <pokemon> <ball>");
            return 1;
        }
        ok(ctx, "Deine Hunts:");
        for (CgConfig.HuntEntry h : hunts) {
            ctx.getSource().sendFeedback(Component.literal(" • " + h.pokemon + " → " + HuntManager.ballLabel(h.ball))
                    .withStyle(ChatFormatting.WHITE));
        }
        return 1;
    }

    private static int listKeys(CommandContext<FabricClientCommandSource> ctx) {
        ok(ctx, "Hotkeys (Taste festlegen: Optionen → Steuerung → CobbleGalaxy Tools):");
        for (int i = 0; i < CgConfig.HOTKEY_COUNT; i++) {
            String cmd = CgConfig.get().hotkeys.get(i);
            ctx.getSource().sendFeedback(Component.literal(" " + (i + 1) + ". [" + Hotkeys.keyName(i) + "] "
                    + (cmd == null || cmd.isBlank() ? "-" : cmd)).withStyle(ChatFormatting.WHITE));
        }
        return 1;
    }

    private static int help(CommandContext<FabricClientCommandSource> ctx) {
        ok(ctx, "CobbleGalaxy Tools");
        String[] lines = {
                "/cgt key <1-9> <befehl>  – Hotkey belegen (z. B. /cgt key 1 /pc)",
                "/cgt key <1-9> clear  – Hotkey leeren",
                "/cgt keys  – Belegung anzeigen",
                "/cgt hunt add <pokemon> <ball>  – z. B. /cgt hunt add pikachu ultra_ball",
                "/cgt hunt remove <pokemon> | list | clear",
                "/cgt alert on|off | radius <8-256> | sound true|false"
        };
        for (String l : lines) ctx.getSource().sendFeedback(Component.literal(l).withStyle(ChatFormatting.GRAY));
        return 1;
    }

    private static void ok(CommandContext<FabricClientCommandSource> ctx, String msg) {
        ctx.getSource().sendFeedback(Component.literal("[CGT] ").withStyle(ChatFormatting.GOLD)
                .append(Component.literal(msg).withStyle(ChatFormatting.GREEN)));
    }

    private static void err(CommandContext<FabricClientCommandSource> ctx, String msg) {
        ctx.getSource().sendError(Component.literal("[CGT] " + msg));
    }
}
