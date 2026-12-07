package taskmanager;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class TaskDatabaseTest {
    @TempDir
    Path folder;

    private String dbFile;
    private TaskDatabase db;

    @BeforeEach
    void setUp() throws SQLException {
        dbFile = folder.resolve("test.db").toString();
        db = new TaskDatabase(dbFile);
    }

    @Test
    void addThenRead() throws SQLException {
        int id = db.add("Study for exam", "Chapters 1-5");

        List<Task> tasks = db.getAll();
        assertEquals(1, tasks.size());
        Task task = tasks.get(0);
        assertEquals(id, task.getId());
        assertEquals("Study for exam", task.getTitle());
        assertEquals("Chapters 1-5", task.getDescription());
        assertFalse(task.isCompleted());
    }

    @Test
    void updateChangesTitleDescriptionAndStatus() throws SQLException {
        db.add("Old title", "");
        Task task = db.getAll().get(0);
        task.setTitle("New title");
        task.setDescription("Now with details");
        task.setCompleted(true);
        db.update(task);

        Task saved = db.getAll().get(0);
        assertEquals("New title", saved.getTitle());
        assertEquals("Now with details", saved.getDescription());
        assertTrue(saved.isCompleted());
    }

    @Test
    void deleteRemovesOnlyThatTask() throws SQLException {
        int keep = db.add("Keep me", "");
        int remove = db.add("Remove me", "");
        db.delete(remove);

        List<Task> tasks = db.getAll();
        assertEquals(1, tasks.size());
        assertEquals(keep, tasks.get(0).getId());
    }

    @Test
    void tasksAreStillThereAfterReopening() throws SQLException {
        db.add("Saved task", "Survives a restart");

        TaskDatabase reopened = new TaskDatabase(dbFile);
        assertEquals("Saved task", reopened.getAll().get(0).getTitle());
    }

    @Test
    void unfinishedTasksAreListedFirst() throws SQLException {
        db.add("First", "");
        db.add("Second", "");
        Task first = db.getAll().get(1);
        first.setCompleted(true);
        db.update(first);

        List<Task> tasks = db.getAll();
        assertEquals("Second", tasks.get(0).getTitle());
        assertEquals("First", tasks.get(1).getTitle());
    }

    @Test
    void databaseRejectsBlankTitles() {
        assertThrows(SQLException.class, () -> db.add("   ", "no title"));
    }

    @Test
    void titleValidation() {
        assertNotNull(Task.validateTitle(null));
        assertNotNull(Task.validateTitle(""));
        assertNotNull(Task.validateTitle("    "));
        assertNotNull(Task.validateTitle("x".repeat(Task.MAX_TITLE_LENGTH + 1)));
        assertNull(Task.validateTitle("Buy groceries"));
        assertNull(Task.validateTitle("x".repeat(Task.MAX_TITLE_LENGTH)));
    }
}
