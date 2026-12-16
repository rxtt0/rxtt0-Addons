package cgtools.mixin;

import cgtools.HudOverlay;
import cgtools.HuntManager;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hebt im Inventar (und allen Kisten-/Container-Ansichten) den verlangten Hunt-Ball hervor. */
@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin {

    @Inject(method = "renderSlot", at = @At("TAIL"))
    private void cgtools$highlightBall(GuiGraphics g, Slot slot, CallbackInfo ci) {
        if (!HuntManager.isRequiredBall(slot.getItem())) return;
        int x = slot.x;
        int y = slot.y;
        g.pose().pushPose();
        g.pose().translate(0, 0, 300);
        g.fill(x, y, x + 16, y + 16, HudOverlay.HIGHLIGHT_FILL);
        HudOverlay.frame(g, x - 1, y - 1, x + 17, y + 17, HudOverlay.HIGHLIGHT_BORDER);
        g.pose().popPose();
    }
}
