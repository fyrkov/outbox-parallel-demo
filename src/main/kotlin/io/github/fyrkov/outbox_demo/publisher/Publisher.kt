package io.github.fyrkov.outbox_demo.publisher

import io.github.fyrkov.outbox_demo.domain.OutboxRecord
import io.github.fyrkov.outbox_demo.repository.OutboxRepository
import io.github.fyrkov.outbox_demo.repository.WorkerRepository
import jakarta.annotation.PostConstruct
import jakarta.annotation.PreDestroy
import org.springframework.scheduling.annotation.Scheduled
import java.time.Duration

// TODO split into Worker and Publisher subclass
class Publisher(
    private val id: String,
    private val outboxRepository: OutboxRepository,
    private val workerRepository: WorkerRepository,
    private val limit: Int,
    private val ttl: Duration,
    private val heartbeat: Duration,
    private val publicationInterval: Duration,
) {

    init {
        require(ttl > heartbeat.multipliedBy(2)) { "TTL must be greater than heartbeat x 2" }
    }

    @PostConstruct
    fun register() {
        workerRepository.register(id, ttl).also { println("Registered $id") }
    }

    @PreDestroy
    fun deregister() {
        workerRepository.deregister(id)
            .also { println("Deregistered $id") }
    }

    /**
     * A fixed rate is used for the heartbeat to ensure it runs on schedule without waiting for the previous execution to finish.
     * The heartbeat interval must be smaller than TTL.
     */
    // TODO run on an isolated thread pool or coroutines scope
    @Scheduled(fixedRateString = $$"${outbox.publisher.heartbeat}")
    fun heartbeat() {
        renewRegistration()
        println("$id sent heartbeat")
    }

    @Scheduled(fixedDelayString = "\${outbox.publisher.publication.interval}")
    // TODO consider plain while loop
    fun publish() {
        val records: List<OutboxRecord> = outboxRepository.selectUnpublished(limit)
        // Batch publish records
        //println("Publisher $id published ${records.size} records")
    }

    private fun renewRegistration() {
        workerRepository.renewRegistration(id, ttl)
            .also { println("Renewed registration for $id") }
    }
}