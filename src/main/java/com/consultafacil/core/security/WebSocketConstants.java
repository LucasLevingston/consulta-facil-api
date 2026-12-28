package com.consultafacil.core.security;

public final class WebSocketConstants {

    public static final String APP_PREFIX = "/app/";
    public static final String CONVERSATION_TOPIC_PREFIX = "/topic/conversation.";
    public static final String USER_QUEUE_PREFIX = "/user/queue/";
    public static final String WILDCARD = "*";
    public static final String BEARER_PREFIX = "Bearer ";
    public static final String AUTH_HEADER = "Authorization";

    private WebSocketConstants() {
        throw new IllegalStateException("Constants class");
    }
}
