package com.saudefacil.adapter.out.oauth;

import com.saudefacil.core.config.GoogleOAuthProperties;
import com.saudefacil.core.exception.UnauthorizedException;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.MockedConstruction;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GoogleOAuthAdapterExchangeCodeTest {

    GoogleOAuthAdapter adapter;
    GoogleOAuthProperties googleProps;

    @BeforeEach
    void setUp() {
        googleProps = new GoogleOAuthProperties();
        googleProps.setClientId("client-id");
        googleProps.setClientSecret("client-secret");
        adapter = new GoogleOAuthAdapter(new ObjectMapper(), googleProps);
    }

    @Test
    void exchangeCode_success_returnsUserInfo() throws Exception {
        String tokenJson = """
                {"access_token":"tok-abc","token_type":"Bearer","expires_in":3600}
                """;
        String userJson = """
                {"sub":"g-456","email":"alice@gmail.com","email_verified":true,"name":"Alice","picture":"https://pic"}
                """;

        try (MockedConstruction<RestTemplate> mock = mockConstruction(RestTemplate.class,
                (rt, ctx) -> {
                    when(rt.postForObject(anyString(), any(), eq(String.class))).thenReturn(tokenJson);
                    when(rt.exchange(anyString(), eq(HttpMethod.GET), any(), eq(String.class)))
                            .thenReturn(ResponseEntity.ok(userJson));
                })) {

            var result = adapter.exchangeCode("auth-code", "http://localhost/callback");

            assertThat(result.sub()).isEqualTo("g-456");
            assertThat(result.email()).isEqualTo("alice@gmail.com");
            assertThat(result.name()).isEqualTo("Alice");
            assertThat(result.picture()).isEqualTo("https://pic");
        }
    }

    @Test
    void exchangeCode_googleReturnsError_throwsUnauthorized() {
        String tokenJson = """
                {"error":"invalid_grant","error_description":"Code was already redeemed."}
                """;

        try (MockedConstruction<RestTemplate> mock = mockConstruction(RestTemplate.class,
                (rt, ctx) -> when(rt.postForObject(anyString(), any(), eq(String.class))).thenReturn(tokenJson))) {

            assertThatThrownBy(() -> adapter.exchangeCode("bad-code", "http://localhost/callback"))
                    .isInstanceOf(UnauthorizedException.class)
                    .hasMessageContaining("Falha na troca do código Google");
        }
    }

    @Test
    void exchangeCode_restTemplateThrowsOnTokenRequest_throwsUnauthorized() {
        try (MockedConstruction<RestTemplate> mock = mockConstruction(RestTemplate.class,
                (rt, ctx) -> when(rt.postForObject(anyString(), any(), eq(String.class)))
                        .thenThrow(new RuntimeException("Connection refused")))) {

            assertThatThrownBy(() -> adapter.exchangeCode("some-code", "http://localhost/callback"))
                    .isInstanceOf(UnauthorizedException.class)
                    .hasMessageContaining("Falha ao autenticar com Google");
        }
    }

    @Test
    void exchangeCode_restTemplateThrowsOnUserinfoRequest_throwsUnauthorized() {
        String tokenJson = """
                {"access_token":"tok-xyz","token_type":"Bearer","expires_in":3600}
                """;

        try (MockedConstruction<RestTemplate> mock = mockConstruction(RestTemplate.class,
                (rt, ctx) -> {
                    when(rt.postForObject(anyString(), any(), eq(String.class))).thenReturn(tokenJson);
                    when(rt.exchange(anyString(), eq(HttpMethod.GET), any(), eq(String.class)))
                            .thenThrow(new RuntimeException("Userinfo endpoint unreachable"));
                })) {

            assertThatThrownBy(() -> adapter.exchangeCode("code-ok", "http://localhost/callback"))
                    .isInstanceOf(UnauthorizedException.class)
                    .hasMessageContaining("Falha ao autenticar com Google");
        }
    }

    @Test
    void exchangeCode_noPictureField_returnsPictureAsNull() throws Exception {
        String tokenJson = """
                {"access_token":"tok-abc","token_type":"Bearer"}
                """;
        String userJson = """
                {"sub":"g-789","email":"bob@gmail.com","email_verified":true,"name":"Bob"}
                """;

        try (MockedConstruction<RestTemplate> mock = mockConstruction(RestTemplate.class,
                (rt, ctx) -> {
                    when(rt.postForObject(anyString(), any(), eq(String.class))).thenReturn(tokenJson);
                    when(rt.exchange(anyString(), eq(HttpMethod.GET), any(), eq(String.class)))
                            .thenReturn(ResponseEntity.ok(userJson));
                })) {

            var result = adapter.exchangeCode("code-nopic", "http://localhost/callback");

            assertThat(result.picture()).isNull();
            assertThat(result.name()).isEqualTo("Bob");
        }
    }

    @Test
    void exchangeCode_noNameField_fallsBackToEmail() throws Exception {
        String tokenJson = """
                {"access_token":"tok-abc","token_type":"Bearer"}
                """;
        String userJson = """
                {"sub":"g-999","email":"carol@gmail.com","email_verified":true}
                """;

        try (MockedConstruction<RestTemplate> mock = mockConstruction(RestTemplate.class,
                (rt, ctx) -> {
                    when(rt.postForObject(anyString(), any(), eq(String.class))).thenReturn(tokenJson);
                    when(rt.exchange(anyString(), eq(HttpMethod.GET), any(), eq(String.class)))
                            .thenReturn(ResponseEntity.ok(userJson));
                })) {

            var result = adapter.exchangeCode("code-noname", "http://localhost/callback");

            assertThat(result.name()).isEqualTo("carol@gmail.com");
        }
    }
}
