package io.github.fyrkov.outbox_demo.repository

import io.github.fyrkov.outbox_demo.AbstractIntegrationTest
import org.jooq.DSLContext
import org.jooq.impl.DSL.field
import org.jooq.impl.DSL.table
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.test.annotation.Rollback
import org.springframework.transaction.annotation.Transactional
import java.time.Duration
import java.time.Instant

@Transactional
@Rollback
class PublisherRepositoryIntegrationTest @Autowired constructor(
    private val workerRepository: WorkerRepository,
    private val dsl: DSLContext,
) : AbstractIntegrationTest() {


    @Test
    fun `should register a worker`() {
        // given
        val id = "publisher-1"
        val ttl = Duration.ofMinutes(5)

        // when
        val rows = workerRepository.register(id, ttl)

        // then
        assertEquals(1, rows)
        val record = dsl.selectFrom(table("workers"))
            .where(field("id").eq(id))
            .fetchOne()
        assertNotNull(record)
        assertEquals(id, record?.get("id"))
        assertNotNull(record?.get("expires_at"))
    }

    @Test
    fun `should refresh registration for a worker`() {
        // given
        val id = "publisher-2"
        val ttl = Duration.ofMinutes(5)
        workerRepository.register(id, ttl)
        val initialExpiresAt = dsl.select(field("expires_at"))
            .from(table("workers"))
            .where(field("id").eq(id))
            .fetchSingle()
            .get("expires_at", Instant::class.java)!!

        // when
        val rows = workerRepository.renewRegistration(id, Duration.ofMinutes(10))

        // then
        assertEquals(1, rows)
        val newExpiresAt = dsl.select(field("expires_at"))
            .from(table("workers"))
            .where(field("id").eq(id))
            .fetchSingle()
            .get("expires_at", Instant::class.java)!!

        assertTrue(newExpiresAt.isAfter(initialExpiresAt))
    }

    @Test
    fun `should deregister a worker`() {
        // given
        val id = "publisher-3"
        workerRepository.register(id, Duration.ofMinutes(5))

        // when
        val rows = workerRepository.deregister(id)

        // then
        assertEquals(1, rows)
        val count = dsl.fetchCount(table("workers"), field("id").eq(id))
        assertEquals(0, count)
    }
}