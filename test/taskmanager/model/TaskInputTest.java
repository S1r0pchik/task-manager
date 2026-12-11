package taskmanager.model;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class TaskInputTest {
    @Test
    void minimalTask() {
        TaskInput input = new TaskInput("Задача", null, null, null, null);
        assertDoesNotThrow(() -> input.validate(true));
    }

    @Test
    void blankTitle() {
        TaskInput input = new TaskInput("   ", null, null, 1, null);
        assertThrows(IllegalArgumentException.class, () -> input.validate(true));
    }

    @Test
    void titleLength() {
        TaskInput valid = new TaskInput("а".repeat(120), null, null, 1, null);
        TaskInput invalid = new TaskInput("а".repeat(121), null, null, 1, null);

        assertDoesNotThrow(() -> valid.validate(true));
        assertThrows(IllegalArgumentException.class, () -> invalid.validate(true));
    }

    @Test
    void descriptionLength() {
        TaskInput input = new TaskInput("Задача", "а".repeat(1001), null, 1, null);
        assertThrows(IllegalArgumentException.class, () -> input.validate(true));
    }

    @Test
    void category() {
        TaskInput input = new TaskInput("Задача", null, null, 1, 4);
        assertThrows(IllegalArgumentException.class, () -> input.validate(true));
    }

    @Test
    void completedOnCreate() {
        TaskInput input = new TaskInput("Задача", null, null, 2, null);
        assertThrows(IllegalArgumentException.class, () -> input.validate(true));
    }

    @Test
    void completedOnUpdate() {
        TaskInput input = new TaskInput("Задача", null, null, 2, 3);
        assertDoesNotThrow(() -> input.validate(false));
    }
}
