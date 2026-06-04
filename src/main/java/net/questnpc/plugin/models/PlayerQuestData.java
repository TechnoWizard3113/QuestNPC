package net.questnpc.plugin.models;

import java.util.*;

public class PlayerQuestData {

    private final UUID playerId;
    // questId -> ActiveQuest
    private final Map<String, ActiveQuest> activeQuests = new HashMap<>();
    // questId -> completion timestamp
    private final Map<String, Long> completedQuests = new HashMap<>();

    public PlayerQuestData(UUID playerId) {
        this.playerId = playerId;
    }

    public UUID getPlayerId() { return playerId; }
    public Map<String, ActiveQuest> getActiveQuests() { return activeQuests; }
    public Map<String, Long> getCompletedQuests() { return completedQuests; }

    public boolean hasActiveQuest(String questId) { return activeQuests.containsKey(questId); }
    public boolean hasCompletedQuest(String questId) { return completedQuests.containsKey(questId); }

    public ActiveQuest getActiveQuest(String questId) { return activeQuests.get(questId); }

    public void startQuest(String questId) {
        activeQuests.put(questId, new ActiveQuest(questId));
    }

    public void completeQuest(String questId) {
        activeQuests.remove(questId);
        completedQuests.put(questId, System.currentTimeMillis());
    }

    public void abandonQuest(String questId) {
        activeQuests.remove(questId);
    }

    // ── Inner class ──────────────────────────────────────────────────────────

    public static class ActiveQuest {
        private final String questId;
        private int progress;        // for KILL / GATHER
        private int currentStep;     // for CHAIN
        private int stepProgress;    // progress within the current chain step

        public ActiveQuest(String questId) {
            this.questId = questId;
        }

        public String getQuestId() { return questId; }
        public int getProgress() { return progress; }
        public void setProgress(int progress) { this.progress = progress; }
        public void incrementProgress() { this.progress++; }
        public int getCurrentStep() { return currentStep; }
        public void setCurrentStep(int currentStep) { this.currentStep = currentStep; }
        public int getStepProgress() { return stepProgress; }
        public void setStepProgress(int stepProgress) { this.stepProgress = stepProgress; }
        public void incrementStepProgress() { this.stepProgress++; }
        public void advanceStep() { currentStep++; stepProgress = 0; }
    }
}
