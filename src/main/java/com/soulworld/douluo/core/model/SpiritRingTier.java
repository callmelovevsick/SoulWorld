package com.soulworld.douluo.core.model;

public enum SpiritRingTier {
    WHITE("white", 1, 0.90f, 0.95f, 0.95f, 1.0f),
    YELLOW("yellow", 100, 1.00f, 0.92f, 0.15f, 1.12f),
    PURPLE("purple", 1000, 0.78f, 0.25f, 0.96f, 1.24f),
    BLACK("black", 10000, 0.12f, 0.12f, 0.18f, 1.38f),
    RED("red", 100000, 0.96f, 0.12f, 0.16f, 1.54f),
    GOLD("gold", 1000000, 1.00f, 0.76f, 0.18f, 1.72f);

    private final String id;
    private final int minYears;
    private final float r;
    private final float g;
    private final float b;
    private final float renderScale;

    SpiritRingTier(String id, int minYears, float r, float g, float b, float renderScale) {
        this.id = id;
        this.minYears = minYears;
        this.r = r;
        this.g = g;
        this.b = b;
        this.renderScale = renderScale;
    }

    public static SpiritRingTier fromYears(int years) {
        if (years >= 1_000_000) return GOLD;
        if (years >= 100_000) return RED;
        if (years >= 10_000) return BLACK;
        if (years >= 1_000) return PURPLE;
        if (years >= 100) return YELLOW;
        return WHITE;
    }

    public String id() {
        return id;
    }

    public int minYears() {
        return minYears;
    }

    public float r() {
        return r;
    }

    public float g() {
        return g;
    }

    public float b() {
        return b;
    }

    public float renderScale() {
        return renderScale;
    }

    public int argb() {
        int ri = Math.round(r * 255f) & 0xFF;
        int gi = Math.round(g * 255f) & 0xFF;
        int bi = Math.round(b * 255f) & 0xFF;
        return (0xFF << 24) | (ri << 16) | (gi << 8) | bi;
    }

    public String chatCode() {
        return switch (this) {
            case WHITE -> "§f";
            case YELLOW -> "§e";
            case PURPLE -> "§5";
            case BLACK -> "§8";
            case RED -> "§c";
            case GOLD -> "§6";
        };
    }

    public String translationKey() {
        return "ring_tier.soulworld." + id;
    }
}
