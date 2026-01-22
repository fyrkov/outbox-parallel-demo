package io.github.fyrkov.outbox_demo.repository

import org.jooq.DSLContext
import org.jooq.impl.DSL.field
import org.jooq.impl.DSL.table
import org.springframework.stereotype.Repository

@Repository
class PartitionAssignmentsRepository(
    private val dsl: DSLContext,
) {
    fun assign(partitionKey: Short, workerId: String?): Int {
        return dsl.update(table("partition_assignments"))
            .set(field("worker_id", String::class.java), workerId)
            .where(field("partition_key", Short::class.java).eq(partitionKey))
            .execute()
    }

    fun listAll(): Map<Short, String?> {
        return dsl.select(
            field("partition_key", Short::class.java),
            field("worker_id", String::class.java)
        )
            .from(table("partition_assignments"))
            .fetch()
            .associate { it.value1() to it.value2() }
    }

    fun countAll(): Int {
        return dsl.fetchCount(table("partition_assignments"))
    }

    fun countByWorkerId(workerId: String): Int {
        return dsl.fetchCount(
            table("partition_assignments"),
            field("worker_id").eq(workerId)
        )
    }

    fun deassignRandomly(workerId: String, partitionsCount: Int): Int {
        val subquery = dsl.select(field("partition_key", Short::class.java))
            .from(table("partition_assignments"))
            .where(field("worker_id", String::class.java).eq(workerId))
            .limit(partitionsCount)

        return dsl.update(table("partition_assignments"))
            .set(field("worker_id", String::class.java), null as String?)
            .where(field("partition_key", Short::class.java).`in`(subquery))
            .execute()
    }


    fun assignRandomly(workerId: String, partitionsCount: Int): Int {
        val subquery = dsl.select(field("partition_key", Short::class.java))
            .from(table("partition_assignments"))
            .where(field("worker_id", String::class.java).isNull)
            .limit(partitionsCount)

        return dsl.update(table("partition_assignments"))
            .set(field("worker_id", String::class.java), workerId)
            .where(field("partition_key", Short::class.java).`in`(subquery))
            .execute()
    }

    fun getByWorkerId(id: String): List<Short> {
        return dsl.select(field("partition_key", Short::class.java))
            .from(table("partition_assignments"))
            .where(field("worker_id", String::class.java).eq(id))
            .orderBy(field("partition_key", Short::class.java))
            .fetch()
            .map { it.value1() }
    }
}
