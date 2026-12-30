package edu.psut.se.gp11.library;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;

/** System tests on a running server, for behaviour that MockMvc does not show (NFR-01). */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class WebServerTest {

    @LocalServerPort
    private int port;

    /** Opening a protected page starts a session. Its id must be in the cookie, not in the address. */
    @Test
    void sessionIdIsNotPartOfTheRedirectAddress() throws Exception {
        HttpResponse<String> response = get("/librarian/members");

        assertThat(response.statusCode()).isEqualTo(302);
        assertThat(response.headers().firstValue("Location")).hasValueSatisfying(
                location -> assertThat(location).endsWith("/login"));
        assertThat(response.headers().firstValue("Set-Cookie")).hasValueSatisfying(
                cookie -> assertThat(cookie).startsWith("JSESSIONID=").contains("HttpOnly"));
    }

    @Test
    void guestSeesPageNotFoundInsteadOfTheLoginPage() throws Exception {
        HttpResponse<String> response = get("/catalog/unknown");

        assertThat(response.statusCode()).isEqualTo(404);
        assertThat(response.body()).contains("Page not found");
    }

    /** PostgreSQL cannot store the character %00; the user gets a message instead of error 500. */
    @Test
    void zeroCharacterIsRefusedWithAMessage() throws Exception {
        HttpResponse<String> response = get("/catalog/search?q=%00");

        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(response.body()).contains("a value that is not allowed");
    }

    private HttpResponse<String> get(String path) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Accept", "text/html") // like a browser; otherwise errors are returned as JSON
                .build();
        return HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());
    }
}
