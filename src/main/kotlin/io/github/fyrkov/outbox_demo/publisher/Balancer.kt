package io.github.fyrkov.outbox_demo.publisher

import io.github.fyrkov.outbox_demo.repository.PartitionAssignmentsRepository
import io.github.fyrkov.outbox_demo.repository.PublishersRepository
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component

@Component
class Balancer(
    private val partitionAssignmentsRepository: PartitionAssignmentsRepository,
    private val publishersRepository: PublishersRepository,
) {

    @Scheduled(fixedRateString = "\${outbox.balancing.checkInterval:5s}")
    fun check() {
        println("Checking partitions assignments")
        val partitionAssignments: Map<Short, String?> = partitionAssignmentsRepository.listAll()
        val publishers: List<String> = publishersRepository.listAll().sorted()
        val publishersToCount: Map<String, Int> = publishers.associateWith { id ->
            partitionAssignments.values.count { it == id }
        }
        println("Publishers to count: $publishersToCount")
    }
}
