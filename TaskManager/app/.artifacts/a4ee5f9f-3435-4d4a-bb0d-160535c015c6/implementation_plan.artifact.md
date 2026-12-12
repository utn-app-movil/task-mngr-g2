# Implementation Plan - Project 1 (proy1-ever)

Implement advanced task management requirements for Project 1 based on `semana11` branch.

## User Review Required

> [!IMPORTANT]
> - Task IDs will now be auto-generated incrementally (e.g., "1", "2", "3"...).
> - Completed or cancelled tasks cannot be modified.
> - Moving a task to `IN_PROGRESS` is restricted if its due date is in the past (`dueDate < current date`).
> - Moving a task to `CANCELLED` requires a cancellation reason.
> - Subtasks can be assigned to parent tasks that are in `PENDING` or `IN_PROGRESS` status.
> - Assignees are selected from the predefined list in `people.json`.
> - State change timestamps will be recorded.

## Proposed Changes

### Domain Model & Database
#### [MODIFY] [Task.kt](file:///C:/Users/LTSC/StudioProjects/task-mngr-g2/TaskManager/app/src/main/java/cr/ac/utn/taskmanager/domain/model/Task.kt)
- Add fields:
  - `parentTaskId: String?` (for subtasks)
  - `cancellationReason: String?` (for cancelled tasks)
  - `lastStatusChangeDateTime: LocalDateTime?` (timestamp of last state change)

#### [MODIFY] [TaskEntity.kt](file:///C:/Users/LTSC/StudioProjects/task-mngr-g2/TaskManager/app/src/main/java/cr/ac/utn/taskmanager/data/local/TaskEntity.kt)
- Update `TaskEntity` to include `parentTaskId`, `cancellationReason`, and `lastStatusChangeDateTime`.
- Update mappers (`toDomain` and `toEntity`).

#### [MODIFY] [Converters.kt](file:///C:/Users/LTSC/StudioProjects/task-mngr-g2/TaskManager/app/src/main/java/cr/ac/utn/taskmanager/data/local/Converters.kt)
- Add TypeConverters for `LocalDateTime` if not already present.

#### [MODIFY] [TaskDao.kt](file:///C:/Users/LTSC/StudioProjects/task-mngr-g2/TaskManager/app/src/main/java/cr/ac/utn/taskmanager/data/local/TaskDao.kt)
- Implement query for eligible parent tasks (`status IN ('PENDING', 'IN_PROGRESS')`).

#### [MODIFY] [TaskRoomRepository.kt](file:///C:/Users/LTSC/StudioProjects/task-mngr-g2/TaskManager/app/src/main/java/cr/ac/utn/taskmanager/data/local/TaskRoomRepository.kt)
- Implement `getEligibleParentTasks()` using `TaskDao`.

### ViewModel & Business Logic / Validations
#### [MODIFY] [TaskViewModel.kt](file:///C:/Users/LTSC/StudioProjects/task-mngr-g2/TaskManager/app/src/main/java/cr/ac/utn/taskmanager/viewmodel/TaskViewModel.kt)
- Add logic to generate next incremental ID.
- Add validation rules for task creation and updates:
  1. Cannot modify completed or cancelled tasks.
  2. Pending can move to cancelled or in progress.
  3. In progress cannot move to pending.
  4. In progress can move to cancelled or completed.
  5. Cannot move to in progress if due date < current date.
  6. Moving to cancelled requires cancellation reason.
  7. Record status change timestamp when status changes.

### UI & Activity Updates
#### [MODIFY] [TaskActivity.kt](file:///C:/Users/LTSC/StudioProjects/task-mngr-g2/TaskManager/app/src/main/java/cr/ac/utn/taskmanager/TaskActivity.kt)
- Populate assignee spinner (`spAssignTo`) using `util.loadPeopleFromAssets`.
- Populate parent task spinner (`spParentTask`) using `taskViewModel.eligibleParentTasks`.
- Auto-generate incremental ID for new tasks and make ID field non-editable for new tasks.
- Prompt for cancellation reason when status is set to `CANCELLED`.
- Enforce validation rules in UI before saving/updating.

#### [MODIFY] [activity_task.xml](file:///C:/Users/LTSC/StudioProjects/task-mngr-g2/TaskManager/app/src/main/res/layout/activity_task.xml)
- Ensure UI layout has fields for assignee spinner, parent task spinner, and cancellation reason input if needed.

## Verification Plan

### Automated Tests
- Run Gradle build (`./gradlew build`) to ensure compilation success.

### Manual Verification
- Test all requirements (subtasks, initial pending state, immutability of completed/cancelled tasks, valid status transitions, assignee selection, due date restriction for in progress, cancellation reason, status change timestamp, incremental ID generation).
