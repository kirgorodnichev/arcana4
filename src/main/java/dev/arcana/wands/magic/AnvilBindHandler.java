package dev.arcana.wands.magic;

import dev.arcana.wands.item.MagicWandItem;
import dev.arcana.wands.item.SpellScrollItem;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.AnvilUpdateEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.List;

public class AnvilBindHandler {
    @SubscribeEvent
    public static void onAnvilUpdate(AnvilUpdateEvent event) {
        ItemStack left = event.getLeft();
        ItemStack right = event.getRight();
        if (!(left.getItem() instanceof MagicWandItem wand)) return;
        if (!(right.getItem() instanceof SpellScrollItem)) return;

        String spellId = SpellScrollItem.getSpellId(right);
        if (spellId == null) return;

        List<String> bound = MagicWandItem.getBoundSpells(left);
        if (bound.contains(spellId) || bound.size() >= wand.getTier().getMaxSlots()) {
            return;
        }

        ItemStack result = left.copy();
        MagicWandItem.addBoundSpell(result, spellId);
        event.setOutput(result);
        event.setCost(1);
        event.setMaterialCost(1);
    }
}
