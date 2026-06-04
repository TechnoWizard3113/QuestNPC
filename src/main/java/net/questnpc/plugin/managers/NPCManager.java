package net.questnpc.plugin.managers;

import net.questnpc.plugin.QuestNPCPlugin;
import net.questnpc.plugin.models.QuestNPC;
import org.bukkit.*;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.*;
import org.bukkit.scheduler.BukkitRunnable;

import java.io.File;
import java.io.IOException;
import java.util.*;

public class NPCManager {

    private final QuestNPCPlugin plugin;
    private final Map<String, QuestNPC> npcs = new HashMap<>();
    // entity UUID -> npc id
    private final Map<UUID, String> entityToNPC = new HashMap<>();
    private File npcFile;

    public NPCManager(QuestNPCPlugin plugin) {
        this.plugin = plugin;
    }

    public void loadNPCs() {
        removeAllNPCs();
        npcs.clear();
        entityToNPC.clear();

        npcFile = new File(plugin.getDataFolder(), "npcs.yml");
        FileConfiguration cfg = YamlConfiguration.loadConfiguration(npcFile);

        for (String id : cfg.getKeys(false)) {
            ConfigurationSection s = cfg.getConfigurationSection(id);
            if (s == null) continue;
            try {
                String name = s.getString("name", id);
                String entityType = s.getString("entity-type", "VILLAGER");
                String profession = s.getString("villager-profession", "NONE");
                List<String> questIds = s.getStringList("quests");

                ConfigurationSection loc = s.getConfigurationSection("location");
                if (loc == null) continue;
                World world = Bukkit.getWorld(loc.getString("world", "world"));
                if (world == null) { plugin.getLogger().warning("NPC '" + id + "': world not found"); continue; }
                double x = loc.getDouble("x");
                double y = loc.getDouble("y");
                double z = loc.getDouble("z");
                float yaw = (float) loc.getDouble("yaw");
                Location location = new Location(world, x, y, z, yaw, 0);

                QuestNPC npc = new QuestNPC(id, name, entityType, profession, location, questIds);
                npcs.put(id, npc);
                spawnNPC(npc);
            } catch (Exception e) {
                plugin.getLogger().warning("Failed to load NPC '" + id + "': " + e.getMessage());
            }
        }
        plugin.getLogger().info("Loaded " + npcs.size() + " NPCs.");
    }

    private void spawnNPC(QuestNPC npc) {
        Location loc = npc.getLocation();
        if (loc == null || loc.getWorld() == null) return;

        EntityType type;
        try {
            type = EntityType.valueOf(npc.getEntityType().toUpperCase());
        } catch (Exception e) {
            type = EntityType.VILLAGER;
        }

        EntityType finalType = type;
        Entity entity = loc.getWorld().spawnEntity(loc, finalType);
        entity.setCustomName(QuestNPCPlugin.colorize(npc.getDisplayName()));
        entity.setCustomNameVisible(true);

        if (entity instanceof Mob mob) {
            mob.setAI(false);
        }
        if (entity instanceof LivingEntity le) {
            le.setRemoveWhenFarAway(false);
        }
        if (entity instanceof Villager villager) {
            try {
                Registry.VILLAGER_PROFESSION.get(NamespacedKey.minecraft(npc.getVillagerProfession().toLowerCase()));
            } catch (Exception ignored) {}
        }

        npc.setSpawnedEntity(entity);
        entityToNPC.put(entity.getUniqueId(), npc.getId());
    }

    public void removeAllNPCs() {
        for (QuestNPC npc : npcs.values()) {
            if (npc.getSpawnedEntity() != null && !npc.getSpawnedEntity().isDead()) {
                npc.getSpawnedEntity().remove();
            }
        }
        entityToNPC.clear();
    }

    public void saveNPCLocation(String id, Location location) {
        npcFile = new File(plugin.getDataFolder(), "npcs.yml");
        FileConfiguration cfg = YamlConfiguration.loadConfiguration(npcFile);
        ConfigurationSection loc = cfg.createSection(id + ".location");
        loc.set("world", location.getWorld().getName());
        loc.set("x", location.getX());
        loc.set("y", location.getY());
        loc.set("z", location.getZ());
        loc.set("yaw", location.getYaw());
        try { cfg.save(npcFile); } catch (IOException e) { plugin.getLogger().warning("Could not save npcs.yml"); }
    }

    public void startParticleTask() {
        String particleName = plugin.getConfig().getString("particles.npc-particle", "VILLAGER_HAPPY");
        Particle particle;
        try { particle = Particle.valueOf(particleName); } catch (Exception e) { particle = Particle.HAPPY_VILLAGER; }
        Particle finalParticle = particle;

        new BukkitRunnable() {
            @Override public void run() {
                for (QuestNPC npc : npcs.values()) {
                    Entity e = npc.getSpawnedEntity();
                    if (e == null || e.isDead()) continue;
                    Location top = e.getLocation().add(0, 2.2, 0);
                    e.getWorld().spawnParticle(finalParticle, top, 3, 0.2, 0.1, 0.2);
                }
            }
        }.runTaskTimer(plugin, 0L, 30L);
    }

    public QuestNPC getNPCById(String id) { return npcs.get(id); }
    public QuestNPC getNPCByEntityId(UUID entityId) {
        String id = entityToNPC.get(entityId);
        return id != null ? npcs.get(id) : null;
    }
    public Collection<QuestNPC> getAllNPCs() { return npcs.values(); }
    public int getNPCCount() { return npcs.size(); }
    public Map<String, QuestNPC> getNPCMap() { return npcs; }
}
