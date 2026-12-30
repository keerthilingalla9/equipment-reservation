package com.example.equipment.exception;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.http.HttpStatus;

class GlobalExceptionHandlerTest {
    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void mapsInvalidArgumentsToBadRequest() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/reservations");
        var response = handler.handleBadRequest(new IllegalArgumentException("Invalid quantity"), request);
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals(400, response.getBody().status());
        assertEquals("Invalid quantity", response.getBody().message());
        assertEquals("/api/reservations", response.getBody().path());
    }

    @Test
    void mapsConflictsToConflictStatus() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/reservations");
        var response = handler.handleConflict(new IllegalStateException("No capacity"), request);
        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals(409, response.getBody().status());
    }

    @Test
    void mapsMissingResourcesToNotFound() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/equipment");
        var response = handler.handleNotFound(new ResourceNotFoundException("Not found"), request);
        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertEquals(404, response.getBody().status());
    }
}
