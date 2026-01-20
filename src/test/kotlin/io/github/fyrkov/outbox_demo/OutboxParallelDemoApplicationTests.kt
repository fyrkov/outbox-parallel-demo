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
		val count = jdbcTemplate.queryForObject(
			"SELECT count(*) FROM pg_extension WHERE extname = 'pg_cron'",
			Int::class.java
		)
		assert(count == 1)
	}

	@Test
	fun `cleanup-publishers cron job should be scheduled`() {
		val count = jdbcTemplate.queryForObject(
			"SELECT count(*) FROM cron.job WHERE jobname = 'cleanup-publishers'",
			Int::class.java
		)
		assert(count == 1)
	}

}
