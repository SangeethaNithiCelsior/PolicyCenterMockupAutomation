package com.example.tests;

import com.example.pages.CreateAccountPage;
import com.example.pages.DashboardPage;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.time.Duration;

public class TestCase2SuccessfulAccountCreationAndRedirectTest extends BaseTest {

    private static final String BASE_URL = "https://ins-mock-up-wqh9.vercel.app";

    @Test
    public void testSuccessfulAccountCreationAndRedirect() {
        CreateAccountPage createAccountPage = new CreateAccountPage(driver);
        DashboardPage dashboardPage = new DashboardPage(driver);

        createAccountPage.open(BASE_URL + "/create-account");
        createAccountPage.setOrganization("Test Organization");
        createAccountPage.setDateApplicationReceived("13-04-2026");
        createAccountPage.setName("Test User");
        createAccountPage.setAddressLine1("123 Test St");
        createAccountPage.setCity("Test City");
        createAccountPage.setCounty("Test County");
        createAccountPage.selectState("Illinois");
        createAccountPage.clickUpdate();

        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(10));
        wait.until(ExpectedConditions.visibilityOfElementLocated(createAccountPage.getSuccessMessageLocator()));

        Assert.assertTrue(createAccountPage.isSuccessMessageDisplayed(), "Expected success message to be displayed.");
        Assert.assertEquals(createAccountPage.getSuccessMessageText(), "Account created successfully! Redirecting to desktop...", "Expected success message text.");
        
        wait.until(ExpectedConditions.urlContains("/desktop"));
        Assert.assertTrue(dashboardPage.isDashboardDisplayed(), "Expected dashboard to be displayed after account creation.");
        Assert.assertEquals(driver.getCurrentUrl(), BASE_URL + "/desktop", "Expected to be redirected to the dashboard page.");
    }
}