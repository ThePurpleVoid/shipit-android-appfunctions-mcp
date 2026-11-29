package dev.shipit.demo

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

private val Good = Color(0xFF81C784)
private val Bad = Color(0xFFE57373)
private val Panel = Color(0xFF1E1E24)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                Surface(Modifier.fillMaxSize()) {
                    TasksScreen()
                }
            }
        }
    }
}

@Composable
private fun TasksScreen() {
    val tasks by TaskRepository.tasks.collectAsState()
    val calls by TaskRepository.calls.collectAsState()
    var response by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val supported = Build.VERSION.SDK_INT >= 36

    fun run(block: suspend (TestCaller) -> String) {
        if (!supported) {
            response = "Needs Android 16 (API 36) or higher."
            return
        }
        scope.launch {
            response = "Calling…"
            response = try {
                block(TestCaller(context))
            } catch (e: Exception) {
                "Caller error: ${e::class.java.simpleName}\n${e.message}"
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Header()
        Text(
            "Test caller: runs this app's own AppFunctions " +
                "through AppFunctionManager. Not an AI agent.",
            fontSize = 16.sp,
            color = Color.LightGray,
        )
        CallButton("Call addTask, no dueInDays") {
            run { caller ->
                caller.call(ADD_TASK_ID) {
                    setString("title", "Rotate upload key")
                }
            }
        }
        CallButton("Call addTask, blank title") {
            run { caller ->
                caller.call(ADD_TASK_ID) {
                    setString("title", "")
                }
            }
        }
        CallButton("Call completeTask id 42") {
            run { caller ->
                caller.call(COMPLETE_TASK_ID) {
                    setInt("id", 42)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = { run { it.listFunctions() } }) {
                Text("List functions", fontSize = 18.sp)
            }
            OutlinedButton(
                onClick = {
                    TaskRepository.reset()
                    response = ""
                },
            ) {
                Text("Reset", fontSize = 18.sp)
            }
        }
        if (response.isNotEmpty()) {
            ResponsePanel(response)
        }
        SectionTitle("Tasks")
        tasks.forEach { TaskRow(it) }
        if (calls.isNotEmpty()) {
            SectionTitle("Calls the app received")
            calls.forEach { CallRow(it) }
        }
    }
}

@Composable
private fun Header() {
    val color = if (Variant.LABEL == "fixed") Good else Bad
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Tasks", fontSize = 32.sp, fontWeight = FontWeight.Bold)
        Text(
            Variant.LABEL.uppercase(),
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = Color.Black,
            modifier = Modifier
                .background(color, RoundedCornerShape(8.dp))
                .padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun CallButton(label: String, onClick: () -> Unit) {
    Button(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Text(label, fontSize = 20.sp)
    }
}

@Composable
private fun ResponsePanel(text: String) {
    val color = if (text.startsWith("Error")) Bad else Good
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Panel, RoundedCornerShape(12.dp))
            .padding(16.dp),
    ) {
        Text("Response", fontSize = 16.sp, color = Color.LightGray)
        Text(
            text,
            fontSize = 19.sp,
            fontFamily = FontFamily.Monospace,
            color = color,
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        fontSize = 22.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 8.dp),
    )
}

@Composable
private fun TaskRow(task: TaskEntity) {
    val due = when {
        task.done -> "done"
        task.dueInDays == 0 -> "due TODAY"
        task.dueInDays == 1 -> "due tomorrow"
        else -> "due in ${task.dueInDays} days"
    }
    val title = task.title.ifEmpty { "(blank title)" }
    Text("#${task.id}  $title  ·  $due", fontSize = 20.sp)
}

@Composable
private fun CallRow(record: CallRecord) {
    Column {
        Text(
            record.call,
            fontSize = 16.sp,
            fontFamily = FontFamily.Monospace,
        )
        Text(
            "→ ${record.outcome}",
            fontSize = 16.sp,
            color = if (record.failed) Bad else Good,
        )
    }
}
