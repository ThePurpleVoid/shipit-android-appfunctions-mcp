package dev.shipit.demo

import android.content.Context
import androidx.annotation.RequiresApi
import androidx.appfunctions.AppFunctionData
import androidx.appfunctions.AppFunctionManager
import androidx.appfunctions.AppFunctionSearchSpec
import androidx.appfunctions.ExecuteAppFunctionRequest
import androidx.appfunctions.ExecuteAppFunctionResponse
import androidx.appfunctions.ExecuteAppFunctionResponse.Success
import androidx.appfunctions.metadata.AppFunctionMetadata

const val ADD_TASK_ID =
    "dev.shipit.demo.BaseTaskAppFunctionService#addTask"
const val COMPLETE_TASK_ID =
    "dev.shipit.demo.BaseTaskAppFunctionService#completeTask"

/**
 * Calls this app's own AppFunctions through the platform
 * AppFunctionManager. An app needs no permission to call functions
 * in its own package. Agents use the same execute API with the
 * EXECUTE_APP_FUNCTIONS permission.
 */
@RequiresApi(36)
class TestCaller(private val context: Context) {

    private val manager = AppFunctionManager.getInstance(context)

    suspend fun listFunctions(): String {
        if (manager == null) {
            return "AppFunctions not supported on this device."
        }
        val functions = search()
        if (functions.isEmpty()) {
            return "No functions indexed yet. Try again."
        }
        return functions.joinToString("\n\n") { describe(it) }
    }

    suspend fun call(
        functionId: String,
        fill: AppFunctionData.Builder.() -> Unit,
    ): String {
        if (manager == null) {
            return "AppFunctions not supported on this device."
        }
        val metadata = search().firstOrNull { it.id == functionId }
        if (metadata == null) {
            return "Function not indexed yet. Try again."
        }
        val parameters = AppFunctionData
            .Builder(metadata.parameters, metadata.components)
            .apply(fill)
            .build()
        val request = ExecuteAppFunctionRequest(
            targetPackageName = context.packageName,
            functionIdentifier = functionId,
            functionParameters = parameters,
        )
        val response = manager.executeAppFunction(request)
        return format(response)
    }

    private suspend fun search(): List<AppFunctionMetadata> {
        val spec = AppFunctionSearchSpec(
            packageNames = setOf(context.packageName),
        )
        return manager?.searchAppFunctions(spec).orEmpty()
    }

    private fun describe(metadata: AppFunctionMetadata): String {
        val name = metadata.id.substringAfter('#')
        val params = metadata.parameters.joinToString("\n") {
            "  ${it.name}: ${requiredLabel(it.isRequired)}"
        }
        return "$name\n  \"${metadata.description}\"\n$params"
    }

    private fun requiredLabel(isRequired: Boolean): String {
        if (isRequired) {
            return "required"
        } else {
            return "optional"
        }
    }

    private fun format(response: ExecuteAppFunctionResponse): String {
        return when (response) {
            is Success -> {
                val task = response.returnValue.getAppFunctionData(
                    Success.PROPERTY_RETURN_VALUE,
                )
                "Success\n" + formatTask(task)
            }

            is ExecuteAppFunctionResponse.Error -> {
                val error = response.error
                val type = error::class.java.simpleName
                "Error: $type\n\"${error.message}\""
            }
        }
    }

    private fun formatTask(task: AppFunctionData?): String {
        if (task == null) {
            return "(no return value)"
        }
        val id = task.getInt("id")
        val title = task.getString("title")
        val due = task.getInt("dueInDays")
        return "Task $id \"$title\", dueInDays=$due"
    }
}
