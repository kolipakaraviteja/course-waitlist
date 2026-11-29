package com.schwab.coursewaitlist.domain;

import java.util.LinkedHashSet;
import java.util.Iterator;

public class Waitlist {

    private final LinkedHashSet<String> learners = new LinkedHashSet<>();

    public boolean add(String learnerId) {
        validateLearnerId(learnerId);
        return learners.add(learnerId);
    }

    public boolean contains(String learnerId) {
        validateLearnerId(learnerId);
        return learners.contains(learnerId);
    }

    public boolean remove(String learnerId) {
        validateLearnerId(learnerId);
        return learners.remove(learnerId);
    }

    public String removeOldest() {
        Iterator<String> iterator = learners.iterator();
        if (iterator.hasNext()) {
            String learnerId = iterator.next();
            iterator.remove();
            return learnerId;
        }
        return null;
    }

    public boolean isEmpty() {
        return learners.isEmpty();
    }

    public int size() {
        return learners.size();
    }

    private void validateLearnerId(String learnerId) {
        if (learnerId == null || learnerId.isBlank()) {
            throw new IllegalArgumentException("Learner ID cannot be null or blank");
        }
    }
}
