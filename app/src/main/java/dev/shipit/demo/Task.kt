package dev.shipit.demo

import androidx.appfunctions.AppFunctionSerializable

/** A task in the user's list. */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class Task(
    /** The ID of the task. */
    val id: Int,
    /** The title of the task. */
    val title: String,
    /** Days from today until the task is due. 0 means today. */
    val dueInDays: Int,
    /** Whether the task is done. */
    val done: Boolean,
)

fun TaskEntity.toTask(): Task {
    return Task(
        id = id,
        title = title,
        dueInDays = dueInDays,
        done = done,
    )
}
