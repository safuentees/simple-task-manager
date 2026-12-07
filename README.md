# Simple Task Manager

**Student:** Santiago Fuentes, COP2800 (Fall 2026)

A beginner-friendly JavaFX to-do app. Tasks are stored in SQLite, so they are still there after you close the app.

## Features
- Create, view, update and delete tasks
- Each task has a title, description and completion status
- Validation: a task title cannot be empty
- Clear error messages for database problems
- Code is split into `Task` (model), `TaskDatabase` (SQLite access) and `TaskManagerApp` (JavaFX UI)

## Run
Requires JDK 17+ and Maven.
```
mvn javafx:run
```
The database file `tasks.db` is created in the project folder on first run.
