package taskmanager.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import taskmanager.model.Task;
import taskmanager.model.TaskInput;

@Service
public class TaskService {
    private static final String SELECT = """
        SELECT t.id, t.title, t.description, t.due_date, t.status_id, t.category_id,
               s.name AS status, c.name AS category
        FROM tasks t
        JOIN statuses s ON s.id = t.status_id
        LEFT JOIN categories c ON c.id = t.category_id
        """;

    private static final RowMapper<Task> MAPPER = (rs, row) -> new Task(
        rs.getLong("id"),
        rs.getString("title"),
        rs.getString("description"),
        rs.getObject("due_date", LocalDate.class),
        rs.getInt("status_id"),
        rs.getObject("category_id", Integer.class),
        rs.getString("status"),
        rs.getString("category")
    );

    private final JdbcTemplate jdbc;

    public TaskService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Task> list(Integer statusId, Integer categoryId) {
        if (statusId != null && (statusId < 1 || statusId > 2)) {
            throw new IllegalArgumentException("Неизвестный статус.");
        }
        if (categoryId != null && (categoryId < 1 || categoryId > 3)) {
            throw new IllegalArgumentException("Неизвестная категория.");
        }

        StringBuilder sql = new StringBuilder(SELECT + " WHERE 1=1");
        List<Object> args = new ArrayList<>();

        if (statusId != null) {
            sql.append(" AND t.status_id = ?");
            args.add(statusId);
        }
        if (categoryId != null) {
            sql.append(" AND t.category_id = ?");
            args.add(categoryId);
        }
        sql.append(" ORDER BY t.due_date ASC NULLS LAST, t.id ASC");
        return jdbc.query(sql.toString(), MAPPER, args.toArray());
    }

    private Task find(long id) {
        return jdbc.query(SELECT + " WHERE t.id = ?", MAPPER, id)
            .stream()
            .findFirst()
            .orElseThrow(() -> new NoSuchElementException("Задача не найдена."));
    }

    @Transactional
    public Task create(TaskInput input) {
        input.validate(true);
        Long id = jdbc.queryForObject(
            """
                INSERT INTO tasks (title, description, due_date, category_id)
                VALUES (?, ?, ?, ?)
                RETURNING id
                """,
            Long.class,
            input.title().strip(),
            input.description(),
            input.dueDate(),
            input.categoryId()
        );
        return find(id);
    }

    @Transactional
    public Task update(long id, TaskInput input) {
        input.validate(false);
        int count = jdbc.update(
            """
                UPDATE tasks
                SET title = ?, description = ?, due_date = ?, status_id = ?, category_id = ?
                WHERE id = ?
                """,
            input.title().strip(),
            input.description(),
            input.dueDate(),
            input.statusId(),
            input.categoryId(),
            id
        );

        if (count == 0) {
            throw new NoSuchElementException("Задача не найдена.");
        }
        return find(id);
    }

    public void delete(long id) {
        if (jdbc.update("DELETE FROM tasks WHERE id = ?", id) == 0) {
            throw new NoSuchElementException("Задача не найдена.");
        }
    }
}
