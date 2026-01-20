package io.github.fyrkov.outbox_demo.publisher

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component

@Component
class PublisherScheduler(
    private val publishers: List<Publisher>,
) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Scheduled(fixedRateString = "\${outbox.publisher.publication.interval}")
    fun publish() = publishers.forEach { p ->
        scope.launch { p.publish() }
    }

    @Scheduled(fixedRateString = "\${outbox.publisher.heartbeat}")
    fun heartbeat() = publishers.forEach { p ->
        scope.launch { p.renewRegistration() }
    }
}