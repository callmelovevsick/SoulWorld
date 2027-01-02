package com.soulworld.douluo.core.model;

import com.soulworld.douluo.SoulWorldMod;
import net.minecraft.resources.Identifier;

import java.util.Locale;

public enum BeastAffinity {
    VENOM("mandala_snake", "venom", "mandala", 0xFFA855F7, 0xFF7E22CE),
    SHADOW("ghost_tiger", "shadow", "ghost", 0xFF38BDF8, 0xFF0F172A),
    GRAVITY("titan_ape", "gravity", "titan", 0xFFF59E0B, 0xFF92400E),
    FROST("ice_scorpion", "frost", "ice", 0xFF67E8F9, 0xFF0284C7),
    DARK_GOLD("dark_golden_bear", "dark_gold", "bear", 0xFFFBBF24, 0xFF78350F);

    public enum Reaction {
        GLACIAL_SHATTER("glacial_shatter", 0xFF67E8F9),
        SOULROT_PHANTOM("soulrot_phantom", 0xFFC084FC),
        CORROSIVE_GOLD("corrosive_gold", 0xFFFBBF24),
        CRYO_CLEAVE("cryo_cleave", 0xFF38BDF8),
        ABYSSAL_CRUSH("abyssal_crush", 0xFFD97706),
        SOUL_FLUX("soul_flux", 0xFFF43F5E);

        private final String id;
        private final int colorArgb;

        Reaction(String id, int colorArgb) {
            this.id = id;
            this.colorArgb = colorArgb;
        }

        public String id() {
            return id;
        }

        public int colorArgb() {
            return colorArgb;
        }

        public String translationKey() {
            return "reaction.soulworld." + id;
        }
    }

    private final String beastId;
    private final Identifier beastEntityId;
    private final String elementId;
    private final String variantSuffix;
    private final int primaryColor;
    private final int secondaryColor;

    BeastAffinity(String beastId, String elementId, String variantSuffix, int primaryColor, int secondaryColor) {
        this.beastId = beastId;
        this.beastEntityId = Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, beastId);
        this.elementId = elementId;
        this.variantSuffix = variantSuffix;
        this.primaryColor = primaryColor;
        this.secondaryColor = secondaryColor;
    }

    public String beastId() {
        return beastId;
    }

    public Identifier beastEntityId() {
        return beastEntityId;
    }

    public String elementId() {
        return elementId;
    }

    public String variantSuffix() {
        return variantSuffix;
    }

    public int primaryColor() {
        return primaryColor;
    }

    public int secondaryColor() {
        return secondaryColor;
    }

    public String elementTranslationKey() {
        return "element.soulworld." + elementId;
    }

    public String beastTranslationKey() {
        return "entity.soulworld." + beastId;
    }

    public String bonusSummaryKey() {
        return "element.soulworld." + elementId + ".bonus";
    }

    public static BeastAffinity fromBeastId(Identifier id) {
        if (id == null) return VENOM;
        return fromBeastId(id.getPath());
    }

    public static BeastAffinity fromBeastId(String raw) {
        if (raw == null || raw.isEmpty()) return VENOM;
        String norm = raw.toLowerCase(Locale.ROOT);
        int colon = norm.indexOf(':');
        if (colon >= 0) {
            norm = norm.substring(colon + 1);
        }
        for (BeastAffinity a : values()) {
            if (a.beastId.equals(norm) || a.elementId.equals(norm) || a.variantSuffix.equals(norm)) {
                return a;
            }
        }
        return VENOM;
    }

    public static Reaction resolveReaction(BeastAffinity first, BeastAffinity second) {
        if (first == null || second == null || first == second) {
            return null;
        }
        boolean hasFrost = first == FROST || second == FROST;
        boolean hasGravity = first == GRAVITY || second == GRAVITY;
        boolean hasVenom = first == VENOM || second == VENOM;
        boolean hasShadow = first == SHADOW || second == SHADOW;
        boolean hasDarkGold = first == DARK_GOLD || second == DARK_GOLD;

        if (hasFrost && hasGravity) return Reaction.GLACIAL_SHATTER;
        if (hasVenom && hasShadow) return Reaction.SOULROT_PHANTOM;
        if (hasDarkGold && hasVenom) return Reaction.CORROSIVE_GOLD;
        if (hasFrost && hasDarkGold) return Reaction.CRYO_CLEAVE;
        if (hasShadow && hasGravity) return Reaction.ABYSSAL_CRUSH;
        return Reaction.SOUL_FLUX;
    }
}
