package io.github.fyrkov.outbox_demo

import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.test.context.ActiveProfiles
import org.testcontainers.postgresql.PostgreSQLContainer

@ActiveProfiles("test")
@SpringBootTest
abstract class AbstractIntegrationTest {

    companion object {
        @JvmStatic
        @ServiceConnection
        val postgresContainer: PostgreSQLContainer = PostgreSQLContainer("postgres:17")
            .withDatabaseName("postgres")
            .withUsername("postgres")
            .withPassword("secret")
            .apply { start() }
    }
}
