package io.github.fyrkov.outbox_demo.repository

import io.github.fyrkov.outbox_demo.domain.OutboxRecord
import org.jooq.DSLContext
import org.jooq.JSONB
import org.jooq.Record
import org.jooq.impl.DSL.field
import org.jooq.impl.DSL.table
import org.springframework.stereotype.Repository
import java.time.Instant

@Repository
class OutboxRepository(
    private val dsl: DSLContext,
) {

    fun insert(aggregateType: String, aggregateId: String, payload: String): Long {
        return dsl.insertInto(table("outbox"))
            .set(field("aggregate_type", String::class.java), aggregateType)
            .set(field("aggregate_id", String::class.java), aggregateId)
            .set(field("payload", JSONB::class.java), JSONB.valueOf(payload))
            .returning(field("id"))
            .fetchSingle()
            .get(field("id"), Long::class.java)
    }

    fun selectUnpublished(workerId: String, limit: Int): List<OutboxRecord> {
        val assignedPartitionKeys =
            dsl.select(field("partition_key", Short::class.java))
                .from(table("partition_assignments"))
                .where(field("worker_id").eq(workerId))

        return dsl.selectFrom(table("outbox"))
            .where(field("published_at").isNull)
            .and(field("partition_key", Short::class.java).`in`(assignedPartitionKeys))
            .orderBy(field("id"))
            .limit(limit)
            .fetch { deser(it) }
    }

    private fun deser(record: Record): OutboxRecord = OutboxRecord(
        id = record.get(field("id", Long::class.java)),
        aggregateType = record.get(field("aggregate_type", String::class.java)),
        aggregateId = record.get(field("aggregate_id", String::class.java)),
        payload = record.get(field("payload", JSONB::class.java))?.data() ?: "{}",
        createdAt = record.get(field("created_at"), Instant::class.java),
        publishedAt = record.get(field("published_at"), Instant::class.java)
    )
}