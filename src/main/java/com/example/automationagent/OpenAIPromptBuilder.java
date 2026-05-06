package com.example.automationagent;

public class OpenAIPromptBuilder {

    public static String buildPrompt(String manualTestCaseText, String frameworkTestsText, String frameworkPagesText, String className, FrameworkStyle frameworkStyle) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("You are a Java Selenium automation engineer. Generate a complete TestNG test class that matches the existing project style and uses the page object model.");
        prompt.append("\n\n");

        prompt.append("Existing page objects (use ONLY the methods and locators defined in these classes — do NOT invent new method names):\n");
        prompt.append(frameworkPagesText).append("\n\n");

        prompt.append("Existing test examples (follow this exact style):\n");
        prompt.append(frameworkTestsText).append("\n\n");

        prompt.append("Manual test case to automate:\n");
        prompt.append(manualTestCaseText).append("\n\n");

        prompt.append("STRICT REQUIREMENTS:\n");
        prompt.append("- The Java class name MUST be exactly: ").append(className).append("\n");
        prompt.append("- Only call methods that exist in the page objects shown above.\n");
        prompt.append("- Use WebDriverWait with ExpectedConditions instead of Thread.sleep for any waiting. Use 'new WebDriverWait(driver, Duration.ofSeconds(10))' and import java.time.Duration — NOT the deprecated integer constructor.\n");
        prompt.append("- Use 'Illinois' as the state value and '13-04-2026' as the date value.\n");
        prompt.append("- The base URL is https://ins-mock-up-wqh9.vercel.app\n");

        if (frameworkStyle.hasLoginPageUrl()) {
            prompt.append("- Login page URL: ").append(frameworkStyle.getLoginPageUrl()).append("\n");
        }
        if (frameworkStyle.hasExpectedDashboardUrl()) {
            prompt.append("- Dashboard URL: ").append(frameworkStyle.getExpectedDashboardUrl()).append("\n");
        }

        prompt.append("\nGenerate ONLY the Java source file content without markdown, explanation, or extra text. The output must be a complete Java class in package com.example.tests, extending BaseTest, with all necessary imports.");

        return prompt.toString();
    }
}
