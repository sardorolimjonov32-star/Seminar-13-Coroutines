import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield
import kotlinx.coroutines.newSingleThreadContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.isActive
import kotlinx.coroutines.coroutineScope
import kotlin.system.measureTimeMillis
import java.util.concurrent.atomic.AtomicInteger

private val fetchCounter = AtomicInteger(0)

fun main() = runBlocking {
    println("=== CoroutinesLab ===")
    task1FirstCoroutines()
    task2SuspendAndRetries()
    task3JobCancellation()
    task4AsyncLoaders()
    task5DispatcherThreads()
}

private suspend fun task1FirstCoroutines() = coroutineScope {
    println("\\n--- Task 1: launch and delay ---")
    launch {
        delay(200)
        println("A done")
    }
    launch {
        delay(100)
        println("B done")
    }
    println("Start")
}

private suspend fun fetchName(): String? {
    delay(100)
    return if (fetchCounter.incrementAndGet() <= 2) null else "Ada"
}

private suspend fun showUser(n: Int) {
    println("\\n--- Task 2: suspend function and retries (n=$n) ---")
    repeat(n) { attempt ->
        val name = fetchName()
        if (name != null) {
            println("User: $name")
            return
        } else {
            println("try ${attempt + 1} failed")
        }
    }
    println("Server is down, show cached user")
}

private suspend fun task2SuspendAndRetries() {
    fetchCounter.set(0)
    showUser(n = 3) // First two calls return null; third returns Ada.

    fetchCounter.set(0)
    showUser(n = 2) // Demonstrates the all-attempts-failed path.
}

private suspend fun task3JobCancellation() = coroutineScope {
    println("\\n--- Task 3: Job cancellation ---")
    val job: Job = launch {
        try {
            repeat(5) { index ->
                println("tick $index")
                delay(100)
            }
        } finally {
            println("cleanup")
        }
    }

    delay(250)
    job.cancelAndJoin()
    println("isCancelled=${job.isCancelled}")
}

private suspend fun loadName(): String {
    delay(100)
    return "Ada"
}

private suspend fun loadAge(): Int {
    delay(100)
    return 25
}

private suspend fun task4AsyncLoaders() = coroutineScope {
    println("\\n--- Task 4: async and await ---")

    val sequentialTime = measureTimeMillis {
        val name = loadName()
        val age = loadAge()
        println("Sequential result: $name, $age")
    }
    println("Sequential time: ${sequentialTime}ms")

    val concurrentTime = measureTimeMillis {
        val nameDeferred = async { loadName() }
        val ageDeferred = async { loadAge() }
        val name = nameDeferred.await()
        val age = ageDeferred.await()
        println("Concurrent result: $name, $age")
    }
    println("Concurrent time: ${concurrentTime}ms")

    val immediateAwaitTime = measureTimeMillis {
        val name = async { loadName() }.await()
        val age = async { loadAge() }.await()
        println("Immediate-await result: $name, $age")
    }
    println("Immediate-await time: ${immediateAwaitTime}ms")
}

@OptIn(ExperimentalCoroutinesApi::class)
private suspend fun task5DispatcherThreads() {
    println("\\n--- Task 5: dispatcher threads ---")
    println("Caller thread: ${Thread.currentThread().name}")

    launchAndPrint("Default", Dispatchers.Default)
    launchAndPrint("IO", Dispatchers.IO)
    launchAndPrint("Unconfined", Dispatchers.Unconfined)

    // The context owns a thread and must be closed when no longer needed.
    val singleThread = newSingleThreadContext("MyThread")
    try {
        launchAndPrint("SingleThread", singleThread)
    } finally {
        singleThread.close()
    }

    // No dispatcher specified: inherits the surrounding runBlocking context.
    launch {
        println("Inherited context before delay: ${Thread.currentThread().name}")
        delay(50)
        println("Inherited context after delay: ${Thread.currentThread().name}")
    }
}

private suspend fun launchAndPrint(
    label: String,
    dispatcher: kotlinx.coroutines.CoroutineDispatcher
) = coroutineScope {
    launch(dispatcher) {
        println("$label before delay: ${Thread.currentThread().name}")
        delay(50)
        println("$label after delay: ${Thread.currentThread().name}")
    }.join()
}
