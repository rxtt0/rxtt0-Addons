package cgtools;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/**
 * 9 Tastenbelegungen (Optionen -> Steuerung -> "CobbleGalaxy Tools").
 * Welche Taste: im Steuerungs-Menue. Welcher Befehl: mit /cgt key <nr> <befehl>.
 */
public final class Hotkeys {
    private Hotkeys() {}

    private static final KeyMapping[] KEYS = new KeyMapping[CgConfig.HOTKEY_COUNT];
    private static long lastSent = 0;

    public static void register() {
        for (int i = 0; i < KEYS.length; i++) {
            KEYS[i] = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                    "key.cgtools.cmd" + (i + 1),
                    InputConstants.Type.KEYSYM,
                    GLFW.GLFW_KEY_UNKNOWN,
                    "category.cgtools"));
        }
    }

    public static void tick(Minecraft mc) {
        for (int i = 0; i < KEYS.length; i++) {
            while (KEYS[i].consumeClick()) {
                run(mc, i);
            }
        }
    }

    public static String keyName(int index) {
        return KEYS[index].getTranslatedKeyMessage().getString();
    }

    private static void run(Minecraft mc, int index) {
        if (mc.player == null || mc.getConnection() == null) return;
        String cmd = CgConfig.get().hotkeys.get(index);
        if (cmd == null || cmd.isBlank()) {
            mc.player.displayClientMessage(Component.literal("Hotkey " + (index + 1)
                    + " ist noch nicht belegt. Nutze /cgt key " + (index + 1) + " <befehl>")
                    .withStyle(ChatFormatting.YELLOW), true);
            return;
        }
        // kleine Sperre gegen versehentliches Spammen (Spam-Kick vermeiden)
        long now = System.currentTimeMillis();
        if (now - lastSent < 500) return;
        lastSent = now;

        cmd = cmd.trim();
        if (cmd.startsWith("/")) {
            mc.getConnection().sendCommand(cmd.substring(1));
        } else {
            mc.getConnection().sendChat(cmd);
        }
    }
}
