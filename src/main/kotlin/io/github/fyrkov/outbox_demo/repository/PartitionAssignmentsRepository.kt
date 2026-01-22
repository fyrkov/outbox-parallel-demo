package io.github.fyrkov.outbox_demo.repository

import org.jooq.DSLContext
import org.jooq.impl.DSL.field
import org.jooq.impl.DSL.table
import org.springframework.stereotype.Repository

@Repository
class PartitionAssignmentsRepository(
    private val dsl: DSLContext,
) {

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

    fun getByWorkerId(id: String): List<Short> {
        return dsl.select(field("partition_key", Short::class.java))
            .from(table("partition_assignments"))
            .where(field("worker_id", String::class.java).eq(id))
            .orderBy(field("partition_key", Short::class.java))
            .fetch()
            .map { it.value1() }
    }
}
