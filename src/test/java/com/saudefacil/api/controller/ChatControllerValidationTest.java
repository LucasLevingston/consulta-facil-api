package com.saudefacil.api.controller;

import com.saudefacil.api.dto.messaging.SendMessageDTO;
import com.saudefacil.application.port.in.conversation.SendMessageUseCase;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.security.Principal;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

/**
 * Regression: the WebSocket payload must be validated, so a blank message is rejected
 * before it reaches SendMessageUseCase.
 */
class ChatControllerValidationTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void blankPayloadIsRejectedByHandlerValidation() throws NoSuchMethodException {
        ChatController controller = new ChatController(mock(SendMessageUseCase.class));
        Method handler = ChatController.class.getMethod(
                "handleMessage", String.class, SendMessageDTO.class, Principal.class);

        Set<ConstraintViolation<ChatController>> violations = validator.forExecutables().validateParameters(
                controller, handler, new Object[]{"conv-1", new SendMessageDTO("   "), null});

        assertFalse(violations.isEmpty(), "blank content must violate @NotBlank through the handler");
    }

    @Test
    void validPayloadPassesHandlerValidation() throws NoSuchMethodException {
        ChatController controller = new ChatController(mock(SendMessageUseCase.class));
        Method handler = ChatController.class.getMethod(
                "handleMessage", String.class, SendMessageDTO.class, Principal.class);

        Set<ConstraintViolation<ChatController>> violations = validator.forExecutables().validateParameters(
                controller, handler, new Object[]{"conv-1", new SendMessageDTO("oi"), null});

        assertTrue(violations.isEmpty(), "valid content must not be rejected");
    }
}
