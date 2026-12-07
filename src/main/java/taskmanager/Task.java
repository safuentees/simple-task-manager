package taskmanager;

public class Task {
    private final int id;
    private String title, description;
    private boolean completed;

    public Task(int id, String title, String description, boolean completed) {
        this.id = id; this.title = title; this.description = description; this.completed = completed;
    }
    public int getId() { return id; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public boolean isCompleted() { return completed; }
    public void setTitle(String t) { title = t; }
    public void setDescription(String d) { description = d; }
    public void setCompleted(boolean c) { completed = c; }
    @Override public String toString() { return (completed ? "✔ " : "• ") + title; }
}
