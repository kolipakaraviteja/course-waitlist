
package com.schwab.coursewaitlist.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.schwab.coursewaitlist.domain.CourseOffering;
import com.schwab.coursewaitlist.dto.CourseRegistrationsResponse;
import com.schwab.coursewaitlist.service.EnrollmentResult;
import com.schwab.coursewaitlist.service.RegistrationService;

@RestController
@RequestMapping("/api")
public class RegistrationController {

    private final RegistrationService registrationService;
    private final CourseOffering course;

    public RegistrationController(
            RegistrationService registrationService,
            CourseOffering course) {
        this.registrationService = registrationService;
        this.course = course;
    }

    @PostMapping("/learners/{learnerId}/enroll")
    public ResponseEntity<EnrollmentResult> enroll(
            @PathVariable String learnerId) {

        EnrollmentResult result = registrationService.enroll(learnerId);

        HttpStatus status = switch (result.status()) {
            case ENROLLED, WAITLISTED -> HttpStatus.OK;
            case LEARNER_NOT_FOUND -> HttpStatus.NOT_FOUND;
            case PREREQUISITE_NOT_MET -> HttpStatus.UNPROCESSABLE_CONTENT;
            case ALREADY_ENROLLED, ALREADY_WAITLISTED -> HttpStatus.CONFLICT;
        };

        return ResponseEntity.status(status).body(result);
    }

    @DeleteMapping("/learners/{learnerId}/enroll")
    public ResponseEntity<Boolean> drop(
            @PathVariable String learnerId) {

        boolean dropped = registrationService.drop(learnerId);

        return dropped
                ? ResponseEntity.ok(true)
                : ResponseEntity.status(HttpStatus.NOT_FOUND).body(false);
    }

    @GetMapping("/courses/{courseId}/registrations")
    public ResponseEntity<CourseRegistrationsResponse> registrations(
            @PathVariable String courseId) {
        if (!course.getCourseId().equals(courseId)) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(registrationService.getRegistrations());
    }
}
