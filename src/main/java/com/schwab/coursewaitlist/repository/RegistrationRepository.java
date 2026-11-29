package com.schwab.coursewaitlist.repository;

import java.util.List;
import java.util.Optional;

import com.schwab.coursewaitlist.domain.Learner;

public interface RegistrationRepository {

    Optional<Learner> findLearner(String learnerId);

    void addLearner(Learner learner);

    boolean isEnrolled(String learnerId);
    boolean enroll(String learnerId);
    boolean drop(String learnerId);
    int getEnrolledCount();
    List<String> getEnrolledLearners();

    boolean isWaitlisted(String learnerId);
    boolean addToWaitlist(String learnerId);
    boolean removeFromWaitlist(String learnerId);
    String removeNextWaitlistedLearner();
    int getWaitlistSize();
    boolean isWaitlistEmpty();
    List<String> getWaitlistedLearners();
}