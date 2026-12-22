package es.uclm.nester.web;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.jpa.show-sql=false"
})
class SeleniumPageSmokeTest {

    @LocalServerPort
    private int port;

    private static WebDriver browser;

    @BeforeAll
    static void startBrowser() {
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--headless=new", "--no-sandbox", "--disable-dev-shm-usage", "--window-size=1280,900");
        browser = new ChromeDriver(options);
    }

    @AfterAll
    static void stopBrowser() {
        if (browser != null) {
            browser.quit();
        }
    }

    @Test
    void loginPageRendersItsMainControlsAndNavigation() {
        browser.get(page("/login"));

        assertThat(browser.findElement(By.cssSelector("main h1")).getText()).isEqualTo("Iniciar sesión");
        assertThat(browser.findElement(By.cssSelector("form[action='/login'] input[name='email']")).isDisplayed())
                .isTrue();
        assertThat(browser.findElement(By.cssSelector("form[action='/login'] input[name='password']")).isDisplayed())
                .isTrue();
        assertThat(browser.findElement(By.cssSelector("a[href='/recuperar-contrasena']")).isDisplayed()).isTrue();
    }

    @Test
    void registrationAndRecoveryPagesRenderForms() {
        browser.get(page("/registro"));
        assertThat(browser.findElement(By.cssSelector("main h1")).getText()).isEqualTo("Registro");
        assertThat(browser.findElement(By.cssSelector("form[action='/registro'] input[name='email']")).isDisplayed())
                .isTrue();

        browser.get(page("/recuperar-contrasena"));
        assertThat(browser.findElement(By.cssSelector("main h1")).getText()).isEqualTo("Recuperar contraseña");
        assertThat(browser.findElement(
                By.cssSelector("form[action='/recuperar-contrasena'] input[name='email']")).isDisplayed())
                .isTrue();
    }

    private String page(String path) {
        return "http://localhost:" + port + path;
    }
}
