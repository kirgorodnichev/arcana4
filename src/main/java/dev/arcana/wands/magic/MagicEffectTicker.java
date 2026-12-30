package dev.arcana.wands.magic;

import dev.arcana.wands.registry.ModParticles;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class MagicEffectTicker {
    private static final Map<UUID, Integer> FLIGHT_TICKS = new ConcurrentHashMap<>();
    private static final List<ActiveVortex> VORTICES = new ArrayList<>();
    private static final List<TrackedTrail> TRAILS = new ArrayList<>();
    private static int serverTickCounter = 0;

    public static int getFlightTicks(UUID id) {
        return FLIGHT_TICKS.getOrDefault(id, 0);
    }

    public static void grantFlight(ServerPlayer player, int durationTicks) {
        UUID id = player.getUUID();
        int current = FLIGHT_TICKS.getOrDefault(id, 0);
        FLIGHT_TICKS.put(id, Math.max(current, durationTicks));
        player.getAbilities().mayfly = true;
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        MagicData.sync(player, MagicData.getMana(player), MagicData.getMaxMana(player));
    }

    public static void spawnVortex(ServerLevel level, UUID ownerId, Vec3 center, double radius, int durationTicks) {
        synchronized (VORTICES) {
            VORTICES.add(new ActiveVortex(level.dimension(), ownerId, center, radius, durationTicks));
        }
    }

    public static void trackProjectileTrail(ServerLevel level, UUID entityId, ParticleOptions particle, int maxTicks) {
        synchronized (TRAILS) {
            TRAILS.add(new TrackedTrail(level.dimension(), entityId, particle, maxTicks));
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide) return;
        if (!(event.player instanceof ServerPlayer player)) return;

        // Passive mana regeneration (+1 mana every 5 ticks = +4 mana/sec)
        if (player.tickCount % 5 == 0) {
            int max = MagicData.getMaxMana(player);
            int cur = MagicData.getMana(player);
            if (cur < max) {
                MagicData.setMana(player, cur + 1);
            } else if (player.tickCount % 20 == 0) {
                MagicData.sync(player, cur, max);
            }
        }

        UUID id = player.getUUID();
        Integer remaining = FLIGHT_TICKS.get(id);
        if (remaining == null) return;

        if (player.isCreative() || player.isSpectator()) {
            FLIGHT_TICKS.remove(id);
            return;
        }
        if (!player.isAlive()) {
            disableFlight(player);
            FLIGHT_TICKS.remove(id);
            return;
        }

        int next = remaining - 1;
        if (next <= 0) {
            disableFlight(player);
            FLIGHT_TICKS.remove(id);
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 100, 0, false, false, true));
            player.displayClientMessage(Component.translatable("hud.arcana_wands.flight_ended").withStyle(ChatFormatting.YELLOW), true);
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 0.7f, 1.4f);
            MagicData.sync(player, MagicData.getMana(player), MagicData.getMaxMana(player));
            return;
        }

        FLIGHT_TICKS.put(id, next);
        if (!player.getAbilities().mayfly) {
            player.getAbilities().mayfly = true;
            player.onUpdateAbilities();
        }
        if (player.getAbilities().flying && next % 3 == 0 && player.level() instanceof ServerLevel sl) {
            sl.sendParticles(ModParticles.ARCANE_RUNE.get(), player.getX(), player.getY() + 0.1, player.getZ(), 1, 0.25, 0.05, 0.25, 0.01);
        }
        if (next % 20 == 0) {
            MagicData.sync(player, MagicData.getMana(player), MagicData.getMaxMana(player));
        }
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            MagicData.remove(player.getUUID());
            if (FLIGHT_TICKS.remove(player.getUUID()) != null && !player.isCreative() && !player.isSpectator()) {
                disableFlight(player);
            }
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        serverTickCounter++;

        synchronized (VORTICES) {
            Iterator<ActiveVortex> it = VORTICES.iterator();
            while (it.hasNext()) {
                ActiveVortex v = it.next();
                ServerLevel level = event.getServer().getLevel(v.dimension);
                if (level == null || v.ticksLeft <= 0) {
                    it.remove();
                    continue;
                }
                v.ticksLeft--;
                double angle = v.ticksLeft * 0.48;
                for (int i = 0; i < 4; i++) {
                    double a = angle + (i * Math.PI * 0.5);
                    double r = v.radius * (0.3 + (v.ticksLeft % 12) * 0.055);
                    double px = v.center.x + Math.cos(a) * r;
                    double pz = v.center.z + Math.sin(a) * r;
                    level.sendParticles(ModParticles.VOID_SPARK.get(), px, v.center.y + 0.6, pz, 1, 0.04, 0.18, 0.04, 0.03);
                }
                AABB box = new AABB(v.center, v.center).inflate(v.radius);
                for (Entity entity : level.getEntities(null, box)) {
                    if (entity.getUUID().equals(v.ownerId)) continue;
                    if (entity instanceof LivingEntity living && living.isAlive()) {
                        Vec3 toCenter = v.center.subtract(living.position());
                        double dist = toCenter.length();
                        if (dist > 0.6) {
                            Vec3 pull = toCenter.normalize().scale(0.18 + Math.min(0.22, dist * 0.03));
                            living.setDeltaMovement(living.getDeltaMovement().scale(0.82).add(pull.x, 0.03, pull.z));
                            living.hurtMarked = true;
                        }
                    } else if (entity instanceof ItemEntity item) {
                        Vec3 toCenter = v.center.subtract(item.position());
                        if (toCenter.length() > 0.5) {
                            item.setDeltaMovement(item.getDeltaMovement().add(toCenter.normalize().scale(0.12)));
                        }
                    }
                }
            }
        }

        synchronized (TRAILS) {
            Iterator<TrackedTrail> it = TRAILS.iterator();
            while (it.hasNext()) {
                TrackedTrail t = it.next();
                ServerLevel level = event.getServer().getLevel(t.dimension);
                if (level == null || t.ticksLeft <= 0) {
                    it.remove();
                    continue;
                }
                t.ticksLeft--;
                Entity ent = level.getEntity(t.entityId);
                if (ent == null || !ent.isAlive()) {
                    it.remove();
                    continue;
                }
                level.sendParticles(t.particle, ent.getX(), ent.getY() + 0.25, ent.getZ(), 2, 0.15, 0.15, 0.15, 0.02);
            }
        }
    }

    private static void disableFlight(ServerPlayer player) {
        player.getAbilities().mayfly = false;
        player.getAbilities().flying = false;
        player.onUpdateAbilities();
    }

    private static class ActiveVortex {
        final ResourceKey<Level> dimension;
        final UUID ownerId;
        final Vec3 center;
        final double radius;
        int ticksLeft;

        ActiveVortex(ResourceKey<Level> dimension, UUID ownerId, Vec3 center, double radius, int ticksLeft) {
            this.dimension = dimension;
            this.ownerId = ownerId;
            this.center = center;
            this.radius = radius;
            this.ticksLeft = ticksLeft;
        }
    }

    private static class TrackedTrail {
        final ResourceKey<Level> dimension;
        final UUID entityId;
        final ParticleOptions particle;
        int ticksLeft;

        TrackedTrail(ResourceKey<Level> dimension, UUID entityId, ParticleOptions particle, int ticksLeft) {
            this.dimension = dimension;
            this.entityId = entityId;
            this.particle = particle;
            this.ticksLeft = ticksLeft;
        }
    }
}
