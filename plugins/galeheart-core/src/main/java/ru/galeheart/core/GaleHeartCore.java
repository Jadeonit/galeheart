package ru.galeheart.core;

import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;
import ru.galeheart.core.combat.CombatManager;
import ru.galeheart.core.bounty.BountyManager;
import ru.galeheart.core.chat.ChatListener;
import ru.galeheart.core.chat.ChatManager;
import ru.galeheart.core.command.GaleCommand;
import ru.galeheart.core.data.DataStore;
import ru.galeheart.core.hearts.HeartManager;
import ru.galeheart.core.kit.KitManager;
import ru.galeheart.core.news.NewsManager;
import ru.galeheart.core.notify.DiscordNotifier;
import ru.galeheart.core.onboarding.StarterKit;
import ru.galeheart.core.achievement.AchievementGui;
import ru.galeheart.core.achievement.AchievementManager;
import ru.galeheart.core.pass.LockerGui;
import ru.galeheart.core.pass.PassGui;
import ru.galeheart.core.pass.PassManager;
import ru.galeheart.core.quest.QuestManager;
import ru.galeheart.core.season.SeasonManager;
import ru.galeheart.core.spawn.SpawnManager;
import ru.galeheart.core.tweaks.Tweaks;
import ru.galeheart.core.trade.RestockManager;
import ru.galeheart.core.ward.WardManager;

/** Hearts, cooldowns, cooling, seasons and quests for GaleHeart SMP. */
public final class GaleHeartCore extends JavaPlugin {

    private DataStore store;
    private HeartManager hearts;
    private CombatManager combat;
    private SeasonManager season;
    private QuestManager quests;
    private DiscordNotifier notifier;
    private SpawnManager spawn;
    private BountyManager bounty;
    private PassManager pass;
    private PassGui passGui;
    private LockerGui lockerGui;
    private AchievementManager achievements;
    private AchievementGui achievementGui;
    private ChatManager chat;
    private StarterKit kit;
    private Tweaks tweaks;
    private KitManager kits;
    private WardManager wards;
    private RestockManager restock;
    private NewsManager news;

    private String prefix = "<gradient:#4FA9C9:#C8324B>[GaleHeart]</gradient> ";

    @Override
    public void onEnable() {
        saveDefaultConfig();
        prefix = getConfig().getString("prefix", prefix);

        store = new DataStore(this);
        store.load();

        hearts = new HeartManager(this);
        combat = new CombatManager(this);
        notifier = new DiscordNotifier(this);
        season = new SeasonManager(this);
        quests = new QuestManager(this);
        spawn = new SpawnManager(this);
        bounty = new BountyManager(this);
        pass = new PassManager(this);
        passGui = new PassGui(this);
        lockerGui = new LockerGui(this);
        achievements = new AchievementManager(this);
        achievementGui = new AchievementGui(this);
        chat = new ChatManager(this);
        kit = new StarterKit(this);
        tweaks = new Tweaks(this);
        kits = new KitManager(this);
        wards = new WardManager(this);
        restock = new RestockManager(this);
        news = new NewsManager(this);

        getServer().getPluginManager().registerEvents(new CoreListener(this), this);
        getServer().getPluginManager().registerEvents(new ChatListener(this), this);
        getServer().getPluginManager().registerEvents(passGui, this);
        getServer().getPluginManager().registerEvents(lockerGui, this);
        getServer().getPluginManager().registerEvents(achievementGui, this);
        getServer().getPluginManager().registerEvents(tweaks, this);
        getServer().getPluginManager().registerEvents(kits, this);
        getServer().getPluginManager().registerEvents(wards, this);
        getServer().getPluginManager().registerEvents(restock, this);
        wards.registerRecipes();
        tweaks.registerRecipes();

        GaleCommand executor = new GaleCommand(this);
        for (String name : new String[]{"hearts", "top", "season", "quest", "pass", "grant", "bounty",
                "locker", "achievements", "cosmetic", "news", "kit", "ward"}) {
            PluginCommand command = getCommand(name);
            if (command != null) {
                command.setExecutor(executor);
            }
        }

        Bukkit.getScheduler().runTaskTimer(this, hearts::coolingTick, 20L * 300, 20L * 600);
        Bukkit.getScheduler().runTaskTimer(this, quests::tickAll, 20L * 5, 20L * 5);
        Bukkit.getScheduler().runTaskTimer(this, bounty::tick, 20L * 10, 20L * 10);
        Bukkit.getScheduler().runTaskTimer(this, pass::tickPlaytime, 20L * 60, 20L * 60);
        Bukkit.getScheduler().runTaskTimer(this, pass::trailTick, 10L, 10L);
        Bukkit.getScheduler().runTaskTimer(this, store::saveAll, 20L * 300, 20L * 300);
        Bukkit.getScheduler().runTaskTimer(this, kits::saveAll, 20L * 30, 20L * 30);

        getLogger().info("GaleHeartCore enabled: " + quests.quests().size() + " quests, max "
                + hearts.max() + " hearts.");
    }

    @Override
    public void onDisable() {
        if (kits != null) {
            kits.saveAll();
        }
        if (store != null) {
            store.saveAll();
        }
    }

    public DataStore store() {
        return store;
    }

    public HeartManager hearts() {
        return hearts;
    }

    public CombatManager combat() {
        return combat;
    }

    public SeasonManager season() {
        return season;
    }

    public QuestManager quests() {
        return quests;
    }

    public DiscordNotifier notifier() {
        return notifier;
    }

    public SpawnManager spawn() {
        return spawn;
    }

    public BountyManager bounty() {
        return bounty;
    }

    public PassManager pass() {
        return pass;
    }

    public PassGui passGui() {
        return passGui;
    }

    public LockerGui lockerGui() {
        return lockerGui;
    }

    public AchievementManager achievements() {
        return achievements;
    }

    public AchievementGui achievementsGui() {
        return achievementGui;
    }

    public ChatManager chat() {
        return chat;
    }

    public StarterKit kit() {
        return kit;
    }

    public NewsManager news() {
        return news;
    }

    public KitManager kits() {
        return kits;
    }

    public WardManager wards() {
        return wards;
    }

    public RestockManager trades() {
        return restock;
    }

    public String prefix() {
        return prefix;
    }
}
