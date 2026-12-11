package taskmanager;

import java.sql.DriverManager;
import java.sql.SQLException;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.core.env.Environment;

@SpringBootApplication
public class TaskManagerApplication {
    public static void main(String[] args) {
        SpringApplication app = new SpringApplication(TaskManagerApplication.class);
        app.addInitializers(context -> prepareDatabase(context.getEnvironment()));
        app.run(args);
    }

    private static void prepareDatabase(Environment env) {
        String url = env.getRequiredProperty("spring.datasource.url");
        String user = env.getRequiredProperty("spring.datasource.username");
        String password = env.getRequiredProperty("spring.datasource.password");

        try (var connection = DriverManager.getConnection(url, user, password)) {
            return;
        } catch (SQLException e) {
            if (!"3D000".equals(e.getSQLState())) {
                throw new IllegalStateException(
                    "Не удалось подключиться к PostgreSQL. Проверьте сервер и параметры подключения.",
                    e
                );
            }
        }

        int query = url.indexOf('?');
        String address = query < 0 ? url : url.substring(0, query);
        int slash = address.lastIndexOf('/');
        String name = address.substring(slash + 1);
        if (!address.startsWith("jdbc:postgresql://")
            || slash <= "jdbc:postgresql://".length()
            || !name.matches("[A-Za-z0-9_-]+")) {
            throw new IllegalStateException("Для автоматического создания базы укажите JDBC URL с именем базы.");
        }
        String adminUrl = address.substring(0, slash + 1) + "postgres"
            + (query < 0 ? "" : url.substring(query));
        try (var connection = DriverManager.getConnection(adminUrl, user, password);
             var statement = connection.createStatement()) {
            statement.executeUpdate("CREATE DATABASE \"" + name + "\"");
        } catch (SQLException e) {
            if (!"42P04".equals(e.getSQLState())) {
                throw new IllegalStateException(
                    "Не удалось создать базу данных. Пользователю PostgreSQL нужно право CREATEDB.",
                    e
                );
            }
        }
    }
}
