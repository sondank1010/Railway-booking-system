package dev.sondank.projectbackend.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import dev.sondank.projectbackend.config.SupabaseProperties;
import dev.sondank.projectbackend.dto.auth.AuthDTO.RegisterRequest;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class SignupRedirectTest {

    @ParameterizedTest
    @ValueSource(strings = {
            "http://localhost:3000/dang-ky-thanh-cong",
            "https://railgo.example/dang-ky-thanh-cong?source=email&next=/profile"
    })
    void sendsConfiguredCallbackAsOneEncodedQueryParameter(String redirectUrl) {
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        AuthService service = new AuthService(
                new SupabaseProperties("https://auth.example/", "test-key", redirectUrl),
                restTemplate,
                new ObjectMapper()
        );

        server.expect(request -> {
                    URI uri = request.getURI();
                    assertEquals("https", uri.getScheme());
                    assertEquals("auth.example", uri.getHost());
                    assertEquals("/auth/v1/signup", uri.getPath());
                    String rawQuery = uri.getRawQuery();
                    assertFalse(rawQuery.contains("&"), "Nested callback parameters must not escape into the signup query");
                    assertEquals("redirect_to=" + redirectUrl,
                            URLDecoder.decode(rawQuery, StandardCharsets.UTF_8));
                })
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("apikey", "test-key"))
                .andExpect(content().json("""
                        {"email":"new@example.com","password":"password123"}
                        """))
                .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));

        assertEquals("Vui lòng kiểm tra email để tiếp tục đăng ký.",
                service.register(new RegisterRequest("new@example.com", "password123")).message());
        server.verify();
    }
}
