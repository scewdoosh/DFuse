<p align="center">
  <img src="docs/images/dfuse-logo.png" width="120" alt="DFuse logo" />
</p>

# DFuse

**DFuse** is a local-first, offline-capable Android task manager built around one core principle: **everything is a task**.

Instead of a traditional indented to-do list, DFuse represents your tasks and unlimited nested subtasks as connected nodes on an infinite, Excalidraw-inspired visual workflow canvas.

---

## Screenshots

| Empty Canvas | Create Child Task | Recurring Reminders | Connected Hierarchy | Alarm Mode |
| :---: | :---: | :---: | :---: | :---: |
| <img src="docs/images/screen-1.jpeg" width="180" alt="Empty workflow canvas" /> | <img src="docs/images/screen-2.jpeg" width="180" alt="New child task dialog" /> | <img src="docs/images/screen-3.jpeg" width="180" alt="Reminder configuration dialog" /> | <img src="docs/images/screen-4.jpeg" width="180" alt="Connected task nodes on canvas" /> | <img src="docs/images/screen-5.jpeg" width="180" alt="Alarm reminder configuration" /> |

---

## Key Features

- **Infinite Visual Workflow Canvas**: Pan and pinch-to-zoom across a dot-grid canvas with draggable monochrome task nodes and directed parent-child arrows.
- **Unlimited Nesting**: Create root tasks, child tasks, and arbitrarily deep subtasks—every node uses the same `Task` model.
- **Branch Collapse & Expand**: Fold or unfold any branch directly from the node (`[- N]` / `[+ N]`) or from the bottom inspector (`COLLAPSE` / `EXPAND`).
- **Independent Completion**: Completing a task marks only that node as `DONE` without automatically completing its parent or children.
- **Safe Deletion**: Deleting a task always prompts for confirmation and warns how many nested descendants will also be deleted.
- **100% Local-First (Offline)**: Stored in SQLite via Room (`dfuse.db`). No account, no internet connection, and no background sync required. Node positions, hierarchy, and reminders persist across restarts.
- **Reminders & Full-Screen Alarms**: Per-task one-time (`ONCE`), `DAILY`, or `WEEKLY` alerts with a **`NOTIFICATION` / `ALARM`** toggle. Alarms use exact `setAlarmClock` scheduling, support System, built-in, or custom audio files, and ring with a slide-to-dismiss screen.

---

## How to Use DFuse

### 1. Create a Root Task
- On an empty canvas, tap **`+ CREATE ROOT TASK`**, or tap **`+ ROOT`** in the top-right bar at any time.
- Enter a description and tap **`CREATE`**.

### 2. Navigate the Canvas
- **Pan**: Drag on empty canvas space to move around.
- **Zoom**: Pinch with two fingers (`35%` to `250%`).
- **Reset View**: Tap the zoom percentage badge (e.g., `50%` or `100%`) in the top bar to snap back to `100%` at the origin.
- **Reposition Nodes**: Touch and drag any task node to place it anywhere on the canvas—its coordinates are saved automatically.

### 3. Select a Node & Manage Subtasks
Tap any task node to highlight it and open the bottom **Task Inspector**:
- **`DONE` / `REOPEN`**: Toggle completion status for that task alone.
- **`+ CHILD`**: Create a new nested task connected to the selected node.
- **`EDIT`**: Rename the task description.
- **`REMIND`**: Configure or clear a recurring notification for this task.
- **`COLLAPSE` / `EXPAND`**: Hide or show the node's descendant subtree (also available directly via the `[- N]` / `[+ N]` badge on the node).
- **`DELETE`**: Opens a confirmation dialog (listing nested descendant count if applicable) before permanently deleting the subtree.

Tap empty canvas space or **`×`** on the inspector to deselect.

### 4. Set Reminders & Alarms
1. Select a node and tap **`REMIND`**.
2. Keep **`ENABLED`** switched on (or toggle it off anytime to pause the reminder).
3. Choose the alert mode:
   - **`NOTIFICATION`**: Standard notification alert.
   - **`ALARM`**: Exact-time looping alarm with a full-screen **`SLIDE TO DISMISS >>>`** interface (and notification **`DISMISS`** action).
4. Choose your time format (**`CLOCK: 24H`** or **`CLOCK: 12H`** with `AM`/`PM`).
5. Set the time using either:
   - **Swipe Wheel (default)**: Swipe up/down on the hour and minute columns.
   - **Direct Typing**: Tap **`MODE: TYPE`** to type digits with a cursor, or **`MODE: WHEEL`** to switch back.
6. Choose **`ONCE`** (fires once and auto-disables), **`DAILY`**, or **`WEEKLY`** (select one or more weekdays).
7. If **`ALARM`** is selected, pick an **`ALARM SOUND`**:
   - **`SYSTEM`** (device default alarm tone)
   - Built-in tones: **`DIGITAL CLOCK`**, **`STUDIO ALERT`**, **`EAS ALERT`**
   - **`CUSTOM FILE...`** to pick any audio file from your device
   - Tapping any sound plays a looping preview right away (tap again, tap **`STOP PREVIEW`**, or leave the app to stop).
8. Tap **`SAVE`** and grant notification permission if prompted on Android 13+.

---

## Installation (APK)

1. Download **`DFuse.apk`** from the [v0.1.1 Release](../../releases/tag/v0.1.1) (or [All Releases](../../releases)).
2. Open the APK on your Android device (**Android 8.0 / API 26+**).
3. Allow **Install unknown apps** if prompted.

---

## Architecture & Tech Stack

DFuse follows a clean 3-layer **MVVM** architecture (`presentation`, `domain`, `data`):

- **Language**: Kotlin
- **UI**: Jetpack Compose + Material 3 (monochrome dark-first theme, monospace typography)
- **Navigation**: Navigation Compose
- **Local Database**: Room (SQLite) with self-referencing `parent_id` foreign key (`ON DELETE CASCADE`)
- **Async**: Kotlin Coroutines + `StateFlow` / `Flow`
- **Reminders**: Android `AlarmManager` + `BroadcastReceiver` (`BOOT_COMPLETED` / `MY_PACKAGE_REPLACED`)

---

## Build from Source

```powershell
# Run unit tests
.\gradlew.bat :app:testDebugUnitTest

# Build debug APK
.\gradlew.bat :app:assembleDebug
```

The generated APK is output to `app/build/outputs/apk/debug/app-debug.apk`.
