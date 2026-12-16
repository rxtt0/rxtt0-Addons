package cgtools;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Meldet Pokemon aus den eigenen Hunts, die in Sichtweite des Clients sind. */
public final class NearbyAlert {
    private NearbyAlert() {}

    public record Sighting(String name, String ball, int distance, String direction) {}

    private static final Set<UUID> alerted = new HashSet<>();
    private static List<Sighting> current = new ArrayList<>();
    private static int timer = 0;

    public static List<Sighting> current() { return current; }

    public static void tick(Minecraft mc) {
        if (++timer < 10) return; // alle 0,5 Sekunden
        timer = 0;

        CgConfig cfg = CgConfig.get();
        if (mc.player == null || mc.level == null || !cfg.alertEnabled || cfg.hunts.isEmpty()) {
            current = new ArrayList<>();
            alerted.clear();
            return;
        }

        double radius = Math.max(8, cfg.alertRadius);
        Set<UUID> seen = new HashSet<>();
        List<Sighting> found = new ArrayList<>();

        for (Entity e : mc.level.entitiesForRendering()) {
            if (!CobblemonBridge.isPokemonEntity(e)) continue;
            double dist = mc.player.distanceTo(e);
            if (dist > radius) continue;
            if (CobblemonBridge.isOwned(e)) continue;

            CobblemonBridge.PokemonInfo info = CobblemonBridge.infoFromEntity(e);
            CgConfig.HuntEntry h = HuntManager.match(info);
            if (h == null) continue;

            seen.add(e.getUUID());
            String dir = direction(e.getX() - mc.player.getX(), e.getZ() - mc.player.getZ());
            Sighting s = new Sighting(info.label(), HuntManager.ballLabel(h.ball), (int) Math.round(dist), dir);
            found.add(s);

            if (alerted.add(e.getUUID())) notify(mc, s, e);
        }

        alerted.retainAll(seen); // wieder melden, wenn es verschwindet und neu auftaucht
        found.sort((a, b) -> Integer.compare(a.distance(), b.distance()));
        current = found;
    }

    private static void notify(Minecraft mc, Sighting s, Entity e) {
        mc.player.displayClientMessage(Component.literal("[Hunt] ").withStyle(ChatFormatting.GOLD)
                .append(Component.literal(s.name()).withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD))
                .append(Component.literal(" in der Nähe! ").withStyle(ChatFormatting.GREEN))
                .append(Component.literal(s.distance() + " m Richtung " + s.direction()
                        + "  (" + e.getBlockX() + ", " + e.getBlockY() + ", " + e.getBlockZ() + ")")
                        .withStyle(ChatFormatting.GRAY))
                .append(Component.literal("  Ball: " + s.ball()).withStyle(ChatFormatting.AQUA)), false);

        if (CgConfig.get().alertSound) {
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_PLING, 1.5f));
        }
    }

    /** Himmelsrichtung (Minecraft: -Z = Norden, +X = Osten). */
    static String direction(double dx, double dz) {
        double angle = Math.toDegrees(Math.atan2(dx, -dz)); // 0 = Norden, 90 = Osten
        if (angle < 0) angle += 360;
        String[] dirs = {"N", "NO", "O", "SO", "S", "SW", "W", "NW"};
        return dirs[(int) Math.round(angle / 45.0) % 8];
    }
}
