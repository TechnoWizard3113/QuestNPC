package net.questnpc.plugin.listeners;

import net.questnpc.plugin.QuestNPCPlugin;
import net.questnpc.plugin.models.QuestNPC;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;

public class EntityInteractListener implements Listener {

    private final QuestNPCPlugin plugin;

    public EntityInteractListener(QuestNPCPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPlayerInteractEntity(PlayerInteractEntityEvent event) {
        // Only handle main hand to avoid double-fire
        if (event.getHand() != EquipmentSlot.HAND) return;

        QuestNPC npc = plugin.getNPCManager().getNPCByEntityId(event.getRightClicked().getUniqueId());
        if (npc == null) return;

        event.setCancelled(true);
        Player player = event.getPlayer();
        plugin.getPlayerQuestManager().handleNPCInteract(player, npc);
    }
}
