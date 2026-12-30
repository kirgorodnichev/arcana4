package dev.arcana.wands;

import dev.arcana.wands.loot.DungeonLootHandler;
import dev.arcana.wands.magic.AnvilBindHandler;
import dev.arcana.wands.magic.MagicEffectTicker;
import dev.arcana.wands.network.ModNetwork;
import dev.arcana.wands.registry.ModCreativeTabs;
import dev.arcana.wands.registry.ModItems;
import dev.arcana.wands.registry.ModParticles;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(ArcanaWands.MODID)
public class ArcanaWands {
    public static final String MODID = "arcana_wands";

    public ArcanaWands() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModItems.ITEMS.register(modEventBus);
        ModParticles.PARTICLES.register(modEventBus);
        ModCreativeTabs.CREATIVE_MODE_TABS.register(modEventBus);
        modEventBus.addListener(this::commonSetup);

        MinecraftForge.EVENT_BUS.register(DungeonLootHandler.class);
        MinecraftForge.EVENT_BUS.register(MagicEffectTicker.class);
        MinecraftForge.EVENT_BUS.register(AnvilBindHandler.class);
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(ModNetwork::register);
    }
}
