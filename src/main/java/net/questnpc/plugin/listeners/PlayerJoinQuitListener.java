package net.questnpc.plugin.listeners;

import net.questnpc.plugin.QuestNPCPlugin;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public class PlayerJoinQuitListener implements Listener {

    private final QuestNPCPlugin plugin;

    public PlayerJoinQuitListener(QuestNPCPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        plugin.getPlayerQuestManager().loadPlayerData(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        plugin.getPlayerQuestManager().savePlayerData(event.getPlayer().getUniqueId());
    }
}
