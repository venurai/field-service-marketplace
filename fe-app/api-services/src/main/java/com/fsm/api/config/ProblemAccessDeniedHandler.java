package com.fsm.api.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fsm.api.common.CorrelationIds;
import com.fsm.api.common.ProblemResponse;
import com.fsm.api.common.ProblemWriter;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;

import java.io.IOException;

/** Returns the problem body for every 403 from the security filter chain. */
class ProblemAccessDeniedHandler implements AccessDeniedHandler {

    private final ObjectMapper mapper;

    ProblemAccessDeniedHandler(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
                       AccessDeniedException accessDeniedException) throws IOException {
        ProblemWriter.write(mapper, response, HttpStatus.FORBIDDEN.value(),
                ProblemResponse.of("FORBIDDEN", "You do not have permission to perform this action.",
                        CorrelationIds.resolve(request)));
    }
}
