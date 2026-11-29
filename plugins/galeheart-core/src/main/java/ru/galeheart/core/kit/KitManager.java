package ru.galeheart.core.kit;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.io.BukkitObjectInputStream;
import org.bukkit.util.io.BukkitObjectOutputStream;
import ru.galeheart.core.GaleHeartCore;
import ru.galeheart.core.data.PlayerData;
import ru.galeheart.core.util.Msg;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Personal stash: a small portable storage the player fills and empties.
 * Contents survive death and disconnect; they are not dropped.
 */
public final class KitManager implements Listener {

    public static final int MAX_SLOTS = 27;

    private final GaleHeartCore plugin;
    private final Map<UUID, Inventory> open = new HashMap<>();

    public KitManager(GaleHeartCore plugin) {
        this.plugin = plugin;
    }

    public int slots(Player player) {
        int level = plugin.pass().level(player);
        int small = Math.max(1, plugin.getConfig().getInt("kit.slots-small", 9));
        int medium = Math.max(small, plugin.getConfig().getInt("kit.slots-medium", 18));
        int large = Math.max(medium, plugin.getConfig().getInt("kit.slots-large", 27));
        int mediumLevel = Math.max(1, plugin.getConfig().getInt("kit.medium-level", 25));
        int largeLevel = Math.max(mediumLevel, plugin.getConfig().getInt("kit.large-level", 50));
        if (level >= largeLevel) {
            return Math.min(MAX_SLOTS, large);
        }
        if (level >= mediumLevel) {
            return Math.min(MAX_SLOTS, medium);
        }
        return Math.min(MAX_SLOTS, small);
    }

    public void open(Player player) {
        if (plugin.combat().isTagged(player)) {
            player.sendMessage(Msg.parse(plugin.prefix() + "<red>Not while you are in combat."));
            return;
        }
        for (String world : plugin.getConfig().getStringList("kit.blocked-worlds")) {
            if (world.equalsIgnoreCase(player.getWorld().getName())) {
                player.sendMessage(Msg.parse(plugin.prefix() + "<red>Not in this world."));
                return;
            }
        }
        if (open.containsKey(player.getUniqueId())) {
            player.sendMessage(Msg.parse(plugin.prefix() + "<red>Your stash is already open."));
            return;
        }

        int size = slots(player);
        Inventory inventory = Bukkit.createInventory(new Holder(player.getUniqueId()), size,
                Msg.parse("<dark_gray>Personal stash"));
        ItemStack[] stored = deserialize(plugin.store().get(player.getUniqueId()).kitData);
        for (int index = 0; index < Math.min(size, stored.length); index++) {
            if (stored[index] != null && stored[index].getType() != Material.AIR) {
                inventory.setItem(index, stored[index]);
            }
        }
        open.put(player.getUniqueId(), inventory);
        player.openInventory(inventory);
        player.playSound(player.getLocation(), Sound.BLOCK_ENDER_CHEST_OPEN, 0.5f, 1.3f);
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (!(event.getInventory().getHolder() instanceof Holder holder)) {
            return;
        }
        if (event.getPlayer() instanceof Player player) {
            save(player, event.getInventory());
        }
        open.remove(holder.owner);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Inventory inventory = open.remove(event.getPlayer().getUniqueId());
        if (inventory != null) {
            save(event.getPlayer(), inventory);
        }
    }

    /** Saves everything currently open, used by the periodic task and on shutdown. */
    public void saveAll() {
        for (Map.Entry<UUID, Inventory> entry : open.entrySet()) {
            Player player = Bukkit.getPlayer(entry.getKey());
            if (player != null) {
                save(player, entry.getValue());
            }
        }
        open.clear();
    }

    private void save(Player player, Inventory inventory) {
        PlayerData data = plugin.store().get(player.getUniqueId());
        data.kitData = serialize(inventory.getContents());
        plugin.store().write(data);
    }

    public static String serialize(ItemStack[] items) {
        try (ByteArrayOutputStream bytes = new ByteArrayOutputStream();
             BukkitObjectOutputStream output = new BukkitObjectOutputStream(bytes)) {
            output.writeInt(items.length);
            for (ItemStack item : items) {
                output.writeObject(item);
            }
            return Base64.getEncoder().encodeToString(bytes.toByteArray());
        } catch (Exception error) {
            return "";
        }
    }

    public static ItemStack[] deserialize(String raw) {
        if (raw == null || raw.isBlank()) {
            return new ItemStack[MAX_SLOTS];
        }
        try (ByteArrayInputStream bytes = new ByteArrayInputStream(Base64.getDecoder().decode(raw));
             BukkitObjectInputStream input = new BukkitObjectInputStream(bytes)) {
            int length = input.readInt();
            if (length < 0 || length > MAX_SLOTS) {
                return new ItemStack[MAX_SLOTS];
            }
            ItemStack[] items = new ItemStack[length];
            for (int index = 0; index < length; index++) {
                items[index] = (ItemStack) input.readObject();
            }
            return items;
        } catch (Exception error) {
            return new ItemStack[MAX_SLOTS];
        }
    }

    /** Marker so the stash inventory is never confused with a normal chest. */
    public static final class Holder implements InventoryHolder {
        private final UUID owner;

        public Holder(UUID owner) {
            this.owner = owner;
        }

        public UUID owner() {
            return owner;
        }

        @Override
        public Inventory getInventory() {
            return null;
        }
    }
}
