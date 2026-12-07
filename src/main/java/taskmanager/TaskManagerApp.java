package taskmanager;

import java.sql.SQLException;
import java.util.Optional;
import java.util.function.Predicate;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.css.PseudoClass;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.control.TextInputControl;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/** The JavaFX interface: a task list with a toolbar, filters, and add/edit dialogs. */
public class TaskManagerApp extends Application {
    private static final PseudoClass DONE = PseudoClass.getPseudoClass("done");
    private static final PseudoClass INVALID = PseudoClass.getPseudoClass("invalid");

    private TaskDatabase db;
    private Stage stage;

    private final ObservableList<Task> tasks = FXCollections.observableArrayList();
    private final FilteredList<Task> visibleTasks = new FilteredList<>(tasks);
    private final ListView<Task> taskList = new ListView<>(visibleTasks);

    private final ToggleGroup filterGroup = new ToggleGroup();
    private final ToggleButton allFilter = filterButton("All", task -> true);
    private final ToggleButton activeFilter = filterButton("Active", task -> !task.isCompleted());
    private final ToggleButton completedFilter = filterButton("Completed", Task::isCompleted);

    private final Label summary = new Label();
    private final Label status = new Label();
    private final Label placeholder = new Label();

    @Override
    public void start(Stage stage) {
        this.stage = stage;
        try {
            db = new TaskDatabase();
        } catch (SQLException e) {
            showError("The task database could not be opened.", e);
            Platform.exit();
            return;
        }

        // Header
        Label heading = new Label("Simple Task Manager");
        heading.getStyleClass().add("app-title");
        summary.getStyleClass().add("summary");
        VBox header = new VBox(2, heading, summary);

        // Toolbar
        KeyCombination newShortcut = new KeyCodeCombination(KeyCode.N, KeyCombination.SHORTCUT_DOWN);
        Button newButton = new Button("+ New Task");
        newButton.setId("newButton");
        newButton.getStyleClass().add("primary");
        newButton.setTooltip(new Tooltip("Add a new task (" + newShortcut.getDisplayText() + ")"));
        newButton.setOnAction(e -> addTask());

        Button editButton = new Button("Edit");
        editButton.setId("editButton");
        editButton.setTooltip(new Tooltip("Edit the selected task (Enter or double-click)"));
        editButton.setOnAction(e -> editTask(selectedTask()));

        Button deleteButton = new Button("Delete");
        deleteButton.setId("deleteButton");
        deleteButton.getStyleClass().add("danger");
        deleteButton.setTooltip(new Tooltip("Delete the selected task (Delete key)"));
        deleteButton.setOnAction(e -> deleteTask(selectedTask()));

        // Edit and Delete only make sense when a task is selected
        editButton.disableProperty().bind(taskList.getSelectionModel().selectedItemProperty().isNull());
        deleteButton.disableProperty().bind(editButton.disableProperty());

        allFilter.getStyleClass().add("first");
        completedFilter.getStyleClass().add("last");
        allFilter.setSelected(true);
        filterGroup.selectedToggleProperty().addListener((obs, oldToggle, newToggle) -> {
            if (newToggle == null) {
                oldToggle.setSelected(true); // always keep one filter selected
            } else {
                applyFilter();
            }
        });
        HBox filters = new HBox(allFilter, activeFilter, completedFilter);
        filters.getStyleClass().add("segmented");

        Region toolbarGap = new Region();
        HBox.setHgrow(toolbarGap, Priority.ALWAYS);
        HBox toolbar = new HBox(8, newButton, editButton, deleteButton, toolbarGap, filters);
        toolbar.setAlignment(Pos.CENTER_LEFT);

        // Task list
        taskList.setId("taskList");
        taskList.getStyleClass().add("task-list");
        taskList.setCellFactory(list -> new TaskCell());
        placeholder.getStyleClass().add("placeholder");
        taskList.setPlaceholder(placeholder);
        taskList.setOnKeyPressed(e -> {
            Task selected = taskList.getSelectionModel().getSelectedItem();
            if (selected == null) {
                return;
            }
            if (e.getCode() == KeyCode.ENTER) {
                editTask(selected);
            } else if (e.getCode() == KeyCode.DELETE || e.getCode() == KeyCode.BACK_SPACE) {
                deleteTask(selected);
            }
        });
        VBox.setVgrow(taskList, Priority.ALWAYS);

        // Status bar
        status.getStyleClass().add("status");
        Label hint = new Label("Tip: double-click a task to edit it");
        hint.getStyleClass().add("hint");
        Region statusGap = new Region();
        HBox.setHgrow(statusGap, Priority.ALWAYS);
        HBox statusBar = new HBox(status, statusGap, hint);

        VBox root = new VBox(16, header, toolbar, taskList, statusBar);
        root.getStyleClass().add("app");
        root.setPadding(new Insets(24));

        Scene scene = new Scene(root, 860, 600);
        scene.getStylesheets().add(stylesheet());
        scene.getAccelerators().put(newShortcut, this::addTask);

        loadTasks(-1);
        setStatus(tasks.isEmpty() ? "Ready" : "Loaded " + plural(tasks.size(), "task") + " from the database.");

        stage.setTitle("Simple Task Manager");
        stage.setMinWidth(660);
        stage.setMinHeight(420);
        stage.setScene(scene);
        stage.show();
        taskList.requestFocus();
    }

    // ----- Actions -----

    private void addTask() {
        showTaskDialog(null).ifPresent(task -> {
            try {
                int id = db.add(task.getTitle(), task.getDescription());
                if (completedFilter.isSelected()) {
                    allFilter.setSelected(true); // make sure the new task is visible
                }
                loadTasks(id);
                setStatus("Added \"" + task.getTitle() + "\".");
            } catch (SQLException e) {
                showError("The task could not be saved.", e);
            }
        });
    }

    private void editTask(Task task) {
        if (task == null) {
            return;
        }
        showTaskDialog(task).ifPresent(changed -> {
            try {
                db.update(changed);
                loadTasks(changed.getId());
                setStatus("Saved changes to \"" + changed.getTitle() + "\".");
            } catch (SQLException e) {
                showError("Your changes could not be saved.", e);
            }
        });
    }

    private void setCompleted(Task task, boolean completed) {
        task.setCompleted(completed);
        try {
            db.update(task);
            setStatus((completed ? "Marked \"" : "Reopened \"") + task.getTitle()
                    + (completed ? "\" as completed." : "\"."));
        } catch (SQLException e) {
            showError("The task could not be updated.", e);
        }
        loadTasks(task.getId()); // reload so the list always matches what is saved
    }

    private void deleteTask(Task task) {
        if (task == null) {
            return;
        }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.initOwner(stage);
        confirm.setTitle("Delete Task");
        confirm.setHeaderText("Delete \"" + task.getTitle() + "\"?");
        confirm.setContentText("This task will be removed permanently.");
        confirm.setGraphic(null);
        ButtonType delete = new ButtonType("Delete", ButtonBar.ButtonData.OK_DONE);
        confirm.getButtonTypes().setAll(delete, ButtonType.CANCEL);
        DialogPane pane = confirm.getDialogPane();
        pane.getStylesheets().add(stylesheet());
        Button deleteButton = (Button) pane.lookupButton(delete);
        deleteButton.getStyleClass().add("danger-solid");
        deleteButton.setDefaultButton(false); // Enter should not delete by accident
        ((Button) pane.lookupButton(ButtonType.CANCEL)).setDefaultButton(true);

        if (confirm.showAndWait().orElse(ButtonType.CANCEL) == delete) {
            try {
                db.delete(task.getId());
                loadTasks(-1);
                setStatus("Deleted \"" + task.getTitle() + "\".");
            } catch (SQLException e) {
                showError("The task could not be deleted.", e);
            }
        }
    }

    // ----- Add / edit dialog -----

    /** Shows the task form. Returns the entered task, or nothing if the user cancelled. */
    private Optional<Task> showTaskDialog(Task existing) {
        boolean isNew = existing == null;

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.initOwner(stage);
        dialog.setTitle(isNew ? "New Task" : "Edit Task");
        dialog.setHeaderText(isNew ? "What do you need to do?" : "Update the task details");
        DialogPane pane = dialog.getDialogPane();
        pane.getStylesheets().add(stylesheet());
        ButtonType saveType = new ButtonType(isNew ? "Add Task" : "Save Changes", ButtonBar.ButtonData.OK_DONE);
        pane.getButtonTypes().addAll(saveType, ButtonType.CANCEL);
        Button saveButton = (Button) pane.lookupButton(saveType);
        saveButton.getStyleClass().add("primary");

        TextField titleField = new TextField(isNew ? "" : existing.getTitle());
        titleField.setId("titleField");
        titleField.setPromptText("e.g. Study for the Java exam");
        titleField.setTextFormatter(maxLength(Task.MAX_TITLE_LENGTH));

        Label titleError = new Label();
        titleError.setId("titleError");
        titleError.getStyleClass().add("error-text");
        titleError.setMinHeight(18); // keep space for the message so the dialog does not jump

        TextArea descriptionField = new TextArea(isNew ? "" : existing.getDescription());
        descriptionField.setId("descriptionField");
        descriptionField.setPromptText("Optional details, notes or steps");
        descriptionField.setWrapText(true);
        descriptionField.setPrefRowCount(4);
        descriptionField.setTextFormatter(maxLength(Task.MAX_DESCRIPTION_LENGTH));

        VBox form = new VBox(6,
                fieldLabel("Title *", titleField, Task.MAX_TITLE_LENGTH), titleField, titleError,
                fieldLabel("Description", descriptionField, Task.MAX_DESCRIPTION_LENGTH), descriptionField);
        CheckBox completedBox = new CheckBox("Completed");
        completedBox.setId("completedBox");
        if (!isNew) {
            completedBox.setSelected(existing.isCompleted());
            VBox.setMargin(completedBox, new Insets(8, 0, 0, 0));
            form.getChildren().add(completedBox);
        }
        form.setPrefWidth(460);
        pane.setContent(form);

        // Validate when Add/Save is clicked: keep the dialog open and explain what is wrong.
        saveButton.addEventFilter(ActionEvent.ACTION, e -> {
            String error = Task.validateTitle(titleField.getText());
            if (error != null) {
                titleError.setText(error);
                titleField.pseudoClassStateChanged(INVALID, true);
                titleField.requestFocus();
                e.consume();
            }
        });
        titleField.textProperty().addListener((obs, oldText, newText) -> {
            titleError.setText("");
            titleField.pseudoClassStateChanged(INVALID, false);
        });
        Platform.runLater(titleField::requestFocus);

        if (dialog.showAndWait().orElse(ButtonType.CANCEL) != saveType) {
            return Optional.empty();
        }
        return Optional.of(new Task(isNew ? 0 : existing.getId(), titleField.getText().trim(),
                descriptionField.getText().trim(), completedBox.isSelected()));
    }

    // ----- Helpers -----

    /** Reloads the list from the database, then selects the task with the given id (if it is visible). */
    private void loadTasks(int selectId) {
        try {
            tasks.setAll(db.getAll());
        } catch (SQLException e) {
            showError("Your tasks could not be loaded.", e);
        }
        updateSummary();
        for (Task task : visibleTasks) {
            if (task.getId() == selectId) {
                taskList.getSelectionModel().select(task);
                taskList.scrollTo(task);
                break;
            }
        }
    }

    @SuppressWarnings("unchecked")
    private void applyFilter() {
        visibleTasks.setPredicate((Predicate<Task>) filterGroup.getSelectedToggle().getUserData());
        updateSummary();
    }

    private void updateSummary() {
        long completed = tasks.stream().filter(Task::isCompleted).count();
        long remaining = tasks.size() - completed;
        allFilter.setText("All (" + tasks.size() + ")");
        activeFilter.setText("Active (" + remaining + ")");
        completedFilter.setText("Completed (" + completed + ")");

        if (tasks.isEmpty()) {
            summary.setText("No tasks yet. Add your first one to get started.");
        } else if (remaining == 0) {
            summary.setText("All " + plural(tasks.size(), "task") + " completed. Nice work!");
        } else {
            summary.setText(remaining + " of " + plural(tasks.size(), "task") + " left to do");
        }
        placeholder.setText(tasks.isEmpty()
                ? "Your list is empty.\nClick \"+ New Task\" to add your first task."
                : "No tasks match this filter.");
    }

    private Task selectedTask() {
        return taskList.getSelectionModel().getSelectedItem();
    }

    private void setStatus(String message) {
        status.setText(message);
    }

    private void showError(String message, Exception e) {
        setStatus(message);
        Alert alert = new Alert(Alert.AlertType.ERROR);
        if (stage != null && stage.isShowing()) {
            alert.initOwner(stage);
        }
        alert.setTitle("Something went wrong");
        alert.setHeaderText(message);
        alert.setContentText("Details: " + e.getMessage());
        alert.getDialogPane().getStylesheets().add(stylesheet());
        alert.showAndWait();
    }

    private ToggleButton filterButton(String name, Predicate<Task> rule) {
        ToggleButton button = new ToggleButton(name);
        button.setId("filter" + name);
        button.setUserData(rule);
        button.setToggleGroup(filterGroup);
        return button;
    }

    /** A label row like "Title *  ...  12 / 100" that shows how many characters are used. */
    private static HBox fieldLabel(String text, TextInputControl field, int max) {
        Label label = new Label(text);
        label.getStyleClass().add("field-label");
        Label counter = new Label();
        counter.getStyleClass().add("counter");
        counter.textProperty().bind(Bindings.createStringBinding(
                () -> field.getLength() + " / " + max, field.textProperty()));
        Region gap = new Region();
        HBox.setHgrow(gap, Priority.ALWAYS);
        return new HBox(label, gap, counter);
    }

    /** Stops the user from typing more than max characters. */
    private static TextFormatter<String> maxLength(int max) {
        return new TextFormatter<>(change -> change.getControlNewText().length() <= max ? change : null);
    }

    private static String plural(long count, String word) {
        return count + " " + word + (count == 1 ? "" : "s");
    }

    private static String stylesheet() {
        return TaskManagerApp.class.getResource("styles.css").toExternalForm();
    }

    /** How one task looks in the list: a checkbox, the title, and a one-line preview of the description. */
    private class TaskCell extends ListCell<Task> {
        private final CheckBox checkBox = new CheckBox();
        private final Label title = new Label();
        private final Label description = new Label();
        private final HBox layout;

        TaskCell() {
            getStyleClass().add("task-cell");
            title.getStyleClass().add("task-title");
            description.getStyleClass().add("task-description");
            VBox text = new VBox(2, title, description);
            text.setMinWidth(0); // lets long text end with "..." instead of widening the list
            HBox.setHgrow(text, Priority.ALWAYS);
            layout = new HBox(12, checkBox, text);
            layout.setAlignment(Pos.CENTER_LEFT);
            setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
            setPrefWidth(0); // the cell follows the list width, so there is no sideways scrolling

            checkBox.setAccessibleText("Mark as completed");
            checkBox.setOnAction(e -> setCompleted(getItem(), checkBox.isSelected()));
            checkBox.addEventHandler(MouseEvent.MOUSE_CLICKED, MouseEvent::consume); // clicking the box is not an edit
            setOnMouseClicked(e -> {
                if (!isEmpty() && e.getButton() == MouseButton.PRIMARY && e.getClickCount() == 2) {
                    editTask(getItem());
                }
            });
        }

        @Override
        protected void updateItem(Task task, boolean empty) {
            super.updateItem(task, empty);
            setText(null);
            if (empty || task == null) {
                setGraphic(null);
                pseudoClassStateChanged(DONE, false);
                return;
            }
            checkBox.setSelected(task.isCompleted());
            title.setText(task.getTitle());
            description.setText(task.getDescription().isBlank()
                    ? "No description" : task.getDescription().replace('\n', ' '));
            pseudoClassStateChanged(DONE, task.isCompleted());
            setGraphic(layout);
        }
    }
}
