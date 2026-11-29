package com.schwab.coursewaitlist.repository;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import com.schwab.coursewaitlist.domain.Learner;
import com.schwab.coursewaitlist.domain.Waitlist;

public class InMemoryRegistrationRepository implements RegistrationRepository  {

    private final Map<String, Learner> learners = new HashMap<>();

    private final Set<String> enrolledLearners = new LinkedHashSet<>();

    private final Waitlist waitlist = new Waitlist();

    
    @Override
    public Optional<Learner> findLearner(String learnerId) {
        return Optional.ofNullable(learners.get(learnerId));
    }

    @Override
    public void addLearner(Learner learner) {
        if (learner == null) {
            throw new IllegalArgumentException("Learner cannot be null");
        }

        String learnerId = learner.getLearnerId();
        if (learners.putIfAbsent(learnerId, learner) != null) {
            throw new IllegalArgumentException("Learner ID already exists: " + learnerId);
        }
    }

    @Override
    public boolean isEnrolled(String learnerId) {
        return enrolledLearners.contains(learnerId);
    }

    @Override
    public boolean enroll(String learnerId) {
        if (!learners.containsKey(learnerId) || waitlist.contains(learnerId)) {
            return false;
        }
        return enrolledLearners.add(learnerId);
    }

    @Override
    public boolean drop(String learnerId) {
        return enrolledLearners.remove(learnerId);
    }

    @Override
    public int getEnrolledCount() {
        return enrolledLearners.size();
    }

    @Override
    public List<String> getEnrolledLearners() {
        return List.copyOf(enrolledLearners);
    }

    @Override
    public boolean isWaitlisted(String learnerId) {
        return waitlist.contains(learnerId);
    }

    @Override
    public boolean addToWaitlist(String learnerId) {
         if (!learners.containsKey(learnerId)
        || enrolledLearners.contains(learnerId)) {
         return false;
  }
        return waitlist.add(learnerId);
    }

    @Override
    public boolean removeFromWaitlist(String learnerId) {
        return waitlist.remove(learnerId);
    }

    @Override
    public String removeNextWaitlistedLearner() {
        return waitlist.removeOldest();
    }

    @Override
    public int getWaitlistSize() {
        return waitlist.size();
    }

    @Override
    public boolean isWaitlistEmpty() {
        return waitlist.isEmpty();
    }

    @Override
    public List<String> getWaitlistedLearners() {
        return waitlist.getLearnersInOrder();
    }
}
