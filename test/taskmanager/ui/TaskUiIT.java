package taskmanager.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.openqa.selenium.support.ui.ExpectedConditions.invisibilityOfElementLocated;
import static org.openqa.selenium.support.ui.ExpectedConditions.textToBePresentInElementLocated;
import static org.openqa.selenium.support.ui.ExpectedConditions.visibilityOfElementLocated;

import java.time.Duration;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.springframework.web.client.RestClient;

import taskmanager.model.Task;

class TaskUiIT {
    private final String baseUrl = System.getProperty("baseUrl", "http://localhost:8081");
    private final String title = "Selenium " + UUID.randomUUID();
    private final By taskRow = By.xpath("//tbody[@id='rows']/tr[td/strong='" + title + "']");

    private WebDriver driver;
    private WebDriverWait wait;

    @BeforeEach
    void openApplication() {
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--window-size=1280,900");
        driver = new ChromeDriver(options);
        wait = new WebDriverWait(driver, Duration.ofSeconds(10));
        driver.get(baseUrl);
        wait.until(visibilityOfElementLocated(By.cssSelector("#rows tr")));
    }

    @AfterEach
    void cleanUp() {
        if (driver == null) {
            return;
        }
        try {
            RestClient api = RestClient.create(baseUrl);
            Task[] tasks = api.get().uri("/api/tasks").retrieve().body(Task[].class);
            for (Task task : tasks) {
                if (title.equals(task.title())) {
                    api.delete().uri("/api/tasks/{id}", task.id()).retrieve().toBodilessEntity();
                }
            }
        } finally {
            driver.quit();
        }
    }

    @Test
    void rejectsBlankTitle() {
        element("add").click();
        element("title").sendKeys("   ");
        element("save").click();

        assertEquals("Введите название задачи (от 1 до 120 символов).", element("formError").getText());
        assertTrue(element("editor").isDisplayed());
    }

    @Test
    void rejectsInvalidDate() {
        element("add").click();
        element("title").sendKeys(title);
        element("due").sendKeys("31/02/2027");
        element("save").click();

        assertEquals("Введите существующую календарную дату.", element("formError").getText());
        assertEquals(title, element("title").getDomProperty("value"));
    }

    @Test
    void createsCompletesAndDeletesTask() {
        WebElement row = createTask();
        assertTrue(row.getText().contains("21/12/2027"));
        assertEquals("Активна", row.findElement(By.className("badge")).getText());

        row.findElement(By.cssSelector("button.secondary")).click();
        new Select(element("status")).selectByVisibleText("Выполнена");
        element("save").click();
        wait.until(textToBePresentInElementLocated(taskRow, "Выполнена"));

        openDeleteDialog();
        element("cancelDelete").click();
        assertTrue(driver.findElement(taskRow).isDisplayed());

        openDeleteDialog();
        element("delete").click();
        wait.until(invisibilityOfElementLocated(taskRow));
        assertEquals("Задача удалена.", element("message").getText());
    }

    @Test
    void filtersByCategoryAndStatus() {
        createTask();
        Select category = new Select(element("categoryFilter"));
        Select status = new Select(element("statusFilter"));

        category.selectByVisibleText("Личное");
        wait.until(invisibilityOfElementLocated(taskRow));
        category.selectByVisibleText("Учёба");
        wait.until(visibilityOfElementLocated(taskRow));

        status.selectByVisibleText("Выполнена");
        wait.until(invisibilityOfElementLocated(taskRow));
        status.selectByVisibleText("Активна");
        wait.until(visibilityOfElementLocated(taskRow));
    }

    private WebElement createTask() {
        element("add").click();
        element("title").sendKeys(title);
        element("due").sendKeys("21/12/2027");
        new Select(element("category")).selectByVisibleText("Учёба");
        element("save").click();
        return wait.until(visibilityOfElementLocated(taskRow));
    }

    private void openDeleteDialog() {
        driver.findElement(taskRow).findElement(By.cssSelector("button.danger")).click();
        assertTrue(element("deleteText").getText().contains(title));
    }

    private WebElement element(String id) {
        return driver.findElement(By.id(id));
    }
}
