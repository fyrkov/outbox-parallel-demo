package io.github.fyrkov.outbox_demo.repository

import org.jooq.DSLContext
import org.jooq.impl.DSL.field
import org.jooq.impl.DSL.table
import org.springframework.stereotype.Repository
import java.time.Duration
import java.time.Instant

@Repository
class PublishersRepository(
    private val dsl: DSLContext,
) {

    fun register(id: String, TTL: Duration): Int {
        return dsl.insertInto(table("publishers"))
            .set(field("id", String::class.java), id)
            .set(field("expires_at", Instant::class.java), Instant.now().plus(TTL))
            .execute()
    }

    fun refreshRegistration(id: String, TTL: Duration): Int {
        return dsl.update(table("publishers"))
            .set(field("expires_at", Instant::class.java), Instant.now().plus(TTL))
            .where(field("id").eq(id))
            .execute()
    }

    fun deregister(id: String): Int {
        return dsl.deleteFrom(table("publishers"))
            .where(field("id").eq(id))
            .execute()
    }

    fun cleanup(): List<String> {
        return dsl.deleteFrom(table("publishers"))
            .where(field("expires_at").lt(Instant.now()))
            .returning(field("id", String::class.java))
            .fetch()
            .getValues(field("id", String::class.java))
    }
}