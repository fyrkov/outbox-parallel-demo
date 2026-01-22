package io.github.fyrkov.outbox_demo.publisher

import io.github.fyrkov.outbox_demo.domain.OutboxRecord
import io.github.fyrkov.outbox_demo.repository.OutboxRepository
import io.github.fyrkov.outbox_demo.repository.WorkerRepository
import kotlinx.coroutines.*
import java.time.Duration
import java.util.concurrent.Executors

class Publisher(
    private val id: String,
    private val outboxRepository: OutboxRepository,
    private val workerRepository: WorkerRepository,
    private val limit: Int,
    private val ttl: Duration,
    private val heartbeat: Duration,
    private val publicationInterval: Duration,
) {

    private val publishDispatcher = Executors.newFixedThreadPool(8).asCoroutineDispatcher()
    private val heartbeatDispatcher = Executors.newSingleThreadExecutor().asCoroutineDispatcher()

    private val publishScope = CoroutineScope(SupervisorJob() + publishDispatcher)
    private val heartbeatScope = CoroutineScope(SupervisorJob() + heartbeatDispatcher)

    init {
        require(ttl > heartbeat.multipliedBy(2)) { "TTL must be greater than heartbeat x 2" }
    }

    fun start() {
        println("Starting publisher $id")
        workerRepository.upsert(id, ttl) // Making the first call synchronously
        startHeartbeatLoop()
        startPublicationLoop()
    }

    fun stop() {
        println("Stopping publisher $id")
        heartbeatScope.cancel()
        publishScope.cancel()
        workerRepository.delete(id).also { println("Deregistered $id") }
    }

    private fun startHeartbeatLoop() {
        heartbeatScope.launch {
            while (isActive) {
                sentHeartbeat()
                delay(heartbeat.toMillis())
            }
        }
    }

    private fun startPublicationLoop() {
        publishScope.launch {
            while (isActive) {
                publish()
                delay(publicationInterval.toMillis())
            }
        }
    }

    private fun sentHeartbeat() {
        try {
            workerRepository.upsert(id, ttl)
            println("$id sent heartbeat")
        } catch (e: Exception) {
            println("Heartbeat failed for $id: ${e.message}")
        }
    }

    private fun publish() {
        try {
            val records: List<OutboxRecord> = outboxRepository.selectUnpublished(limit)
            println("Publisher $id published ${records.size} records")
            // Batch publish records
        } catch (e: Exception) {
            println("Failed to publish records: ${e.message}")
        }
    }
}