package com.saudefacil.application.service.ai;

import com.saudefacil.core.exception.ServiceUnavailableException;
import com.saudefacil.api.dto.ai.ChatMessage;
import com.saudefacil.core.config.AnthropicProperties;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AnamnesisChatStreamServiceTest {

    @Mock
    HttpClient httpClient;

    @Mock
    HttpResponse<InputStream> httpResponse;

    AnamnesisChatStreamService service;

    @BeforeEach
    void setUp() {
        AnthropicProperties props = new AnthropicProperties();
        props.setApiKey("test-api-key");

        service = new AnamnesisChatStreamService(
                props,
                new AnthropicChatRequestBuilder(new ObjectMapper()),
                new ObjectMapper());

        ReflectionTestUtils.setField(service, "httpClient", httpClient);
    }

    @SuppressWarnings("unchecked")
    @Test
    void execute_contentBlockDelta_writesTextToOutputStream() throws Exception {
        String sseData = """
                event: content_block_start
                data: {"type":"content_block_start","index":0}

                data: {"type":"content_block_delta","delta":{"type":"text_delta","text":"Olá! "}}

                data: {"type":"content_block_delta","delta":{"type":"text_delta","text":"como posso ajudar?"}}

                data: {"type":"message_stop"}

                """;

        InputStream body = new ByteArrayInputStream(sseData.getBytes(StandardCharsets.UTF_8));
        when(httpResponse.body()).thenReturn(body);
        doReturn(httpResponse).when(httpClient).send(any(HttpRequest.class), any());

        StreamingResponseBody stream = service.execute(List.of(new ChatMessage("user", "Estou com dor")));
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        stream.writeTo(out);

        String written = out.toString(StandardCharsets.UTF_8);
        assertThat(written).contains("Olá! ").contains("como posso ajudar?");
    }

    @SuppressWarnings("unchecked")
    @Test
    void execute_messageStop_stopsReadingAfterStop() throws Exception {
        String sseData = """
                data: {"type":"content_block_delta","delta":{"type":"text_delta","text":"visible"}}

                data: {"type":"message_stop"}

                data: {"type":"content_block_delta","delta":{"type":"text_delta","text":"should not appear"}}

                """;

        InputStream body = new ByteArrayInputStream(sseData.getBytes(StandardCharsets.UTF_8));
        when(httpResponse.body()).thenReturn(body);
        doReturn(httpResponse).when(httpClient).send(any(HttpRequest.class), any());

        StreamingResponseBody stream = service.execute(List.of(new ChatMessage("user", "hi")));
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        stream.writeTo(out);

        String written = out.toString(StandardCharsets.UTF_8);
        assertThat(written).contains("visible").doesNotContain("should not appear");
    }

    @SuppressWarnings("unchecked")
    @Test
    void execute_nonDataLines_areSkipped() throws Exception {
        String sseData = """
                event: message_start
                : comment line
                data: {"type":"content_block_delta","delta":{"type":"text_delta","text":"ok"}}

                data: {"type":"message_stop"}

                """;

        InputStream body = new ByteArrayInputStream(sseData.getBytes(StandardCharsets.UTF_8));
        when(httpResponse.body()).thenReturn(body);
        doReturn(httpResponse).when(httpClient).send(any(HttpRequest.class), any());

        StreamingResponseBody stream = service.execute(List.of(new ChatMessage("user", "test")));
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        stream.writeTo(out);

        String written = out.toString(StandardCharsets.UTF_8);
        assertThat(written).isEqualTo("ok");
    }

    @SuppressWarnings("unchecked")
    @Test
    void execute_emptyDataLine_isSkipped() throws Exception {
        String sseData = "data: \ndata: {\"type\":\"message_stop\"}\n";

        InputStream body = new ByteArrayInputStream(sseData.getBytes(StandardCharsets.UTF_8));
        when(httpResponse.body()).thenReturn(body);
        doReturn(httpResponse).when(httpClient).send(any(HttpRequest.class), any());

        StreamingResponseBody stream = service.execute(List.of(new ChatMessage("user", "test")));
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        stream.writeTo(out);

        assertThat(out.size()).isZero();
    }

    @SuppressWarnings("unchecked")
    @Test
    void execute_deltaTypeNotTextDelta_isIgnored() throws Exception {
        String sseData = """
                data: {"type":"content_block_delta","delta":{"type":"input_json_delta","partial_json":"{}"}}

                data: {"type":"message_stop"}

                """;

        InputStream body = new ByteArrayInputStream(sseData.getBytes(StandardCharsets.UTF_8));
        when(httpResponse.body()).thenReturn(body);
        doReturn(httpResponse).when(httpClient).send(any(HttpRequest.class), any());

        StreamingResponseBody stream = service.execute(List.of(new ChatMessage("user", "test")));
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        stream.writeTo(out);

        assertThat(out.size()).isZero();
    }

    @SuppressWarnings("unchecked")
    @Test
    void execute_httpClientThrows_wrapsInRuntimeException() throws Exception {
        doThrow(new RuntimeException("Connection refused"))
                .when(httpClient).send(any(HttpRequest.class), any());

        StreamingResponseBody stream = service.execute(List.of(new ChatMessage("user", "test")));
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        assertThatThrownBy(() -> stream.writeTo(out))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Erro ao processar resposta de IA");
    }

    @Test
    void execute_withoutApiKey_failsBeforeStreamingWithClearError() throws Exception {
        AnthropicProperties semChave = new AnthropicProperties();
        AnamnesisChatStreamService semChaveService = new AnamnesisChatStreamService(
                semChave,
                new AnthropicChatRequestBuilder(new ObjectMapper()),
                new ObjectMapper());
        ReflectionTestUtils.setField(semChaveService, "httpClient", httpClient);

        assertThatThrownBy(() -> semChaveService.execute(List.of(new ChatMessage("user", "test"))))
                .isInstanceOf(ServiceUnavailableException.class)
                .hasMessageContaining("Assistente de IA indisponível");

        org.mockito.Mockito.verifyNoInteractions(httpClient);
    }
}
