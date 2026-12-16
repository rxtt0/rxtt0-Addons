package cgtools;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Verwaltung der Hunt-Liste und Zuordnung Pokemon -> verlangter Ball. */
public final class HuntManager {
    private HuntManager() {}

    /** "Mr. Mime" -> "mrmime", "Ultra_Ball" -> "ultraball", "cobblemon:pikachu" -> "pikachu" */
    public static String norm(String s) {
        if (s == null) return "";
        String t = s.toLowerCase(Locale.ROOT);
        int colon = t.indexOf(':');
        if (colon >= 0) t = t.substring(colon + 1);
        return t.replaceAll("[^a-z0-9äöüß]", "");
    }

    /** Sucht den Hunt-Eintrag, der zu diesem Pokemon passt, oder null. */
    public static CgConfig.HuntEntry match(CobblemonBridge.PokemonInfo info) {
        if (info == null) return null;
        String a = norm(info.speciesName());
        String b = norm(info.speciesId());
        String c = norm(info.displayName());
        for (CgConfig.HuntEntry h : CgConfig.get().hunts) {
            String n = norm(h.pokemon);
            if (n.isEmpty()) continue;
            if (n.equals(a) || n.equals(b) || n.equals(c)) return h;
        }
        return null;
    }

    public static boolean isAnyBall(String ball) {
        String n = norm(ball);
        return n.isEmpty() || n.equals("any") || n.equals("egal") || n.equals("beliebig");
    }

    /** Findet das Ball-Item zum eingegebenen Namen, z. B. "ultra", "ultra ball", "cobblemon:ultra_ball". */
    public static Item resolveBall(String ball) {
        if (isAnyBall(ball)) return null;
        String want = norm(ball);
        if (!want.endsWith("ball")) want = want + "ball";
        for (ResourceLocation id : BuiltInRegistries.ITEM.keySet()) {
            if (!id.getNamespace().equals("cobblemon")) continue;
            if (norm(id.getPath()).equals(want)) {
                Item item = BuiltInRegistries.ITEM.get(id);
                return item == Items.AIR ? null : item;
            }
        }
        return null;
    }

    /** Alle Cobblemon-Baelle (fuer Tab-Vervollstaendigung). */
    public static List<String> allBallIds() {
        List<String> out = new ArrayList<>();
        for (ResourceLocation id : BuiltInRegistries.ITEM.keySet()) {
            if (id.getNamespace().equals("cobblemon") && id.getPath().endsWith("_ball")) out.add(id.getPath());
        }
        out.sort(String::compareTo);
        return out;
    }

    public static String ballLabel(String ball) {
        if (isAnyBall(ball)) return "beliebiger Ball";
        Item item = resolveBall(ball);
        return item != null ? new ItemStack(item).getHoverName().getString() : ball;
    }

    /** Pruefung fuer die Hervorhebung: ist dieser Stack der gerade verlangte Ball? */
    public static boolean isRequiredBall(ItemStack stack) {
        Item req = BattleTracker.requiredBallItem();
        return req != null && !stack.isEmpty() && stack.is(req);
    }
}
