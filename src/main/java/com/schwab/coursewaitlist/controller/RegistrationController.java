
package com.schwab.coursewaitlist.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.schwab.coursewaitlist.service.EnrollmentResult;
import com.schwab.coursewaitlist.service.RegistrationService;

@RestController
@RequestMapping("/api")
public class RegistrationController {

    private final RegistrationService registrationService;

    public RegistrationController(
            RegistrationService registrationService) {
        this.registrationService = registrationService;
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

    @DeleteMapping("/learners/{learnerId}/drop")
    public ResponseEntity<Boolean> drop(
            @PathVariable String learnerId) {

        boolean dropped = registrationService.drop(learnerId);

        return dropped
                ? ResponseEntity.ok(true)
                : ResponseEntity.status(HttpStatus.NOT_FOUND).body(false);
    }
}
