package com.fsm.api.common;

import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.MediaType;

import java.io.IOException;

/** Writes a ProblemResponse directly to a servlet response. Used where Spring MVC advice does not run. */
public final class ProblemWriter {

    private ProblemWriter() {
    }

    public static void write(ObjectMapper mapper, HttpServletResponse response, int status, ProblemResponse body)
            throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        mapper.writeValue(response.getOutputStream(), body);
    }
}
