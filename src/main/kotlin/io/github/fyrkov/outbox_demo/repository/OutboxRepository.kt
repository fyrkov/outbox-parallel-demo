package io.github.fyrkov.outbox_demo.repository

import io.github.fyrkov.outbox_demo.domain.OutboxRecord
import org.jooq.DSLContext
import org.jooq.JSONB
import org.jooq.Record
import org.jooq.impl.DSL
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

    fun selectUnpublished(workerId: String, limit: Int, block: (List<OutboxRecord>) -> Unit = {}): Unit =
        dsl.transactionResult { cfg ->
            val tx = DSL.using(cfg)

            val rows = tx.fetch(
                """
            with my_keys as (
              select pa.partition_key
              from partition_assignments pa
              where pa.worker_id = ?
              for share
            ),
            picked as (
              select o.id
              from outbox o
              where o.published_at is null
                and o.partition_key in (select partition_key from my_keys)
              order by o.id
              for update skip locked
              limit ?
            )
            update outbox o
            set published_at = now()
            where o.id in (select id from picked)
            returning o.*;
            """.trimIndent(),
                workerId,
                limit
            ).map { deser(it) }
            block(rows)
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