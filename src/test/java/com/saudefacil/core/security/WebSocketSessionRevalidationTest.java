package com.saudefacil.core.security;

import com.saudefacil.application.service.conversation.ConversationAccessValidator;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.enums.UserRole;
import com.saudefacil.domain.port.out.auth.JwtBlacklistPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WebSocketSessionRevalidationTest {

    @Mock JwtTokenProvider jwtTokenProvider;
    @Mock CustomUserDetailsService userDetailsService;
    @Mock JwtBlacklistPort jwtBlacklistPort;
    @Mock ConversationAccessValidator conversationAccessValidator;
    @Mock MessageChannel channel;

    WebSocketAuthInterceptor interceptor;

    private static final String TOKEN = "session.jwt.token";
    private static final String USER_ID = "user-abc-123";
    private static final String DESTINATION = "/topic/conversation.conv-1";

    @BeforeEach
    void setUp() {
        interceptor = new WebSocketAuthInterceptor(jwtTokenProvider, userDetailsService,
                jwtBlacklistPort, conversationAccessValidator);
    }

    private Message<?> connect(Map<String, Object> session) {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.CONNECT);
        accessor.addNativeHeader("Authorization", "Bearer " + TOKEN);
        accessor.setSessionAttributes(session);
        accessor.setLeaveMutable(true);
        return MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
    }

    private Message<?> frame(StompCommand command, String destination, Map<String, Object> session) {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(command);
        accessor.setDestination(destination);
        CustomUserDetails details = new CustomUserDetails(User.builder()
                .id(USER_ID).email("test@email.com").name("Test User").password("hashed")
                .role(UserRole.PATIENT).build());
        accessor.setUser(new UsernamePasswordAuthenticationToken(details, null, details.getAuthorities()));
        accessor.setSessionAttributes(session);
        accessor.setLeaveMutable(true);
        return MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
    }

    private static Map<String, Object> sessionWithToken(String token) {
        Map<String, Object> session = new HashMap<>();
        session.put(WebSocketConstants.SESSION_TOKEN_ATTRIBUTE, token);
        return session;
    }

    private void stubConnectableToken() {
        when(jwtTokenProvider.validateToken(TOKEN)).thenReturn(true);
        when(jwtBlacklistPort.isBlacklisted(TOKEN)).thenReturn(false);
        when(jwtTokenProvider.getUserIdFromToken(TOKEN)).thenReturn(USER_ID);
        User user = User.builder().id(USER_ID).email("test@email.com").name("Test User")
                .password("hashed").role(UserRole.PATIENT).build();
        when(userDetailsService.loadUserById(USER_ID)).thenReturn(new CustomUserDetails(user));
    }

    @Test
    void connect_storesAcceptedTokenInSessionForLaterFrames() {
        stubConnectableToken();
        Map<String, Object> session = new HashMap<>();

        interceptor.preSend(connect(session), channel);

        assertThat(session).containsEntry(WebSocketConstants.SESSION_TOKEN_ATTRIBUTE, TOKEN);
    }

    @Test
    void send_afterTokenExpired_isRefused() {
        when(jwtTokenProvider.validateToken(TOKEN)).thenReturn(false);
        Message<?> message = frame(StompCommand.SEND, "/app/chat/conv-1", sessionWithToken(TOKEN));

        assertThatThrownBy(() -> interceptor.preSend(message, channel))
                .isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(conversationAccessValidator);
    }

    @Test
    void send_afterTokenBlacklisted_isRefused() {
        when(jwtTokenProvider.validateToken(TOKEN)).thenReturn(true);
        when(jwtBlacklistPort.isBlacklisted(TOKEN)).thenReturn(true);
        Message<?> message = frame(StompCommand.SEND, "/app/chat/conv-1", sessionWithToken(TOKEN));

        assertThatThrownBy(() -> interceptor.preSend(message, channel))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void subscribe_afterTokenExpired_isRefused() {
        when(jwtTokenProvider.validateToken(TOKEN)).thenReturn(false);
        Message<?> message = frame(StompCommand.SUBSCRIBE, DESTINATION, sessionWithToken(TOKEN));

        assertThatThrownBy(() -> interceptor.preSend(message, channel))
                .isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(conversationAccessValidator);
    }

    @Test
    void subscribe_afterTokenBlacklisted_isRefused() {
        when(jwtTokenProvider.validateToken(TOKEN)).thenReturn(true);
        when(jwtBlacklistPort.isBlacklisted(TOKEN)).thenReturn(true);
        Message<?> message = frame(StompCommand.SUBSCRIBE, DESTINATION, sessionWithToken(TOKEN));

        assertThatThrownBy(() -> interceptor.preSend(message, channel))
                .isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(conversationAccessValidator);
    }

    @Test
    void send_sessionWithoutStoredToken_isRefused() {
        Message<?> message = frame(StompCommand.SEND, "/app/chat/conv-1", new HashMap<>());

        assertThatThrownBy(() -> interceptor.preSend(message, channel))
                .isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(jwtTokenProvider);
    }

    @Test
    void send_stillValidToken_isAllowed() {
        when(jwtTokenProvider.validateToken(TOKEN)).thenReturn(true);
        when(jwtBlacklistPort.isBlacklisted(TOKEN)).thenReturn(false);
        Message<?> message = frame(StompCommand.SEND, "/app/chat/conv-1", sessionWithToken(TOKEN));

        assertThat(interceptor.preSend(message, channel)).isSameAs(message);
    }
}
