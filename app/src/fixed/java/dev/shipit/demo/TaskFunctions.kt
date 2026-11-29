package dev.shipit.demo

import androidx.annotation.RequiresApi
import androidx.appfunctions.AppFunctionDeclaration
import androidx.appfunctions.AppFunctionElementNotFoundException
import androidx.appfunctions.AppFunctionInvalidArgumentException
import androidx.appfunctions.AppFunctionService
import androidx.appfunctions.AppFunctionServiceEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val DEFAULT_DUE_IN_DAYS = 1

@RequiresApi(36)
@AppFunctionServiceEntryPoint(
    serviceName = "TaskAppFunctionService",
    appFunctionXmlFileName = "task_app_function_service",
)
abstract class BaseTaskAppFunctionService : AppFunctionService() {

    /**
     * Adds a task to the user's list.
     *
     * @param title The title of the task. Must not be blank.
     * @param dueInDays Days from today until the task is due.
     *   Omit it to make the task due tomorrow. 0 means today.
     * @return The created task.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun addTask(
        title: String,
        dueInDays: Int? = null,
    ): Task = withContext(Dispatchers.IO) {
        val call = "addTask(title=\"$title\", dueInDays=$dueInDays)"
        checkTitle(call, title)
        val days = dueInDays ?: DEFAULT_DUE_IN_DAYS
        val task = TaskRepository.add(title, days)
        TaskRepository.record(call, "Saved task ${task.id}", false)
        task.toTask()
    }

    /**
     * Marks a task as done.
     *
     * @param id The ID of the task to complete.
     * @return The completed task.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun completeTask(
        id: Int,
    ): Task = withContext(Dispatchers.IO) {
        val call = "completeTask(id=$id)"
        val task = TaskRepository.complete(id)
        if (task == null) {
            TaskRepository.record(call, "Not found: told caller", true)
            throw AppFunctionElementNotFoundException(
                "No task with ID $id. Ask the user which task.",
            )
        }
        TaskRepository.record(call, "Done", false)
        task.toTask()
    }

    private fun checkTitle(call: String, title: String) {
        if (title.isBlank()) {
            TaskRepository.record(call, "Rejected: blank title", true)
            throw AppFunctionInvalidArgumentException(
                "A task needs a non-blank title.",
            )
        }
    }
}
