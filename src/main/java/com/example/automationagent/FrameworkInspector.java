package com.example.automationagent;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class FrameworkInspector {

    private static final Pattern URL_PATTERN = Pattern.compile("driver\\.get\\(\\\"([^\\\"]+)\\\"\\)");
    private static final Pattern FIND_ELEMENT_PATTERN = Pattern.compile("WebElement\\s+(\\w+)\\s*=\\s*driver\\.findElement\\(By\\.(id|className)\\(\\\"([^\\\"]+)\\\"\\)\\)");
    private static final Pattern CURRENT_URL_ASSERT_PATTERN = Pattern.compile("Assert\\.assertEquals\\(driver\\.getCurrentUrl\\(\\),\\s*\\\"([^\\\"]+)\\\"\\)");
    private static final Pattern EXPECTED_URL_VARIABLE_PATTERN = Pattern.compile("String\\s+(\\w*expected\\w*)\\s*=\\s*\\\"([^\\\"]+)\\\"\\s*;");

    public static FrameworkStyle inspect(Path testsDirectory) {
        FrameworkStyle style = new FrameworkStyle();
        if (!Files.isDirectory(testsDirectory)) {
            return style;
        }

        try (DirectoryStream<Path> stream = Files.newDirectoryStream(testsDirectory, "*.java")) {
            for (Path testFile : stream) {
                String content = Files.readString(testFile);
                inspectUrl(content, style);
                inspectLocators(content, style);
                inspectExpectedUrl(content, style);
            }
        } catch (IOException e) {
            // Ignore inspection failures and return defaults.
        }

        return style;
    }

    private static void inspectUrl(String content, FrameworkStyle style) {
        Matcher matcher = URL_PATTERN.matcher(content);
        while (matcher.find() && !style.hasLoginPageUrl()) {
            style.setLoginPageUrl(matcher.group(1));
        }
    }

    private static void inspectLocators(String content, FrameworkStyle style) {
        Matcher matcher = FIND_ELEMENT_PATTERN.matcher(content);
        while (matcher.find()) {
            String variableName = matcher.group(1).toLowerCase();
            String locatorType = matcher.group(2);
            String locatorValue = matcher.group(3);
            String locatorExpression = locatorType.equals("id")
                    ? "By.id(\"" + locatorValue + "\")"
                    : "By.className(\"" + locatorValue + "\")";

            if (variableName.contains("username") && style.getUsernameLocator() == null) {
                style.setUsernameLocator(locatorExpression);
            }
            if (variableName.contains("password") && style.getPasswordLocator() == null) {
                style.setPasswordLocator(locatorExpression);
            }
            if ((variableName.contains("login") || variableName.contains("sign") || variableName.contains("submit"))
                    && style.getLoginButtonLocator() == null) {
                style.setLoginButtonLocator(locatorExpression);
            }
        }
    }

    private static void inspectExpectedUrl(String content, FrameworkStyle style) {
        Matcher matcher = CURRENT_URL_ASSERT_PATTERN.matcher(content);
        while (matcher.find() && !style.hasExpectedDashboardUrl()) {
            style.setExpectedDashboardUrl(matcher.group(1));
        }

        if (!style.hasExpectedDashboardUrl()) {
            Matcher variableMatcher = EXPECTED_URL_VARIABLE_PATTERN.matcher(content);
            while (variableMatcher.find() && !style.hasExpectedDashboardUrl()) {
                style.setExpectedDashboardUrl(variableMatcher.group(2));
            }
        }
    }
}
