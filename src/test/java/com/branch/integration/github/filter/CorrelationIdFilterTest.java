package com.branch.integration.github.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.slf4j.MDC;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CorrelationIdFilterTest {

    private CorrelationIdFilter filter;

    @Mock
    private HttpServletRequest request;

    @Mock
    private HttpServletResponse response;

    @Mock
    private FilterChain filterChain;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        filter = new CorrelationIdFilter();
        MDC.clear();
    }

    @Test
    void testDoFilter_NoCorrelationIdHeader_GeneratesNewId() throws Exception {
        // Given
        when(request.getHeader("X-Correlation-ID")).thenReturn(null);

        // When
        filter.doFilter(request, response, filterChain);

        // Then
        verify(response, times(1)).setHeader(eq("X-Correlation-ID"), anyString());
        verify(filterChain, times(1)).doFilter(request, response);
        assertNull(MDC.get("correlationId")); // Should be cleared after request
    }

    @Test
    void testDoFilter_WithCorrelationIdHeader_UsesProvidedId() throws Exception {
        // Given
        String correlationId = "test-correlation-id-123";
        when(request.getHeader("X-Correlation-ID")).thenReturn(correlationId);

        // When
        filter.doFilter(request, response, filterChain);

        // Then
        verify(response, times(1)).setHeader("X-Correlation-ID", correlationId);
        verify(filterChain, times(1)).doFilter(request, response);
        assertNull(MDC.get("correlationId")); // Should be cleared after request
    }

    @Test
    void testDoFilter_BlankCorrelationIdHeader_GeneratesNewId() throws Exception {
        // Given
        when(request.getHeader("X-Correlation-ID")).thenReturn("   ");

        // When
        filter.doFilter(request, response, filterChain);

        // Then
        verify(response, times(1)).setHeader(eq("X-Correlation-ID"), anyString());
        verify(filterChain, times(1)).doFilter(request, response);
    }

    @Test
    void testDoFilter_ExceptionDuringFilterChain_ClearsMDC() throws Exception {
        // Given
        when(request.getHeader("X-Correlation-ID")).thenReturn(null);
        doThrow(new RuntimeException("Test exception")).when(filterChain).doFilter(request, response);

        // When & Then
        assertThrows(RuntimeException.class, () -> {
            filter.doFilter(request, response, filterChain);
        });
        assertNull(MDC.get("correlationId")); // Should be cleared even on exception
    }

    @Test
    void testDoFilter_SetsMDCDuringRequest() throws Exception {
        // Given
        String correlationId = "test-id";
        when(request.getHeader("X-Correlation-ID")).thenReturn(correlationId);
        
        doAnswer(invocation -> {
            // Verify MDC is set during filter chain execution
            assertEquals(correlationId, MDC.get("correlationId"));
            return null;
        }).when(filterChain).doFilter(request, response);

        // When
        filter.doFilter(request, response, filterChain);

        // Then
        verify(filterChain, times(1)).doFilter(request, response);
    }
}

