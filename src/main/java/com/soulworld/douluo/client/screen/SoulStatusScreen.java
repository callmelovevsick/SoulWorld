package com.soulworld.douluo.client.screen;

import com.soulworld.douluo.client.hud.DouluoUiArt;
import com.soulworld.douluo.core.cultivation.CultivationManager;
import com.soulworld.douluo.core.cultivation.ElementalCombatHelper;
import com.soulworld.douluo.core.cultivation.SoulDataHelper;
import com.soulworld.douluo.core.model.BeastAffinity;
import com.soulworld.douluo.core.model.MartialSoulEntry;
import com.soulworld.douluo.core.model.PlayerSoulData;
import com.soulworld.douluo.core.model.SpiritBoneSlot;
import com.soulworld.douluo.core.model.SpiritRingData;
import com.soulworld.douluo.menu.SoulStatusMenu;
import com.soulworld.douluo.network.ModNetworking;
import com.soulworld.douluo.registry.ModAttributes;
import com.soulworld.douluo.skills.SkillDefinitions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import java.util.List;

public class SoulStatusScreen extends AbstractContainerScreen<SoulStatusMenu> {
    public SoulStatusScreen(SoulStatusMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = 352;
        this.imageHeight = 224;
        this.inventoryLabelX = 8;
        this.inventoryLabelY = 117;
    }

    @Override
    protected void init() {
        super.init();
        this.titleLabelX = 14;
        this.titleLabelY = 8;
        this.addRenderableWidget(Button.builder(
                        Component.translatable("screen.soulworld.meditate_btn"),
                        btn -> {
                            ClientPacketDistributor.sendToServer(new ModNetworking.ToggleMeditatePayload());
                            this.onClose();
                        })
                .bounds(this.leftPos + 114, this.topPos + 4, 56, 14)
                .build());
    }

    @Override
    public void render(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
        super.render(gg, mouseX, mouseY, partialTick);
        renderTooltip(gg, mouseX, mouseY);
        renderEmptyBoneTooltip(gg, mouseX, mouseY);
    }

    private void renderEmptyBoneTooltip(GuiGraphics gg, int mouseX, int mouseY) {
        if (this.hoveredSlot != null && this.hoveredSlot.index < 7 && !this.hoveredSlot.hasItem()) {
            SpiritBoneSlot boneSlot = SpiritBoneSlot.values()[this.hoveredSlot.index];
            Component label = Component.translatable(boneSlot.translationKey());
            gg.setComponentTooltipForNextFrame(this.font, List.of(
                    label,
                    Component.translatable("screen.soulworld.bones_hint")
            ), mouseX, mouseY);
        }
    }

    @Override
    protected void renderBg(GuiGraphics gg, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;

        Player player = Minecraft.getInstance().player;
        PlayerSoulData data = player != null ? SoulDataHelper.get(player) : null;
        MartialSoulEntry active = data != null ? data.getActiveSoul() : null;
        MartialSoulEntry display = active != null ? active : (data != null ? data.getPrimarySoul() : null);
        int windowAccent = active != null ? (active.type().themeColor() | 0xFF000000) : DouluoUiArt.GOLD_MID;

        DouluoUiArt.drawCelestialPanel(gg, x, y, imageWidth, imageHeight, windowAccent);

        int px = x + 68;
        int py = y + 20;
        int pw = 102;
        int ph = 93;
        DouluoUiArt.drawGlassCard(gg, px, py, pw, ph, DouluoUiArt.GOLD_MID);

        gg.fillGradient(px + 10, py + ph - 18, px + pw - 10, py + ph - 4, 0x00000000, (windowAccent & 0x00FFFFFF) | 0x44000000);
        gg.renderOutline(px + 2, py + 2, pw - 4, ph - 4, 0x33F8DC88);

        if (player != null) {
            InventoryScreen.renderEntityInInventoryFollowsMouse(
                    gg, px + 2, py + 2, px + pw - 2, py + ph - 2,
                    34, 0.0625f, mouseX, mouseY, player);
        }

        for (Slot slot : this.menu.slots) {
            int sx = x + slot.x - 1;
            int sy = y + slot.y - 1;
            boolean isBone = slot.index < 7;
            if (isBone) {
                boolean occupied = slot.hasItem();
                gg.fillGradient(sx, sy, sx + 18, sy + 18,
                        occupied ? 0xEE2A1F0A : 0xEE11192E,
                        occupied ? 0xEE181208 : 0xEE090E1C);
                gg.renderOutline(sx, sy, 18, 18, occupied ? DouluoUiArt.GOLD_BRIGHT : DouluoUiArt.GOLD_MUTED);
                if (!occupied) {
                    DouluoUiArt.drawBoneSilhouette(gg, sx + 1, sy + 1, 16, slot.index);
                }
            } else {
                gg.fill(sx, sy, sx + 18, sy + 18, 0xCC0A0F1D);
                gg.renderOutline(sx, sy, 18, 18, 0x88334466);
            }
        }

        int rx = x + 178;
        int ry = y + 10;
        int rw = 164;
        int rh = 204;
        DouluoUiArt.drawGlassCard(gg, rx, ry, rw, rh, 0x88476A96);

        if (player == null || data == null) return;

        if (!data.isAwakened()) {
            gg.drawWordWrap(font, Component.translatable("message.soulworld.not_awakened"),
                    rx + 10, ry + 14, rw - 20, 0xFFFF8585);
            return;
        }

        String lvStr = "Lv." + data.getLevel();
        int lvW = font.width(lvStr) + 8;
        DouluoUiArt.drawPillBadge(gg, rx + 8, ry + 7, lvW, 11, 0xCC2A1F0A, DouluoUiArt.GOLD_BRIGHT);
        gg.drawString(font, lvStr, rx + 12, ry + 9, DouluoUiArt.GOLD_BRIGHT, true);

        String realm = Component.translatable(CultivationManager.getRealmTranslationKey(data.getLevel())).getString();
        gg.drawString(font, font.plainSubstrByWidth(realm, rw - lvW - 20),
                rx + 12 + lvW, ry + 9, DouluoUiArt.TEXT_PRIMARY, true);

        gg.drawString(font, Component.translatable("screen.soulworld.innate", data.getInnateSpiritPower()),
                rx + 8, ry + 21, 0xFF7DD3FC, false);
        DouluoUiArt.drawLotusDivider(gg, rx + 8, ry + 30, rw - 16);

        if (display != null) {
            String soulTitle = Component.translatable(display.type().translationKey()).getString();
            int themeCol = display.type().themeColor() | 0xFF000000;
            gg.fill(rx + 8, ry + 43, rx + 12, ry + 47, themeCol);
            gg.drawString(font, font.plainSubstrByWidth(soulTitle, rw - 44), rx + 15, ry + 41, themeCol, true);
            String cnt = display.rings().size() + "/9";
            gg.drawString(font, cnt, rx + rw - 8 - font.width(cnt), ry + 41, DouluoUiArt.GOLD_BRIGHT, true);

            int ringY = ry + 53;
            for (int i = 0; i < 9; i++) {
                int rowY = ringY + i * 10;
                if (i < display.rings().size()) {
                    SpiritRingData r = display.rings().get(i);
                    DouluoUiArt.drawSpiritRingOrb(gg, rx + 7, rowY - 1, 10, r.tier(), true);
                    String yearTag = DouluoUiArt.formatYearsCompact(r.ageYears());
                    SkillDefinitions.SkillSpec spec = SkillDefinitions.resolveForRing(display.type(), r, i);
                    String skillName = Component.translatable(spec != null ? spec.translationKey() : display.type().skillTranslationKey(i)).getString();
                    BeastAffinity aff = r.affinity();
                    String line = font.plainSubstrByWidth(yearTag + " · " + skillName, rw - 26);
                    int textCol = r.hasBeastVariantSkill() ? (aff.primaryColor() | 0xFF000000) : DouluoUiArt.TEXT_PRIMARY;
                    gg.drawString(font, line, rx + 19, rowY, textCol, false);
                } else if (i < 5) {

                    DouluoUiArt.drawSpiritRingOrb(gg, rx + 7, rowY - 1, 10, null, false);
                    gg.drawString(font, "—", rx + 20, rowY, 0x5564748B, false);
                }
            }
            BeastAffinity dom = ElementalCombatHelper.dominantAffinity(display);
            if (dom != null) {
                int resTier = ElementalCombatHelper.resonanceTier(display, dom);
                String domText = Component.translatable(dom.elementTranslationKey()).getString()
                        + (resTier > 0 ? " · C" + resTier : "");
                gg.drawString(font, domText, rx + rw - 8 - font.width(domText), ry + 21, dom.primaryColor() | 0xFF000000, false);
            }
        }

        int statY = ry + 146;
        DouluoUiArt.drawLotusDivider(gg, rx + 8, statY - 8, rw - 16);
        int col1 = rx + 8;
        int col2 = rx + 86;

        drawStatEntry(gg, col1, statY + 2, DouluoUiArt.STAT_HP, String.format("HP %.0f", player.getMaxHealth()), 0xFF6EE7B7);
        drawStatEntry(gg, col2, statY + 2, DouluoUiArt.STAT_ATK, String.format("ATK %.1f", player.getAttributeValue(Attributes.ATTACK_DAMAGE)), 0xFFFCA5A5);

        drawStatEntry(gg, col1, statY + 14, DouluoUiArt.STAT_ARM, String.format("ARM %.1f", player.getAttributeValue(Attributes.ARMOR)), 0xFF93C5FD);
        drawStatEntry(gg, col2, statY + 14, DouluoUiArt.STAT_PEN, String.format("PEN %.0f%%", player.getAttributeValue(ModAttributes.ARMOR_PENETRATION)), 0xFFFDE68A);

        drawStatEntry(gg, col1, statY + 26, DouluoUiArt.STAT_CRIT, String.format("CRIT %.0f%%", player.getAttributeValue(ModAttributes.CRIT_CHANCE)), 0xFFFBBF24);
        drawStatEntry(gg, col2, statY + 26, DouluoUiArt.STAT_CDMG, String.format("CDMG %.0f%%", player.getAttributeValue(ModAttributes.CRIT_DAMAGE)), 0xFFFB923C);

        drawStatEntry(gg, col1, statY + 38, DouluoUiArt.STAT_TRUE, String.format("TRUE %.1f", player.getAttributeValue(ModAttributes.TRUE_DAMAGE)), 0xFFC4B5FD);
        drawStatEntry(gg, col2, statY + 38, DouluoUiArt.STAT_DODGE, String.format("DGE %.0f%%", player.getAttributeValue(ModAttributes.DODGE_CHANCE)), 0xFF5EEAD4);
    }

    private void drawStatEntry(GuiGraphics gg, int x, int y, int iconIndex, String text, int color) {
        DouluoUiArt.drawStatIcon(gg, x, y - 1, 10, iconIndex);
        gg.drawString(font, text, x + 12, y, color, false);
    }

    @Override
    protected void renderLabels(GuiGraphics gg, int mouseX, int mouseY) {
        gg.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, DouluoUiArt.GOLD_BRIGHT, true);
        gg.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, DouluoUiArt.TEXT_SECONDARY, false);
    }
}
