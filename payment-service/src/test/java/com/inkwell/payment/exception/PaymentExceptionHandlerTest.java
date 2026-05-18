package com.inkwell.payment.exception;

import com.inkwell.payment.dto.MessageResponseDTO;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.*;

class PaymentExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void handleNotFound_ShouldReturnNotFoundMessage() {
        ResponseEntity<MessageResponseDTO> response = handler.handleNotFound(new ResourceNotFoundException("missing"));

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertEquals("missing", response.getBody().getMessage());
        assertFalse(response.getBody().isSuccess());
        assertNull(response.getBody().getData());
    }

    @Test
    void handleIllegalArgument_ShouldReturnBadRequestMessage() {
        ResponseEntity<MessageResponseDTO> response = handler.handleIllegalArgument(new IllegalArgumentException("bad"));

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("bad", response.getBody().getMessage());
        assertFalse(response.getBody().isSuccess());
    }
}
