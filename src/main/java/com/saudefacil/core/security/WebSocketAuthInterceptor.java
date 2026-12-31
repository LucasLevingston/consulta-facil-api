package com.saudefacil.core.security;

import com.saudefacil.application.service.conversation.ConversationAccessValidator;
import com.saudefacil.domain.port.out.auth.JwtBlacklistPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.security.Principal;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class WebSocketAuthInterceptor implements ChannelInterceptor {

    private final JwtTokenProvider jwtTokenProvider;
    private final CustomUserDetailsService userDetailsService;
    private final JwtBlacklistPort jwtBlacklistPort;
    private final ConversationAccessValidator conversationAccessValidator;

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null || accessor.getCommand() == null) {
            return message;
        }
        StompCommand command = accessor.getCommand();
        if (command == StompCommand.CONNECT) {
            authenticate(accessor);
        } else if (command == StompCommand.SUBSCRIBE) {
            authorizeSubscribe(accessor);
        } else if (command == StompCommand.SEND) {
            authorizeSend(accessor);
        }
        return message;
    }

    private void authenticate(StompHeaderAccessor accessor) {
        String token = extractToken(accessor);
        if (!StringUtils.hasText(token) || !jwtTokenProvider.validateToken(token)
                || jwtBlacklistPort.isBlacklisted(token)) {
            throw new AccessDeniedException("WebSocket CONNECT requires a valid JWT");
        }
        String userId = jwtTokenProvider.getUserIdFromToken(token);
        CustomUserDetails userDetails = userDetailsService.loadUserById(userId);
        if (userDetails.revokesTokenIssuedAt(jwtTokenProvider.getIssuedAt(token))) {
            throw new AccessDeniedException("WebSocket CONNECT requires a valid JWT");
        }
        accessor.setUser(new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities()));
        log.debug("WebSocket autenticado: {}", userId);
    }

    private void authorizeSubscribe(StompHeaderAccessor accessor) {
        String destination = accessor.getDestination();
        String userId = currentUserId(accessor.getUser());
        if (userId == null || destination == null) {
            throw new AccessDeniedException("WebSocket SUBSCRIBE requires an authenticated session");
        }
        if (destination.startsWith(WebSocketConstants.USER_QUEUE_PREFIX)) {
            return; // user destinations are resolved by Spring to the subscriber's own session
        }
        if (destination.startsWith(WebSocketConstants.CONVERSATION_TOPIC_PREFIX)) {
            String conversationId = destination.substring(WebSocketConstants.CONVERSATION_TOPIC_PREFIX.length());
            if (isParticipant(conversationId, userId)) {
                return;
            }
        }
        throw new AccessDeniedException("WebSocket SUBSCRIBE denied");
    }

    private void authorizeSend(StompHeaderAccessor accessor) {
        String destination = accessor.getDestination();
        if (destination == null || !destination.startsWith(WebSocketConstants.APP_PREFIX)) {
            throw new AccessDeniedException("WebSocket SEND allowed only to application destinations");
        }
    }

    private boolean isParticipant(String conversationId, String userId) {
        if (conversationId.isBlank() || conversationId.contains(WebSocketConstants.WILDCARD)) {
            return false;
        }
        try {
            conversationAccessValidator.findAccessibleConversation(conversationId, userId);
            return true;
        } catch (RuntimeException ex) {
            return false;
        }
    }

    private String currentUserId(Principal principal) {
        if (principal instanceof UsernamePasswordAuthenticationToken auth
                && auth.getPrincipal() instanceof CustomUserDetails details) {
            return details.getUserId();
        }
        return null;
    }

    private String extractToken(StompHeaderAccessor accessor) {
        List<String> authHeaders = accessor.getNativeHeader(WebSocketConstants.AUTH_HEADER);
        if (authHeaders != null && !authHeaders.isEmpty()) {
            String bearer = authHeaders.get(0);
            if (bearer != null && bearer.startsWith(WebSocketConstants.BEARER_PREFIX)) {
                return bearer.substring(WebSocketConstants.BEARER_PREFIX.length());
            }
        }
        return null;
    }
}
