package io.github.fyrkov.outbox_demo.publisher

import io.github.fyrkov.outbox_demo.domain.OutboxRecord
import io.github.fyrkov.outbox_demo.repository.OutboxRepository
import io.github.fyrkov.outbox_demo.repository.WorkerRepository
import kotlinx.coroutines.*
import org.springframework.scheduling.annotation.Scheduled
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
        heartbeat()
    }

    fun stop() {
        workerRepository.deregister(id)
            .also { println("Deregistered $id") }
    }

    private fun heartbeat() {
        heartbeatScope.launch {
            while (true) {
                try {
                    workerRepository.upsert(id, ttl)
                    println("$id sent heartbeat")
                } catch (e: Exception) {
                    println("Heartbeat failed for $id: ${e.message}")
                }
                delay(heartbeat.toMillis())
            }
        }
    }

    @Scheduled(fixedDelayString = "\${outbox.publisher.publication.interval}")
    // TODO consider plain while loop
    fun publish() {
        val records: List<OutboxRecord> = outboxRepository.selectUnpublished(limit)
        // Batch publish records
        //println("Publisher $id published ${records.size} records")
    }
}