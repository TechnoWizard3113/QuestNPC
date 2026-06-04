package net.questnpc.plugin.models;

import java.util.List;

public class Quest {

    public enum Type { KILL, GATHER, CHAIN }

    private final String id;
    private final String name;
    private final String description;
    private final Type type;
    private final String npcId;
    private final List<String> requires;
    private final List<String> dialogStart;
    private final List<String> dialogComplete;
    private final List<QuestReward> rewards;

    // For KILL quests
    private String targetMob;
    private String targetName; // optional custom name filter
    private int targetAmount;

    // For GATHER quests
    private String targetItem;
    private boolean consumeItems;

    // For CHAIN quests
    private List<QuestStep> steps;

    public Quest(String id, String name, String description, Type type, String npcId,
                 List<String> requires, List<String> dialogStart, List<String> dialogComplete,
                 List<QuestReward> rewards) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.type = type;
        this.npcId = npcId;
        this.requires = requires;
        this.dialogStart = dialogStart;
        this.dialogComplete = dialogComplete;
        this.rewards = rewards;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public Type getType() { return type; }
    public String getNpcId() { return npcId; }
    public List<String> getRequires() { return requires; }
    public List<String> getDialogStart() { return dialogStart; }
    public List<String> getDialogComplete() { return dialogComplete; }
    public List<QuestReward> getRewards() { return rewards; }

    public String getTargetMob() { return targetMob; }
    public void setTargetMob(String targetMob) { this.targetMob = targetMob; }
    public String getTargetName() { return targetName; }
    public void setTargetName(String targetName) { this.targetName = targetName; }
    public int getTargetAmount() { return targetAmount; }
    public void setTargetAmount(int targetAmount) { this.targetAmount = targetAmount; }

    public String getTargetItem() { return targetItem; }
    public void setTargetItem(String targetItem) { this.targetItem = targetItem; }
    public boolean isConsumeItems() { return consumeItems; }
    public void setConsumeItems(boolean consumeItems) { this.consumeItems = consumeItems; }

    public List<QuestStep> getSteps() { return steps; }
    public void setSteps(List<QuestStep> steps) { this.steps = steps; }
}
