package dev.arcana.wands.registry;

import dev.arcana.wands.ArcanaWands;
import dev.arcana.wands.item.AetherCrystalItem;
import dev.arcana.wands.item.MagicWandItem;
import dev.arcana.wands.item.SpellScrollItem;
import dev.arcana.wands.item.WandTier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
        DeferredRegister.create(ForgeRegistries.ITEMS, ArcanaWands.MODID);

    public static final RegistryObject<Item> MAGIC_DUST = ITEMS.register("magic_dust",
        () -> new Item(new Item.Properties().rarity(Rarity.UNCOMMON)));

    public static final RegistryObject<Item> AETHER_CRYSTAL = ITEMS.register("aether_crystal",
        () -> new AetherCrystalItem(new Item.Properties().stacksTo(16).rarity(Rarity.RARE)));

    public static final RegistryObject<Item> SPELL_SCROLL = ITEMS.register("spell_scroll",
        () -> new SpellScrollItem(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)));

    public static final RegistryObject<Item> WAND = ITEMS.register("wand",
        () -> new MagicWandItem(WandTier.BASIC, new Item.Properties().durability(150).rarity(Rarity.COMMON)));

    public static final RegistryObject<Item> ENHANCED_WAND = ITEMS.register("enhanced_wand",
        () -> new MagicWandItem(WandTier.ENHANCED, new Item.Properties().durability(320).rarity(Rarity.UNCOMMON)));

    public static final RegistryObject<Item> ANCIENT_WAND = ITEMS.register("ancient_wand",
        () -> new MagicWandItem(WandTier.ANCIENT, new Item.Properties().durability(650).rarity(Rarity.RARE)));

    public static final RegistryObject<Item> ELDER_WAND = ITEMS.register("elder_wand",
        () -> new MagicWandItem(WandTier.ELDER, new Item.Properties().durability(1400).rarity(Rarity.EPIC).fireResistant()));
}
