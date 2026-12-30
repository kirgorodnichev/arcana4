package dev.arcana.wands.client;

import dev.arcana.wands.ArcanaWands;
import dev.arcana.wands.item.MagicWandItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ArcanaWands.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class MagicOverlayHud {
    @SubscribeEvent
    public static void registerOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("arcana_mana_hud", (gui, graphics, partialTick, width, height) -> {
            Minecraft mc = Minecraft.getInstance();
            Player player = mc.player;
            if (player == null || mc.options.hideGui) return;
            ItemStack main = player.getMainHandItem();
            ItemStack off = player.getOffhandItem();
            if (!(main.getItem() instanceof MagicWandItem) && !(off.getItem() instanceof MagicWandItem)) {
                return;
            }
            renderManaBar(mc, graphics, width, height);
        });
    }

    private static void renderManaBar(Minecraft mc, GuiGraphics g, int width, int height) {
        int barW = 108;
        int barH = 7;
        int x = (width - barW) / 2;
        int y = height - 52;

        int mana = Math.max(0, ClientMagicState.mana);
        int maxMana = Math.max(1, ClientMagicState.maxMana);
        float ratio = Math.min(1.0f, (float) mana / (float) maxMana);
        int fillW = Math.round(barW * ratio);

        // Sleek dark border + translucent background
        g.fill(x - 1, y - 1, x + barW + 1, y + barH + 1, 0xCC160C28);
        g.fill(x, y, x + barW, y + barH, 0xAA24143B);

        // Gradient-style fill: pulses cyan/violet when high, red-magenta when low
        int color = ratio < 0.25f ? 0xFFE6396A : 0xFF7B4BFF;
        int highlight = ratio < 0.25f ? 0xFFFF85A8 : 0xFF56E0FF;
        if (fillW > 0) {
            g.fill(x, y, x + fillW, y + barH, color);
            g.fill(x, y, x + fillW, y + 2, highlight);
        }

        // Mana text label
        String text = mana + " / " + maxMana;
        int tx = (width - mc.font.width(text)) / 2;
        g.drawString(mc.font, text, tx, y - 10, 0xFFE4D8FF, true);

        // Active flight timer pill
        if (ClientMagicState.flightTicks > 0) {
            int secs = (ClientMagicState.flightTicks + 19) / 20;
            String fText = Component.translatable("hud.arcana_wands.flight_timer", secs).getString();
            int fx = (width - mc.font.width(fText)) / 2;
            g.drawString(mc.font, fText, fx, y - 21, 0xFF66EEFF, true);
        }
    }
}
