package com.fsm.api.controller;

import com.fsm.api.common.ProblemResponse;
import com.fsm.api.common.UnauthorizedException;

import jakarta.servlet.http.HttpServletRequest;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class ApiExceptionHandlerTest {

    private final ApiExceptionHandler handler = new ApiExceptionHandler();

    @Test
    void unexpectedErrorIsA500WithoutInternalDetails() {
        ResponseEntity<ProblemResponse> response =
                handler.handleUnexpected(new IllegalStateException("db password is hunter2"), request());

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody().code()).isEqualTo("INTERNAL_ERROR");
        assertThat(response.getBody().message()).isEqualTo("An unexpected error occurred.");
        assertThat(response.getBody().message()).doesNotContain("hunter2");
        assertThat(response.getBody().correlationId()).isNotBlank();
    }

    @Test
    void springClientErrorKeepsItsStatus() {
        ResponseEntity<ProblemResponse> response =
                handler.handleUnexpected(new NoResourceFoundException(HttpMethod.GET, "/api/v1/missing"), request());

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody().code()).isEqualTo("NOT_FOUND");
    }

    @Test
    void unauthorizedCarriesBearerChallenge() {
        ResponseEntity<ProblemResponse> response =
                handler.handleUnauthorized(new UnauthorizedException("nope"), request());

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(response.getHeaders().getFirst("WWW-Authenticate")).isEqualTo("Bearer");
        assertThat(response.getBody().code()).isEqualTo("UNAUTHORIZED");
    }

    private static HttpServletRequest request() {
        return mock(HttpServletRequest.class);
    }
}
