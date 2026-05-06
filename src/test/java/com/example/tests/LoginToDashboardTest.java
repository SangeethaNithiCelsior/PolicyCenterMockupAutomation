package com.example.tests;

import com.example.pages.LoginPage;
import com.example.pages.DashboardPage;
import org.testng.Assert;
import org.testng.annotations.Test;

public class LoginToDashboardTest extends BaseTest {

    private static final String BASE_URL = "https://ins-mock-up-wqh9.vercel.app";

    @Test
    public void testLoginToDashboard() {
        LoginPage loginPage = new LoginPage(driver);
        DashboardPage dashboardPage = new DashboardPage(driver);
        
        loginPage.open(BASE_URL + "/");
        loginPage.login("su", "gw");

        Assert.assertTrue(dashboardPage.isDashboardDisplayed(), "Expected dashboard to be displayed after login.");
        Assert.assertEquals(driver.getCurrentUrl(), BASE_URL + "/desktop", "Expected to be redirected to the dashboard page.");
    }
}