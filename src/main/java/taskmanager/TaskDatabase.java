package taskmanager;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class TaskDatabase {
    private static final String URL = "jdbc:sqlite:tasks.db";

    public TaskDatabase() throws SQLException {
        try (Connection c = connect(); Statement s = c.createStatement()) {
            s.execute("CREATE TABLE IF NOT EXISTS tasks (id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "title TEXT NOT NULL, description TEXT, completed INTEGER NOT NULL DEFAULT 0)");
        }
    }
    private Connection connect() throws SQLException { return DriverManager.getConnection(URL); }

    public List<Task> getAll() throws SQLException {
        List<Task> list = new ArrayList<>();
        try (Connection c = connect(); ResultSet r = c.createStatement().executeQuery("SELECT * FROM tasks ORDER BY id")) {
            while (r.next()) list.add(new Task(r.getInt("id"), r.getString("title"), r.getString("description"), r.getInt("completed") == 1));
        }
        return list;
    }
    public void add(String title, String desc) throws SQLException {
        try (Connection c = connect(); PreparedStatement p = c.prepareStatement("INSERT INTO tasks(title, description) VALUES(?, ?)")) {
            p.setString(1, title); p.setString(2, desc); p.executeUpdate();
        }
    }
    public void update(Task t) throws SQLException {
        try (Connection c = connect(); PreparedStatement p = c.prepareStatement("UPDATE tasks SET title=?, description=?, completed=? WHERE id=?")) {
            p.setString(1, t.getTitle()); p.setString(2, t.getDescription()); p.setInt(3, t.isCompleted() ? 1 : 0); p.setInt(4, t.getId()); p.executeUpdate();
        }
    }
    public void delete(int id) throws SQLException {
        try (Connection c = connect(); PreparedStatement p = c.prepareStatement("DELETE FROM tasks WHERE id=?")) {
            p.setInt(1, id); p.executeUpdate();
        }
    }
}
