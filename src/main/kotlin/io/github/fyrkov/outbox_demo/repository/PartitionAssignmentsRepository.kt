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
            field("publisher_id", String::class.java)
        )
            .from(table("partition_assignments"))
            .fetch()
            .associate { it.value1() to it.value2() }
    }
}
