package net.questnpc.plugin.commands;

import net.questnpc.plugin.QuestNPCPlugin;
import net.questnpc.plugin.models.PlayerQuestData;
import net.questnpc.plugin.models.Quest;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Map;

public class QuestCommand implements CommandExecutor {

    private final QuestNPCPlugin plugin;

    public QuestCommand(QuestNPCPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Player only command.");
            return true;
        }

        if (!player.hasPermission("questnpc.player")) {
            player.sendMessage(plugin.prefix() + "&cYou don't have permission.");
            return true;
        }

        String sub = args.length > 0 ? args[0].toLowerCase() : "active";

        switch (sub) {
            case "list" -> showAllQuests(player);
            case "active" -> showActive(player);
            case "abandon" -> {
                if (args.length < 2) { player.sendMessage(plugin.prefix() + "&cUsage: /quest abandon <quest-id>"); return true; }
                abandon(player, args[1]);
            }
            case "completed" -> showCompleted(player);
            default -> {
                player.sendMessage(QuestNPCPlugin.colorize(plugin.prefix() + "&6/quest active &7- Show active quests"));
                player.sendMessage(QuestNPCPlugin.colorize(plugin.prefix() + "&6/quest list &7- Show all available quests"));
                player.sendMessage(QuestNPCPlugin.colorize(plugin.prefix() + "&6/quest completed &7- Show completed quests"));
                player.sendMessage(QuestNPCPlugin.colorize(plugin.prefix() + "&6/quest abandon <id> &7- Abandon a quest"));
            }
        }
        return true;
    }

    private void showActive(Player player) {
        PlayerQuestData data = plugin.getPlayerQuestManager().getData(player.getUniqueId());
        Map<String, PlayerQuestData.ActiveQuest> active = data.getActiveQuests();
        if (active.isEmpty()) {
            player.sendMessage(plugin.prefix() + "&7No active quests. Talk to an NPC to start one!");
            return;
        }
        player.sendMessage(plugin.prefix() + "&6Active Quests:");
        for (PlayerQuestData.ActiveQuest aq : active.values()) {
            Quest quest = plugin.getQuestManager().getQuest(aq.getQuestId());
            if (quest == null) continue;
            String progress = switch (quest.getType()) {
                case KILL -> aq.getProgress() + "/" + quest.getTargetAmount() + " " + quest.getTargetMob();
                case GATHER -> {
                    int count = plugin.getPlayerQuestManager().countItem(player, quest.getTargetItem());
                    yield Math.min(count, quest.getTargetAmount()) + "/" + quest.getTargetAmount() + " " + quest.getTargetItem();
                }
                case CHAIN -> {
                    int step = aq.getCurrentStep() + 1;
                    int total = quest.getSteps() != null ? quest.getSteps().size() : 1;
                    yield "Step " + step + "/" + total;
                }
            };
            player.sendMessage("  &e" + QuestNPCPlugin.colorize(quest.getName()) + " &7[" + progress + "] &8(" + quest.getId() + ")");
        }
    }

    private void showAllQuests(Player player) {
        PlayerQuestData data = plugin.getPlayerQuestManager().getData(player.getUniqueId());
        player.sendMessage(plugin.prefix() + "&6All Quests:");
        for (Quest quest : plugin.getQuestManager().getAllQuests()) {
            String status;
            if (data.hasActiveQuest(quest.getId())) status = "&e[Active]";
            else if (data.hasCompletedQuest(quest.getId())) status = "&a[Done]";
            else status = "&7[Available]";
            player.sendMessage("  " + status + " &f" + QuestNPCPlugin.colorize(quest.getName()) + " &8- " + quest.getDescription());
        }
    }

    private void showCompleted(Player player) {
        PlayerQuestData data = plugin.getPlayerQuestManager().getData(player.getUniqueId());
        if (data.getCompletedQuests().isEmpty()) {
            player.sendMessage(plugin.prefix() + "&7No completed quests yet.");
            return;
        }
        player.sendMessage(plugin.prefix() + "&6Completed Quests:");
        for (String qId : data.getCompletedQuests().keySet()) {
            Quest quest = plugin.getQuestManager().getQuest(qId);
            String name = quest != null ? QuestNPCPlugin.colorize(quest.getName()) : qId;
            player.sendMessage("  &a✔ &f" + name);
        }
    }

    private void abandon(Player player, String questId) {
        if (plugin.getPlayerQuestManager().abandonQuest(player, questId)) {
            player.sendMessage(plugin.prefix() + "&eAbandoned quest: &f" + questId);
        } else {
            player.sendMessage(plugin.prefix() + "&cCould not abandon that quest. (Not active, or abandoning is disabled)");
        }
    }
}
