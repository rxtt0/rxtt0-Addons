package cgtools;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** Zeichnet Hunt-Infos auf den Bildschirm und rahmt den verlangten Ball in der Hotbar ein. */
public final class HudOverlay {
    private HudOverlay() {}

    public static final int HIGHLIGHT_FILL = 0x6000FF66;   // halbtransparentes Gruen
    public static final int HIGHLIGHT_BORDER = 0xFF00FF66; // kraeftiges Gruen

    public static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        Font font = mc.font;
        int w = g.guiWidth();

        // ---- Kampf gegen Hunt-Pokemon: Banner + Hotbar-Rahmen
        if (BattleTracker.active()) {
            Item ball = BattleTracker.requiredBallItem();
            String text = "Hunt: " + BattleTracker.target().label() + "  →  "
                    + HuntManager.ballLabel(BattleTracker.targetHunt().ball);
            int tw = font.width(text) + (ball != null ? 20 : 0);
            int x = (w - tw) / 2;
            int y = 4;
            g.fill(x - 4, y - 2, x + tw + 4, y + 18, 0xA0000000);
            frame(g, x - 4, y - 2, x + tw + 4, y + 18, HIGHLIGHT_BORDER);
            int tx = x;
            if (ball != null) {
                g.renderItem(new ItemStack(ball), x, y);
                tx += 20;
            }
            g.drawString(font, text, tx, y + 5, 0xFFFFFF55, true);

            if (ball != null) highlightHotbar(mc, g, ball);
        }

        // ---- Hunt-Pokemon in der Naehe: Liste oben links
        List<NearbyAlert.Sighting> near = NearbyAlert.current();
        if (!near.isEmpty() && mc.screen == null) {
            int y = 4;
            g.drawString(font, "Hunt in der Nähe:", 4, y, 0xFFFFAA00, true);
            y += 11;
            int shown = 0;
            for (NearbyAlert.Sighting s : near) {
                if (shown++ >= 5) break;
                g.drawString(font, "• " + s.name() + "  " + s.distance() + " m " + s.direction()
                        + "  [" + s.ball() + "]", 4, y, 0xFFFFFFFF, true);
                y += 10;
            }
        }
    }

    private static void highlightHotbar(Minecraft mc, GuiGraphics g, Item ball) {
        int left = g.guiWidth() / 2 - 91;
        int top = g.guiHeight() - 22;
        var inv = mc.player.getInventory();
        for (int i = 0; i < 9; i++) {
            if (!inv.getItem(i).is(ball)) continue;
            int x = left + i * 20 + 2;
            int y = top + 2;
            g.pose().pushPose();
            g.pose().translate(0, 0, 300);
            g.fill(x + 1, y + 1, x + 17, y + 17, HIGHLIGHT_FILL);
            frame(g, x, y, x + 18, y + 18, HIGHLIGHT_BORDER);
            g.pose().popPose();
        }
    }

    public static void frame(GuiGraphics g, int x1, int y1, int x2, int y2, int color) {
        g.fill(x1, y1, x2, y1 + 1, color);
        g.fill(x1, y2 - 1, x2, y2, color);
        g.fill(x1, y1, x1 + 1, y2, color);
        g.fill(x2 - 1, y1, x2, y2, color);
    }
}
