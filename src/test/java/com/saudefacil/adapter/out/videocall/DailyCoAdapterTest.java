package com.saudefacil.adapter.out.videocall;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import java.net.ServerSocket;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DailyCoAdapterTest {

    private static final String ROOMS = "https://api.daily.co/v1/rooms";

    private final RestTemplate restTemplate = mock(RestTemplate.class);
    private DailyCoAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new DailyCoAdapter(new DailyCoProperties());
        ReflectionTestUtils.setField(adapter, "restTemplate", restTemplate);
    }

    @Test
    @SuppressWarnings("unchecked")
    void createRoom_namesTheRoomAfterTheAppointment() {
        when(restTemplate.postForEntity(eq(ROOMS), any(), eq(String.class)))
                .thenReturn(ResponseEntity.ok("{\"url\":\"https://demo.daily.co/appt-1\"}"));

        var result = adapter.createRoom("appt-1", 2_000_000_000L);

        ArgumentCaptor<HttpEntity<String>> request = ArgumentCaptor.forClass(HttpEntity.class);
        verify(restTemplate).postForEntity(eq(ROOMS), request.capture(), eq(String.class));
        assertThat(request.getValue().getBody())
                .contains("\"name\":\"appt-1\"")
                .contains("\"privacy\":\"private\"");
        assertThat(result.roomUrl()).isEqualTo("https://demo.daily.co/appt-1");
    }

    @Test
    @SuppressWarnings("unchecked")
    void createRoom_reusesTheRoomThatAlreadyExists() {
        when(restTemplate.postForEntity(eq(ROOMS), any(), eq(String.class)))
                .thenThrow(HttpClientErrorException.create(
                        HttpStatus.BAD_REQUEST, "Bad Request", new HttpHeaders(), new byte[0], null));
        when(restTemplate.postForEntity(eq(ROOMS + "/appt-1"), any(), eq(String.class)))
                .thenReturn(ResponseEntity.ok("{\"url\":\"https://demo.daily.co/appt-1\"}"));

        var result = adapter.createRoom("appt-1", 2_000_000_000L);

        ArgumentCaptor<HttpEntity<String>> update = ArgumentCaptor.forClass(HttpEntity.class);
        verify(restTemplate).postForEntity(eq(ROOMS + "/appt-1"), update.capture(), eq(String.class));
        assertThat(update.getValue().getBody()).contains("\"privacy\":\"private\"");
        assertThat(result.roomUrl()).isEqualTo("https://demo.daily.co/appt-1");
    }

    @Test
    void createToken_givesUpWhenDailyCoStopsAnswering() throws Exception {
        // Accepts the TCP connection but never replies, like a stalled Daily.co endpoint.
        try (ServerSocket stalled = new ServerSocket(0)) {
            DailyCoProperties properties = new DailyCoProperties();
            properties.setApiUrl("http://localhost:" + stalled.getLocalPort());
            properties.setReadTimeoutMs(300);
            DailyCoAdapter stalledAdapter = new DailyCoAdapter(properties);

            long start = System.nanoTime();
            var result = stalledAdapter.createToken("appt-1", "user-1", 2_000_000_000L);
            long elapsedMs = Duration.ofNanos(System.nanoTime() - start).toMillis();

            assertThat(result.token()).isEmpty();
            assertThat(elapsedMs).isLessThan(10_000);
        }
    }
}
