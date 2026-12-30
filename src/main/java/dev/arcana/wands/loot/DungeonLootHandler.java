package dev.arcana.wands.loot;

import dev.arcana.wands.registry.ModItems;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.Set;

public class DungeonLootHandler {
    private static final Set<String> TARGET_CHESTS = Set.of(
        "chests/simple_dungeon",
        "chests/abandoned_mineshaft",
        "chests/stronghold_corridor",
        "chests/stronghold_library",
        "chests/woodland_mansion",
        "chests/ancient_city",
        "chests/bastion_treasure",
        "chests/buried_treasure"
    );

    @SubscribeEvent
    public static void onLootTableLoad(LootTableLoadEvent event) {
        ResourceLocation name = event.getName();
        if (!"minecraft".equals(name.getNamespace()) || !TARGET_CHESTS.contains(name.getPath())) {
            return;
        }

        event.getTable().addPool(LootPool.lootPool()
            .name("arcana_magic_dust")
            .setRolls(ConstantValue.exactly(1.0f))
            .when(LootItemRandomChanceCondition.randomChance(0.60f))
            .add(LootItem.lootTableItem(ModItems.MAGIC_DUST.get()).setWeight(3).setQuality(1))
            .build());

        event.getTable().addPool(LootPool.lootPool()
            .name("arcana_spell_scroll")
            .setRolls(ConstantValue.exactly(1.0f))
            .when(LootItemRandomChanceCondition.randomChance(0.45f))
            .add(LootItem.lootTableItem(ModItems.SPELL_SCROLL.get()).setWeight(2).setQuality(1))
            .build());

        event.getTable().addPool(LootPool.lootPool()
            .name("arcana_aether_crystal")
            .setRolls(ConstantValue.exactly(1.0f))
            .when(LootItemRandomChanceCondition.randomChance(0.35f))
            .add(LootItem.lootTableItem(ModItems.AETHER_CRYSTAL.get()).setWeight(2).setQuality(1))
            .build());
    }
}
