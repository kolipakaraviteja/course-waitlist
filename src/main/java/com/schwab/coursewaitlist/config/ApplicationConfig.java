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

    @Bean
    public CourseOffering courseOffering() {
        return new CourseOffering("JAVA-101", 2);
    }

    @Bean
    public RegistrationRepository registrationRepository() {
        InMemoryRegistrationRepository repository = new InMemoryRegistrationRepository();
        repository.addLearner(new Learner("L001", true));
        repository.addLearner(new Learner("L002", true));
        repository.addLearner(new Learner("L003", true));
        repository.addLearner(new Learner("L004", true));
        repository.addLearner(new Learner("L005", false));
        return repository;
    }

    @Bean
    public RegistrationService registrationService(
            CourseOffering courseOffering,
            RegistrationRepository registrationRepository) {
        return new RegistrationService(courseOffering, registrationRepository);
    }
}
