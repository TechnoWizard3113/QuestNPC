package net.questnpc.plugin.models;

import java.util.List;

public class QuestStep {

    private final String id;
    private final String name;
    private final Quest.Type type;
    private final List<String> dialogStart;
    private final List<String> dialogComplete;

    // Kill
    private String targetMob;
    private int targetAmount;

    // Gather
    private String targetItem;
    private boolean consumeItems;

    public QuestStep(String id, String name, Quest.Type type,
                     List<String> dialogStart, List<String> dialogComplete) {
        this.id = id;
        this.name = name;
        this.type = type;
        this.dialogStart = dialogStart;
        this.dialogComplete = dialogComplete;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public Quest.Type getType() { return type; }
    public List<String> getDialogStart() { return dialogStart; }
    public List<String> getDialogComplete() { return dialogComplete; }

    public String getTargetMob() { return targetMob; }
    public void setTargetMob(String targetMob) { this.targetMob = targetMob; }
    public int getTargetAmount() { return targetAmount; }
    public void setTargetAmount(int targetAmount) { this.targetAmount = targetAmount; }

    public String getTargetItem() { return targetItem; }
    public void setTargetItem(String targetItem) { this.targetItem = targetItem; }
    public boolean isConsumeItems() { return consumeItems; }
    public void setConsumeItems(boolean consumeItems) { this.consumeItems = consumeItems; }
}
