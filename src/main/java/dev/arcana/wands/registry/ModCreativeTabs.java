package dev.arcana.wands.registry;

import dev.arcana.wands.ArcanaWands;
import dev.arcana.wands.item.SpellScrollItem;
import dev.arcana.wands.magic.SpellRegistry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
        DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ArcanaWands.MODID);

    public static final RegistryObject<CreativeModeTab> ARCANA_TAB = CREATIVE_MODE_TABS.register(
        "arcana_wands_tab",
        () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.arcana_wands"))
            .icon(() -> new ItemStack(ModItems.ELDER_WAND.get()))
            .displayItems((parameters, output) -> {
                output.accept(ModItems.MAGIC_DUST.get());
                output.accept(ModItems.AETHER_CRYSTAL.get());
                output.accept(ModItems.SPELL_SCROLL.get());
                output.accept(ModItems.WAND.get());
                output.accept(ModItems.ENHANCED_WAND.get());
                output.accept(ModItems.ANCIENT_WAND.get());
                output.accept(ModItems.ELDER_WAND.get());
                for (SpellRegistry.SpellDef spell : SpellRegistry.ALL) {
                    output.accept(SpellScrollItem.createForSpell(spell.id()));
                }
            })
            .build()
    );
}
