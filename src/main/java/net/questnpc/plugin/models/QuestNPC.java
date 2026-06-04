package net.questnpc.plugin.models;

import org.bukkit.Location;
import org.bukkit.entity.Entity;

import java.util.List;

public class QuestNPC {

    private final String id;
    private String displayName;
    private String entityType;
    private String villagerProfession;
    private Location location;
    private List<String> questIds;
    private Entity spawnedEntity;

    public QuestNPC(String id, String displayName, String entityType,
                    String villagerProfession, Location location, List<String> questIds) {
        this.id = id;
        this.displayName = displayName;
        this.entityType = entityType;
        this.villagerProfession = villagerProfession;
        this.location = location;
        this.questIds = questIds;
    }

    public String getId() { return id; }
    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }
    public String getEntityType() { return entityType; }
    public String getVillagerProfession() { return villagerProfession; }
    public Location getLocation() { return location; }
    public void setLocation(Location location) { this.location = location; }
    public List<String> getQuestIds() { return questIds; }
    public Entity getSpawnedEntity() { return spawnedEntity; }
    public void setSpawnedEntity(Entity spawnedEntity) { this.spawnedEntity = spawnedEntity; }
}
