package io.github.fyrkov.outbox_demo.publisher

import io.github.fyrkov.outbox_demo.repository.OutboxRepository
import io.github.fyrkov.outbox_demo.repository.WorkerRepository
import jakarta.annotation.PostConstruct
import jakarta.annotation.PreDestroy
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.support.GenericApplicationContext
import org.springframework.stereotype.Component
import java.time.Duration
import java.util.*

@Component
class PublisherManager(
    private val ctx: GenericApplicationContext,
    private val outboxRepository: OutboxRepository,
    private val workerRepository: WorkerRepository,
    @Value($$"${outbox.publisher.instances}") private val instances: Int,
    @Value($$"${outbox.publisher.publication.limit}") private val limit: Int,
    @Value($$"${outbox.publisher.ttl}") private val ttl: Duration,
    @Value($$"${outbox.publisher.heartbeat}") private val heartbeat: Duration,
    @Value($$"${outbox.publisher.publication.interval}") private val publicationInterval: Duration,
) {

    private val groupId = UUID.randomUUID().toString().takeLast(6)
    private lateinit var publishers: List<Publisher>

    @PostConstruct
    fun startPublishers() {
        require(instances >= 1)
        publishers = (1..instances).map { i ->
            Publisher(
                id = "publisher_${groupId}_$i",
                outboxRepository = outboxRepository,
                workerRepository = workerRepository,
                limit = limit,
                ttl = ttl,
                heartbeat = heartbeat,
                publicationInterval = publicationInterval
            )
        }
        publishers.forEach { it.start() }
    }

    // TODO perhaps need to implement SmartLifecycle to make sure destruction is done properly
    @PreDestroy
    fun stop() {
        publishers.forEach { it.stop() }
    }
}