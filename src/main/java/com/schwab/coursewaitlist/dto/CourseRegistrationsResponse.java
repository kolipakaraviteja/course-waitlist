package com.schwab.coursewaitlist.dto;

import java.util.List;

public record CourseRegistrationsResponse(
        String courseId,
        int capacity,
        List<String> enrolledLearners,
        List<String> waitlistedLearners) {

    public CourseRegistrationsResponse {
        enrolledLearners = List.copyOf(enrolledLearners);
        waitlistedLearners = List.copyOf(waitlistedLearners);
    }
}
