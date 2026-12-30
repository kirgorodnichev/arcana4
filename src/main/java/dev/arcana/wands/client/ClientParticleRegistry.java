package dev.arcana.wands.client;

import dev.arcana.wands.ArcanaWands;
import dev.arcana.wands.registry.ModParticles;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ArcanaWands.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientParticleRegistry {
    @SubscribeEvent
    public static void registerProviders(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModParticles.ARCANE_RUNE.get(), MagicParticle.Provider::new);
        event.registerSpriteSet(ModParticles.FROST_CRYSTAL.get(), MagicParticle.Provider::new);
        event.registerSpriteSet(ModParticles.VOID_SPARK.get(), MagicParticle.Provider::new);
        event.registerSpriteSet(ModParticles.SOLAR_FLARE.get(), MagicParticle.Provider::new);
    }
}
