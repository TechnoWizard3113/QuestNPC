package net.questnpc.plugin.managers;

import net.questnpc.plugin.QuestNPCPlugin;
import net.questnpc.plugin.models.Quest;
import net.questnpc.plugin.models.QuestReward;
import net.questnpc.plugin.models.QuestStep;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.enchantments.Enchantment;

import java.io.File;
import java.util.*;

public class QuestManager {

    private final QuestNPCPlugin plugin;
    private final Map<String, Quest> quests = new HashMap<>();
    private File questFile;

    public QuestManager(QuestNPCPlugin plugin) {
        this.plugin = plugin;
    }

    public void loadQuests() {
        quests.clear();
        questFile = new File(plugin.getDataFolder(), "quests.yml");
        FileConfiguration cfg = YamlConfiguration.loadConfiguration(questFile);

        for (String id : cfg.getKeys(false)) {
            ConfigurationSection s = cfg.getConfigurationSection(id);
            if (s == null) continue;
            try {
                Quest quest = parseQuest(id, s);
                quests.put(id, quest);
            } catch (Exception e) {
                plugin.getLogger().warning("Failed to load quest '" + id + "': " + e.getMessage());
            }
        }
        plugin.getLogger().info("Loaded " + quests.size() + " quests.");
    }

    private Quest parseQuest(String id, ConfigurationSection s) {
        String name = s.getString("name", id);
        String description = s.getString("description", "");
        Quest.Type type = Quest.Type.valueOf(s.getString("type", "KILL").toUpperCase());
        String npcId = s.getString("npc", "");
        List<String> requires = s.getStringList("requires");
        List<String> dialogStart = s.getStringList("dialog-start");
        List<String> dialogComplete = s.getStringList("dialog-complete");
        List<QuestReward> rewards = parseRewards(s.getConfigurationSection("rewards"));

        Quest quest = new Quest(id, name, description, type, npcId, requires, dialogStart, dialogComplete, rewards);

        switch (type) {
            case KILL -> {
                quest.setTargetMob(s.getString("target-mob", "ZOMBIE"));
                quest.setTargetName(s.getString("target-name", ""));
                quest.setTargetAmount(s.getInt("target-amount", 1));
            }
            case GATHER -> {
                quest.setTargetItem(s.getString("target-item", "DIRT"));
                quest.setTargetAmount(s.getInt("target-amount", 1));
                quest.setConsumeItems(s.getBoolean("consume-items", true));
            }
            case CHAIN -> {
                List<QuestStep> steps = new ArrayList<>();
                ConfigurationSection stepsCfg = s.getConfigurationSection("steps");
                if (stepsCfg != null) {
                    for (String stepId : stepsCfg.getKeys(false)) {
                        ConfigurationSection ss = stepsCfg.getConfigurationSection(stepId);
                        if (ss == null) continue;
                        steps.add(parseStep(stepId, ss));
                    }
                }
                quest.setSteps(steps);
            }
        }
        return quest;
    }

    private QuestStep parseStep(String id, ConfigurationSection s) {
        String name = s.getString("name", id);
        Quest.Type type = Quest.Type.valueOf(s.getString("type", "KILL").toUpperCase());
        List<String> dialogStart = s.getStringList("dialog-start");
        List<String> dialogComplete = s.getStringList("dialog-complete");

        QuestStep step = new QuestStep(id, name, type, dialogStart, dialogComplete);

        if (type == Quest.Type.KILL) {
            step.setTargetMob(s.getString("target-mob", "ZOMBIE"));
            step.setTargetAmount(s.getInt("target-amount", 1));
        } else if (type == Quest.Type.GATHER) {
            step.setTargetItem(s.getString("target-item", "DIRT"));
            step.setTargetAmount(s.getInt("target-amount", 1));
            step.setConsumeItems(s.getBoolean("consume-items", true));
        }
        return step;
    }

    private List<QuestReward> parseRewards(ConfigurationSection s) {
        List<QuestReward> list = new ArrayList<>();
        if (s == null) return list;

        int exp = s.getInt("exp", 0);
        double money = s.getDouble("money", 0);
        List<String> commands = s.getStringList("commands");
        List<QuestReward.RewardItem> items = new ArrayList<>();

        List<?> itemList = s.getList("items");
        if (itemList != null) {
            for (Object obj : itemList) {
                if (obj instanceof Map<?, ?> map) {
                    try {
                        Material mat = Material.valueOf(String.valueOf(map.get("type")).toUpperCase());
                        int amount = map.containsKey("amount") ? Integer.parseInt(String.valueOf(map.get("amount"))) : 1;
                        String name = map.containsKey("name") ? String.valueOf(map.get("name")) : null;
                        @SuppressWarnings("unchecked")
                        List<String> lore = map.containsKey("lore") ? (List<String>) map.get("lore") : null;
                        Map<Enchantment, Integer> enchantments = new HashMap<>();
                        if (map.containsKey("enchantments")) {
                            @SuppressWarnings("unchecked")
                            Map<String, Integer> enchMap = (Map<String, Integer>) map.get("enchantments");
                            enchMap.forEach((key, val) -> {
                                Enchantment ench = Enchantment.getByName(key);
                                if (ench != null) enchantments.put(ench, val);
                            });
                        }
                        items.add(new QuestReward.RewardItem(mat, amount, name, lore, enchantments));
                    } catch (Exception e) {
                        plugin.getLogger().warning("Invalid reward item: " + e.getMessage());
                    }
                }
            }
        }

        list.add(new QuestReward(exp, money, items, commands));
        return list;
    }

    public Quest getQuest(String id) { return quests.get(id); }
    public Collection<Quest> getAllQuests() { return quests.values(); }
    public int getQuestCount() { return quests.size(); }
}
