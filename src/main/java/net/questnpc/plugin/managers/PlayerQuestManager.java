package net.questnpc.plugin.managers;

import net.questnpc.plugin.QuestNPCPlugin;
import net.questnpc.plugin.models.*;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.io.IOException;
import java.util.*;

public class PlayerQuestManager {

    private final QuestNPCPlugin plugin;
    private final Map<UUID, PlayerQuestData> playerData = new HashMap<>();

    public PlayerQuestManager(QuestNPCPlugin plugin) {
        this.plugin = plugin;
    }

    // ── Data persistence ─────────────────────────────────────────────────────

    private File dataFile(UUID uuid) {
        File dir = new File(plugin.getDataFolder(), "playerdata");
        dir.mkdirs();
        return new File(dir, uuid + ".yml");
    }

    public PlayerQuestData loadPlayerData(UUID uuid) {
        PlayerQuestData data = new PlayerQuestData(uuid);
        File file = dataFile(uuid);
        if (!file.exists()) { playerData.put(uuid, data); return data; }

        FileConfiguration cfg = YamlConfiguration.loadConfiguration(file);

        // Load completed quests
        ConfigurationSection comp = cfg.getConfigurationSection("completed");
        if (comp != null) {
            for (String id : comp.getKeys(false)) {
                data.getCompletedQuests().put(id, comp.getLong(id));
            }
        }
        // Load active quests
        ConfigurationSection active = cfg.getConfigurationSection("active");
        if (active != null) {
            for (String id : active.getKeys(false)) {
                PlayerQuestData.ActiveQuest aq = new PlayerQuestData.ActiveQuest(id);
                aq.setProgress(active.getInt(id + ".progress", 0));
                aq.setCurrentStep(active.getInt(id + ".step", 0));
                aq.setStepProgress(active.getInt(id + ".step-progress", 0));
                data.getActiveQuests().put(id, aq);
            }
        }
        playerData.put(uuid, data);
        return data;
    }

    public void savePlayerData(UUID uuid) {
        PlayerQuestData data = playerData.get(uuid);
        if (data == null) return;
        FileConfiguration cfg = new YamlConfiguration();

        data.getCompletedQuests().forEach((id, ts) -> cfg.set("completed." + id, ts));
        data.getActiveQuests().forEach((id, aq) -> {
            cfg.set("active." + id + ".progress", aq.getProgress());
            cfg.set("active." + id + ".step", aq.getCurrentStep());
            cfg.set("active." + id + ".step-progress", aq.getStepProgress());
        });
        try { cfg.save(dataFile(uuid)); } catch (IOException e) {
            plugin.getLogger().warning("Could not save data for " + uuid);
        }
    }

    public void loadAllPlayerData() {
        File dir = new File(plugin.getDataFolder(), "playerdata");
        if (!dir.exists()) return;
        File[] files = dir.listFiles((d, n) -> n.endsWith(".yml"));
        if (files == null) return;
        for (File f : files) {
            try { loadPlayerData(UUID.fromString(f.getName().replace(".yml", ""))); }
            catch (Exception ignored) {}
        }
    }

    public void saveAllPlayerData() {
        playerData.keySet().forEach(this::savePlayerData);
    }

    public PlayerQuestData getData(UUID uuid) {
        return playerData.computeIfAbsent(uuid, this::loadPlayerData);
    }

    // ── Quest interaction logic ───────────────────────────────────────────────

    /**
     * Called when a player right-clicks a quest NPC.
     */
    public void handleNPCInteract(Player player, QuestNPC npc) {
        PlayerQuestData data = getData(player.getUniqueId());
        List<String> npcQuestIds = npc.getQuestIds();

        // Check if any active quest with this NPC is ready to turn in
        for (String qId : npcQuestIds) {
            if (data.hasActiveQuest(qId)) {
                Quest quest = plugin.getQuestManager().getQuest(qId);
                if (quest == null) continue;
                if (isQuestComplete(player, data, quest)) {
                    completeTurnIn(player, data, quest);
                    return;
                } else {
                    // Quest in progress - give progress reminder
                    sendProgress(player, data, quest);
                    return;
                }
            }
        }

        // Otherwise offer first available quest
        for (String qId : npcQuestIds) {
            Quest quest = plugin.getQuestManager().getQuest(qId);
            if (quest == null) continue;
            if (canAccept(data, quest)) {
                offerQuest(player, data, quest);
                return;
            }
        }

        player.sendMessage(plugin.prefix() + "&7This NPC has no quests available for you.");
    }

    private boolean canAccept(PlayerQuestData data, Quest quest) {
        if (data.hasActiveQuest(quest.getId())) return false;
        long cooldown = plugin.getConfig().getLong("quests.repeat-cooldown", 0);
        if (data.hasCompletedQuest(quest.getId())) {
            if (cooldown <= 0) return false;
            long completed = data.getCompletedQuests().get(quest.getId());
            if (System.currentTimeMillis() - completed < cooldown * 1000L) return false;
        }
        for (String req : quest.getRequires()) {
            if (!data.hasCompletedQuest(req)) return false;
        }
        return true;
    }

    private void offerQuest(Player player, PlayerQuestData data, Quest quest) {
        // Show dialog
        for (String line : quest.getDialogStart()) {
            player.sendMessage(QuestNPCPlugin.colorize("&7[NPC] " + line));
        }
        // Auto-accept
        data.startQuest(quest.getId());
        savePlayerData(player.getUniqueId());
        player.sendMessage(plugin.prefix() + "&aQuest accepted: &e" + QuestNPCPlugin.colorize(quest.getName()));
        player.sendMessage(plugin.prefix() + "&7" + quest.getDescription());

        // For CHAIN: show first step dialog
        if (quest.getType() == Quest.Type.CHAIN && quest.getSteps() != null && !quest.getSteps().isEmpty()) {
            QuestStep step = quest.getSteps().get(0);
            player.sendMessage(plugin.prefix() + "&6Step 1: &e" + step.getName());
        }
    }

    private boolean isQuestComplete(Player player, PlayerQuestData data, Quest quest) {
        PlayerQuestData.ActiveQuest aq = data.getActiveQuest(quest.getId());
        if (aq == null) return false;

        switch (quest.getType()) {
            case KILL, GATHER -> { return aq.getProgress() >= quest.getTargetAmount(); }
            case CHAIN -> {
                if (quest.getSteps() == null) return false;
                int lastStep = quest.getSteps().size() - 1;
                if (aq.getCurrentStep() < lastStep) return false;
                QuestStep step = quest.getSteps().get(aq.getCurrentStep());
                int req = step.getTargetAmount();
                int cur = aq.getStepProgress();
                if (step.getType() == Quest.Type.GATHER) {
                    // Count inventory
                    return countItem(player, step.getTargetItem()) >= req;
                }
                return cur >= req;
            }
        }
        return false;
    }

    private void completeTurnIn(Player player, PlayerQuestData data, Quest quest) {
        // Consume items if needed
        if (quest.getType() == Quest.Type.GATHER && quest.isConsumeItems()) {
            removeItems(player, quest.getTargetItem(), quest.getTargetAmount());
        }
        if (quest.getType() == Quest.Type.CHAIN && quest.getSteps() != null) {
            for (QuestStep step : quest.getSteps()) {
                if (step.getType() == Quest.Type.GATHER && step.isConsumeItems()) {
                    removeItems(player, step.getTargetItem(), step.getTargetAmount());
                }
            }
        }

        // Show dialog
        for (String line : quest.getDialogComplete()) {
            player.sendMessage(QuestNPCPlugin.colorize("&7[NPC] " + line));
        }

        // Give rewards
        giveRewards(player, quest);

        data.completeQuest(quest.getId());
        savePlayerData(player.getUniqueId());
        player.sendMessage(plugin.prefix() + "&aQuest completed: &e" + QuestNPCPlugin.colorize(quest.getName()) + "&a!");
    }

    private void sendProgress(Player player, PlayerQuestData data, Quest quest) {
        PlayerQuestData.ActiveQuest aq = data.getActiveQuest(quest.getId());
        player.sendMessage(plugin.prefix() + "&eQuest: &f" + QuestNPCPlugin.colorize(quest.getName()));
        switch (quest.getType()) {
            case KILL -> player.sendMessage(plugin.prefix() + "&7Progress: &f" + aq.getProgress() + "&7/&f" + quest.getTargetAmount() + " &7" + quest.getTargetMob() + " killed");
            case GATHER -> {
                int count = countItem(player, quest.getTargetItem());
                player.sendMessage(plugin.prefix() + "&7Collected: &f" + Math.min(count, quest.getTargetAmount()) + "&7/&f" + quest.getTargetAmount());
            }
            case CHAIN -> {
                if (quest.getSteps() != null && aq.getCurrentStep() < quest.getSteps().size()) {
                    QuestStep step = quest.getSteps().get(aq.getCurrentStep());
                    int total = quest.getSteps().size();
                    player.sendMessage(plugin.prefix() + "&7Step &f" + (aq.getCurrentStep() + 1) + "&7/&f" + total + ": &e" + step.getName());
                    if (step.getType() == Quest.Type.KILL) {
                        player.sendMessage(plugin.prefix() + "&7Kills: &f" + aq.getStepProgress() + "&7/&f" + step.getTargetAmount());
                    } else if (step.getType() == Quest.Type.GATHER) {
                        int count = countItem(player, step.getTargetItem());
                        player.sendMessage(plugin.prefix() + "&7Items: &f" + Math.min(count, step.getTargetAmount()) + "&7/&f" + step.getTargetAmount());
                    }
                }
            }
        }
    }

    private void giveRewards(Player player, Quest quest) {
        for (QuestReward reward : quest.getRewards()) {
            if (reward.getExp() > 0) {
                player.giveExp(reward.getExp());
                player.sendMessage(plugin.prefix() + "&a+" + reward.getExp() + " XP");
            }
            if (reward.getItems() != null) {
                for (QuestReward.RewardItem ri : reward.getItems()) {
                    ItemStack item = ri.toItemStack();
                    player.getInventory().addItem(item).forEach((k, v) ->
                            player.getWorld().dropItemNaturally(player.getLocation(), v));
                    player.sendMessage(plugin.prefix() + "&aReceived: &f" + item.getAmount() + "x " +
                            (item.hasItemMeta() && item.getItemMeta().hasDisplayName()
                                    ? item.getItemMeta().getDisplayName()
                                    : item.getType().name()));
                }
            }
            if (reward.getCommands() != null) {
                for (String cmd : reward.getCommands()) {
                    plugin.getServer().dispatchCommand(plugin.getServer().getConsoleSender(),
                            cmd.replace("%player%", player.getName()));
                }
            }
        }
    }

    // ── Kill / Gather progress tracking ──────────────────────────────────────

    public void onMobKill(Player player, String entityType) {
        PlayerQuestData data = getData(player.getUniqueId());
        for (PlayerQuestData.ActiveQuest aq : new ArrayList<>(data.getActiveQuests().values())) {
            Quest quest = plugin.getQuestManager().getQuest(aq.getQuestId());
            if (quest == null) continue;
            trackKill(player, data, aq, quest, entityType);
        }
        savePlayerData(player.getUniqueId());
    }

    private void trackKill(Player player, PlayerQuestData data, PlayerQuestData.ActiveQuest aq, Quest quest, String entityType) {
        switch (quest.getType()) {
            case KILL -> {
                if (quest.getTargetMob().equalsIgnoreCase(entityType)) {
                    if (aq.getProgress() < quest.getTargetAmount()) {
                        aq.incrementProgress();
                        player.sendMessage(plugin.prefix() + "&7" + QuestNPCPlugin.colorize(quest.getName()) + ": &f" + aq.getProgress() + "&7/&f" + quest.getTargetAmount());
                    }
                }
            }
            case CHAIN -> {
                if (quest.getSteps() == null || aq.getCurrentStep() >= quest.getSteps().size()) return;
                QuestStep step = quest.getSteps().get(aq.getCurrentStep());
                if (step.getType() != Quest.Type.KILL) return;
                if (step.getTargetMob().equalsIgnoreCase(entityType)) {
                    aq.incrementStepProgress();
                    player.sendMessage(plugin.prefix() + "&7Step " + (aq.getCurrentStep() + 1) + " - " + step.getName() + ": &f" + aq.getStepProgress() + "&7/&f" + step.getTargetAmount());
                    if (aq.getStepProgress() >= step.getTargetAmount()) {
                        advanceChainStep(player, aq, quest);
                    }
                }
            }
        }
    }

    private void advanceChainStep(Player player, PlayerQuestData.ActiveQuest aq, Quest quest) {
        List<QuestStep> steps = quest.getSteps();
        int next = aq.getCurrentStep() + 1;
        if (next >= steps.size()) {
            player.sendMessage(plugin.prefix() + "&aAll steps done! Return to the NPC to complete your quest.");
        } else {
            aq.advanceStep();
            QuestStep nextStep = steps.get(next);
            for (String line : nextStep.getDialogStart()) {
                player.sendMessage(QuestNPCPlugin.colorize("&7[Quest] " + line));
            }
            player.sendMessage(plugin.prefix() + "&6Next step: &e" + nextStep.getName());
        }
    }

    // ── Inventory helpers ─────────────────────────────────────────────────────

    public int countItem(Player player, String materialName) {
        try {
            org.bukkit.Material mat = org.bukkit.Material.valueOf(materialName.toUpperCase());
            int count = 0;
            for (ItemStack item : player.getInventory().getContents()) {
                if (item != null && item.getType() == mat) count += item.getAmount();
            }
            return count;
        } catch (Exception e) { return 0; }
    }

    private void removeItems(Player player, String materialName, int amount) {
        try {
            org.bukkit.Material mat = org.bukkit.Material.valueOf(materialName.toUpperCase());
            int remaining = amount;
            for (ItemStack item : player.getInventory().getContents()) {
                if (item == null || item.getType() != mat) continue;
                if (item.getAmount() <= remaining) {
                    remaining -= item.getAmount();
                    item.setAmount(0);
                } else {
                    item.setAmount(item.getAmount() - remaining);
                    remaining = 0;
                }
                if (remaining <= 0) break;
            }
        } catch (Exception e) {
            plugin.getLogger().warning("Could not remove item: " + materialName);
        }
    }

    public boolean abandonQuest(Player player, String questId) {
        if (!plugin.getConfig().getBoolean("quests.allow-abandon", true)) return false;
        PlayerQuestData data = getData(player.getUniqueId());
        if (!data.hasActiveQuest(questId)) return false;
        data.abandonQuest(questId);
        savePlayerData(player.getUniqueId());
        return true;
    }
}
