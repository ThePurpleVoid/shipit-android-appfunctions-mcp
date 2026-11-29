# AppFunctions demo: Kotlin defaults that agents never see

A small tasks app that exposes two
[AppFunctions](https://developer.android.com/ai/appfunctions):
`addTask(title, dueInDays)` and `completeTask(id)`. AppFunctions is the
Android API the docs describe as "the mobile equivalent of tools within
the Model Context Protocol (MCP)". An app declares functions, and agents
and assistants on the device can discover and call them.

Built with `androidx.appfunctions:appfunctions:1.0.0` and
`appfunctions-compiler:1.0.0` (KSP), compileSdk and targetSdk 37. The
platform side needs Android 16 (API 36) or higher.

## What breaks

The `broken` flavor writes the function the way most Kotlin code is
written:

```kotlin
suspend fun addTask(
    title: String,
    dueInDays: Int = 1,
): Task
```

1. **The Kotlin default never runs.** The generated metadata marks
   `dueInDays` as optional, so an agent can leave it out. But the
   KSP-generated `TaskAppFunctionService` calls
   `addTask(parameters["title"] as String, parameters["dueInDays"] as Int)`
   and always passes a value. The
   [add-appfunctions guide](https://developer.android.com/ai/appfunctions/add-appfunctions)
   says: "Kotlin default parameter values don't apply. An omitted
   optional parameter arrives as `null`, `0`, `false`, or an empty list
   or array." The task should be due tomorrow. It is saved as due
   **today**, with no error anywhere.
2. **Plain exceptions tell the agent nothing.** `completeTask(42)` with
   no task 42 calls `error("Task not found")`. The guide says any
   exception that is not an `AppFunctionException` reaches the caller as
   `AppFunctionAppUnknownException`, so the agent cannot tell a bad ID
   from a crash and has no way to recover.
3. **A blank title is accepted** and saved as a task with no title.

## The fix

The `fixed` flavor:

- declares `dueInDays: Int? = null` and applies the real default
  itself with `dueInDays ?: DEFAULT_DUE_IN_DAYS`;
- describes that default in the KDoc, which the compiler copies into the
  function metadata (`isDescribedByKDoc = true`);
- throws `AppFunctionInvalidArgumentException` for a blank title and
  `AppFunctionElementNotFoundException` for an unknown ID, with messages
  an agent can act on;
- moves the work off the main thread with
  `withContext(Dispatchers.IO)`, because platform calls start on the
  main thread.

## Run it

Needs an emulator or device on Android 16 (API 36) or higher.

```bash
./gradlew assembleBrokenDebug assembleFixedDebug
adb install -r app/build/outputs/apk/broken/debug/app-broken-debug.apk
adb install -r app/build/outputs/apk/fixed/debug/app-fixed-debug.apk
```

Both flavors install side by side:
`dev.shipit.androidappfunctionsmcp.broken` and `.fixed`.

### In-app test caller

The top of the screen is a **test caller**. It looks the function up
with `AppFunctionManager.searchAppFunctions`, builds the parameters with
`AppFunctionData.Builder` and runs `AppFunctionManager.executeAppFunction`
against its own package. An app needs no permission to call functions in
its own package. It is not an AI agent, and the screen says so.

- **List functions** shows what an agent sees: each function's
  description and which parameters are required.
- **Call addTask, no dueInDays** leaves `dueInDays` out, as an agent
  would. Broken: task due TODAY. Fixed: task due tomorrow.
- **Call addTask, blank title**. Broken: saved. Fixed:
  `AppFunctionInvalidArgumentException`.
- **Call completeTask id 42**. Broken: `AppFunctionAppUnknownException`.
  Fixed: `AppFunctionElementNotFoundException` with a clear message.
- **Reset** restores the starting task list.

The "Calls the app received" list shows the exact arguments the function
body got, for example `dueInDays=0`.

If a call says "Function not indexed yet", wait a few seconds after first
launch and try again. The guide notes that indexing may not be finished
at first app startup.

### From adb

The guide's adb commands work against either flavor:

```bash
adb shell cmd app_function list-app-functions \
  --package dev.shipit.androidappfunctionsmcp.broken

adb shell "cmd app_function execute-app-function \
  --package dev.shipit.androidappfunctionsmcp.broken \
  --function 'dev.shipit.demo.BaseTaskAppFunctionService#addTask' \
  --parameters '{\"title\": \"Ship the release\"}'"
```

Keep the app open while you run the second command, and the new call
shows up in the app's call list.

## What this demo does not show

- **A real assistant calling the app.** Calling another app's functions
  needs the privileged `EXECUTE_APP_FUNCTIONS` permission, which Android
  grants only to authorized system assistants. Gemini's use of
  AppFunctions is in a developer preview for listed testers only.
- The manifest follows the guide's service declaration. The guide also
  lists an `app_metadata` property and an `app_functions_schema.xsd`
  value but does not document either file's format, so this demo leaves
  out `app_metadata`.
