package io.github.mgluizbrito.auto;

import io.github.bonigarcia.wdm.WebDriverManager;
import io.github.mgluizbrito.model.Ctrc;
import io.github.mgluizbrito.model.User;
import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.io.Closeable;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Set;

public class SSWSession implements Closeable {

    private final WebDriver driver;
    private final Actions actions;

    private final boolean isHeadless;
    private final long actionCooldown;
    private boolean isSSWInit = false;

    public SSWSession(boolean isHeadless, long actionsCooldown) {
        this.isHeadless = isHeadless;
        this.actionCooldown = actionsCooldown;

        WebDriverManager.chromedriver().setup();

        ChromeOptions options = new ChromeOptions();
        options.addArguments("--no-sandbox", "--disable-dev-shm-usage", "--disable-gpu");
        if (isHeadless) options.addArguments("--headless");

        this.driver = new ChromeDriver(options);
        this.actions = new Actions(driver);
    }

    public SSWSession(boolean isHeadless, long actionsCooldown, User user) throws Exception {
        this(isHeadless, actionsCooldown);
        this.initSSW(user);
    }

    public void initSSW(User user) throws Exception {
        driver.get("https://sistema.ssw.inf.br/");
        delay(5);

        try {
            driver.findElement(By.id("1")).sendKeys("DLG");
            driver.findElement(By.id("2")).sendKeys(user.cpf());
            driver.findElement(By.id("3")).sendKeys(user.username());
            driver.findElement(By.id("4")).sendKeys(user.password());
            delay(1);
            driver.findElement(By.id("5")).click();

        } catch (Exception e) {
            throw new Exception("ERRO NO LOGIN: " + e.getMessage());
        }

        delay(3);
        Set<String> homeWindow = driver.getWindowHandles();
        actions.keyDown(Keys.SHIFT).sendKeys(Keys.TAB).keyUp(Keys.SHIFT).sendKeys("FEC").perform();
        delay(1);
        driver.findElement(By.id("3")).sendKeys("038");
        delay(1);
        switchToNewWindow(homeWindow);

        Set<String> home38Screen = driver.getWindowHandles();
        driver.findElement(By.id("9")).click();
        delay(3);
        switchToNewWindow(home38Screen);

        this.isSSWInit = true;
    }

    public void downCtrc(Ctrc ctrc) throws Exception {
        if (!this.isSSWInit) throw new Exception("SSW was not initialized. Call initSSW() method after run this");

        try {
            LocalDateTime now = LocalDateTime.now().minusMinutes(30);

            driver.findElement(By.id("a_cod_ocor")).sendKeys("1");
            driver.findElement(By.id("a_data_ocor")).sendKeys(now.format(DateTimeFormatter.ofPattern("ddMMyy")));
            driver.findElement(By.id("a_hora_ocor")).sendKeys(now.format(DateTimeFormatter.ofPattern("HHmm")));
            delay(1);

            driver.findElement(By.id("a_ser_ctrc")).sendKeys(ctrc.unit());
            driver.findElement(By.id("a_nro_ctrc")).sendKeys(ctrc.number());

            driver.findElement(By.id("a_recebedor")).sendKeys(ctrc.receivedBy());
            driver.findElement(By.id("a_parentesco")).sendKeys(ctrc.relationship());
            driver.findElement(By.id("a_nro_doc")).sendKeys(ctrc.document());

            delay(1);
            driver.findElement(By.id("1")).click();

            delay();
        } catch (Exception e) {
            throw new Exception(e);
        }
    }

    private void switchToNewWindow(Set<String> previousWindows) {
        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(5));

        wait.until(driver ->
                driver.getWindowHandles().size() > previousWindows.size()
        );

        String newWindow = driver.getWindowHandles()
                .stream()
                .filter(handle -> !previousWindows.contains(handle))
                .findFirst()
                .orElseThrow(() ->
                        new RuntimeException("Nova janela não encontrada"));

        driver.close();
        driver.switchTo().window(newWindow);
    }

    private void delay(long cooldown) throws InterruptedException {
        Thread.sleep(cooldown * 1000);
    }
    private void delay() throws InterruptedException {
        delay(this.actionCooldown);
    }

    @Override
    public void close() {
        driver.quit();
    }
}