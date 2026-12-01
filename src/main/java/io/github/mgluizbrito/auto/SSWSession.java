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
import java.io.File;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Set;
import java.util.function.Consumer;

public class SSWSession implements Closeable {

    private static final String SSW_URL = "https://tms.ssw.inf.br/";
    private static final String SSW_UNIT = "038";

    private static final String PROFILE_DIR = System.getProperty("user.home")
            + File.separator + ".tripdownautomation" + File.separator + "chrome-profile";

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
        options.addArguments("--user-data-dir=" + PROFILE_DIR);
        options.addArguments("--profile-directory=Default");
        if (isHeadless) options.addArguments("--headless");

        this.driver = new ChromeDriver(options);
        this.actions = new Actions(driver);
    }

    /**
     * Abre o SSW no navegador e aguarda o login ser concluído.
     * O login é feito pelo próprio usuário (inclusive o recaptcha), pois o SSW
     * bloqueia automação no formulário de acesso. Depois do login, a automação assume.
     */
    public void initSSW(User user, Consumer<String> logger) throws Exception {
        logger.accept("Abrindo o SSW no navegador. Faça o login manualmente (CPF, usuário, senha e recaptcha).");

        driver.get(SSW_URL);
        waitForLogin(logger);

        logger.accept("Login detectado. Abrindo a tela de baixa (opção 038)...");
        openDownScreen();

        this.isSSWInit = true;
        logger.accept("Sessão SSW pronta. Iniciando as baixas.");
    }

    private void waitForLogin(Consumer<String> logger) throws Exception {
        long timeoutMillis = Duration.ofMinutes(10).toMillis();
        long deadline = System.currentTimeMillis() + timeoutMillis;
        boolean warned = false;

        while (System.currentTimeMillis() < deadline) {
            if (isLoggedIn()) return;

            if (!warned && System.currentTimeMillis() > deadline - Duration.ofMinutes(5).toMillis()) {
                logger.accept("Aguardando o login no SSW... (limite de 10 minutos)");
                warned = true;
            }

            Thread.sleep(1000);
        }

        throw new Exception("LOGIN NÃO CONCLUÍDO: o login manual no SSW não foi detectado em 10 minutos.");
    }

    private boolean isLoggedIn() {
        try {
            for (String handle : driver.getWindowHandles()) {
                driver.switchTo().window(handle);
                String url = driver.getCurrentUrl();
                if (url == null) continue;
                if (url.contains("/bin/ssw0422")) continue;
                if (url.contains("/bin/")) return true;
            }
            return false;
        } catch (Exception e) {
            return false;
        }
    }

    private void openDownScreen() throws Exception {
        Set<String> homeWindow = driver.getWindowHandles();
        delay(3);
        actions.keyDown(Keys.SHIFT).sendKeys(Keys.TAB).keyUp(Keys.SHIFT).sendKeys("FEC").perform();
        delay(3);
        driver.findElement(By.id("3")).sendKeys(SSW_UNIT);
        delay(1);
        switchToNewWindow(homeWindow);

        Set<String> home38Screen = driver.getWindowHandles();
        driver.findElement(By.id("9")).click();
        delay(3);
        switchToNewWindow(home38Screen);
    }

    public String downCtrc(Ctrc ctrc) throws Exception {
        if (!this.isSSWInit) throw new Exception("SSW was not initialized. Call initSSW() method after run this");

        try {
            LocalDateTime now = LocalDateTime.now().minusMinutes(30);

            driver.findElement(By.id("a_cod_ocor")).sendKeys("1");
            delay(1);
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
            return dismissWarningIfPresent();
        } catch (Exception e) {
            throw new Exception(e);
        }
    }

    /**
     * O SSW abre um popup de "Aviso" (ex.: CTRC não cadastrado ou já entregue/baixado)
     * que precisa ser fechado no botão OK antes de seguir para o próximo CTRC.
     * Retorna a mensagem exibida no aviso, ou null se não havia aviso.
     */
    public String dismissWarningIfPresent() {
        try {
            WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(5));
            wait.until(driver -> !driver.findElements(By.cssSelector("#errormsg a.dialog")).isEmpty());

            String message = driver.findElement(By.id("errormsglabel")).getText().trim();

            driver.findElement(By.cssSelector("#errormsg a.dialog")).click();
            Thread.sleep(1000);

            return message;
        } catch (Exception e) {
            return null;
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
