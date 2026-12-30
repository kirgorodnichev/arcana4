package dev.arcana.wands.registry;

import dev.arcana.wands.ArcanaWands;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLES =
        DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, ArcanaWands.MODID);

    public static final RegistryObject<SimpleParticleType> ARCANE_RUNE =
        PARTICLES.register("arcane_rune", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> FROST_CRYSTAL =
        PARTICLES.register("frost_crystal", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> VOID_SPARK =
        PARTICLES.register("void_spark", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> SOLAR_FLARE =
        PARTICLES.register("solar_flare", () -> new SimpleParticleType(false));
}
