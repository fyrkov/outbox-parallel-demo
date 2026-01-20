package io.github.fyrkov.outbox_demo.publisher

import io.github.fyrkov.outbox_demo.domain.OutboxRecord
import io.github.fyrkov.outbox_demo.repository.OutboxRepository
import io.github.fyrkov.outbox_demo.repository.PublishersRepository
import jakarta.annotation.PostConstruct
import jakarta.annotation.PreDestroy
import java.time.Duration

class Publisher(
    private val id: String,
    private val outboxRepository: OutboxRepository,
    private val publishersRepository: PublishersRepository,
    private val limit: Int,
    private val ttl: Duration,
) {

    @PostConstruct
    fun register() {
        publishersRepository.register(id, ttl).also { println("Registered $id") }
    }

    // TODO what guarantees?
    @PreDestroy
    fun deregister() {
        publishersRepository.deregister(id)
            .also { println("Deregistered $id") }
    }

    fun renewRegistration() {
        publishersRepository.refreshRegistration(id, ttl)
            .also { println("Renewed registration for $id") }
    }

    fun publish() {
        val records: List<OutboxRecord> = outboxRepository.selectUnpublished(limit)
        // Batch publish records
        println("Publisher $id published ${records.size} records")
    }

    // TODO move logic to PG bc if no replcias are running we should still clean up
    // @Scheduled(fixedRateString = "\${outbox.publisher.cleanup}")
    fun cleanup() {
        val removedIds = publishersRepository.cleanup()
        if (removedIds.isNotEmpty()) {
            println("Cleaned up expired publishers: $removedIds")
        }
    }
}