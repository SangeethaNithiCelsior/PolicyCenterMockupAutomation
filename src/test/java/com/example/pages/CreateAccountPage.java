package com.example.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.Select;

public class CreateAccountPage extends BasePage {

    private final By updateButton = By.id("update-button");
    private final By cancelButton = By.id("cancel-button");
    private final By successMessage = By.xpath("//p[contains(text(),'Account created successfully')]");
    private final By errorSection = By.id("error-section");
    private final By errorMessage = By.id("error-message");
    private final By organizationInput = By.id("organization");
    private final By dateReceivedInput = By.id("dateApplicationReceived");
    private final By nameInput = By.id("name");
    private final By addressLine1Input = By.id("addressLine1");
    private final By addressLine2Input = By.id("addressLine2");
    private final By cityInput = By.id("city");
    private final By countyInput = By.id("county");
    private final By stateSelect = By.id("state");
    private final By primaryEmailInput = By.id("primaryEmail");
    private final By officePhoneInput = By.id("officePhone");
    private final By countryInput = By.id("country");

    public CreateAccountPage(WebDriver driver) {
        super(driver);
    }

    public CreateAccountPage open(String url) {
        driver.get(url);
        return this;
    }

    public CreateAccountPage clickUpdate() {
        find(updateButton).click();
        return this;
    }

    public CreateAccountPage clickCancel() {
        find(cancelButton).click();
        return this;
    }

    public CreateAccountPage setOrganization(String value) {
        find(organizationInput).clear();
        find(organizationInput).sendKeys(value);
        return this;
    }

    public CreateAccountPage setDateApplicationReceived(String value) {
        find(dateReceivedInput).clear();
        find(dateReceivedInput).sendKeys(value);
        return this;
    }

    public CreateAccountPage setName(String value) {
        find(nameInput).clear();
        find(nameInput).sendKeys(value);
        return this;
    }

    public CreateAccountPage setAddressLine1(String value) {
        find(addressLine1Input).clear();
        find(addressLine1Input).sendKeys(value);
        return this;
    }

    public CreateAccountPage setAddressLine2(String value) {
        find(addressLine2Input).clear();
        find(addressLine2Input).sendKeys(value);
        return this;
    }

    public CreateAccountPage setCity(String value) {
        find(cityInput).clear();
        find(cityInput).sendKeys(value);
        return this;
    }

    public CreateAccountPage setCounty(String value) {
        find(countyInput).clear();
        find(countyInput).sendKeys(value);
        return this;
    }

    public CreateAccountPage selectState(String value) {
        new Select(find(stateSelect)).selectByVisibleText(value);
        return this;
    }

    public CreateAccountPage setPrimaryEmail(String value) {
        find(primaryEmailInput).clear();
        find(primaryEmailInput).sendKeys(value);
        return this;
    }

    public CreateAccountPage setOfficePhone(String value) {
        find(officePhoneInput).clear();
        find(officePhoneInput).sendKeys(value);
        return this;
    }

    public String getCountryValue() {
        return find(countryInput).getAttribute("value");
    }

    public By getSuccessMessageLocator() {
        return successMessage;
    }

    public boolean isSuccessMessageDisplayed() {
        return !driver.findElements(successMessage).isEmpty() && find(successMessage).isDisplayed();
    }

    public String getSuccessMessageText() {
        return find(successMessage).getText();
    }

    public boolean isErrorDisplayed() {
        return find(errorSection).isDisplayed();
    }

    public String getErrorText() {
        return find(errorMessage).getText();
    }
}
