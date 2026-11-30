package ru.galeheart.core.trade;

import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.entity.WanderingTrader;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.MerchantRecipe;
import ru.galeheart.core.GaleHeartCore;
import ru.galeheart.core.util.Msg;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Paid instant restock for exhausted villagers. */
public final class RestockManager implements Listener {

    private final GaleHeartCore plugin;
    private final Map<UUID, Long> cooldown = new HashMap<>();

    public RestockManager(GaleHeartCore plugin) {
        this.plugin = plugin;
    }

    public boolean enabled() {
        return plugin.getConfig().getBoolean("trades.restock.enabled", true);
    }

    private int basePrice() {
        return Math.max(1, plugin.getConfig().getInt("trades.restock.base-price", 10));
    }

    private int perLevel() {
        return Math.max(0, plugin.getConfig().getInt("trades.restock.price-per-level", 5));
    }

    private int cooldownSeconds() {
        return Math.max(0, plugin.getConfig().getInt("trades.restock.cooldown-seconds", 10));
    }

    /** Price for this villager level, before reputation. */
    public int price(int villagerLevel) {
        return basePrice() + perLevel() * Math.max(0, villagerLevel - 1);
    }

    public int reputation(Player player, Villager villager) {
        try {
            var reputation = villager.getReputation(player.getUniqueId());
            return reputation.getReputation(com.destroystokyo.paper.entity.villager.ReputationType.MAJOR_POSITIVE)
                    + reputation.getReputation(com.destroystokyo.paper.entity.villager.ReputationType.MINOR_POSITIVE)
                    + reputation.getReputation(com.destroystokyo.paper.entity.villager.ReputationType.TRADING)
                    + reputation.getReputation(com.destroystokyo.paper.entity.villager.ReputationType.MINOR_NEGATIVE)
                    + reputation.getReputation(com.destroystokyo.paper.entity.villager.ReputationType.MAJOR_NEGATIVE);
        } catch (RuntimeException ignored) {
            return 0;
        }
    }

    public int discountPercent(int reputation) {
        if (reputation >= 200) {
            return 30;
        }
        if (reputation >= 100) {
            return 20;
        }
        if (reputation >= 50) {
            return 10;
        }
        return 0;
    }

    public int finalPrice(int base, int discountPercent) {
        return Math.max(1, (int) Math.round(base * (1.0 - discountPercent / 100.0)));
    }

    public static boolean exhausted(Villager villager) {
        for (MerchantRecipe recipe : villager.getRecipes()) {
            if (recipe.getUses() >= recipe.getMaxUses()) {
                return true;
            }
        }
        return false;
    }

    private String bar(int reputation) {
        int filled = Math.max(0, Math.min(8, reputation / 25));
        return "<dark_gray>[" + "<green>" + "|".repeat(filled) + "<dark_gray>" + "|".repeat(8 - filled)
                + "<dark_gray>]";
    }

    @EventHandler
    public void onInteract(PlayerInteractEntityEvent event) {
        if (!enabled()) {
            return;
        }
        if (!(event.getRightClicked() instanceof Villager villager)) {
            return;
        }
        Player player = event.getPlayer();
        if (!exhausted(villager)) {
            return;
        }
        int base = price(villager.getVillagerLevel());
        int reputation = reputation(player, villager);
        int discount = discountPercent(reputation);
        int cost = finalPrice(base, discount);

        if (!player.isSneaking() || player.getInventory().getItemInMainHand().getType() != Material.EMERALD) {
            player.sendActionBar(Msg.parse("<gray>Restock: <white>" + cost + " emeralds <dark_gray>"
                    + bar(reputation) + " <gray>shift-right-click with emeralds"));
            return;
        }

        event.setCancelled(true);
        long now = System.currentTimeMillis();
        Long last = cooldown.get(player.getUniqueId());
        if (last != null && now - last < cooldownSeconds() * 1000L) {
            player.sendActionBar(Msg.parse("<red>Wait a moment before restocking again."));
            return;
        }
        ItemStack hand = player.getInventory().getItemInMainHand();
        if (hand.getAmount() < cost) {
            player.sendMessage(Msg.parse(plugin.prefix() + "<red>Need " + cost + " emeralds, you have "
                    + hand.getAmount() + "."));
            return;
        }
        hand.setAmount(hand.getAmount() - cost);
        for (MerchantRecipe recipe : villager.getRecipes()) {
            recipe.setUses(0);
        }
        cooldown.put(player.getUniqueId(), now);
        player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_YES, 0.8f, 1.1f);
        player.sendMessage(Msg.parse(plugin.prefix() + "<green>Restocked for <white>" + cost + " emeralds"
                + (discount > 0 ? " <gray>(−" + discount + "% reputation)" : "") + "<green>."));
    }
}
