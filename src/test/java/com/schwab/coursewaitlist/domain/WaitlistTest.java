package com.schwab.coursewaitlist.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class WaitlistTest {

    @Test
    void addingThreeLearnersPreservesInsertionOrder() {
        Waitlist waitlist = new Waitlist();

        waitlist.add("learner-1");
        waitlist.add("learner-2");
        waitlist.add("learner-3");

        assertEquals("learner-1", waitlist.removeOldest());
        assertEquals("learner-2", waitlist.removeOldest());
        assertEquals("learner-3", waitlist.removeOldest());
    }

    @Test
    void addingSameLearnerTwiceDoesNotCreateDuplicate() {
        Waitlist waitlist = new Waitlist();

        assertTrue(waitlist.add("learner-1"));
        assertFalse(waitlist.add("learner-1"));

        assertEquals(1, waitlist.size());
        assertEquals("learner-1", waitlist.removeOldest());
        assertTrue(waitlist.isEmpty());
    }

    @Test
    void removingArbitraryLearnerPreservesRemainingOrder() {
        Waitlist waitlist = new Waitlist();
        waitlist.add("learner-1");
        waitlist.add("learner-2");
        waitlist.add("learner-3");

        assertTrue(waitlist.remove("learner-2"));

        assertEquals("learner-1", waitlist.removeOldest());
        assertEquals("learner-3", waitlist.removeOldest());
        assertTrue(waitlist.isEmpty());
    }

    @Test
    void removeOldestReturnsAndRemovesFirstLearner() {
        Waitlist waitlist = new Waitlist();
        waitlist.add("learner-1");
        waitlist.add("learner-2");

        assertEquals("learner-1", waitlist.removeOldest());
        assertEquals(1, waitlist.size());
        assertEquals("learner-2", waitlist.removeOldest());
    }

    @Test
    void removeOldestReturnsNullWhenEmpty() {
        Waitlist waitlist = new Waitlist();

        assertNull(waitlist.removeOldest());
        assertTrue(waitlist.isEmpty());
    }

    @Test
    void addAndRemoveRejectNullOrBlankLearnerIds() {
        Waitlist waitlist = new Waitlist();

        assertThrows(IllegalArgumentException.class, () -> waitlist.add(null));
        assertThrows(IllegalArgumentException.class, () -> waitlist.add(""));
        assertThrows(IllegalArgumentException.class, () -> waitlist.add("   "));
        assertThrows(IllegalArgumentException.class, () -> waitlist.remove(null));
        assertThrows(IllegalArgumentException.class, () -> waitlist.remove(""));
        assertThrows(IllegalArgumentException.class, () -> waitlist.remove("   "));
        assertTrue(waitlist.isEmpty());
    }

    @Test
    void removingNonExistingLearnerReturnsFalse() {
        Waitlist waitlist = new Waitlist();
        waitlist.add("learner-1");

        assertFalse(waitlist.remove("learner-2"));

        assertEquals(1, waitlist.size());
    }
}

