package ru.galeheart.core.tweaks;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Directional;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.AnvilInventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.ShapelessRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import ru.galeheart.core.GaleHeartCore;
import ru.galeheart.core.util.Msg;

import java.util.ArrayList;
import java.util.List;

/** Anvil tuning and the light golden apple. */
public final class Tweaks implements Listener {

    private final GaleHeartCore plugin;
    private final NamespacedKey lightAppleKey;

    public Tweaks(GaleHeartCore plugin) {
        this.plugin = plugin;
        this.lightAppleKey = new NamespacedKey(plugin, "light_apple");
    }

    public void registerRecipes() {
        if (plugin.getConfig().getBoolean("tweaks.anvil.cheap-recipe", true)) {
            NamespacedKey key = new NamespacedKey(plugin, "cheap_anvil");
            Bukkit.removeRecipe(key);
            ShapelessRecipe recipe = new ShapelessRecipe(key, new ItemStack(Material.ANVIL));
            recipe.addIngredient(Material.IRON_BLOCK);
            recipe.addIngredient(Material.IRON_INGOT);
            recipe.addIngredient(Material.IRON_INGOT);
            Bukkit.addRecipe(recipe);
        }
        if (plugin.getConfig().getBoolean("tweaks.light-golden-apple.enabled", true)) {
            NamespacedKey key = new NamespacedKey(plugin, "light_golden_apple");
            Bukkit.removeRecipe(key);
            ShapedRecipe recipe = new ShapedRecipe(key, lightApple());
            recipe.shape(" G ", "GAG", " G ");
            recipe.setIngredient('G', Material.GOLD_INGOT);
            recipe.setIngredient('A', Material.APPLE);
            Bukkit.addRecipe(recipe);
        }
    }

    /** The cheaper, weaker apple. Uses a plain apple base so vanilla effects never apply. */
    public ItemStack lightApple() {
        ItemStack stack = new ItemStack(Material.APPLE);
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) {
            return stack;
        }
        meta.displayName(Msg.parse("<gold>Light Golden Apple"));
        List<Component> lore = new ArrayList<>();
        lore.add(Msg.parse("<gray>Regeneration I for 4s"));
        lore.add(Msg.parse("<gray>2 absorption hearts for 30s"));
        lore.add(Msg.parse("<dark_gray>No saturation"));
        meta.lore(lore);
        meta.addEnchant(Enchantment.UNBREAKING, 1, true);
        meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
        meta.getPersistentDataContainer().set(lightAppleKey, PersistentDataType.BYTE, (byte) 1);
        stack.setItemMeta(meta);
        return stack;
    }

    @EventHandler
    public void onPrepareAnvil(PrepareAnvilEvent event) {
        if (!plugin.getConfig().getBoolean("tweaks.anvil.enabled", true)) {
            return;
        }
        AnvilInventory inventory = event.getInventory();
        if (plugin.getConfig().getBoolean("tweaks.anvil.remove-limit", true)) {
            inventory.setMaximumRepairCost(Integer.MAX_VALUE);
        }
        double multiplier = Math.min(1.0,
                Math.max(0.1, plugin.getConfig().getDouble("tweaks.anvil.cost-multiplier", 0.8)));
        int cost = inventory.getRepairCost();
        if (cost > 0 && multiplier < 1.0) {
            inventory.setRepairCost(Math.max(1, (int) Math.ceil(cost * multiplier)));
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onAnvilRepair(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        if (!plugin.getConfig().getBoolean("tweaks.anvil.repair-with-ingot", true)) {
            return;
        }
        Block block = event.getClickedBlock();
        if (block == null) {
            return;
        }
        Material type = block.getType();
        if (type != Material.CHIPPED_ANVIL && type != Material.DAMAGED_ANVIL) {
            return;
        }
        Player player = event.getPlayer();
        if (!player.isSneaking()) {
            return;
        }
        ItemStack hand = event.getItem();
        if (hand == null || hand.getType() != Material.IRON_INGOT) {
            return;
        }
        event.setCancelled(true);
        Material next = type == Material.DAMAGED_ANVIL ? Material.CHIPPED_ANVIL : Material.ANVIL;
        BlockData previous = block.getBlockData();
        block.setType(next, false);
        if (previous instanceof Directional old && block.getBlockData() instanceof Directional updated) {
            updated.setFacing(old.getFacing());
            block.setBlockData(updated, false);
        }
        if (player.getGameMode() != GameMode.CREATIVE) {
            hand.setAmount(hand.getAmount() - 1);
        }
        block.getWorld().playSound(block.getLocation(), Sound.BLOCK_ANVIL_PLACE, 0.7f, 1.3f);
        player.sendActionBar(Msg.parse("<gray>Anvil repaired with an iron ingot"));
    }

    @EventHandler
    public void onConsume(PlayerItemConsumeEvent event) {
        if (!plugin.getConfig().getBoolean("tweaks.light-golden-apple.enabled", true)) {
            return;
        }
        ItemStack item = event.getItem();
        if (item.getType() != Material.APPLE) {
            return;
        }
        ItemMeta meta = item.getItemMeta();
        if (meta == null || !meta.getPersistentDataContainer().has(lightAppleKey, PersistentDataType.BYTE)) {
            return;
        }
        Player player = event.getPlayer();
        int regen = Math.max(1, plugin.getConfig().getInt("tweaks.light-golden-apple.regeneration-seconds", 4));
        int absorption = Math.max(1, plugin.getConfig().getInt("tweaks.light-golden-apple.absorption-seconds", 30));
        player.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, regen * 20, 0, false, true, true));
        player.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION, absorption * 20, 0, false, true, true));
    }
}
