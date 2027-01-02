package com.soulworld.douluo.client.hud;

import com.soulworld.douluo.SoulWorldMod;
import com.soulworld.douluo.client.DouluoCinematicEffects;
import com.soulworld.douluo.client.SoulWorldKeybinds;
import com.soulworld.douluo.core.cultivation.CultivationManager;
import com.soulworld.douluo.core.cultivation.ElementalCombatHelper;
import com.soulworld.douluo.core.cultivation.SoulDataHelper;
import com.soulworld.douluo.core.model.BeastAffinity;
import com.soulworld.douluo.core.model.MartialSoulEntry;
import com.soulworld.douluo.core.model.MartialSoulType;
import com.soulworld.douluo.core.model.PlayerSoulData;
import com.soulworld.douluo.core.model.SpiritRingData;
import com.soulworld.douluo.core.model.SpiritRingTier;
import com.soulworld.douluo.registry.ModItems;
import com.soulworld.douluo.registry.ModMobEffects;
import com.soulworld.douluo.skills.SkillDefinitions;
import com.soulworld.douluo.spiritsea.SpiritSeaManager;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

import java.util.EnumMap;
import java.util.Map;

public final class SoulHudOverlay {
    public static final Identifier LAYER_ID = Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "douluo_hud");
    public static final Identifier COMBAT_HUD_TEX = Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "textures/gui/douluo_combat_hud.png");
    public static final int TEX_SIZE = 512;

    private static final int[][] HEX_WEB_OFFSETS = {
            {-56, -16},
            {-48, -46},
            {-24, -64},
            {8, -66},
            {-90, -24},
            {-84, -56},
            {-60, -84},
            {-28, -98},
            {8, -100},
    };
    private static final int[] WEB_PARENT = {-1, -1, -1, -1, 0, 1, 1, 2, 3};

    private static final Map<MartialSoulType, ItemStack> ICON_CACHE = new EnumMap<>(MartialSoulType.class);
    private static String warningMessageKey = "";
    private static int warningTicks = 0;

    private static float prevPopupAnim = 0f;
    private static float popupAnim = 0f;

    public static void triggerSpiritSeaWarning(String key, float intensity) {
        warningMessageKey = key;
        warningTicks = 60;
    }

    public static void tickClient() {
        if (warningTicks > 0) {
            warningTicks--;
        }
        prevPopupAnim = popupAnim;
        Minecraft mc = Minecraft.getInstance();
        boolean shouldOpen = false;
        if (mc.player != null && mc.player.isAlive()) {
            PlayerSoulData data = SoulDataHelper.get(mc.player);
            shouldOpen = data.isAwakened() && (data.getActiveSoul() != null || data.isDomainBranchMode());
        }
        float target = shouldOpen ? 1.0f : 0.0f;
        popupAnim += (target - popupAnim) * 0.30f;
        if (Math.abs(target - popupAnim) < 0.01f) {
            popupAnim = target;
        }
    }

    public static void registerGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.HOTBAR, LAYER_ID, SoulHudOverlay::render);
    }

    public static void onPreRenderVanillaLayer(RenderGuiLayerEvent.Pre event) {
        Identifier layer = event.getName();
        if (layer.equals(VanillaGuiLayers.PLAYER_HEALTH)
                || layer.equals(VanillaGuiLayers.ARMOR_LEVEL)
                || layer.equals(VanillaGuiLayers.FOOD_LEVEL)
                || layer.equals(VanillaGuiLayers.AIR_LEVEL)) {
            event.setCanceled(true);
        }
    }

    private static ItemStack getSoulIcon(MartialSoulType type) {
        return ICON_CACHE.computeIfAbsent(type, t -> new ItemStack(ModItems.getSoulWeaponItem(t)));
    }

    private static void blitHud(GuiGraphics gg, int x, int y, int drawW, int drawH, int u, int v, int rw, int rh) {
        gg.blit(RenderPipelines.GUI_TEXTURED, COMBAT_HUD_TEX, x, y, (float) u, (float) v, drawW, drawH, rw, rh, TEX_SIZE, TEX_SIZE);
    }

    private static void render(GuiGraphics gg, DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.player.isSpectator()) return;

        Player player = mc.player;
        PlayerSoulData data = SoulDataHelper.get(player);
        Font font = mc.font;
        int sw = gg.guiWidth();
        int sh = gg.guiHeight();
        float pt = deltaTracker.getGameTimeDeltaPartialTick(false);

        DouluoCinematicEffects.renderImpactFlash(gg, sw, sh);

        if (data.isInSpiritSea()) {
            renderSpiritSeaBanner(gg, font, data, sw, sh);
        } else if (data.isAwakened() && data.isMeditating()) {
            boolean inParkour = mc.level != null && mc.level.dimension().equals(SpiritSeaManager.SPIRIT_SEA_LEVEL);
            Component medText = Component.translatable(inParkour
                    ? "hud.soulworld.meditate_parkour_bar"
                    : "hud.soulworld.meditate_sit_bar");
            int mw = font.width(medText);
            DouluoUiArt.drawPillBadge(gg, sw / 2 - mw / 2 - 10, 8, mw + 20, 15, 0xD8081B24,
                    inParkour ? 0xFF38BDF8 : DouluoUiArt.EXP_TOP);
            gg.drawCenteredString(font, medText, sw / 2, 12, inParkour ? 0xFFE0F2FE : 0xFFA7F3D0);
        }

        renderImage3CombatHud(gg, font, player, data, sw, sh);

        if (data.isAwakened()) {
            renderBottomRightHexNetwork(gg, font, mc, data, sw, sh, pt);
        }
    }

    private static void renderSpiritSeaBanner(GuiGraphics gg, Font font, PlayerSoulData data, int sw, int sh) {
        String title = Component.translatable("hud.soulworld.spirit_sea_active",
                data.getSpiritSeaSession().targetBeastName(),
                data.getSpiritSeaSession().targetAgeYears()).getString();
        int tw = font.width(title);
        int bw = tw + 34;
        int bx = sw / 2 - bw / 2;
        DouluoUiArt.drawCelestialPanel(gg, bx, 6, bw, 22, 0xFF38BDF8);
        DouluoUiArt.drawSpiritRingOrb(gg, bx + 6, 10, 14, SpiritRingTier.fromYears(data.getSpiritSeaSession().targetAgeYears()), true);
        gg.drawString(font, title, bx + 24, 13, 0xFFE0F2FE, true);

        if (warningTicks > 0) {
            float pulse = 0.55f + 0.45f * (float) Math.sin(warningTicks * 0.45f);
            int alpha = Math.clamp(Math.round(Math.min(155, warningTicks * 4) * pulse), 20, 165);
            int edge = (alpha << 24) | 0xF43F5E;
            int soft = ((alpha / 2) << 24) | 0xF43F5E;
            gg.fill(0, 0, sw, 6, edge);
            gg.fill(0, sh - 6, sw, sh, edge);
            gg.fill(0, 6, 6, sh - 6, edge);
            gg.fill(sw - 6, 6, sw, sh - 6, edge);
            gg.fill(6, 6, sw - 6, 11, soft);
            gg.fill(6, sh - 11, sw - 6, sh - 6, soft);

            Component warn = Component.translatable(warningMessageKey);
            int ww = font.width(warn);
            DouluoUiArt.drawPillBadge(gg, sw / 2 - ww / 2 - 12, 32, ww + 24, 16, 0xDD3B0A18, DouluoUiArt.DANGER_ROSE);
            gg.drawString(font, warn, sw / 2 - ww / 2, 36, 0xFFFFE4E8, true);
        }
    }

    private static void renderImage3CombatHud(GuiGraphics gg, Font font, Player player, PlayerSoulData data, int sw, int sh) {
        int cx = sw / 2;
        int topRowY = sh - 63;
        int botRowY = sh - 50;
        int leftX = cx - 94;
        int rightX = cx + 12;

        float hp = Math.max(0f, player.getHealth());
        float maxHp = Math.max(1f, player.getMaxHealth());
        drawCombatBar(gg, font, leftX, topRowY, Math.clamp(hp / maxHp, 0.0, 1.0), 0, 0,
                Math.round(hp) + "/" + Math.round(maxHp));

        double sp = data.isAwakened() ? data.getSpiritPower() : 0;
        double maxSp = data.isAwakened() ? Math.max(1.0, data.getMaxSpiritPower()) : 100.0;
        int hlFillV = data.getActiveSoul() != null ? 32 : 16;
        String hlText = data.isAwakened() ? ((int) Math.round(sp) + "/" + (int) Math.round(maxSp)) : "—";
        drawCombatBar(gg, font, leftX, botRowY, Math.clamp(sp / maxSp, 0.0, 1.0), hlFillV, 28, hlText);

        int food = player.getFoodData().getFoodLevel();
        drawCombatBar(gg, font, rightX, topRowY, Math.clamp(food / 20.0, 0.0, 1.0), 48, 56, String.valueOf(food));

        double mp = data.isAwakened() ? data.getMentalPower() : 0;
        double maxMp = data.isAwakened() ? Math.max(1.0, data.getMaxMentalPower()) : 100.0;
        String mpText = data.isAwakened() ? ((int) Math.round(mp) + "/" + (int) Math.round(maxMp)) : "—";
        drawCombatBar(gg, font, rightX, botRowY, Math.clamp(mp / maxMp, 0.0, 1.0), 64, 112, mpText);

        int sideX = leftX - 54;
        if (sideX >= 4) {
            int armor = player.getArmorValue();
            double armorPct = Math.clamp(armor / Math.max(20.0, armor), 0.0, 1.0);
            drawMiniBar(gg, font, sideX, topRowY + 1, armorPct, 80, 84, String.valueOf(armor));

            if (data.isAwakened()) {
                double req = Math.max(1.0, CultivationManager.getExpRequiredForLevel(data.getLevel()));
                boolean bottleneck = CultivationManager.isBottlenecked(data);
                double tvPct = bottleneck ? 1.0 : Math.clamp(data.getCultivationExp() / req, 0.0, 1.0);
                String tvStr = bottleneck ? "MAX" : ((int) Math.round(tvPct * 100) + "%");
                drawMiniBar(gg, font, sideX, botRowY + 1, tvPct, 96, -1, tvStr);
            }
        }

        if (player.getAirSupply() < player.getMaxAirSupply()) {
            int o2 = Math.max(0, (int) Math.round((player.getAirSupply() * 100.0) / Math.max(1, player.getMaxAirSupply())));
            gg.drawString(font, "O2 " + o2 + "%", rightX + 86, topRowY + 2, 0xFF7DD3FC, true);
        }

        MartialSoulEntry active = data.getActiveSoul();
        MartialSoulEntry displaySoul = active != null ? active : data.getPrimarySoul();
        boolean isLit = active != null;
        int diamX = cx - 14;
        int diamY = topRowY - 2;
        blitHud(gg, diamX, diamY, 28, 28, isLit ? 68 : 0, 80, 64, 64);

        if (displaySoul != null) {
            if (!displaySoul.rings().isEmpty()) {
                SpiritRingTier topTier = displaySoul.rings().get(displaySoul.rings().size() - 1).tier();
                DouluoUiArt.drawSpiritRingOrb(gg, cx - 8, diamY + 6, 16, topTier, true);
            } else {
                DouluoUiArt.drawSpiritRingOrb(gg, cx - 8, diamY + 6, 16, null, false);
                gg.pose().pushMatrix();
                gg.pose().translate(cx - 5f, diamY + 9f);
                gg.pose().scale(0.625f, 0.625f);
                gg.renderItem(getSoulIcon(displaySoul.type()), 0, 0);
                gg.pose().popMatrix();
            }
        } else {
            gg.drawCenteredString(font, "0", cx, diamY + 10, 0xFFCBD5E1);
        }

        int lv = data.isAwakened() ? data.getLevel() : 0;
        String rankName = Component.translatable(CultivationManager.getRealmTranslationKey(lv)).getString();
        String rankLine = "[" + lv + "] " + rankName;
        int lineW = font.width(rankLine);
        float textScale = lineW > 110 ? 0.72f : 0.80f;
        int rankCol = lv >= 90 ? 0xFFFDE047 : (lv >= 70 ? 0xFF7DD3FC : 0xFFF1F5F9);
        gg.pose().pushMatrix();
        gg.pose().translate((float) cx, (float) (diamY - 10));
        gg.pose().scale(textScale, textScale);
        gg.drawCenteredString(font, rankLine, 0, 0, rankCol);
        gg.pose().popMatrix();
    }

    private static void drawCombatBar(GuiGraphics gg, Font font, int x, int y, double pct,
                                      int fillV, int iconU, String valueText) {

        blitHud(gg, x, y, 82, 12, 0, 0, 164, 24);
        int fillW = (int) Math.round(72.0 * Math.clamp(pct, 0.0, 1.0));
        if (fillW > 0) {
            int rw = Math.max(1, fillW * 2);
            blitHud(gg, x + 5, y + 3, fillW, 6, 200, fillV, Math.min(144, rw), 12);
        }
        if (iconU >= 0) {
            blitHud(gg, x + 5, y + 1, 10, 10, iconU, 152, 24, 24);
        }
        int tw = font.width(valueText);
        float scale = 0.74f;
        float textX = x + 46f - (tw * scale) * 0.5f;
        gg.pose().pushMatrix();
        gg.pose().translate(textX, y + 3.1f);
        gg.pose().scale(scale, scale);
        gg.drawString(font, valueText, 0, 0, 0xFFFFFFFF, true);
        gg.pose().popMatrix();
    }

    private static void drawMiniBar(GuiGraphics gg, Font font, int x, int y, double pct,
                                    int fillV, int iconU, String valueText) {

        blitHud(gg, x, y, 50, 10, 0, 28, 100, 20);
        int fillW = (int) Math.round(42.0 * Math.clamp(pct, 0.0, 1.0));
        if (fillW > 0) {
            int rw = Math.max(1, fillW * 2);
            blitHud(gg, x + 4, y + 2, fillW, 6, 200, fillV, Math.min(84, rw), 12);
        }
        if (iconU >= 0) {
            blitHud(gg, x + 3, y + 1, 8, 8, iconU, 152, 24, 24);
        }
        int tw = font.width(valueText);
        float scale = 0.68f;
        float tx = iconU >= 0 ? (x + 29f - (tw * scale) * 0.5f) : (x + 25f - (tw * scale) * 0.5f);
        gg.pose().pushMatrix();
        gg.pose().translate(tx, y + 2.3f);
        gg.pose().scale(scale, scale);
        gg.drawString(font, valueText, 0, 0, 0xFFFFFFFF, true);
        gg.pose().popMatrix();
    }

    private static void renderBottomRightHexNetwork(GuiGraphics gg, Font font, Minecraft mc,
                                                    PlayerSoulData data, int sw, int sh, float pt) {
        int heroSize = 58;
        int anchorCx = sw - 38;
        int anchorCy = sh - 54;
        int heroX = anchorCx - heroSize / 2;
        int heroY = anchorCy - heroSize / 2;

        MartialSoulEntry active = data.getActiveSoul();
        MartialSoulEntry displaySoul = active != null ? active : data.getPrimarySoul();
        boolean skillMode = data.isSkillBarMode();
        boolean domainBranch = data.isDomainBranchMode() && data.isDeathGodDomainUnlocked();
        boolean litHero = active != null || skillMode;

        float rawAnim = Mth.clamp(Mth.lerp(pt, prevPopupAnim, popupAnim), 0f, 1f);
        float c1 = 1.35f;
        float c3 = c1 + 1.0f;
        float spring = rawAnim <= 0.001f ? 0f
                : (rawAnim >= 0.999f ? 1f : (float) (1.0 + c3 * Math.pow(rawAnim - 1.0, 3) + c1 * Math.pow(rawAnim - 1.0, 2)));

        if (spring > 0.02f && domainBranch) {
            long now = mc.level != null ? mc.level.getGameTime() : 0L;
            int selectedIdx = SoulWorldKeybinds.getSelectedSkillSlot();
            int holdingSlot = SoulWorldKeybinds.getHoldingSkillSlot();
            int holdTicks = SoulWorldKeybinds.getHoldingTicks();
            boolean domainActive = mc.player != null && mc.player.hasEffect(ModMobEffects.DEATH_GOD_DOMAIN);

            int[] off = HEX_WEB_OFFSETS[0];
            int nodeCx = Math.round(Mth.lerp(spring, anchorCx, anchorCx + off[0]));
            int nodeCy = Math.round(Mth.lerp(spring, anchorCy, anchorCy + off[1]));
            float lineP = Math.min(1.0f, rawAnim * 1.25f);
            boolean isHolding = (holdingSlot == 0);
            boolean isSelected = isHolding || (selectedIdx == 0);

            drawEnergyWebLine(gg, anchorCx, anchorCy, nodeCx, nodeCy,
                    (isHolding && holdTicks >= 60) ? 0xFFFDE047 : 0xFFDC2626, lineP);

            int nodeSize = 28;
            int nx = nodeCx - nodeSize / 2;
            int ny = nodeCy - nodeSize / 2;
            blitHud(gg, nx, ny, nodeSize, nodeSize, (isSelected || domainActive) ? 176 : 104, 190, 64, 64);

            if (isHolding) {
                int rimCol = holdTicks >= 60 ? 0xFFFDE047 : 0xFFEF4444;
                int pulseAlpha = 135 + (int) Math.round(115 * Math.abs(Math.sin((holdTicks + pt) * 0.35)));
                gg.renderOutline(nx - 1, ny - 1, nodeSize + 2, nodeSize + 2, (pulseAlpha << 24) | (rimCol & 0x00FFFFFF));
            } else if (domainActive) {
                gg.renderOutline(nx - 1, ny - 1, nodeSize + 2, nodeSize + 2, 0xCCEF4444);
            }

            blitHud(gg, nx + 5, ny + 5, 18, 18, 0, 348, 40, 40);
            gg.fill(nx + 8, ny + nodeSize - 4, nx + nodeSize - 8, ny + nodeSize - 2, 0xFFE11D48);

            long readyAt = data.getSkillCooldowns().getOrDefault("branch_domain_0", 0L);
            boolean onCd = !domainActive && now < readyAt;
            if (onCd) {
                gg.fill(nx + 5, ny + 5, nx + nodeSize - 5, ny + nodeSize - 5, 0xAA060A14);
                String secStr = (int) Math.ceil((readyAt - now) / 20.0) + "s";
                gg.drawCenteredString(font, secStr, nodeCx, nodeCy - 4, 0xFFFF8096);
            } else if (isHolding) {
                float chargePct = Math.clamp(holdTicks / 60.0f, 0.0f, 1.0f);
                int barW = Math.round((nodeSize - 10) * chargePct);
                gg.fill(nx + 5, ny + nodeSize - 6, nx + 5 + barW, ny + nodeSize - 4,
                        chargePct >= 1.0f ? 0xFFFDE047 : 0xFFEF4444);
            }

            gg.drawString(font, "1", nx + 2, ny + 1, isSelected ? 0xFFFDE047 : 0xFFF1F5F9, true);

            if (rawAnim > 0.7f) {
                String sName = Component.translatable("branch.soulworld.death_god_domain").getString();
                String tag;
                if (domainActive) {
                    tag = Component.translatable("hud.soulworld.domain_active_hint", sName).getString();
                } else if (isHolding && holdTicks >= 60) {
                    tag = Component.translatable("hud.soulworld.domain_charged", sName).getString();
                } else if (isHolding) {
                    tag = Component.translatable("hud.soulworld.domain_charging",
                            sName, String.format(java.util.Locale.ROOT, "%.1f", holdTicks / 20.0f)).getString();
                } else {
                    tag = Component.translatable("hud.soulworld.domain_idle_hint", sName).getString();
                }
                int pw = font.width(tag) + 10;
                int px = Math.max(4, sw - pw - 10);
                int py = Math.max(24, anchorCy - 124);
                int border = (isHolding && holdTicks >= 60) ? 0xFFFDE047 : 0xFFEF4444;
                DouluoUiArt.drawPillBadge(gg, px, py, pw, 13, 0xE218070B, border);
                gg.drawString(font, tag, px + 5, py + 3,
                        (isHolding && holdTicks >= 60) ? 0xFFFDE047 : 0xFFFFE4E6, true);
            }
        } else if (spring > 0.02f && displaySoul != null) {
            MartialSoulEntry skillSoul = active != null ? active : displaySoul;
            int ringCount = Math.min(HEX_WEB_OFFSETS.length, skillSoul.rings().size());

            if (ringCount > 0) {
                int selectedIdx = SoulWorldKeybinds.getSelectedSkillSlot();
                long now = mc.level != null ? mc.level.getGameTime() : 0L;

                float lineP = Math.min(1.0f, rawAnim * 1.25f);
                int[] nodeX = new int[ringCount];
                int[] nodeY = new int[ringCount];
                for (int i = 0; i < ringCount; i++) {
                    int[] off = HEX_WEB_OFFSETS[i];
                    nodeX[i] = Math.round(Mth.lerp(spring, anchorCx, anchorCx + off[0]));
                    nodeY[i] = Math.round(Mth.lerp(spring, anchorCy, anchorCy + off[1]));
                }
                for (int i = 0; i < ringCount; i++) {
                    int parent = WEB_PARENT[i];
                    int px = (parent >= 0 && parent < ringCount) ? nodeX[parent] : anchorCx;
                    int py = (parent >= 0 && parent < ringCount) ? nodeY[parent] : anchorCy;
                    boolean nodeActive = skillMode && (i == selectedIdx);
                    int lineCol = nodeActive ? 0xFFFDE047 : 0xFF38BDF8;
                    drawEnergyWebLine(gg, px, py, nodeX[i], nodeY[i], lineCol, lineP);
                    if (i > 0 && ((i <= 3 && i - 1 >= 0) || (i >= 5 && i <= 8))) {
                        drawEnergyWebLine(gg, nodeX[i - 1], nodeY[i - 1], nodeX[i], nodeY[i], 0xFF22D3EE, lineP * 0.65f);
                    }
                }

                int nodeSize = 28;
                int holdingSlot = SoulWorldKeybinds.getHoldingSkillSlot();
                int holdTicks = SoulWorldKeybinds.getHoldingTicks();
                for (int i = 0; i < ringCount; i++) {
                    int nx = nodeX[i] - nodeSize / 2;
                    int ny = nodeY[i] - nodeSize / 2;
                    boolean isHolding = (i == holdingSlot);
                    boolean isSelected = isHolding || (skillMode && (i == selectedIdx));
                    int hexU = isSelected ? 176 : 104;
                    blitHud(gg, nx, ny, nodeSize, nodeSize, hexU, 190, 64, 64);

                    if (isHolding) {
                        int pulseAlpha = 110 + (int) Math.round(90 * Math.abs(Math.sin((holdTicks + pt) * 0.35)));
                        gg.renderOutline(nx - 1, ny - 1, nodeSize + 2, nodeSize + 2, (pulseAlpha << 24) | 0xFDE047);
                    }

                    SpiritRingData ringData = skillSoul.rings().get(i);
                    SkillDefinitions.SkillSpec spec = SkillDefinitions.resolveForRing(skillSoul.type(), ringData, i);
                    if (spec != null) {
                        gg.blit(RenderPipelines.GUI_TEXTURED, spec.iconTexture(),
                                nx + 5, ny + 5, 0f, 0f, 18, 18, 64, 64, 64, 64);
                    }

                    SpiritRingTier tier = ringData.tier();
                    int tierCol = DouluoUiArt.tierAccentColor(tier);
                    gg.fill(nx + 8, ny + nodeSize - 4, nx + nodeSize - 8, ny + nodeSize - 2, tierCol);
                    BeastAffinity elem = ringData.affinity();
                    gg.fill(nx + 5, ny + nodeSize - 4, nx + 7, ny + nodeSize - 2, elem.primaryColor());

                    boolean onCd = false;
                    boolean lowSp = false;
                    if (spec != null) {
                        String cdKey = skillSoul.type().id() + "_" + i;
                        long readyAt = data.getSkillCooldowns().getOrDefault(cdKey, 0L);
                        if (now < readyAt) {
                            onCd = true;
                            long rem = readyAt - now;
                            gg.fill(nx + 5, ny + 5, nx + nodeSize - 5, ny + nodeSize - 5, 0xAA060A14);
                            String secStr = (int) Math.ceil(rem / 20.0) + "s";
                            gg.drawCenteredString(font, secStr, nodeX[i], nodeY[i] - 4, 0xFFFF8096);
                        } else if (data.getSpiritPower() < spec.spiritCost()) {
                            lowSp = true;
                            gg.fill(nx + 5, ny + 5, nx + nodeSize - 5, ny + nodeSize - 5, 0x661E3A8A);
                        }
                    }

                    gg.drawString(font, String.valueOf(i + 1), nx + 2, ny + 1,
                            isSelected ? 0xFFFDE047 : 0xFFF1F5F9, true);

                    if (isSelected && spec != null && rawAnim > 0.7f) {
                        String sName = Component.translatable(spec.translationKey()).getString();
                        String elemName = Component.translatable(elem.elementTranslationKey()).getString();
                        int resTier = ElementalCombatHelper.resonanceTier(skillSoul, elem);
                        String resTag = resTier > 0 ? " (C" + resTier + ")" : "";
                        String tag = isHolding
                                ? Component.translatable("hud.soulworld.holding_skill", (i + 1), sName).getString()
                                : "[" + (i + 1) + "] " + sName + " [" + elemName + resTag + "] · " + (int) spec.spiritCost() + " HL";
                        int pw = font.width(tag) + 10;
                        int px = Math.max(4, sw - pw - 10);
                        int py = Math.max(24, anchorCy - 124);
                        int border = isHolding ? 0xFFFDE047 : (onCd ? 0xFFF43F5E : (lowSp ? 0xFF38BDF8 : elem.primaryColor()));
                        DouluoUiArt.drawPillBadge(gg, px, py, pw, 13, 0xE20A1020, border);
                        gg.drawString(font, tag, px + 5, py + 3, isHolding ? 0xFFFDE047 : 0xFFF8FAFC, true);
                    }
                }
            } else if (rawAnim > 0.7f) {
                String noRing = Component.translatable("hud.soulworld.no_rings_yet").getString();
                int pw = font.width(noRing) + 12;
                int bx = heroX - 6 - pw;
                DouluoUiArt.drawPillBadge(gg, bx, anchorCy - 7, pw, 14, 0xCC0A1020, 0xFF64748B);
                gg.drawString(font, noRing, bx + 6, anchorCy - 4, 0xFFCBD5E1, true);
            }
        }

        if (data.getMartialSouls().size() >= 2) {
            int swSize = 20;
            int swCx = anchorCx;
            int swCy = anchorCy + 38;
            drawEnergyWebLine(gg, anchorCx, anchorCy + 26, swCx, swCy - 8, 0xFFFDE047, 0.95f);
            blitHud(gg, swCx - swSize / 2, swCy - swSize / 2, swSize, swSize, 176, 190, 64, 64);
            blitHud(gg, swCx - 6, swCy - 6, 12, 12, 88, 348, 40, 40);
            String keyLabel = "[" + SoulWorldKeybinds.SWITCH_SOUL.getTranslatedKeyMessage().getString().toUpperCase() + "]";
            int kw = font.width(keyLabel);
            gg.drawString(font, keyLabel, swCx - swSize / 2 - kw - 3, swCy - 4, 0xFFFDE047, true);
        }

        blitHud(gg, heroX, heroY, heroSize, heroSize, 0, 190, 96, 96);

        if (displaySoul != null) {
            if (!displaySoul.rings().isEmpty()) {
                SpiritRingTier topTier = displaySoul.rings().get(displaySoul.rings().size() - 1).tier();
                DouluoUiArt.drawSpiritRingOrb(gg, anchorCx - 14, anchorCy - 14, 28, topTier, true);
            } else {
                DouluoUiArt.drawSpiritRingOrb(gg, anchorCx - 14, anchorCy - 14, 28, null, false);
            }
            gg.pose().pushMatrix();
            gg.pose().translate(anchorCx - 9f, anchorCy - 9f);
            gg.pose().scale(1.125f, 1.125f);
            gg.renderItem(getSoulIcon(displaySoul.type()), 0, 0);
            gg.pose().popMatrix();
        }

        String rKey = SoulWorldKeybinds.TOGGLE_SKILL_MODE.getTranslatedKeyMessage().getString().toUpperCase();
        String xKey = SoulWorldKeybinds.TOGGLE_DOMAIN_BRANCH.getTranslatedKeyMessage().getString().toUpperCase();
        String kKey = SoulWorldKeybinds.TOGGLE_SOUL.getTranslatedKeyMessage().getString().toUpperCase();
        String crown;
        if (data.isDeathGodDomainUnlocked()) {
            String rPart = (skillMode && !domainBranch) ? rKey + "·ON" : rKey;
            String xPart = domainBranch ? xKey + "·LV" : xKey;
            crown = rPart + "|" + xPart + "|" + kKey;
        } else {
            crown = (skillMode ? rKey + "·ON" : rKey) + " | " + kKey;
        }
        int cW = font.width(crown) + 8;
        DouluoUiArt.drawPillBadge(gg, anchorCx - cW / 2, heroY - 7, cW, 11,
                domainBranch ? 0xEE360910 : (skillMode ? 0xEE3A2808 : 0xCC0A1020),
                domainBranch ? 0xFFEF4444 : (skillMode ? 0xFFFDE047 : (litHero ? 0xFF38BDF8 : 0xFF4B6287)));
        gg.drawCenteredString(font, crown, anchorCx, heroY - 5,
                domainBranch ? 0xFFFFB4B8 : (skillMode ? 0xFFFDE047 : (litHero ? 0xFF7DD3FC : 0xFFCBD5E1)));

        if (active != null && (active.type().isToolSoul() || active.type() == MartialSoulType.BLUE_SILVER_GRASS)) {
            String cKey = SoulWorldKeybinds.SOUL_ACTION.getTranslatedKeyMessage().getString().toUpperCase();
            String label;
            int col;
            int border;
            if (active.type().isToolSoul()) {
                boolean thrown = data.isActiveSoulThrown();
                label = thrown
                        ? Component.translatable("hud.soulworld.tool_thrown_badge").getString()
                        : "[" + cKey + "] " + Component.translatable("hud.soulworld.tool_throw_badge").getString();
                col = thrown ? 0xFFFBBF24 : 0xFFE2E8F0;
                border = thrown ? 0xFFF59E0B : 0xFF60A5FA;
            } else {
                label = "[" + cKey + "] " + Component.translatable("hud.soulworld.vine_swing_badge").getString();
                col = 0xFF7DD3FC;
                border = 0xFF34D399;
            }
            int bw = font.width(label) + 8;
            int bx = heroX - bw - 4;
            int by = heroY + heroSize - 13;
            DouluoUiArt.drawPillBadge(gg, bx, by, bw, 11, 0xCC0A1020, border);
            gg.drawString(font, label, bx + 4, by + 2, col, true);
        }
    }

    private static void drawEnergyWebLine(GuiGraphics gg, int x0, int y0, int x1, int y1, int rgb, float intensity) {
        if (intensity <= 0.05f) return;
        int outerAlpha = Math.clamp(Math.round(95 * intensity), 10, 120);
        int coreAlpha = Math.clamp(Math.round(215 * intensity), 20, 235);
        int outerCol = (outerAlpha << 24) | (rgb & 0x00FFFFFF);
        int coreCol = (coreAlpha << 24) | 0xFFFFFF;

        int dx = x1 - x0;
        int dy = y1 - y0;
        int steps = Math.max(1, Math.max(Math.abs(dx), Math.abs(dy)));
        for (int s = 0; s <= steps; s++) {
            float t = s / (float) steps;
            int px = Math.round(x0 + dx * t);
            int py = Math.round(y0 + dy * t);
            gg.fill(px - 1, py - 1, px + 2, py + 2, outerCol);
            gg.fill(px, py, px + 1, py + 1, coreCol);
        }
    }

    private SoulHudOverlay() {}
}
