package net.questnpc.plugin;

import net.questnpc.plugin.commands.QuestCommand;
import net.questnpc.plugin.commands.QuestNPCCommand;
import net.questnpc.plugin.listeners.EntityInteractListener;
import net.questnpc.plugin.listeners.MobKillListener;
import net.questnpc.plugin.listeners.PlayerJoinQuitListener;
import net.questnpc.plugin.managers.NPCManager;
import net.questnpc.plugin.managers.PlayerQuestManager;
import net.questnpc.plugin.managers.QuestManager;
import org.bukkit.plugin.java.JavaPlugin;

public class QuestNPCPlugin extends JavaPlugin {

    private static QuestNPCPlugin instance;
    private QuestManager questManager;
    private NPCManager npcManager;
    private PlayerQuestManager playerQuestManager;

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();

        // Copy default data files if missing
        saveResource("quests.yml", false);
        saveResource("npcs.yml", false);

        // Initialize managers
        questManager = new QuestManager(this);
        playerQuestManager = new PlayerQuestManager(this);
        npcManager = new NPCManager(this);

        // Load data
        questManager.loadQuests();
        npcManager.loadNPCs();
        playerQuestManager.loadAllPlayerData();

        // Register commands
        getCommand("questnpc").setExecutor(new QuestNPCCommand(this));
        getCommand("quest").setExecutor(new QuestCommand(this));

        // Register listeners
        getServer().getPluginManager().registerEvents(new EntityInteractListener(this), this);
        getServer().getPluginManager().registerEvents(new MobKillListener(this), this);
        getServer().getPluginManager().registerEvents(new PlayerJoinQuitListener(this), this);

        // Start NPC particle task
        if (getConfig().getBoolean("particles.enabled", true)) {
            npcManager.startParticleTask();
        }

        getLogger().info("QuestNPC enabled! Loaded "
                + questManager.getQuestCount() + " quests and "
                + npcManager.getNPCCount() + " NPCs.");
    }

    @Override
    public void onDisable() {
        if (npcManager != null) npcManager.removeAllNPCs();
        if (playerQuestManager != null) playerQuestManager.saveAllPlayerData();
        getLogger().info("QuestNPC disabled. All data saved.");
    }

    public static QuestNPCPlugin getInstance() { return instance; }
    public QuestManager getQuestManager() { return questManager; }
    public NPCManager getNPCManager() { return npcManager; }
    public PlayerQuestManager getPlayerQuestManager() { return playerQuestManager; }

    public String prefix() {
        return colorize(getConfig().getString("prefix", "&8[&6QuestNPC&8]&r "));
    }

    public static String colorize(String s) {
        return s == null ? "" : org.bukkit.ChatColor.translateAlternateColorCodes('&', s);
    }
}
