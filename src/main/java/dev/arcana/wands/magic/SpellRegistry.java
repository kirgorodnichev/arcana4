package dev.arcana.wands.magic;

import net.minecraft.ChatFormatting;
import net.minecraft.util.RandomSource;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SpellRegistry {
    public record SpellDef(String id, int manaCost, int baseCooldown, float baseDamage,
                           double baseRange, int weight, ChatFormatting color, boolean starter) {}

    public static final List<SpellDef> ALL = List.of(
        new SpellDef("fire", 14, 18, 5.0f, 24.0, 14, ChatFormatting.GOLD, true),
        new SpellDef("repulse", 20, 32, 3.5f, 6.5, 12, ChatFormatting.WHITE, true),
        new SpellDef("ice", 18, 34, 4.0f, 22.0, 12, ChatFormatting.AQUA, true),
        new SpellDef("knockback", 16, 26, 5.5f, 16.0, 12, ChatFormatting.YELLOW, true),
        new SpellDef("blast", 28, 42, 6.0f, 24.0, 10, ChatFormatting.LIGHT_PURPLE, false),
        new SpellDef("lightning", 32, 48, 6.5f, 28.0, 9, ChatFormatting.BLUE, false),
        new SpellDef("heal", 34, 90, 0.0f, 0.0, 8, ChatFormatting.GREEN, false),
        new SpellDef("teleport", 24, 52, 0.0f, 20.0, 9, ChatFormatting.DARK_PURPLE, false),
        new SpellDef("invisibility", 28, 120, 0.0f, 0.0, 7, ChatFormatting.GRAY, false),
        new SpellDef("mining_beam", 15, 14, 3.5f, 14.0, 10, ChatFormatting.YELLOW, false),
        new SpellDef("water_breathing", 20, 160, 0.0f, 0.0, 8, ChatFormatting.DARK_AQUA, false),
        new SpellDef("wither", 30, 44, 5.0f, 20.0, 7, ChatFormatting.DARK_GRAY, false),
        new SpellDef("vortex", 34, 60, 3.0f, 24.0, 6, ChatFormatting.DARK_PURPLE, false),
        new SpellDef("void_scythe", 32, 36, 7.5f, 5.5, 6, ChatFormatting.DARK_PURPLE, false),
        new SpellDef("arcane_prison", 38, 70, 3.0f, 22.0, 5, ChatFormatting.AQUA, false),
        new SpellDef("flight", 42, 110, 0.0f, 0.0, 4, ChatFormatting.AQUA, false),
        new SpellDef("ruina_recta", 48, 56, 9.5f, 26.0, 4, ChatFormatting.DARK_RED, false),
        new SpellDef("solar_pillar", 50, 72, 8.5f, 26.0, 3, ChatFormatting.GOLD, false),
        new SpellDef("phase_mirror", 40, 64, 4.0f, 24.0, 4, ChatFormatting.LIGHT_PURPLE, false),
        new SpellDef("meteor", 62, 84, 10.0f, 32.0, 2, ChatFormatting.RED, false)
    );

    private static final Map<String, SpellDef> BY_ID = new HashMap<>();
    static {
        for (SpellDef s : ALL) BY_ID.put(s.id(), s);
    }

    public static SpellDef get(String id) {
        return BY_ID.getOrDefault(id, ALL.get(0));
    }

    public static boolean exists(String id) {
        return BY_ID.containsKey(id);
    }

    public static SpellDef rollRandom(RandomSource random) {
        int total = 0;
        for (SpellDef s : ALL) total += s.weight();
        int pick = random.nextInt(total);
        int acc = 0;
        for (SpellDef s : ALL) {
            acc += s.weight();
            if (pick < acc) return s;
        }
        return ALL.get(0);
    }
}
