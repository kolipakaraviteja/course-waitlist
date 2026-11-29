package com.schwab.coursewaitlist.service;

import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.schwab.coursewaitlist.domain.CourseOffering;
import com.schwab.coursewaitlist.domain.Learner;
import com.schwab.coursewaitlist.dto.CourseRegistrationsResponse;
import com.schwab.coursewaitlist.repository.RegistrationRepository;

public class RegistrationService {

    private static final Logger log =
        LoggerFactory.getLogger(RegistrationService.class);

    private final CourseOffering course;
    private final RegistrationRepository repository;
    private final Object registrationLock = new Object();

    public RegistrationService(
            CourseOffering course,
            RegistrationRepository repository) {
        this.course = course;
        this.repository = repository;
    }

    public EnrollmentResult enroll(String learnerId) {
        synchronized (registrationLock) {
            validateLearnerId(learnerId);

            Optional<Learner> learnerOptional = repository.findLearner(learnerId);
            if (learnerOptional.isEmpty()) {
                log.warn("Enrollment rejected: learner record not found: {}", learnerId);
                return new EnrollmentResult(
                        learnerId,
                        EnrollmentStatus.LEARNER_NOT_FOUND,
                        "Learner not found");
            }

            if (repository.isEnrolled(learnerId)) {
                log.warn("Enrollment rejected: learner already enrolled: {}", learnerId);
                return new EnrollmentResult(
                        learnerId,
                        EnrollmentStatus.ALREADY_ENROLLED,
                        "Already enrolled");
            }
            if (repository.isWaitlisted(learnerId)) {
                log.warn("Enrollment rejected: learner already waitlisted: {}", learnerId);
                return new EnrollmentResult(
                        learnerId,
                        EnrollmentStatus.ALREADY_WAITLISTED,
                        "Already waitlisted");
            }

            if (!hasPrerequisites(learnerOptional.get())) {
                log.warn("Enrollment rejected: prerequisites not met for learner: {}", learnerId);
                return new EnrollmentResult(
                        learnerId,
                        EnrollmentStatus.PREREQUISITE_NOT_MET,
                        "Prerequisites not met");
            }

            promoteWaitlistedLearners();

            if (repository.getEnrolledCount() < course.getCapacity()) {
                if (!repository.enroll(learnerId)) {
                    throw new IllegalStateException(
                            "Repository rejected enrollment for eligible learner: " + learnerId);
                }
                return new EnrollmentResult(
                        learnerId,
                        EnrollmentStatus.ENROLLED,
                        "Enrolled successfully");
            }

            if (!repository.addToWaitlist(learnerId)) {
                log.error("Failed to add learner to waitlist: {}", learnerId);
                throw new IllegalStateException(
                        "Repository rejected waitlist entry for eligible learner: " + learnerId);
            }
            return new EnrollmentResult(
                    learnerId,
                    EnrollmentStatus.WAITLISTED,
                    "Added to waitlist");
        }
    }

    public boolean drop(String learnerId) {
        synchronized (registrationLock) {
            validateLearnerId(learnerId);

            boolean dropped = repository.drop(learnerId);
            if (dropped) {
                promoteWaitlistedLearners();
            }
            return dropped;
        }
    }

    public CourseRegistrationsResponse getRegistrations() {
        synchronized (registrationLock) {
            return new CourseRegistrationsResponse(
                    course.getCourseId(),
                    course.getCapacity(),
                    repository.getEnrolledLearners(),
                    repository.getWaitlistedLearners());
        }
    }

    private void promoteWaitlistedLearners() {
        while (repository.getEnrolledCount() < course.getCapacity()
                && !repository.isWaitlistEmpty()) {
            String waitlistedLearnerId = repository.removeNextWaitlistedLearner();
            Optional<Learner> waitlistedLearner =
                    repository.findLearner(waitlistedLearnerId);

            if (waitlistedLearner.isEmpty()) {
                log.warn(
                    "Removing waitlisted learner {}: learner record not found",
                    waitlistedLearnerId
                );
                continue;
            }

            if (!hasPrerequisites(waitlistedLearner.get())) {
                log.warn(
                    "Removing waitlisted learner {}: prerequisites not met",
                    waitlistedLearnerId
                );
                continue;
            }

            if (!repository.enroll(waitlistedLearnerId)) {
                log.error("Failed to promote eligible learner: {}", waitlistedLearnerId);
                throw new IllegalStateException(
                    "Failed to promote eligible learner: " + waitlistedLearnerId
                );
            }

            log.info("Successfully promoted waitlisted learner: {}", waitlistedLearnerId);
        }
    }

    private boolean hasPrerequisites(Learner learner) {
        return learner.isPrerequisitesCompleted();
    }

    private void validateLearnerId(String learnerId) {
        if (learnerId == null || learnerId.isBlank()) {
            throw new IllegalArgumentException("Learner ID cannot be null or blank");
        }
    }
}