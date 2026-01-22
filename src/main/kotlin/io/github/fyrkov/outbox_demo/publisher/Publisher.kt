package io.github.fyrkov.outbox_demo.publisher

import io.github.fyrkov.outbox_demo.repository.OutboxRepository
import io.github.fyrkov.outbox_demo.repository.PartitionAssignmentsRepository
import io.github.fyrkov.outbox_demo.repository.WorkerRepository
import io.github.fyrkov.outbox_demo.worker.Worker
import kotlinx.coroutines.*
import java.lang.Thread.sleep
import java.time.Duration
import java.util.concurrent.Executors
import kotlin.math.floor
import kotlin.math.min
import kotlin.random.Random

class Publisher(
    id: String,
    private val outboxRepository: OutboxRepository,
    private val partitionAssignmentsRepository: PartitionAssignmentsRepository,
    private val limit: Int,
    private val rebalance: Duration,
    workerRepository: WorkerRepository,
    ttl: Duration,
    heartbeat: Duration,
) : Worker(id, workerRepository, ttl, heartbeat) {

    private val publishDispatcher = Executors.newSingleThreadExecutor().asCoroutineDispatcher()
    private val publishScope = CoroutineScope(SupervisorJob() + publishDispatcher)
    private val rebalanceDispatcher = Executors.newSingleThreadExecutor().asCoroutineDispatcher()
    private val rebalanceScope = CoroutineScope(SupervisorJob() + rebalanceDispatcher)
    private val totalPartitions = lazy { partitionAssignmentsRepository.countAll() }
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

        val optimalLoadFactor = 1.0 * totalPartitions.value / totalWorkers
        //println("Optimal load factor: $optimalLoadFactor")

        val assignmentsCount = partitionAssignmentsRepository.countByWorkerId(id)
        if (assignmentsCount > floor(optimalLoadFactor).toInt() + 1) {
            // should de-assign?
            val excessAssignments = assignmentsCount - floor(optimalLoadFactor).toInt()
            println("$id has $assignmentsCount assigned partitions and should release $excessAssignments")
            partitionAssignmentsRepository.deassignRandomly(id, excessAssignments)
        } else if (assignmentsCount < floor(optimalLoadFactor).toInt()) {
            val missingAssignments = min(floor(optimalLoadFactor).toInt() - assignmentsCount, totalPartitions.value)
            println("$id has $assignmentsCount assigned partitions and should take $missingAssignments")
            partitionAssignmentsRepository.assignRandomly(id, missingAssignments)
        } else if (assignmentsCount == floor(optimalLoadFactor).toInt()) {
            println("$id has $assignmentsCount assigned partitions and can take 1 more")
        } else {
            println("$id is balanced with $assignmentsCount partitions")
            return
        }

        partitionAssignmentsRepository.getByWorkerId(id)
            .let {
                println("$id partitions assignment changed ${partitionsAssigned.size} -> ${it.size}")
                partitionsAssigned = it
            }
    }

    private fun scheduleRebalance() {
        rebalanceScope.launch {
            while (isActive) {
                rebalance()
                val baseMs = rebalance.toMillis()
                val jitterMs = (baseMs * 0.1).toLong()
                delay(baseMs + Random.nextLong(-jitterMs, jitterMs + 1))
            }
        }
    }

    private fun publish() {
        try {
            //val records: List<OutboxRecord> = outboxRepository.selectUnpublished(limit)
            // Batch publish records
            sleep(1000)
            //println("$id published ${records.size} records")
        } catch (e: Exception) {
            println("Failed to publish records: ${e.message}")
        }
    }
}