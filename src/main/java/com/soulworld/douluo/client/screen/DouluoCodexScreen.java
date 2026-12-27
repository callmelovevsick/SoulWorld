package com.soulworld.douluo.client.screen;

import com.soulworld.douluo.client.hud.DouluoUiArt;
import com.soulworld.douluo.core.model.SpiritRingTier;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class DouluoCodexScreen extends Screen {
    private static final SpiritRingTier[] STEP_TIERS = {
            SpiritRingTier.WHITE, SpiritRingTier.YELLOW, SpiritRingTier.YELLOW,
            SpiritRingTier.PURPLE, SpiritRingTier.BLACK, SpiritRingTier.BLACK,
            SpiritRingTier.RED, SpiritRingTier.GOLD
    };

    public DouluoCodexScreen() {
        super(Component.translatable("screen.soulworld.codex_title"));
    }

    @Override
    protected void init() {
        int bw = 104;
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose())
                .bounds(this.width / 2 - bw / 2, this.height / 2 + 94, bw, 20).build());
    }

    @Override
    public void render(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
        super.render(gg, mouseX, mouseY, partialTick);
    }

    @Override
    public void renderBackground(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(gg, mouseX, mouseY, partialTick);
        int w = Math.min(368, this.width - 24);
        int h = 216;
        int x = (this.width - w) / 2;
        int y = (this.height - h) / 2 - 12;

        DouluoUiArt.drawCelestialPanel(gg, x, y, w, h, DouluoUiArt.GOLD_MID);
        gg.drawCenteredString(this.font, this.title, this.width / 2, y + 11, DouluoUiArt.GOLD_BRIGHT);
        DouluoUiArt.drawLotusDivider(gg, x + 22, y + 23, w - 44);

        DouluoUiArt.drawGlassCard(gg, x + 12, y + 36, w - 24, h - 48, 0x77334A6E);

        int ty = y + 43;
        int textW = w - 56;
        for (int i = 1; i <= 8; i++) {
            Component line = Component.translatable("codex.soulworld.line_" + i);
            boolean highlight = (i == 1 || i == 5 || i == 6);
            int col = highlight ? 0xFFFDE68A : DouluoUiArt.TEXT_PRIMARY;
            DouluoUiArt.drawSpiritRingOrb(gg, x + 18, ty - 1, 10, STEP_TIERS[i - 1], true);
            gg.drawWordWrap(this.font, line, x + 33, ty, textW, col);
            ty += this.font.wordWrapHeight(line, textW) + 5;
        }
    }
}
