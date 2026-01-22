package io.github.fyrkov.outbox_demo.publisher

import io.github.fyrkov.outbox_demo.domain.OutboxRecord
import io.github.fyrkov.outbox_demo.repository.OutboxRepository
import io.github.fyrkov.outbox_demo.repository.WorkerRepository
import io.github.fyrkov.outbox_demo.worker.Worker
import kotlinx.coroutines.*
import java.lang.Thread.sleep
import java.time.Duration
import java.util.concurrent.Executors

class Publisher(
    id: String,
    private val outboxRepository: OutboxRepository,
    private val limit: Int,
    workerRepository: WorkerRepository,
    ttl: Duration,
    heartbeat: Duration,
) : Worker(id, workerRepository, ttl, heartbeat) {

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
            val records: List<OutboxRecord> = outboxRepository.selectUnpublished(id, limit)
            // Batch publish records
            sleep(1000)
            records.forEach { it
                println("$id published record ${it.id} ")
            }
        } catch (e: Exception) {
            println("Failed to publish records: ${e.message}")
        }
    }
}