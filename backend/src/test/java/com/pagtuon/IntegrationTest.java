package com.pagtuon;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;

/**
 * Runs the whole application on a real port with a real PostgreSQL and the content in src/test/resources.
 * Subclasses share one running context.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "pagtuon.content.path=src/test/resources/content")
@Import(TestcontainersConfiguration.class)
public abstract class IntegrationTest {

    @LocalServerPort
    private int port;

    /** A new browser: no cookies, and its own IP address so rate limits do not leak between tests. */
    protected ApiClient newClient() {
        return new ApiClient(port);
    }
}
