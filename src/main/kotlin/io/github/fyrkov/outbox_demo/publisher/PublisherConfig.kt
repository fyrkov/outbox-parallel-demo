package io.github.fyrkov.outbox_demo.publisher

import io.github.fyrkov.outbox_demo.repository.OutboxRepository
import io.github.fyrkov.outbox_demo.repository.WorkerRepository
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
    private val workerRepository: WorkerRepository,
    @Value("\${outbox.publisher.instances}") private val instances: Int,
    @Value("\${outbox.publisher.publication.limit}") private val limit: Int,
    @Value($$"${outbox.publisher.ttl}") private val ttl: Duration,
    @Value($$"${outbox.publisher.heartbeat}") private val heartbeat: Duration,
    @Value($$"${outbox.publisher.publication.interval}") private val publicationInterval: Duration,
) {

    private val groupId = UUID.randomUUID().toString().takeLast(6)

    @PostConstruct
    fun publishers() {
        require(instances >= 1)
        repeat(instances) { idx ->
            val publisherId = "publisher_${groupId}_${idx + 1}"
            ctx.registerBean(
                /* beanName = */ publisherId,
                /* beanClass = */ Publisher::class.java,
                /* ...constructorArgs = */
                publisherId,
                outboxRepository,
                workerRepository,
                limit,
                ttl,
                heartbeat,
                publicationInterval
            )
        }
    }
}