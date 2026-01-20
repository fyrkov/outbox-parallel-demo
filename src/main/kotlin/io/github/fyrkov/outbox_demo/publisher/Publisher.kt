package io.github.fyrkov.outbox_demo.publisher

import io.github.fyrkov.outbox_demo.domain.OutboxRecord
import io.github.fyrkov.outbox_demo.repository.OutboxRepository
import io.github.fyrkov.outbox_demo.repository.PublishersRepository
import jakarta.annotation.PostConstruct
import jakarta.annotation.PreDestroy
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import java.time.Duration
import java.util.*

@Component
class Publisher(
    private val outboxRepository: OutboxRepository,
    private val publishersRepository: PublishersRepository
) {

    private val id = "publisher_" + UUID.randomUUID().toString().split("-").last()
    private val TTL = Duration.ofMinutes(1) // TODO to configs

    @PostConstruct
    fun register() {
        publishersRepository.register(id, TTL).also { println("Registered $id") }
    }

    @PreDestroy
    fun deregister() {
        publishersRepository.deregister(id)
            .also { println("Deregistered $id") }
    }

    @Scheduled(fixedRateString = "\${outbox.publisher.heartbeat}")
    fun renewRegistration() {
        publishersRepository.refreshRegistration(id, TTL)
            .also { println("Renewed registration for $id") }
    }

    @Scheduled(fixedRateString = "\${outbox.publisher.publication.interval}")
    fun publish() {
        // TODO limit to configs
        val records: List<OutboxRecord> = outboxRepository.selectUnpublished(100)
        // Batch publish records
        println("Publisher $id published ${records.size} records")
    }

    // TODO move logic to PG bc if no replcias are running we should still clean up
    @Scheduled(fixedRateString = "\${outbox.publisher.cleanup}")
    fun cleanup() {
        val removedIds = publishersRepository.cleanup()
        if (removedIds.isNotEmpty()) {
            println("Cleaned up expired publishers: $removedIds")
        }
    }
}