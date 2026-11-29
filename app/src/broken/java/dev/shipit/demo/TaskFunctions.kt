package dev.shipit.demo

import androidx.annotation.RequiresApi
import androidx.appfunctions.AppFunctionDeclaration
import androidx.appfunctions.AppFunctionService
import androidx.appfunctions.AppFunctionServiceEntryPoint

@RequiresApi(36)
@AppFunctionServiceEntryPoint(
    serviceName = "TaskAppFunctionService",
    appFunctionXmlFileName = "task_app_function_service",
)
abstract class BaseTaskAppFunctionService : AppFunctionService() {

    /**
     * Adds a task to the user's list.
     *
     * @param title The title of the task.
     * @param dueInDays Days from today until the task is due.
     * @return The created task.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun addTask(
        title: String,
        dueInDays: Int = 1,
    ): Task {
        val call = "addTask(title=\"$title\", dueInDays=$dueInDays)"
        val task = TaskRepository.add(title, dueInDays)
        TaskRepository.record(call, "Saved task ${task.id}", false)
        return task.toTask()
    }

    /**
     * Marks a task as done.
     *
     * @param id The ID of the task to complete.
     * @return The completed task.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun completeTask(id: Int): Task {
        val call = "completeTask(id=$id)"
        val task = TaskRepository.complete(id)
        if (task == null) {
            TaskRepository.record(call, "IllegalStateException", true)
            error("Task not found")
        }
        TaskRepository.record(call, "Done", false)
        return task.toTask()
    }
}
