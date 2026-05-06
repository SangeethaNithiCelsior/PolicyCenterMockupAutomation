package com.example.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

public class GenericPage extends BasePage {

    public GenericPage(WebDriver driver) {
        super(driver);
    }

    public GenericPage open(String url) {
        driver.get(url);
        return this;
    }

    public GenericPage click(By locator) {
        find(locator).click();
        return this;
    }

    public GenericPage enterText(By locator, String text) {
        WebElement element = find(locator);
        element.clear();
        element.sendKeys(text);
        return this;
    }

    public String getText(By locator) {
        return find(locator).getText();
    }

    public boolean isDisplayed(By locator) {
        return find(locator).isDisplayed();
    }
}
