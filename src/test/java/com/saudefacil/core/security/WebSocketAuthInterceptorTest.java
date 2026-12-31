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
import org.springframework.security.core.Authentication;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WebSocketAuthInterceptorTest {

    @Mock JwtTokenProvider jwtTokenProvider;
    @Mock CustomUserDetailsService userDetailsService;
    @Mock JwtBlacklistPort jwtBlacklistPort;
    @Mock ConversationAccessValidator conversationAccessValidator;
    @Mock MessageChannel channel;

    WebSocketAuthInterceptor interceptor;

    private static final String VALID_TOKEN = "valid.jwt.token";
    private static final String USER_ID = "user-abc-123";
    private static final String CONVERSATION_ID = "conv-1";
    private static final String CONVERSATION_DESTINATION = "/topic/conversation." + CONVERSATION_ID;

    @BeforeEach
    void setUp() {
        interceptor = new WebSocketAuthInterceptor(jwtTokenProvider, userDetailsService,
                jwtBlacklistPort, conversationAccessValidator);
    }

    private CustomUserDetails userDetails() {
        User user = User.builder()
                .id(USER_ID)
                .email("test@email.com")
                .name("Test User")
                .password("hashed")
                .role(UserRole.PATIENT)
                .build();
        return new CustomUserDetails(user);
    }

    private UsernamePasswordAuthenticationToken authenticatedSession() {
        CustomUserDetails details = userDetails();
        return new UsernamePasswordAuthenticationToken(details, null, details.getAuthorities());
    }

    private Message<?> connectMessageWithToken(String bearerToken) {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.CONNECT);
        if (bearerToken != null) {
            accessor.addNativeHeader("Authorization", bearerToken);
        }
        accessor.setSessionAttributes(new HashMap<>());
        accessor.setLeaveMutable(true);
        return MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
    }

    private Message<?> frame(StompCommand command, String destination, boolean authenticated) {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(command);
        if (destination != null) {
            accessor.setDestination(destination);
        }
        if (authenticated) {
            accessor.setUser(authenticatedSession());
            accessor.setSessionAttributes(sessionWithToken(VALID_TOKEN));
            when(jwtTokenProvider.validateToken(VALID_TOKEN)).thenReturn(true);
            when(jwtBlacklistPort.isBlacklisted(VALID_TOKEN)).thenReturn(false);
        }
        accessor.setLeaveMutable(true);
        return MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
    }

    private static Map<String, Object> sessionWithToken(String token) {
        Map<String, Object> session = new HashMap<>();
        session.put(WebSocketConstants.SESSION_TOKEN_ATTRIBUTE, token);
        return session;
    }

    private void stubValidToken() {
        when(jwtTokenProvider.validateToken(VALID_TOKEN)).thenReturn(true);
        when(jwtBlacklistPort.isBlacklisted(VALID_TOKEN)).thenReturn(false);
        when(jwtTokenProvider.getUserIdFromToken(VALID_TOKEN)).thenReturn(USER_ID);
        when(userDetailsService.loadUserById(USER_ID)).thenReturn(userDetails());
    }

    // ── CONNECT ───────────────────────────────────────────────────────────

    @Test
    void connect_tokenIssuedBeforePasswordReset_isRefused() {
        when(jwtTokenProvider.validateToken(VALID_TOKEN)).thenReturn(true);
        when(jwtBlacklistPort.isBlacklisted(VALID_TOKEN)).thenReturn(false);
        when(jwtTokenProvider.getUserIdFromToken(VALID_TOKEN)).thenReturn(USER_ID);
        User revoked = User.builder().id(USER_ID).email("test@email.com").name("Test User")
                .password("hashed").role(UserRole.PATIENT)
                .tokensValidAfter(java.time.LocalDateTime.now()).build();
        when(userDetailsService.loadUserById(USER_ID)).thenReturn(new CustomUserDetails(revoked));
        when(jwtTokenProvider.getIssuedAt(VALID_TOKEN))
                .thenReturn(java.util.Date.from(java.time.Instant.now().minusSeconds(3600)));

        assertThatThrownBy(() -> interceptor.preSend(connectMessageWithToken("Bearer " + VALID_TOKEN), channel))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void connect_validToken_setsAuthenticatedUser() {
        stubValidToken();

        Message<?> result = interceptor.preSend(connectMessageWithToken("Bearer " + VALID_TOKEN), channel);

        Authentication auth = (Authentication) StompHeaderAccessor.wrap(result).getUser();
        assertThat(auth).isInstanceOf(UsernamePasswordAuthenticationToken.class);
        assertThat(auth.isAuthenticated()).isTrue();
    }

    @Test
    void connect_invalidToken_isRejected() {
        when(jwtTokenProvider.validateToken(VALID_TOKEN)).thenReturn(false);

        assertThatThrownBy(() -> interceptor.preSend(connectMessageWithToken("Bearer " + VALID_TOKEN), channel))
                .isInstanceOf(AccessDeniedException.class);
        verify(userDetailsService, never()).loadUserById(any());
    }

    @Test
    void connect_blacklistedToken_isRejected() {
        when(jwtTokenProvider.validateToken(VALID_TOKEN)).thenReturn(true);
        when(jwtBlacklistPort.isBlacklisted(VALID_TOKEN)).thenReturn(true);

        assertThatThrownBy(() -> interceptor.preSend(connectMessageWithToken("Bearer " + VALID_TOKEN), channel))
                .isInstanceOf(AccessDeniedException.class);
        verify(userDetailsService, never()).loadUserById(any());
    }

    @Test
    void connect_withoutAuthorizationHeader_isRejected() {
        assertThatThrownBy(() -> interceptor.preSend(connectMessageWithToken(null), channel))
                .isInstanceOf(AccessDeniedException.class);
        verify(jwtTokenProvider, never()).validateToken(any());
    }

    @Test
    void connect_bearerPrefixWithoutToken_isRejected() {
        assertThatThrownBy(() -> interceptor.preSend(connectMessageWithToken("Bearer "), channel))
                .isInstanceOf(AccessDeniedException.class);
        verify(jwtTokenProvider, never()).validateToken(any());
    }

    @Test
    void connect_nonBearerScheme_isRejected() {
        assertThatThrownBy(() -> interceptor.preSend(connectMessageWithToken("Basic dXNlcjpwYXNz"), channel))
                .isInstanceOf(AccessDeniedException.class);
        verify(jwtTokenProvider, never()).validateToken(any());
    }

    // ── SUBSCRIBE ─────────────────────────────────────────────────────────

    @Test
    void subscribe_participantConversation_isAllowed() {
        Message<?> message = frame(StompCommand.SUBSCRIBE, CONVERSATION_DESTINATION, true);

        assertThat(interceptor.preSend(message, channel)).isSameAs(message);
        verify(conversationAccessValidator).findAccessibleConversation(CONVERSATION_ID, USER_ID);
    }

    @Test
    void subscribe_conversationOfAnotherUser_isDenied() {
        doThrow(new AccessDeniedException("Access denied"))
                .when(conversationAccessValidator).findAccessibleConversation(CONVERSATION_ID, USER_ID);
        Message<?> message = frame(StompCommand.SUBSCRIBE, CONVERSATION_DESTINATION, true);

        assertThatThrownBy(() -> interceptor.preSend(message, channel))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void subscribe_wildcardConversationPattern_isDeniedWithoutLookup() {
        Message<?> message = frame(StompCommand.SUBSCRIBE, "/topic/conversation.*", true);

        assertThatThrownBy(() -> interceptor.preSend(message, channel))
                .isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(conversationAccessValidator);
    }

    @Test
    void subscribe_unauthenticatedSession_isDenied() {
        Message<?> message = frame(StompCommand.SUBSCRIBE, CONVERSATION_DESTINATION, false);

        assertThatThrownBy(() -> interceptor.preSend(message, channel))
                .isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(conversationAccessValidator);
    }

    @Test
    void subscribe_ownUserQueue_isAllowed() {
        Message<?> message = frame(StompCommand.SUBSCRIBE, "/user/queue/notifications", true);

        assertThat(interceptor.preSend(message, channel)).isSameAs(message);
        verifyNoInteractions(conversationAccessValidator);
    }

    @Test
    void subscribe_arbitraryTopic_isDenied() {
        Message<?> message = frame(StompCommand.SUBSCRIBE, "/topic/anything", true);

        assertThatThrownBy(() -> interceptor.preSend(message, channel))
                .isInstanceOf(AccessDeniedException.class);
    }

    // ── SEND ──────────────────────────────────────────────────────────────

    @Test
    void send_applicationDestination_isAllowed() {
        Message<?> message = frame(StompCommand.SEND, "/app/chat/" + CONVERSATION_ID, true);

        assertThat(interceptor.preSend(message, channel)).isSameAs(message);
    }

    @Test
    void send_topicDestination_isDenied() {
        Message<?> message = frame(StompCommand.SEND, CONVERSATION_DESTINATION, true);

        assertThatThrownBy(() -> interceptor.preSend(message, channel))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void send_queueDestination_isDenied() {
        Message<?> message = frame(StompCommand.SEND, "/queue/notifications", true);

        assertThatThrownBy(() -> interceptor.preSend(message, channel))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void disconnect_passesThroughUnchanged() {
        Message<?> message = frame(StompCommand.DISCONNECT, null, false);

        assertThat(interceptor.preSend(message, channel)).isSameAs(message);
        verifyNoInteractions(jwtTokenProvider, userDetailsService, conversationAccessValidator);
    }
}
