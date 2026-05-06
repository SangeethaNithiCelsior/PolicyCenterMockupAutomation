package com.example.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

public class LoginPage extends BasePage {

    private final By usernameInput = By.id("username"); // TODO: replace with actual locator
    private final By passwordInput = By.id("password"); // TODO: replace with actual locator
    private final By loginButton = By.className("LoginPage_submitButton__PGmyr"); // TODO: replace with actual locator

    public LoginPage(WebDriver driver) {
        super(driver);
    }

    public LoginPage open(String url) {
        driver.get(url);
        return this;
    }

    public LoginPage enterUsername(String username) {
        find(usernameInput).sendKeys(username);
        return this;
    }

    public LoginPage enterPassword(String password) {
        find(passwordInput).sendKeys(password);
        return this;
    }

    public LoginPage clickLogin() {
        find(loginButton).click();
        return this;
    }

    public LoginPage login(String username, String password) {
        enterUsername(username);
        enterPassword(password);
        clickLogin();
        return this;
    }
}
