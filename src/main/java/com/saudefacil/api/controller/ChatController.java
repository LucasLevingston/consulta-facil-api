package com.saudefacil.api.controller;

import com.saudefacil.api.dto.messaging.SendMessageDTO;
import com.saudefacil.application.port.in.conversation.SendMessageUseCase;
import com.saudefacil.core.security.CustomUserDetails;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Controller;

import java.security.Principal;

@Slf4j
@Controller
@RequiredArgsConstructor
public class ChatController {

    private final SendMessageUseCase sendMessageUseCase;

    @MessageMapping("/chat/{conversationId}")
    public void handleMessage(
            @DestinationVariable String conversationId,
            @Payload @Valid SendMessageDTO dto,
            Principal principal) {
        if (principal == null) {
            log.warn("Unauthenticated WS message attempt on conversation {}", conversationId);
            return;
        }
        String senderId = ((CustomUserDetails) ((org.springframework.security.authentication.UsernamePasswordAuthenticationToken) principal).getPrincipal()).getUserId();
        sendMessageUseCase.execute(conversationId, senderId, dto.content());
    }
}
