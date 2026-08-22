package io.github.mgluizbrito.auto;

import io.github.bonigarcia.wdm.WebDriverManager;
import io.github.mgluizbrito.model.Ctrc;
import io.github.mgluizbrito.model.CtrcResult;
import io.github.mgluizbrito.model.User;
import org.openqa.selenium.*;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.io.Closeable;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Set;

public class SSWSession implements Closeable {

    private final WebDriver driver;
    private final Actions actions;
    private final WebDriverWait wait;

    private final boolean isHeadless;
    private final long actionCooldown;
    private boolean isSSWInit = false;

    public SSWSession(boolean isHeadless, long actionCooldown) {
        this.isHeadless = isHeadless;
        this.actionCooldown = actionCooldown;

        WebDriverManager.chromedriver().setup();

        ChromeOptions options = new ChromeOptions();
        options.addArguments("--no-sandbox", "--disable-dev-shm-usage", "--disable-gpu");
        if (isHeadless) options.addArguments("--headless=new");

        this.driver = new ChromeDriver(options);
        this.actions = new Actions(driver);
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(12));
    }

    public SSWSession(boolean isHeadless, long actionCooldown, User user) throws Exception {
        this(isHeadless, actionCooldown);
        this.initSSW(user);
    }

    public void initSSW(User user) throws Exception {
        try {
            driver.get("https://sistema.ssw.inf.br/");

            WebElement domainField = wait.until(ExpectedConditions.elementToBeClickable(By.id("1")));
            domainField.clear();
            domainField.sendKeys(user.domain() != null && !user.domain().isBlank() ? user.domain() : "DLG");

            WebElement cpfField = wait.until(ExpectedConditions.presenceOfElementLocated(By.id("2")));
            cpfField.clear();
            cpfField.sendKeys(user.cpf());

            WebElement userField = driver.findElement(By.id("3"));
            userField.clear();
            userField.sendKeys(user.username());

            WebElement passField = driver.findElement(By.id("4"));
            passField.clear();
            passField.sendKeys(user.password());

            WebElement submitBtn = driver.findElement(By.id("5"));
            submitBtn.click();

            checkAndAcceptAlert("Login SSW");

        } catch (Exception e) {
            throw new Exception("Erro no Login do SSW: " + e.getMessage(), e);
        }

        try {
            Set<String> homeWindow = driver.getWindowHandles();
            try {
                actions.keyDown(Keys.SHIFT).sendKeys(Keys.TAB).keyUp(Keys.SHIFT).sendKeys("FEC").perform();
            } catch (Exception ignored) {}

            WebElement menuField = wait.until(ExpectedConditions.elementToBeClickable(By.id("3")));
            menuField.clear();
            menuField.sendKeys("038");
            menuField.sendKeys(Keys.ENTER);

            switchToNewWindow(homeWindow);

            Set<String> home38Screen = driver.getWindowHandles();
            WebElement btn9 = wait.until(ExpectedConditions.elementToBeClickable(By.id("9")));
            btn9.click();

            switchToNewWindow(home38Screen);

            this.isSSWInit = true;
        } catch (Exception e) {
            throw new Exception("Erro ao navegar para a tela 038 no SSW: " + e.getMessage(), e);
        }
    }

    public CtrcResult downCtrc(Ctrc ctrc) {
        if (!this.isSSWInit) {
            return CtrcResult.error(ctrc, "SSW não foi inicializado. Execute initSSW() antes.");
        }

        try {
            LocalDateTime now = LocalDateTime.now().minusMinutes(30);

            WebElement codOcor = wait.until(ExpectedConditions.elementToBeClickable(By.id("a_cod_ocor")));
            codOcor.clear();
            codOcor.sendKeys("1");

            WebElement dataOcor = driver.findElement(By.id("a_data_ocor"));
            dataOcor.clear();
            dataOcor.sendKeys(now.format(DateTimeFormatter.ofPattern("ddMMyy")));

            WebElement horaOcor = driver.findElement(By.id("a_hora_ocor"));
            horaOcor.clear();
            horaOcor.sendKeys(now.format(DateTimeFormatter.ofPattern("HHmm")));

            WebElement serCtrc = driver.findElement(By.id("a_ser_ctrc"));
            serCtrc.clear();
            serCtrc.sendKeys(ctrc.unit());

            WebElement nroCtrc = driver.findElement(By.id("a_nro_ctrc"));
            nroCtrc.clear();
            nroCtrc.sendKeys(ctrc.number());

            WebElement recebedor = driver.findElement(By.id("a_recebedor"));
            recebedor.clear();
            recebedor.sendKeys(ctrc.receivedBy());

            WebElement parentesco = driver.findElement(By.id("a_parentesco"));
            parentesco.clear();
            parentesco.sendKeys(ctrc.relationship());

            WebElement nroDoc = driver.findElement(By.id("a_nro_doc"));
            nroDoc.clear();
            nroDoc.sendKeys(ctrc.document());

            if (actionCooldown > 0) {
                Thread.sleep(actionCooldown * 1000);
            }

            WebElement btnConfirmar = driver.findElement(By.id("1"));
            btnConfirmar.click();

            String alertMessage = checkAndAcceptAlert("Baixa CTRC");
            if (alertMessage != null && !alertMessage.isBlank()) {
                if (alertMessage.toLowerCase().contains("erro") || alertMessage.toLowerCase().contains("invalido") || alertMessage.toLowerCase().contains("inválido")) {
                    clearForm();
                    return CtrcResult.error(ctrc, "Alerta SSW: " + alertMessage);
                }
            }

            if (actionCooldown > 0) {
                Thread.sleep(actionCooldown * 1000);
            }

            return CtrcResult.success(ctrc, "Baixado com sucesso");

        } catch (UnhandledAlertException uae) {
            String alertText = uae.getAlertText();
            try { driver.switchTo().alert().accept(); } catch (Exception ignored) {}
            clearForm();
            return CtrcResult.error(ctrc, "Alerta do SSW: " + alertText);

        } catch (Exception e) {
            clearForm();
            return CtrcResult.error(ctrc, "Erro ao dar baixa: " + e.getMessage());
        }
    }

    private String checkAndAcceptAlert(String context) {
        try {
            WebDriverWait shortWait = new WebDriverWait(driver, Duration.ofSeconds(2));
            Alert alert = shortWait.until(ExpectedConditions.alertIsPresent());
            String text = alert.getText();
            alert.accept();
            return text;
        } catch (TimeoutException e) {
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    private void clearForm() {
        try {
            driver.findElement(By.id("a_nro_ctrc")).clear();
        } catch (Exception ignored) {}
    }

    private void switchToNewWindow(Set<String> previousWindows) {
        WebDriverWait windowWait = new WebDriverWait(driver, Duration.ofSeconds(10));

        windowWait.until(d -> d.getWindowHandles().size() > previousWindows.size());

        String newWindow = driver.getWindowHandles()
                .stream()
                .filter(handle -> !previousWindows.contains(handle))
                .findFirst()
                .orElseThrow(() -> new RuntimeException("Nova janela não encontrada no SSW"));

        driver.close();
        driver.switchTo().window(newWindow);
    }

    @Override
    public void close() {
        try {
            if (driver != null) {
                driver.quit();
            }
        } catch (Exception ignored) {}
    }
}