package net.questnpc.plugin.listeners;

import net.questnpc.plugin.QuestNPCPlugin;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;

public class MobKillListener implements Listener {

    private final QuestNPCPlugin plugin;

    public MobKillListener(QuestNPCPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onEntityDeath(EntityDeathEvent event) {
        Player killer = event.getEntity().getKiller();
        if (killer == null) return;

        String entityType = event.getEntity().getType().name();
        plugin.getPlayerQuestManager().onMobKill(killer, entityType);
    }
}
