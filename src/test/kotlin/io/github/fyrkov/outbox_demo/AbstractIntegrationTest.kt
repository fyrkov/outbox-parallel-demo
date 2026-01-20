package io.github.fyrkov.outbox_demo

import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.test.context.ActiveProfiles
import org.testcontainers.postgresql.PostgreSQLContainer
import org.testcontainers.utility.DockerImageName

@ActiveProfiles("test")
@SpringBootTest
abstract class AbstractIntegrationTest {

    companion object {
        private val image = DockerImageName
            .parse("postgres-pg_cron:17")
            .asCompatibleSubstituteFor("postgres")

        @JvmStatic
        @ServiceConnection
        val postgresContainer: PostgreSQLContainer = PostgreSQLContainer(image)
            .withDatabaseName("postgres")
            .withUsername("postgres")
            .withPassword("secret")
            .apply { start() }
    }
}
