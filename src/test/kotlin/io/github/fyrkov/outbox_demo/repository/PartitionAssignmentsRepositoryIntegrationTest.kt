package io.github.fyrkov.outbox_demo.repository

import io.github.fyrkov.outbox_demo.AbstractIntegrationTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.transaction.annotation.Transactional
import java.time.Duration

@Transactional
@org.springframework.test.annotation.Rollback
class PartitionAssignmentsRepositoryIntegrationTest @Autowired constructor(
    private val repository: PartitionAssignmentsRepository,
    private val workerRepository: WorkerRepository,
) : AbstractIntegrationTest() {

    @Test
    fun `should list all partition assignments`() {
        // given
        repository.listAll().forEach { (key, _) -> repository.assign(key, null) }

        // when
        val assignments = repository.listAll()

        // then
        assertEquals(60, assignments.size)
        assertTrue(assignments.keys.containsAll((0..59).map { it.toShort() }))
        assertTrue(assignments.values.all { it == null })
    }

    @Test
    fun `should assign and list assignments`() {
        // given
        val workerId = "test-worker"
        workerRepository.upsert(workerId, Duration.ofMinutes(1))
        val partitionKey: Short = 5

        // when
        val updatedRows = repository.assign(partitionKey, workerId)
        val assignments = repository.listAll()

        // then
        assertEquals(1, updatedRows)
        assertEquals(workerId, assignments[partitionKey])
        assertEquals(null, assignments[6.toShort()])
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
        repository.assign(1.toShort(), workerId)
        repository.assign(2.toShort(), workerId)
        repository.assign(3.toShort(), "other-worker")

        // when
        val count = repository.countByWorkerId(workerId)

        // then
        assertEquals(2, count)
    }

    @Test
    fun `should deassign partitions from worker`() {
        // given
        val workerId = "test-worker-deassign"
        workerRepository.upsert(workerId, Duration.ofMinutes(1))
        repository.assign(1.toShort(), workerId)
        repository.assign(2.toShort(), workerId)
        repository.assign(3.toShort(), workerId)

        // when
        val deassignedCount = repository.deassignRandomly(workerId, 2)

        // then
        assertEquals(2, deassignedCount)
        assertEquals(1, repository.countByWorkerId(workerId))
    }

    @Test
    fun `should assign random partitions to worker`() {
        // given
        val workerId = "test-worker-assign-randomly"
        workerRepository.upsert(workerId, Duration.ofMinutes(1))
        
        // when
        val assignedCount = repository.assignRandomly(workerId, 5)
        
        // then
        assertEquals(5, assignedCount)
        assertEquals(5, repository.countByWorkerId(workerId))
    }

    @Test
    fun `should get partition keys by worker id`() {
        // given
        val workerId = "worker-id"
        workerRepository.upsert(workerId, Duration.ofMinutes(1))
        repository.assign(10.toShort(), workerId)
        repository.assign(5.toShort(), workerId)

        // when
        val partitions = repository.getByWorkerId(workerId)

        // then
        assertEquals(2, partitions.size)
        assertEquals(listOf(5.toShort(), 10.toShort()), partitions)
    }
}
