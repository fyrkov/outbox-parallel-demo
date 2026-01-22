package io.github.fyrkov.outbox_demo.publisher

import io.github.fyrkov.outbox_demo.domain.OutboxRecord
import io.github.fyrkov.outbox_demo.repository.OutboxRepository
import io.github.fyrkov.outbox_demo.repository.PartitionAssignmentsRepository
import io.github.fyrkov.outbox_demo.repository.WorkerRepository
import io.github.fyrkov.outbox_demo.worker.Worker
import kotlinx.coroutines.*
import java.lang.Thread.sleep
import java.time.Duration
import java.util.concurrent.Executors
import kotlin.math.ceil

class Publisher(
    id: String,
    private val outboxRepository: OutboxRepository,
    private val partitionAssignmentsRepository: PartitionAssignmentsRepository,
    private val limit: Int,
    workerRepository: WorkerRepository,
    ttl: Duration,
    heartbeat: Duration,
) : Worker(id, workerRepository, ttl, heartbeat) {

    private val publishDispatcher = Executors.newSingleThreadExecutor().asCoroutineDispatcher()
    private val publishScope = CoroutineScope(SupervisorJob() + publishDispatcher)

    override fun startWorkLoop() {
        selfAssignPartitions()
        publishScope.launch {
            while (isActive) {
                publish()
            }
        }
    }

    private fun selfAssignPartitions() {
        val totalWorkers = workerRepository.countAll()
        val totalPartitions = partitionAssignmentsRepository.countAll()
        val optimalLoadFactor = 1.0 * totalPartitions / totalWorkers
        println("Optimal load factor: $optimalLoadFactor")

        // should de-assign?
        val assignmentsCount = partitionAssignmentsRepository.countByWorkerId(id)
        if (assignmentsCount > ceil(optimalLoadFactor) + 1) {
            println("De-assigning partitions for $id")
            partitionAssignmentsRepository.deassignRandomly(id, assignmentsCount - ceil(optimalLoadFactor).toInt())
        }
        // should assign?
        if (assignmentsCount < ceil(optimalLoadFactor)) {
            println("Assigning partitions for $id")
            partitionAssignmentsRepository.assignRandomly(id, ceil(optimalLoadFactor).toInt() - assignmentsCount + 1)
        }

        val assignments = partitionAssignmentsRepository.getByWorkerId(id)

    }

    private fun publish() {
        try {
            val records: List<OutboxRecord> = outboxRepository.selectUnpublished(limit)
            // Batch publish records
            sleep(1000)
            println("$id published ${records.size} records")
        } catch (e: Exception) {
            println("Failed to publish records: ${e.message}")
        }
    }
}