package dev.arcana.wands.item;

import dev.arcana.wands.magic.MagicData;
import dev.arcana.wands.registry.ModParticles;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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

public class AetherCrystalItem extends Item {
    public AetherCrystalItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer sp && level instanceof ServerLevel sl) {
            MagicData.restore(sp, 65);
            sp.displayClientMessage(Component.translatable("hud.arcana_wands.mana_restored", 65)
                .withStyle(ChatFormatting.AQUA), true);
            level.playSound(null, sp.getX(), sp.getY(), sp.getZ(),
                SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0f, 1.35f);
            sl.sendParticles(ModParticles.ARCANE_RUNE.get(), sp.getX(), sp.getY() + 1.0, sp.getZ(),
                18, 0.45, 0.45, 0.45, 0.05);
            if (!sp.isCreative()) {
                stack.shrink(1);
            }
            sp.getCooldowns().addCooldown(this, 25);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.arcana_wands.crystal_use").withStyle(ChatFormatting.AQUA));
    }
}
