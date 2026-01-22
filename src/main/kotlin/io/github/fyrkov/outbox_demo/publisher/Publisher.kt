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
import kotlin.math.floor
import kotlin.math.min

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
    private val rebalanceDispatcher = Executors.newSingleThreadExecutor().asCoroutineDispatcher()
    private val rebalanceScope = CoroutineScope(SupervisorJob() + rebalanceDispatcher)
    private var partitionsAssigned = emptyList<Short>()

    override fun startWorkLoop() {
        rebalance()
        scheduleRebalance()
        publishScope.launch {
            while (isActive) {
                publish()
            }
        }
    }

    private fun rebalance() {
        val totalWorkers = workerRepository.countAll()
        val totalPartitions = partitionAssignmentsRepository.countAll()
        val optimalLoadFactor = 1.0 * totalPartitions / totalWorkers
        println("Optimal load factor: $optimalLoadFactor")

        val assignmentsCount = partitionAssignmentsRepository.countByWorkerId(id)
        if (assignmentsCount > ceil(optimalLoadFactor) + 1) {
            // should de-assign?
            val excessAssignments = assignmentsCount - floor(optimalLoadFactor).toInt()
            println("$id has too many partitions. De-assigning $excessAssignments partitions")
            partitionAssignmentsRepository.deassignRandomly(id, excessAssignments)
                .also { println("$id de-assigned $it partitions") }
        } else if (assignmentsCount < ceil(optimalLoadFactor)) {
            val missingAssignments = min(floor(optimalLoadFactor).toInt() - assignmentsCount + 1, totalPartitions)
            println("$id has too few partitions. Assigning $missingAssignments more partitions")
            partitionAssignmentsRepository.assignRandomly(id, missingAssignments)
                .also { println("$id assigned $it partitions") }
        } else {
            println("$id is balanced")
        }

        val partitionsAssigned = partitionAssignmentsRepository.getByWorkerId(id)
        println("$id has ${partitionsAssigned.size} partitions assigned: $partitionsAssigned")
    }

    private fun scheduleRebalance() {
        rebalanceScope.launch {
            while (isActive) {
                rebalance()
                delay(5000)
            }
        }
    }

    private fun publish() {
        try {
            val records: List<OutboxRecord> = outboxRepository.selectUnpublished(limit)
            // Batch publish records
            sleep(1000)
            //println("$id published ${records.size} records")
        } catch (e: Exception) {
            println("Failed to publish records: ${e.message}")
        }
    }
}