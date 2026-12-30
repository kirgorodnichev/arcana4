package dev.arcana.wands.item;

import dev.arcana.wands.magic.MagicData;
import dev.arcana.wands.magic.MagicEffectTicker;
import dev.arcana.wands.magic.SpellRegistry;
import dev.arcana.wands.registry.ModItems;
import dev.arcana.wands.registry.ModParticles;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.LargeFireball;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.entity.projectile.WitherSkull;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class MagicWandItem extends Item {
    public static final String SPELL_INDEX_KEY = "ArcanaSpellIdx";
    public static final String BOUND_SPELLS_KEY = "BoundSpells";

    private final WandTier tier;

    public MagicWandItem(WandTier tier, Properties properties) {
        super(properties);
        this.tier = tier;
    }

    public WandTier getTier() {
        return tier;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return tier.ordinal() >= 2;
    }

    @Override
    public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
        return repair.is(ModItems.MAGIC_DUST.get()) || super.isValidRepairItem(toRepair, repair);
    }

    public static List<String> getBoundSpells(ItemStack stack) {
        CompoundTag tag = stack.getOrCreateTag();
        List<String> list = new ArrayList<>();
        if (tag.contains(BOUND_SPELLS_KEY, Tag.TAG_LIST)) {
            ListTag lt = tag.getList(BOUND_SPELLS_KEY, Tag.TAG_STRING);
            for (int i = 0; i < lt.size(); i++) {
                String id = lt.getString(i);
                if (SpellRegistry.exists(id) && !list.contains(id)) list.add(id);
            }
        }
        if (list.isEmpty()) {
            for (SpellRegistry.SpellDef def : SpellRegistry.ALL) {
                if (def.starter()) list.add(def.id());
            }
        }
        return list;
    }

    public static void addBoundSpell(ItemStack stack, String spellId) {
        List<String> cur = getBoundSpells(stack);
        if (!cur.contains(spellId)) cur.add(spellId);
        ListTag lt = new ListTag();
        for (String id : cur) lt.add(StringTag.valueOf(id));
        stack.getOrCreateTag().put(BOUND_SPELLS_KEY, lt);
    }

    private List<String> getAvailableSpells(Player player, ItemStack stack) {
        if (player.isCreative()) {
            return SpellRegistry.ALL.stream().map(SpellRegistry.SpellDef::id).toList();
        }
        return getBoundSpells(stack);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        CompoundTag tag = stack.getOrCreateTag();

        // Shift + Right-Click with a Spell Scroll in the offhand binds that spell!
        if (player.isShiftKeyDown() && hand == InteractionHand.MAIN_HAND) {
            ItemStack off = player.getOffhandItem();
            if (off.getItem() instanceof SpellScrollItem) {
                String scrollSpell = SpellScrollItem.getSpellId(off);
                if (scrollSpell != null && !level.isClientSide && level instanceof ServerLevel sl) {
                    List<String> bound = getBoundSpells(stack);
                    if (bound.contains(scrollSpell)) {
                        player.displayClientMessage(Component.translatable("hud.arcana_wands.already_bound",
                            Component.translatable("spell.arcana_wands." + scrollSpell)), true);
                    } else if (bound.size() >= tier.getMaxSlots()) {
                        player.displayClientMessage(Component.translatable("hud.arcana_wands.slots_full",
                            bound.size(), tier.getMaxSlots()).withStyle(ChatFormatting.RED), true);
                    } else {
                        addBoundSpell(stack, scrollSpell);
                        if (!player.isCreative()) off.shrink(1);
                        player.displayClientMessage(Component.translatable("hud.arcana_wands.bound",
                            Component.translatable("spell.arcana_wands." + scrollSpell).withStyle(SpellRegistry.get(scrollSpell).color()))
                            .withStyle(ChatFormatting.GREEN), true);
                        playSound(level, player.position(), SoundEvents.ENCHANTMENT_TABLE_USE, 1.0f, 1.25f);
                        spawnHelix(sl, player.position(), 1.2, 2.2, 24, ModParticles.ARCANE_RUNE.get());
                    }
                    return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
                }
            }
        }

        List<String> spells = getAvailableSpells(player, stack);
        int idx = Math.floorMod(tag.getInt(SPELL_INDEX_KEY), spells.size());

        // Shift + Right-Click switches spell
        if (player.isShiftKeyDown()) {
            idx = (idx + 1) % spells.size();
            tag.putInt(SPELL_INDEX_KEY, idx);
            if (!level.isClientSide && level instanceof ServerLevel sl) {
                String sid = spells.get(idx);
                SpellRegistry.SpellDef def = SpellRegistry.get(sid);
                player.displayClientMessage(
                    Component.translatable("hud.arcana_wands.spell",
                        Component.translatable("spell.arcana_wands." + sid).withStyle(def.color()),
                        idx + 1, spells.size()),
                    true
                );
                playSound(level, player.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 0.8f, 0.9f + (idx * 0.03f));
                sl.sendParticles(ModParticles.ARCANE_RUNE.get(), player.getX(), player.getY() + 1.2, player.getZ(),
                    10, 0.35, 0.35, 0.35, 0.04);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }

        if (!level.isClientSide && level instanceof ServerLevel sl && player instanceof ServerPlayer sp) {
            String sid = spells.get(idx);
            SpellRegistry.SpellDef def = SpellRegistry.get(sid);
            int manaCost = Math.max(4, Math.round(def.manaCost() * tier.getManaCostMultiplier()));
            if (!MagicData.consume(sp, manaCost)) {
                sp.displayClientMessage(Component.translatable("hud.arcana_wands.no_mana", manaCost)
                    .withStyle(ChatFormatting.RED), true);
                playSound(level, sp.position(), SoundEvents.NOTE_BLOCK_BASS.get(), 0.7f, 0.6f);
                return InteractionResultHolder.fail(stack);
            }

            sp.swing(hand, true);
            castSpell(sl, sp, hand, stack, def);
            int cd = Math.max(6, Math.round(def.baseCooldown() * tier.getCooldownMultiplier()));
            sp.getCooldowns().addCooldown(this, cd);
            if (!sp.isCreative()) {
                stack.hurtAndBreak(1, sp, p -> p.broadcastBreakEvent(hand));
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    private void castSpell(ServerLevel level, ServerPlayer player, InteractionHand hand, ItemStack stack, SpellRegistry.SpellDef def) {
        float dmgMult = tier.getDamageMultiplier();
        double rangeMult = tier.getRangeMultiplier();
        double rBonus = tier.getRadiusBonus();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        DamageSource magicSrc = level.damageSources().indirectMagic(player, player);
        boolean canGrief = level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING) || player.isCreative();

        // Casting circle animation around player feet
        spawnRing(level, player.position().add(0, 0.12, 0), 1.35, 16, ModParticles.ARCANE_RUNE.get(), 1);

        switch (def.id()) {
            case "fire" -> {
                double range = def.baseRange() * rangeMult;
                Vec3 hitPos = raycastPoint(level, player, range);
                spawnLine(level, eye.add(look.scale(0.8)), look, Math.min(range, eye.distanceTo(hitPos)), 0.7, ParticleTypes.FLAME, 2, 0.05);
                spawnLine(level, eye.add(look.scale(0.8)), look, Math.min(range, eye.distanceTo(hitPos)), 1.6, ModParticles.SOLAR_FLARE.get(), 1, 0.04);
                playSound(level, player.position(), SoundEvents.BLAZE_SHOOT, 1.0f, 1.15f);

                SmallFireball fireball = new SmallFireball(level, player, look.x * 1.4, look.y * 1.4, look.z * 1.4);
                fireball.setPos(eye.x + look.x * 1.1, eye.y + look.y * 1.1 - 0.1, eye.z + look.z * 1.1);
                level.addFreshEntity(fireball);
                MagicEffectTicker.trackProjectileTrail(level, fireball.getUUID(), ModParticles.SOLAR_FLARE.get(), 45);

                if (canGrief) placeFirePatch(level, BlockPos.containing(hitPos), 1 + (tier.ordinal() >= 2 ? 1 : 0));

                for (LivingEntity target : findEntitiesAlongLine(level, player, eye, look, range, 1.25)) {
                    float dmg = def.baseDamage() * dmgMult;
                    if (target.isFreezing() || target.getTicksFrozen() > 20) {
                        dmg *= 1.5f;
                        target.setTicksFrozen(0);
                        level.sendParticles(ParticleTypes.CLOUD, target.getX(), target.getY() + 1.0, target.getZ(), 20, 0.5, 0.5, 0.5, 0.1);
                        playSound(level, target.position(), SoundEvents.FIRE_EXTINGUISH, 1.0f, 1.2f);
                        player.displayClientMessage(Component.translatable("hud.arcana_wands.combo_melt").withStyle(ChatFormatting.GOLD), true);
                    }
                    target.hurt(magicSrc, dmg);
                    target.setSecondsOnFire(6);
                    if (canGrief) placeFirePatch(level, target.blockPosition(), 1);
                }
            }
            case "repulse" -> {
                double radius = def.baseRange() + rBonus;
                spawnRing(level, player.position().add(0, 0.4, 0), radius, 36, ParticleTypes.SWEEP_ATTACK, 1);
                spawnRing(level, player.position().add(0, 0.6, 0), radius * 0.85, 28, ModParticles.ARCANE_RUNE.get(), 1);
                playSound(level, player.position(), SoundEvents.GENERIC_EXPLODE, 0.6f, 1.7f);
                playSound(level, player.position(), SoundEvents.EVOKER_CAST_SPELL, 0.9f, 1.3f);
                AABB box = player.getBoundingBox().inflate(radius, 3.0, radius);
                for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, box, e -> e != player && e.isAlive())) {
                    Vec3 dir = target.position().subtract(player.position()).normalize();
                    target.setDeltaMovement(dir.x * (1.9 + 0.25 * rBonus), 0.55, dir.z * (1.9 + 0.25 * rBonus));
                    target.hurtMarked = true;
                    target.hurt(magicSrc, def.baseDamage() * dmgMult);
                    target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 1));
                }
                for (Projectile proj : level.getEntitiesOfClass(Projectile.class, box, p -> p.getOwner() != player)) {
                    Vec3 back = proj.position().subtract(player.position()).normalize().scale(1.8);
                    proj.setDeltaMovement(back.x, Math.max(0.2, back.y), back.z);
                    proj.setOwner(player);
                    proj.hurtMarked = true;
                }
            }
            case "blast" -> {
                Vec3 hitPos = raycastPoint(level, player, def.baseRange() * rangeMult);
                float power = 2.0f + (tier.ordinal() * 0.6f);
                level.explode(player, hitPos.x, hitPos.y, hitPos.z, power, canGrief,
                    canGrief ? Level.ExplosionInteraction.MOB : Level.ExplosionInteraction.NONE);
                spawnRing(level, hitPos, 4.0 + rBonus, 32, ModParticles.ARCANE_RUNE.get(), 2);
                AABB box = new AABB(hitPos, hitPos).inflate(4.0 + rBonus);
                for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, box, e -> e != player && e.isAlive())) {
                    disableShield(player, target);
                    target.hurt(magicSrc, def.baseDamage() * dmgMult);
                }
            }
            case "ruina_recta" -> {
                double range = def.baseRange() * rangeMult;
                spawnLine(level, eye.add(look.scale(0.8)), look, range, 0.55, ParticleTypes.SONIC_BOOM, 1, 0.0);
                spawnLine(level, eye.add(look.scale(0.8)), look, range, 0.6, ModParticles.VOID_SPARK.get(), 2, 0.14);
                playSound(level, player.position(), SoundEvents.WARDEN_SONIC_BOOM, 1.0f, 1.1f);
                if (canGrief) mineTunnel(level, player, eye, look, (int) Math.min(12, 6 + tier.ordinal() * 2), 0);
                for (LivingEntity target : findEntitiesAlongLine(level, player, eye, look, range, 1.6)) {
                    disableShield(player, target);
                    target.hurt(magicSrc, def.baseDamage() * dmgMult);
                    target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 80, 0));
                    Vec3 push = look.normalize().scale(1.4);
                    target.setDeltaMovement(push.x, 0.4, push.z);
                    target.hurtMarked = true;
                }
            }
            case "lightning" -> {
                Vec3 hitPos = raycastPoint(level, player, def.baseRange() * rangeMult);
                summonRealBolt(level, hitPos);
                playSound(level, hitPos, SoundEvents.TRIDENT_THUNDER, 1.2f, 1.0f);
                AABB box = new AABB(hitPos, hitPos).inflate(4.5 + rBonus);
                int chained = 0;
                for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, box, e -> e != player && e.isAlive())) {
                    float dmg = def.baseDamage() * dmgMult;
                    if (target.isInWaterRainOrBubble() || target.getTicksFrozen() > 20) {
                        dmg *= 1.5f;
                        player.displayClientMessage(Component.translatable("hud.arcana_wands.combo_shock").withStyle(ChatFormatting.AQUA), true);
                    }
                    target.hurt(magicSrc, dmg);
                    spawnBurst(level, target.position().add(0, 1.0, 0), ModParticles.ARCANE_RUNE.get(), 14, 0.5, 0.18);
                    if (chained < 2 && target.position().distanceTo(hitPos) > 1.5) {
                        summonRealBolt(level, target.position());
                        chained++;
                    }
                }
            }
            case "ice" -> {
                Vec3 hitPos = raycastPoint(level, player, def.baseRange() * rangeMult);
                placeIceStructure(level, BlockPos.containing(hitPos), 2 + (tier.ordinal() >= 2 ? 1 : 0), canGrief);
                spawnRing(level, hitPos.add(0, 0.2, 0), 3.5 + rBonus, 30, ModParticles.FROST_CRYSTAL.get(), 2);
                playSound(level, hitPos, SoundEvents.PLAYER_HURT_FREEZE, 1.1f, 0.9f);
                playSound(level, hitPos, SoundEvents.GLASS_BREAK, 0.9f, 1.3f);
                AABB box = new AABB(hitPos, hitPos).inflate(3.5 + rBonus);
                for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, box, e -> e != player && e.isAlive())) {
                    target.setTicksFrozen(260);
                    target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 2));
                    target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 0));
                    target.hurt(magicSrc, def.baseDamage() * dmgMult);
                    if (canGrief) encaseInIce(level, target.blockPosition());
                }
            }
            case "invisibility" -> {
                player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 180, 0, false, false, true));
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 140, 1, false, false, true));
                player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 140, 0, false, false, true));
                spawnHelix(level, player.position(), 1.1, 2.2, 22, ModParticles.VOID_SPARK.get());
                playSound(level, player.position(), SoundEvents.ILLUSIONER_MIRROR_MOVE, 1.0f, 1.0f);
            }
            case "flight" -> {
                int durationTicks = (10 + tier.ordinal() * 6) * 20;
                MagicEffectTicker.grantFlight(player, durationTicks);
                player.displayClientMessage(Component.translatable("hud.arcana_wands.flight_granted", durationTicks / 20)
                    .withStyle(ChatFormatting.AQUA), true);
                player.setDeltaMovement(player.getDeltaMovement().x, Math.max(0.45, player.getDeltaMovement().y + 0.35), player.getDeltaMovement().z);
                player.hurtMarked = true;
                spawnHelix(level, player.position(), 1.4, 2.6, 28, ModParticles.ARCANE_RUNE.get());
                playSound(level, player.position(), SoundEvents.ELYTRA_FLYING, 0.8f, 1.4f);
                playSound(level, player.position(), SoundEvents.BEACON_ACTIVATE, 0.7f, 1.5f);
            }
            case "teleport" -> {
                Vec3 oldPos = player.position();
                Vec3 end = eye.add(look.scale(def.baseRange() * rangeMult));
                BlockHitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
                BlockPos targetPos = hit.getType() == HitResult.Type.BLOCK
                    ? hit.getBlockPos().relative(hit.getDirection()) : BlockPos.containing(end);
                int safety = 0;
                while (!level.getBlockState(targetPos).isAir() && safety < 5) { targetPos = targetPos.above(); safety++; }
                spawnBurst(level, oldPos.add(0, 1.0, 0), ModParticles.VOID_SPARK.get(), 24, 0.5, 0.14);
                player.teleportTo(targetPos.getX() + 0.5, targetPos.getY() + 0.1, targetPos.getZ() + 0.5);
                player.fallDistance = 0.0f;
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 30, 0, false, false, true));
                spawnBurst(level, player.position().add(0, 1.0, 0), ModParticles.ARCANE_RUNE.get(), 24, 0.5, 0.16);
                playSound(level, oldPos, SoundEvents.ENDERMAN_TELEPORT, 1.0f, 1.0f);
                playSound(level, player.position(), SoundEvents.ENDERMAN_TELEPORT, 1.0f, 1.25f);
            }
            case "heal" -> {
                player.heal(6.0f + 2.0f * tier.ordinal());
                player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1));
                player.removeEffect(MobEffects.POISON);
                player.removeEffect(MobEffects.WITHER);
                player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
                player.removeEffect(MobEffects.BLINDNESS);
                player.removeEffect(MobEffects.DARKNESS);
                player.removeEffect(MobEffects.WEAKNESS);
                spawnHelix(level, player.position(), 1.2, 2.3, 24, ModParticles.SOLAR_FLARE.get());
                spawnBurst(level, player.position().add(0, 1.0, 0), ParticleTypes.HEART, 10, 0.6, 0.1);
                playSound(level, player.position(), SoundEvents.BEACON_ACTIVATE, 0.9f, 1.35f);
            }
            case "vortex" -> {
                Vec3 center = raycastPoint(level, player, def.baseRange() * rangeMult);
                double radius = 7.0 + rBonus;
                MagicEffectTicker.spawnVortex(level, player.getUUID(), center, radius, 50);
                spawnRing(level, center.add(0, 0.3, 0), radius, 36, ModParticles.VOID_SPARK.get(), 2);
                playSound(level, center, SoundEvents.BEACON_DEACTIVATE, 1.0f, 0.7f);
            }
            case "meteor" -> {
                Vec3 impact = raycastPoint(level, player, def.baseRange() * rangeMult);
                LargeFireball meteor = new LargeFireball(level, player, 0.0, -1.35, 0.0, 3 + tier.ordinal());
                meteor.setPos(impact.x, impact.y + 18.0, impact.z);
                meteor.setDeltaMovement(0.0, -1.55, 0.0);
                level.addFreshEntity(meteor);
                MagicEffectTicker.trackProjectileTrail(level, meteor.getUUID(), ModParticles.SOLAR_FLARE.get(), 60);
                for (int y = 0; y < 16; y++) {
                    level.sendParticles(ModParticles.SOLAR_FLARE.get(), impact.x, impact.y + y * 1.1, impact.z, 3, 0.35, 0.2, 0.35, 0.03);
                }
                spawnRing(level, impact.add(0, 0.2, 0), 3.0 + rBonus, 30, ParticleTypes.LAVA, 1);
                playSound(level, impact, SoundEvents.GHAST_SHOOT, 1.2f, 0.6f);
                playSound(level, impact, SoundEvents.ENDER_DRAGON_GROWL, 0.5f, 1.3f);
                if (canGrief && tier.ordinal() >= 2) placeFirePatch(level, BlockPos.containing(impact), 1);
            }
            case "wither" -> {
                double range = def.baseRange() * rangeMult;
                WitherSkull skull = new WitherSkull(level, player, look.x * 1.6, look.y * 1.6, look.z * 1.6);
                skull.setPos(eye.x + look.x * 1.1, eye.y + look.y * 1.1 - 0.1, eye.z + look.z * 1.1);
                if (tier == WandTier.ELDER) skull.setDangerous(true);
                level.addFreshEntity(skull);
                MagicEffectTicker.trackProjectileTrail(level, skull.getUUID(), ModParticles.VOID_SPARK.get(), 50);
                playSound(level, player.position(), SoundEvents.WITHER_SHOOT, 1.0f, 0.9f);
                float totalHealed = 0.0f;
                for (LivingEntity target : findEntitiesAlongLine(level, player, eye, look, range, 1.2)) {
                    float dmg = def.baseDamage() * dmgMult;
                    if (target.hurt(magicSrc, dmg)) totalHealed += dmg * 0.25f;
                    target.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 1));
                    target.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0));
                }
                if (totalHealed > 0.0f) player.heal(Math.min(6.0f, totalHealed));
            }
            case "knockback" -> {
                double range = def.baseRange() * rangeMult;
                spawnLine(level, eye.add(look.scale(0.8)), look, range, 0.6, ParticleTypes.CRIT, 3, 0.08);
                playSound(level, player.position(), SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1.2f, 0.8f);
                Entity targetEnt = findFirstTarget(player, range);
                if (targetEnt instanceof LivingEntity target) {
                    disableShield(player, target);
                    target.hurt(magicSrc, def.baseDamage() * dmgMult);
                    Vec3 launch = look.normalize().scale(2.7 + 0.3 * tier.ordinal());
                    target.setDeltaMovement(launch.x, 0.75, launch.z);
                    target.hurtMarked = true;
                }
            }
            case "mining_beam" -> {
                double range = def.baseRange() * rangeMult;
                spawnLine(level, eye.add(look.scale(0.8)), look, range, 0.6, ModParticles.ARCANE_RUNE.get(), 1, 0.03);
                playSound(level, player.position(), SoundEvents.BEACON_AMBIENT, 0.9f, 1.8f);
                for (LivingEntity target : findEntitiesAlongLine(level, player, eye, look, range, 0.9)) {
                    target.hurt(magicSrc, def.baseDamage() * dmgMult);
                }
                if (canGrief) mineTunnel(level, player, eye, look, (int) Math.min(10, 5 + tier.ordinal() * 2), 1);
            }
            case "water_breathing" -> {
                player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 600, 0));
                player.addEffect(new MobEffectInstance(MobEffects.CONDUIT_POWER, 300, 0));
                player.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 300, 0));
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 120, 0));
                spawnHelix(level, player.position(), 1.3, 2.2, 22, ModParticles.FROST_CRYSTAL.get());
                playSound(level, player.position(), SoundEvents.CONDUIT_ACTIVATE, 1.0f, 1.15f);
            }
            case "void_scythe" -> {
                // NEW: Wide crescent melee-mage slash with dash forward!
                Vec3 dash = look.normalize().scale(0.95);
                player.setDeltaMovement(dash.x, Math.max(0.18, player.getDeltaMovement().y), dash.z);
                player.hurtMarked = true;
                double reach = def.baseRange() + rBonus * 0.5;
                for (int i = -6; i <= 6; i++) {
                    double yawOff = i * 0.14;
                    double cos = Math.cos(yawOff), sin = Math.sin(yawOff);
                    Vec3 dir = new Vec3(look.x * cos - look.z * sin, 0, look.x * sin + look.z * cos).normalize();
                    Vec3 p = eye.add(dir.scale(reach * 0.75));
                    level.sendParticles(ModParticles.VOID_SPARK.get(), p.x, p.y - 0.3, p.z, 3, 0.15, 0.15, 0.15, 0.05);
                }
                playSound(level, player.position(), SoundEvents.PLAYER_ATTACK_SWEEP, 1.3f, 0.65f);
                playSound(level, player.position(), SoundEvents.ENDERMAN_SCREAM, 0.5f, 1.5f);
                AABB box = player.getBoundingBox().inflate(reach, 2.0, reach);
                for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, box, e -> e != player && e.isAlive())) {
                    Vec3 to = target.position().subtract(player.position()).normalize();
                    if (to.dot(new Vec3(look.x, 0, look.z).normalize()) > 0.2) {
                        disableShield(player, target);
                        target.hurt(magicSrc, def.baseDamage() * dmgMult);
                        target.addEffect(new MobEffectInstance(MobEffects.WITHER, 50, 0));
                    }
                }
            }
            case "arcane_prison" -> {
                // NEW: Traps the target inside a real ice/glass prison dome!
                Vec3 hitPos = raycastPoint(level, player, def.baseRange() * rangeMult);
                Entity ent = findFirstTarget(player, def.baseRange() * rangeMult);
                BlockPos center = ent != null ? ent.blockPosition() : BlockPos.containing(hitPos);
                if (canGrief) buildPrisonDome(level, center);
                spawnHelix(level, Vec3.atCenterOf(center), 2.0, 3.0, 28, ModParticles.FROST_CRYSTAL.get());
                playSound(level, Vec3.atCenterOf(center), SoundEvents.GLASS_PLACE, 1.2f, 0.8f);
                playSound(level, Vec3.atCenterOf(center), SoundEvents.BEACON_DEACTIVATE, 0.8f, 1.2f);
                if (ent instanceof LivingEntity target) {
                    target.hurt(magicSrc, def.baseDamage() * dmgMult);
                    target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 90, 3));
                    target.addEffect(new MobEffectInstance(MobEffects.MINING_FATIGUE, 90, 2));
                }
            }
            case "solar_pillar" -> {
                // NEW: Blinding skyward solar beam that heals caster slightly!
                Vec3 impact = raycastPoint(level, player, def.baseRange() * rangeMult);
                double radius = 3.8 + rBonus;
                for (int y = 0; y < 22; y++) {
                    level.sendParticles(ModParticles.SOLAR_FLARE.get(), impact.x, impact.y + y * 0.9, impact.z, 5, 0.45, 0.2, 0.45, 0.04);
                }
                spawnRing(level, impact.add(0, 0.25, 0), radius, 36, ModParticles.SOLAR_FLARE.get(), 2);
                playSound(level, impact, SoundEvents.BEACON_POWER_SELECT, 1.2f, 1.4f);
                playSound(level, impact, SoundEvents.BLAZE_DEATH, 0.8f, 0.8f);
                AABB box = new AABB(impact, impact).inflate(radius);
                for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, box, e -> e != player && e.isAlive())) {
                    disableShield(player, target);
                    target.hurt(magicSrc, def.baseDamage() * dmgMult);
                    target.setSecondsOnFire(5);
                    target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0));
                }
                player.heal(3.0f);
            }
            case "phase_mirror" -> {
                // NEW: PvP position swap with target!
                Entity targetEnt = findFirstTarget(player, def.baseRange() * rangeMult);
                if (targetEnt instanceof LivingEntity target) {
                    Vec3 playerPos = player.position();
                    Vec3 targetPos = target.position();
                    spawnBurst(level, playerPos.add(0, 1.0, 0), ModParticles.VOID_SPARK.get(), 28, 0.5, 0.16);
                    spawnBurst(level, targetPos.add(0, 1.0, 0), ModParticles.ARCANE_RUNE.get(), 28, 0.5, 0.16);
                    player.teleportTo(targetPos.x, targetPos.y, targetPos.z);
                    target.teleportTo(playerPos.x, playerPos.y, playerPos.z);
                    target.hurt(magicSrc, def.baseDamage() * dmgMult);
                    target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 80, 0));
                    playSound(level, targetPos, SoundEvents.CHORUS_FRUIT_TELEPORT, 1.2f, 1.0f);
                    playSound(level, playerPos, SoundEvents.CHORUS_FRUIT_TELEPORT, 1.2f, 1.3f);
                }
            }
        }
    }

    private void buildPrisonDome(ServerLevel level, BlockPos center) {
        int[][] ring = {{1,0,0},{-1,0,0},{0,0,1},{0,0,-1},{1,0,1},{1,0,-1},{-1,0,1},{-1,0,-1}};
        for (int y = 0; y <= 2; y++) {
            for (int[] off : ring) {
                BlockPos p = center.offset(off[0], y, off[2]);
                if (level.getBlockState(p).isAir() || level.getBlockState(p).is(Blocks.SNOW)) {
                    level.setBlockAndUpdate(p, y == 1 ? Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState() : Blocks.PACKED_ICE.defaultBlockState());
                }
            }
        }
        BlockPos roof = center.above(3);
        if (level.getBlockState(roof).isAir()) level.setBlockAndUpdate(roof, Blocks.PACKED_ICE.defaultBlockState());
    }

    private void placeFirePatch(ServerLevel level, BlockPos center, int radius) {
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz > radius * radius + 1) continue;
                for (int dy = -1; dy <= 2; dy++) {
                    BlockPos pos = center.offset(dx, dy, dz);
                    BlockPos below = pos.below();
                    if (level.getBlockState(pos).isAir() && level.getBlockState(below).isSolidRender(level, below)) {
                        level.setBlockAndUpdate(pos, Blocks.FIRE.defaultBlockState());
                        break;
                    }
                }
            }
        }
    }

    private void placeIceStructure(ServerLevel level, BlockPos center, int radius, boolean canGrief) {
        if (!canGrief) return;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                double distSq = dx * dx + dz * dz;
                if (distSq > radius * radius + 0.5) continue;
                BlockPos ground = center.offset(dx, -1, dz);
                BlockState gState = level.getBlockState(ground);
                if (gState.is(Blocks.WATER)) {
                    level.setBlockAndUpdate(ground, Blocks.FROSTED_ICE.defaultBlockState());
                } else if (gState.isSolidRender(level, ground)) {
                    BlockPos above = ground.above();
                    if (level.getBlockState(above).isAir()) {
                        level.setBlockAndUpdate(above, distSq <= 1.2 ? Blocks.ICE.defaultBlockState() : Blocks.SNOW.defaultBlockState());
                    }
                }
            }
        }
    }

    private void encaseInIce(ServerLevel level, BlockPos feet) {
        int[][] offsets = {{1,0,0},{-1,0,0},{0,0,1},{0,0,-1},{1,1,0},{-1,1,0},{0,1,1},{0,1,-1}};
        for (int[] off : offsets) {
            BlockPos p = feet.offset(off[0], off[1], off[2]);
            if (level.getBlockState(p).isAir() || level.getBlockState(p).is(Blocks.SNOW)) {
                level.setBlockAndUpdate(p, Blocks.ICE.defaultBlockState());
            }
        }
    }

    private void disableShield(Player attacker, LivingEntity target) {
        if (target instanceof Player tp && tp.isBlocking()) {
            tp.disableShield(true);
            playSound(attacker.level(), tp.position(), SoundEvents.SHIELD_BREAK, 1.1f, 0.9f);
            attacker.displayClientMessage(Component.translatable("hud.arcana_wands.shield_break").withStyle(ChatFormatting.RED), true);
        }
    }

    private void summonRealBolt(ServerLevel level, Vec3 pos) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt != null) {
            bolt.moveTo(pos.x, pos.y, pos.z);
            level.addFreshEntity(bolt);
        }
    }

    private Vec3 raycastPoint(Level level, Player player, double range) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(range));
        Entity entHit = findFirstTarget(player, range);
        if (entHit != null) return entHit.position().add(0, entHit.getBbHeight() * 0.5, 0);
        BlockHitResult blockHit = level.clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        return blockHit.getType() == HitResult.Type.BLOCK ? blockHit.getLocation() : end;
    }

    @Nullable
    private Entity findFirstTarget(Player player, double range) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 end = eye.add(look.scale(range));
        AABB box = player.getBoundingBox().expandTowards(look.scale(range)).inflate(1.2);
        EntityHitResult res = ProjectileUtil.getEntityHitResult(
            player, eye, end, box, e -> e != player && e.isPickable() && e instanceof LivingEntity && e.isAlive(), range * range);
        return res != null ? res.getEntity() : null;
    }

    private List<LivingEntity> findEntitiesAlongLine(ServerLevel level, Player player, Vec3 start, Vec3 dir, double range, double radius) {
        Vec3 norm = dir.normalize();
        Vec3 end = start.add(norm.scale(range));
        AABB search = new AABB(start, end).inflate(radius + 0.5);
        return level.getEntitiesOfClass(LivingEntity.class, search, entity -> {
            if (entity == player || !entity.isAlive()) return false;
            Vec3 toEntity = entity.position().add(0, entity.getBbHeight() * 0.5, 0).subtract(start);
            double proj = toEntity.dot(norm);
            if (proj < 0 || proj > range) return false;
            Vec3 closest = start.add(norm.scale(proj));
            return closest.distanceTo(entity.position().add(0, entity.getBbHeight() * 0.5, 0)) <= radius + entity.getBbWidth() * 0.5;
        });
    }

    private void mineTunnel(ServerLevel level, Player player, Vec3 eye, Vec3 look, int length, int radius) {
        Vec3 norm = look.normalize();
        for (int i = 1; i <= length; i++) {
            BlockPos center = BlockPos.containing(eye.add(norm.scale(i)));
            for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -radius, -radius), center.offset(radius, radius, radius))) {
                BlockState state = level.getBlockState(pos);
                if (state.isAir() || state.getDestroySpeed(level, pos) < 0) continue;
                if (state.is(Blocks.BEDROCK) || state.is(Blocks.OBSIDIAN) || state.is(Blocks.CRYING_OBSIDIAN) || state.is(Blocks.REINFORCED_DEEPSLATE)) continue;
                level.destroyBlock(pos, true, player);
            }
        }
    }

    private void spawnLine(ServerLevel level, Vec3 start, Vec3 dir, double range, double step, ParticleOptions particle, int count, double spread) {
        Vec3 norm = dir.normalize();
        for (double d = 0.0; d <= range; d += step) {
            Vec3 p = start.add(norm.scale(d));
            level.sendParticles(particle, p.x, p.y, p.z, count, spread, spread, spread, 0.01);
        }
    }

    private void spawnRing(ServerLevel level, Vec3 center, double radius, int points, ParticleOptions particle, int count) {
        for (int i = 0; i < points; i++) {
            double angle = (2.0 * Math.PI * i) / points;
            level.sendParticles(particle, center.x + Math.cos(angle) * radius, center.y, center.z + Math.sin(angle) * radius, count, 0.04, 0.04, 0.04, 0.01);
        }
    }

    private void spawnHelix(ServerLevel level, Vec3 base, double radius, double height, int steps, ParticleOptions particle) {
        for (int i = 0; i < steps; i++) {
            double t = (double) i / steps;
            double angle = t * Math.PI * 4.0;
            double y = base.y + t * height;
            level.sendParticles(particle, base.x + Math.cos(angle) * radius, y, base.z + Math.sin(angle) * radius, 1, 0.02, 0.02, 0.02, 0.01);
        }
    }

    private void spawnBurst(ServerLevel level, Vec3 center, ParticleOptions particle, int count, double spread, double speed) {
        level.sendParticles(particle, center.x, center.y, center.z, count, spread, spread, spread, speed);
    }

    private void playSound(Level level, Vec3 pos, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, pos.x, pos.y, pos.z, sound, SoundSource.PLAYERS, volume, pitch);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        List<String> bound = getBoundSpells(stack);
        int idx = Math.floorMod(stack.getOrCreateTag().getInt(SPELL_INDEX_KEY), bound.size());
        SpellRegistry.SpellDef cur = SpellRegistry.get(bound.get(idx));
        tooltip.add(Component.translatable("tooltip.arcana_wands.tier",
            Component.translatable("tier.arcana_wands." + tier.getId())).withStyle(tier.getColor()));
        tooltip.add(Component.translatable("tooltip.arcana_wands.current_spell",
            Component.translatable("spell.arcana_wands." + cur.id()).withStyle(cur.color())).withStyle(ChatFormatting.WHITE));
        tooltip.add(Component.translatable("tooltip.arcana_wands.slots", bound.size(), tier.getMaxSlots()).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.arcana_wands.power",
            Math.round(tier.getDamageMultiplier() * 100), Math.round(tier.getRangeMultiplier() * 100)).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.arcana_wands.mana_cost",
            Math.max(4, Math.round(cur.manaCost() * tier.getManaCostMultiplier())),
            String.format("%.1f", cur.baseCooldown() * tier.getCooldownMultiplier() / 20.0)).withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.arcana_wands.controls").withStyle(ChatFormatting.DARK_AQUA));
        tooltip.add(Component.translatable("tooltip.arcana_wands.bind_hint").withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.translatable("tooltip.arcana_wands.repair").withStyle(ChatFormatting.DARK_GRAY));
    }
}
