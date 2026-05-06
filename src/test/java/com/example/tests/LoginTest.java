
package com.example.tests;

import com.example.pages.LoginPage;
import org.testng.Assert;
import org.testng.annotations.Test;

public class LoginTest extends BaseTest {

    private static final String BASE_URL = "https://ins-mock-up-wqh9.vercel.app";

    @Test
    public void testValidLogin() {
        LoginPage loginPage = new LoginPage(driver);
        loginPage.open(BASE_URL + "/");
        loginPage.login("su", "gw");

        String expectedUrl = BASE_URL + "/desktop";
        Assert.assertEquals(loginPage.getCurrentUrl(), expectedUrl);
    }
}
