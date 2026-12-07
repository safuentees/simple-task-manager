package taskmanager;

import javafx.application.Application;

/**
 * Entry point. A separate launcher class lets the app start from any IDE's Run button,
 * even when JavaFX is on the classpath instead of the module path.
 */
public class Main {
    public static void main(String[] args) {
        Application.launch(TaskManagerApp.class, args);
    }
}
