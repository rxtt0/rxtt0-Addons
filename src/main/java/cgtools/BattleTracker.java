package cgtools;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** Erkennt, ob man gerade gegen ein Hunt-Pokemon kaempft, und merkt sich den verlangten Ball. */
public final class BattleTracker {
    private BattleTracker() {}

    private static Object lastBattle;
    private static String lastAnnounced;

    private static CobblemonBridge.PokemonInfo target;
    private static CgConfig.HuntEntry targetHunt;
    private static Item requiredBall;

    public static CobblemonBridge.PokemonInfo target() { return target; }
    public static CgConfig.HuntEntry targetHunt() { return targetHunt; }
    public static Item requiredBallItem() { return requiredBall; }
    public static boolean active() { return targetHunt != null; }

    public static void tick(Minecraft mc) {
        Object battle = mc.player == null ? null : CobblemonBridge.currentBattle();
        if (battle != lastBattle) {
            lastBattle = battle;
            lastAnnounced = null;
        }
        target = null;
        targetHunt = null;
        requiredBall = null;
        if (battle == null) return;

        List<CobblemonBridge.PokemonInfo> opponents = CobblemonBridge.opponentPokemon(battle);
        for (CobblemonBridge.PokemonInfo info : opponents) {
            CgConfig.HuntEntry h = HuntManager.match(info);
            if (h != null) {
                target = info;
                targetHunt = h;
                requiredBall = HuntManager.resolveBall(h.ball);
                break;
            }
        }
        if (targetHunt == null) return;

        String key = target.label() + "|" + targetHunt.ball;
        if (!key.equals(lastAnnounced)) {
            lastAnnounced = key;
            announce(mc);
        }
    }

    private static void announce(Minecraft mc) {
        if (mc.player == null) return;
        String ball = HuntManager.ballLabel(targetHunt.ball);
        mc.player.displayClientMessage(Component.literal("[Hunt] ").withStyle(ChatFormatting.GOLD)
                .append(Component.literal(target.label()).withStyle(ChatFormatting.YELLOW))
                .append(Component.literal(" ist ein Hunt-Pokemon! Verlangt: ").withStyle(ChatFormatting.GRAY))
                .append(Component.literal(ball).withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)), false);

        if (requiredBall != null && countInInventory(mc, requiredBall) == 0) {
            mc.player.displayClientMessage(Component.literal("[Hunt] Achtung: kein " + ball + " im Inventar!")
                    .withStyle(ChatFormatting.RED), false);
        }
        if (CgConfig.get().alertSound) {
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BELL, 1.2f));
        }
    }

    public static int countInInventory(Minecraft mc, Item item) {
        if (mc.player == null) return 0;
        int n = 0;
        var inv = mc.player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s.is(item)) n += s.getCount();
        }
        return n;
    }
}
