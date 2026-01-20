package io.github.fyrkov.outbox_demo.publisher

import io.github.fyrkov.outbox_demo.repository.OutboxRepository
import io.github.fyrkov.outbox_demo.repository.PublishersRepository
import jakarta.annotation.PostConstruct
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Configuration
import org.springframework.context.support.GenericApplicationContext
import java.time.Duration
import java.util.*

@Configuration
class PublisherConfig(
    private val ctx: GenericApplicationContext,
    private val outboxRepository: OutboxRepository,
    private val publishersRepository: PublishersRepository,
    @Value("\${outbox.publisher.instances}") private val instances: Int,
    @Value("\${outbox.publisher.publication.limit}") private val limit: Int,
    @Value("\${outbox.publisher.ttl}") private val ttl: Duration,
) {

    private val groupId = UUID.randomUUID().toString().takeLast(6)

    @PostConstruct
    fun publishers() {
        require(instances >= 1)
        (1..instances).forEach { i ->
            val id = """publisher_${groupId}_$i"""
            ctx.registerBean(id, Publisher::class.java, id, outboxRepository, publishersRepository, limit, ttl)
        }
    }
}