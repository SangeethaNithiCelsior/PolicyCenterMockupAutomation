package com.example.automationagent;

import java.util.List;
import java.util.stream.Collectors;

public class AutomationScriptGenerator {

    public static String generateJavaSeleniumTest(ManualTestCase manualTestCase, FrameworkStyle frameworkStyle) {
        String packageDeclaration = "package com.example.tests;";
        String pageClass = determinePageClass(manualTestCase);
        boolean usesBy = "GenericPage".equals(pageClass);

        String imports = String.join("\n",
                "import com.example.pages." + pageClass + ";",
                "import org.testng.Assert;",
                "import org.testng.annotations.Test;",
                usesBy ? "import org.openqa.selenium.By;" : "").trim();

        String className = sanitizeClassName(manualTestCase.getTitle()) + "Test";
        StringBuilder builder = new StringBuilder();

        builder.append(packageDeclaration).append("\n\n");
        builder.append(imports).append("\n\n");
        builder.append("public class ").append(className).append(" extends BaseTest {\n\n");
        builder.append("    @Test\n");
        builder.append("    public void test").append(className).append("() {\n");
        builder.append("        ").append(pageClass).append(" page = new ").append(pageClass).append("(driver);\n");
        builder.append("        page.open(\"")
                .append(frameworkStyle.hasLoginPageUrl() ? frameworkStyle.getLoginPageUrl() : "https://ins-mock-up-wqh9.vercel.app")
                .append("\");\n");
        if (!frameworkStyle.hasLoginPageUrl()) {
            builder.append("        // TODO: Replace with the actual application URL if different from https://ins-mock-up-wqh9.vercel.app\n");
        }
        builder.append("\n");
        builder.append(generatePOMActions(manualTestCase, frameworkStyle, pageClass));
        builder.append("    }\n");
        builder.append("}\n");

        return builder.toString();
    }

    private static String generatePOMActions(ManualTestCase manualTestCase, FrameworkStyle frameworkStyle, String pageClass) {
        StringBuilder builder = new StringBuilder();
        List<String> steps = manualTestCase.getSteps();
        boolean hasDashboardCheck = steps.stream().anyMatch(step -> step.toLowerCase().contains("dashboard") || step.toLowerCase().contains("redirected"));

        if ("LoginPage".equals(pageClass)) {
            builder.append("        page.login(\"user1\", \"pass123\");\n");
            if (hasDashboardCheck && frameworkStyle.hasExpectedDashboardUrl()) {
                builder.append("        Assert.assertEquals(page.getCurrentUrl(), \"")
                        .append(frameworkStyle.getExpectedDashboardUrl())
                        .append("\");\n");
            } else {
                builder.append("        Assert.assertNotNull(page.getCurrentUrl());\n");
            }
        } else if ("CreateAccountPage".equals(pageClass)) {
            builder.append("        page.clickUpdate();\n");
            builder.append("\n");
            builder.append("        Assert.assertTrue(page.isErrorDisplayed(), \"Expected error section to be displayed.\");\n");
            builder.append("        Assert.assertTrue(page.getErrorText().contains(\"Please fill in all mandatory fields.\"), \"Expected mandatory field validation message.\");\n");
            builder.append("        Assert.assertEquals(page.getCurrentUrl(), \"")
                    .append(frameworkStyle.hasLoginPageUrl() ? frameworkStyle.getLoginPageUrl() : "https://ins-mock-up-wqh9.vercel.app")
                    .append("\");\n");
        } else {
            builder.append("        // TODO: Add page object methods and locators for these steps:\n");
            builder.append(generateStepComments(manualTestCase.getSteps()));
            builder.append("        page.click(By.id(\"TODO_UPDATE_BUTTON_ID\")); // Replace with actual locator\n");
            builder.append("\n");
            builder.append("        Assert.assertTrue(page.isDisplayed(By.id(\"TODO_ERROR_SECTION_ID\")), \"Expected error section to be displayed.\");\n");
            builder.append("        Assert.assertTrue(page.getText(By.id(\"TODO_ERROR_SECTION_ID\")).contains(\"Please fill in all mandatory fields.\"), \"Expected mandatory field validation message.\");\n");
            builder.append("        Assert.assertEquals(page.getCurrentUrl(), \"")
                    .append(frameworkStyle.hasLoginPageUrl() ? frameworkStyle.getLoginPageUrl() : "https://ins-mock-up-wqh9.vercel.app")
                    .append("\");\n");
        }

        return builder.toString();
    }

    public static String generateJavaPageObject(ManualTestCase manualTestCase, FrameworkStyle frameworkStyle) {
        String pageClass = determinePageClass(manualTestCase);
        switch (pageClass) {
            case "LoginPage":
                return generateLoginPage();
            case "CreateAccountPage":
                return generateCreateAccountPage();
            case "GenericPage":
                return generateGenericPage();
            default:
                return null;
        }
    }

    public static String generateBaseTest() {
        return "package com.example.tests;\n\n"
                + "import com.example.utils.WebDriverFactory;\n"
                + "import org.openqa.selenium.WebDriver;\n"
                + "import org.testng.annotations.AfterMethod;\n"
                + "import org.testng.annotations.BeforeMethod;\n\n"
                + "public abstract class BaseTest {\n\n"
                + "    protected WebDriver driver;\n\n"
                + "    @BeforeMethod\n"
                + "    public void setUp() {\n"
                + "        String browser = System.getProperty(\"browser\", \"chrome\");\n"
                + "        driver = WebDriverFactory.createWebDriver(browser);\n"
                + "    }\n\n"
                + "    @AfterMethod\n"
                + "    public void tearDown() {\n"
                + "        if (driver != null) {\n"
                + "            driver.quit();\n"
                + "        }\n"
                + "    }\n"
                + "}\n";
    }

    public static String generateBasePage() {
        return "package com.example.pages;\n\n"
                + "import org.openqa.selenium.By;\n"
                + "import org.openqa.selenium.WebDriver;\n"
                + "import org.openqa.selenium.WebElement;\n\n"
                + "public class BasePage {\n\n"
                + "    protected final WebDriver driver;\n\n"
                + "    public BasePage(WebDriver driver) {\n"
                + "        this.driver = driver;\n"
                + "    }\n\n"
                + "    protected WebElement find(By locator) {\n"
                + "        return driver.findElement(locator);\n"
                + "    }\n\n"
                + "    public String getCurrentUrl() {\n"
                + "        return driver.getCurrentUrl();\n"
                + "    }\n"
                + "}\n";
    }

    public static String generateGenericPage() {
        return "package com.example.pages;\n\n"
                + "import org.openqa.selenium.By;\n"
                + "import org.openqa.selenium.WebDriver;\n"
                + "import org.openqa.selenium.WebElement;\n\n"
                + "public class GenericPage extends BasePage {\n\n"
                + "    public GenericPage(WebDriver driver) {\n"
                + "        super(driver);\n"
                + "    }\n\n"
                + "    public GenericPage open(String url) {\n"
                + "        driver.get(url);\n"
                + "        return this;\n"
                + "    }\n\n"
                + "    public GenericPage click(By locator) {\n"
                + "        find(locator).click();\n"
                + "        return this;\n"
                + "    }\n\n"
                + "    public GenericPage enterText(By locator, String text) {\n"
                + "        WebElement element = find(locator);\n"
                + "        element.clear();\n"
                + "        element.sendKeys(text);\n"
                + "        return this;\n"
                + "    }\n\n"
                + "    public String getText(By locator) {\n"
                + "        return find(locator).getText();\n"
                + "    }\n\n"
                + "    public boolean isDisplayed(By locator) {\n"
                + "        return find(locator).isDisplayed();\n"
                + "    }\n"
                + "}\n";
    }

    private static String generateLoginPage() {
        return "package com.example.pages;\n\n"
                + "import org.openqa.selenium.By;\n"
                + "import org.openqa.selenium.WebDriver;\n"
                + "\n"
                + "public class LoginPage extends BasePage {\n\n"
                + "    private final By usernameInput = By.id(\"username\"); // TODO: replace with actual locator\n"
                + "    private final By passwordInput = By.id(\"password\"); // TODO: replace with actual locator\n"
                + "    private final By loginButton = By.className(\"LoginPage_submitButton__PGmyr\"); // TODO: replace with actual locator\n\n"
                + "    public LoginPage(WebDriver driver) {\n"
                + "        super(driver);\n"
                + "    }\n\n"
                + "    public LoginPage open(String url) {\n"
                + "        driver.get(url);\n"
                + "        return this;\n"
                + "    }\n\n"
                + "    public LoginPage enterUsername(String username) {\n"
                + "        find(usernameInput).sendKeys(username);\n"
                + "        return this;\n"
                + "    }\n\n"
                + "    public LoginPage enterPassword(String password) {\n"
                + "        find(passwordInput).sendKeys(password);\n"
                + "        return this;\n"
                + "    }\n\n"
                + "    public LoginPage clickLogin() {\n"
                + "        find(loginButton).click();\n"
                + "        return this;\n"
                + "    }\n\n"
                + "    public LoginPage login(String username, String password) {\n"
                + "        enterUsername(username);\n"
                + "        enterPassword(password);\n"
                + "        clickLogin();\n"
                + "        return this;\n"
                + "    }\n"
                + "}\n";
    }

    private static String generateCreateAccountPage() {
        return "package com.example.pages;\n\n"
                + "import org.openqa.selenium.By;\n"
                + "import org.openqa.selenium.WebDriver;\n"
                + "\n"
                + "public class CreateAccountPage extends BasePage {\n\n"
                + "    private final By updateButton = By.id(\"updateButton\"); // TODO: replace with actual locator\n"
                + "    private final By errorSection = By.id(\"errorSection\"); // TODO: replace with actual locator\n\n"
                + "    public CreateAccountPage(WebDriver driver) {\n"
                + "        super(driver);\n"
                + "    }\n\n"
                + "    public CreateAccountPage open(String url) {\n"
                + "        driver.get(url);\n"
                + "        return this;\n"
                + "    }\n\n"
                + "    public CreateAccountPage clickUpdate() {\n"
                + "        find(updateButton).click();\n"
                + "        return this;\n"
                + "    }\n\n"
                + "    public boolean isErrorDisplayed() {\n"
                + "        return find(errorSection).isDisplayed();\n"
                + "    }\n\n"
                + "    public String getErrorText() {\n"
                + "        return find(errorSection).getText();\n"
                + "    }\n"
                + "}\n";
    }

    public static String determinePageClass(ManualTestCase manualTestCase) {
        String title = manualTestCase.getTitle().toLowerCase();
        List<String> steps = manualTestCase.getSteps();
        if (title.contains("login") || steps.stream().anyMatch(step -> step.toLowerCase().contains("login") || step.toLowerCase().contains("sign in"))) {
            return "LoginPage";
        }
        if (title.contains("create account") || steps.stream().anyMatch(step -> step.toLowerCase().contains("create account") || step.toLowerCase().contains("update"))) {
            return "CreateAccountPage";
        }
        return "GenericPage";
    }

    public static String sanitizeClassName(String title) {
        String candidate = title.replaceAll("[^A-Za-z0-9]", " ").trim();
        String[] parts = candidate.split("\\s+");
        StringBuilder name = new StringBuilder();
        for (String part : parts) {
            if (!part.isEmpty()) {
                name.append(Character.toUpperCase(part.charAt(0)));
                if (part.length() > 1) {
                    name.append(part.substring(1).toLowerCase());
                }
            }
        }
        if (name.length() == 0) {
            return "GeneratedAutomationTest";
        }
        return name.toString();
    }

    private static String generateStepComments(List<String> steps) {
        return steps.stream()
                .map(step -> "        // " + step)
                .collect(Collectors.joining("\n")) + "\n";
    }
}

