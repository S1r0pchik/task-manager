package taskmanager.model;

import java.time.LocalDate;

public record TaskInput(
    String title,
    String description,
    LocalDate dueDate,
    Integer statusId,
    Integer categoryId
) {
    public void validate(boolean creating) {
        if (title == null || title.isBlank() || title.codePointCount(0, title.length()) > 120) {
            throw new IllegalArgumentException("Введите название от 1 до 120 символов.");
        }
        if (description != null && description.codePointCount(0, description.length()) > 1000) {
            throw new IllegalArgumentException("Описание должно содержать не более 1000 символов.");
        }
        if (categoryId != null && (categoryId < 1 || categoryId > 3)) {
            throw new IllegalArgumentException("Неизвестная категория.");
        }
        if ((!creating && statusId == null) || (statusId != null && (statusId < 1 || statusId > 2))) {
            throw new IllegalArgumentException("Неизвестный статус.");
        }
        if (creating && statusId != null && statusId != 1) {
            throw new IllegalArgumentException("Новая задача должна быть активной.");
        }
    }
}
