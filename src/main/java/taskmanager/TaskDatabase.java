package taskmanager;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** All SQLite access lives here, so the interface never writes SQL itself. */
public class TaskDatabase {
    private final String url;

    /** Uses tasks.db in the folder the app is started from. */
    public TaskDatabase() throws SQLException {
        this("tasks.db");
    }

    public TaskDatabase(String fileName) throws SQLException {
        this.url = "jdbc:sqlite:" + fileName;
        try (Connection conn = connect(); Statement stmt = conn.createStatement()) {
            stmt.execute("CREATE TABLE IF NOT EXISTS tasks ("
                    + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "title TEXT NOT NULL CHECK (trim(title) <> ''), "
                    + "description TEXT NOT NULL DEFAULT '', "
                    + "completed INTEGER NOT NULL DEFAULT 0)");
        }
    }

    private Connection connect() throws SQLException {
        return DriverManager.getConnection(url);
    }

    /** Returns every task, unfinished ones first, newest first within each group. */
    public List<Task> getAll() throws SQLException {
        List<Task> tasks = new ArrayList<>();
        String sql = "SELECT id, title, description, completed FROM tasks ORDER BY completed, id DESC";
        try (Connection conn = connect();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                tasks.add(new Task(rs.getInt("id"), rs.getString("title"),
                        rs.getString("description"), rs.getInt("completed") == 1));
            }
        }
        return tasks;
    }

    /** Saves a new task and returns the id the database gave it. */
    public int add(String title, String description) throws SQLException {
        try (Connection conn = connect();
             PreparedStatement ps = conn.prepareStatement("INSERT INTO tasks (title, description) VALUES (?, ?)")) {
            ps.setString(1, title);
            ps.setString(2, description);
            ps.executeUpdate();
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT last_insert_rowid()")) {
                return rs.getInt(1);
            }
        }
    }

    public void update(Task task) throws SQLException {
        String sql = "UPDATE tasks SET title = ?, description = ?, completed = ? WHERE id = ?";
        try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, task.getTitle());
            ps.setString(2, task.getDescription());
            ps.setInt(3, task.isCompleted() ? 1 : 0);
            ps.setInt(4, task.getId());
            ps.executeUpdate();
        }
    }

    public void delete(int id) throws SQLException {
        try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement("DELETE FROM tasks WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }
}
