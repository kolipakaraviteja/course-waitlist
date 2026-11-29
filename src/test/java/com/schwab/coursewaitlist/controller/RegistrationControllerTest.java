package com.schwab.coursewaitlist.controller;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.schwab.coursewaitlist.domain.CourseOffering;
import com.schwab.coursewaitlist.dto.CourseRegistrationsResponse;
import com.schwab.coursewaitlist.service.EnrollmentResult;
import com.schwab.coursewaitlist.service.EnrollmentStatus;
import com.schwab.coursewaitlist.service.RegistrationService;

@ExtendWith(MockitoExtension.class)
class RegistrationControllerTest {

    private static final String LEARNER_ID = "L001";

    @Mock
    private RegistrationService registrationService;

    private CourseOffering course;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        course = new CourseOffering("JAVA-101", 2);
        RegistrationController controller =
                new RegistrationController(registrationService, course);
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @ParameterizedTest
    @MethodSource("enrollmentStatusMappings")
    void mapsEnrollmentResultsToHttpResponses(
            EnrollmentStatus enrollmentStatus,
            HttpStatus expectedHttpStatus,
            String message) throws Exception {
        when(registrationService.enroll(LEARNER_ID)).thenReturn(
                new EnrollmentResult(LEARNER_ID, enrollmentStatus, message));

        mockMvc.perform(post("/api/learners/{learnerId}/enroll", LEARNER_ID))
                .andExpect(status().is(expectedHttpStatus.value()))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.learnerId").value(LEARNER_ID))
                .andExpect(jsonPath("$.status").value(enrollmentStatus.name()))
                .andExpect(jsonPath("$.message").value(message));

        verify(registrationService).enroll(LEARNER_ID);
    }

    @ParameterizedTest
    @MethodSource("dropResults")
    void mapsDropResultsToHttpResponses(
            boolean dropped,
            HttpStatus expectedHttpStatus) throws Exception {
        when(registrationService.drop(LEARNER_ID)).thenReturn(dropped);

        mockMvc.perform(delete("/api/learners/{learnerId}/enroll", LEARNER_ID))
                .andExpect(status().is(expectedHttpStatus.value()))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(content().string(Boolean.toString(dropped)));

        verify(registrationService).drop(LEARNER_ID);
    }

    @Test
    void returnsCourseRegistrationsWithWaitlistInFifoOrder() throws Exception {
        when(registrationService.getRegistrations()).thenReturn(
                new CourseRegistrationsResponse(
                        "JAVA-101",
                        2,
                        List.of("L001", "L002"),
                        List.of("L003", "L004")));

        mockMvc.perform(get("/api/courses/{courseId}/registrations", "JAVA-101"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.courseId").value("JAVA-101"))
                .andExpect(jsonPath("$.capacity").value(2))
                .andExpect(jsonPath("$.enrolledLearners[0]").value("L001"))
                .andExpect(jsonPath("$.enrolledLearners[1]").value("L002"))
                .andExpect(jsonPath("$.waitlistedLearners[0]").value("L003"))
                .andExpect(jsonPath("$.waitlistedLearners[1]").value("L004"));

        verify(registrationService).getRegistrations();
    }

    @Test
    void returnsNotFoundForUnknownCourseRegistrations() throws Exception {
        mockMvc.perform(get("/api/courses/{courseId}/registrations", "PYTHON-101"))
                .andExpect(status().isNotFound());
    }

    private static Stream<Arguments> enrollmentStatusMappings() {
        return Stream.of(
                Arguments.of(EnrollmentStatus.ENROLLED, HttpStatus.OK, "Enrolled successfully"),
                Arguments.of(EnrollmentStatus.WAITLISTED, HttpStatus.OK, "Added to waitlist"),
                Arguments.of(EnrollmentStatus.LEARNER_NOT_FOUND, HttpStatus.NOT_FOUND, "Learner not found"),
                Arguments.of(
                        EnrollmentStatus.PREREQUISITE_NOT_MET,
                        HttpStatus.UNPROCESSABLE_CONTENT,
                        "Prerequisites not met"),
                Arguments.of(
                        EnrollmentStatus.ALREADY_ENROLLED,
                        HttpStatus.CONFLICT,
                        "Already enrolled"),
                Arguments.of(
                        EnrollmentStatus.ALREADY_WAITLISTED,
                        HttpStatus.CONFLICT,
                        "Already waitlisted"));
    }

    private static Stream<Arguments> dropResults() {
        return Stream.of(
                Arguments.of(true, HttpStatus.OK),
                Arguments.of(false, HttpStatus.NOT_FOUND));
    }
}
