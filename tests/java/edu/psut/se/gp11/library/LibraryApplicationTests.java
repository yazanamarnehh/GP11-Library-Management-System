package edu.psut.se.gp11.library;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/**
 * Integration test: the full Spring application context starts with a real PostgreSQL.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class LibraryApplicationTests {

    @Test
    void contextLoads() {
    }
}
