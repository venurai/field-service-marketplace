package com.fsm.api.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fsm.api.common.CorrelationIds;
import com.fsm.api.common.ProblemResponse;
import com.fsm.api.common.ProblemWriter;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;

import java.io.IOException;

/** Returns the problem body for every 401 from the security filter chain, with WWW-Authenticate: Bearer. */
class ProblemAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final ObjectMapper mapper;

    ProblemAuthenticationEntryPoint(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         AuthenticationException authException) throws IOException {
        response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
        ProblemWriter.write(mapper, response, HttpStatus.UNAUTHORIZED.value(),
                ProblemResponse.of("UNAUTHORIZED", "Authentication is required.",
                        CorrelationIds.resolve(request)));
    }
}
