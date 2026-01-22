package io.github.fyrkov.outbox_demo.worker

import io.github.fyrkov.outbox_demo.repository.WorkerRepository
import kotlinx.coroutines.*
import java.time.Duration
import java.util.concurrent.Executors

/**
 * Represents an abstract worker responsible for performing periodic tasks with a heartbeat mechanism
 * for monitoring its status and maintaining registration in a repository.
 *
 * This class can be extended to implement specific work logic by overriding the `startWorkLoop` method.
 *
 * @param id A unique identifier for the worker.
 * @param workerRepository The repository used to register and deregister the worker.
 * @param ttl The time-to-live duration for the worker's registration
 * @param heartbeat The interval at which the worker sends heartbeat signals.
 */
open class Worker(
    protected val id: String,
    protected val workerRepository: WorkerRepository,
    private val ttl: Duration,
    private val heartbeat: Duration,
) {

    private val heartbeatDispatcher = Executors.newSingleThreadExecutor().asCoroutineDispatcher()
    private val heartbeatScope = CoroutineScope(SupervisorJob() + heartbeatDispatcher)

    init {
        require(ttl > heartbeat.multipliedBy(2)) { "TTL must be greater than heartbeat x 2" }
    }

    fun start() {
        println("Starting worker $id")
        workerRepository.upsert(id, ttl) // Making the first call synchronously
        startHeartbeatLoop()
        startWorkLoop()
    }

    fun stop() {
        println("Stopping worker $id")
        heartbeatScope.cancel()
        workerRepository.delete(id).also { println("Deregistered $id") }
    }

    private fun startHeartbeatLoop() {
        heartbeatScope.launch {
            while (isActive) {
                sentHeartbeat()
                delay(heartbeat.toMillis())
            }
        }
    }

    open fun startWorkLoop() {
        // NO-OP
    }

    private fun sentHeartbeat() {
        try {
            workerRepository.upsert(id, ttl)
            //println("$id sent heartbeat")
        } catch (e: Exception) {
            println("Heartbeat failed for $id: ${e.message}")
        }
    }
}