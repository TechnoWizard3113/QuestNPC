package net.questnpc.plugin.commands;

import net.questnpc.plugin.QuestNPCPlugin;
import net.questnpc.plugin.models.QuestNPC;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.List;

public class QuestNPCCommand implements CommandExecutor {

    private final QuestNPCPlugin plugin;

    public QuestNPCCommand(QuestNPCPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!sender.hasPermission("questnpc.admin")) {
            sender.sendMessage(plugin.prefix() + "&cYou don't have permission.");
            return true;
        }

        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "reload" -> {
                plugin.getQuestManager().loadQuests();
                plugin.getNPCManager().loadNPCs();
                sender.sendMessage(plugin.prefix() + "&aReloaded quests and NPCs.");
            }
            case "list" -> {
                sender.sendMessage(plugin.prefix() + "&6NPCs:");
                for (QuestNPC npc : plugin.getNPCManager().getAllNPCs()) {
                    sender.sendMessage("  &e" + npc.getId() + " &7- " + QuestNPCPlugin.colorize(npc.getDisplayName())
                            + " &7(" + npc.getQuestIds().size() + " quests)");
                }
            }
            case "create" -> {
                if (!(sender instanceof Player player)) { sender.sendMessage("&cIn-game only."); return true; }
                if (args.length < 2) { sender.sendMessage(plugin.prefix() + "&cUsage: /questnpc create <id>"); return true; }
                String id = args[1].toLowerCase();
                createNPC(player, id);
            }
            case "delete" -> {
                if (args.length < 2) { sender.sendMessage(plugin.prefix() + "&cUsage: /questnpc delete <id>"); return true; }
                deleteNPC(sender, args[1]);
            }
            case "info" -> {
                if (args.length < 2) { sender.sendMessage(plugin.prefix() + "&cUsage: /questnpc info <id>"); return true; }
                QuestNPC npc = plugin.getNPCManager().getNPCById(args[1]);
                if (npc == null) { sender.sendMessage(plugin.prefix() + "&cNPC not found."); return true; }
                sender.sendMessage(plugin.prefix() + "&6NPC: &e" + npc.getId());
                sender.sendMessage("  &7Name: " + QuestNPCPlugin.colorize(npc.getDisplayName()));
                sender.sendMessage("  &7Type: " + npc.getEntityType());
                sender.sendMessage("  &7Quests: " + String.join(", ", npc.getQuestIds()));
                if (npc.getLocation() != null) {
                    sender.sendMessage("  &7Location: " + npc.getLocation().getWorld().getName() +
                            " " + (int) npc.getLocation().getX() +
                            " " + (int) npc.getLocation().getY() +
                            " " + (int) npc.getLocation().getZ());
                }
            }
            default -> sendHelp(sender);
        }
        return true;
    }

    private void createNPC(Player player, String id) {
        File npcFile = new File(plugin.getDataFolder(), "npcs.yml");
        FileConfiguration cfg = YamlConfiguration.loadConfiguration(npcFile);
        if (cfg.contains(id)) {
            // Update location only
            cfg.set(id + ".location.world", player.getLocation().getWorld().getName());
            cfg.set(id + ".location.x", player.getLocation().getX());
            cfg.set(id + ".location.y", player.getLocation().getY());
            cfg.set(id + ".location.z", player.getLocation().getZ());
            cfg.set(id + ".location.yaw", player.getLocation().getYaw());
        } else {
            cfg.set(id + ".name", "&eNew NPC");
            cfg.set(id + ".entity-type", "VILLAGER");
            cfg.set(id + ".villager-profession", "NONE");
            cfg.set(id + ".location.world", player.getLocation().getWorld().getName());
            cfg.set(id + ".location.x", player.getLocation().getX());
            cfg.set(id + ".location.y", player.getLocation().getY());
            cfg.set(id + ".location.z", player.getLocation().getZ());
            cfg.set(id + ".location.yaw", player.getLocation().getYaw());
            cfg.set(id + ".quests", List.of());
        }
        try {
            cfg.save(npcFile);
            plugin.getNPCManager().loadNPCs();
            player.sendMessage(plugin.prefix() + "&aNPC '" + id + "' created/updated at your position.");
            player.sendMessage(plugin.prefix() + "&7Edit &fnpcs.yml &7to set the name, type, and quests.");
        } catch (IOException e) {
            player.sendMessage(plugin.prefix() + "&cFailed to save npcs.yml.");
        }
    }

    private void deleteNPC(CommandSender sender, String id) {
        File npcFile = new File(plugin.getDataFolder(), "npcs.yml");
        FileConfiguration cfg = YamlConfiguration.loadConfiguration(npcFile);
        if (!cfg.contains(id)) { sender.sendMessage(plugin.prefix() + "&cNPC not found."); return; }
        cfg.set(id, null);
        try {
            cfg.save(npcFile);
            plugin.getNPCManager().loadNPCs();
            sender.sendMessage(plugin.prefix() + "&aNPC '" + id + "' deleted.");
        } catch (IOException e) {
            sender.sendMessage(plugin.prefix() + "&cFailed to save npcs.yml.");
        }
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(QuestNPCPlugin.colorize("&8&m            &r &6QuestNPC &8&m            "));
        sender.sendMessage(QuestNPCPlugin.colorize("&e/questnpc reload &7- Reload all data"));
        sender.sendMessage(QuestNPCPlugin.colorize("&e/questnpc list &7- List all NPCs"));
        sender.sendMessage(QuestNPCPlugin.colorize("&e/questnpc create <id> &7- Create/move NPC at your position"));
        sender.sendMessage(QuestNPCPlugin.colorize("&e/questnpc delete <id> &7- Remove an NPC"));
        sender.sendMessage(QuestNPCPlugin.colorize("&e/questnpc info <id> &7- Show NPC details"));
    }
}
