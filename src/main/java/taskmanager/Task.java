package taskmanager;

/** One item on the to-do list. */
public class Task {
    public static final int MAX_TITLE_LENGTH = 100;
    public static final int MAX_DESCRIPTION_LENGTH = 500;

    private final int id;
    private String title;
    private String description;
    private boolean completed;

    public Task(int id, String title, String description, boolean completed) {
        this.id = id;
        this.title = title;
        this.description = description == null ? "" : description;
        this.completed = completed;
    }

    /** Returns an error message if the title is not allowed, or null if it is valid. */
    public static String validateTitle(String title) {
        if (title == null || title.trim().isEmpty()) {
            return "Please enter a title for the task.";
        }
        if (title.trim().length() > MAX_TITLE_LENGTH) {
            return "The title can be at most " + MAX_TITLE_LENGTH + " characters.";
        }
        return null;
    }

    public int getId() { return id; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public boolean isCompleted() { return completed; }

    public void setTitle(String title) { this.title = title; }
    public void setDescription(String description) { this.description = description; }
    public void setCompleted(boolean completed) { this.completed = completed; }

    @Override
    public String toString() { return title; }
}
