package taskmanager;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TaskInputTest {
    @Test void minimalTask() { assertDoesNotThrow(() -> new TaskInput("Задача",null,null,null,null).validate(true)); }
    @Test void blankTitle() { assertThrows(IllegalArgumentException.class, () -> new TaskInput("   ",null,null,1,null).validate(true)); }
    @Test void titleLength() {
        assertDoesNotThrow(() -> new TaskInput("а".repeat(120),null,null,1,null).validate(true));
        assertThrows(IllegalArgumentException.class, () -> new TaskInput("а".repeat(121),null,null,1,null).validate(true));
    }
    @Test void descriptionLength() { assertThrows(IllegalArgumentException.class, () -> new TaskInput("Задача","а".repeat(1001),null,1,null).validate(true)); }
    @Test void category() { assertThrows(IllegalArgumentException.class, () -> new TaskInput("Задача",null,null,1,4).validate(true)); }
    @Test void completedOnCreate() { assertThrows(IllegalArgumentException.class, () -> new TaskInput("Задача",null,null,2,null).validate(true)); }
    @Test void completedOnUpdate() { assertDoesNotThrow(() -> new TaskInput("Задача",null,null,2,3).validate(false)); }
}
