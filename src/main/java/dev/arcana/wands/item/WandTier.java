package dev.arcana.wands.item;

import net.minecraft.ChatFormatting;

public enum WandTier {
    BASIC("basic", 1.0f, 1.0, 1.0f, 1.0f, 100, 4, 0.0, ChatFormatting.GRAY),
    ENHANCED("enhanced", 1.25f, 1.15, 0.88f, 0.90f, 140, 8, 0.5, ChatFormatting.AQUA),
    ANCIENT("ancient", 1.55f, 1.3, 0.76f, 0.80f, 190, 13, 1.0, ChatFormatting.LIGHT_PURPLE),
    ELDER("elder", 1.9f, 1.5, 0.62f, 0.70f, 260, 20, 1.8, ChatFormatting.GOLD);

    private final String id;
    private final float damageMultiplier;
    private final double rangeMultiplier;
    private final float cooldownMultiplier;
    private final float manaCostMultiplier;
    private final int maxMana;
    private final int maxSlots;
    private final double radiusBonus;
    private final ChatFormatting color;

    WandTier(String id, float damageMultiplier, double rangeMultiplier, float cooldownMultiplier,
             float manaCostMultiplier, int maxMana, int maxSlots, double radiusBonus, ChatFormatting color) {
        this.id = id;
        this.damageMultiplier = damageMultiplier;
        this.rangeMultiplier = rangeMultiplier;
        this.cooldownMultiplier = cooldownMultiplier;
        this.manaCostMultiplier = manaCostMultiplier;
        this.maxMana = maxMana;
        this.maxSlots = maxSlots;
        this.radiusBonus = radiusBonus;
        this.color = color;
    }

    public String getId() { return id; }
    public float getDamageMultiplier() { return damageMultiplier; }
    public double getRangeMultiplier() { return rangeMultiplier; }
    public float getCooldownMultiplier() { return cooldownMultiplier; }
    public float getManaCostMultiplier() { return manaCostMultiplier; }
    public int getMaxMana() { return maxMana; }
    public int getMaxSlots() { return maxSlots; }
    public double getRadiusBonus() { return radiusBonus; }
    public ChatFormatting getColor() { return color; }
}
