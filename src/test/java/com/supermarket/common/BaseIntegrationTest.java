package com.supermarket.common;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Singleton PostgreSQL container shared by every integration test class, and a throwaway folder for uploaded files.
 * <p>
 * The container is started once per JVM (and removed by Testcontainers' Ryuk on exit) rather than
 * per class via {@code @Container}: Spring caches the application context across test classes, so a
 * per-class container would be stopped while the cached context still points at it.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
public abstract class BaseIntegrationTest {

    @ServiceConnection
    static final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    static {
        postgres.start();
    }

    @DynamicPropertySource
    static void storage(DynamicPropertyRegistry registry) throws IOException {
        Path uploads = Files.createTempDirectory("supermarket-test-uploads");
        registry.add("supermarket.storage.root", uploads::toString);
    }
}
