package com.schwab.coursewaitlist.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.schwab.coursewaitlist.domain.Learner;

class InMemoryRegistrationRepositoryTest {

    private InMemoryRegistrationRepository repository;

    @BeforeEach
    void setUp() {
        repository = new InMemoryRegistrationRepository();
    }

    @Test
    void addsLearnerAndRetrievesIt() {
        Learner learner = new Learner("learner-1", true);

        repository.addLearner(learner);

        Optional<Learner> result = repository.findLearner("learner-1");
        assertTrue(result.isPresent());
        assertSame(learner, result.orElseThrow());
    }

    @Test
    void rejectsDuplicateLearnerIds() {
        repository.addLearner(new Learner("learner-1", true));

        assertThrows(
                IllegalArgumentException.class,
                () -> repository.addLearner(new Learner("learner-1", false)));
    }

    @Test
    void enrollsAnExistingLearner() {
        repository.addLearner(new Learner("learner-1", true));

        assertTrue(repository.enroll("learner-1"));
        assertTrue(repository.isEnrolled("learner-1"));
    }

    @Test
    void rejectsEnrollmentOfUnknownLearner() {
        assertFalse(repository.enroll("unknown-learner"));
        assertFalse(repository.isEnrolled("unknown-learner"));
    }

    @Test
    void rejectsDuplicateEnrollment() {
        repository.addLearner(new Learner("learner-1", true));
        assertTrue(repository.enroll("learner-1"));

        assertFalse(repository.enroll("learner-1"));
        assertEquals(1, repository.getEnrolledCount());
    }

    @Test
    void rejectsEnrollmentWhenLearnerIsAlreadyWaitlisted() {
        repository.addLearner(new Learner("learner-1", true));
        assertTrue(repository.addToWaitlist("learner-1"));

        assertFalse(repository.enroll("learner-1"));
        assertFalse(repository.isEnrolled("learner-1"));
    }

    @Test
    void dropsAnEnrolledLearner() {
        repository.addLearner(new Learner("learner-1", true));
        repository.enroll("learner-1");

        assertTrue(repository.drop("learner-1"));
        assertFalse(repository.drop("learner-1"));
        assertFalse(repository.isEnrolled("learner-1"));
    }

    @Test
    void addsAnEligibleLearnerToTheWaitlist() {
        repository.addLearner(new Learner("learner-1", true));

        assertTrue(repository.addToWaitlist("learner-1"));
        assertTrue(repository.isWaitlisted("learner-1"));
    }

    @Test
    void rejectsUnknownLearnerFromTheWaitlist() {
        assertFalse(repository.addToWaitlist("unknown-learner"));
        assertFalse(repository.isWaitlisted("unknown-learner"));
    }

    @Test
    void rejectsAddingAnEnrolledLearnerToTheWaitlist() {
        repository.addLearner(new Learner("learner-1", true));
        repository.enroll("learner-1");

        assertFalse(repository.addToWaitlist("learner-1"));
        assertFalse(repository.isWaitlisted("learner-1"));
    }

    @Test
    void removesOldestWaitlistedLearnerInFifoOrder() {
        repository.addLearner(new Learner("learner-1", true));
        repository.addLearner(new Learner("learner-2", true));
        repository.addToWaitlist("learner-1");
        repository.addToWaitlist("learner-2");

        assertEquals("learner-1", repository.removeNextWaitlistedLearner());
        assertEquals("learner-2", repository.removeNextWaitlistedLearner());
        assertTrue(repository.isWaitlistEmpty());
    }

    @Test
    void removesAnArbitraryLearnerFromTheWaitlist() {
        repository.addLearner(new Learner("learner-1", true));
        repository.addLearner(new Learner("learner-2", true));
        repository.addLearner(new Learner("learner-3", true));
        repository.addToWaitlist("learner-1");
        repository.addToWaitlist("learner-2");
        repository.addToWaitlist("learner-3");

        assertTrue(repository.removeFromWaitlist("learner-2"));
        assertFalse(repository.isWaitlisted("learner-2"));
        assertEquals("learner-1", repository.removeNextWaitlistedLearner());
        assertEquals("learner-3", repository.removeNextWaitlistedLearner());
    }

    @Test
    void rejectsDuplicateWaitlistEntry() {
        repository.addLearner(new Learner("learner-1", true));

        assertTrue(repository.addToWaitlist("learner-1"));
        assertFalse(repository.addToWaitlist("learner-1"));

        assertEquals(1, repository.getWaitlistSize());
    }

    @Test
    void returnsEmptyWhenLearnerDoesNotExist() {
        assertTrue(repository.findLearner("unknown-learner").isEmpty());
    }

    @Test
    void returnsEnrolledLearnerIds() {
        repository.addLearner(new Learner("learner-1", true));
        repository.addLearner(new Learner("learner-2", true));
        repository.enroll("learner-1");
        repository.enroll("learner-2");

        List<String> enrolledLearners = repository.getEnrolledLearners();

        assertEquals(List.of("learner-1", "learner-2"), enrolledLearners);
    }

    @Test
    void returnsWaitlistedLearnerIdsInFifoOrder() {
        repository.addLearner(new Learner("learner-1", true));
        repository.addLearner(new Learner("learner-2", true));
        repository.addLearner(new Learner("learner-3", true));
        repository.addToWaitlist("learner-1");
        repository.addToWaitlist("learner-2");
        repository.addToWaitlist("learner-3");

        assertEquals(
                List.of("learner-1", "learner-2", "learner-3"),
                repository.getWaitlistedLearners());
    }
}
