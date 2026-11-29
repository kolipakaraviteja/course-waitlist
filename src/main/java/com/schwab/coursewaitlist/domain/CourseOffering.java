package com.schwab.coursewaitlist.domain;

public class CourseOffering {

    private final String courseId;
    private final int capacity;

    public CourseOffering(String courseId, int capacity) {

         if (courseId == null || courseId.isBlank()) {
            throw new IllegalArgumentException("Course ID cannot be null or blank");
        }

        if (capacity <= 0) {
            throw new IllegalArgumentException("Course capacity must be greater than zero");
        }
        
        this.courseId = courseId;
        this.capacity = capacity;
    }

    public String getCourseId() {
        return courseId;
    }

    public int getCapacity() {
        return capacity;
    }
}