package com.saudefacil.adapter.out.videocall;

import org.springframework.web.client.HttpClientErrorException;
import com.saudefacil.domain.port.out.VideoCallPort;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.time.Instant;

@Slf4j
@Component
@ConditionalOnProperty(name = "dailyco.enabled", havingValue = "true")
public class DailyCoAdapter implements VideoCallPort {

    private final DailyCoProperties properties;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    public DailyCoAdapter(DailyCoProperties properties) {
        this.properties = properties;
        this.restTemplate = createRestTemplate(properties);
        this.objectMapper = new ObjectMapper();
    }

    // Without timeouts a stalled Daily.co call would hold the request thread indefinitely.
    static RestTemplate createRestTemplate(DailyCoProperties properties) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(properties.getConnectTimeoutMs());
        factory.setReadTimeout(properties.getReadTimeoutMs());
        return new RestTemplate(factory);
    }

    @Override
    public VideoCallResult createRoom(String appointmentId, long expiryEpochSeconds) {
        try {
            HttpHeaders headers = createAuthHeaders();
            // Private: joining requires a meeting token, which only the appointment participants receive.
            String roomSettings = String.format(
                    "\"privacy\":\"private\",\"properties\":{\"exp\":%d,\"enable_screenshare\":false}",
                    expiryEpochSeconds);

            ResponseEntity<String> response = createOrUpdateRoom(appointmentId, roomSettings, headers);
            if (response.getStatusCode() != HttpStatus.OK) {
                log.error("[Daily.co] Failed to create room for appointment {}: status {}", appointmentId, response.getStatusCode());
                return new VideoCallResult("", "", "");
            }

            JsonNode jsonNode = objectMapper.readTree(response.getBody());
            String roomUrl = jsonNode.get("url").asText();
            String expiresAt = Instant.ofEpochSecond(expiryEpochSeconds).toString();

            log.info("[Daily.co] Created room for appointment {}: {}", appointmentId, roomUrl);
            return new VideoCallResult(roomUrl, "", expiresAt);
        } catch (Exception e) {
            log.error("[Daily.co] Error creating room for appointment {}: {}", appointmentId, e.getMessage(), e);
            return new VideoCallResult("", "", "");
        }
    }

    @Override
    public VideoCallResult createToken(String roomName, String userId, long expiryEpochSeconds) {
        try {
            String url = properties.getApiUrl() + "/meeting-tokens";
            HttpHeaders headers = createAuthHeaders();
            String body = String.format(
                    "{\"properties\":{\"room_name\":\"%s\",\"exp\":%d,\"user_id\":\"%s\"}}",
                    roomName, expiryEpochSeconds, userId
            );
            HttpEntity<String> entity = new HttpEntity<>(body, headers);

            ResponseEntity<String> response = restTemplate.postForEntity(url, entity, String.class);
            if (response.getStatusCode() != HttpStatus.OK) {
                log.error("[Daily.co] Failed to create token for room {} and user {}: status {}", roomName, userId, response.getStatusCode());
                return new VideoCallResult("", "", "");
            }

            JsonNode jsonNode = objectMapper.readTree(response.getBody());
            String token = jsonNode.get("token").asText();
            String expiresAt = Instant.ofEpochSecond(expiryEpochSeconds).toString();

            log.info("[Daily.co] Created token for room {} and user {}", roomName, userId);
            return new VideoCallResult("", token, expiresAt);
        } catch (Exception e) {
            log.error("[Daily.co] Error creating token for room {} and user {}: {}", roomName, userId, e.getMessage(), e);
            return new VideoCallResult("", "", "");
        }
    }

    // The room is named after the appointment, so the token can be issued for it later. Daily.co answers
    // 400 when the name is taken: the room is then updated, which also covers a rescheduled appointment.
    private ResponseEntity<String> createOrUpdateRoom(String roomName, String roomSettings, HttpHeaders headers) {
        String rooms = properties.getApiUrl() + "/rooms";
        try {
            String body = "{\"name\":\"" + roomName + "\"," + roomSettings + "}";
            return restTemplate.postForEntity(rooms, new HttpEntity<>(body, headers), String.class);
        } catch (HttpClientErrorException.BadRequest e) {
            String body = "{" + roomSettings + "}";
            return restTemplate.postForEntity(rooms + "/" + roomName, new HttpEntity<>(body, headers), String.class);
        }
    }

    private HttpHeaders createAuthHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", "Bearer " + properties.getApiKey());
        headers.set("Content-Type", "application/json");
        return headers;
    }
}
