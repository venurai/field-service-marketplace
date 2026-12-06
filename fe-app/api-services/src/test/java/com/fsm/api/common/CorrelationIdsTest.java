package com.fsm.api.common;

import jakarta.servlet.http.HttpServletRequest;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CorrelationIdsTest {

    @Test
    void usesSafeHeaderValue() {
        HttpServletRequest request = requestWithHeader("abc-123.XYZ_9");

        assertThat(CorrelationIds.resolve(request)).isEqualTo("abc-123.XYZ_9");
    }

    @Test
    void generatesUuidWhenHeaderIsMissing() {
        HttpServletRequest request = requestWithHeader(null);

        assertThat(UUID.fromString(CorrelationIds.resolve(request))).isNotNull();
    }

    @Test
    void generatesUuidWhenHeaderIsUnsafeOrTooLong() {
        assertThat(CorrelationIds.resolve(requestWithHeader("bad value with spaces"))).isNotEqualTo("bad value with spaces");
        assertThat(CorrelationIds.resolve(requestWithHeader("x".repeat(129)))).hasSize(36);
    }

    @Test
    void generatesUuidWhenRequestIsNull() {
        assertThat(CorrelationIds.resolve(null)).hasSize(36);
    }

    private static HttpServletRequest requestWithHeader(String value) {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getHeader(CorrelationIds.HEADER)).thenReturn(value);
        return request;
    }
}
