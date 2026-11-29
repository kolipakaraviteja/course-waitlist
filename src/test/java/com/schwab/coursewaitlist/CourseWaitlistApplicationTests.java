package com.schwab.coursewaitlist;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.springframework.beans.factory.annotation.Autowired;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import com.schwab.coursewaitlist.repository.RegistrationRepository;

@SpringBootTest
class CourseWaitlistApplicationTests {

    @Autowired
    private RegistrationRepository repository;

	@Test
	void contextLoads() {
	}

    @Test
    void initializesDemonstrationLearnersAtStartup() {
        assertTrue(repository.findLearner("L001").isPresent());
        assertTrue(repository.findLearner("L004").isPresent());
        assertFalse(repository.findLearner("L005").orElseThrow().isPrerequisitesCompleted());
    }

}
