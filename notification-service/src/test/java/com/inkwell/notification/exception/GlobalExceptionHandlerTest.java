package com.inkwell.notification.exception;

import com.inkwell.notification.dto.MessageResponseDTO;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.*;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void handleResourceNotFoundException_ShouldReturnNotFound() {
        ResponseEntity<MessageResponseDTO> response =
                handler.handleResourceNotFoundException(new ResourceNotFoundException("missing"));

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("missing", response.getBody().getMessage());
        assertFalse(response.getBody().isSuccess());
    }

    @Test
    void handleGlobalException_ShouldReturnServerError() {
        ResponseEntity<MessageResponseDTO> response = handler.handleGlobalException(new RuntimeException("boom"));

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("An error occurred: boom", response.getBody().getMessage());
        assertFalse(response.getBody().isSuccess());
    }
}
