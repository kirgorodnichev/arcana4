package dev.arcana.wands.magic;

import dev.arcana.wands.item.MagicWandItem;
import dev.arcana.wands.network.ModNetwork;
import dev.arcana.wands.network.SyncMagicDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.PacketDistributor;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class MagicData {
    private static final Map<UUID, Integer> MANA = new ConcurrentHashMap<>();

    public static int getMaxMana(ServerPlayer player) {
        ItemStack main = player.getMainHandItem();
        if (main.getItem() instanceof MagicWandItem w) {
            return w.getTier().getMaxMana();
        }
        ItemStack off = player.getOffhandItem();
        if (off.getItem() instanceof MagicWandItem w) {
            return w.getTier().getMaxMana();
        }
        return 100;
    }

    public static int getMana(ServerPlayer player) {
        int max = getMaxMana(player);
        return Math.min(max, MANA.getOrDefault(player.getUUID(), max));
    }

    public static void setMana(ServerPlayer player, int amount) {
        int max = getMaxMana(player);
        int clamped = Math.max(0, Math.min(max, amount));
        MANA.put(player.getUUID(), clamped);
        sync(player, clamped, max);
    }

    public static boolean consume(ServerPlayer player, int cost) {
        if (player.isCreative()) return true;
        int cur = getMana(player);
        if (cur < cost) return false;
        setMana(player, cur - cost);
        return true;
    }

    public static void restore(ServerPlayer player, int amount) {
        setMana(player, getMana(player) + amount);
    }

    public static void remove(UUID uuid) {
        MANA.remove(uuid);
    }

    public static void sync(ServerPlayer player, int mana, int maxMana) {
        int flightTicks = MagicEffectTicker.getFlightTicks(player.getUUID());
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
            new SyncMagicDataPacket(mana, maxMana, flightTicks));
    }
}
