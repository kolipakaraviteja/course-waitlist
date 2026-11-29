package com.schwab.coursewaitlist.service;

public record EnrollmentResult(
        String learnerId,
        EnrollmentStatus status,
        String message
) {}