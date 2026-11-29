package com.schwab.coursewaitlist.repository;

import com.schwab.coursewaitlist.domain.Learner;

import java.util.Optional;

public interface RegistrationRepository {

    Optional<Learner> findLearner(String learnerId);

    void addLearner(Learner learner);

    boolean isEnrolled(String learnerId);
    boolean enroll(String learnerId);
    boolean drop(String learnerId);
    int getEnrolledCount();

    boolean isWaitlisted(String learnerId);
    boolean addToWaitlist(String learnerId);
    boolean removeFromWaitlist(String learnerId);
    String removeNextWaitlistedLearner();
    int getWaitlistSize();
    boolean isWaitlistEmpty();
}