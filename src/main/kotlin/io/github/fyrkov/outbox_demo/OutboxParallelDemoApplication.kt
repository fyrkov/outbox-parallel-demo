package io.github.fyrkov.outbox_demo

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication
import org.springframework.scheduling.annotation.EnableScheduling

@SpringBootApplication
@EnableScheduling
class OutboxParallelDemoApplication

fun main(args: Array<String>) {
	runApplication<OutboxParallelDemoApplication>(*args)
}
