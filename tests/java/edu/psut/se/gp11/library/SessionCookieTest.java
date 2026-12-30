package edu.psut.se.gp11.library;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * System test on a running server: a redirect with a message starts a session, and its id must not
 * appear in the page address (NFR-01).
 */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class SessionCookieTest {

    @LocalServerPort
    private int port;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void sessionIdIsNotPartOfTheRedirectAddress() throws Exception {
        long id = jdbcTemplate.queryForObject("""
                WITH c AS (INSERT INTO category (name) VALUES ('Session test') RETURNING id)
                INSERT INTO title (isbn, title, publisher, publication_year, replacement_price, category_id)
                SELECT '9780000000996', 'Session test', 'P', 2026, 1, id FROM c RETURNING id
                """, Long.class);
        HttpRequest request = HttpRequest
                .newBuilder(URI.create("http://localhost:" + port + "/librarian/titles/" + id + "/deactivate"))
                .POST(HttpRequest.BodyPublishers.noBody())
                .build();

        HttpResponse<Void> response = HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.discarding());

        assertThat(response.statusCode()).isEqualTo(302);
        assertThat(response.headers().firstValue("Location")).hasValueSatisfying(
                location -> assertThat(location).endsWith("/catalog/titles/" + id));
    }
}
