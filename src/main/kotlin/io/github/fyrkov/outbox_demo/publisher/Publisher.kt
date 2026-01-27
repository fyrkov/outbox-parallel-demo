package io.github.fyrkov.outbox_demo.publisher

import io.github.fyrkov.outbox_demo.repository.OutboxRepository
import io.github.fyrkov.outbox_demo.repository.WorkerRepository
import io.github.fyrkov.outbox_demo.worker.Worker
import kotlinx.coroutines.*
import org.slf4j.LoggerFactory
import java.lang.Thread.sleep
import java.time.Duration
import java.util.concurrent.Executors

/**
 * Represents a specialized worker responsible for publishing records from an outbox table
 * through a periodic work loop. The publisher fetches unpublished records in batches,
 * marks them as published, and processes them.
 *
 * @param id A unique identifier for the publisher.
 * @param limit The maximum number of records to fetch and publish in a single batch.
 * @param ttl The time-to-live duration for the worker's registration.
 * @param heartbeat The interval at which the publisher sends heartbeat signals.
 */
class Publisher(
    id: String,
    private val outboxRepository: OutboxRepository,
    private val limit: Int,
    workerRepository: WorkerRepository,
    ttl: Duration,
    heartbeat: Duration,
) : Worker(id, workerRepository, ttl, heartbeat) {

    private val log = LoggerFactory.getLogger(javaClass)

    private val publishDispatcher = Executors.newSingleThreadExecutor().asCoroutineDispatcher()
    private val publishScope = CoroutineScope(SupervisorJob() + publishDispatcher)

    override fun startWorkLoop() {
        publishScope.launch {
            while (isActive) {
                publish()
            }
        }
    }

    private fun publish() {
        try {
            outboxRepository.selectUnpublished(id, limit) { records ->
                // Batch publish records
                records.forEach {
                    sleep(1000)
                    log.info("$id published record ${it.id} ")
                }
            }
        } catch (e: Exception) {
            log.info("Failed to publish records: ${e.message}")
        }
    }
}