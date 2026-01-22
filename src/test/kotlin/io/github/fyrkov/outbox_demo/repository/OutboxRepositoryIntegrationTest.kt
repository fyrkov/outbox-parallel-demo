package io.github.fyrkov.outbox_demo.repository

import io.github.fyrkov.outbox_demo.AbstractIntegrationTest
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.test.annotation.Rollback
import org.springframework.transaction.annotation.Transactional
import java.time.Duration

@Transactional
@Rollback
class OutboxRepositoryIntegrationTest @Autowired constructor(
    private val outboxRepository: OutboxRepository,
    private val workerRepository: WorkerRepository,
) : AbstractIntegrationTest() {


    @Test
    fun `should insert a record in the outbox`() {
        // given
        val aggregateType = "account"
        val aggregateId = "123"
        val payload = """{"balance":100}"""

        // when
        val id = outboxRepository.insert(aggregateType, aggregateId, payload)

        // then
        assertNotNull(id)
    }

    @Test
    fun `should select unpublished records`() {
        workerRepository.upsert("workerId", Duration.ofMinutes(1))

        outboxRepository.selectUnpublished("workerId", 10) { records ->

            assertEquals(10, records.size)

            records.forEach { record ->
                assertNotNull(record.id)
                assertEquals("test_type", record.aggregateType)
                assertTrue(record.aggregateId.startsWith("test_id_"))
                assertEquals("{}", record.payload)
                assertNotNull(record.createdAt)
                assertNotNull(record.publishedAt)
            }
        }
    }
}