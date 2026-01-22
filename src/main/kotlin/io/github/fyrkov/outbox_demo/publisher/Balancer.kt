package io.github.fyrkov.outbox_demo.publisher

import io.github.fyrkov.outbox_demo.repository.PartitionAssignmentsRepository
import io.github.fyrkov.outbox_demo.repository.WorkerRepository
import org.springframework.stereotype.Component

@Component
class Balancer(
    private val partitionAssignmentsRepository: PartitionAssignmentsRepository,
    private val workerRepository: WorkerRepository,
) {

    // TODO Transactional
    fun check() {
        // TODO take lock
        println("Checking partitions assignments")
        val partitionAssignments: Map<Short, String?> = partitionAssignmentsRepository.listAll()
        val publishers: List<String> = workerRepository.listAll()
        val optimalLoadFactor = partitionAssignments.keys.size / publishers.size
        println("Optimal load factor: $optimalLoadFactor")
        val publishersToCount: Map<String, Int> = publishers.associateWith { id ->
            partitionAssignments.values.count { it == id }
        }

        if (publishersToCount.all { it.value == optimalLoadFactor || it.value == optimalLoadFactor + 1 }) {
            println("No need to rebalance")
            return
        } else {
            rebalance(partitionAssignments, publishers, optimalLoadFactor, publishersToCount)
        }
    }

    private fun rebalance(
        partitionAssignments: Map<Short, String?>,
        publishers: List<String>,
        optimalLoadFactor: Int,
        publishersToCount: Map<String, Int>
    ): Unit {

    }
}
