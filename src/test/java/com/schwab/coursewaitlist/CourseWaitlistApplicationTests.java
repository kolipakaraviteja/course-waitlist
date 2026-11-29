package com.schwab.coursewaitlist;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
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
	void initializesTenLearnersAtStartup() {
		for (int learnerNumber = 1; learnerNumber <= 10; learnerNumber++) {
			String learnerId = "L%03d".formatted(learnerNumber);
			assertTrue(repository.findLearner(learnerId).isPresent());
		}
	}

	@Test
	void startupLearnersAreVisibleToOtherThreads() throws Exception {
		ExecutorService executor = Executors.newFixedThreadPool(10);
		try {
			List<Future<Boolean>> lookups = new ArrayList<>();
			for (int learnerNumber = 1; learnerNumber <= 10; learnerNumber++) {
				String learnerId = "L%03d".formatted(learnerNumber);
				lookups.add(executor.submit(
						() -> repository.findLearner(learnerId).isPresent()));
			}

			for (Future<Boolean> lookup : lookups) {
				assertTrue(lookup.get());
			}
		} finally {
			executor.shutdownNow();
		}
	}

}
