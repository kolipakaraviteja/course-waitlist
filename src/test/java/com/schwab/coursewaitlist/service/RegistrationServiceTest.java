package com.schwab.coursewaitlist.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.Test;

import com.schwab.coursewaitlist.domain.CourseOffering;
import com.schwab.coursewaitlist.domain.Learner;
import com.schwab.coursewaitlist.dto.CourseRegistrationsResponse;
import com.schwab.coursewaitlist.repository.InMemoryRegistrationRepository;

class RegistrationServiceTest {

    @Test
    void enrollsLearnerWhenCapacityIsAvailable() {
        InMemoryRegistrationRepository repository = new InMemoryRegistrationRepository();
        repository.addLearner(new Learner("learner-1", true));
        RegistrationService service = new RegistrationService(
                new CourseOffering("course-1", 2),
                repository);

        EnrollmentResult result = service.enroll("learner-1");

        assertEquals(EnrollmentStatus.ENROLLED, result.status());
        assertTrue(repository.isEnrolled("learner-1"));
        assertEquals(1, repository.getEnrolledCount());
    }

    @Test
    void addsLearnerToWaitlistWhenCourseIsFull() {
        InMemoryRegistrationRepository repository = new InMemoryRegistrationRepository();
        repository.addLearner(new Learner("enrolled", true));
        repository.addLearner(new Learner("learner-1", true));
        repository.enroll("enrolled");
        RegistrationService service = new RegistrationService(
                new CourseOffering("course-1", 1),
                repository);

        EnrollmentResult result = service.enroll("learner-1");

        assertEquals(EnrollmentStatus.WAITLISTED, result.status());
        assertTrue(repository.isWaitlisted("learner-1"));
        assertFalse(repository.isEnrolled("learner-1"));
    }

    @Test
    void rejectsLearnerWithIncompletePrerequisites() {
        InMemoryRegistrationRepository repository = new InMemoryRegistrationRepository();
        repository.addLearner(new Learner("learner-1", false));
        RegistrationService service = new RegistrationService(
                new CourseOffering("course-1", 1),
                repository);

        EnrollmentResult result = service.enroll("learner-1");

        assertEquals(EnrollmentStatus.PREREQUISITE_NOT_MET, result.status());
        assertFalse(repository.isEnrolled("learner-1"));
        assertFalse(repository.isWaitlisted("learner-1"));
    }

    @Test
    void rejectsDuplicateEnrollment() {
        InMemoryRegistrationRepository repository = new InMemoryRegistrationRepository();
        repository.addLearner(new Learner("learner-1", true));
        RegistrationService service = new RegistrationService(
                new CourseOffering("course-1", 1),
                repository);
        assertEquals(EnrollmentStatus.ENROLLED, service.enroll("learner-1").status());

        EnrollmentResult result = service.enroll("learner-1");

        assertEquals(EnrollmentStatus.ALREADY_ENROLLED, result.status());
        assertEquals(1, repository.getEnrolledCount());
    }

    @Test
    void dropPromotesNextEligibleLearnerAndSkipsIneligibleLearners() {
        InMemoryRegistrationRepository repository = new InMemoryRegistrationRepository();
        repository.addLearner(new Learner("enrolled", true));
        repository.addLearner(new Learner("ineligible", false));
        repository.addLearner(new Learner("eligible", true));
        repository.enroll("enrolled");
        repository.addToWaitlist("ineligible");
        repository.addToWaitlist("eligible");
        RegistrationService service = new RegistrationService(
                new CourseOffering("course-1", 1),
                repository);

        assertTrue(service.drop("enrolled"));

        assertTrue(repository.isEnrolled("eligible"));
        assertFalse(repository.isEnrolled("ineligible"));
        assertFalse(repository.isWaitlisted("ineligible"));
        assertTrue(repository.isWaitlistEmpty());
        assertEquals(1, repository.getEnrolledCount());
    }

    @Test
    void rejectsEnrollmentWhenLearnerDoesNotExist() {
        InMemoryRegistrationRepository repository = new InMemoryRegistrationRepository();
        RegistrationService service = new RegistrationService(
                new CourseOffering("JAVA-101", 2),
                repository);

        EnrollmentResult result = service.enroll("L999");

        assertEquals(EnrollmentStatus.LEARNER_NOT_FOUND, result.status());
        assertFalse(repository.isEnrolled("L999"));
        assertFalse(repository.isWaitlisted("L999"));
        assertEquals(0, repository.getEnrolledCount());
        assertEquals(0, repository.getWaitlistSize());
    }

    @Test
    void rejectsDuplicateWaitlistRequest() {
        InMemoryRegistrationRepository repository = new InMemoryRegistrationRepository();
        repository.addLearner(new Learner("enrolled", true));
        repository.addLearner(new Learner("waitlisted", true));
        RegistrationService service = new RegistrationService(
                new CourseOffering("course-1", 1),
                repository);
        assertEquals(EnrollmentStatus.ENROLLED, service.enroll("enrolled").status());
        assertEquals(EnrollmentStatus.WAITLISTED, service.enroll("waitlisted").status());

        EnrollmentResult result = service.enroll("waitlisted");

        assertEquals(EnrollmentStatus.ALREADY_WAITLISTED, result.status());
        assertEquals(1, repository.getWaitlistSize());
    }

    @Test
    void repeatedDropReturnsFalse() {
        InMemoryRegistrationRepository repository = new InMemoryRegistrationRepository();
        repository.addLearner(new Learner("learner-1", true));
        RegistrationService service = new RegistrationService(
                new CourseOffering("course-1", 1),
                repository);
        service.enroll("learner-1");

        assertTrue(service.drop("learner-1"));
        assertFalse(service.drop("learner-1"));
    }

    @Test
    void rejectsInvalidLearnerIds() {
        InMemoryRegistrationRepository repository = new InMemoryRegistrationRepository();
        RegistrationService service = new RegistrationService(
                new CourseOffering("course-1", 1),
                repository);

        assertThrows(IllegalArgumentException.class, () -> service.enroll(null));
        assertThrows(IllegalArgumentException.class, () -> service.enroll("   "));
    }

    @Test
    void removesExistingIneligibleWaitlistEntryBeforeEnrollingNewLearner() {
        InMemoryRegistrationRepository repository = new InMemoryRegistrationRepository();
        repository.addLearner(new Learner("ineligible", false));
        repository.addLearner(new Learner("incoming", true));
        repository.addToWaitlist("ineligible");
        RegistrationService service = new RegistrationService(
                new CourseOffering("course-1", 1),
                repository);

        EnrollmentResult result = service.enroll("incoming");

        assertEquals(EnrollmentStatus.ENROLLED, result.status());
        assertTrue(repository.isEnrolled("incoming"));
        assertFalse(repository.isWaitlisted("ineligible"));
        assertTrue(repository.isWaitlistEmpty());
    }

    @Test
    void removesLearnerWhosePrerequisitesBecomeIncompleteBeforePromotion() {
        InMemoryRegistrationRepository repository = new InMemoryRegistrationRepository();
        Learner enrolled = new Learner("L001", true);
        Learner waitlisted = new Learner("L002", true);
        Learner nextWaitlisted = new Learner("L003", true);
        repository.addLearner(enrolled);
        repository.addLearner(waitlisted);
        repository.addLearner(nextWaitlisted);
        repository.enroll("L001");
        repository.addToWaitlist("L002");
        repository.addToWaitlist("L003");

        waitlisted.updatePrerequisitesCompleted(false);

        RegistrationService service = new RegistrationService(
                new CourseOffering("course-1", 1),
                repository);
        assertTrue(service.drop("L001"));

        assertFalse(repository.isEnrolled("L002"));
        assertFalse(repository.isWaitlisted("L002"));
        assertTrue(repository.isEnrolled("L003"));
        assertTrue(repository.isWaitlistEmpty());
        assertEquals(1, repository.getEnrolledCount());
    }

    @Test
    void concurrentEnrollmentDoesNotExceedCourseCapacity() throws Exception {
        InMemoryRegistrationRepository repository = new InMemoryRegistrationRepository();
        repository.addLearner(new Learner("L001", true));
        repository.addLearner(new Learner("L002", true));

        RegistrationService service = new RegistrationService(
                new CourseOffering("JAVA-101", 1),
                repository);

        ExecutorService executor = Executors.newFixedThreadPool(2);

        try {
            CountDownLatch startSignal = new CountDownLatch(1);

            Callable<EnrollmentResult> task1 = () -> {
                startSignal.await();
                return service.enroll("L001");
            };

            Callable<EnrollmentResult> task2 = () -> {
                startSignal.await();
                return service.enroll("L002");
            };

            Future<EnrollmentResult> result1 = executor.submit(task1);
            Future<EnrollmentResult> result2 = executor.submit(task2);

            startSignal.countDown();

            result1.get();
            result2.get();

            assertEquals(1, repository.getEnrolledCount());
            assertEquals(1, repository.getWaitlistSize());
            assertTrue(
                    repository.isEnrolled("L001")
                            || repository.isEnrolled("L002"));
            assertTrue(
                    repository.isWaitlisted("L001")
                            || repository.isWaitlisted("L002"));
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void returnsRegistrationSnapshotWithWaitlistInFifoOrder() {
        InMemoryRegistrationRepository repository = new InMemoryRegistrationRepository();
        repository.addLearner(new Learner("L001", true));
        repository.addLearner(new Learner("L002", true));
        repository.addLearner(new Learner("L003", true));
        repository.addLearner(new Learner("L004", true));
        repository.enroll("L001");
        repository.enroll("L002");
        repository.addToWaitlist("L003");
        repository.addToWaitlist("L004");

        RegistrationService service = new RegistrationService(
                new CourseOffering("JAVA-101", 2),
                repository);

        CourseRegistrationsResponse registrations = service.getRegistrations();

        assertEquals("JAVA-101", registrations.courseId());
        assertEquals(2, registrations.capacity());
        assertEquals(List.of("L001", "L002"), registrations.enrolledLearners());
        assertEquals(List.of("L003", "L004"), registrations.waitlistedLearners());
    }
}
