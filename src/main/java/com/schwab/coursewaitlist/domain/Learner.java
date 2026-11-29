package com.schwab.coursewaitlist.domain;
public class Learner {

    private final String learnerId;
    private volatile boolean prerequisitesCompleted;

    public Learner(String learnerId, boolean prerequisitesCompleted) {
        if (learnerId == null || learnerId.isBlank()) {
            throw new IllegalArgumentException("Learner ID cannot be null or blank");
        }
        this.learnerId = learnerId;
        this.prerequisitesCompleted = prerequisitesCompleted;
    }

    public String getLearnerId() {
        return learnerId;
    }

    public boolean isPrerequisitesCompleted() {
        return prerequisitesCompleted;
    }

    public void updatePrerequisitesCompleted(boolean completed) {
        this.prerequisitesCompleted = completed;
    }
}