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
class PublishersRepositoryIntegrationTest @Autowired constructor(
    private val publishersRepository: PublishersRepository,
    private val dsl: DSLContext,
) : AbstractIntegrationTest() {


    @Test
    fun `should register a publisher`() {
        // given
        val id = "publisher-1"
        val ttl = Duration.ofMinutes(5)

        // when
        val rows = publishersRepository.register(id, ttl)

        // then
        assertEquals(1, rows)
        val record = dsl.selectFrom(table("publishers"))
            .where(field("id").eq(id))
            .fetchOne()
        assertNotNull(record)
        assertEquals(id, record?.get("id"))
        assertNotNull(record?.get("expires_at"))
    }

    @Test
    fun `should refresh registration for a publisher`() {
        // given
        val id = "publisher-2"
        val ttl = Duration.ofMinutes(5)
        publishersRepository.register(id, ttl)
        val initialExpiresAt = dsl.select(field("expires_at"))
            .from(table("publishers"))
            .where(field("id").eq(id))
            .fetchSingle()
            .get("expires_at", Instant::class.java)!!

        // when
        val rows = publishersRepository.refreshRegistration(id, Duration.ofMinutes(10))

        // then
        assertEquals(1, rows)
        val newExpiresAt = dsl.select(field("expires_at"))
            .from(table("publishers"))
            .where(field("id").eq(id))
            .fetchSingle()
            .get("expires_at", Instant::class.java)!!

        assertTrue(newExpiresAt.isAfter(initialExpiresAt))
    }

    @Test
    fun `should deregister a publisher`() {
        // given
        val id = "publisher-3"
        publishersRepository.register(id, Duration.ofMinutes(5))

        // when
        val rows = publishersRepository.deregister(id)

        // then
        assertEquals(1, rows)
        val count = dsl.fetchCount(table("publishers"), field("id").eq(id))
        assertEquals(0, count)
    }

    @Test
    fun `should cleanup expired publishers`() {
        // given
        val id1 = "publisher-expired"
        val id2 = "publisher-active"

        // Manual insert to control expires_at
        dsl.insertInto(table("publishers"))
            .set(field("id", String::class.java), id1)
            .set(field("expires_at", Instant::class.java), Instant.now().minus(Duration.ofMinutes(1)))
            .execute()

        publishersRepository.register(id2, Duration.ofMinutes(5))

        // when
        val removedIds = publishersRepository.cleanup()

        // then
        assertEquals(listOf(id1), removedIds)
        val count1 = dsl.fetchCount(table("publishers"), field("id").eq(id1))
        val count2 = dsl.fetchCount(table("publishers"), field("id").eq(id2))
        assertEquals(0, count1)
        assertEquals(1, count2)
    }

}