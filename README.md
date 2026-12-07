# Simple Task Manager

A beginner-friendly Java desktop app for managing a to-do list, built with **JavaFX** and **SQLite**.
You can add tasks, view them, edit their details, mark them complete, and delete them.
Tasks are saved in a database, so they are still there the next time you open the app.

**Student:** Santiago Fuentes
**Course:** COP2800 Java Programming, Miami Dade College, Fall 2026

![Main window](docs/screenshots/04-task-list.png)

## Features

- **Create, view, edit and delete tasks.** Each task has a title, a description and a completed status.
- **One-click completion.** Tick the checkbox next to a task. Completed tasks are crossed out and move to the bottom of the list.
- **Filters with live counts.** Switch between *All*, *Active* and *Completed*.
- **Input validation.** A title is required, up to 100 characters. The description is optional, up to 500 characters. Counters show how many characters are left, and a clear message explains what is wrong.
- **Safe deletes.** The app asks for confirmation before it deletes a task.
- **Clear error messages.** If the database cannot be read or written, a dialog says what failed.
- **Saved automatically.** Every change is written to `tasks.db` (SQLite) right away and loaded when the app starts.
- **Keyboard shortcuts.** `⌘N` / `Ctrl+N` opens a new task, `Enter` edits the selected task, `Delete` removes it, and `Esc` closes a dialog. You can also double-click a task to edit it.

## Screenshots

| Empty list | Add a task | Validation |
|---|---|---|
| ![Empty state](docs/screenshots/01-empty-state.png) | ![Add task dialog](docs/screenshots/02-add-task-dialog.png) | ![Validation error](docs/screenshots/03-validation-error.png) |

| Edit a task | Completed filter | Delete confirmation |
|---|---|---|
| ![Edit task dialog](docs/screenshots/05-edit-task-dialog.png) | ![Completed filter](docs/screenshots/06-filter-completed.png) | ![Delete confirmation](docs/screenshots/07-delete-confirmation.png) |

## How to run

**You need:** JDK 17 or newer. The project has been tested with JDK 17, 21 and 25.
You do **not** need to install Maven: the project includes the Maven Wrapper (`mvnw`).

macOS / Linux:

```bash
./mvnw javafx:run
```

Windows:

```bat
mvnw.cmd javafx:run
```

The first run downloads Maven and the libraries, so it needs an internet connection and takes about a minute.
The database file `tasks.db` is created in the project folder. Delete it to start with an empty list.

**From an IDE (IntelliJ IDEA, Eclipse, VS Code):** open the project folder as a Maven project, then run the class `taskmanager.Main`.

## Run the tests

```bash
./mvnw test
```

JUnit tests check adding, reading, updating and deleting tasks. They also check that tasks survive a restart, that unfinished tasks are listed first, and that blank titles are rejected.

## Project structure

```
simple-task-manager/
├── pom.xml                         Maven build: JavaFX, SQLite JDBC, JUnit
├── mvnw, mvnw.cmd, .mvn/           Maven Wrapper (no Maven install needed)
├── docs/screenshots/               Screenshots used in this README
└── src/
    ├── main/java/taskmanager/
    │   ├── Main.java               Starts the application
    │   ├── TaskManagerApp.java     JavaFX interface: window, list, filters, dialogs
    │   ├── Task.java               Task model and title validation
    │   └── TaskDatabase.java       SQLite access: create, read, update, delete
    ├── main/resources/taskmanager/
    │   └── styles.css              Colors, fonts and spacing
    └── test/java/taskmanager/
        └── TaskDatabaseTest.java   JUnit tests
```

The code is split into three layers, so each class has one job:

- **`Task`** holds the data for one task.
- **`TaskDatabase`** is the only class that talks to SQLite. It uses prepared statements, which protect against SQL injection.
- **`TaskManagerApp`** is the interface. It never writes SQL itself.

## Database

SQLite file `tasks.db`, table `tasks`:

| Column | Type | Notes |
|---|---|---|
| `id` | INTEGER | Primary key, assigned automatically |
| `title` | TEXT | Required; blank titles are rejected |
| `description` | TEXT | Optional |
| `completed` | INTEGER | 0 = not done, 1 = done |

## Technologies

Java 17 · JavaFX 21 · SQLite with the `sqlite-jdbc` driver · JDBC · Maven · JUnit · CSS for styling
