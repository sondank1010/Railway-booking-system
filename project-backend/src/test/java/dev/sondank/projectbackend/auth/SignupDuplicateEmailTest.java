package dev.sondank.projectbackend.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import dev.sondank.projectbackend.config.SupabaseProperties;
import dev.sondank.projectbackend.dto.auth.AuthDTO.RegisterRequest;
import dev.sondank.projectbackend.exception.ApiException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class SignupDuplicateEmailTest {
    private AuthService service;
    private MockRestServiceServer server;

    @BeforeEach
    void setUp() {
        RestTemplate restTemplate = new RestTemplate();
        server = MockRestServiceServer.bindTo(restTemplate).build();
        service = new AuthService(new SupabaseProperties(
                "https://auth.example", "test-key", "http://localhost:3000/dang-ky-thanh-cong"
        ), restTemplate, new ObjectMapper());
    }

    @ParameterizedTest
    @ValueSource(strings = {"user_already_exists", "email_exists"})
    void propagatesExplicitDuplicateEmailAsConflict(String providerCode) {
        server.expect(request -> {})
                .andRespond(withStatus(HttpStatus.BAD_REQUEST)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"error_code\":\"" + providerCode + "\"}"));
        assertDuplicate();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"id\":\"fake-id\",\"identities\":[]}",
            "{\"user\":{\"id\":\"fake-id\",\"identities\":[]}}"
    })
    void detectsObfuscatedDuplicateEvenWhenProviderReturnsSuccess(String response) {
        server.expect(request -> {}).andRespond(withSuccess(response, MediaType.APPLICATION_JSON));
        assertDuplicate();
    }

    @Test
    void newUserWithEmailIdentityStillReceivesConfirmationInstructions() {
        server.expect(request -> {}).andRespond(withSuccess(
                "{\"id\":\"new-id\",\"identities\":[{\"provider\":\"email\"}]}",
                MediaType.APPLICATION_JSON
        ));
        assertEquals("Vui lòng kiểm tra email để tiếp tục đăng ký.",
                service.register(new RegisterRequest("new@example.com", "password123")).message());
        server.verify();
    }

    private void assertDuplicate() {
        ApiException error = assertThrows(ApiException.class,
                () -> service.register(new RegisterRequest("existing@example.com", "password123")));
        assertEquals(HttpStatus.CONFLICT, error.getStatus());
        assertEquals("ACCOUNT_ALREADY_EXISTS", error.getCode());
        server.verify();
    }
}
