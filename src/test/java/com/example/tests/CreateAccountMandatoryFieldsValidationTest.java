package com.example.tests;

import com.example.pages.CreateAccountPage;
import org.testng.Assert;
import org.testng.annotations.Test;

public class CreateAccountMandatoryFieldsValidationTest extends BaseTest {

    private static final String BASE_URL = "https://ins-mock-up-wqh9.vercel.app";

    @Test
    public void testCreateAccountMandatoryFieldsValidation() {
        CreateAccountPage page = new CreateAccountPage(driver);
        page.open(BASE_URL + "/create-account");

        page.clickUpdate();

        Assert.assertTrue(page.isErrorDisplayed(), "Expected error section to be displayed.");
        Assert.assertTrue(page.getErrorText().contains("Please fill in all mandatory fields."), "Expected mandatory field validation message.");
        Assert.assertEquals(page.getCurrentUrl(), BASE_URL + "/create-account", "Expected to stay on the Create Account page.");
    }
}
