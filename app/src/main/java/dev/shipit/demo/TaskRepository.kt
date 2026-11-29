package dev.shipit.demo

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class TaskEntity(
    val id: Int,
    val title: String,
    val dueInDays: Int,
    val done: Boolean,
)

data class CallRecord(
    val call: String,
    val outcome: String,
    val failed: Boolean,
)

/**
 * In-memory store shared by the UI and the AppFunction service.
 * Both run in the app process, so the screen updates as soon as
 * a caller runs a function.
 */
object TaskRepository {

    private val _tasks = MutableStateFlow(
        listOf(
            TaskEntity(
                id = 1,
                title = "Bump targetSdk to 37",
                dueInDays = 2,
                done = false,
            ),
        ),
    )
    val tasks: StateFlow<List<TaskEntity>> = _tasks.asStateFlow()

    private val _calls = MutableStateFlow(emptyList<CallRecord>())
    val calls: StateFlow<List<CallRecord>> = _calls.asStateFlow()

    fun add(title: String, dueInDays: Int): TaskEntity {
        val nextId = (_tasks.value.maxOfOrNull { it.id } ?: 0) + 1
        val task = TaskEntity(
            id = nextId,
            title = title,
            dueInDays = dueInDays,
            done = false,
        )
        _tasks.update { it + task }
        return task
    }

    fun complete(id: Int): TaskEntity? {
        val task = _tasks.value.firstOrNull { it.id == id }
        if (task == null) {
            return null
        }
        val done = task.copy(done = true)
        _tasks.update { list ->
            list.map { if (it.id == id) done else it }
        }
        return done
    }

    fun record(call: String, outcome: String, failed: Boolean) {
        val entry = CallRecord(call, outcome, failed)
        _calls.update { listOf(entry) + it }
    }

    fun reset() {
        val seed = _tasks.value.take(1)
        _tasks.value = seed.map { it.copy(done = false) }
        _calls.value = emptyList()
    }
}
