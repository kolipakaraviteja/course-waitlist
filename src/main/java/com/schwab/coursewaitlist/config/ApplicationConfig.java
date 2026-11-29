package com.schwab.coursewaitlist.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.schwab.coursewaitlist.domain.CourseOffering;
import com.schwab.coursewaitlist.domain.Learner;
import com.schwab.coursewaitlist.repository.InMemoryRegistrationRepository;
import com.schwab.coursewaitlist.repository.RegistrationRepository;
import com.schwab.coursewaitlist.service.RegistrationService;

@Configuration
public class ApplicationConfig {

    private static final int INITIAL_LEARNER_COUNT = 10;

    @Bean
    public CourseOffering courseOffering() {
        return new CourseOffering("JAVA-101", 2);
    }

    @Bean
    public RegistrationRepository registrationRepository() {
        InMemoryRegistrationRepository repository = new InMemoryRegistrationRepository();
        for (int learnerNumber = 1; learnerNumber <= INITIAL_LEARNER_COUNT; learnerNumber++) {
            String learnerId = "L%03d".formatted(learnerNumber);
            repository.addLearner(new Learner(learnerId, true));
        }
        return repository;
    }

    @Bean
    public RegistrationService registrationService(
            CourseOffering courseOffering,
            RegistrationRepository registrationRepository) {
        return new RegistrationService(courseOffering, registrationRepository);
    }
}
