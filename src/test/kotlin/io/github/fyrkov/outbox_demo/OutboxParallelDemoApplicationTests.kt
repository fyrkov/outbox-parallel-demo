package io.github.fyrkov.outbox_demo

import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.jdbc.core.JdbcTemplate

@SpringBootTest
class OutboxParallelDemoApplicationTests : AbstractIntegrationTest() {

	@Autowired
	lateinit var jdbcTemplate: JdbcTemplate

	@Test
	fun contextLoads() {
	}

	@Test
	fun `pg_cron extension should be available`() {
		jdbcTemplate.execute("CREATE EXTENSION IF NOT EXISTS pg_cron")
	}

}
