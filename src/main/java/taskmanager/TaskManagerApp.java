package taskmanager;

import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import java.sql.SQLException;

public class TaskManagerApp extends Application {
    private TaskDatabase db;
    private final ListView<Task> list = new ListView<>();
    private final TextField title = new TextField();
    private final TextArea desc = new TextArea();
    private final CheckBox done = new CheckBox("Completed");

    @Override public void start(Stage stage) {
        try { db = new TaskDatabase(); } catch (SQLException e) { error("Could not open database: " + e.getMessage()); return; }

        title.setPromptText("Task title (required)");
        desc.setPromptText("Description"); desc.setPrefRowCount(4); desc.setWrapText(true);
        Button add = new Button("Add"), save = new Button("Save Changes"), del = new Button("Delete"), clear = new Button("Clear");
        add.setDefaultButton(true);

        list.getSelectionModel().selectedItemProperty().addListener((o, a, t) -> {
            if (t != null) { title.setText(t.getTitle()); desc.setText(t.getDescription()); done.setSelected(t.isCompleted()); }
        });
        add.setOnAction(e -> { if (valid()) run(() -> db.add(title.getText().trim(), desc.getText().trim())); });
        save.setOnAction(e -> {
            Task t = selected(); if (t == null || !valid()) return;
            t.setTitle(title.getText().trim()); t.setDescription(desc.getText().trim()); t.setCompleted(done.isSelected());
            run(() -> db.update(t));
        });
        del.setOnAction(e -> {
            Task t = selected(); if (t == null) return;
            Alert a = new Alert(Alert.AlertType.CONFIRMATION, "Delete \"" + t.getTitle() + "\"?");
            a.showAndWait().filter(b -> b == ButtonType.OK).ifPresent(b -> run(() -> db.delete(t.getId())));
        });
        clear.setOnAction(e -> clearForm());

        Label header = new Label("Simple Task Manager");
        header.setStyle("-fx-font-size: 22px; -fx-font-weight: bold;");
        VBox form = new VBox(10, new Label("Title"), title, new Label("Description"), desc, done, new HBox(8, add, save, del, clear));
        form.setPrefWidth(320);
        HBox body = new HBox(16, list, form);
        HBox.setHgrow(list, Priority.ALWAYS);
        VBox root = new VBox(12, header, body);
        root.setPadding(new Insets(16));
        VBox.setVgrow(body, Priority.ALWAYS);

        refresh();
        stage.setTitle("Simple Task Manager");
        stage.setScene(new Scene(root, 760, 440));
        stage.show();
    }

    private interface DbAction { void run() throws SQLException; }
    private void run(DbAction a) {
        try { a.run(); clearForm(); refresh(); } catch (SQLException e) { error("Database error: " + e.getMessage()); }
    }
    private boolean valid() {
        if (title.getText().trim().isEmpty()) { error("Task title cannot be empty."); return false; }
        return true;
    }
    private Task selected() {
        Task t = list.getSelectionModel().getSelectedItem();
        if (t == null) error("Please select a task first.");
        return t;
    }
    private void refresh() {
        try { list.getItems().setAll(db.getAll()); } catch (SQLException e) { error("Could not load tasks: " + e.getMessage()); }
    }
    private void clearForm() { list.getSelectionModel().clearSelection(); title.clear(); desc.clear(); done.setSelected(false); }
    private void error(String m) { new Alert(Alert.AlertType.ERROR, m).showAndWait(); }

    public static void main(String[] args) { launch(args); }
}
