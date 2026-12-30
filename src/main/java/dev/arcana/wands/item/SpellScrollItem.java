package dev.arcana.wands.item;

import dev.arcana.wands.magic.SpellRegistry;
import dev.arcana.wands.registry.ModItems;
import dev.arcana.wands.registry.ModParticles;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class SpellScrollItem extends Item {
    public static final String SCROLL_SPELL_KEY = "ScrollSpell";

    public SpellScrollItem(Properties properties) {
        super(properties);
    }

    public static ItemStack createForSpell(String spellId) {
        ItemStack stack = new ItemStack(ModItems.SPELL_SCROLL.get());
        stack.getOrCreateTag().putString(SCROLL_SPELL_KEY, spellId);
        return stack;
    }

    @Nullable
    public static String getSpellId(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(SCROLL_SPELL_KEY)) return null;
        String id = tag.getString(SCROLL_SPELL_KEY);
        return SpellRegistry.exists(id) ? id : null;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return getSpellId(stack) != null;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (getSpellId(stack) != null) {
            return InteractionResultHolder.pass(stack);
        }
        // Blank scroll decodes into a random spell scroll!
        if (!level.isClientSide && level instanceof ServerLevel sl) {
            SpellRegistry.SpellDef rolled = SpellRegistry.rollRandom(level.random);
            ItemStack decoded = createForSpell(rolled.id());
            if (!player.isCreative()) {
                stack.shrink(1);
            }
            if (!player.getInventory().add(decoded)) {
                player.drop(decoded, false);
            }
            player.displayClientMessage(Component.translatable("hud.arcana_wands.decoded",
                Component.translatable("spell.arcana_wands." + rolled.id()).withStyle(rolled.color())), true);
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.0f, 1.25f);
            sl.sendParticles(ModParticles.ARCANE_RUNE.get(), player.getX(), player.getY() + 1.1, player.getZ(),
                20, 0.4, 0.4, 0.4, 0.06);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        String id = getSpellId(stack);
        if (id == null) {
            tooltip.add(Component.translatable("tooltip.arcana_wands.scroll_blank").withStyle(ChatFormatting.YELLOW));
            return;
        }
        SpellRegistry.SpellDef def = SpellRegistry.get(id);
        tooltip.add(Component.translatable("tooltip.arcana_wands.scroll_spell",
            Component.translatable("spell.arcana_wands." + id).withStyle(def.color())).withStyle(ChatFormatting.WHITE));
        tooltip.add(Component.translatable("tooltip.arcana_wands.mana_cost",
            def.manaCost(), String.format("%.1f", def.baseCooldown() / 20.0)).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.arcana_wands.scroll_use").withStyle(ChatFormatting.DARK_AQUA));
    }
}
