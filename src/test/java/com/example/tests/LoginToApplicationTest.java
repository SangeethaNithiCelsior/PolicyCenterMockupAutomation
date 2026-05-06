package com.example.tests;

import com.example.pages.DashboardPage;
import com.example.pages.LoginPage;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.time.Duration;

public class LoginToApplicationTest extends BaseTest {

    private static final String BASE_URL = "https://ins-mock-up-wqh9.vercel.app";

    @Test
    public void testLoginToApplication() {
        LoginPage loginPage = new LoginPage(driver);
        DashboardPage dashboardPage = new DashboardPage(driver);
        
        loginPage.open(BASE_URL + "/");
        loginPage.login("su", "gw");

        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(10));
        wait.until(ExpectedConditions.urlContains("/desktop"));

        Assert.assertTrue(dashboardPage.isDashboardDisplayed(), "Expected dashboard to be displayed after login.");
        Assert.assertEquals(driver.getCurrentUrl(), BASE_URL + "/desktop", "Expected to be redirected to the dashboard page.");
    }
}