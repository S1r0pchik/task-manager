package taskmanager.model;

import java.time.LocalDate;

public record Task(
    long id,
    String title,
    String description,
    LocalDate dueDate,
    int statusId,
    Integer categoryId,
    String status,
    String category
) {
}
