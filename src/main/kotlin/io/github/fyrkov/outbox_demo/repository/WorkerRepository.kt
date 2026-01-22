package io.github.fyrkov.outbox_demo.repository

import org.jooq.DSLContext
import org.jooq.impl.DSL.field
import org.jooq.impl.DSL.table
import org.springframework.stereotype.Repository
import java.time.Duration
import java.time.Instant

@Repository
class WorkerRepository(
    private val dsl: DSLContext,
) {

    fun upsert(id: String, ttl: Duration): Int {
        val expiresAt = Instant.now().plus(ttl)

        return dsl.insertInto(table("workers"))
            .set(field("id", String::class.java), id)
            .set(field("expires_at", Instant::class.java), expiresAt)
            .onConflict(field("id"))
            .doUpdate()
            .set(field("expires_at", Instant::class.java), expiresAt)
            .execute()
    }

    fun delete(id: String): Int {
        return dsl.deleteFrom(table("workers"))
            .where(field("id").eq(id))
            .execute()
    }

    fun listAll(): List<String> {
        return dsl.select(field("id", String::class.java))
            .from(table("workers"))
            .fetch()
            .map { it.value1() }
    }

    fun countAll(): Int {
        return dsl.fetchCount(table("workers"))
    }
}