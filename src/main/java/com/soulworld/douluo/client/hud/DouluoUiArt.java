package com.soulworld.douluo.client.hud;

import com.soulworld.douluo.SoulWorldMod;
import com.soulworld.douluo.core.model.MartialSoulType;
import com.soulworld.douluo.core.model.SpiritRingTier;
import com.soulworld.douluo.skills.SkillDefinitions;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

public final class DouluoUiArt {
    public static final Identifier UI_ATLAS = Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "textures/gui/douluo_ui_atlas.png");
    public static final int ATLAS_W = 256;
    public static final int ATLAS_H = 128;

    public static final int SURFACE_DEEP = 0xEB090D1A;
    public static final int SURFACE_BASE = 0xEE0F1629;
    public static final int SURFACE_ELEVATED = 0xE618223C;
    public static final int SURFACE_WELL = 0xDD070B15;

    public static final int GOLD_BRIGHT = 0xFFF8DC88;
    public static final int GOLD_MID = 0xFFD9A74A;
    public static final int GOLD_MUTED = 0xFF7A5B24;
    public static final int BORDER_SUBTLE = 0x553B4E73;
    public static final int BORDER_INNER_GOLD = 0x44F8DC88;

    public static final int TEXT_PRIMARY = 0xFFF1F5F9;
    public static final int TEXT_SECONDARY = 0xFFCBD5E1;
    public static final int TEXT_MUTED = 0xFF94A3B8;

    public static final int SPIRIT_TOP = 0xFF38BDF8;
    public static final int SPIRIT_BOT = 0xFF0284C7;
    public static final int MENTAL_TOP = 0xFFC084FC;
    public static final int MENTAL_BOT = 0xFF7E22CE;
    public static final int EXP_TOP = 0xFF34D399;
    public static final int EXP_BOT = 0xFF059669;
    public static final int WARN_TOP = 0xFFFBBF24;
    public static final int WARN_BOT = 0xFFD97706;
    public static final int DANGER_ROSE = 0xFFF43F5E;

    public static final int SKILL_ICON_HAMMER = 0;
    public static final int SKILL_ICON_SHIELD = 1;
    public static final int SKILL_ICON_VINE = 2;
    public static final int SKILL_ICON_SWORD = 3;
    public static final int SKILL_ICON_CLAW = 4;
    public static final int SKILL_ICON_METEOR = 5;
    public static final int SKILL_ICON_DOMAIN = 6;
    public static final int SKILL_ICON_ULTIMATE = 7;

    public static final int STAT_HP = 0;
    public static final int STAT_ATK = 1;
    public static final int STAT_ARM = 2;
    public static final int STAT_PEN = 3;
    public static final int STAT_CRIT = 4;
    public static final int STAT_CDMG = 5;
    public static final int STAT_TRUE = 6;
    public static final int STAT_DODGE = 7;

    public static void blitSprite(GuiGraphics gg, int x, int y, int drawW, int drawH,
                                  int u, int v, int regionW, int regionH, int argb) {
        gg.blit(RenderPipelines.GUI_TEXTURED, UI_ATLAS, x, y, (float) u, (float) v,
                drawW, drawH, regionW, regionH, ATLAS_W, ATLAS_H, argb);
    }

    public static void drawCelestialPanel(GuiGraphics gg, int x, int y, int w, int h, int accentColor) {

        gg.fill(x + 2, y + 3, x + w + 3, y + h + 3, 0x55000000);
        gg.fill(x + 1, y + 1, x + w + 1, y + h + 1, 0x44000000);

        gg.fillGradient(x, y, x + w, y + h, SURFACE_DEEP, SURFACE_BASE);

        gg.fill(x + 2, y + 1, x + w - 2, y + 2, 0x33FFFFFF);
        int softAccent = (accentColor & 0x00FFFFFF) | 0x1E000000;
        gg.fillGradient(x + 1, y + 1, x + w - 1, y + Math.min(h - 1, 24), softAccent, 0x00000000);

        gg.renderOutline(x, y, w, h, (accentColor & 0x00FFFFFF) | 0xDD000000);
        gg.renderOutline(x + 2, y + 2, w - 4, h - 4, BORDER_INNER_GOLD);

        int cs = Math.min(12, Math.min(w / 3, h / 3));
        if (cs >= 8) {
            blitSprite(gg, x - 1, y - 1, cs, cs, 0, 0, 16, 16, 0xFFFFFFFF);
            blitSprite(gg, x + w - cs + 1, y - 1, cs, cs, 16, 0, 16, 16, 0xFFFFFFFF);
            blitSprite(gg, x - 1, y + h - cs + 1, cs, cs, 32, 0, 16, 16, 0xFFFFFFFF);
            blitSprite(gg, x + w - cs + 1, y + h - cs + 1, cs, cs, 48, 0, 16, 16, 0xFFFFFFFF);
        }
    }

    public static void drawGlassCard(GuiGraphics gg, int x, int y, int w, int h, int borderColor) {
        gg.fillGradient(x, y, x + w, y + h, SURFACE_WELL, SURFACE_ELEVATED);
        gg.fill(x + 1, y + 1, x + w - 1, y + 2, 0x1AFFFFFF);
        gg.renderOutline(x, y, w, h, borderColor);
    }

    public static void drawPillBadge(GuiGraphics gg, int x, int y, int w, int h, int bgCol, int borderCol) {
        gg.fill(x + 1, y, x + w - 1, y + h, bgCol);
        gg.fill(x, y + 1, x + w, y + h - 1, bgCol);
        gg.fill(x + 1, y, x + w - 1, y + 1, borderCol);
        gg.fill(x + 1, y + h - 1, x + w - 1, y + h, borderCol);
        gg.fill(x, y + 1, x + 1, y + h - 1, borderCol);
        gg.fill(x + w - 1, y + 1, x + w, y + h - 1, borderCol);
    }

    public static void drawCrestMedallion(GuiGraphics gg, int x, int y, int size, int auraTint, boolean active) {
        if (active) {
            int glow = (auraTint & 0x00FFFFFF) | 0x44000000;
            gg.fill(x + 2, y + 2, x + size - 2, y + size - 2, glow);
        }
        blitSprite(gg, x, y, size, size, 64, 0, 32, 32, active ? 0xFFFFFFFF : 0xFFAAB4C8);
    }

    public static void drawLotusDivider(GuiGraphics gg, int x, int y, int w) {
        gg.fill(x, y + 4, x + w, y + 5, 0x44D9A74A);
        int dw = Math.min(48, w);
        int dx = x + (w - dw) / 2;
        blitSprite(gg, dx, y, dw, 10, 160, 0, 48, 12, 0xFFFFFFFF);
    }

    public static void drawSpiritRingOrb(GuiGraphics gg, int x, int y, int size, SpiritRingTier tier, boolean unlocked) {
        if (!unlocked || tier == null) {
            blitSprite(gg, x, y, size, size, 112, 0, 16, 16, 0xCCFFFFFF);
            return;
        }
        if (tier == SpiritRingTier.BLACK) {

            blitSprite(gg, x, y, size, size, 128, 0, 16, 16, 0xFFFFFFFF);
            return;
        }
        if (tier == SpiritRingTier.RED || tier == SpiritRingTier.GOLD) {

            blitSprite(gg, x, y, size, size, 144, 0, 16, 16, tier.argb());
            return;
        }
        blitSprite(gg, x, y, size, size, 96, 0, 16, 16, tier.argb());
    }

    public static void drawSkillCategoryIcon(GuiGraphics gg, int x, int y, int size, int iconIndex, int tint) {
        int idx = Math.clamp(iconIndex, 0, 7);
        blitSprite(gg, x, y, size, size, idx * 16, 32, 16, 16, tint);
    }

    public static void drawBoneSilhouette(GuiGraphics gg, int x, int y, int size, int boneIndex) {
        int idx = Math.clamp(boneIndex, 0, 6);
        blitSprite(gg, x, y, size, size, idx * 16, 48, 16, 16, 0xDDFFFFFF);
    }

    public static void drawStatIcon(GuiGraphics gg, int x, int y, int size, int statIndex) {
        int idx = Math.clamp(statIndex, 0, 7);
        blitSprite(gg, x, y, size, size, idx * 16, 64, 16, 16, 0xFFFFFFFF);
    }

    public static int resolveSkillIcon(MartialSoulType soulType, SkillDefinitions.SkillSpec spec) {
        if (spec == null) return SKILL_ICON_DOMAIN;
        return switch (spec.kind()) {
            case MELEE_SLAM, ARMOR_BREAK_STRIKE, FALLING_PROJECTILE -> SKILL_ICON_HAMMER;
            case SHIELD_ROAR, ORBITING_GUARD -> SKILL_ICON_SHIELD;
            case ROOT_BIND, PARASITE_DOT, WEB_SNARE, PRISON_CAGE, CLEANSE_REGEN -> SKILL_ICON_VINE;
            case SWORD_RAIN -> SKILL_ICON_METEOR;
            case DOMAIN, AVATAR, GRAVITY_PRESSURE -> SKILL_ICON_DOMAIN;
            case ULTIMATE -> SKILL_ICON_ULTIMATE;
            case BUFF_COMBO -> soulType == MartialSoulType.WHITE_TIGER ? SKILL_ICON_CLAW
                    : (soulType == MartialSoulType.HAOTIAN_HAMMER ? SKILL_ICON_HAMMER : SKILL_ICON_DOMAIN);
            case WHIRLWIND, PIERCING_BEAM, CROSS_WAVE, BLINK_SLASH, DASH_SLASH,
                 PHANTOM_BLITZ, FROST_SPIKE_BURST, DARK_GOLD_REND ->
                    soulType == MartialSoulType.WHITE_TIGER ? SKILL_ICON_CLAW
                            : (soulType == MartialSoulType.BLUE_SILVER_GRASS ? SKILL_ICON_VINE : SKILL_ICON_SWORD);
            case VENOM_ERUPTION -> SKILL_ICON_VINE;
            case TITAN_GRAVITY_SLAM -> SKILL_ICON_HAMMER;
        };
    }

    public static void drawResourceBar(GuiGraphics gg, Font font, int x, int y, int w, int h,
                                       double pct, int colTop, int colBottom, String leftLabel, String rightLabel) {
        double clamped = Math.clamp(pct, 0.0, 1.0);

        gg.fill(x, y, x + w, y + h, 0xE6060A13);
        gg.renderOutline(x, y, w, h, 0x88334466);

        int innerW = w - 2;
        int fillW = (int) Math.round(innerW * clamped);
        if (fillW > 0) {
            gg.fillGradient(x + 1, y + 1, x + 1 + fillW, y + h - 1, colTop, colBottom);

            gg.fill(x + 1, y + 1, x + 1 + fillW, y + 2, 0x66FFFFFF);
            if (fillW < innerW && fillW > 2) {
                gg.fill(x + fillW, y + 1, x + 1 + fillW, y + h - 1, 0xAAFFFFFF);
            }
        }

        for (int s = 1; s <= 3; s++) {
            int tx = x + 1 + (innerW * s) / 4;
            gg.fill(tx, y + 2, tx + 1, y + h - 2, 0x2A000000);
        }

        int textY = y + Math.max(0, (h - 7) / 2);
        if (leftLabel != null && !leftLabel.isEmpty()) {
            gg.drawString(font, leftLabel, x + 4, textY, 0xFFFFFFFF, true);
        }
        if (rightLabel != null && !rightLabel.isEmpty()) {
            int rw = font.width(rightLabel);
            gg.drawString(font, rightLabel, x + w - rw - 4, textY, TEXT_PRIMARY, true);
        }
    }

    public static int tierAccentColor(SpiritRingTier tier) {
        if (tier == null) return 0xFF3B4A66;
        return tier == SpiritRingTier.BLACK ? 0xFFB85CFF : tier.argb();
    }

    public static String formatYearsCompact(int years) {
        if (years >= 1_000_000) return String.format("%.1fM", years / 1_000_000.0);
        if (years >= 10_000) return (years / 1000) + "k";
        if (years >= 1_000) return String.format("%.1fk", years / 1000.0);
        return years + "y";
    }

    private DouluoUiArt() {}
}
