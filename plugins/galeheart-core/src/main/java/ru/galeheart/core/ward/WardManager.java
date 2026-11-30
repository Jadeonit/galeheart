package ru.galeheart.core.ward;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.event.inventory.PrepareGrindstoneEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.inventory.AnvilInventory;
import org.bukkit.inventory.CraftingInventory;
import org.bukkit.inventory.GrindstoneInventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapelessRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import ru.galeheart.core.GaleHeartCore;
import ru.galeheart.core.util.Msg;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Wards: items that carry protection against one weather anomaly, socketed into
 * armour or an offhand item through an anvil.
 */
public final class WardManager implements Listener {

    public enum Type {
        ACID("Acid", "acid_rain", Material.SLIME_BALL, "<green>"),
        FIRE("Fire", "fire_rain", Material.MAGMA_CREAM, "<gold>"),
        FROST("Frost", "blizzard", Material.BLUE_ICE, "<aqua>"),
        SAND("Sandstorm", "sandstorm", Material.SAND, "<yellow>"),
        TOXIN("Toxin", "toxic_fog", Material.SPIDER_EYE, "<dark_green>"),
        THUNDER("Thunder", "thunderstorm", Material.LIGHTNING_ROD, "<light_purple>"),
        VOID("Void", "void_storm", Material.ENDER_EYE, "<dark_purple>");

        private final String label;
        private final String weatherKey;
        private final Material material;
        private final String colour;

        Type(String label, String weatherKey, Material material, String colour) {
            this.label = label;
            this.weatherKey = weatherKey;
            this.material = material;
            this.colour = colour;
        }

        public String label() {
            return label;
        }

        /** Matches the weather plugin's anomaly type names, lower case. */
        public String weatherKey() {
            return weatherKey;
        }

        public Material material() {
            return material;
        }

        public String colour() {
            return colour;
        }

        public static Type parse(String raw) {
            if (raw == null) {
                return null;
            }
            for (Type type : values()) {
                if (type.name().equalsIgnoreCase(raw) || type.weatherKey().equalsIgnoreCase(raw)) {
                    return type;
                }
            }
            return null;
        }
    }

    public static final int MAX_LEVEL = 5;
    public static final int ARMOUR_SOCKETS = 2;
    public static final int OFFHAND_SOCKETS = 1;

    private final GaleHeartCore plugin;
    private final NamespacedKey wardTypeKey;
    private final NamespacedKey wardLevelKey;
    private final NamespacedKey socketKey;
    private final NamespacedKey socketsKey;
    private final NamespacedKey catalystKey;
    private final NamespacedKey pocketKey;
    private final NamespacedKey returnKey;

    public WardManager(GaleHeartCore plugin) {
        this.plugin = plugin;
        this.wardTypeKey = new NamespacedKey(plugin, "ward_type");
        this.wardLevelKey = new NamespacedKey(plugin, "ward_level");
        this.socketKey = new NamespacedKey(plugin, "ward_slot_type");
        this.socketsKey = new NamespacedKey(plugin, "ward_sockets");
        this.catalystKey = new NamespacedKey(plugin, "ward_catalyst");
        this.pocketKey = new NamespacedKey(plugin, "ward_pocket");
        this.returnKey = new NamespacedKey(plugin, "ward_return");
    }

    // ------------------------------------------------------------ items

    public ItemStack pocket() {
        ItemStack stack = new ItemStack(Material.LEATHER);
        ItemMeta meta = stack.getItemMeta();
        meta.displayName(Msg.parse("<gold>Ward Pocket"));
        List<Component> lore = new ArrayList<>();
        lore.add(Msg.parse("<gray>Combine with armour in an anvil"));
        lore.add(Msg.parse("<gray>to add one ward socket"));
        lore.add(Msg.parse("<dark_gray>Armour: 2 sockets, offhand: 1"));
        meta.lore(lore);
        meta.getPersistentDataContainer().set(pocketKey, PersistentDataType.BYTE, (byte) 1);
        stack.setItemMeta(meta);
        return stack;
    }

    public ItemStack ward(Type type, int level) {
        int clamped = Math.max(1, Math.min(MAX_LEVEL, level));
        ItemStack stack = new ItemStack(Material.AMETHYST_SHARD);
        ItemMeta meta = stack.getItemMeta();
        meta.displayName(Msg.parse(type.colour() + type.label() + " Ward " + roman(clamped)));
        List<Component> lore = new ArrayList<>();
        lore.add(Msg.parse("<gray>Blocks <white>" + (clamped * 20) + "%<gray> of " + type.label().toLowerCase(Locale.ROOT)));
        lore.add(Msg.parse("<gray>Combine with armour in an anvil"));
        lore.add(Msg.parse("<dark_gray>Level " + clamped + "/5"));
        meta.lore(lore);
        meta.setCustomModelData(100 + type.ordinal() * 5 + clamped);
        if (clamped >= 4) {
            meta.addEnchant(Enchantment.UNBREAKING, 1, true);
            meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
        }
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        pdc.set(wardTypeKey, PersistentDataType.STRING, type.name());
        pdc.set(wardLevelKey, PersistentDataType.INTEGER, clamped);
        stack.setItemMeta(meta);
        return stack;
    }

    public ItemStack catalyst(int level) {
        int clamped = Math.max(2, Math.min(MAX_LEVEL, level));
        ItemStack stack = new ItemStack(Material.NETHERITE_SCRAP);
        ItemMeta meta = stack.getItemMeta();
        meta.displayName(Msg.parse("<light_purple>Ward Catalyst " + roman(clamped)));
        List<Component> lore = new ArrayList<>();
        lore.add(Msg.parse("<gray>Combine with a ward in a crafting table"));
        lore.add(Msg.parse("<gray>to raise it to level " + clamped));
        meta.lore(lore);
        meta.setCustomModelData(200 + clamped);
        meta.getPersistentDataContainer().set(catalystKey, PersistentDataType.INTEGER, clamped);
        stack.setItemMeta(meta);
        return stack;
    }

    // ------------------------------------------------------------ recipes

    public void registerRecipes() {
        if (!plugin.getConfig().getBoolean("wards.enabled", true)) {
            return;
        }
        // pocket
        ShapelessRecipe pocket = new ShapelessRecipe(new NamespacedKey(plugin, "ward_pocket"), pocket());
        pocket.addIngredient(2, Material.LEATHER);
        pocket.addIngredient(Material.IRON_BLOCK);
        pocket.addIngredient(2, Material.AMETHYST_SHARD);
        add(pocket, "ward_pocket");

        // level 1 wards
        for (Type type : Type.values()) {
            ShapelessRecipe recipe = new ShapelessRecipe(
                    new NamespacedKey(plugin, "ward_" + type.name().toLowerCase(Locale.ROOT) + "_1"),
                    ward(type, 1));
            recipe.addIngredient(4, Material.AMETHYST_SHARD);
            recipe.addIngredient(2, Material.PHANTOM_MEMBRANE);
            recipe.addIngredient(type.material());
            add(recipe, "ward_" + type.name().toLowerCase(Locale.ROOT) + "_1");
        }

        // catalysts 2..5
        addCatalyst(2, List.of(
                new Ingredient(Material.AMETHYST_SHARD, 6),
                new Ingredient(Material.PHANTOM_MEMBRANE, 3)));
        addCatalyst(3, List.of(
                new Ingredient(Material.NETHERITE_SCRAP, 1),
                new Ingredient(Material.ECHO_SHARD, 4),
                new Ingredient(Material.PHANTOM_MEMBRANE, 2)));
        addCatalyst(4, List.of(
                new Ingredient(Material.NETHERITE_SCRAP, 2),
                new Ingredient(Material.ECHO_SHARD, 6),
                new Ingredient(Material.HEART_OF_THE_SEA, 1)));
        addCatalyst(5, List.of(
                new Ingredient(Material.NETHERITE_INGOT, 1),
                new Ingredient(Material.ECHO_SHARD, 7),
                new Ingredient(Material.HEART_OF_THE_SEA, 1)));

        // upgrades: ward level N + catalyst N+1, handled in onPrepareCraft
    }

    private record Ingredient(Material material, int amount) {
    }

    private void addCatalyst(int level, List<Ingredient> ingredients) {
        ShapelessRecipe recipe = new ShapelessRecipe(
                new NamespacedKey(plugin, "ward_catalyst_" + level), catalyst(level));
        for (Ingredient ingredient : ingredients) {
            recipe.addIngredient(ingredient.amount(), ingredient.material());
        }
        add(recipe, "ward_catalyst_" + level);
    }

    private void add(ShapelessRecipe recipe, String keyName) {
        NamespacedKey key = new NamespacedKey(plugin, keyName);
        Bukkit.removeRecipe(key);
        Bukkit.addRecipe(recipe);
    }

    // ------------------------------------------------------------ sockets

    public boolean isWard(ItemStack stack) {
        return stack != null && stack.hasItemMeta()
                && stack.getItemMeta().getPersistentDataContainer().has(wardTypeKey, PersistentDataType.STRING);
    }

    public boolean isPocket(ItemStack stack) {
        return stack != null && stack.hasItemMeta()
                && stack.getItemMeta().getPersistentDataContainer().has(pocketKey, PersistentDataType.BYTE);
    }

    public boolean isCatalyst(ItemStack stack) {
        return stack != null && stack.hasItemMeta()
                && stack.getItemMeta().getPersistentDataContainer().has(catalystKey, PersistentDataType.INTEGER);
    }

    public boolean isSocketable(ItemStack stack) {
        if (stack == null) {
            return false;
        }
        Material type = stack.getType();
        return type.name().endsWith("_HELMET") || type.name().endsWith("_CHESTPLATE")
                || type.name().endsWith("_LEGGINGS") || type.name().endsWith("_BOOTS")
                || type == Material.SHIELD || type == Material.TOTEM_OF_UNDYING
                || type == Material.ELYTRA || type == Material.TURTLE_HELMET;
    }

    public int maxSockets(ItemStack stack) {
        if (stack == null) {
            return 0;
        }
        String name = stack.getType().name();
        if (name.endsWith("_HELMET") || name.endsWith("_CHESTPLATE")
                || name.endsWith("_LEGGINGS") || name.endsWith("_BOOTS")) {
            return ARMOUR_SOCKETS;
        }
        return OFFHAND_SOCKETS;
    }

    public int sockets(ItemStack stack) {
        if (stack == null || !stack.hasItemMeta()) {
            return 0;
        }
        return stack.getItemMeta().getPersistentDataContainer()
                .getOrDefault(socketsKey, PersistentDataType.INTEGER, 0);
    }

    public ItemStack addSocket(ItemStack armour) {
        int current = sockets(armour);
        if (current >= maxSockets(armour)) {
            return null;
        }
        ItemStack copy = armour.clone();
        ItemMeta meta = copy.getItemMeta();
        meta.getPersistentDataContainer().set(socketsKey, PersistentDataType.INTEGER, current + 1);
        copy.setItemMeta(meta);
        return describe(copy);
    }

    public ItemStack addWard(ItemStack armour, ItemStack ward) {
        int current = sockets(armour);
        if (current <= 0) {
            return null;
        }
        ItemMeta wardMeta = ward.getItemMeta();
        String type = wardMeta.getPersistentDataContainer().get(wardTypeKey, PersistentDataType.STRING);
        int level = wardMeta.getPersistentDataContainer().getOrDefault(wardLevelKey, PersistentDataType.INTEGER, 1);
        int free = -1;
        for (int slot = 1; slot <= current; slot++) {
            String stored = armour.getItemMeta().getPersistentDataContainer()
                    .get(new NamespacedKey(plugin, "ward_slot_type_" + slot), PersistentDataType.STRING);
            if (stored == null || stored.isBlank()) {
                free = slot;
                break;
            }
        }
        if (free < 0) {
            return null;
        }
        ItemStack copy = armour.clone();
        ItemMeta meta = copy.getItemMeta();
        meta.getPersistentDataContainer().set(new NamespacedKey(plugin, "ward_slot_type_" + free),
                PersistentDataType.STRING, type);
        meta.getPersistentDataContainer().set(new NamespacedKey(plugin, "ward_slot_level_" + free),
                PersistentDataType.INTEGER, level);
        copy.setItemMeta(meta);
        return describe(copy);
    }

    /** Rewrites the ward lines in the lore so the item always shows its state. */
    public ItemStack describe(ItemStack stack) {
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) {
            return stack;
        }
        List<Component> lore = meta.lore() == null ? new ArrayList<>() : new ArrayList<>(meta.lore());
        lore.removeIf(line -> {
            String text = net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText().serialize(line);
            return text.startsWith("Sockets:") || text.startsWith("Ward:");
        });
        int total = sockets(stack);
        if (total > 0) {
            lore.add(Msg.parse("<dark_gray>Sockets: " + total + "/" + maxSockets(stack)));
            for (int slot = 1; slot <= total; slot++) {
                String type = meta.getPersistentDataContainer()
                        .get(new NamespacedKey(plugin, "ward_slot_type_" + slot), PersistentDataType.STRING);
                int level = meta.getPersistentDataContainer()
                        .getOrDefault(new NamespacedKey(plugin, "ward_slot_level_" + slot), PersistentDataType.INTEGER, 0);
                Type parsed = Type.parse(type);
                if (parsed == null) {
                    lore.add(Msg.parse("<dark_gray>Ward: <gray>empty"));
                } else {
                    lore.add(Msg.parse("<dark_gray>Ward: " + parsed.colour() + parsed.label() + " " + roman(level)
                            + " <gray>(" + (level * 20) + "%)"));
                }
            }
        }
        meta.lore(lore);
        stack.setItemMeta(meta);
        return stack;
    }

    @EventHandler
    public void onPrepareCraft(PrepareItemCraftEvent event) {
        if (!plugin.getConfig().getBoolean("wards.enabled", true)) {
            return;
        }
        CraftingInventory inventory = event.getInventory();
        ItemStack ward = null;
        ItemStack catalyst = null;
        for (ItemStack item : inventory.getMatrix()) {
            if (item == null || item.getType() == Material.AIR) {
                continue;
            }
            if (isWard(item)) {
                if (ward != null) {
                    return;
                }
                ward = item;
            } else if (isCatalyst(item)) {
                if (catalyst != null) {
                    return;
                }
                catalyst = item;
            } else {
                return;
            }
        }
        if (ward == null || catalyst == null) {
            return;
        }
        ItemMeta wardMeta = ward.getItemMeta();
        Type type = Type.parse(wardMeta.getPersistentDataContainer().get(wardTypeKey, PersistentDataType.STRING));
        int level = wardMeta.getPersistentDataContainer().getOrDefault(wardLevelKey, PersistentDataType.INTEGER, 1);
        int target = catalyst.getItemMeta().getPersistentDataContainer()
                .getOrDefault(catalystKey, PersistentDataType.INTEGER, 0);
        if (type == null || target != level + 1) {
            return;
        }
        inventory.setResult(ward(type, target));
    }

    @EventHandler
    public void onPrepareGrindstone(PrepareGrindstoneEvent event) {
        if (!plugin.getConfig().getBoolean("wards.enabled", true)) {
            return;
        }
        GrindstoneInventory inventory = event.getInventory();
        ItemStack top = inventory.getItem(0);
        ItemStack bottom = inventory.getItem(1);
        if (top == null || top.getType().isAir() || sockets(top) <= 0) {
            return;
        }
        if (bottom != null && !bottom.getType().isAir()) {
            return;
        }
        ItemStack stripped = top.clone();
        ItemMeta meta = stripped.getItemMeta();
        if (meta == null) {
            return;
        }
        StringBuilder removed = new StringBuilder();
        int total = sockets(stripped);
        for (int slot = 1; slot <= total; slot++) {
            NamespacedKey typeKey = new NamespacedKey(plugin, "ward_slot_type_" + slot);
            NamespacedKey levelKey = new NamespacedKey(plugin, "ward_slot_level_" + slot);
            String type = meta.getPersistentDataContainer().get(typeKey, PersistentDataType.STRING);
            int level = meta.getPersistentDataContainer().getOrDefault(levelKey, PersistentDataType.INTEGER, 0);
            if (type != null && !type.isBlank()) {
                if (!removed.isEmpty()) {
                    removed.append(',');
                }
                removed.append(type).append(':').append(level);
            }
            meta.getPersistentDataContainer().remove(typeKey);
            meta.getPersistentDataContainer().remove(levelKey);
        }
        if (removed.isEmpty()) {
            return;
        }
        meta.getPersistentDataContainer().set(returnKey, PersistentDataType.STRING, removed.toString());
        stripped.setItemMeta(meta);
        event.setResult(describe(stripped));
    }

    @EventHandler
    public void onGrindstoneTake(InventoryClickEvent event) {
        if (event.getInventory().getType() != InventoryType.GRINDSTONE || event.getRawSlot() != 2) {
            return;
        }
        ItemStack current = event.getCurrentItem();
        if (current == null || !current.hasItemMeta()) {
            return;
        }
        String removed = current.getItemMeta().getPersistentDataContainer()
                .get(returnKey, PersistentDataType.STRING);
        if (removed == null || removed.isBlank()) {
            return;
        }
        Player player = event.getWhoClicked() instanceof Player p ? p : null;
        if (player == null) {
            return;
        }
        ItemMeta meta = current.getItemMeta();
        meta.getPersistentDataContainer().remove(returnKey);
        current.setItemMeta(meta);
        Bukkit.getScheduler().runTask(plugin, () -> {
            for (String part : removed.split(",")) {
                String[] bits = part.split(":");
                Type type = Type.parse(bits[0]);
                if (type == null) {
                    continue;
                }
                int level = 1;
                if (bits.length > 1) {
                    try {
                        level = Integer.parseInt(bits[1]);
                    } catch (NumberFormatException ignored) {
                        level = 1;
                    }
                }
                player.getInventory().addItem(ward(type, level));
            }
            player.sendMessage(Msg.parse(plugin.prefix() + "<green>Wards removed from the armour."));
        });
    }

    @EventHandler
    public void onPrepareAnvil(PrepareAnvilEvent event) {
        if (!plugin.getConfig().getBoolean("wards.enabled", true)) {
            return;
        }
        AnvilInventory inventory = event.getInventory();
        ItemStack base = inventory.getItem(0);
        ItemStack addition = inventory.getItem(1);
        if (base == null || addition == null) {
            return;
        }
        ItemStack result = null;
        if (isPocket(addition) && isSocketable(base)) {
            result = addSocket(base);
        } else if (isWard(addition) && isSocketable(base)) {
            result = addWard(base, addition);
        }
        if (result == null) {
            return;
        }
        event.setResult(result);
        inventory.setRepairCost(1);
        inventory.setMaximumRepairCost(999);
    }

    private static String roman(int level) {
        return switch (level) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            default -> "V";
        };
    }

    /** Highest ward level a player is wearing for this weather key, 0 if none. */
    public int wornLevel(Player player, String weatherKey) {
        int best = 0;
        List<ItemStack> items = new ArrayList<>(List.of(player.getInventory().getArmorContents()));
        items.add(player.getInventory().getItemInOffHand());
        for (ItemStack item : items) {
            if (item == null || !item.hasItemMeta()) {
                continue;
            }
            PersistentDataContainer pdc = item.getItemMeta().getPersistentDataContainer();
            int total = pdc.getOrDefault(socketsKey, PersistentDataType.INTEGER, 0);
            for (int slot = 1; slot <= total; slot++) {
                String type = pdc.get(new NamespacedKey(plugin, "ward_slot_type_" + slot), PersistentDataType.STRING);
                int level = pdc.getOrDefault(new NamespacedKey(plugin, "ward_slot_level_" + slot),
                        PersistentDataType.INTEGER, 0);
                Type parsed = Type.parse(type);
                if (parsed != null && parsed.weatherKey().equalsIgnoreCase(weatherKey)) {
                    best = Math.max(best, level);
                }
            }
        }
        return best;
    }
}
