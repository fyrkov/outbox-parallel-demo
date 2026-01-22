package io.github.fyrkov.outbox_demo.repository

import io.github.fyrkov.outbox_demo.AbstractIntegrationTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.test.annotation.Rollback
import org.springframework.transaction.annotation.Transactional
import java.time.Duration

@Transactional
@Rollback
class PartitionAssignmentsRepositoryIntegrationTest @Autowired constructor(
    private val repository: PartitionAssignmentsRepository,
    private val workerRepository: WorkerRepository,
) : AbstractIntegrationTest() {

    @Test
    fun `should list all partition assignments`() {
        // given
        val workerId = "test-worker"
        workerRepository.upsert(workerId, Duration.ofMinutes(1))

        // when
        val assignments = repository.listAll()

        // then
        assertEquals(60, assignments.size)
        assertTrue(assignments.keys.containsAll((0..59).map { it.toShort() }))
        assertTrue(assignments.values.all { it == "test-worker" })
    }

    @Test
    fun `should count all partitions`() {
        // when
        val count = repository.countAll()

        // then
        assertEquals(60, count)
    }

    @Test
    fun `should count partitions by worker id`() {
        // given
        val workerId = "test-worker-count"
        workerRepository.upsert(workerId, Duration.ofMinutes(1))
        workerRepository.upsert("other-worker", Duration.ofMinutes(1))

        // when
        val count = repository.countByWorkerId(workerId)

        // then
        assertEquals(30, count)
    }

    @Test
    fun `should get partition keys by worker id`() {
        // given
        val workerId = "worker-id"
        workerRepository.upsert(workerId, Duration.ofMinutes(1))

        // when
        val partitions = repository.getByWorkerId(workerId)

        // then
        assertEquals(60, partitions.size)
    }
}
